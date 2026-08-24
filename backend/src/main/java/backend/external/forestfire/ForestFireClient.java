package backend.external.forestfire;

import backend.common.util.XmlUtil;
import backend.external.forestfire.dto.ForestFireItem;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import java.net.URI;
import java.util.List;

/**
 * 산림청 국립산림과학원 산불위험예보 조회 클라이언트 (data.go.kr, XML 응답).
 * 시도 단위 오퍼레이션을 사용하며, 원본은 3시간 간격(02·05·08…23시)으로 갱신된다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ForestFireClient {

    private final RestClient restClient;
    private final ForestFireProperties properties;

    private static final String SIDO_PATH = "/forestPointListSidoSearchV2";

    /**
     * 시도 코드(2자리) 기준 산불위험지수 조회.
     * @return 조회 성공 시 목록(자료가 없으면 빈 목록), 조회 실패 시 null
     */
    public List<ForestFireItem> fetchDangerIndex(String areaCode) {
        URI uri = UriComponentsBuilder
            .fromUriString(properties.baseUrl() + SIDO_PATH)
            .queryParam("ServiceKey", properties.serviceKey())   // 명세상 대문자 S
            .queryParam("pageNo",     1)
            .queryParam("numOfRows",  10)
            .queryParam("_type",      "xml")
            .queryParam("localAreas", areaCode)
            .queryParam("excludeForecast", 1)                    // 72시간 예보(d1~d4) 제외
            .build(true).toUri();

        try {
            byte[] body = restClient.get().uri(uri).retrieve().body(byte[].class);
            Document doc = XmlUtil.parse(body);
            XmlUtil.checkDataGoKrHeader(doc, body, "산불위험예보");

            // 이 서비스는 item 래핑 없이 평면 응답을 주는 경우가 있어 루트로 폴백한다
            List<Element> elements = XmlUtil.items(doc);
            if (elements.isEmpty()) elements = List.of(doc.getDocumentElement());

            return elements.stream()
                .map(el -> new ForestFireItem(
                    XmlUtil.textAny(el, "doname", "sigun", "areaName"),
                    XmlUtil.toDouble(XmlUtil.textAny(el, "meanavg", "maxi")),
                    XmlUtil.textAny(el, "analdate", "analDate")
                ))
                .filter(f -> f.dangerIndex() != null)
                .toList();
        } catch (Exception e) {
            log.warn("산불위험예보 조회 실패 [area={}]: {}", areaCode, e.getMessage());
            return null;
        }
    }
}
