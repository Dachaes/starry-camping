package backend.domain.moon.service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;

/** Python 스크립트의 달 계산 함수들을 그대로 이식. */
final class MoonPhaseCalculator {

    static final double SYNODIC     = 29.530588853;
    static final double FULL_MOON_AGE = SYNODIC / 2.0;

    private MoonPhaseCalculator() {}

    static double normalize(double age) {
        double a = age % SYNODIC;
        return a < 0 ? a + SYNODIC : a;
    }

    /**
     * KASI 월령 데이터가 없을 때 쓰는 계산값 (소수 첫째 자리).
     * 직전 신월부터 그날 21:00 KST(12:00 UTC)까지의 일수로, KASI lunAge와 같은 기준이다.
     * 2024~2026년 KASI 값과 비교해 반올림 전 오차가 최대 0.05일이었다.
     */
    static double moonAge(LocalDate date) {
        double jd = date.toEpochSecond(LocalTime.NOON, ZoneOffset.UTC) / 86400.0 + 2440587.5;
        int k = (int) Math.floor((jd - 2451550.09766) / 29.530588861) + 1;
        while (newMoonJd(k) > jd) k--;
        return Math.round((jd - newMoonJd(k)) * 10.0) / 10.0;
    }

    /** k번째 신월(2000-01-06 기준)의 율리우스일(UT). Meeus, Astronomical Algorithms 49장의 주요 항만 사용. */
    private static double newMoonJd(int k) {
        double t  = k / 1236.85;
        double e  = 1 - 0.002516 * t - 0.0000074 * t * t;
        double m  = Math.toRadians(2.5534 + 29.1053567 * k);                              // 태양 평균근점이각
        double mp = Math.toRadians(201.5643 + 385.81693528 * k + 0.0107582 * t * t);      // 달 평균근점이각
        double f  = Math.toRadians(160.7108 + 390.67050284 * k - 0.0016118 * t * t);      // 달 위도 인수
        double o  = Math.toRadians(124.7746 - 1.56375588 * k);                            // 승교점 경도

        double correction = -0.4072 * Math.sin(mp)
            + 0.17241 * e * Math.sin(m)
            + 0.01608 * Math.sin(2 * mp)
            + 0.01039 * Math.sin(2 * f)
            + 0.00739 * e * Math.sin(mp - m)
            - 0.00514 * e * Math.sin(mp + m)
            + 0.00208 * e * e * Math.sin(2 * m)
            - 0.00111 * Math.sin(mp - 2 * f)
            - 0.00057 * Math.sin(mp + 2 * f)
            + 0.00056 * e * Math.sin(2 * mp + m)
            - 0.00042 * Math.sin(3 * mp)
            + 0.00042 * e * Math.sin(m + 2 * f)
            + 0.00038 * e * Math.sin(m - 2 * f)
            - 0.00024 * e * Math.sin(2 * mp - m)
            - 0.00017 * Math.sin(o);

        double deltaT = 70.0 / 86400.0; // 역학시 → 세계시
        return 2451550.09766 + 29.530588861 * k + 0.00015437 * t * t + correction - deltaT;
    }

    /** Python calculate_illumination 동일 */
    static int illumination(double age) {
        double ratio = (1.0 - Math.cos(2.0 * Math.PI * normalize(age) / SYNODIC)) / 2.0;
        return (int) Math.round(ratio * 100.0);
    }

    /** Python get_phase_code 동일 */
    static String phaseCode(double age) {
        double a = normalize(age);
        double s = SYNODIC / 8.0;
        if (a < s / 2.0 || a >= SYNODIC - s / 2.0) return "NEW_MOON";
        if (a < s * 1.5) return "WAXING_CRESCENT";
        if (a < s * 2.5) return "FIRST_QUARTER";
        if (a < s * 3.5) return "WAXING_GIBBOUS";
        if (a < s * 4.5) return "FULL_MOON";
        if (a < s * 5.5) return "WANING_GIBBOUS";
        if (a < s * 6.5) return "LAST_QUARTER";
        return "WANING_CRESCENT";
    }

    static String phaseName(String code) {
        return switch (code) {
            case "NEW_MOON"        -> "삭(신월)";
            case "WAXING_CRESCENT" -> "초승달";
            case "FIRST_QUARTER"   -> "상현달";
            case "WAXING_GIBBOUS"  -> "차오르는 달";
            case "FULL_MOON"       -> "보름달";
            case "WANING_GIBBOUS"  -> "기우는 달";
            case "LAST_QUARTER"    -> "하현달";
            case "WANING_CRESCENT" -> "그믐달";
            default                -> code;
        };
    }

    static String phaseEmoji(String code) {
        return switch (code) {
            case "NEW_MOON"        -> "🌑";
            case "WAXING_CRESCENT" -> "🌒";
            case "FIRST_QUARTER"   -> "🌓";
            case "WAXING_GIBBOUS"  -> "🌔";
            case "FULL_MOON"       -> "🌕";
            case "WANING_GIBBOUS"  -> "🌖";
            case "LAST_QUARTER"    -> "🌗";
            case "WANING_CRESCENT" -> "🌘";
            default                -> "🌑";
        };
    }

    static String weekday(LocalDate date) {
        return switch (date.getDayOfWeek()) {
            case MONDAY    -> "월";
            case TUESDAY   -> "화";
            case WEDNESDAY -> "수";
            case THURSDAY  -> "목";
            case FRIDAY    -> "금";
            case SATURDAY  -> "토";
            case SUNDAY    -> "일";
        };
    }

    /** HH:mm 형식 시각 → 분 (null 허용) */
    static Integer timeToMinutes(String time) {
        if (time == null) return null;
        String[] p = time.split(":");
        if (p.length < 2) return null;
        try { return Integer.parseInt(p[0]) * 60 + Integer.parseInt(p[1]); }
        catch (NumberFormatException e) { return null; }
    }
}
