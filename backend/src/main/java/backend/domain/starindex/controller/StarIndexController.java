package backend.domain.starindex.controller;

import backend.domain.starindex.dto.StarIndexDto;
import backend.domain.starindex.dto.StarRankDto;
import backend.domain.starindex.service.StarIndexService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Star Index", description = "별보기 지수 API")
@RestController
@RequestMapping("/api/v1/star-index")
@RequiredArgsConstructor
public class StarIndexController {

    private final StarIndexService starIndexService;

    @Operation(summary = "단일 지점 별보기 지수",
        description = """
            위경도 기준 현재 별보기 지수(0~100)를 반환합니다.

            **가중치:** 구름량 35% · 빛공해 25% · 달밝기 15% · 날씨 10% · 습도 8% · 미세먼지 7%

            **등급:** 최상(80+) / 좋음(65+) / 보통(50+) / 나쁨(35+) / 매우나쁨
            """)
    @GetMapping
    public StarIndexDto get(
        @RequestParam double lat,
        @RequestParam double lng
    ) {
        return starIndexService.calculate(lat, lng);
    }

    @Operation(summary = "전국 별보기 지수 TOP N",
        description = """
            전국 캠핑장 중 별보기 지수가 높은 순으로 최대 50개를 반환합니다.

            **알고리즘:**
            1. 빛공해(DB) + 달밝기(DB)로 상위 200개 1차 필터 (API 0회)
            2. 200개를 0.5°(≈55km) 격자로 묶어 20~30개 격자만 날씨 API 호출
            3. 날씨 결과는 Redis에 1시간 캐시 → 이후 요청은 즉시 반환
            """)
    @GetMapping("/top")
    public List<StarRankDto> top(
        @RequestParam(defaultValue = "20") int n
    ) {
        return starIndexService.topLocations(n);
    }
}
