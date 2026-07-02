package backend.external.kasi;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.net.URI;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

/**
 * 한국천문연구원 월령 API (LunPhInfoService/getLunPhInfo).
 * solDay 생략 시 해당 월 전체 데이터를 한 번에 반환 → 월 1회 호출로 처리.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class KasiMoonAgeClient {

    private final RestClient restClient;
    private final KasiProperties properties;

    public Map<LocalDate, Double> fetchMonthMoonAges(int year, int month) {
        URI uri = UriComponentsBuilder.fromUriString(properties.moonAgeUrl())
            .queryParam("serviceKey", properties.serviceKey())
            .queryParam("solYear",    String.format("%04d", year))
            .queryParam("solMonth",   String.format("%02d", month))
            .queryParam("numOfRows",  40)
            .queryParam("pageNo",     1)
            .encode().build().toUri();

        byte[] bytes = restClient.get().uri(uri).retrieve().body(byte[].class);
        if (bytes == null) throw new RuntimeException("KASI 월령 API 빈 응답 [" + year + "-" + month + "]");

        Document doc = KasiXmlHelper.parse(bytes);
        KasiXmlHelper.checkErrors(doc);

        Map<LocalDate, Double> result = new HashMap<>();
        NodeList items = doc.getElementsByTagName("item");

        for (int i = 0; i < items.getLength(); i++) {
            Node node = items.item(i);
            if (!(node instanceof Element item)) continue;

            String y   = KasiXmlHelper.text(item, "solYear");
            String m   = KasiXmlHelper.text(item, "solMonth");
            String d   = KasiXmlHelper.text(item, "solDay");
            String age = KasiXmlHelper.text(item, "lunAge");
            if (y == null || m == null || d == null || age == null) continue;

            try {
                result.put(
                    LocalDate.of(Integer.parseInt(y), Integer.parseInt(m), Integer.parseInt(d)),
                    Double.parseDouble(age)
                );
            } catch (Exception ignored) {}
        }

        if (result.isEmpty()) {
            throw new RuntimeException(year + "-" + month + " 월령 데이터가 없습니다.");
        }

        log.debug("KASI 월령 조회 완료 [{}-{}]: {}일치", year, month, result.size());
        return result;
    }
}
