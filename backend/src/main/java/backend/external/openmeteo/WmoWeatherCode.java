package backend.external.openmeteo;

import java.util.Map;

public final class WmoWeatherCode {

    private static final Map<Integer, String> CODES = Map.ofEntries(
        Map.entry(0,  "맑음"),
        Map.entry(1,  "대체로 맑음"),
        Map.entry(2,  "구름조금"),
        Map.entry(3,  "흐림"),
        Map.entry(45, "안개"),
        Map.entry(48, "서리 안개"),
        Map.entry(51, "약한 이슬비"),
        Map.entry(53, "이슬비"),
        Map.entry(55, "강한 이슬비"),
        Map.entry(56, "약한 어는 이슬비"),
        Map.entry(57, "강한 어는 이슬비"),
        Map.entry(61, "약한 비"),
        Map.entry(63, "비"),
        Map.entry(65, "강한 비"),
        Map.entry(66, "약한 어는 비"),
        Map.entry(67, "강한 어는 비"),
        Map.entry(71, "약한 눈"),
        Map.entry(73, "눈"),
        Map.entry(75, "강한 눈"),
        Map.entry(77, "싸락눈"),
        Map.entry(80, "약한 소나기"),
        Map.entry(81, "소나기"),
        Map.entry(82, "강한 소나기"),
        Map.entry(85, "약한 눈 소나기"),
        Map.entry(86, "강한 눈 소나기"),
        Map.entry(95, "천둥번개"),
        Map.entry(96, "약한 우박을 동반한 천둥번개"),
        Map.entry(99, "강한 우박을 동반한 천둥번개")
    );

    private static final String[] WIND_DIRECTIONS = {
        "북풍", "북북동풍", "북동풍", "동북동풍",
        "동풍", "동남동풍", "남동풍", "남남동풍",
        "남풍", "남남서풍", "남서풍", "서남서풍",
        "서풍", "서북서풍", "북서풍", "북북서풍"
    };

    private WmoWeatherCode() {}

    public static String toKorean(Integer code) {
        if (code == null) return "-";
        return CODES.getOrDefault(code, "기상코드 " + code);
    }

    public static String toWindDirection(Double degree) {
        if (degree == null) return "-";
        return WIND_DIRECTIONS[(int) ((degree + 11.25) / 22.5) % 16];
    }
}
