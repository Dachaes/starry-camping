package backend.domain.camping.service;

import backend.domain.camping.entity.Camping;
import backend.domain.camping.entity.CampingImage;
import backend.domain.camping.repository.CampingImageRepository;
import backend.domain.camping.repository.CampingRepository;
import backend.external.gocamping.GoCampingClient;
import backend.external.gocamping.dto.CampingImageItem;
import backend.external.gocamping.dto.CampingItem;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CampingSyncService {

    private final GoCampingClient goCampingClient;
    private final CampingRepository campingRepository;
    private final CampingImageRepository campingImageRepository;

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    /**
     * 고캠핑 전체 동기화 (upsert).
     * 1) API에서 전체 캠핑장 목록 수신
     * 2) DB의 기존 contentId → id 매핑을 1번 쿼리로 로드
     * 3) 기존 레코드는 id를 설정해 UPDATE, 신규는 id 없이 INSERT
     * 4) saveAll()로 배치 처리
     */
    @Transactional
    public int syncAll() {
        log.info("고캠핑 전체 동기화 시작");
        List<CampingItem> items = goCampingClient.fetchAllCampings();

        // 기존 contentId → DB id 매핑 (1 쿼리)
        Map<String, Long> existingMap = campingRepository.findAllContentIdMap()
            .stream()
            .collect(Collectors.toMap(
                CampingRepository.ContentIdView::getContentId,
                CampingRepository.ContentIdView::getId
            ));

        List<Camping> toSave = items.stream()
            .map(item -> toEntity(item, existingMap.get(item.getContentId())))
            .toList();

        campingRepository.saveAll(toSave);
        log.info("고캠핑 동기화 완료: {}개 (신규 {}, 업데이트 {})",
            toSave.size(),
            toSave.stream().filter(c -> c.getId() == null).count(),
            toSave.stream().filter(c -> c.getId() != null).count()
        );
        return toSave.size();
    }

    /**
     * 특정 캠핑장 이미지 동기화.
     * 기존 이미지를 모두 삭제하고 API에서 다시 가져온다.
     */
    @Transactional
    public int syncImages(String contentId) {
        Camping camping = campingRepository.findByContentId(contentId)
            .orElseThrow(() -> new IllegalArgumentException("캠핑장 없음: " + contentId));

        campingImageRepository.deleteByCampingId(camping.getId());

        List<CampingImageItem> imageItems = goCampingClient.fetchImages(contentId);
        List<CampingImage> images = imageItems.stream()
            .map(img -> CampingImage.builder()
                .camping(camping)
                .imageUrl(img.getImageUrl())
                .thumbnailUrl(img.getThumbnailUrl())
                .createdTime(parseDateTime(img.getCreatedtime()))
                .build())
            .toList();

        campingImageRepository.saveAll(images);
        log.info("이미지 동기화 완료 [contentId={}]: {}개", contentId, images.size());
        return images.size();
    }

    // ── 내부 변환 메서드 ────────────────────────────────────────────────────

    private Camping toEntity(CampingItem i, Long existingId) {
        Camping.CampingBuilder b = Camping.builder()
            .contentId(i.getContentId())
            .name(coalesce(i.getFacltNm(), i.getContentId()))
            .lineIntro(i.getLineIntro())
            .intro(i.getIntro())
            .doNm(i.getDoNm())
            .sigunguNm(i.getSigunguNm())
            .addr1(i.getAddr1())
            .addr2(i.getAddr2())
            .zipcode(i.getZipcode())
            .mapX(parseDouble(i.getMapX()))
            .mapY(parseDouble(i.getMapY()))
            .tel(i.getTel())
            .homepage(i.getHomepage())
            .facilityDivNm(i.getFacltDivNm())
            .indutyList(i.getInduty())
            .lctCl(i.getLctCl())
            .manageDivNm(i.getMangeDivNm())
            .manageSttus(i.getManageSttus())
            .direction(i.getDirection())
            .resveCl(i.getResveCl())
            .resveUrl(i.getResveUrl())
            .hvofBgnde(i.getHvofBgnde())
            .hvofEnddle(i.getHvofEnddle())
            .operPdCl(i.getOperPdCl())
            .operDeCl(i.getOperDeCl())
            .featureNm(i.getFeatureNm())
            .hprcInfo(i.getHprcInfo())
            .sbrsCl(i.getSbrsCl())
            .sbrsEtc(i.getSbrsEtc())
            .themaEnvrnCl(i.getThemaEnvrnCl())
            .eqpmnLendCl(i.getEqpmnLendCl())
            .animalCmgCl(i.getAnimalCmgCl())
            .brazierCl(i.getBrazierCl())
            .glampSiteCo(parseInt(i.getGlampSiteCo()))
            .caravSiteCo(parseInt(i.getCaravSiteCo()))
            .autoSiteCo(parseInt(i.getAutoSiteCo()))
            .gnrlSiteCo(parseInt(i.getGnrlSiteCo()))
            .siteGrassCo(parseInt(i.getSiteBottomCl1()))
            .siteCrushedStoneCo(parseInt(i.getSiteBottomCl2()))
            .siteDeckCo(parseInt(i.getSiteBottomCl3()))
            .siteGravelCo(parseInt(i.getSiteBottomCl4()))
            .siteSoilCo(parseInt(i.getSiteBottomCl5()))
            .toiletCo(parseInt(i.getToiletCo()))
            .swrmCo(parseInt(i.getSwrmCo()))
            .wtrplcCo(parseInt(i.getWtrplCo()))
            .extshrCo(parseInt(i.getExtshrCo()))
            .fireSensorCo(parseInt(i.getFireSensorCo()))
            .glampInnerFclty(i.getGlampInnerFclty())
            .caravInnerFclty(i.getCaravInnerFclty())
            .posblFcltyCl(i.getPosblFcltyCl())
            .clturEventAt(i.getClturEventAt())
            .exprnProgrmAt(i.getExprnProgrmAt())
            .thumbnailUrl(i.getThumbImg())
            .firstImageUrl(i.getFirstImageUrl())
            .createdTime(parseDateTime(i.getCreatedtime()))
            .modifiedTime(parseDateTime(i.getModifiedtime()))
            .syncedAt(LocalDateTime.now());

        if (existingId != null) b.id(existingId); // id 설정 → JPA merge (UPDATE)

        return b.build();
    }

    private String coalesce(String s, String fallback) {
        return (s != null && !s.isBlank()) ? s : fallback;
    }

    private Double parseDouble(String s) {
        if (s == null || s.isBlank()) return null;
        try { return Double.parseDouble(s.trim()); } catch (Exception e) { return null; }
    }

    private Integer parseInt(String s) {
        if (s == null || s.isBlank()) return null;
        try { return Integer.parseInt(s.trim()); } catch (Exception e) { return null; }
    }

    private LocalDateTime parseDateTime(String s) {
        if (s == null || s.isBlank()) return null;
        try {
            String normalized = s.replaceAll("[^0-9]", "");
            if (normalized.length() >= 14) normalized = normalized.substring(0, 14);
            return LocalDateTime.parse(normalized, DT_FMT);
        } catch (Exception e) {
            return null;
        }
    }
}
