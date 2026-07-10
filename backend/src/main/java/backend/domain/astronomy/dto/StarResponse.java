package backend.domain.astronomy.dto;

import backend.domain.astronomy.entity.AstroStar;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "별 카탈로그 항목")
public record StarResponse(

    @Schema(description = "Hipparcos 항성 ID", example = "32349")
    Integer hipId,

    @Schema(description = "적경(도)", example = "101.287")
    Double raDeg,

    @Schema(description = "적위(도)", example = "-16.716")
    Double decDeg,

    @Schema(description = "겉보기 등급 (낮을수록 밝음)", example = "-1.46")
    Float magnitude,

    @Schema(description = "색 지수 BV (별 색상 표현에 활용)", example = "0.00")
    Float bvIndex,

    @Schema(description = "영문 고유명", example = "Sirius")
    String properName,

    @Schema(description = "한국어 고유명", example = "시리우스")
    String properNameKo

) {
    public static StarResponse from(AstroStar s) {
        return new StarResponse(
            s.getHipId(),
            s.getRaDeg(),
            s.getDecDeg(),
            s.getMagnitude(),
            s.getBvIndex(),
            s.getProperName(),
            s.getProperNameKo()
        );
    }
}
