package backend.external.kasi.dto;

/** Redis 캐시 직렬화용 레코드. 모든 시각은 HH:mm 형식 (null 가능). */
public record RiseSetItem(
    String date,
    String location,
    String sunrise,
    String sunset,
    String moonrise,
    String moontransit,
    String moonset,
    String astronomicalTwilightMorning,
    String astronomicalTwilightEvening
) {}
