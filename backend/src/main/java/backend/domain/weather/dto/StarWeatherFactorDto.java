package backend.domain.weather.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "별보기 지수 계산에 사용하는 시간별 기상 요소. SKY·PTY·POP·REH·WSD·TMP 6개 카테고리를 제공하며, 프론트엔드에서 별보기 최적/주의/불가 등급을 산출하는 데 사용합니다.")
public record StarWeatherFactorDto(

    @Schema(description = "예보 날짜. 형식: yyyyMMdd (예: 20260701 → 2026년 7월 1일)", example = "20260701")
    String date,

    @Schema(description = "예보 시각. 형식: HHmm (예: 2100 → 밤 9시)", example = "2100")
    String time,

    @Schema(description = "기온 (°C). 별보기 쾌적 온도 범위 계산에 활용", example = "18")
    Integer temperatureCelsius,

    @Schema(description = "하늘상태 코드. 1=맑음(최적) / 3=구름많음(주의) / 4=흐림(불가)", example = "1")
    Integer skyCode,

    @Schema(description = "하늘상태 텍스트 설명 (skyCode를 사람이 읽을 수 있는 형태로 변환)", example = "맑음")
    String skyDescription,

    @Schema(description = "강수형태 코드. 0=없음(최적) / 1=비 / 2=비·눈 / 3=눈 / 4=소나기. 0이 아니면 별보기 불가", example = "0")
    Integer precipTypeCode,

    @Schema(description = "강수형태 텍스트 설명 (precipTypeCode를 사람이 읽을 수 있는 형태로 변환)", example = "없음")
    String precipTypeDescription,

    @Schema(description = "강수확률 (%). 낮을수록 좋음. 50% 이상이면 별보기 어려움", example = "10")
    Integer precipProbability,

    @Schema(description = "상대습도 (%). 낮을수록 대기 투명도가 높아 별보기 좋음. 70% 이상이면 주의", example = "40")
    Integer humidity,

    @Schema(description = "풍속 (m/s). 적당한 바람은 미세먼지를 날려 별보기에 유리할 수 있음", example = "2.1")
    Double windSpeedMs

) {}
