package backend.domain.moon.dto;

public record RelevantMoonsetDto(
    String moonsetDate,
    String moonsetTime,
    boolean isNextDay
) {}
