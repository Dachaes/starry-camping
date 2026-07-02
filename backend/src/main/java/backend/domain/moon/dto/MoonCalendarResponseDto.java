package backend.domain.moon.dto;

import java.util.List;

public record MoonCalendarResponseDto(
    TodayMoonDto today,
    NextFullMoonDto nextFullMoon,
    List<MoonDayDto> calendar
) {}
