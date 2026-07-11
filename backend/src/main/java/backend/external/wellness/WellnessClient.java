package backend.external.wellness;

import backend.external.wellness.dto.WellnessItem;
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
public class WellnessClient {

    private final RestClient restClient;
    private final WellnessProperties properties;

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final String MOBILE_OS  = "ETC";
    private static final String MOBILE_APP = "StarryCamping";

    /**
     * 위치 기반 웰니스 관광 정보 조회.
     * @param mapX     경도
     * @param mapY     위도
     * @param radius   반경(m), 최대 20000
     * @param numOfRows 결과 수
     */
    public List<WellnessItem> fetchLocationBased(double mapX, double mapY, int radius, int numOfRows) {
        URI uri = UriComponentsBuilder
            .fromUriString(properties.baseUrl() + "/locationBasedList")
            .queryParam("serviceKey",  properties.serviceKey())
            .queryParam("numOfRows",   numOfRows)
            .queryParam("pageNo",      1)
            .queryParam("MobileOS",    MOBILE_OS)
            .queryParam("MobileApp",   MOBILE_APP)
            .queryParam("langDivCd",   "KOR")
            .queryParam("mapX",        mapX)
            .queryParam("mapY",        mapY)
            .queryParam("radius",      radius)
            .queryParam("arrange",     "E")   // 거리순
            .queryParam("_type",       "json")
            .build(true).toUri();

        log.info("웰니스 API 호출: {}", uri);
        try {
            String body = restClient.get().uri(uri).retrieve().body(String.class);
            log.debug("웰니스 API 응답: {}", body != null ? body.substring(0, Math.min(300, body.length())) : "null");
            return parseItems(body);
        } catch (Exception e) {
            log.error("웰니스 locationBasedList 호출 실패 [{}]: {}", uri, e.getMessage());
            return List.of();
        }
    }

    private List<WellnessItem> parseItems(String body) {
        try {
            JsonNode item = MAPPER.readTree(body)
                .path("response").path("body").path("items").path("item");

            if (item.isArray()) {
                return MAPPER.convertValue(item,
                    MAPPER.getTypeFactory().constructCollectionType(List.class, WellnessItem.class));
            } else if (item.isObject()) {
                return List.of(MAPPER.convertValue(item, WellnessItem.class));
            }
            return List.of();
        } catch (Exception e) {
            log.error("웰니스 응답 파싱 실패: {}", e.getMessage());
            return List.of();
        }
    }
}
