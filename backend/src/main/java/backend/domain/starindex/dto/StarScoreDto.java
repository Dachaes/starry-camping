package backend.domain.starindex.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "캠핑장 하나의 별 보기 지수 요약. 요소별 상세 없이 총점과 등급만 담습니다.")
public record StarScoreDto(

    @Schema(description = "총점 0~100", example = "73.8")
    double score,

    @Schema(description = "등급. 최상/좋음/보통/나쁨/매우나쁨", example = "좋음")
    String grade

) {}
