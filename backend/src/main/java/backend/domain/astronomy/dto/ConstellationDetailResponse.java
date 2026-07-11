package backend.domain.astronomy.dto;

import backend.domain.astronomy.entity.AstroConstellation;
import backend.domain.astronomy.entity.AstroConstellationContent;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Arrays;
import java.util.List;

@Schema(description = "별자리 상세 정보 (콘텐츠 포함)")
public record ConstellationDetailResponse(

    @Schema(description = "IAU 3자리 코드", example = "ORI")
    String code,

    @Schema(description = "한국어 이름", example = "오리온자리")
    String koreanName,

    @Schema(description = "영문 이름", example = "Orion")
    String englishName,

    @Schema(description = "라틴어 이름", example = "Orion")
    String latinName,

    @Schema(description = "관측 최적 계절", example = "WINTER")
    String bestSeason,

    @Schema(description = "관측 최적 월 목록", example = "[12, 1, 2]")
    List<Integer> bestMonths,

    @Schema(description = "한국어 설명")
    String descriptionKo,

    @Schema(description = "한국어 관측 팁")
    String observationTipKo,

    @Schema(description = "오디오 가이드 URL")
    String audioUrl,

    @Schema(description = "주요 별자리 여부")
    boolean featured,

    @Schema(description = "레이블 표시용 적경(도)", example = "83.82")
    Double labelRaDeg,

    @Schema(description = "레이블 표시용 적위(도)", example = "5.39")
    Double labelDecDeg

) {
    public static ConstellationDetailResponse from(AstroConstellation c, AstroConstellationContent content) {
        String bestSeason = null;
        List<Integer> bestMonths = List.of();
        String descriptionKo = null;
        String observationTipKo = null;
        String audioUrl = null;
        boolean featured = false;

        if (content != null) {
            bestSeason = content.getBestSeason();
            if (content.getBestMonths() != null) {
                bestMonths = Arrays.stream(content.getBestMonths())
                    .map(Short::intValue)
                    .toList();
            }
            descriptionKo = content.getDescriptionKo();
            observationTipKo = content.getObservationTipKo();
            audioUrl = content.getAudioUrl();
            featured = Boolean.TRUE.equals(content.getFeatured());
        }

        return new ConstellationDetailResponse(
            c.getCode(),
            c.getKoreanName(),
            c.getEnglishName(),
            c.getLatinName(),
            bestSeason,
            bestMonths,
            descriptionKo,
            observationTipKo,
            audioUrl,
            featured,
            c.getLabelRaDeg(),
            c.getLabelDecDeg()
        );
    }
}
