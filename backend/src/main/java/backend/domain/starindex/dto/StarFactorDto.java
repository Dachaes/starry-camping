package backend.domain.starindex.dto;

public record StarFactorDto(
    int score,
    double weight,
    String detail
) {}
