package backend.domain.camping.dto;

import backend.domain.camping.entity.Camping;
import backend.domain.camping.entity.CampingImage;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.ArrayList;
import java.util.List;

@Schema(description = "캠핑장 상세 정보. 상세화면(화면3)에서 필요한 모든 정보를 포함합니다.")
public record CampingDetailDto(

    @Schema(description = "고캠핑 API 고유 ID")
    String contentId,

    @Schema(description = "캠핑장명")
    String name,

    @Schema(description = "한줄소개")
    String lineIntro,

    @Schema(description = "상세소개")
    String intro,

    @Schema(description = "특징")
    String featureNm,

    @Schema(description = "도")
    String doNm,

    @Schema(description = "시군구")
    String sigunguNm,

    @Schema(description = "주소1")
    String addr1,

    @Schema(description = "주소2")
    String addr2,

    @Schema(description = "오시는 길")
    String direction,

    @Schema(description = "경도")
    Double mapX,

    @Schema(description = "위도")
    Double mapY,

    @Schema(description = "전화번호")
    String tel,

    @Schema(description = "홈페이지 URL")
    String homepage,

    @Schema(description = "예약구분. 없음/전화+인터넷/인터넷/전화")
    String resveCl,

    @Schema(description = "예약URL")
    String resveUrl,

    @Schema(description = "야영장 구분(업종). 쉼표 구분", example = "일반야영장,글램핑")
    String indutyList,

    @Schema(description = "입지구분. 산/숲/계곡/강/호수/해변/섬/도심", example = "계곡")
    String lctCl,

    @Schema(description = "사업주체 구분. 민간/공공", example = "민간")
    String facilityDivNm,

    @Schema(description = "운영주체·관리주체. 직영/위탁", example = "직영")
    String manageDivNm,

    @Schema(description = "운영상태. 운영/폐업 등", example = "운영")
    String manageSttus,

    @Schema(description = "부대시설. 쉼표 구분 (전기/온수/무선인터넷/장작판매/화장실/샤워실 등)")
    String sbrsCl,

    @Schema(description = "부대시설기타")
    String sbrsEtc,

    @Schema(description = "테마환경. 쉼표 구분 (봄/여름/가을/겨울/낚시/해수욕 등)")
    String themaEnvrnCl,

    @Schema(description = "장비대여. 쉼표 구분 (텐트/매트/화로대/취사도구 등)")
    String eqpmnLendCl,

    @Schema(description = "반려동물입장. 불가능/가능/가능(소형견)")
    String animalCmgCl,

    @Schema(description = "화로대구분. 개별/공동/불가")
    String brazierCl,

    @Schema(description = "글램핑 사이트수")
    Integer glampSiteCo,

    @Schema(description = "카라반 사이트수")
    Integer caravSiteCo,

    @Schema(description = "자동차야영장 사이트수")
    Integer autoSiteCo,

    @Schema(description = "일반야영장 사이트수")
    Integer gnrlSiteCo,

    @Schema(description = "사이트 바닥 재질. 개수가 1 이상인 것만 쉼표로 묶어 내려줍니다.", example = "파쇄석,데크")
    String siteBottomCl,

    @Schema(description = "화장실수")
    Integer toiletCo,

    @Schema(description = "샤워실수")
    Integer swrmCo,

    @Schema(description = "개수대수")
    Integer wtrplcCo,

    @Schema(description = "소화기수")
    Integer extshrCo,

    @Schema(description = "화재감지기수")
    Integer fireSensorCo,

    @Schema(description = "글램핑내부시설")
    String glampInnerFclty,

    @Schema(description = "카라반내부시설")
    String caravInnerFclty,

    @Schema(description = "주변이용가능시설")
    String posblFcltyCl,

    @Schema(description = "문화행사여부. Y=있음, N=없음")
    String clturEventAt,

    @Schema(description = "체험프로그램여부. Y=있음, N=없음")
    String exprnProgrmAt,

    @Schema(description = "휴장·휴무 기간 시작일. 성수기 운영일이 아니라 쉬는 기간입니다.")
    String hvofBgnde,

    @Schema(description = "휴장·휴무 기간 종료일")
    String hvofEnddle,

    @Schema(description = "운영기간. 쉼표 구분", example = "봄,여름,가을,겨울")
    String operPdCl,

    @Schema(description = "운영일", example = "평일+주말")
    String operDeCl,

    @Schema(description = "대표 이미지 URL")
    String firstImageUrl,

    @Schema(description = "썸네일 이미지 URL")
    String thumbnailUrl,

    @Schema(description = "화면 표시용 이미지 URL. thumbnailUrl → firstImageUrl 순으로 고른 값이며, 둘 다 없으면 null입니다.")
    String mainImageUrl,

    @Schema(description = "추가 이미지 URL 목록 (imageList API 동기화 후 제공)")
    List<String> imageUrls

) {
    /** 사이트 바닥 재질 라벨 순서. 고캠핑 siteBottomCl1~5 순서와 같습니다. */
    private static final String[] SITE_BOTTOM_LABELS = {"잔디", "파쇄석", "데크", "자갈", "맨흙"};

    public static CampingDetailDto from(Camping c) {
        return from(c, c.getImages().stream()
            .map(CampingImage::getImageUrl)
            .filter(url -> url != null && !url.isBlank())
            .toList());
    }

    /**
     * 이미지를 따로 받는 버전.
     * 상세 조회 중 온디맨드로 방금 가져온 이미지는 엔티티에 반영되지 않아 직접 넘긴다.
     */
    public static CampingDetailDto from(Camping c, List<String> imageUrls) {
        return new CampingDetailDto(
            c.getContentId(), c.getName(), c.getLineIntro(), c.getIntro(), c.getFeatureNm(),
            c.getDoNm(), c.getSigunguNm(), c.getAddr1(), c.getAddr2(), c.getDirection(),
            c.getMapX(), c.getMapY(), c.getTel(), c.getHomepage(),
            c.getResveCl(), c.getResveUrl(),
            c.getIndutyList(), c.getLctCl(), c.getFacilityDivNm(),
            c.getManageDivNm(), c.getManageSttus(),
            c.getSbrsCl(), c.getSbrsEtc(),
            c.getThemaEnvrnCl(), c.getEqpmnLendCl(), c.getAnimalCmgCl(), c.getBrazierCl(),
            c.getGlampSiteCo(), c.getCaravSiteCo(), c.getAutoSiteCo(), c.getGnrlSiteCo(),
            siteBottomOf(c),
            c.getToiletCo(), c.getSwrmCo(), c.getWtrplcCo(), c.getExtshrCo(), c.getFireSensorCo(),
            c.getGlampInnerFclty(), c.getCaravInnerFclty(), c.getPosblFcltyCl(),
            c.getClturEventAt(), c.getExprnProgrmAt(),
            c.getHvofBgnde(), c.getHvofEnddle(), c.getOperPdCl(), c.getOperDeCl(),
            c.getFirstImageUrl(), c.getThumbnailUrl(), c.getMainImageUrl(), imageUrls
        );
    }

    /** 바닥 재질별 개수를 "파쇄석,데크" 같은 라벨 문자열로 묶습니다. 전부 0이면 null. */
    private static String siteBottomOf(Camping c) {
        Integer[] counts = {
            c.getSiteGrassCo(), c.getSiteCrushedStoneCo(), c.getSiteDeckCo(),
            c.getSiteGravelCo(), c.getSiteSoilCo()
        };

        List<String> labels = new ArrayList<>();
        for (int i = 0; i < counts.length; i++) {
            if (counts[i] != null && counts[i] > 0) labels.add(SITE_BOTTOM_LABELS[i]);
        }

        return labels.isEmpty() ? null : String.join(",", labels);
    }
}
