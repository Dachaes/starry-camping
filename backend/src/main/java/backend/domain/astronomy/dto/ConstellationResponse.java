package backend.domain.astronomy.dto;

import backend.domain.astronomy.entity.AstroConstellation;
import backend.domain.astronomy.entity.AstroConstellationContent;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Arrays;
import java.util.List;

@Schema(description = "별자리 목록 항목")
public record ConstellationResponse(

    @Schema(description = "IAU 3자리 코드", example = "ORI")
    String code,

    @Schema(description = "한국어 이름", example = "오리온자리")
    String koreanName,

    @Schema(description = "영문 이름", example = "Orion")
    String englishName,

    @Schema(description = "관측 최적 계절", example = "WINTER")
    String bestSeason,

    @Schema(description = "관측 최적 월 목록", example = "[12, 1, 2]")
    List<Integer> bestMonths,

    @Schema(description = "주요 별자리 여부")
    boolean featured

) {
    public static ConstellationResponse from(AstroConstellation c, AstroConstellationContent content) {
        String bestSeason = null;
        List<Integer> bestMonths = List.of();
        boolean featured = false;

        if (content != null) {
            bestSeason = content.getBestSeason();
            if (content.getBestMonths() != null) {
                bestMonths = Arrays.stream(content.getBestMonths())
                    .map(Short::intValue)
                    .toList();
            }
            featured = Boolean.TRUE.equals(content.getFeatured());
        }

        return new ConstellationResponse(
            c.getCode(),
            c.getKoreanName(),
            c.getEnglishName(),
            bestSeason,
            bestMonths,
            featured
        );
    }
}
