package backend.domain.airquality.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "시간별 미세먼지 (Open-Meteo). KST 기준 1시간 단위")
public record HourlyAirQualityDto(

    @Schema(description = "시각 (KST, ISO 8601)", example = "2026-07-02T14:00")
    String dateTime,

    @Schema(description = "PM10 (μg/m³)", example = "35.0")
    Double pm10,

    @Schema(description = "PM2.5 (μg/m³)", example = "15.0")
    Double pm25,

    @Schema(description = "PM10 등급", example = "보통")
    String pm10Grade,

    @Schema(description = "PM2.5 등급", example = "좋음")
    String pm25Grade
) {}
