package backend.domain.safety.service;

/**
 * 위경도 → 재난·기상 API가 요구하는 광역시도 단위 코드 변환.
 * 특보·산불위험지수 모두 시도 단위로 발표되므로 시도 중심좌표 최근접으로 결정한다.
 */
public final class AlertRegionMapper {

    private AlertRegionMapper() {}

    /**
     * @param name     화면 표시용 지역명
     * @param stnId    기상청 특보 발표 지점번호
     * @param areaCode 산림청 산불위험예보 시도 코드
     */
    public record Region(String name, String stnId, String areaCode) {}

    private record Entry(double lat, double lng, Region region) {}

    private static final Entry[] REGIONS = {
        new Entry(37.5665, 126.9780, new Region("서울",   "109", "11")),
        new Entry(37.4563, 126.7052, new Region("인천",   "109", "28")),
        new Entry(37.4138, 127.5183, new Region("경기도", "109", "41")),
        new Entry(37.8228, 128.1555, new Region("강원도", "105", "42")),
        new Entry(36.8000, 127.7000, new Region("충청북도", "131", "43")),
        new Entry(36.5184, 126.8000, new Region("충청남도", "133", "44")),
        new Entry(36.3504, 127.3845, new Region("대전",   "133", "30")),
        new Entry(36.4800, 127.2890, new Region("세종",   "133", "36")),
        new Entry(35.7175, 127.1530, new Region("전라북도", "146", "45")),
        new Entry(34.8679, 126.9910, new Region("전라남도", "156", "46")),
        new Entry(35.1595, 126.8526, new Region("광주",   "156", "29")),
        new Entry(36.4919, 128.8889, new Region("경상북도", "143", "47")),
        new Entry(35.8714, 128.6014, new Region("대구",   "143", "27")),
        new Entry(35.4606, 128.2132, new Region("경상남도", "159", "48")),
        new Entry(35.1796, 129.0756, new Region("부산",   "159", "26")),
        new Entry(35.5384, 129.3114, new Region("울산",   "159", "31")),
        new Entry(33.4996, 126.5312, new Region("제주도", "184", "50")),
    };

    /** 중심좌표 최근접 시도 반환 */
    public static Region nearest(double lat, double lng) {
        Region best = REGIONS[0].region();
        double min = Double.MAX_VALUE;
        for (Entry e : REGIONS) {
            double d = (e.lat() - lat) * (e.lat() - lat) + (e.lng() - lng) * (e.lng() - lng);
            if (d < min) { min = d; best = e.region(); }
        }
        return best;
    }
}
