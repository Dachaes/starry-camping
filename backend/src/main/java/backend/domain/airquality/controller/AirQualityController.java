package backend.domain.airquality.controller;

import backend.common.response.ApiResponse;
import backend.domain.airquality.dto.AirQualityDto;
import backend.domain.airquality.dto.HourlyAirQualityDto;
import backend.domain.airquality.service.AirQualityService;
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
@RequestMapping("/api/v1/air-quality")
@Tag(name = "대기질 API", description = "Open-Meteo 실시간 미세먼지 (PM10, PM2.5)")
@RequiredArgsConstructor
public class AirQualityController {

    private final AirQualityService airQualityService;

    @GetMapping
    @Operation(
        summary = "현재 미세먼지",
        description = """
            현재 시각 기준 PM10·PM2.5 수치와 등급을 반환합니다.

            **등급 기준**
            - PM10: ≤30 좋음 / ≤80 보통 / ≤150 나쁨 / 초과 매우나쁨
            - PM2.5: ≤15 좋음 / ≤35 보통 / ≤75 나쁨 / 초과 매우나쁨

            **캐시:** 30분
            """
    )
    public ApiResponse<AirQualityDto> getAirQuality(
        @Parameter(description = "위도", example = "37.5665") @RequestParam double lat,
        @Parameter(description = "경도", example = "126.9780") @RequestParam double lng
    ) {
        return ApiResponse.ok(airQualityService.getAirQuality(lat, lng));
    }

    @GetMapping("/hourly")
    @Operation(
        summary = "시간별 미세먼지",
        description = """
            1시간 단위 PM10·PM2.5 예보입니다.
            `days` 파라미터로 1~7일치 선택 가능 (기본값 3일 = 72시간).
            """
    )
    public ApiResponse<List<HourlyAirQualityDto>> getHourlyAirQuality(
        @Parameter(description = "위도", example = "37.5665") @RequestParam double lat,
        @Parameter(description = "경도", example = "126.9780") @RequestParam double lng,
        @Parameter(description = "예보 일수 (1~7)", example = "3")
        @RequestParam(defaultValue = "3") int days
    ) {
        return ApiResponse.ok(airQualityService.getHourlyAirQuality(lat, lng, Math.clamp(days, 1, 7)));
    }
}
