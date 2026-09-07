package backend.external.gocamping.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

/**
 * 고캠핑 basedList API 응답 항목. 모든 필드를 String으로 받아 파싱 실패를 방지한다.
 *
 * 필드명은 "한국관광공사 TourAPI 활용매뉴얼(고캠핑) v4.1"의 응답 항목명과 1:1로 맞춘다.
 * 이름이 한 글자만 달라도 Jackson이 조용히 null을 넣으므로 임의로 바꾸지 말 것.
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class CampingItem {
    private String contentId;        // 고유 ID
    private String facltNm;          // 야영장명
    private String lineIntro;        // 한줄소개
    private String intro;            // 소개
    private String allar;            // 전체면적 (㎡)

    private String facltDivNm;       // 사업주체 구분 (민간/공공)  ※ 입지구분이 아님
    private String mangeDivNm;       // 운영주체·관리주체 (직영/위탁)
    private String manageSttus;      // 운영상태 (운영/폐업 등)
    private String induty;           // 업종 (일반야영장,자동차야영장,글램핑,카라반)
    private String lctCl;            // 입지구분 (산/숲/계곡/강/호수/해변/섬/도심)

    private String doNm;             // 도
    private String sigunguNm;        // 시군구
    private String zipcode;
    private String addr1;
    private String addr2;
    private String mapX;             // 경도 (longitude)
    private String mapY;             // 위도 (latitude)
    private String direction;        // 오시는 길
    private String tel;
    private String homepage;

    private String resveCl;          // 예약구분
    private String resveUrl;         // 예약URL
    private String hvofBgnde;        // 휴장·휴무 기간 시작일  ※ 성수기가 아니라 '쉬는 기간'
    private String hvofEnddle;       // 휴장·휴무 기간 종료일
    private String operPdCl;         // 운영기간 (봄,여름,가을,겨울)
    private String operDeCl;         // 운영일 (평일+주말 등)

    private String featureNm;        // 특징
    private String hprcInfo;         // 요금정보 (basedList 명세에는 없음. 다른 경로로 채울 수 있어 남겨둠)
    private String sbrsCl;           // 부대시설 (전기,온수,무선인터넷,장작판매 등 쉼표 구분)
    private String sbrsEtc;          // 부대시설기타
    private String themaEnvrnCl;     // 테마환경
    private String eqpmnLendCl;      // 장비대여
    private String animalCmgCl;      // 반려동물입장
    private String brazierCl;        // 화로대구분
    private String posblFcltyCl;     // 주변이용가능시설
    private String glampInnerFclty;  // 글램핑내부시설
    private String caravInnerFclty;  // 카라반내부시설
    private String clturEventAt;     // 문화행사여부 Y/N
    private String exprnProgrmAt;    // 체험프로그램여부 Y/N

    private String glampSiteCo;      // 글램핑 사이트수
    private String caravSiteCo;      // 카라반 사이트수
    private String autoSiteCo;       // 자동차야영장 사이트수
    private String gnrlSiteCo;       // 일반야영장 사이트수

    // 사이트 바닥 재질별 개수. Y/N이 아니라 개수가 내려온다.
    private String siteBottomCl1;    // 잔디
    private String siteBottomCl2;    // 파쇄석
    private String siteBottomCl3;    // 데크
    private String siteBottomCl4;    // 자갈
    private String siteBottomCl5;    // 맨흙

    private String toiletCo;         // 화장실수
    private String swrmCo;           // 샤워실수
    private String wtrplCo;          // 개수대수  ※ wtrplcCo 아님
    private String extshrCo;         // 소화기수
    private String fireSensorCo;     // 화재감지기수

    private String thumbImg;         // 썸네일 이미지
    private String firstImageUrl;    // 대표 이미지
    private String createdtime;      // 생성시각
    private String modifiedtime;     // 수정시각
}
