package backend.external.kma.dto;

import java.util.Map;

/**
 * 전국 격자 응답에서 특정 (nx, ny) 좌표만 추출한 예보 데이터
 */
public record GridPointForecast(
    String date,   // yyyyMMdd
    String time,   // HHmm
    Map<String, Double> values
) {
    public int intValue(String key, int defaultVal) {
        Double v = values.get(key);
        return (v == null || v.isNaN()) ? defaultVal : v.intValue();
    }

    public double doubleValue(String key, double defaultVal) {
        Double v = values.get(key);
        return (v == null || v.isNaN()) ? defaultVal : v;
    }
}
