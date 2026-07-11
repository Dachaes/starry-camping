package backend.domain.wellness.controller;

import backend.domain.wellness.dto.WellnessDto;
import backend.domain.wellness.service.WellnessService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "주변관광정보" +
        "", description = "주변관광정보 API (웰니스)")
@RestController
@RequestMapping("/api/v1/wellness")
@RequiredArgsConstructor
public class WellnessController {

    private final WellnessService wellnessService;

    @Operation(summary = "주변 웰니스 관광지 조회",
        description = "위경도 기준 반경 내 웰니스 관광 정보를 거리순으로 반환합니다.")
    @GetMapping
    public List<WellnessDto> getNearby(
        @RequestParam double lat,
        @RequestParam double lng,
        @RequestParam(defaultValue = "5000")  int radius,
        @RequestParam(defaultValue = "20")    int numOfRows
    ) {
        if (radius > 20000) radius = 20000;
        if (numOfRows > 100) numOfRows = 100;
        return wellnessService.getNearby(lat, lng, radius, numOfRows);
    }
}
