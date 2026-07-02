package backend.domain.moon.dto;

public record MoonDayDto(
    String date,
    String weekday,
    double moonAge,
    int illumination,
    String phaseCode,
    String phaseName,
    String phaseEmoji,
    String sunrise,
    String sunset,
    String moonrise,
    String moontransit,
    String moonset,
    String astronomicalTwilightMorning,
    String astronomicalTwilightEvening
) {}
