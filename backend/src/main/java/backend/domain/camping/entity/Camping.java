package backend.domain.camping.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
    name = "camping",
    indexes = {
        @Index(name = "idx_camping_location", columnList = "map_y, map_x"),
        @Index(name = "idx_camping_region",   columnList = "do_nm, sigungu_nm"),
        @Index(name = "idx_camping_induty",   columnList = "induty_list")
    }
)
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Camping {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "content_id", unique = true, nullable = false, length = 20)
    private String contentId;

    @Column(name = "name", nullable = false, length = 200)
    private String name;

    @Column(name = "line_intro", columnDefinition = "TEXT")
    private String lineIntro;

    @Column(name = "intro", columnDefinition = "TEXT")
    private String intro;

    @Column(name = "do_nm", length = 50)
    private String doNm;

    @Column(name = "sigungu_nm", length = 50)
    private String sigunguNm;

    @Column(name = "addr1", columnDefinition = "TEXT")
    private String addr1;

    @Column(name = "addr2", length = 200)
    private String addr2;

    @Column(name = "zipcode", length = 10)
    private String zipcode;

    @Column(name = "map_x")
    private Double mapX;

    @Column(name = "map_y")
    private Double mapY;

    @Column(name = "tel", length = 50)
    private String tel;

    @Column(name = "homepage", columnDefinition = "TEXT")
    private String homepage;

    // ── 분류 ───────────────────────────────────────────────────────────────

    /** 사업주체 구분. 민간/공공 (고캠핑 facltDivNm) */
    @Column(name = "facility_div_nm", length = 50)
    private String facilityDivNm;

    /** 업종. 일반야영장,자동차야영장,글램핑,카라반 (고캠핑 induty) */
    @Column(name = "induty_list", columnDefinition = "TEXT")
    private String indutyList;

    /** 입지구분. 산/숲/계곡/강/호수/해변/섬/도심 (고캠핑 lctCl) */
    @Column(name = "lct_cl", length = 100)
    private String lctCl;

    // ── 예약/운영 ──────────────────────────────────────────────────────────

    /** 운영주체·관리주체. 직영/위탁 */
    @Column(name = "manage_div_nm", length = 100)
    private String manageDivNm;

    /** 운영상태. 운영/폐업 등. 목록·검색 조회에서 폐업을 걸러내는 데 사용. */
    @Column(name = "manage_sttus", length = 50)
    private String manageSttus;

    @Column(name = "resve_cl", length = 50)
    private String resveCl;

    @Column(name = "resve_url", columnDefinition = "TEXT")
    private String resveUrl;

    /** 휴장·휴무 기간 시작일. 성수기 운영일이 아니라 '쉬는 기간' */
    @Column(name = "hvof_bgnde", length = 20)
    private String hvofBgnde;

    /** 휴장·휴무 기간 종료일 */
    @Column(name = "hvof_enddl", length = 20)
    private String hvofEnddle;

    /** 운영기간. 봄,여름,가을,겨울 */
    @Column(name = "oper_pd_cl", length = 100)
    private String operPdCl;

    /** 운영일. 평일+주말 등 */
    @Column(name = "oper_de_cl", length = 100)
    private String operDeCl;

    // ── 소개 ───────────────────────────────────────────────────────────────

    @Column(name = "feature_nm", columnDefinition = "TEXT")
    private String featureNm;

    /** 오시는 길 */
    @Column(name = "direction", columnDefinition = "TEXT")
    private String direction;

    // ── 시설/편의 ──────────────────────────────────────────────────────────

    @Column(name = "sbrs_cl", columnDefinition = "TEXT")
    private String sbrsCl;

    @Column(name = "sbrs_etc", columnDefinition = "TEXT")
    private String sbrsEtc;

    @Column(name = "thema_envrn_cl", columnDefinition = "TEXT")
    private String themaEnvrnCl;

    @Column(name = "eqpmn_lend_cl", columnDefinition = "TEXT")
    private String eqpmnLendCl;

    @Column(name = "animal_cmg_cl", length = 50)
    private String animalCmgCl;

    @Column(name = "brazier_cl", length = 50)
    private String brazierCl;

    @Column(name = "glamp_inner_fclty", columnDefinition = "TEXT")
    private String glampInnerFclty;

    @Column(name = "carav_inner_fclty", columnDefinition = "TEXT")
    private String caravInnerFclty;

    @Column(name = "posbl_fclty_cl", columnDefinition = "TEXT")
    private String posblFcltyCl;

    @Column(name = "cltur_event_at", length = 1)
    private String clturEventAt;

    @Column(name = "exprn_prgrm_at", length = 1)
    private String exprnProgrmAt;

    // ── 사이트 수 ──────────────────────────────────────────────────────────

    @Column(name = "glamp_site_co")
    private Integer glampSiteCo;

    @Column(name = "carav_site_co")
    private Integer caravSiteCo;

    @Column(name = "auto_site_co")
    private Integer autoSiteCo;

    @Column(name = "general_site_co")
    private Integer gnrlSiteCo;

    // 사이트 바닥 재질별 개수 (고캠핑 siteBottomCl1~5). 개수입니다.

    /** 잔디 */
    @Column(name = "site_grass_co")
    private Integer siteGrassCo;

    /** 파쇄석 */
    @Column(name = "site_crushed_stone_co")
    private Integer siteCrushedStoneCo;

    /** 데크 */
    @Column(name = "site_deck_co")
    private Integer siteDeckCo;

    /** 자갈 */
    @Column(name = "site_gravel_co")
    private Integer siteGravelCo;

    /** 맨흙 */
    @Column(name = "site_soil_co")
    private Integer siteSoilCo;

    // ── 안전/위생 시설 수 ──────────────────────────────────────────────────

    @Column(name = "toilet_co")
    private Integer toiletCo;

    @Column(name = "swrm_co")
    private Integer swrmCo;

    @Column(name = "wtrplc_co")
    private Integer wtrplcCo;

    /** 소화기 수 */
    @Column(name = "extshr_co")
    private Integer extshrCo;

    @Column(name = "fire_sensor_co")
    private Integer fireSensorCo;

    // ── 이미지 ─────────────────────────────────────────────────────────────

    @Column(name = "thumbnail_url", columnDefinition = "TEXT")
    private String thumbnailUrl;

    @Column(name = "first_image_url", columnDefinition = "TEXT")
    private String firstImageUrl;

    // ── 메타 ───────────────────────────────────────────────────────────────

    @Column(name = "created_time")
    private LocalDateTime createdTime;

    @Column(name = "modified_time")
    private LocalDateTime modifiedTime;

    @Column(name = "synced_at", nullable = false)
    private LocalDateTime syncedAt;

    /**
     * 화면에 띄울 대표 이미지 하나를 고릅니다. 썸네일 우선, 없으면 대표 이미지.
     *
     * 고캠핑은 값이 없을 때 firstImageUrl을 빈 문자열로 내려주므로 null 검사만으로는 부족합니다.
     * 둘 다 없으면 null을 돌려주어, 화면에서 null 하나만 보면 되도록 합니다.
     */
    public String getMainImageUrl() {
        if (thumbnailUrl != null && !thumbnailUrl.isBlank()) return thumbnailUrl;
        if (firstImageUrl != null && !firstImageUrl.isBlank()) return firstImageUrl;
        return null;
    }

    @OneToMany(mappedBy = "camping", cascade = CascadeType.ALL, orphanRemoval = false)
    @Builder.Default
    private List<CampingImage> images = new ArrayList<>();
}
