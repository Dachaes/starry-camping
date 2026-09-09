package backend.domain.safety.service;

import backend.domain.safety.dto.MedicalFacilityDto;
import backend.domain.safety.dto.MedicalType;
import backend.external.egen.EgenClient;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class SafetyMedicalService {

    private final EgenClient egenClient;
    private final StringRedisTemplate redis;

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final TypeReference<List<MedicalFacilityDto>> LIST_TYPE = new TypeReference<>() {};
    private static final long CACHE_TTL_HOURS = 6;

    /**
     * 위치 기반 주변 의료시설 조회 (Redis 6시간 캐시).
     * E-Gen API가 거리순 정렬 + 거리(km)를 제공하므로 자체 거리 계산은 하지 않는다.
     * ALL 타입은 응급실/병의원/약국을 각각 조회한 뒤 거리순으로 병합한다.
     *
     * @param lat  위도
     * @param lng  경도
     * @param type 시설 구분 (ALL이면 3종 통합)
     * @param size 최대 반환 수
     */
    public List<MedicalFacilityDto> getNearby(double lat, double lng, MedicalType type, int size) {
        // 캐시 키: 소수점 2자리 반올림(≈1km 단위)
        double roundLat = Math.round(lat * 100.0) / 100.0;
        double roundLng = Math.round(lng * 100.0) / 100.0;
        String key = String.format("safety::medical::%s_%s::%s::%d", roundLat, roundLng, type, size);

        try {
            String cached = redis.opsForValue().get(key);
            if (cached != null) return MAPPER.readValue(cached, LIST_TYPE);

            List<MedicalFacilityDto> result = fetchByType(lat, lng, type, size).stream()
                .sorted(Comparator.comparingDouble(
                    d -> d.distanceKm() != null ? d.distanceKm() : Double.MAX_VALUE))
                .limit(size)
                .toList();

            if (!result.isEmpty()) {
                redis.opsForValue().set(key, MAPPER.writeValueAsString(result), Duration.ofHours(CACHE_TTL_HOURS));
            }
            return result;
        } catch (Exception e) {
            log.error("주변 의료시설 조회 실패 [{},{}] type={}: {}", lat, lng, type, e.getMessage());
            return List.of();
        }
    }

    private List<MedicalFacilityDto> fetchByType(double lat, double lng, MedicalType type, int size) {
        return switch (type) {
            case EMERGENCY -> map(egenClient.fetchEmergencyNearby(lat, lng, size), MedicalType.EMERGENCY);
            case HOSPITAL  -> map(egenClient.fetchHospitalNearby(lat, lng, size), MedicalType.HOSPITAL);
            case PHARMACY  -> map(egenClient.fetchPharmacyNearby(lat, lng, size), MedicalType.PHARMACY);
            case ALL -> {
                List<MedicalFacilityDto> merged = new ArrayList<>();
                merged.addAll(map(egenClient.fetchEmergencyNearby(lat, lng, size), MedicalType.EMERGENCY));
                merged.addAll(map(egenClient.fetchHospitalNearby(lat, lng, size), MedicalType.HOSPITAL));
                merged.addAll(map(egenClient.fetchPharmacyNearby(lat, lng, size), MedicalType.PHARMACY));
                yield merged;
            }
        };
    }

    private List<MedicalFacilityDto> map(List<backend.external.egen.dto.EgenFacilityItem> items, MedicalType type) {
        return items.stream().map(i -> MedicalFacilityDto.from(i, type)).toList();
    }
}
