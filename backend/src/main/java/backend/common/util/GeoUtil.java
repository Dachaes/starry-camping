package backend.common.util;

/**
 * 위경도 ↔ 기상청 격자(nx, ny) 좌표 변환 유틸리티
 * Lambert Conformal Conic Projection 사용 (기상청 공식 알고리즘)
 */
public class GeoUtil {

    private static final double RE = 6371.00877;   // 지구 반경 (km)
    private static final double GRID = 5.0;        // 격자 간격 (km)
    private static final double SLAT1 = 30.0;      // 표준 위도 1
    private static final double SLAT2 = 60.0;      // 표준 위도 2
    private static final double OLON = 126.0;      // 기준점 경도
    private static final double OLAT = 38.0;       // 기준점 위도
    private static final double XO = 43;           // 기준점 X 격자
    private static final double YO = 136;          // 기준점 Y 격자
    private static final double DEGRAD = Math.PI / 180.0;

    /**
     * @return int[]{nx, ny} 기상청 격자 좌표
     */
    public static int[] latLngToNxNy(double lat, double lng) {
        double re = RE / GRID;
        double slat1 = SLAT1 * DEGRAD;
        double slat2 = SLAT2 * DEGRAD;
        double olon = OLON * DEGRAD;
        double olat = OLAT * DEGRAD;

        double sn = Math.log(Math.cos(slat1) / Math.cos(slat2))
            / Math.log(Math.tan(Math.PI * 0.25 + slat2 * 0.5) / Math.tan(Math.PI * 0.25 + slat1 * 0.5));
        double sf = Math.pow(Math.tan(Math.PI * 0.25 + slat1 * 0.5), sn) * Math.cos(slat1) / sn;
        double ro = re * sf / Math.pow(Math.tan(Math.PI * 0.25 + olat * 0.5), sn);

        double ra = re * sf / Math.pow(Math.tan(Math.PI * 0.25 + lat * DEGRAD * 0.5), sn);
        double theta = lng * DEGRAD - olon;
        if (theta > Math.PI) theta -= 2.0 * Math.PI;
        if (theta < -Math.PI) theta += 2.0 * Math.PI;
        theta *= sn;

        int nx = (int) Math.floor(ra * Math.sin(theta) + XO + 0.5);
        int ny = (int) Math.floor(ro - ra * Math.cos(theta) + YO + 0.5);
        return new int[]{nx, ny};
    }
}
