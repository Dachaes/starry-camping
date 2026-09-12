package backend.domain.tourism.dto;

import backend.external.tourism.dto.TourismItem;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Map;

@Schema(description = "주변 관광지 한 건")
public record TourismDto(

    @Schema(description = "관광공사 contentId", example = "125488")
    String contentId,

    @Schema(description = "관광 타입 코드", example = "12")
    String contentTypeId,

    @Schema(description = "관광 타입 이름", example = "관광지")
    String typeName,

    @Schema(description = "이름", example = "녹수계곡")
    String title,

    @Schema(description = "주소", example = "경기도 가평군 상면 덕현리")
    String addr1,

    @Schema(description = "상세 주소")
    String addr2,

    @Schema(description = "전화번호")
    String tel,

    @Schema(description = "경도", example = "127.3953185445")
    Double mapX,

    @Schema(description = "위도", example = "37.7809535441")
    Double mapY,

    @Schema(description = "기준 좌표에서의 거리(m)", example = "1566")
    Integer distanceM,

    @Schema(description = "대표 이미지")
    String firstImage,

    @Schema(description = "대표 이미지 썸네일")
    String firstImage2,

    @Schema(description = "대분류 코드", example = "A01")
    String cat1,

    @Schema(description = "중분류 코드", example = "A0101")
    String cat2,

    @Schema(description = "소분류 코드", example = "A01010900")
    String cat3

) {
    /** 관광공사 contentTypeId 8종 */
    private static final Map<String, String> TYPE_NAMES = Map.of(
        "12", "관광지",
        "14", "문화시설",
        "15", "축제공연행사",
        "25", "여행코스",
        "28", "레포츠",
        "32", "숙박",
        "38", "쇼핑",
        "39", "음식점"
    );

    public static TourismDto from(TourismItem item) {
        return new TourismDto(
            item.getContentId(),
            item.getContentTypeId(),
            TYPE_NAMES.get(item.getContentTypeId()),
            item.getTitle(),
            blankToNull(item.getAddr1()),
            blankToNull(item.getAddr2()),
            blankToNull(item.getTel()),
            parseDouble(item.getMapX()),
            parseDouble(item.getMapY()),
            parseInteger(item.getDist()),
            blankToNull(item.getFirstImage()),
            blankToNull(item.getFirstImage2()),
            item.getCat1(),
            item.getCat2(),
            item.getCat3()
        );
    }

    private static String blankToNull(String v) {
        return (v == null || v.isBlank()) ? null : v;
    }

    private static Double parseDouble(String v) {
        if (v == null || v.isBlank()) return null;
        try { return Double.parseDouble(v); } catch (NumberFormatException e) { return null; }
    }

    private static Integer parseInteger(String v) {
        if (v == null || v.isBlank()) return null;
        try { return (int) Double.parseDouble(v); } catch (NumberFormatException e) { return null; }
    }
}
