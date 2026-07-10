package backend.domain.astronomy.dto;

import backend.domain.astronomy.entity.AstroConstellationLinePoint;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "별자리 연결선 점 좌표")
public record ConstellationLinePointResponse(

    @Schema(description = "점 순서 번호", example = "0")
    int pointNo,

    @Schema(description = "Hipparcos 항성 ID (null 가능)", example = "27989")
    Integer hipId,

    @Schema(description = "적경(도)", example = "88.793")
    Double raDeg,

    @Schema(description = "적위(도)", example = "7.407")
    Double decDeg

) {
    public static ConstellationLinePointResponse from(AstroConstellationLinePoint p) {
        return new ConstellationLinePointResponse(p.getPointNo(), p.getHipId(), p.getRaDeg(), p.getDecDeg());
    }
}
