package backend.external.gocamping.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

/** 고캠핑 basedList API 응답 항목. 모든 필드를 String으로 받아 파싱 실패를 방지한다. */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class CampingItem {
    private String contentId;        // 고유 ID
    private String facltNm;          // 캠핑장명
    private String lineIntro;        // 한줄소개
    private String intro;            // 소개
    private String allar;            // 전체면적
    private String facltDivNm;       // 입지구분 (산/숲/계곡/강/호수/해변/도심/기타)
    private String indutyList;       // 야영장구분 (일반야영장,자동차야영장,글램핑,카라반)
    private String lctCl;            // 지역구분
    private String doNm;             // 도
    private String sigunguNm;        // 시군구
    private String zipcode;
    private String addr1;
    private String addr2;
    private String mapX;             // 경도 (longitude)
    private String mapY;             // 위도 (latitude)
    private String tel;
    private String homepage;
    private String resveCl;          // 예약구분
    private String resveUrl;         // 예약URL
    private String mangeDivNm;       // 운영주체
    private String hvofBgnde;        // 성수기운영시작일
    private String hvofEnddle;       // 성수기운영종료일
    private String featureNm;        // 특징
    private String hprcInfo;         // 요금정보
    private String sbrsCl;           // 부대시설 (전기,온수,무선인터넷,장작판매 등 쉼표 구분)
    private String sbrsEtc;          // 부대시설기타
    private String themaEnvrnCl;     // 테마환경
    private String eqpmnLendCl;      // 장비대여
    private String animalCmgCl;      // 반려동물입장
    private String brazierCl;        // 화로대구분
    private String glampSiteCo;      // 글램핑 사이트수
    private String caravSiteCo;      // 카라반 사이트수
    private String autoSiteCo;       // 자동차야영장 사이트수
    private String gnrlSiteCo;       // 일반야영장 사이트수
    private String toiletCo;         // 화장실수
    private String swrmCo;           // 샤워실수
    private String wtrplcCo;         // 개수대수
    private String fireplceCo;       // 화로수
    private String extshrCo;         // 소화기수
    private String fireSensorCo;     // 화재감지기수
    private String glampInnerFclty;  // 글램핑내부시설
    private String caravInnerFclty;  // 카라반내부시설
    private String posblFcltyCl;     // 주변이용가능시설
    private String clturEventAt;     // 문화행사여부 Y/N
    private String exprnProgrmAt;    // 체험프로그램여부 Y/N
    private String thumbImg;         // 썸네일 이미지
    private String firstImageUrl;    // 대표 이미지
    private String openSctin;        // 공개여부
    private String createdtime;      // 생성시각 (yyyyMMddHHmmss)
    private String modifiedtime;     // 수정시각 (yyyyMMddHHmmss)
}
