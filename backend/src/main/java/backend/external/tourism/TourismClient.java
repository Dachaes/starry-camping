package backend.external.tourism;

import backend.external.tourism.dto.TourismItem;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class TourismClient {

    private final RestClient restClient;
    private final TourismProperties properties;

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final String MOBILE_OS  = "ETC";
    private static final String MOBILE_APP = "StarryCamping";

    /**
     * 위치 기반 관광 정보 조회.
     * @param mapX      경도
     * @param mapY      위도
     * @param radius    반경(m)
     * @param numOfRows 결과 수, 한 페이지 최대 100
     */
    public List<TourismItem> fetchLocationBased(double mapX, double mapY, int radius, int numOfRows) {
        URI uri = UriComponentsBuilder
            .fromUriString(properties.baseUrl() + "/locationBasedList2")
            .queryParam("serviceKey", properties.serviceKey())
            .queryParam("numOfRows",  numOfRows)
            .queryParam("pageNo",     1)
            .queryParam("MobileOS",   MOBILE_OS)
            .queryParam("MobileApp",  MOBILE_APP)
            .queryParam("mapX",       mapX)
            .queryParam("mapY",       mapY)
            .queryParam("radius",     radius)
            .queryParam("arrange",    "E")   // 거리순
            .queryParam("_type",      "json")
            .build(true).toUri();

        log.info("관광정보 API 호출: {}", uri);
        try {
            String body = restClient.get().uri(uri).retrieve().body(String.class);
            return parseItems(body);
        } catch (Exception e) {
            log.error("관광정보 locationBasedList2 호출 실패 [{}]: {}", uri, e.getMessage());
            return List.of();
        }
    }

    private List<TourismItem> parseItems(String body) {
        try {
            JsonNode item = MAPPER.readTree(body)
                .path("response").path("body").path("items").path("item");

            if (item.isArray()) {
                return MAPPER.convertValue(item,
                    MAPPER.getTypeFactory().constructCollectionType(List.class, TourismItem.class));
            } else if (item.isObject()) {
                return List.of(MAPPER.convertValue(item, TourismItem.class));
            }
            // 결과 0건이면 items 가 빈 문자열로 내려옴
            return List.of();
        } catch (Exception e) {
            log.error("관광정보 응답 파싱 실패: {}", e.getMessage());
            return List.of();
        }
    }
}
