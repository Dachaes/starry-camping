package backend.domain.weather.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "현재 날씨 + 현재 미세먼지 (기상청 단기예보 + Open-Meteo 대기질)")
public record CurrentWeatherDto(

    @Schema(description = "기온 (°C)", example = "25.3")
    Double temperature,

    @Schema(description = "체감온도 (°C, BOM 공식 계산)", example = "26.1")
    Double feelsLike,

    @Schema(description = "날씨 코드 (PTY>0: PTY×10, PTY=0: SKY값)", example = "4")
    Integer weatherCode,

    @Schema(description = "날씨 설명", example = "흐림")
    String weatherDescription,

    @Schema(description = "상대습도 (%)", example = "65")
    Integer humidity,

    @Schema(description = "강수량 (mm, 기상청 격자 API 미제공으로 null)", example = "null")
    Double precipitation,

    @Schema(description = "풍속 (m/s)", example = "3.2")
    Double windSpeed,

    @Schema(description = "풍향", example = "북서풍")
    String windDirection,

    @Schema(description = "PM10 (μg/m³)", example = "35.0")
    Double pm10,

    @Schema(description = "PM2.5 (μg/m³)", example = "15.0")
    Double pm25,

    @Schema(description = "PM10 등급 (좋음/보통/나쁨/매우나쁨)", example = "보통")
    String pm10Grade,

    @Schema(description = "PM2.5 등급 (좋음/보통/나쁨/매우나쁨)", example = "좋음")
    String pm25Grade
) {}
