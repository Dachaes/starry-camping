package backend.domain.lightpollution.dto;

import backend.domain.lightpollution.entity.LightPollution;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "빛 공해 등급 정보 (Bortle Scale + MPSAS)")
public record LightPollutionDto(

    @Schema(description = "기상청 격자 X", example = "60")
    int nx,

    @Schema(description = "기상청 격자 Y", example = "126")
    int ny,

    @Schema(description = "격자 중심 위도", example = "37.1234")
    Double latitude,

    @Schema(description = "격자 중심 경도", example = "127.1234")
    Double longitude,

    @Schema(description = "Bortle 등급 (1=극도의 어둠 ~ 9=밝은 도심)", example = "4")
    int bortle,

    @Schema(description = "Bortle 등급 설명", example = "농촌/교외 경계")
    String bortleDescription,

    @Schema(description = "밤하늘 밝기 (MPSAS, 높을수록 어두운 하늘)", example = "20.49")
    Double mpsas,

    @Schema(description = "자연 배경 대비 밝기 배율 (1.0 = 자연 배경)", example = "2.5")
    Double brightnessRatio,

    @Schema(description = "데이터 기준 연도", example = "2022")
    Integer sourceYear,

    @Schema(description = "데이터 버전", example = "2022B")
    String dataVersion
) {
    public static LightPollutionDto from(LightPollution e) {
        int bortle = e.getBortle() != null ? e.getBortle() : 9;
        return new LightPollutionDto(
            e.getNx(),
            e.getNy(),
            e.getLatitude(),
            e.getLongitude(),
            bortle,
            bortleDesc(bortle),
            e.getMpsas() != null ? e.getMpsas().doubleValue() : null,
            e.getBrightnessRatio(),
            e.getSourceYear() != null ? (int) e.getSourceYear() : null,
            e.getDataVersion()
        );
    }

    private static String bortleDesc(int bortle) {
        return switch (bortle) {
            case 1 -> "극도의 어둠 (별하늘 최상급)";
            case 2 -> "아주 어두운 하늘";
            case 3 -> "시골 어두운 하늘";
            case 4 -> "농촌/교외 경계";
            case 5 -> "교외 하늘";
            case 6 -> "밝은 교외";
            case 7 -> "교외/도시 경계";
            case 8 -> "도시 하늘";
            case 9 -> "밝은 도심";
            default -> "알수없음";
        };
    }
}
