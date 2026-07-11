package backend.domain.astronomy.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

@Schema(description = "앱 초기화용 통합 천문 카탈로그")
public record AstronomyCatalogResponse(

    @Schema(description = "카탈로그 버전", example = "1")
    String version,

    @Schema(description = "생성 시각 (UTC ISO-8601)")
    Instant generatedAt,

    @Schema(description = "전체 별자리 목록 (88개, 콘텐츠 포함)")
    List<ConstellationDetailResponse> constellations,

    @Schema(description = "별 카탈로그")
    List<StarResponse> stars,

    @Schema(description = "별자리 연결선")
    List<ConstellationLineResponse> constellationLines

) {}
