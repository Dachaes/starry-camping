package backend.domain.weather.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "시간별 날씨 (기상청 단기예보). KST 기준 1시간 단위, 최대 3일(72h)")
public record HourlyWeatherDto(

    @Schema(description = "예보 시각 (KST, ISO 8601)", example = "2026-07-09T14:00")
    String dateTime,

    @Schema(description = "날씨 코드 (PTY>0: PTY×10, PTY=0: SKY값)", example = "1")
    Integer weatherCode,

    @Schema(description = "날씨 설명", example = "맑음")
    String weatherDescription,

    @Schema(description = "기온 (°C)", example = "27.5")
    Double temperature,

    @Schema(description = "상대습도 (%)", example = "60")
    Integer humidity,

    @Schema(description = "강수확률 (%)", example = "10")
    Integer precipProbability,

    @Schema(description = "강수량 (mm, 기상청 격자 API 미제공으로 null)", example = "null")
    Double precipitation,

    @Schema(description = "풍속 (m/s)", example = "2.1")
    Double windSpeed,

    @Schema(description = "풍향", example = "남서풍")
    String windDirection
) {}
