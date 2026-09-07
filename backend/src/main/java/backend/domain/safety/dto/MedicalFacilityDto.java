package backend.domain.safety.dto;

import backend.external.egen.dto.EgenFacilityItem;

/**
 * 주변 의료시설 응답 DTO.
 *
 * @param type       시설 구분 (EMERGENCY / HOSPITAL / PHARMACY)
 * @param name       기관명
 * @param addr       주소
 * @param tel        전화번호
 * @param lat        위도 (지도 마커용)
 * @param lng        경도 (지도 마커용)
 * @param distanceKm 요청 좌표로부터의 거리(km)
 */
public record MedicalFacilityDto(
    MedicalType type,
    String name,
    String addr,
    String tel,
    Double lat,
    Double lng,
    Double distanceKm
) {
    public static MedicalFacilityDto from(EgenFacilityItem item, MedicalType type) {
        return new MedicalFacilityDto(
            type, item.name(), item.addr(), item.tel(),
            item.lat(), item.lng(), item.distanceKm()
        );
    }
}
