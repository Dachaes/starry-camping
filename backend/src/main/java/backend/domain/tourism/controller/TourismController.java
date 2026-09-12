package backend.domain.tourism.controller;

import backend.common.response.ApiResponse;
import backend.domain.tourism.dto.TourismDto;
import backend.domain.tourism.service.TourismService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/tourism")
@Tag(name = "주변 관광지 API", description = "한국관광공사 국문 관광정보 서비스 기반. 캠핑장 상세 화면의 주변 관광지에서 사용합니다.")
@RequiredArgsConstructor
public class TourismController {

    private final TourismService tourismService;

    private static final int MAX_RADIUS = 50000;
    private static final int MAX_ROWS = 100;

    @GetMapping("/nearby")
    @Operation(
        summary = "주변 관광지 조회",
        description = "위경도 기준 반경 내 관광지를 거리순으로 반환합니다. 숙박·음식점·캠핑장은 제외됩니다."
    )
    public ApiResponse<List<TourismDto>> nearby(
        @Parameter(description = "위도", example = "37.7734") @RequestParam double lat,
        @Parameter(description = "경도", example = "127.4102") @RequestParam double lng,
        @Parameter(description = "반경(m)", example = "10000") @RequestParam(defaultValue = "10000") int radius,
        @Parameter(description = "반환 개수", example = "20") @RequestParam(defaultValue = "20") int numOfRows
    ) {
        return ApiResponse.ok(tourismService.getNearby(
            lat, lng,
            Math.min(radius, MAX_RADIUS),
            Math.min(numOfRows, MAX_ROWS)
        ));
    }
}
