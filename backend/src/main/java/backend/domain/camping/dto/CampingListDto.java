package backend.domain.camping.dto;

import backend.domain.camping.entity.Camping;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "캠핑장 목록 항목. 지도 마커·카드 표시에 필요한 핵심 정보만 포함합니다.")
public record CampingListDto(

    @Schema(description = "DB 기본키. 상세 조회 시 이 값을 id로 사용", example = "8")
    Long id,

    @Schema(description = "고캠핑 API 고유 ID", example = "100082")
    String contentId,

    @Schema(description = "캠핑장명", example = "연인산 계곡 캠핑장")
    String name,

    @Schema(description = "한줄소개", example = "숲속 계곡 옆 자연친화 캠핑장")
    String lineIntro,

    @Schema(description = "도", example = "경기도")
    String doNm,

    @Schema(description = "시군구", example = "가평군")
    String sigunguNm,

    @Schema(description = "주소1", example = "경기도 가평군 청평면 산천리 123-4")
    String addr1,

    @Schema(description = "경도 (mapX). 지도 마커 표시에 사용", example = "127.4102")
    Double mapX,

    @Schema(description = "위도 (mapY). 지도 마커 표시에 사용", example = "37.7734")
    Double mapY,

    @Schema(description = "야영장 구분(업종). 쉼표로 여러 타입 가능. 일반야영장/자동차야영장/글램핑/카라반", example = "일반야영장,글램핑")
    String indutyList,

    @Schema(description = "입지구분. 산/숲/계곡/강/호수/해변/섬/도심", example = "계곡")
    String lctCl,

    @Schema(description = "사업주체 구분. 민간/공공", example = "민간")
    String facilityDivNm,

    @Schema(description = "부대시설. 쉼표 구분. 전기/온수/무선인터넷/장작판매/화장실/샤워실 등", example = "전기,온수,무선인터넷")
    String sbrsCl,

    @Schema(description = "반려동물입장 여부. 불가능/가능/가능(소형견)", example = "가능(소형견)")
    String animalCmgCl,

    @Schema(description = "예약구분. 없음/전화+인터넷/인터넷/전화", example = "인터넷")
    String resveCl,

    @Schema(description = "운영상태. 운영/휴장. 휴장도 목록에 포함되므로 화면에서 배지로 구분하세요.", example = "운영")
    String manageSttus,

    @Schema(description = "썸네일 이미지 URL")
    String thumbnailUrl,

    @Schema(description = "대표 이미지 URL")
    String firstImageUrl,

    @Schema(description = "화면 표시용 이미지 URL. thumbnailUrl → firstImageUrl 순으로 고른 값이며, 둘 다 없으면 null입니다.")
    String mainImageUrl

) {
    public static CampingListDto from(Camping c) {
        return new CampingListDto(
            c.getId(), c.getContentId(), c.getName(), c.getLineIntro(),
            c.getDoNm(), c.getSigunguNm(), c.getAddr1(),
            c.getMapX(), c.getMapY(),
            c.getIndutyList(), c.getLctCl(), c.getFacilityDivNm(), c.getSbrsCl(),
            c.getAnimalCmgCl(), c.getResveCl(), c.getManageSttus(),
            c.getThumbnailUrl(), c.getFirstImageUrl(), c.getMainImageUrl()
        );
    }
}
