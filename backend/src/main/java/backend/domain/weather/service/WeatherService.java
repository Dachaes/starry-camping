package backend.domain.weather.service;

import backend.common.util.GeoUtil;
import backend.domain.airquality.dto.AirQualityDto;
import backend.domain.weather.dto.CurrentWeatherDto;
import backend.domain.weather.dto.HourlyWeatherDto;
import backend.domain.weather.dto.StarWeatherFactorDto;
import backend.external.kma.KmaClient;
import backend.external.kma.dto.GridPointForecast;
import backend.external.openmeteo.OpenMeteoClient;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
@RequiredArgsConstructor
public class WeatherService {

    private final KmaClient         kmaClient;
    private final OpenMeteoClient   openMeteoClient;
    private final StringRedisTemplate redisTemplate;

    @Value("${weather.cache.grid-round:3}")
    private int gridRound;

    @Value("${weather.cache.ttl-minutes:60}")
    private long ttlMinutes;

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final ZoneId KST = ZoneId.of("Asia/Seoul");
    private static final TypeReference<List<StarWeatherFactorDto>> STAR_LIST_TYPE = new TypeReference<>() {};
    private static final TypeReference<List<HourlyWeatherDto>> HOURLY_LIST_TYPE = new TypeReference<>() {};

    // ── 현재 날씨 (KMA 격자 + Open-Meteo 대기질만 병렬) ────────────────────────

    public CurrentWeatherDto getCurrentWeather(double lat, double lng) {
        int[] grid = roundedGrid(lat, lng);
        String key = "kma::current::" + grid[0] + "_" + grid[1];

        try {
            String cached = redisTemplate.opsForValue().get(key);
            if (cached != null) {
                return MAPPER.readValue(cached, CurrentWeatherDto.class);
            }
        } catch (Exception e) {
            log.warn("현재 날씨 캐시 조회 실패: {}", e.getMessage());
        }

        // 병렬: KMA 날씨 (첫 번째 시간 슬롯) + Open-Meteo 대기질
        CompletableFuture<List<GridPointForecast>> wf = CompletableFuture.supplyAsync(
            () -> kmaClient.getWeatherGrid(grid[0], grid[1]));
        CompletableFuture<JsonNode> af = CompletableFuture.supplyAsync(
            () -> openMeteoClient.fetchAirQuality(lat, lng, 1));

        List<GridPointForecast> forecasts = wf.join();
        JsonNode air = af.join();

        // 첫 번째 슬롯 = 현재 시각 기준 +1h 예보 (KMA 단기예보 최소 단위)
        GridPointForecast current = forecasts.isEmpty() ? null : forecasts.get(0);

        double tmp = current != null ? current.doubleValue("TMP", 0.0) : 0.0;
        int    sky = current != null ? current.intValue("SKY", 1)      : 1;
        int    pty = current != null ? current.intValue("PTY", 0)      : 0;
        int    reh = current != null ? current.intValue("REH", 50)     : 50;
        double wsd = current != null ? current.doubleValue("WSD", 0.0) : 0.0;
        double vec = current != null ? current.doubleValue("VEC", 0.0) : 0.0;

        JsonNode airCurrent = air.path("current");
        Double pm10 = nodeDouble(airCurrent, "pm10");
        Double pm25 = nodeDouble(airCurrent, "pm2_5");

        if (pm10 == null || pm25 == null) {
            JsonNode airHourly = air.path("hourly");
            int idx = nearestHourlyIndex(airHourly.path("time"));
            if (pm10 == null) pm10 = nodeDouble(airHourly.path("pm10"), idx);
            if (pm25 == null) pm25 = nodeDouble(airHourly.path("pm2_5"), idx);
        }

        CurrentWeatherDto dto = new CurrentWeatherDto(
            tmp,
            calcApparentTemp(tmp, reh, wsd),
            kmaToWeatherCode(sky, pty),
            kmaToWeatherDesc(sky, pty),
            reh,
            null,                        // KMA 격자 API는 현재 강수량(mm) 미제공
            wsd,
            vecToWindDirection(vec),
            pm10, pm25,
            AirQualityDto.pm10Grade(pm10),
            AirQualityDto.pm25Grade(pm25)
        );

        try {
            redisTemplate.opsForValue().set(key, MAPPER.writeValueAsString(dto),
                Duration.ofMinutes(ttlMinutes));
        } catch (Exception e) {
            log.warn("현재 날씨 캐시 저장 실패: {}", e.getMessage());
        }

        return dto;
    }

    // ── 시간별 날씨 (KMA 단기예보 격자) ──────────────────────────────────────

    public List<HourlyWeatherDto> getHourlyForecast(double lat, double lng, int days) {
        int numHours = Math.min(days * 24, 72); // KMA 단기예보 최대 ~65시간
        int[] grid = roundedGrid(lat, lng);
        String key = "kma::hourly::" + numHours + "::" + grid[0] + "_" + grid[1];

        try {
            String cached = redisTemplate.opsForValue().get(key);
            if (cached != null) {
                return MAPPER.readValue(cached, HOURLY_LIST_TYPE);
            }
        } catch (Exception e) {
            log.warn("시간별 날씨 캐시 조회 실패: {}", e.getMessage());
        }

        List<GridPointForecast> forecasts = numHours <= 24
            ? kmaClient.getWeatherGrid(grid[0], grid[1])
            : kmaClient.getShortForecast(grid[0], grid[1], KmaClient.HOURLY_VARS, numHours);

        List<HourlyWeatherDto> result = new ArrayList<>(forecasts.size());
        for (GridPointForecast f : forecasts) {
            double tmp = f.doubleValue("TMP", 0.0);
            int    sky = f.intValue("SKY", 1);
            int    pty = f.intValue("PTY", 0);
            int    reh = f.intValue("REH", 50);
            int    pop = f.intValue("POP", 0);
            double wsd = f.doubleValue("WSD", 0.0);
            double vec = f.doubleValue("VEC", 0.0);

            result.add(new HourlyWeatherDto(
                toIso8601(f.date(), f.time()),
                kmaToWeatherCode(sky, pty),
                kmaToWeatherDesc(sky, pty),
                tmp,
                reh,
                pop,
                null,                    // KMA 격자 API는 강수량(mm) 미제공
                wsd,
                vecToWindDirection(vec)
            ));
        }

        try {
            redisTemplate.opsForValue().set(key, MAPPER.writeValueAsString(result),
                Duration.ofMinutes(ttlMinutes));
        } catch (Exception e) {
            log.warn("시간별 날씨 캐시 저장 실패: {}", e.getMessage());
        }

        return result;
    }

    // ── 별보기 기상 요소 (KMA 유지 — SKY/PTY 코드 필요) ─────────────────────

    public List<StarWeatherFactorDto> getStarWeatherFactors(double lat, double lng) {
        int[] grid = roundedGrid(lat, lng);
        return kmaClient.getWeatherGrid(grid[0], grid[1])
            .stream().limit(12).map(this::toStarDto).toList();
    }

    /** Redis 1시간 캐시 적용 버전 (별보기 지수 스케줄러에서 사용) */
    public List<StarWeatherFactorDto> getCachedStarFactors(double lat, double lng) {
        int[] grid = roundedGrid(lat, lng);
        String key = "kma::starFactors::" + grid[0] + "_" + grid[1];

        try {
            String cached = redisTemplate.opsForValue().get(key);
            if (cached != null) return MAPPER.readValue(cached, STAR_LIST_TYPE);
        } catch (Exception e) {
            log.warn("KMA 별보기 캐시 조회 실패: {}", e.getMessage());
        }

        List<StarWeatherFactorDto> result = kmaClient.getStarCurrentVars(grid[0], grid[1])
            .stream().map(this::toStarDto).toList();

        try {
            redisTemplate.opsForValue().set(key, MAPPER.writeValueAsString(result),
                Duration.ofMinutes(ttlMinutes));
        } catch (Exception e) {
            log.warn("KMA 별보기 캐시 저장 실패: {}", e.getMessage());
        }

        return result;
    }

    // ── KMA 변환 ──────────────────────────────────────────────────────────────

    private int[] roundedGrid(double lat, double lng) {
        int[] g = GeoUtil.latLngToNxNy(lat, lng);
        return new int[]{
            (int) Math.round((double) g[0] / gridRound) * gridRound,
            (int) Math.round((double) g[1] / gridRound) * gridRound
        };
    }

    private StarWeatherFactorDto toStarDto(GridPointForecast f) {
        int sky = f.intValue("SKY", 1);
        int pty = f.intValue("PTY", 0);
        return new StarWeatherFactorDto(
            f.date(), f.time(),
            f.intValue("TMP", 0),
            sky, skyDesc(sky),
            pty, ptyDesc(pty),
            f.intValue("POP", 0),
            f.intValue("REH", 0),
            f.doubleValue("WSD", 0.0)
        );
    }

    // ── KMA SKY/PTY → 날씨 코드·설명 ────────────────────────────────────────

    /**
     * PTY(강수형태) 우선, 없으면 SKY(하늘상태) 기반 합성 코드 반환.
     * PTY: 1=비→10, 2=비/눈→20, 3=눈→30, 4=소나기→40
     * SKY: 1=맑음→1, 3=구름많음→3, 4=흐림→4
     */
    private static int kmaToWeatherCode(int sky, int pty) {
        return pty > 0 ? pty * 10 : sky;
    }

    private static String kmaToWeatherDesc(int sky, int pty) {
        if (pty > 0) return switch (pty) {
            case 1 -> "비";
            case 2 -> "비/눈";
            case 3 -> "눈";
            case 4 -> "소나기";
            default -> "강수";
        };
        return skyDesc(sky);
    }

    private static String skyDesc(int code) {
        return switch (code) {
            case 1 -> "맑음";
            case 3 -> "구름많음";
            case 4 -> "흐림";
            default -> "알수없음";
        };
    }

    private static String ptyDesc(int code) {
        return switch (code) {
            case 0 -> "없음";
            case 1 -> "비";
            case 2 -> "비/눈";
            case 3 -> "눈";
            case 4 -> "소나기";
            default -> "알수없음";
        };
    }

    // ── 체감온도·풍향 계산 ────────────────────────────────────────────────────

    /**
     * 체감온도 계산 (Australian BOM 공식 응용).
     * AT = T + 0.33×e − 0.70×ws − 4.00
     * e (수증기압, hPa) = (REH/100) × 6.105 × exp(17.27×T / (237.7+T))
     */
    private static double calcApparentTemp(double tmp, int reh, double wsd) {
        double e = (reh / 100.0) * 6.105 * Math.exp(17.27 * tmp / (237.7 + tmp));
        double at = tmp + 0.33 * e - 0.70 * wsd - 4.00;
        return Math.round(at * 10) / 10.0;
    }

    /**
     * KMA VEC(풍향, 0~360°) → 8방향 한국어 표현.
     * 0/360 = 북, 90 = 동, 180 = 남, 270 = 서
     */
    private static String vecToWindDirection(double vec) {
        if (Double.isNaN(vec)) return "알수없음";
        String[] dirs = {"북", "북동", "동", "남동", "남", "남서", "서", "북서"};
        int idx = (int) Math.round(vec / 45.0) % 8;
        return dirs[idx] + "풍";
    }

    // ── 날짜 포맷 변환 ────────────────────────────────────────────────────────

    /** "yyyyMMdd" + "HHmm" → "yyyy-MM-ddTHH:mm" */
    private static String toIso8601(String date, String time) {
        return date.substring(0, 4) + "-" + date.substring(4, 6) + "-" + date.substring(6, 8)
            + "T" + time.substring(0, 2) + ":" + time.substring(2, 4);
    }

    // ── JSON 헬퍼 (Open-Meteo 대기질 파싱용) ─────────────────────────────────

    private static Double nodeDouble(JsonNode node, String field) {
        JsonNode v = node.get(field);
        return (v != null && !v.isNull()) ? v.doubleValue() : null;
    }

    private static Double nodeDouble(JsonNode arrayNode, int index) {
        if (!arrayNode.isArray() || index >= arrayNode.size()) return null;
        JsonNode v = arrayNode.get(index);
        return (v != null && !v.isNull()) ? v.doubleValue() : null;
    }

    private static int nearestHourlyIndex(JsonNode times) {
        if (!times.isArray() || times.isEmpty()) return 0;
        ZonedDateTime now = ZonedDateTime.now(KST)
            .withMinute(0).withSecond(0).withNano(0);
        int best = 0;
        long bestDiff = Long.MAX_VALUE;
        for (int i = 0; i < times.size(); i++) {
            ZonedDateTime t = LocalDateTime.parse(times.get(i).asText()).atZone(KST);
            long diff = Math.abs(t.toEpochSecond() - now.toEpochSecond());
            if (diff < bestDiff) { bestDiff = diff; best = i; }
        }
        return best;
    }
}
