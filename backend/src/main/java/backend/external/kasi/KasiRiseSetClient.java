package backend.external.kasi;

import backend.external.kasi.dto.RiseSetItem;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.net.URI;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

/**
 * 한국천문연구원 출몰시각 API (RiseSetInfoService/getAreaRiseSetInfo).
 * 날짜별 1회 호출 — MoonService에서 병렬로 처리.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class KasiRiseSetClient {

    private final RestClient restClient;
    private final KasiProperties properties;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    /** 정상 응답이지만 해당 날짜·지역 데이터가 없으면 empty. 통신·인증 오류는 예외. */
    public Optional<RiseSetItem> fetchRiseSet(LocalDate date, String location) {
        URI uri = UriComponentsBuilder.fromUriString(properties.riseSetUrl())
            .queryParam("serviceKey", properties.serviceKey())
            .queryParam("locdate",    date.format(DATE_FMT))
            .queryParam("location",   location)
            .encode()
            .build().toUri();

        byte[] bytes = restClient.get().uri(uri).retrieve().body(byte[].class);
        if (bytes == null) throw new RuntimeException("KASI 출몰시각 API 빈 응답 [" + date + "]");

        Document doc = KasiXmlHelper.parse(bytes);
        KasiXmlHelper.checkErrors(doc);

        NodeList items = doc.getElementsByTagName("item");
        if (items.getLength() == 0) return Optional.empty();

        Element item = (Element) items.item(0);

        // KASI API는 'locatiaon' 오타가 있는 버전도 존재
        String loc = KasiXmlHelper.text(item, "location");
        if (loc == null) loc = KasiXmlHelper.text(item, "locatiaon");
        if (loc == null) loc = location;

        return Optional.of(new RiseSetItem(
            date.toString(),
            loc,
            KasiXmlHelper.normalizeTime(KasiXmlHelper.text(item, "sunrise")),
            KasiXmlHelper.normalizeTime(KasiXmlHelper.text(item, "sunset")),
            KasiXmlHelper.normalizeTime(KasiXmlHelper.text(item, "moonrise")),
            KasiXmlHelper.normalizeTime(KasiXmlHelper.text(item, "moontransit")),
            KasiXmlHelper.normalizeTime(KasiXmlHelper.text(item, "moonset")),
            KasiXmlHelper.normalizeTime(KasiXmlHelper.text(item, "astm")),
            KasiXmlHelper.normalizeTime(KasiXmlHelper.text(item, "aste"))
        ));
    }
}
