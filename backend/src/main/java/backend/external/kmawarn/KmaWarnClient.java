package backend.external.kmawarn;

import backend.common.util.XmlUtil;
import backend.external.kmawarn.dto.EarthquakeItem;
import backend.external.kmawarn.dto.WeatherWarningItem;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;
import org.w3c.dom.Document;

import java.net.URI;
import java.util.List;

/**
 * 기상청 기상특보·지진정보 조회 클라이언트 (data.go.kr, XML 응답).
 * 서비스별로 태그명이 조금씩 달라 XmlUtil.textAny로 후보 태그를 순차 조회한다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class KmaWarnClient {

    private final RestClient restClient;
    private final KmaWarnProperties properties;

    private static final String WARN_PATH = "/WthrWrnInfoService/getWthrWrnList";
    private static final String EQK_PATH  = "/EqkInfoService/getEqkMsg";

    /**
     * 지점번호 기준 기상특보 발표 목록 (최신순).
     * @return 조회 성공 시 목록(특보가 없으면 빈 목록), 조회 실패 시 null
     */
    public List<WeatherWarningItem> fetchWarnings(String stnId, int numOfRows) {
        URI uri = UriComponentsBuilder
            .fromUriString(properties.baseUrl() + WARN_PATH)
            .queryParam("serviceKey", properties.serviceKey())
            .queryParam("pageNo",     1)
            .queryParam("numOfRows",  numOfRows)
            .queryParam("dataType",   "XML")
            .queryParam("stnId",      stnId)
            .build(true).toUri();

        try {
            byte[] body = restClient.get().uri(uri).retrieve().body(byte[].class);
            Document doc = XmlUtil.parse(body);
            XmlUtil.checkDataGoKrHeader(doc, body, "기상특보");

            return XmlUtil.items(doc).stream()
                .map(el -> new WeatherWarningItem(
                    XmlUtil.textAny(el, "title", "t2", "warnVar"),
                    XmlUtil.textAny(el, "tmFc", "tmSeq"),
                    XmlUtil.text(el, "stnId"),
                    XmlUtil.textAny(el, "other", "t3", "cmd")
                ))
                .filter(w -> w.title() != null)
                .toList();
        } catch (Exception e) {
            log.warn("기상특보 조회 실패 [stnId={}]: {}", stnId, e.getMessage());
            return null;
        }
    }

    /**
     * 기간 내 지진 통보 목록 (yyyyMMdd).
     * @return 조회 성공 시 목록(지진이 없으면 빈 목록), 조회 실패 시 null
     */
    public List<EarthquakeItem> fetchEarthquakes(String fromYmd, String toYmd, int numOfRows) {
        URI uri = UriComponentsBuilder
            .fromUriString(properties.baseUrl() + EQK_PATH)
            .queryParam("serviceKey", properties.serviceKey())
            .queryParam("pageNo",     1)
            .queryParam("numOfRows",  numOfRows)
            .queryParam("dataType",   "XML")
            .queryParam("fromTmFc",   fromYmd)
            .queryParam("toTmFc",     toYmd)
            .build(true).toUri();

        try {
            byte[] body = restClient.get().uri(uri).retrieve().body(byte[].class);
            Document doc = XmlUtil.parse(body);
            XmlUtil.checkDataGoKrHeader(doc, body, "지진정보");

            return XmlUtil.items(doc).stream()
                .map(el -> new EarthquakeItem(
                    XmlUtil.toDouble(XmlUtil.textAny(el, "mt", "magMl")),
                    XmlUtil.textAny(el, "loc", "location"),
                    XmlUtil.textAny(el, "tmEqk", "tmFc"),
                    XmlUtil.toDouble(XmlUtil.textAny(el, "dep", "depth")),
                    XmlUtil.textAny(el, "inT", "intensity"),
                    XmlUtil.textAny(el, "rem", "remark")
                ))
                .toList();
        } catch (Exception e) {
            log.warn("지진정보 조회 실패 [{}~{}]: {}", fromYmd, toYmd, e.getMessage());
            return null;
        }
    }
}
