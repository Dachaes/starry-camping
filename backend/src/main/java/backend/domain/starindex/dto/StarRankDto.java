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
    /** 화면 표시용 이미지. thumbnailUrl → firstImageUrl 순으로 고른 값. */
    String mainImageUrl,
    double totalScore,
    String grade,
    StarFactorDto weather,
    StarFactorDto humidity,
    StarFactorDto airQuality,
    StarFactorDto lightPollution,
    StarFactorDto cloudCover,
    StarFactorDto moonBrightness
) {}
