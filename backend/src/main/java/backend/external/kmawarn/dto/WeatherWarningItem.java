package backend.external.kmawarn.dto;

/**
 * 기상특보 발표 항목.
 *
 * @param title 특보 제목 (예: "[기상특보] 호우주의보 - 경기북부")
 * @param tmFc  발표 시각 (yyyyMMddHHmm)
 * @param stnId 발표 지점번호
 * @param other 부가 설명
 */
public record WeatherWarningItem(String title, String tmFc, String stnId, String other) {}
