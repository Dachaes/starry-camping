package backend.domain.moon.service;

import java.time.LocalDate;

/** Python 스크립트의 달 계산 함수들을 그대로 이식. */
final class MoonPhaseCalculator {

    static final double SYNODIC     = 29.530588853;
    static final double FULL_MOON_AGE = SYNODIC / 2.0;

    private MoonPhaseCalculator() {}

    static double normalize(double age) {
        double a = age % SYNODIC;
        return a < 0 ? a + SYNODIC : a;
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
