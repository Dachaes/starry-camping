package backend.domain.wellness.service;

import backend.domain.wellness.dto.WellnessDto;
import backend.external.wellness.WellnessClient;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class WellnessService {

    private final WellnessClient wellnessClient;
    private final StringRedisTemplate redis;

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final TypeReference<List<WellnessDto>> LIST_TYPE = new TypeReference<>() {};
    private static final long CACHE_TTL_HOURS = 6;

    /**
     * 위치 기반 웰니스 관광지 조회 (Redis 6시간 캐시).
     * @param lat      위도
     * @param lng      경도
     * @param radius   반경(m), 기본 5000, 최대 20000
     * @param numOfRows 반환 수
     */
    public List<WellnessDto> getNearby(double lat, double lng, int radius, int numOfRows) {
        // 캐시 키: 소수점 2자리 반올림(≈1km 단위)
        double roundLat = Math.round(lat * 100.0) / 100.0;
        double roundLng = Math.round(lng * 100.0) / 100.0;
        String key = String.format("wellness::nearby::%s_%s::%d::%d", roundLat, roundLng, radius, numOfRows);

        try {
            String cached = redis.opsForValue().get(key);
            if (cached != null) return MAPPER.readValue(cached, LIST_TYPE);

            List<WellnessDto> result = wellnessClient
                .fetchLocationBased(lng, lat, radius, numOfRows)  // API는 mapX=경도, mapY=위도
                .stream()
                .map(WellnessDto::from)
                .toList();

            redis.opsForValue().set(key, MAPPER.writeValueAsString(result), CACHE_TTL_HOURS, TimeUnit.HOURS);
            return result;
        } catch (Exception e) {
            log.error("웰니스 관광 조회 실패 [{},{}]: {}", lat, lng, e.getMessage());
            return List.of();
        }
    }
}
