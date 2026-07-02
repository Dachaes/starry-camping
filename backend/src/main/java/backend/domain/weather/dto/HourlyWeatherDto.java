package backend.domain.weather.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "시간별 날씨 (Open-Meteo). KST 기준 1시간 단위")
public record HourlyWeatherDto(

    @Schema(description = "예보 시각 (KST, ISO 8601)", example = "2026-07-02T14:00")
    String dateTime,

    @Schema(description = "WMO 날씨 코드", example = "0")
    Integer weatherCode,

    @Schema(description = "날씨 설명", example = "맑음")
    String weatherDescription,

    @Schema(description = "기온 (°C)", example = "27.5")
    Double temperature,

    @Schema(description = "상대습도 (%)", example = "60")
    Integer humidity,

    @Schema(description = "강수확률 (%)", example = "10")
    Integer precipProbability,

    @Schema(description = "강수량 (mm)", example = "0.0")
    Double precipitation,

    @Schema(description = "풍속 (m/s)", example = "2.1")
    Double windSpeed,

    @Schema(description = "풍향", example = "남서풍")
    String windDirection
) {}
