package backend.domain.astronomy.controller;

import backend.common.response.ApiResponse;
import backend.domain.astronomy.dto.*;
import backend.domain.astronomy.service.AstronomyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/astronomy")
@Tag(name = "별자리 카탈로그 API", description = "astro_* 테이블 기반 별자리·별·연결선 조회. 앱 초기화 시 /catalog 엔드포인트를 사용하세요.")
@RequiredArgsConstructor
public class AstronomyController {

    private final AstronomyService astronomyService;

    @GetMapping("/constellations")
    @Operation(
        summary = "전체 별자리 목록",
        description = "IAU 기준 88개 별자리 목록을 반환합니다. 주요 별자리(featured=true)인 경우 계절·월 정보를 포함합니다."
    )
    public ApiResponse<List<ConstellationResponse>> getAllConstellations() {
        return ApiResponse.ok(astronomyService.getAllConstellations());
    }

    @GetMapping("/constellations/featured")
    @Operation(
        summary = "주요 별자리 목록",
        description = "한국에서 관측하기 좋은 주요 별자리 21개를 반환합니다. 설명·관측 팁·오디오 URL을 포함합니다."
    )
    public ApiResponse<List<ConstellationDetailResponse>> getFeaturedConstellations() {
        return ApiResponse.ok(astronomyService.getFeaturedConstellations());
    }

    @GetMapping("/constellations/{code}")
    @Operation(
        summary = "별자리 상세 조회",
        description = "3자리 IAU 코드로 별자리 상세 정보를 조회합니다. 대소문자 무관. 존재하지 않으면 404를 반환합니다."
    )
    public ApiResponse<ConstellationDetailResponse> getConstellationDetail(
        @Parameter(description = "IAU 3자리 코드 (대소문자 무관)", example = "ORI")
        @PathVariable String code
    ) {
        return ApiResponse.ok(astronomyService.getConstellationDetail(code));
    }

    @GetMapping("/stars")
    @Operation(
        summary = "별 카탈로그 조회",
        description = "maxMagnitude 이하의 별을 등급 오름차순으로 반환합니다. 기본값 6.0 (나안 한계 등급)."
    )
    public ApiResponse<List<StarResponse>> getStars(
        @Parameter(description = "최대 겉보기 등급 (낮을수록 밝음)", example = "6.0")
        @RequestParam(defaultValue = "6.0") float maxMagnitude
    ) {
        return ApiResponse.ok(astronomyService.getStars(maxMagnitude));
    }

    @GetMapping("/constellation-lines")
    @Operation(
        summary = "별자리 연결선 조회",
        description = "전체 별자리 연결선 좌표를 별자리 코드·선 번호·점 번호 순으로 정렬하여 반환합니다."
    )
    public ApiResponse<List<ConstellationLineResponse>> getConstellationLines() {
        return ApiResponse.ok(astronomyService.getConstellationLines());
    }

    @GetMapping("/catalog")
    @Operation(
        summary = "앱 초기화용 통합 카탈로그",
        description = """
            별자리·별·연결선을 한 번에 내려받는 통합 API입니다.

            **응답 크기:** 약 수 MB (GZIP 압축 적용)

            **캐시:** Redis 24시간 캐시 적용. 앱에서는 Room DB에 저장 후 재사용을 권장합니다.

            **권장 흐름:** Room에 캐시 있으면 즉시 사용 → 백그라운드에서 version 비교 → 변경 시 재다운로드
            """
    )
    public ApiResponse<AstronomyCatalogResponse> getCatalog(
        @Parameter(description = "최대 겉보기 등급. 기본 6.0 (나안 한계)", example = "6.0")
        @RequestParam(defaultValue = "6.0") float maxMagnitude
    ) {
        return ApiResponse.ok(astronomyService.getCatalog(maxMagnitude));
    }
}
