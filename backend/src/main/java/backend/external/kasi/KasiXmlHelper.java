package backend.external.kasi;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;

final class KasiXmlHelper {

    private KasiXmlHelper() {}

    static Document parse(byte[] bytes) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            return factory.newDocumentBuilder().parse(new ByteArrayInputStream(bytes));
        } catch (Exception e) {
            throw new RuntimeException("KASI XML 파싱 실패: " + e.getMessage(), e);
        }
    }

    static String text(Document doc, String tag) {
        NodeList nodes = doc.getElementsByTagName(tag);
        if (nodes.getLength() == 0) return null;
        String t = nodes.item(0).getTextContent();
        return (t == null || t.isBlank()) ? null : t.trim();
    }

    static String text(Element el, String tag) {
        NodeList nodes = el.getElementsByTagName(tag);
        if (nodes.getLength() == 0) return null;
        String t = nodes.item(0).getTextContent();
        return (t == null || t.isBlank()) ? null : t.trim();
    }

    static void checkErrors(Document doc) {
        String authMsg = text(doc, "returnAuthMsg");
        if (authMsg == null) authMsg = text(doc, "errMsg");
        if (authMsg != null) throw new RuntimeException("KASI API 인증 오류: " + authMsg);

        String code = text(doc, "resultCode");
        if (code != null && !"00".equals(code)) {
            String msg = text(doc, "resultMsg");
            throw new RuntimeException("KASI API 오류: " + code + (msg != null ? " " + msg : ""));
        }
    }

    // Python normalize_api_time 동일 로직 (746→07:46, 0746→07:46, ----→null)
    static String normalizeTime(String value) {
        if (value == null) return null;
        String v = value.strip();
        if (v.isBlank() || v.chars().allMatch(c -> c == '-')) return null;
        String digits = v.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) return v;
        if (digits.length() <= 4) {
            String p = String.format("%4s", digits).replace(' ', '0');
            return p.substring(0, 2) + ":" + p.substring(2, 4);
        }
        String d6 = digits.length() >= 6
            ? digits.substring(digits.length() - 6)
            : String.format("%6s", digits).replace(' ', '0');
        return d6.substring(0, 2) + ":" + d6.substring(2, 4);
    }
}
