package backend.external.egen;

import backend.external.egen.dto.EgenFacilityItem;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * 국립중앙의료원 E-Gen 위치기반 의료시설 조회 클라이언트 (XML 응답).
 * 세 서비스 모두 위경도 기준 가까운 순 정렬 + distance(km)를 반환한다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EgenClient {

    private final RestClient restClient;
    private final EgenProperties properties;

    private static final String EMERGENCY_PATH = "/ErmctInfoInqireService/getEgytLcinfoInqire";
    private static final String HOSPITAL_PATH  = "/HsptlAsembySearchService/getHsptlMdcncLcinfoInqire";
    private static final String PHARMACY_PATH  = "/ErmctInsttInfoInqireService/getParmacyLcinfoInqire";

    /** 주변 응급의료기관 (응급실) */
    public List<EgenFacilityItem> fetchEmergencyNearby(double lat, double lng, int numOfRows) {
        return fetch(EMERGENCY_PATH, lat, lng, numOfRows);
    }

    /** 주변 병·의원 */
    public List<EgenFacilityItem> fetchHospitalNearby(double lat, double lng, int numOfRows) {
        return fetch(HOSPITAL_PATH, lat, lng, numOfRows);
    }

    /** 주변 약국 */
    public List<EgenFacilityItem> fetchPharmacyNearby(double lat, double lng, int numOfRows) {
        return fetch(PHARMACY_PATH, lat, lng, numOfRows);
    }

    private List<EgenFacilityItem> fetch(String path, double lat, double lng, int numOfRows) {
        URI uri = UriComponentsBuilder
            .fromUriString(properties.baseUrl() + path)
            .queryParam("serviceKey", properties.serviceKey())
            .queryParam("WGS84_LAT", lat)
            .queryParam("WGS84_LON", lng)
            .queryParam("pageNo",    1)
            .queryParam("numOfRows", numOfRows)
            .build(true).toUri();

        log.info("E-Gen API 호출: {}", path);
        try {
            byte[] body = restClient.get().uri(uri).retrieve().body(byte[].class);
            return parseItems(body);
        } catch (Exception e) {
            log.error("E-Gen 호출 실패 [{}]: {}", path, e.getMessage());
            return List.of();
        }
    }

    private List<EgenFacilityItem> parseItems(byte[] body) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        Document doc = factory.newDocumentBuilder().parse(new ByteArrayInputStream(body));

        checkErrors(doc, body);

        NodeList items = doc.getElementsByTagName("item");
        List<EgenFacilityItem> result = new ArrayList<>(items.getLength());
        for (int i = 0; i < items.getLength(); i++) {
            Element el = (Element) items.item(i);
            result.add(new EgenFacilityItem(
                text(el, "hpid"),
                text(el, "dutyName"),
                text(el, "dutyAddr"),
                text(el, "dutyTel1"),
                parseDouble(text(el, "wgs84Lat"), text(el, "latitude")),
                parseDouble(text(el, "wgs84Lon"), text(el, "longitude")),
                parseDouble(text(el, "distance"), null)
            ));
        }
        return result;
    }

    private void checkErrors(Document doc, byte[] body) {
        // data.go.kr 게이트웨이 오류 (키 미등록·트래픽 초과 등)
        String authMsg = firstText(doc, "returnAuthMsg");
        if (authMsg != null) throw new RuntimeException("E-Gen 인증 오류: " + authMsg);

        String code = firstText(doc, "resultCode");
        if (code != null && !"00".equals(code)) {
            String msg = firstText(doc, "resultMsg");
            throw new RuntimeException("E-Gen API 오류: " + code + (msg != null ? " " + msg : ""));
        }
        if (code == null) {
            String preview = new String(body, StandardCharsets.UTF_8);
            throw new RuntimeException("E-Gen 응답 형식 인식 불가: "
                + preview.substring(0, Math.min(200, preview.length())));
        }
    }

    private static String firstText(Document doc, String tag) {
        NodeList nodes = doc.getElementsByTagName(tag);
        if (nodes.getLength() == 0) return null;
        String t = nodes.item(0).getTextContent();
        return (t == null || t.isBlank()) ? null : t.trim();
    }

    private static String text(Element el, String tag) {
        NodeList nodes = el.getElementsByTagName(tag);
        if (nodes.getLength() == 0) return null;
        String t = nodes.item(0).getTextContent();
        return (t == null || t.isBlank()) ? null : t.trim();
    }

    // 서비스에 따라 좌표 태그명이 다른 경우가 있어 대체 태그까지 시도
    private static Double parseDouble(String primary, String fallback) {
        String v = primary != null ? primary : fallback;
        if (v == null) return null;
        try {
            return Double.parseDouble(v);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
