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

    @Column(name = "facility_div_nm", length = 50)
    private String facilityDivNm;

    @Column(name = "induty_list", columnDefinition = "TEXT")
    private String indutyList;

    @Column(name = "lct_cl", length = 100)
    private String lctCl;

    // ── 예약/운영 ──────────────────────────────────────────────────────────

    @Column(name = "manage_div_nm", length = 100)
    private String manageDivNm;

    @Column(name = "resve_cl", length = 50)
    private String resveCl;

    @Column(name = "resve_url", columnDefinition = "TEXT")
    private String resveUrl;

    @Column(name = "hvof_bgnde", length = 20)
    private String hvofBgnde;

    @Column(name = "hvof_enddl", length = 20)
    private String hvofEnddle;

    // ── 소개/요금 ──────────────────────────────────────────────────────────

    @Column(name = "feature_nm", columnDefinition = "TEXT")
    private String featureNm;

    @Column(name = "hprc_info", columnDefinition = "TEXT")
    private String hprcInfo;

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

    // ── 안전/위생 시설 수 ──────────────────────────────────────────────────

    @Column(name = "toilet_co")
    private Integer toiletCo;

    @Column(name = "swrm_co")
    private Integer swrmCo;

    @Column(name = "wtrplc_co")
    private Integer wtrplcCo;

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

    @OneToMany(mappedBy = "camping", cascade = CascadeType.ALL, orphanRemoval = false)
    @Builder.Default
    private List<CampingImage> images = new ArrayList<>();
}
