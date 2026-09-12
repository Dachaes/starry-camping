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
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CampingSyncService {

    private final GoCampingClient goCampingClient;
    private final CampingRepository campingRepository;
    private final CampingImageRepository campingImageRepository;
    private final StringRedisTemplate redis;

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    // 고캠핑에 사진이 0장인 캠핑장이 15%라, 물어봤는데 없더라는 표시를 남겨두고 다시 안 물어본다.
    // 호출 실패는 여기 해당 없음. 응답을 받았는데 0장일 때만 남김.
    // TTL을 둔 건 그사이 사진이 올라올 수 있어서다.
    private static final String TRIED_KEY = "camping::images::tried::%s";
    private static final long TRIED_TTL_DAYS = 7;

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

    /**
     * 상세 조회에서 쓰는 온디맨드 이미지 동기화.
     * 이미 물어봤던 캠핑장이면 건너뛰고, 가져온 게 있으면 저장 후 URL을 돌려준다.
     * 조회 트랜잭션(readOnly)과 분리해야 써지므로 REQUIRES_NEW.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public List<String> syncImagesIfMissing(String contentId) {
        String key = TRIED_KEY.formatted(contentId);
        if (Boolean.TRUE.equals(redis.hasKey(key))) return List.of();

        // 호출이 실패하면 여기서 예외, 마커도 안 남음. 다음에 다시 들어오면 그때 재시도.
        List<CampingImageItem> imageItems = goCampingClient.fetchImages(contentId);

        // 정상 응답이다. 비었으면 고캠핑에 사진이 없음 > 이때만 마커를 남김.
        if (imageItems.isEmpty()) {
            redis.opsForValue().set(key, "1", TRIED_TTL_DAYS, TimeUnit.DAYS);
            log.info("이미지 없음 [contentId={}] - {}일간 재조회 안 함", contentId, TRIED_TTL_DAYS);
            return List.of();
        }

        Camping camping = campingRepository.findByContentId(contentId)
            .orElseThrow(() -> new IllegalArgumentException("캠핑장 없음: " + contentId));

        List<CampingImage> images = imageItems.stream()
            .map(img -> CampingImage.builder()
                .camping(camping)
                .imageUrl(img.getImageUrl())
                .thumbnailUrl(img.getThumbnailUrl())
                .createdTime(parseDateTime(img.getCreatedtime()))
                .build())
            .toList();

        campingImageRepository.saveAll(images);
        log.info("온디맨드 이미지 동기화 [contentId={}]: {}개", contentId, images.size());

        return images.stream()
            .map(CampingImage::getImageUrl)
            .filter(url -> url != null && !url.isBlank())
            .toList();
    }

    // ── 내부 변환 메서드 ────────────────────────────────────────────────────

    private Camping toEntity(CampingItem i, Long existingId) {
        Camping.CampingBuilder b = Camping.builder()
            .contentId(i.getContentId())
            .name(coalesce(i.getFacltNm(), i.getContentId()))
            .lineIntro(i.getLineIntro())
            .intro(i.getIntro())
            .doNm(normalizeDoNm(i.getDoNm(), i.getSigunguNm()))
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

    // ── 도 이름 정규화 ─────────────────────────────────────────────────────

    /**
     * 고캠핑이 같은 지역을 여러 이름으로 내려주어 지역 필터가 어긋나는 것을 막습니다.
     *
     * 2026-09-07 전체 동기화 기준 관측된 문제:
     *   - "강원도"(343건)와 "강원특별자치도"(215건)가 따로 저장됨
     *   - "전라북도"(86건)와 "전북특별자치도"(42건)가 따로 저장됨
     *   - "전남광주통합특별시"(270건) 한 이름에 광주광역시와 전라남도가 섞여 있음
     *
     * 현행 정식 명칭(특별자치도)으로 통일합니다.
     */
    private static final Map<String, String> DO_NM_ALIAS = Map.of(
        "강원도", "강원특별자치도",
        "전라북도", "전북특별자치도"
    );

    /** "전남광주통합특별시" 안에서 이 시군구들만 광주광역시입니다. 나머지는 전라남도. */
    private static final Set<String> GWANGJU_SIGUNGU =
        Set.of("동구", "서구", "남구", "북구", "광산구");

    private static final String MERGED_JN_GJ = "전남광주통합특별시";

    /** 표준 도 이름. 여기 없는 값이 오면 고캠핑이 새 이름을 쓰기 시작한 것이므로 경고합니다. */
    private static final Set<String> KNOWN_DO_NM = Set.of(
        "서울특별시", "부산광역시", "대구광역시", "인천광역시", "광주광역시", "대전광역시",
        "울산광역시", "세종특별자치시", "경기도", "강원특별자치도", "충청북도", "충청남도",
        "전북특별자치도", "전라남도", "경상북도", "경상남도", "제주특별자치도"
    );

    /** 같은 값으로 로그가 도배되지 않도록, 처음 본 이름만 한 번 경고합니다. */
    private static final Set<String> WARNED_DO_NM = ConcurrentHashMap.newKeySet();

    private String normalizeDoNm(String doNm, String sigunguNm) {
        if (doNm == null || doNm.isBlank()) return doNm;

        String normalized = doNm.trim();

        if (MERGED_JN_GJ.equals(normalized)) {
            normalized = GWANGJU_SIGUNGU.contains(sigunguNm != null ? sigunguNm.trim() : "")
                ? "광주광역시"
                : "전라남도";
        } else {
            normalized = DO_NM_ALIAS.getOrDefault(normalized, normalized);
        }

        if (!KNOWN_DO_NM.contains(normalized) && WARNED_DO_NM.add(normalized)) {
            log.warn("[고캠핑] 표준 목록에 없는 도 이름입니다. 지역 필터에서 누락될 수 있습니다: {}", normalized);
        }

        return normalized;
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
