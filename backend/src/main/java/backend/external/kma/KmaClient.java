package backend.external.kma;

import backend.external.kma.dto.GridPointForecast;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import org.springframework.http.MediaType;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.IntStream;

@Slf4j
@Component
@RequiredArgsConstructor
public class KmaClient {

    private final RestClient restClient;
    private final KmaProperties properties;
    private final StringRedisTemplate redisTemplate;

    @Value("${weather.cache.ttl-minutes:60}")
    private long ttlMinutes;

    private static final ObjectMapper CACHE_MAPPER = new ObjectMapper();
    private static final TypeReference<List<GridPointForecast>> FORECAST_LIST_TYPE = new TypeReference<>() {};
    private static final String CACHE_KEY_PREFIX = "weatherGrid::";

    // 시간별 날씨 표시용 (화면 1, 3) — VEC(풍향) 포함
    public static final String[] HOURLY_VARS = {"TMP", "SKY", "PTY", "POP", "REH", "WSD", "VEC"};
    // 별보기 기상 요소용 (화면 4) — 풍향 불필요
    public static final String[] STAR_VARS   = {"TMP", "SKY", "PTY", "POP", "REH", "WSD"};

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");
    private static final DateTimeFormatter DATE_FMT     = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final DateTimeFormatter DATETIME_FMT = DateTimeFormatter.ofPattern("yyyyMMddHH");
    private static final int[] VILAGE_BASE_HOURS = {2, 5, 8, 11, 14, 17, 20, 23};

    // 동네예보 격자: 동서 149 × 남북 253 = 37,697 점
    private static final int GRID_COLS = 149;

    // Java 25 가상 스레드 — I/O 바운드 병렬 HTTP 호출에 최적
    private static final Executor VIRTUAL = Executors.newVirtualThreadPerTaskExecutor();

    // KMA 동시 요청 제한 (전국 캐시 워밍 시 과도한 동시 요청 방지)
    private static final Semaphore CONCURRENCY = new Semaphore(20);

    // 별보기 지수 전용 변수 (SKY·PTY·REH만 — 3요청/격자로 최소화)
    public static final String[] STAR_INDEX_VARS = {"SKY", "PTY", "REH"};

    /**
     * 날씨·별보기 두 엔드포인트가 공유하는 캐시 진입점.
     * StringRedisTemplate으로 직접 캐싱 (GenericJackson2JsonRedisSerializer의
     * List 타입 역직렬화 문제를 우회: plain JSON 문자열 저장 + TypeReference 역직렬화)
     */
    public List<GridPointForecast> getWeatherGrid(int nx, int ny) {
        String key = CACHE_KEY_PREFIX + nx + "_" + ny;

        try {
            String cached = redisTemplate.opsForValue().get(key);
            if (cached != null) {
                return CACHE_MAPPER.readValue(cached, FORECAST_LIST_TYPE);
            }
        } catch (Exception e) {
            log.warn("날씨 캐시 조회 실패 [key={}], API 재호출: {}", key, e.getMessage());
        }

        List<GridPointForecast> result = getShortForecast(nx, ny, HOURLY_VARS, 24);

        try {
            redisTemplate.opsForValue().set(
                key,
                CACHE_MAPPER.writeValueAsString(result),
                Duration.ofMinutes(ttlMinutes)
            );
        } catch (Exception e) {
            log.warn("날씨 캐시 저장 실패 [key={}]: {}", key, e.getMessage());
        }

        return result;
    }

    /**
     * 별보기 지수 전용: SKY·PTY·REH 현재 시각 기준 1개 슬롯만 조회 (3요청).
     * 전국 캐시 워밍 시 과도한 요청을 막기 위해 최소 변수·최소 시간.
     */
    public List<GridPointForecast> getStarCurrentVars(int nx, int ny) {
        return getShortForecast(nx, ny, STAR_INDEX_VARS, 1);
    }

    /**
     * 단기예보 격자 자료에서 (nx, ny) 지점의 예보값을 병렬로 가져옴
     * @param nx    기상청 격자 X (1~149)
     * @param ny    기상청 격자 Y (1~253)
     * @param vars  요청할 기상 변수 목록 (예: HOURLY_VARS, STAR_VARS)
     * @param numHours 현재 시각 기준 몇 시간 후까지 조회할지
     */
    public List<GridPointForecast> getShortForecast(int nx, int ny, String[] vars, int numHours) {
        LocalDateTime now = LocalDateTime.now(KST);
        String tmfc = calcVilageFcstBase(now);

        List<LocalDateTime> fcstTimes = IntStream.range(1, numHours + 1)
            .mapToObj(h -> now.truncatedTo(ChronoUnit.HOURS).plusHours(h))
            .toList();

        // 모든 (tmef, var) 조합을 병렬로 요청 — rawGrid 캐시로 전국 격자를 공유
        Map<String, Map<String, Double>> results = new ConcurrentHashMap<>();

        List<CompletableFuture<Void>> futures = fcstTimes.stream()
            .flatMap(time -> {
                String tmef = time.format(DATETIME_FMT);
                return Arrays.stream(vars).map(var ->
                    CompletableFuture.runAsync(() -> {
                        double val = fetchGridPoint("nph-dfs_shrt_grd", tmfc, tmef, var, nx, ny);
                        results.computeIfAbsent(tmef, k -> new ConcurrentHashMap<>()).put(var, val);
                    }, VIRTUAL)
                );
            })
            .toList();

        try {
            CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).get(120, TimeUnit.SECONDS);
        } catch (Exception e) {
            log.error("KMA 병렬 요청 타임아웃: {}", e.getMessage());
        }

        return fcstTimes.stream()
            .map(time -> new GridPointForecast(
                time.format(DATE_FMT),
                time.format(DateTimeFormatter.ofPattern("HHmm")),
                results.getOrDefault(time.format(DATETIME_FMT), Map.of())
            ))
            .toList();
    }

    /**
     * 초단기예보 격자 자료에서 (nx, ny) 지점의 예보값을 병렬로 가져옴 (6시간)
     */
    public List<GridPointForecast> getUltraShortForecast(int nx, int ny, String[] vars) {
        LocalDateTime now = LocalDateTime.now(KST);
        // 초단기예보 tmfc: yyyyMMddHHmm (10분 단위, 30분 이전 기준)
        LocalDateTime base = now.truncatedTo(ChronoUnit.MINUTES)
            .minusMinutes(now.getMinute() % 10)
            .minusMinutes(30);
        String tmfc = base.format(DateTimeFormatter.ofPattern("yyyyMMddHHmm"));

        List<LocalDateTime> fcstTimes = IntStream.range(1, 7)
            .mapToObj(h -> now.truncatedTo(ChronoUnit.HOURS).plusHours(h))
            .toList();

        Map<String, Map<String, Double>> results = new ConcurrentHashMap<>();

        List<CompletableFuture<Void>> futures = fcstTimes.stream()
            .flatMap(time -> {
                String tmef = time.format(DATETIME_FMT);
                return Arrays.stream(vars).map(var ->
                    CompletableFuture.runAsync(() -> {
                        double val = fetchGridPoint("nph-dfs_vsrt_grd", tmfc, tmef, var, nx, ny);
                        results.computeIfAbsent(tmef, k -> new ConcurrentHashMap<>()).put(var, val);
                    }, VIRTUAL)
                );
            })
            .toList();

        try {
            CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).get(15, TimeUnit.SECONDS);
        } catch (Exception e) {
            log.error("KMA 초단기예보 타임아웃: {}", e.getMessage());
        }

        return fcstTimes.stream()
            .map(time -> new GridPointForecast(
                time.format(DATE_FMT),
                time.format(DateTimeFormatter.ofPattern("HHmm")),
                results.getOrDefault(time.format(DATETIME_FMT), Map.of())
            ))
            .toList();
    }

    // ── 내부 메서드 ──────────────────────────────────────────────────────

    /**
     * 격자 1개 포인트 값 반환.
     * 내부적으로 전국 37,697점 raw 텍스트를 Redis에 캐시하여
     * 다른 좌표 요청 시 API 재호출 없이 인덱스 추출만 수행.
     */
    private double fetchGridPoint(String endpoint, String tmfc, String tmef, String var, int nx, int ny) {
        String rawText = fetchRawGridCached(endpoint, tmfc, tmef, var);
        return parseGridValue(rawText, nx, ny);
    }

    /**
     * 전국 격자 raw 텍스트를 Redis에 캐시 (TTL 3h, 발표 주기와 동일).
     * 캐시 키: rawGrid::{var}::{tmfc}::{tmef}
     * 캐시 히트 시 API 미호출 — 전국 어디서 요청해도 동일 그리드 재활용.
     */
    private String fetchRawGridCached(String endpoint, String tmfc, String tmef, String var) {
        String cacheKey = "rawGrid::" + var + "::" + tmfc + "::" + tmef;

        try {
            String cached = redisTemplate.opsForValue().get(cacheKey);
            if (cached != null) return cached;
        } catch (Exception e) {
            log.warn("rawGrid 캐시 조회 실패: {}", e.getMessage());
        }

        String text = fetchRawGridFromApi(endpoint, tmfc, tmef, var);

        if (text != null && !text.isBlank()) {
            try {
                redisTemplate.opsForValue().set(cacheKey, text, Duration.ofHours(3));
            } catch (Exception e) {
                log.warn("rawGrid 캐시 저장 실패: {}", e.getMessage());
            }
        }

        return text;
    }

    private String fetchRawGridFromApi(String endpoint, String tmfc, String tmef, String var) {
        String url = properties.baseUrl() + "/" + endpoint
            + "?tmfc=" + tmfc
            + "&tmef=" + tmef
            + "&vars=" + var
            + "&authKey=" + properties.authKey();

        try {
            CONCURRENCY.acquire();
            try {
                return restClient.get().uri(url)
                    .accept(MediaType.TEXT_PLAIN, MediaType.ALL)
                    .retrieve()
                    .body(String.class);
            } finally {
                CONCURRENCY.release();
            }
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            return null;
        } catch (Exception e) {
            log.warn("KMA 격자 요청 실패 [{} {} {}]: {}", endpoint, tmef, var, e.getMessage());
            return null;
        }
    }

    /**
     * 텍스트 격자 응답에서 (nx, ny) 지점 값 추출
     * 응답: 콤마/공백 구분 float 값 37,697개
     * 인덱스: (ny-1) × 149 + (nx-1)  [좌하단 원점, 동쪽↑ 북쪽↑]
     */
    private double parseGridValue(String text, int nx, int ny) {
        if (text == null || text.isBlank()) return Double.NaN;
        String[] parts = text.trim().split("[,\\s]+");
        int idx = (ny - 1) * GRID_COLS + (nx - 1);
        if (idx < 0 || idx >= parts.length) {
            log.warn("격자 인덱스 범위 초과: idx={}, size={}", idx, parts.length);
            return Double.NaN;
        }
        try {
            double val = Double.parseDouble(parts[idx].trim());
            return val <= -99.0 ? Double.NaN : val;  // -99 = 결측값
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }

    /**
     * 단기예보 발표 시각 계산 (yyyyMMddHH)
     * 발표 시각: 02, 05, 08, 11, 14, 17, 20, 23시 (발표 후 10분부터 이용 가능)
     */
    private String calcVilageFcstBase(LocalDateTime now) {
        LocalDateTime target = now.minusMinutes(10);
        int hour = target.getHour();
        int selected = -1;
        for (int bh : VILAGE_BASE_HOURS) {
            if (hour >= bh) selected = bh;
        }
        if (selected == -1) {
            return target.toLocalDate().minusDays(1).format(DATE_FMT) + "23";
        }
        return target.toLocalDate().format(DATE_FMT) + String.format("%02d", selected);
    }
}
