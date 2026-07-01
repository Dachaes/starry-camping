package backend.domain.weather.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "시간별 날씨 정보. 기상청 단기예보(VilageFcstInfoService_2.0) 기반으로 현재 시각부터 최대 24시간 후까지 1시간 단위로 제공합니다.")
public record HourlyWeatherDto(

    @Schema(description = "예보 날짜. 형식: yyyyMMdd (예: 20260701 → 2026년 7월 1일)", example = "20260701")
    String date,

    @Schema(description = "예보 시각. 형식: HHmm (예: 1800 → 오후 6시)", example = "1800")
    String time,

    @Schema(description = "기온 (°C). 기상청 TMP 카테고리", example = "18")
    Integer temperatureCelsius,

    @Schema(description = "하늘상태 코드 (기상청 SKY 카테고리). 1=맑음 / 3=구름많음 / 4=흐림", example = "1")
    Integer skyCode,

    @Schema(description = "하늘상태 텍스트 설명 (skyCode를 사람이 읽을 수 있는 형태로 변환)", example = "맑음")
    String skyDescription,

    @Schema(description = "강수형태 코드 (기상청 PTY 카테고리). 0=없음 / 1=비 / 2=비·눈 / 3=눈 / 4=소나기", example = "0")
    Integer precipTypeCode,

    @Schema(description = "강수형태 텍스트 설명 (precipTypeCode를 사람이 읽을 수 있는 형태로 변환)", example = "없음")
    String precipTypeDescription,

    @Schema(description = "강수확률 (%). 기상청 POP 카테고리. 0~100 사이 값", example = "10")
    Integer precipProbability,

    @Schema(description = "상대습도 (%). 기상청 REH 카테고리. 0~100 사이 값", example = "56")
    Integer humidity,

    @Schema(description = "풍속 (m/s). 기상청 WSD 카테고리. 소수점 한 자리", example = "2.1")
    Double windSpeedMs

) {}
