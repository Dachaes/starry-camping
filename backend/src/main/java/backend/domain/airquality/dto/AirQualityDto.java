package backend.domain.airquality.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "현재 대기질 (Open-Meteo air-quality)")
public record AirQualityDto(

    @Schema(description = "PM10 (μg/m³)", example = "35.0")
    Double pm10,

    @Schema(description = "PM2.5 (μg/m³)", example = "15.0")
    Double pm25,

    @Schema(description = "PM10 등급 (좋음/보통/나쁨/매우나쁨)", example = "보통")
    String pm10Grade,

    @Schema(description = "PM2.5 등급 (좋음/보통/나쁨/매우나쁨)", example = "좋음")
    String pm25Grade
) {
    public static String pm10Grade(Double v) {
        if (v == null) return null;
        if (v <= 30)  return "좋음";
        if (v <= 80)  return "보통";
        if (v <= 150) return "나쁨";
        return "매우나쁨";
    }

    public static String pm25Grade(Double v) {
        if (v == null) return null;
        if (v <= 15) return "좋음";
        if (v <= 35) return "보통";
        if (v <= 75) return "나쁨";
        return "매우나쁨";
    }
}
