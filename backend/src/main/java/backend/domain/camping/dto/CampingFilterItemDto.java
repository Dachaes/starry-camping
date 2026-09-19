package backend.domain.camping.dto;

import backend.domain.camping.entity.Camping;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Arrays;
import java.util.List;

@Schema(description = "필터 검색 결과 항목. 지도 마커와 결과 카드에 필요한 값만 담습니다.")
public record CampingFilterItemDto(

    @Schema(description = "DB 기본키. 상세 조회 시 이 값을 id로 사용", example = "8")
    Long id,

    @Schema(description = "고캠핑 API 고유 ID")
    String contentId,

    @Schema(description = "캠핑장명")
    String name,

    @Schema(description = "한줄소개")
    String lineIntro,

    @Schema(description = "도", example = "강원특별자치도")
    String doNm,

    @Schema(description = "시군구", example = "홍천군")
    String sigunguNm,

    @Schema(description = "주소1")
    String addr1,

    @Schema(description = "경도. 지도 마커에 사용")
    Double mapX,

    @Schema(description = "위도. 지도 마커에 사용")
    Double mapY,

    @Schema(
        description = "야영장 구분. 표준 업종만 남겨 내려줍니다. "
            + "원본에는 운영자가 잘못 입력한 내부시설 값(침대·에어컨 등)이 섞여 있어 걸러냅니다.",
        example = "일반야영장,글램핑"
    )
    List<String> indutyList,

    @Schema(description = "입지구분. 쉼표로 여러 개 가능", example = "산,숲")
    String lctCl,

    @Schema(description = "부대시설. 쉼표 구분", example = "전기,온수,무선인터넷")
    String sbrsCl,

    @Schema(description = "운영상태. 운영/휴장. 휴장도 결과에 포함되므로 화면에서 배지로 구분하세요.", example = "운영")
    String manageSttus,

    @Schema(description = "화면 표시용 이미지 URL. 없으면 null")
    String mainImageUrl,

    @Schema(description = "기준 좌표로부터의 거리(km). 위치를 주지 않으면 null", example = "12.4")
    Double distanceKm,

    @Schema(description = "별 보기 지수 총점 0~100. 계산 대상에서 제외되면 null", example = "73.8")
    Double starScore,

    @Schema(description = "별 보기 지수 등급", example = "좋음")
    String starGrade

) {
    /** 고캠핑 induty에 실제로 쓰이는 업종 값. 이 밖의 값은 운영자 오입력으로 보고 버립니다. */
    private static final List<String> KNOWN_INDUTY =
        List.of("일반야영장", "자동차야영장", "글램핑", "카라반", "캠프닉");

    public static CampingFilterItemDto of(Camping c, Double distanceKm, Double starScore, String starGrade) {
        return new CampingFilterItemDto(
            c.getId(), c.getContentId(), c.getName(), c.getLineIntro(),
            c.getDoNm(), c.getSigunguNm(), c.getAddr1(),
            c.getMapX(), c.getMapY(),
            cleanInduty(c.getIndutyList()), c.getLctCl(), c.getSbrsCl(), c.getManageSttus(),
            c.getMainImageUrl(), distanceKm, starScore, starGrade
        );
    }

    /** "일반야영장,침대,에어컨" 처럼 오염된 값에서 표준 업종만 중복 없이 남깁니다. */
    private static List<String> cleanInduty(String raw) {
        if (raw == null || raw.isBlank()) return List.of();

        return Arrays.stream(raw.split(","))
            .map(String::trim)
            .filter(KNOWN_INDUTY::contains)
            .distinct()
            .toList();
    }
}
