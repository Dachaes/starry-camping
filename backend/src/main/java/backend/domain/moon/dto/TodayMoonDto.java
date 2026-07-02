package backend.domain.moon.dto;

public record TodayMoonDto(
    String date,
    String weekday,
    double moonAge,
    int illumination,
    String phaseCode,
    String phaseName,
    String phaseEmoji,
    String moonrise,
    String moontransit,
    String moonset,
    String sunrise,
    String sunset,
    String astronomicalTwilightMorning,
    String astronomicalTwilightEvening,
    RelevantMoonsetDto relevantMoonset
) {}
