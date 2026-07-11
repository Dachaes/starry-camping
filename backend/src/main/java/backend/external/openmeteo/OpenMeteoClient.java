package backend.external.openmeteo;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.concurrent.Semaphore;

@Slf4j
@Component
@RequiredArgsConstructor
public class OpenMeteoClient {

    private final RestClient restClient;
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static final String WEATHER_API = "https://api.open-meteo.com/v1/forecast";
    private static final String AIR_API     = "https://air-quality-api.open-meteo.com/v1/air-quality";
    private static final String USER_AGENT  = "starry-camping-weather/1.0";

    // Open-Meteo 무료 티어: 동시 요청 수 제한
    private static final Semaphore CONCURRENCY = new Semaphore(5);

    public JsonNode fetchWeather(double lat, double lng, int days) {
        URI uri = UriComponentsBuilder.fromUriString(WEATHER_API)
            .queryParam("latitude",           lat)
            .queryParam("longitude",          lng)
            .queryParam("timezone",           "Asia/Seoul")
            .queryParam("forecast_days",      days)
            .queryParam("temperature_unit",   "celsius")
            .queryParam("wind_speed_unit",    "ms")
            .queryParam("precipitation_unit", "mm")
            .queryParam("current",
                "temperature_2m,relative_humidity_2m,apparent_temperature," +
                "precipitation,weather_code,wind_speed_10m,wind_direction_10m,cloud_cover")
            .queryParam("hourly",
                "temperature_2m,relative_humidity_2m,precipitation_probability," +
                "precipitation,weather_code,wind_speed_10m,wind_direction_10m")
            .build(true).toUri();

        return call(uri, "날씨");
    }

    public JsonNode fetchAirQuality(double lat, double lng, int days) {
        URI uri = UriComponentsBuilder.fromUriString(AIR_API)
            .queryParam("latitude",      lat)
            .queryParam("longitude",     lng)
            .queryParam("timezone",      "Asia/Seoul")
            .queryParam("forecast_days", days)
            .queryParam("current",       "pm10,pm2_5")
            .queryParam("hourly",        "pm10,pm2_5")
            .build(true).toUri();

        return call(uri, "대기질");
    }

    private JsonNode call(URI uri, String label) {
        try {
            CONCURRENCY.acquire();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return MAPPER.createObjectNode();
        }
        try {
            String body = restClient.get().uri(uri)
                .header("User-Agent", USER_AGENT)
                .retrieve().body(String.class);
            if (body == null) return MAPPER.createObjectNode();
            return MAPPER.readTree(body);
        } catch (Exception e) {
            log.error("Open-Meteo {} API 호출 실패: {}", label, e.getMessage());
            return MAPPER.createObjectNode();
        } finally {
            CONCURRENCY.release();
        }
    }
}
