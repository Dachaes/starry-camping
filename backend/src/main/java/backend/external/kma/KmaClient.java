package backend.external.kma;

import backend.external.kma.dto.GridPointForecast;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import org.springframework.http.MediaType;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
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
    /**
     * 전국 격자 캐시 (float 배열, 약 147KB) — 키: gridBin::{var}::{tmfc}::{tmef}
     *
     * 텍스트 원문(341KB)을 그대로 담던 방식은 지점 하나를 읽으려고 격자 전체를 다시 내려받고
     * 다시 파싱해야 했다. 고정 폭 배열로 담으면 GETRANGE로 필요한 4바이트만 읽을 수 있다.
     * TTL은 단기예보 발표 주기(3시간)와 맞춘다.
     */
    private static final String GRID_KEY_PREFIX = "gridBin::";
    private static final Duration GRID_TTL = Duration.ofHours(3);

    // 시간별 날씨 표시용 (화면 1, 3) — VEC(풍향) 포함
    public static final String[] HOURLY_VARS = {"TMP", "SKY", "PTY", "POP", "REH", "WSD", "VEC"};
    // 별보기 기상 요소용 (화면 4) — 풍향 불필요
    public static final String[] STAR_VARS   = {"TMP", "SKY", "PTY", "POP", "REH", "WSD"};

    private static final ZoneId KST = ZoneId.of("Asia/Seoul");
    private static final DateTimeFormatter DATE_FMT     = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final DateTimeFormatter TIME_FMT     = DateTimeFormatter.ofPattern("HHmm");
    private static final DateTimeFormatter DATETIME_FMT = DateTimeFormatter.ofPattern("yyyyMMddHH");
    private static final int[] VILAGE_BASE_HOURS = {2, 5, 8, 11, 14, 17, 20, 23};

    // 동네예보 격자: 동서 149 × 남북 253 = 37,697 점
    private static final int GRID_COLS = 149;
    private static final int GRID_ROWS = 253;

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

        return fetchPoints("nph-dfs_shrt_grd", tmfc, fcstTimes, vars, nx, ny, 120);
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

        return fetchPoints("nph-dfs_vsrt_grd", tmfc, fcstTimes, vars, nx, ny, 15);
    }

    // ── 내부 메서드 ──────────────────────────────────────────────────────

    /**
     * (tmef × var) 조합별 지점 값을 모아 예보 목록으로 조립.
     *
     * 1) 캐시된 격자에서 해당 지점의 4바이트만 GETRANGE로 긁어온다 (504건이어도 파이프라인 왕복 1회)
     * 2) 캐시에 없는 격자만 병렬로 내려받아 전체를 float 배열로 변환·저장하고 지점 값을 뽑는다
     *
     * 격자 전체를 네트워크로 옮기거나 다시 파싱하는 일이 없어지고,
     * 캐시는 좌표와 무관하게 (tmef, var)당 하나만 유지되므로 다른 지역 요청도 같은 격자를 공유한다.
     */
    private List<GridPointForecast> fetchPoints(String endpoint, String tmfc,
                                                List<LocalDateTime> fcstTimes,
                                                String[] vars, int nx, int ny, long timeoutSeconds) {
        int offset = gridIndex(nx, ny) * Float.BYTES;

        List<String> tmefs = fcstTimes.stream().map(t -> t.format(DATETIME_FMT)).toList();
        List<String> gridKeys = new ArrayList<>(tmefs.size() * vars.length);
        for (String tmef : tmefs) {
            for (String var : vars) {
                gridKeys.add(GRID_KEY_PREFIX + var + "::" + tmfc + "::" + tmef);
            }
        }

        List<byte[]> slices = getRangeAll(gridKeys, offset);

        Map<String, Map<String, Double>> results = new ConcurrentHashMap<>();
        List<CompletableFuture<Void>> futures = new ArrayList<>();

        for (int i = 0; i < gridKeys.size(); i++) {
            String tmef = tmefs.get(i / vars.length);
            String var  = vars[i % vars.length];
            byte[] slice = slices != null ? slices.get(i) : null;

            if (slice != null && slice.length == Float.BYTES) {
                results.computeIfAbsent(tmef, k -> new ConcurrentHashMap<>())
                    .put(var, toPointValue(ByteBuffer.wrap(slice).getFloat()));
                continue;
            }

            String gridKey = gridKeys.get(i);
            futures.add(CompletableFuture.runAsync(() -> {
                double val = downloadAndCacheGrid(endpoint, tmfc, tmef, var, gridKey, offset);
                results.computeIfAbsent(tmef, k -> new ConcurrentHashMap<>()).put(var, val);
            }, VIRTUAL));
        }

        if (!futures.isEmpty()) {
            try {
                CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]))
                    .get(timeoutSeconds, TimeUnit.SECONDS);
            } catch (Exception e) {
                log.error("KMA 병렬 요청 타임아웃 [{}]: {}", endpoint, e.getMessage());
            }
        }

        return fcstTimes.stream()
            .map(time -> new GridPointForecast(
                time.format(DATE_FMT),
                time.format(TIME_FMT),
                results.getOrDefault(time.format(DATETIME_FMT), Map.of())
            ))
            .toList();
    }

    /**
     * 여러 격자 캐시에서 같은 오프셋의 4바이트를 파이프라인으로 한 번에 조회.
     * 미저장 키는 빈 배열이 돌아온다. 조회 자체가 실패하면 null → 전량 API 경로로 폴백.
     */
    private List<byte[]> getRangeAll(List<String> keys, int offset) {
        try {
            return redisTemplate.execute((RedisCallback<List<byte[]>>) connection -> {
                connection.openPipeline();
                for (String key : keys) {
                    connection.stringCommands().getRange(
                        key.getBytes(StandardCharsets.UTF_8), offset, offset + Float.BYTES - 1L);
                }
                List<Object> raw = connection.closePipeline();
                List<byte[]> out = new ArrayList<>(raw.size());
                for (Object o : raw) out.add(o instanceof byte[] b ? b : null);
                return out;
            });
        } catch (Exception e) {
            log.warn("격자 캐시 조회 실패: {}", e.getMessage());
            return null;
        }
    }

    /** 전국 격자를 내려받아 float 배열로 캐시하고, 요청 지점 값을 반환 */
    private double downloadAndCacheGrid(String endpoint, String tmfc, String tmef,
                                        String var, String gridKey, int offset) {
        String text = fetchRawGridFromApi(endpoint, tmfc, tmef, var);
        if (text == null || text.isBlank()) return Double.NaN;

        byte[] encoded = encodeGrid(text);
        try {
            redisTemplate.execute((RedisCallback<Object>) connection -> {
                connection.stringCommands().setEx(
                    gridKey.getBytes(StandardCharsets.UTF_8), GRID_TTL.toSeconds(), encoded);
                return null;
            });
        } catch (Exception e) {
            log.warn("격자 캐시 저장 실패 [{}]: {}", gridKey, e.getMessage());
        }

        if (offset + Float.BYTES > encoded.length) {
            log.warn("격자 인덱스 범위 초과: offset={}, size={}", offset, encoded.length);
            return Double.NaN;
        }
        return toPointValue(ByteBuffer.wrap(encoded, offset, Float.BYTES).getFloat());
    }

    /**
     * float → double 확장 시의 오차 제거.
     * 원문이 소수 둘째 자리까지(예: "20.30")이므로 같은 자리에서 끊으면 값이 그대로 복원된다.
     * (반올림하지 않으면 20.3이 20.299999237060547로 응답에 노출된다)
     */
    private static double toPointValue(float f) {
        return Float.isNaN(f) ? Double.NaN : Math.round(f * 100.0) / 100.0;
    }

    /**
     * 전국 격자 원문 조회. 한 번의 요청이 수백 건을 동시에 호출하므로
     * 산발적인 I/O 오류로 값이 비면 기온 0.0°C 같은 기본값이 그대로 노출된다. 1회 재시도로 방어.
     */
    private String fetchRawGridFromApi(String endpoint, String tmfc, String tmef, String var) {
        String url = properties.baseUrl() + "/" + endpoint
            + "?tmfc=" + tmfc
            + "&tmef=" + tmef
            + "&vars=" + var
            + "&authKey=" + properties.authKey();

        for (int attempt = 1; attempt <= 2; attempt++) {
            try {
                CONCURRENCY.acquire();
                try {
                    String body = restClient.get().uri(url)
                        .accept(MediaType.TEXT_PLAIN, MediaType.ALL)
                        .retrieve()
                        .body(String.class);
                    if (body != null && !body.isBlank()) return body;
                } finally {
                    CONCURRENCY.release();
                }
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                return null;
            } catch (Exception e) {
                if (attempt == 2) {
                    log.warn("KMA 격자 요청 실패 [{} {} {}]: {}", endpoint, tmef, var, e.getMessage());
                }
            }
        }
        return null;
    }

    /** 격자 인덱스: (ny-1) × 149 + (nx-1)  [좌하단 원점, 동쪽↑ 북쪽↑] */
    private static int gridIndex(int nx, int ny) {
        return (ny - 1) * GRID_COLS + (nx - 1);
    }

    /**
     * 콤마/공백으로 구분된 격자 텍스트(약 341KB)를 float 배열 바이트로 변환.
     *
     * 값 순서는 원문 그대로 유지하므로 인덱스 계산은 텍스트를 쪼갤 때와 동일하다.
     * 결측값(-99)은 NaN으로 저장해 소비 측에서 기본값 처리가 그대로 동작한다.
     * split()을 쓰지 않아 응답 1건당 3만 개가 넘던 중간 문자열이 생기지 않는다.
     */
    private static byte[] encodeGrid(String text) {
        int end = text.length();
        int i = 0;
        while (i < end && Character.isWhitespace(text.charAt(i))) i++;          // trim()과 동일
        while (end > i && Character.isWhitespace(text.charAt(end - 1))) end--;

        ByteBuffer buf = ByteBuffer.allocate((GRID_COLS * GRID_ROWS + 1) * Float.BYTES);
        while (i < end && buf.remaining() >= Float.BYTES) {
            int start = i;
            while (i < end && !isSeparator(text.charAt(i))) i++;

            float val = Float.NaN;
            if (start < i) {
                try {
                    float parsed = Float.parseFloat(text.substring(start, i));
                    if (parsed > -99.0f) val = parsed;   // -99 = 결측값
                } catch (NumberFormatException ignored) {
                    // 값 하나가 깨져도 격자 전체를 버리지 않는다 — NaN으로 남긴다
                }
            }
            buf.putFloat(val);

            while (i < end && isSeparator(text.charAt(i))) i++;
        }

        return java.util.Arrays.copyOf(buf.array(), buf.position());
    }

    private static boolean isSeparator(char c) {
        return c == ',' || Character.isWhitespace(c);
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
