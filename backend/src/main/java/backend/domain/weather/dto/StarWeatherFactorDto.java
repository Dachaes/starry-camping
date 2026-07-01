package backend.domain.weather.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "별보기 지수 계산용 기상 요소 (시간별)")
public record StarWeatherFactorDto(

    @Schema(description = "예보 날짜 (yyyyMMdd)", example = "20240601")
    String date,

    @Schema(description = "예보 시각 (HHmm)", example = "2100")
    String time,

    @Schema(description = "하늘상태 코드 (1=맑음이 최적, 4=흐림이 최악)", example = "1")
    Integer skyCode,

    @Schema(description = "하늘상태 설명", example = "맑음")
    String skyDescription,

    @Schema(description = "강수형태 코드 (0=없음이 최적)", example = "0")
    Integer precipTypeCode,

    @Schema(description = "강수확률 (%) — 낮을수록 별보기 좋음", example = "10")
    Integer precipProbability,

    @Schema(description = "습도 (%) — 낮을수록 별보기 좋음", example = "40")
    Integer humidity,

    @Schema(description = "풍속 (m/s)", example = "2.1")
    Double windSpeedMs

) {}
