package backend.domain.weather.service;

import backend.common.util.GeoUtil;
import backend.domain.airquality.dto.AirQualityDto;
import backend.domain.weather.dto.CurrentWeatherDto;
import backend.domain.weather.dto.HourlyWeatherDto;
import backend.domain.weather.dto.StarWeatherFactorDto;
import backend.external.kma.KmaClient;
import backend.external.kma.dto.GridPointForecast;
import backend.external.openmeteo.OpenMeteoClient;
import backend.external.openmeteo.WmoWeatherCode;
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

    // ── 현재 날씨 (Open-Meteo, 날씨 + 대기질 병렬) ───────────────────────────

    public CurrentWeatherDto getCurrentWeather(double lat, double lng) {
        String key = "openMeteo::current::" + roundKey(lat) + "_" + roundKey(lng);

        try {
            String cached = redisTemplate.opsForValue().get(key);
            if (cached != null) {
                return MAPPER.readValue(cached, CurrentWeatherDto.class);
            }
        } catch (Exception e) {
            log.warn("현재 날씨 캐시 조회 실패: {}", e.getMessage());
        }

        // 병렬 API 호출 (Python ThreadPoolExecutor 대응)
        CompletableFuture<JsonNode> wf = CompletableFuture.supplyAsync(
            () -> openMeteoClient.fetchWeather(lat, lng, 1));
        CompletableFuture<JsonNode> af = CompletableFuture.supplyAsync(
            () -> openMeteoClient.fetchAirQuality(lat, lng, 1));

        JsonNode weather = wf.join();
        JsonNode air     = af.join();

        JsonNode current    = weather.path("current");
        JsonNode airCurrent = air.path("current");

        Double pm10 = nodeDouble(airCurrent, "pm10");
        Double pm25 = nodeDouble(airCurrent, "pm2_5");

        // current 값이 없으면 hourly에서 현재 시각에 가장 가까운 값으로 대체
        if (pm10 == null || pm25 == null) {
            JsonNode airHourly = air.path("hourly");
            int idx = nearestHourlyIndex(airHourly.path("time"));
            if (pm10 == null) pm10 = nodeDouble(airHourly.path("pm10"), idx);
            if (pm25 == null) pm25 = nodeDouble(airHourly.path("pm2_5"), idx);
        }

        Integer code = nodeInt(current, "weather_code");
        CurrentWeatherDto dto = new CurrentWeatherDto(
            nodeDouble(current, "temperature_2m"),
            nodeDouble(current, "apparent_temperature"),
            code,
            WmoWeatherCode.toKorean(code),
            nodeInt(current, "relative_humidity_2m"),
            nodeDouble(current, "precipitation"),
            nodeDouble(current, "wind_speed_10m"),
            WmoWeatherCode.toWindDirection(nodeDouble(current, "wind_direction_10m")),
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

    // ── 시간별 날씨 (Open-Meteo) ──────────────────────────────────────────────

    public List<HourlyWeatherDto> getHourlyForecast(double lat, double lng, int days) {
        String key = "openMeteo::hourly::" + days + "::" + roundKey(lat) + "_" + roundKey(lng);

        try {
            String cached = redisTemplate.opsForValue().get(key);
            if (cached != null) {
                return MAPPER.readValue(cached, new TypeReference<>() {});
            }
        } catch (Exception e) {
            log.warn("시간별 날씨 캐시 조회 실패: {}", e.getMessage());
        }

        JsonNode data   = openMeteoClient.fetchWeather(lat, lng, days);
        JsonNode hourly = data.path("hourly");

        JsonNode times      = hourly.path("time");
        JsonNode temps      = hourly.path("temperature_2m");
        JsonNode humids     = hourly.path("relative_humidity_2m");
        JsonNode precipPct  = hourly.path("precipitation_probability");
        JsonNode precips    = hourly.path("precipitation");
        JsonNode codes      = hourly.path("weather_code");
        JsonNode winds      = hourly.path("wind_speed_10m");
        JsonNode windDirs   = hourly.path("wind_direction_10m");

        List<HourlyWeatherDto> result = new ArrayList<>(times.size());
        for (int i = 0; i < times.size(); i++) {
            Integer code = nodeInt(codes, i);
            result.add(new HourlyWeatherDto(
                times.get(i).asText(),
                code,
                WmoWeatherCode.toKorean(code),
                nodeDouble(temps, i),
                nodeInt(humids, i),
                nodeInt(precipPct, i),
                nodeDouble(precips, i),
                nodeDouble(winds, i),
                WmoWeatherCode.toWindDirection(nodeDouble(windDirs, i))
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

    private String skyDesc(int code) {
        return switch (code) {
            case 1 -> "맑음";
            case 3 -> "구름많음";
            case 4 -> "흐림";
            default -> "알수없음";
        };
    }

    private String ptyDesc(int code) {
        return switch (code) {
            case 0 -> "없음";
            case 1 -> "비";
            case 2 -> "비/눈";
            case 3 -> "눈";
            case 4 -> "소나기";
            default -> "알수없음";
        };
    }

    // ── JSON 헬퍼 ─────────────────────────────────────────────────────────────

    private static Double nodeDouble(JsonNode node, String field) {
        JsonNode v = node.get(field);
        return (v != null && !v.isNull()) ? v.doubleValue() : null;
    }

    private static Double nodeDouble(JsonNode arrayNode, int index) {
        if (!arrayNode.isArray() || index >= arrayNode.size()) return null;
        JsonNode v = arrayNode.get(index);
        return (v != null && !v.isNull()) ? v.doubleValue() : null;
    }

    private static Integer nodeInt(JsonNode node, String field) {
        JsonNode v = node.get(field);
        return (v != null && !v.isNull()) ? v.intValue() : null;
    }

    private static Integer nodeInt(JsonNode arrayNode, int index) {
        if (!arrayNode.isArray() || index >= arrayNode.size()) return null;
        JsonNode v = arrayNode.get(index);
        return (v != null && !v.isNull()) ? v.intValue() : null;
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

    private static long roundKey(double v) {
        return Math.round(v * 10);
    }
}
