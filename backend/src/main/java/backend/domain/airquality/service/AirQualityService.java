package backend.domain.airquality.service;

import backend.domain.airquality.dto.AirQualityDto;
import backend.domain.airquality.dto.HourlyAirQualityDto;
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

@Slf4j
@Service
@RequiredArgsConstructor
public class AirQualityService {

    private final OpenMeteoClient   openMeteoClient;
    private final StringRedisTemplate redisTemplate;

    @Value("${airquality.cache.ttl-minutes:30}")
    private long ttlMinutes;

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final ZoneId KST = ZoneId.of("Asia/Seoul");

    // ── 현재 대기질 ───────────────────────────────────────────────────────────

    public AirQualityDto getAirQuality(double lat, double lng) {
        String key = "openMeteo::air::" + roundKey(lat) + "_" + roundKey(lng);

        try {
            String cached = redisTemplate.opsForValue().get(key);
            if (cached != null) {
                return MAPPER.readValue(cached, AirQualityDto.class);
            }
        } catch (Exception e) {
            log.warn("대기질 캐시 조회 실패: {}", e.getMessage());
        }

        JsonNode air     = openMeteoClient.fetchAirQuality(lat, lng, 1);
        JsonNode current = air.path("current");

        Double pm10 = nodeDouble(current, "pm10");
        Double pm25 = nodeDouble(current, "pm2_5");

        if (pm10 == null || pm25 == null) {
            JsonNode hourly = air.path("hourly");
            int idx = nearestHourlyIndex(hourly.path("time"));
            if (pm10 == null) pm10 = nodeDouble(hourly.path("pm10"), idx);
            if (pm25 == null) pm25 = nodeDouble(hourly.path("pm2_5"), idx);
        }

        AirQualityDto dto = new AirQualityDto(
            pm10, pm25,
            AirQualityDto.pm10Grade(pm10),
            AirQualityDto.pm25Grade(pm25)
        );

        try {
            redisTemplate.opsForValue().set(key, MAPPER.writeValueAsString(dto),
                Duration.ofMinutes(ttlMinutes));
        } catch (Exception e) {
            log.warn("대기질 캐시 저장 실패: {}", e.getMessage());
        }

        return dto;
    }

    // ── 시간별 대기질 ─────────────────────────────────────────────────────────

    public List<HourlyAirQualityDto> getHourlyAirQuality(double lat, double lng, int days) {
        String key = "openMeteo::airHourly::" + days + "::" + roundKey(lat) + "_" + roundKey(lng);

        try {
            String cached = redisTemplate.opsForValue().get(key);
            if (cached != null) {
                return MAPPER.readValue(cached, new TypeReference<>() {});
            }
        } catch (Exception e) {
            log.warn("시간별 대기질 캐시 조회 실패: {}", e.getMessage());
        }

        JsonNode air    = openMeteoClient.fetchAirQuality(lat, lng, days);
        JsonNode hourly = air.path("hourly");

        JsonNode times  = hourly.path("time");
        JsonNode pm10s  = hourly.path("pm10");
        JsonNode pm25s  = hourly.path("pm2_5");

        List<HourlyAirQualityDto> result = new ArrayList<>(times.size());
        for (int i = 0; i < times.size(); i++) {
            Double pm10 = nodeDouble(pm10s, i);
            Double pm25 = nodeDouble(pm25s, i);
            result.add(new HourlyAirQualityDto(
                times.get(i).asText(),
                pm10, pm25,
                AirQualityDto.pm10Grade(pm10),
                AirQualityDto.pm25Grade(pm25)
            ));
        }

        try {
            redisTemplate.opsForValue().set(key, MAPPER.writeValueAsString(result),
                Duration.ofMinutes(ttlMinutes));
        } catch (Exception e) {
            log.warn("시간별 대기질 캐시 저장 실패: {}", e.getMessage());
        }

        return result;
    }

    // ── JSON / 시간 헬퍼 ──────────────────────────────────────────────────────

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

    private static long roundKey(double v) {
        return Math.round(v * 10);
    }
}
