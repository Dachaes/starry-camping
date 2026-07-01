package backend.domain.weather.service;

import backend.common.util.GeoUtil;
import backend.domain.weather.dto.HourlyWeatherDto;
import backend.domain.weather.dto.StarWeatherFactorDto;
import backend.external.kma.KmaClient;
import backend.external.kma.dto.GridPointForecast;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class WeatherService {

    private final KmaClient kmaClient;

    /** 시간별 날씨 조회 — 24시간 (화면 1, 3용) */
    public List<HourlyWeatherDto> getHourlyForecast(double lat, double lng) {
        int[] grid = GeoUtil.latLngToNxNy(lat, lng);
        List<GridPointForecast> forecasts = kmaClient.getShortForecast(grid[0], grid[1], KmaClient.HOURLY_VARS, 24);
        return forecasts.stream().map(this::toHourlyDto).toList();
    }

    /** 별보기 기상 요소 조회 — 12시간 (화면 4용) */
    public List<StarWeatherFactorDto> getStarWeatherFactors(double lat, double lng) {
        int[] grid = GeoUtil.latLngToNxNy(lat, lng);
        List<GridPointForecast> forecasts = kmaClient.getShortForecast(grid[0], grid[1], KmaClient.STAR_VARS, 12);
        return forecasts.stream().map(this::toStarDto).toList();
    }

    private HourlyWeatherDto toHourlyDto(GridPointForecast f) {
        int sky = f.intValue("SKY", 1);
        int pty = f.intValue("PTY", 0);
        return new HourlyWeatherDto(
            f.date(), f.time(),
            f.intValue("TMP", 0),
            sky, skyDesc(sky),
            pty, ptyDesc(pty),
            f.intValue("POP", 0),
            f.intValue("REH", 0),
            f.doubleValue("WSD", 0.0)
        );
    }

    private StarWeatherFactorDto toStarDto(GridPointForecast f) {
        int sky = f.intValue("SKY", 1);
        return new StarWeatherFactorDto(
            f.date(), f.time(),
            sky, skyDesc(sky),
            f.intValue("PTY", 0),
            f.intValue("POP", 0),
            f.intValue("REH", 0),
            f.doubleValue("WSD", 0.0)
        );
    }

    private String skyDesc(int code) {
        return switch (code) {
            case 1 -> "맑음";
            case 3 -> "구름많음";
            case 4 -> "흐림";
            default -> "알수없음";
        };
    }

    private String ptyDesc(int code) {
        return switch (code) {
            case 0 -> "없음";
            case 1 -> "비";
            case 2 -> "비/눈";
            case 3 -> "눈";
            case 4 -> "소나기";
            default -> "알수없음";
        };
    }
}
