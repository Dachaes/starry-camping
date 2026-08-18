package backend.domain.safety.controller;

import backend.common.response.ApiResponse;
import backend.domain.safety.dto.MedicalFacilityDto;
import backend.domain.safety.dto.MedicalType;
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
}
