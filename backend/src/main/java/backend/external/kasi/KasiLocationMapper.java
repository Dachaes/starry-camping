package backend.external.kasi;

import java.util.HashSet;
import java.util.Set;

/**
 * 위경도 → KASI 출몰시각 API location 파라미터(한글 지역명) 변환.
 * 전국 시군구 중심 좌표 기준으로 유클리드 거리 최솟값 선택.
 */
public final class KasiLocationMapper {

    private KasiLocationMapper() {}

    private record Entry(double lat, double lng, String name) {}

    private static final Entry[] LOCATIONS = {
        // 특별시/광역시
        new Entry(37.5665, 126.9780, "서울"),
        new Entry(35.1796, 129.0756, "부산"),
        new Entry(35.8714, 128.6014, "대구"),
        new Entry(37.4563, 126.7052, "인천"),
        new Entry(35.1595, 126.8526, "광주"),
        new Entry(36.3504, 127.3845, "대전"),
        new Entry(35.5384, 129.3114, "울산"),
        new Entry(36.4800, 127.2890, "세종"),
        // 경기도
        new Entry(37.2636, 127.0286, "수원"),
        new Entry(37.4449, 127.1388, "성남"),
        new Entry(37.6584, 126.8320, "고양"),
        new Entry(37.2411, 127.1776, "용인"),
        new Entry(37.3219, 126.8309, "안산"),
        new Entry(37.5034, 126.7660, "부천"),
        new Entry(37.1998, 126.8311, "화성"),
        new Entry(37.6360, 127.2165, "남양주"),
        new Entry(37.3943, 126.9568, "안양"),
        new Entry(37.3800, 126.8028, "시흥"),
        new Entry(37.7600, 126.7800, "파주"),
        new Entry(37.7381, 127.0337, "의정부"),
        new Entry(37.6154, 126.7158, "김포"),
        new Entry(37.4784, 126.8646, "광명"),
        new Entry(37.4294, 127.2561, "광주"),
        new Entry(37.3614, 126.9352, "군포"),
        new Entry(37.1499, 127.0770, "오산"),
        new Entry(37.5394, 127.2148, "하남"),
        new Entry(37.2720, 127.4352, "이천"),
        new Entry(37.0078, 127.2799, "안성"),
        new Entry(37.3447, 126.9686, "의왕"),
        new Entry(37.7848, 127.0457, "양주"),
        new Entry(37.8946, 127.2005, "포천"),
        new Entry(37.2975, 127.6378, "여주"),
        new Entry(37.9035, 127.0600, "동두천"),
        new Entry(37.8314, 127.5100, "가평"),
        new Entry(38.0967, 127.0750, "연천"),
        new Entry(37.4917, 127.4874, "양평"),
        new Entry(37.4292, 126.9879, "과천"),
        new Entry(37.0149, 127.0700, "평택"),
        // 강원도
        new Entry(37.8813, 127.7300, "춘천"),
        new Entry(37.3422, 127.9201, "원주"),
        new Entry(37.7519, 128.8761, "강릉"),
        new Entry(37.5244, 129.1142, "동해"),
        new Entry(37.1641, 128.9856, "태백"),
        new Entry(38.2070, 128.5918, "속초"),
        new Entry(37.4496, 129.1648, "삼척"),
        new Entry(37.6971, 127.8882, "홍천"),
        new Entry(37.4918, 127.9853, "횡성"),
        new Entry(37.1836, 128.4617, "영월"),
        new Entry(37.3706, 128.3904, "평창"),
        new Entry(37.3801, 128.6603, "정선"),
        new Entry(38.1467, 127.3136, "철원"),
        new Entry(38.1063, 127.7077, "화천"),
        new Entry(38.1085, 127.9895, "양구"),
        new Entry(38.0692, 128.1706, "인제"),
        new Entry(38.3806, 128.4679, "고성"),
        new Entry(38.0752, 128.6193, "양양"),
        // 충청북도
        new Entry(36.6424, 127.4890, "청주"),
        new Entry(36.9910, 127.9259, "충주"),
        new Entry(37.1323, 128.1910, "제천"),
        new Entry(36.4895, 127.7296, "보은"),
        new Entry(36.3063, 127.5710, "옥천"),
        new Entry(36.1749, 127.7783, "영동"),
        new Entry(36.8557, 127.4356, "진천"),
        new Entry(36.8152, 127.7867, "괴산"),
        new Entry(36.9399, 127.6893, "음성"),
        new Entry(36.9844, 128.3652, "단양"),
        new Entry(36.7853, 127.5810, "증평"),
        // 충청남도
        new Entry(36.8151, 127.1139, "천안"),
        new Entry(36.4465, 127.1190, "공주"),
        new Entry(36.3332, 126.6127, "보령"),
        new Entry(36.7897, 127.0018, "아산"),
        new Entry(36.7845, 126.4503, "서산"),
        new Entry(36.1871, 127.0987, "논산"),
        new Entry(36.2741, 127.2487, "계룡"),
        new Entry(36.8934, 126.6282, "당진"),
        new Entry(36.1088, 127.4882, "금산"),
        new Entry(36.2755, 126.9100, "부여"),
        new Entry(36.0793, 126.6917, "서천"),
        new Entry(36.4593, 126.8022, "청양"),
        new Entry(36.6012, 126.6608, "홍성"),
        new Entry(36.6801, 126.8467, "예산"),
        new Entry(36.7456, 126.2980, "태안"),
        // 전라북도
        new Entry(35.8242, 127.1480, "전주"),
        new Entry(35.9676, 126.7368, "군산"),
        new Entry(35.9483, 126.9577, "익산"),
        new Entry(35.5700, 126.8559, "정읍"),
        new Entry(35.4165, 127.3901, "남원"),
        new Entry(35.8033, 126.8805, "김제"),
        new Entry(35.9067, 127.1618, "완주"),
        new Entry(35.7913, 127.4248, "진안"),
        new Entry(36.0073, 127.6609, "무주"),
        new Entry(35.6471, 127.5210, "장수"),
        new Entry(35.6179, 127.2892, "임실"),
        new Entry(35.3741, 127.1375, "순창"),
        new Entry(35.4351, 126.7018, "고창"),
        new Entry(35.7314, 126.7318, "부안"),
        // 전라남도
        new Entry(34.8118, 126.3922, "목포"),
        new Entry(34.7604, 127.6622, "여수"),
        new Entry(34.9506, 127.4873, "순천"),
        new Entry(35.0160, 126.7107, "나주"),
        new Entry(34.9407, 127.6956, "광양"),
        new Entry(35.3214, 126.9879, "담양"),
        new Entry(35.2820, 127.2920, "곡성"),
        new Entry(35.2024, 127.4635, "구례"),
        new Entry(34.6110, 127.2747, "고흥"),
        new Entry(34.7716, 127.0805, "보성"),
        new Entry(35.0642, 126.9867, "화순"),
        new Entry(34.6814, 126.9072, "장흥"),
        new Entry(34.6417, 126.7671, "강진"),
        new Entry(34.5728, 126.5990, "해남"),
        new Entry(34.8005, 126.6966, "영암"),
        new Entry(34.9900, 126.4823, "무안"),
        new Entry(35.0656, 126.5164, "함평"),
        new Entry(35.2772, 126.5121, "영광"),
        new Entry(35.3015, 126.7849, "장성"),
        new Entry(34.3104, 126.7548, "완도"),
        new Entry(34.4870, 126.2637, "진도"),
        new Entry(34.8300, 126.1072, "신안"),
        // 경상북도
        new Entry(36.0190, 129.3435, "포항"),
        new Entry(35.8562, 129.2247, "경주"),
        new Entry(36.1196, 128.1135, "김천"),
        new Entry(36.5684, 128.7294, "안동"),
        new Entry(36.1193, 128.3445, "구미"),
        new Entry(36.8057, 128.6236, "영주"),
        new Entry(35.9734, 128.9380, "영천"),
        new Entry(36.4108, 128.1590, "상주"),
        new Entry(36.5867, 128.1861, "문경"),
        new Entry(35.8249, 128.7415, "경산"),
        new Entry(36.2390, 128.5714, "군위"),
        new Entry(36.3526, 128.6969, "의성"),
        new Entry(36.4355, 129.0574, "청송"),
        new Entry(36.6667, 129.1124, "영양"),
        new Entry(36.4153, 129.3647, "영덕"),
        new Entry(35.6474, 128.7344, "청도"),
        new Entry(35.7278, 128.2630, "고령"),
        new Entry(35.9190, 128.2826, "성주"),
        new Entry(35.9952, 128.4015, "칠곡"),
        new Entry(36.6575, 128.4518, "예천"),
        new Entry(36.8930, 128.7320, "봉화"),
        new Entry(36.9930, 129.4003, "울진"),
        new Entry(37.4845, 130.9057, "울릉"),
        // 경상남도
        new Entry(35.2280, 128.6811, "창원"),
        new Entry(35.1800, 128.1076, "진주"),
        new Entry(34.8544, 128.4332, "통영"),
        new Entry(35.0037, 128.0644, "사천"),
        new Entry(35.2285, 128.8891, "김해"),
        new Entry(35.5035, 128.7460, "밀양"),
        new Entry(34.8797, 128.6211, "거제"),
        new Entry(35.3350, 129.0370, "양산"),
        new Entry(35.3218, 128.2619, "의령"),
        new Entry(35.2729, 128.4065, "함안"),
        new Entry(35.5434, 128.4919, "창녕"),
        new Entry(34.9731, 128.3233, "고성"),
        new Entry(34.8375, 127.8921, "남해"),
        new Entry(35.0671, 127.7514, "하동"),
        new Entry(35.4156, 127.8742, "산청"),
        new Entry(35.5206, 127.7259, "함양"),
        new Entry(35.6873, 127.9098, "거창"),
        new Entry(35.5661, 128.1665, "합천"),
        // 제주
        new Entry(33.4996, 126.5312, "제주"),
        new Entry(33.2541, 126.5600, "서귀포"),
    };

    /** 다른 지역보다 다음 해 출몰시각이 먼저 공개되는 도시 (2026-12-27에 2027년 데이터로 확인). */
    private static final Set<String> FALLBACK_NAMES = Set.of(
        "서울", "부산", "대구", "인천", "광주", "대전", "울산", "세종", "수원", "평택",
        "춘천", "원주", "강릉", "동해", "태백", "속초", "영월", "제주"
    );

    /** 해당 지역에 데이터가 없을 때 대신 쓸 가장 가까운 도시 */
    public static String fallback(double lat, double lng) {
        String best = "서울";
        double minDist = Double.MAX_VALUE;
        Set<String> seen = new HashSet<>();
        for (Entry e : LOCATIONS) {
            // 광주는 광역시와 경기도 광주시가 같은 이름이라 먼저 나오는 광역시만 쓴다.
            if (!FALLBACK_NAMES.contains(e.name()) || !seen.add(e.name())) continue;
            double d = (e.lat() - lat) * (e.lat() - lat) + (e.lng() - lng) * (e.lng() - lng);
            if (d < minDist) { minDist = d; best = e.name(); }
        }
        return best;
    }

    /** 유클리드 거리 기반 가장 가까운 지역명 반환 */
    public static String nearest(double lat, double lng) {
        String best = "서울";
        double minDist = Double.MAX_VALUE;
        for (Entry e : LOCATIONS) {
            double d = (e.lat() - lat) * (e.lat() - lat) + (e.lng() - lng) * (e.lng() - lng);
            if (d < minDist) { minDist = d; best = e.name(); }
        }
        return best;
    }
}
