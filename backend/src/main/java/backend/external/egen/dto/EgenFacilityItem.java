package backend.external.egen.dto;

/**
 * E-Gen 위치기반 조회 공통 응답 항목.
 * 응급의료기관/병의원/약국 세 서비스 모두 동일한 필드 구조를 반환한다.
 *
 * @param hpid       기관 ID
 * @param name       기관명 (dutyName)
 * @param addr       주소 (dutyAddr)
 * @param tel        대표 전화 (dutyTel1)
 * @param lat        위도 (wgs84Lat)
 * @param lng        경도 (wgs84Lon)
 * @param distanceKm 요청 좌표로부터의 거리(km, API 제공값)
 */
public record EgenFacilityItem(
    String hpid,
    String name,
    String addr,
    String tel,
    Double lat,
    Double lng,
    Double distanceKm
) {}
