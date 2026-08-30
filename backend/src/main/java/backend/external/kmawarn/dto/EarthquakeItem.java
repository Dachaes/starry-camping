package backend.external.kmawarn.dto;

/**
 * 지진 통보 항목.
 *
 * @param magnitude 규모
 * @param location  진앙 위치
 * @param occurredAt 발생 시각
 * @param depth     진원 깊이(km)
 * @param intensity 최대 진도
 * @param remark    참고 사항
 */
public record EarthquakeItem(
    Double magnitude,
    String location,
    String occurredAt,
    Double depth,
    String intensity,
    String remark
) {}
