package backend.domain.starindex.dto;

public record StarRankDto(
    int rank,
    Long campingId,
    String contentId,
    String name,
    String doNm,
    String sigunguNm,
    Double lat,
    Double lng,
    String thumbnailUrl,
    double totalScore,
    String grade,
    StarFactorDto weather,
    StarFactorDto humidity,
    StarFactorDto airQuality,
    StarFactorDto lightPollution,
    StarFactorDto cloudCover,
    StarFactorDto moonBrightness
) {}
