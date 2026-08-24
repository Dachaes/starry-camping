package backend.domain.safety.controller;

import backend.common.response.ApiResponse;
import backend.domain.safety.dto.GuideCategory;
import backend.domain.safety.dto.MedicalFacilityDto;
import backend.domain.safety.dto.MedicalType;
import backend.domain.safety.dto.SafetyAlertDto;
import backend.domain.safety.dto.SafetyGuideDto;
import backend.domain.safety.service.SafetyAlertService;
import backend.domain.safety.service.SafetyGuideService;
import backend.domain.safety.service.SafetyMedicalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/safety")
@Tag(name = "안전 API", description = "국립중앙의료원 E-Gen 기반 주변 의료시설 등 안전·긴급 대피 정보를 제공합니다.")
@RequiredArgsConstructor
public class SafetyController {

    private final SafetyMedicalService safetyMedicalService;
    private final SafetyGuideService safetyGuideService;
    private final SafetyAlertService safetyAlertService;

    @GetMapping("/medical/nearby")
    @Operation(
        summary = "주변 의료시설 조회 (위치 기반)",
        description = """
            위도/경도 기준 주변 의료시설을 거리 오름차순으로 반환합니다.

            **데이터 소스:** 국립중앙의료원 E-Gen (응급의료기관 / 병·의원 / 약국 위치기반 조회)

            **type:** ALL(통합) · EMERGENCY(응급실) · HOSPITAL(병·의원) · PHARMACY(약국)

            **활용:** 안전 페이지의 주변 의료 시설 리스트, 주변 안전 시설 지도 마커
            """
    )
    public ApiResponse<List<MedicalFacilityDto>> medicalNearby(
        @Parameter(description = "위도", example = "37.7734") @RequestParam double lat,
        @Parameter(description = "경도", example = "127.4102") @RequestParam double lng,
        @Parameter(description = "시설 구분") @RequestParam(defaultValue = "ALL") MedicalType type,
        @Parameter(description = "최대 반환 수", example = "20") @RequestParam(defaultValue = "20") int size
    ) {
        if (size > 50) size = 50;
        return ApiResponse.ok(safetyMedicalService.getNearby(lat, lng, type, size));
    }

    @GetMapping("/guides")
    @Operation(
        summary = "캠핑 안전 가이드·행동요령 조회",
        description = """
            캠핑 안전 콘텐츠를 카드 목록으로 반환합니다. 서버 내장 콘텐츠라 파라미터 없이 항상 동일하게 응답합니다.

            **category:** GUIDE(안전 가이드) · ACTION(행동 요령) · 생략 시 전체

            **출처:** 소방청·원주소방서 자료 기반 항목은 응답의 source 필드에 출처가 담깁니다. 화면에 함께 표기해 주세요.

            **활용:** 안전 페이지의 가로 카드 영역
            """
    )
    public ApiResponse<List<SafetyGuideDto>> guides(
        @Parameter(description = "콘텐츠 구분 (생략 시 전체)") @RequestParam(required = false) GuideCategory category
    ) {
        return ApiResponse.ok(safetyGuideService.getGuides(category));
    }

    @GetMapping("/alerts")
    @Operation(
        summary = "재난·기상 정보 조회 (위치 기반)",
        description = """
            위경도가 속한 광역시도의 기상특보·지진·산불위험 정보를 카드 목록으로 반환합니다.

            **데이터 소스:** 기상청 기상특보/지진정보 조회서비스, 산림청 산불위험예보

            **level:** INFO(관심) · CAUTION(주의) · WARNING(경계) · DANGER(심각) — 출처가 달라도 4단계로 정규화되어 배지 색상에 그대로 쓸 수 있습니다.

            **주의:** 특보가 없으면 해당 카드는 반환되지 않습니다. 한 출처가 실패해도 나머지는 정상 반환됩니다.

            **활용:** 안전 페이지의 재난·기상 정보 영역
            """
    )
    public ApiResponse<List<SafetyAlertDto>> alerts(
        @Parameter(description = "위도", example = "37.7734") @RequestParam double lat,
        @Parameter(description = "경도", example = "127.4102") @RequestParam double lng
    ) {
        return ApiResponse.ok(safetyAlertService.getAlerts(lat, lng));
    }
}
