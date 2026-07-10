package backend.domain.lightpollution.controller;

import backend.common.response.ApiResponse;
import backend.domain.lightpollution.dto.LightPollutionDto;
import backend.domain.lightpollution.service.LightPollutionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

@RestController
@RequestMapping("/api/v1/light-pollution")
@Tag(name = "빛 공해 API", description = "Bortle Scale 기반 빛 공해 등급 조회 (DB 사전 적재 데이터)")
@RequiredArgsConstructor
public class LightPollutionController {

    private final LightPollutionService lightPollutionService;

    @GetMapping
    @Operation(
        summary = "빛 공해 등급 조회",
        description = """
            위경도를 기상청 격자(nx, ny)로 변환 후 DB에서 Bortle 등급과 MPSAS를 반환합니다.

            **Bortle Scale**
            - 1: 극도의 어둠 (별하늘 최상급) — MPSAS ≥ 21.99
            - 2: 아주 어두운 하늘              — MPSAS ≥ 21.89
            - 3: 시골 어두운 하늘              — MPSAS ≥ 21.69
            - 4: 농촌/교외 경계                — MPSAS ≥ 20.49
            - 5: 교외 하늘                     — MPSAS ≥ 19.50
            - 6: 밝은 교외                     — MPSAS ≥ 18.94
            - 7: 교외/도시 경계                — MPSAS ≥ 18.38
            - 8: 도시 하늘                     — MPSAS ≥ 17.80
            - 9: 밝은 도심                     — MPSAS < 17.80

            **MPSAS**: 밤하늘 밝기 (등급/arcsec², 높을수록 어두운 하늘)

            **격자 단위**: 기상청 LCC 격자 3단위 반올림 (약 15km), Python 수집 스크립트와 동일 기준
            """
    )
    public ApiResponse<LightPollutionDto> getLightPollution(
        @Parameter(description = "위도", example = "37.5665") @RequestParam double lat,
        @Parameter(description = "경도", example = "126.9780") @RequestParam double lng
    ) {
        return ApiResponse.ok(lightPollutionService.getByLatLng(lat, lng));
    }

    @GetMapping(value = "/tile/{z}/{x}/{y}", produces = MediaType.IMAGE_PNG_VALUE)
    @Operation(
        summary = "빛공해 타일 PNG",
        description = "OSMDroid/Leaflet 오버레이용 256×256 PNG 타일. Bortle 등급을 IDW 보간 후 색상화."
    )
    public ResponseEntity<byte[]> getTile(
        @PathVariable int z,
        @PathVariable int x,
        @PathVariable int y
    ) throws IOException {
        byte[] png = lightPollutionService.generateTile(z, x, y);
        return ResponseEntity.ok()
            .contentType(MediaType.IMAGE_PNG)
            .header(HttpHeaders.CACHE_CONTROL, "public, max-age=86400")
            .body(png);
    }
}
