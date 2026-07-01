package backend.domain.weather.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "시간별 날씨 정보")
public record HourlyWeatherDto(

    @Schema(description = "예보 날짜 (yyyyMMdd)", example = "20240601")
    String date,

    @Schema(description = "예보 시각 (HHmm)", example = "1800")
    String time,

    @Schema(description = "기온 (°C)", example = "18")
    Integer temperatureCelsius,

    @Schema(description = "하늘상태 코드 (1=맑음, 3=구름많음, 4=흐림)", example = "1")
    Integer skyCode,

    @Schema(description = "하늘상태 설명", example = "맑음")
    String skyDescription,

    @Schema(description = "강수형태 코드 (0=없음, 1=비, 2=비/눈, 3=눈, 4=소나기)", example = "0")
    Integer precipTypeCode,

    @Schema(description = "강수형태 설명", example = "없음")
    String precipTypeDescription,

    @Schema(description = "강수확률 (%)", example = "10")
    Integer precipProbability,

    @Schema(description = "습도 (%)", example = "56")
    Integer humidity,

    @Schema(description = "풍속 (m/s)", example = "2.1")
    Double windSpeedMs

) {}
