package backend.external.forestfire.dto;

/**
 * 산불위험지수 항목.
 *
 * @param regionName  지역명
 * @param dangerIndex 산불위험지수 (0~100)
 * @param analyzedAt  분석 일자
 */
public record ForestFireItem(String regionName, Double dangerIndex, String analyzedAt) {}
