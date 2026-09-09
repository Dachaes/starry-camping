package backend.common.util;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * data.go.kr 계열 XML 응답 파싱 공통 유틸.
 * 서비스마다 태그명이 달라 "존재하는 태그만 관대하게 읽는" 방식으로 사용한다.
 */
public final class XmlUtil {

    private XmlUtil() {}

    public static Document parse(byte[] bytes) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            return factory.newDocumentBuilder().parse(new ByteArrayInputStream(bytes));
        } catch (Exception e) {
            throw new RuntimeException("XML 파싱 실패: " + e.getMessage(), e);
        }
    }

    /** data.go.kr 공통 오류 헤더 검사 (인증 실패·미신청·트래픽 초과 등) */
    public static void checkDataGoKrHeader(Document doc, byte[] raw, String apiName) {
        String authMsg = firstText(doc, "returnAuthMsg");
        if (authMsg != null) throw new RuntimeException(apiName + " 인증 오류: " + authMsg);

        String code = firstText(doc, "resultCode");
        if (code != null && !"00".equals(code) && !"0".equals(code)) {
            String msg = firstText(doc, "resultMsg");
            throw new RuntimeException(apiName + " 오류: " + code + (msg != null ? " " + msg : ""));
        }
        if (code == null) {
            String preview = new String(raw, StandardCharsets.UTF_8);
            throw new RuntimeException(apiName + " 응답 형식 인식 불가: "
                + preview.substring(0, Math.min(200, preview.length())));
        }
    }

    /** 문서 전체에서 해당 태그의 첫 값 */
    public static String firstText(Document doc, String tag) {
        return clean(doc.getElementsByTagName(tag));
    }

    /** 엘리먼트 안에서 해당 태그의 첫 값 */
    public static String text(Element el, String tag) {
        return clean(el.getElementsByTagName(tag));
    }

    /** 후보 태그를 순서대로 시도해 처음 발견된 값 반환 (서비스별 태그명 차이 흡수) */
    public static String textAny(Element el, String... tags) {
        for (String tag : tags) {
            String v = text(el, tag);
            if (v != null) return v;
        }
        return null;
    }

    /** {@code <item>} 엘리먼트 목록 */
    public static List<Element> items(Document doc) {
        NodeList nodes = doc.getElementsByTagName("item");
        List<Element> result = new ArrayList<>(nodes.getLength());
        for (int i = 0; i < nodes.getLength(); i++) {
            result.add((Element) nodes.item(i));
        }
        return result;
    }

    public static Double toDouble(String v) {
        if (v == null) return null;
        try {
            return Double.parseDouble(v.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String clean(NodeList nodes) {
        if (nodes.getLength() == 0) return null;
        String t = nodes.item(0).getTextContent();
        return (t == null || t.isBlank()) ? null : t.trim();
    }
}
