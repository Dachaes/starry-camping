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
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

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
    /** data.go.kr 정상 응답 코드 */
    private static final String SUCCESS_CODE = "0000";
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

    /**
     * 특정 캠핑장 이미지 조회.
     * "사진 0장"과 "호출 실패"를 구분해야 해서 실패는 삼키지 않고 예외로 올림.
     * 호출하는 쪽에서 재시도 여부를 판단할 수 있어야 하기 때문.
     */
    public List<CampingImageItem> fetchImages(String contentId) {
        URI uri = buildUri("/imageList", 1, IMAGE_ROWS, contentId);
        String body = restClient.get().uri(uri).retrieve().body(String.class);

        // data.go.kr은 HTTP 200으로 응답하면서 본문에 에러코드를 담아 보냄.
        // 정상 0건은 resultCode 0000 + items "" 로 오므로 갈라냄.
        String resultCode = readResultCode(body);
        if (!SUCCESS_CODE.equals(resultCode)) {
            throw new IllegalStateException(
                "고캠핑 imageList 응답 오류 [contentId=%s, resultCode=%s]".formatted(contentId, resultCode));
        }

        return removeMissing(contentId, parseItems(body, CampingImageItem.class));
    }

    /**
     * 고캠핑 목록에는 이미 지워진 사진 주소가 섞여 올 때가 있음 (실측: 한 캠핑장 24장 중 18장이 404).
     * 저장하기 전에 실제로 열리는지 확인해서 없는 사진만 뺌.
     * 404·410만 확실히 없는 것으로 보고, 연결 실패·시간 초과는 판단을 미루고 남겨 둠.
     * 네트워크 문제로 전부 빠지면 "사진 0장" 마커가 잘못 남기 때문.
     */
    private List<CampingImageItem> removeMissing(String contentId, List<CampingImageItem> items) {
        if (items.isEmpty()) return items;

        List<CampingImageItem> alive = new ArrayList<>();
        // 사진이 수십 장이라 한 장씩 확인하면 느려서 동시에 확인
        try (ExecutorService pool = Executors.newVirtualThreadPerTaskExecutor()) {
            List<CompletableFuture<Boolean>> checks = items.stream()
                .map(item -> CompletableFuture.supplyAsync(() -> isMissing(item.getImageUrl()), pool))
                .toList();

            for (int i = 0; i < items.size(); i++) {
                if (!checks.get(i).join()) alive.add(items.get(i));
            }
        }

        int removed = items.size() - alive.size();
        if (removed > 0) {
            log.info("고캠핑 사진 주소 확인 [contentId={}]: {}장 중 {}장 없음", contentId, items.size(), removed);
        }
        return alive;
    }

    /** 주소가 확실히 없는 사진인지. 판단할 수 없으면 false */
    private boolean isMissing(String url) {
        if (url == null || url.isBlank()) return true;

        try {
            int status = restClient.head()
                .uri(URI.create(url))
                .exchange((request, response) -> response.getStatusCode().value());
            return status == 404 || status == 410;
        } catch (Exception e) {
            return false;
        }
    }

    /** 응답 헤더의 resultCode. 본문을 읽을 수 없으면 null */
    private String readResultCode(String body) {
        try {
            return MAPPER.readTree(body).path("response").path("header").path("resultCode").asText(null);
        } catch (Exception e) {
            return null;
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
