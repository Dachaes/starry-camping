package backend.domain.tourism.service;

import backend.domain.tourism.dto.TourismDto;
import backend.external.tourism.TourismClient;
import backend.external.tourism.dto.TourismItem;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class TourismService {

    private final TourismClient tourismClient;
    private final StringRedisTemplate redis;

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final TypeReference<List<TourismDto>> LIST_TYPE = new TypeReference<>() {};
    private static final long CACHE_TTL_HOURS = 6;

    /** 숙박(32)·음식점(39)은 주변 관광지로 쓰지 않음 */
    private static final Set<String> EXCLUDED_TYPES = Set.of("32", "39");

    /** 야영장·오토캠핑장. 캠핑장 목록은 따로 있어 중복이라 뺌 */
    private static final Set<String> EXCLUDED_CAT3 = Set.of("A03021700");

    /** 걸러낸 뒤에도 개수가 남도록 넉넉히 받는다. 한 페이지 최대 100 */
    private static final int FETCH_ROWS = 100;

    /**
     * 위치 기반 주변 관광지 조회 (Redis 6시간 캐시).
     * @param lat       위도
     * @param lng       경도
     * @param radius    반경(m)
     * @param numOfRows 반환 수
     */
    public List<TourismDto> getNearby(double lat, double lng, int radius, int numOfRows) {
        // 캐시 키: 소수점 2자리 반올림(≈1km 단위)
        double roundLat = Math.round(lat * 100.0) / 100.0;
        double roundLng = Math.round(lng * 100.0) / 100.0;
        String key = String.format("tourism::nearby::%s_%s::%d", roundLat, roundLng, radius);

        try {
            String cached = redis.opsForValue().get(key);
            if (cached != null) return limit(MAPPER.readValue(cached, LIST_TYPE), numOfRows);

            List<TourismDto> result = tourismClient
                .fetchLocationBased(lng, lat, radius, FETCH_ROWS)   // API는 mapX=경도, mapY=위도
                .stream()
                .filter(TourismService::isDisplayable)
                .map(TourismDto::from)
                .toList();

            redis.opsForValue().set(key, MAPPER.writeValueAsString(result), CACHE_TTL_HOURS, TimeUnit.HOURS);
            return limit(result, numOfRows);
        } catch (Exception e) {
            log.error("주변 관광지 조회 실패 [{},{}]: {}", lat, lng, e.getMessage());
            return List.of();
        }
    }

    private static boolean isDisplayable(TourismItem item) {
        return !EXCLUDED_TYPES.contains(item.getContentTypeId())
            && !EXCLUDED_CAT3.contains(item.getCat3());
    }

    private static List<TourismDto> limit(List<TourismDto> items, int numOfRows) {
        return items.size() <= numOfRows ? items : items.subList(0, numOfRows);
    }
}
