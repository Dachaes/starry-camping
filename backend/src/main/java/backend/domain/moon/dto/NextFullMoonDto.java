package backend.domain.moon.dto;

public record NextFullMoonDto(
    String date,
    String weekday,
    double moonAge,
    int daysUntil
) {}
