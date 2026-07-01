package backend.domain.weather.service;

import backend.common.util.GeoUtil;
import backend.domain.weather.dto.HourlyWeatherDto;
import backend.domain.weather.dto.StarWeatherFactorDto;
import backend.external.kma.KmaClient;
import backend.external.kma.dto.GridPointForecast;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class WeatherService {

    private final KmaClient kmaClient;

    // nx/ny를 이 단위로 반올림 → 인접 격자를 묶어 Redis 캐시 히트율 향상
    // 3 = 약 15km 단위 (5km 격자 × 3), 하루 API 한도 20,000건 기준 최적값
    @Value("${weather.cache.grid-round:3}")
    private int gridRound;

    /** 시간별 날씨 조회 — 24시간 (화면 1, 3용) */
    public List<HourlyWeatherDto> getHourlyForecast(double lat, double lng) {
        int[] grid = roundedGrid(lat, lng);
        return kmaClient.getWeatherGrid(grid[0], grid[1])
            .stream().map(this::toHourlyDto).toList();
    }

    /** 별보기 기상 요소 조회 — 12시간 (화면 4용) */
    public List<StarWeatherFactorDto> getStarWeatherFactors(double lat, double lng) {
        int[] grid = roundedGrid(lat, lng);
        return kmaClient.getWeatherGrid(grid[0], grid[1])
            .stream().limit(12).map(this::toStarDto).toList();
    }

    // 격자를 gridRound 단위로 반올림하여 캐시 키 충돌 유도
    private int[] roundedGrid(double lat, double lng) {
        int[] g = GeoUtil.latLngToNxNy(lat, lng);
        return new int[]{
            (int) Math.round((double) g[0] / gridRound) * gridRound,
            (int) Math.round((double) g[1] / gridRound) * gridRound
        };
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
        int pty = f.intValue("PTY", 0);
        return new StarWeatherFactorDto(
            f.date(), f.time(),
            f.intValue("TMP", 0),
            sky, skyDesc(sky),
            pty, ptyDesc(pty),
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
