package backend.domain.astronomy.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "별자리 연결선 그룹 (별자리 코드 기준)")
public record ConstellationLineResponse(

    @Schema(description = "별자리 IAU 코드", example = "ORI")
    String constellationCode,

    @Schema(description = "선 그룹 목록")
    List<LineGroup> lines

) {
    @Schema(description = "단일 연결선 (점들의 순서 집합)")
    public record LineGroup(

        @Schema(description = "선 번호", example = "0")
        int lineNo,

        @Schema(description = "점 목록 (pointNo 순서)")
        List<ConstellationLinePointResponse> points

    ) {}
}
