package backend.domain.starindex.dto;

public record StarIndexDto(
    double totalScore,
    String grade,
    StarFactorDto weather,
    StarFactorDto humidity,
    StarFactorDto airQuality,
    StarFactorDto lightPollution,
    StarFactorDto cloudCover,
    StarFactorDto moonBrightness
) {}
