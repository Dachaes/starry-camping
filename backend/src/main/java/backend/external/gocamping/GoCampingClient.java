package backend.external.gocamping;

import backend.external.gocamping.dto.CampingImageItem;
import backend.external.gocamping.dto.CampingItem;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class GoCampingClient {

    private final RestClient restClient;
    private final GoCampingProperties properties;

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final int PAGE_SIZE  = 1000;
    // imageList 한 페이지 수. 20으로 두면 사진 많은 캠핑장이 잘린다 (실측 최대 49장)
    private static final int IMAGE_ROWS = 100;
    private static final String MOBILE_OS  = "ETC";
    private static final String MOBILE_APP = "StarryCamping";

    /** 전체 캠핑장 기본 정보 조회 (페이지네이션 자동 처리) */
    public List<CampingItem> fetchAllCampings() {
        List<CampingItem> result = new ArrayList<>();
        int pageNo = 1;

        while (true) {
            URI uri = buildUri("/basedList", pageNo, PAGE_SIZE, null);
            String body;
            try {
                body = restClient.get().uri(uri).retrieve().body(String.class);
            } catch (Exception e) {
                log.error("고캠핑 basedList 요청 실패 [page={}]: {}", pageNo, e.getMessage());
                break;
            }

            List<CampingItem> page = parseItems(body, CampingItem.class);
            if (page.isEmpty()) break;
            result.addAll(page);

            int totalCount = parseTotalCount(body);
            log.info("고캠핑 basedList page={} 수신: {}개 / 전체 {}개", pageNo, result.size(), totalCount);
            if (result.size() >= totalCount) break;
            pageNo++;
        }

        log.info("고캠핑 전체 수신 완료: {}개", result.size());
        return result;
    }

    /** 특정 캠핑장 이미지 조회 */
    public List<CampingImageItem> fetchImages(String contentId) {
        URI uri = buildUri("/imageList", 1, IMAGE_ROWS, contentId);
        try {
            String body = restClient.get().uri(uri).retrieve().body(String.class);
            return parseItems(body, CampingImageItem.class);
        } catch (Exception e) {
            log.warn("고캠핑 이미지 조회 실패 [contentId={}]: {}", contentId, e.getMessage());
            return List.of();
        }
    }

    // ── 내부 헬퍼 ─────────────────────────────────────────────────────────

    private URI buildUri(String path, int pageNo, int numOfRows, String contentId) {
        UriComponentsBuilder builder = UriComponentsBuilder
            .fromUriString(properties.baseUrl() + path)
            .queryParam("serviceKey", properties.serviceKey())
            .queryParam("numOfRows", numOfRows)
            .queryParam("pageNo", pageNo)
            .queryParam("MobileOS", MOBILE_OS)
            .queryParam("MobileApp", MOBILE_APP)
            .queryParam("_type", "json");

        if (contentId != null) builder.queryParam("contentId", contentId);

        // build(true) = 이미 인코딩된 serviceKey가 재인코딩되지 않도록
        return builder.build(true).toUri();
    }

    /**
     * data.go.kr 응답에서 items.item 파싱.
     * - 결과 0건: items가 "" 또는 null → empty list
     * - 결과 1건: item이 배열이 아닌 객체로 올 수 있음 → 단건 처리
     * - 결과 N건: item이 배열
     */
    private <T> List<T> parseItems(String body, Class<T> clazz) {
        try {
            JsonNode root  = MAPPER.readTree(body);
            JsonNode item  = root.path("response").path("body").path("items").path("item");

            if (item.isArray()) {
                return MAPPER.convertValue(
                    item,
                    MAPPER.getTypeFactory().constructCollectionType(List.class, clazz)
                );
            } else if (item.isObject()) {
                return List.of(MAPPER.convertValue(item, clazz));
            }
            return List.of();
        } catch (Exception e) {
            log.error("고캠핑 응답 파싱 실패: {}", e.getMessage());
            return List.of();
        }
    }

    private int parseTotalCount(String body) {
        try {
            return MAPPER.readTree(body)
                .path("response").path("body").path("totalCount").asInt(0);
        } catch (Exception e) {
            return 0;
        }
    }
}
