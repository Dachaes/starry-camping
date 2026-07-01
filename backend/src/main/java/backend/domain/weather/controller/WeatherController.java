package backend.domain.weather.controller;

import backend.common.response.ApiResponse;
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
@Tag(name = "날씨 API", description = "기상청 단기예보 기반 날씨 데이터 (출처: 기상청 VilageFcstInfoService_2.0)")
@RequiredArgsConstructor
public class WeatherController {

    private final WeatherService weatherService;

    @GetMapping("/hourly")
    @Operation(
        summary = "시간별 날씨 조회",
        description = """
            입력한 위치의 현재부터 약 3일간 1시간 단위 날씨를 반환합니다.

            **사용 카테고리:** TMP(기온), SKY(하늘상태), PTY(강수형태), POP(강수확률), REH(습도), WSD(풍속)

            **SKY 코드:** 1=맑음, 3=구름많음, 4=흐림

            **precipTypeCode 코드:** 0=없음, 1=비, 2=비/눈, 3=눈, 4=소나기
            
            **time**: 예보 시각
            
            **temperatureCelsius**: 기온
            
            **precipProbability**: 강수확률 (%). 낮을수록 좋음. 50% 이상이면 별보기 어려움
            
            **humidity**: 상대습도 (%). 낮을수록 대기 투명도가 높아 별보기 좋음. 70% 이상이면 주의
            
            **windSpeedMs**: 풍속 (m/s). 적당한 바람은 미세먼지를 날려 별보기에 유리할 수 있음
            """
    )
    public ApiResponse<List<HourlyWeatherDto>> getHourlyWeather(
        @Parameter(description = "위도", example = "37.5665") @RequestParam double lat,
        @Parameter(description = "경도", example = "126.9780") @RequestParam double lng
    ) {
        return ApiResponse.ok(weatherService.getHourlyForecast(lat, lng));
    }

    @GetMapping("/star-factors")
    @Operation(
        summary = "별보기 기상 요소 조회",
        description = """
            별보기 지수 계산에 필요한 기상 요소만 추출하여 반환합니다.

            **사용 카테고리:** SKY, PTY, POP, REH, WSD

            **별보기 최적 조건**
            - SKY=1 (맑음)
            - PTY=0 (강수 없음)
            - POP 낮을수록 좋음
            - REH 낮을수록 좋음

            이 데이터는 에어코리아(PM10, PM2.5), 천문연구원(월령, 달 밝기) 데이터와 합산하여 최종 별보기 지수를 계산합니다.
            """
    )
    public ApiResponse<List<StarWeatherFactorDto>> getStarWeatherFactors(
        @Parameter(description = "위도", example = "37.5665") @RequestParam double lat,
        @Parameter(description = "경도", example = "126.9780") @RequestParam double lng
    ) {
        return ApiResponse.ok(weatherService.getStarWeatherFactors(lat, lng));
    }
}
