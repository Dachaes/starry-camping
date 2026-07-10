package backend.domain.weather.controller;

import backend.common.response.ApiResponse;
import backend.domain.weather.dto.CurrentWeatherDto;
import backend.domain.weather.dto.HourlyWeatherDto;
import backend.domain.weather.dto.StarWeatherFactorDto;
import backend.domain.weather.service.WeatherService;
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
@RequestMapping("/api/v1/weather")
@Tag(name = "날씨 API", description = "기상청 단기예보 기반 현재/시간별 날씨 · 별보기 기상요소 (대기질은 Open-Meteo)")
@RequiredArgsConstructor
public class WeatherController {

    private final WeatherService weatherService;

    @GetMapping("/current")
    @Operation(
        summary = "현재 날씨 + 미세먼지",
        description = """
            기상청 단기예보(격자) 기반 현재 기온·체감·날씨 설명·풍향·풍속·습도 +
            Open-Meteo 미세먼지 PM10/PM2.5 수치·등급을 한 번에 반환합니다.

            기상청 격자 API와 Open-Meteo 대기질 API를 병렬로 호출하여 응답 시간을 최소화합니다.
            강수량(mm)은 기상청 격자 API 미제공으로 null 반환됩니다.
            """
    )
    public ApiResponse<CurrentWeatherDto> getCurrentWeather(
        @Parameter(description = "위도", example = "37.5665") @RequestParam double lat,
        @Parameter(description = "경도", example = "126.9780") @RequestParam double lng
    ) {
        return ApiResponse.ok(weatherService.getCurrentWeather(lat, lng));
    }

    @GetMapping("/hourly")
    @Operation(
        summary = "시간별 날씨",
        description = """
            기상청 단기예보(격자) 기반 1시간 단위 날씨 예보입니다.

            **날씨 코드**
            - PTY(강수형태) 우선: 10=비, 20=비/눈, 30=눈, 40=소나기
            - PTY 없을 때 SKY(하늘상태): 1=맑음, 3=구름많음, 4=흐림

            `days` 파라미터로 1~3일치 선택 가능 (기본값 3일 = 72시간).
            기상청 단기예보 특성상 65시간 이후 슬롯은 결측 가능.
            """
    )
    public ApiResponse<List<HourlyWeatherDto>> getHourlyWeather(
        @Parameter(description = "위도", example = "37.5665") @RequestParam double lat,
        @Parameter(description = "경도", example = "126.9780") @RequestParam double lng,
        @Parameter(description = "예보 일수 (1~7)", example = "3")
        @RequestParam(defaultValue = "3") int days
    ) {
        return ApiResponse.ok(weatherService.getHourlyForecast(lat, lng, Math.clamp(days, 1, 7)));
    }

    @GetMapping("/star-factors")
    @Operation(
        summary = "별보기 기상 요소 (기상청)",
        description = """
            별보기 지수 계산에 필요한 기상청 단기예보 기상 요소 (SKY, PTY, POP, REH, WSD).

            **별보기 최적 조건**
            - SKY=1 (맑음), PTY=0 (강수 없음)
            - POP 낮을수록, REH 낮을수록 좋음
            """
    )
    public ApiResponse<List<StarWeatherFactorDto>> getStarWeatherFactors(
        @Parameter(description = "위도", example = "37.5665") @RequestParam double lat,
        @Parameter(description = "경도", example = "126.9780") @RequestParam double lng
    ) {
        return ApiResponse.ok(weatherService.getStarWeatherFactors(lat, lng));
    }
}
