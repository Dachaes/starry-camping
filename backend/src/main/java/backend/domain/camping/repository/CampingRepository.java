package backend.domain.camping.repository;

import backend.domain.camping.entity.Camping;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CampingRepository extends JpaRepository<Camping, Long> {

    /**
     * 폐업 캠핑장 제외 조건.
     *
     * 데이터는 지우지 않고 조회에서만 걸러냅니다. (통계·복구 여지를 남기기 위해)
     * manageSttus가 비어 있는 로우는 상태를 알 수 없을 뿐 폐업은 아니므로 남깁니다.
     *
     * 2026-09-05 전체 동기화(3,112건) 기준 실제로 내려온 값은 "운영" 2,989건 / "휴장" 123건뿐입니다.
     * 휴장은 시즌 휴무인 경우가 많아 재개장할 수 있으므로 목록에서 빼지 않고,
     * 화면에서 manageSttus 값으로 "휴장 중" 배지를 띄우는 방식으로 다룹니다.
     * 폐업/폐쇄는 아직 관측되지 않았지만 나중에 생길 수 있어 방어적으로 남겨 둡니다.
     */
    String OPERATING = "(c.manageSttus IS NULL OR c.manageSttus NOT IN ('폐업', '폐쇄'))";

    Optional<Camping> findByContentId(String contentId);

    @Query("SELECT c FROM Camping c WHERE " + OPERATING)
    Page<Camping> findAllOperating(Pageable pageable);

    @Query("SELECT c FROM Camping c WHERE c.doNm = :doNm AND " + OPERATING)
    Page<Camping> findOperatingByDoNm(@Param("doNm") String doNm, Pageable pageable);

    @Query("SELECT c FROM Camping c WHERE c.doNm = :doNm AND c.sigunguNm = :sigunguNm AND " + OPERATING)
    Page<Camping> findOperatingByDoNmAndSigunguNm(
        @Param("doNm") String doNm, @Param("sigunguNm") String sigunguNm, Pageable pageable
    );

    @Query("SELECT c FROM Camping c WHERE " +
        "(c.name LIKE %:keyword% OR c.addr1 LIKE %:keyword% OR c.sigunguNm LIKE %:keyword%) AND " + OPERATING)
    Page<Camping> searchByKeyword(@Param("keyword") String keyword, Pageable pageable);

    // 위경도 바운딩박스 안의 캠핑장 — 서비스 레이어에서 Haversine 거리 정렬
    @Query("SELECT c FROM Camping c WHERE " +
        "c.mapY IS NOT NULL AND c.mapX IS NOT NULL AND " +
        "c.mapY BETWEEN :minLat AND :maxLat AND " +
        "c.mapX BETWEEN :minLng AND :maxLng AND " + OPERATING)
    List<Camping> findNearby(
        @Param("minLat") double minLat, @Param("maxLat") double maxLat,
        @Param("minLng") double minLng, @Param("maxLng") double maxLng
    );

    /**
     * 필터 검색 1차 조회. DB에서 값싸게 거를 수 있는 조건만 겁니다.
     *
     * 야영장 구분(OR)·부대시설(AND)은 쉼표 문자열이라 개수가 가변이고,
     * 정확한 거리는 Haversine이 필요해서 서비스에서 걸러냅니다.
     * 좌표 조건은 바운딩박스라 1차 필터일 뿐이며, 반경 밖도 일부 들어옵니다.
     */
    @Query("SELECT c FROM Camping c WHERE " +
        "(:doNm IS NULL OR c.doNm = :doNm) AND " +
        "(:sigunguNm IS NULL OR c.sigunguNm = :sigunguNm) AND " +
        "(:keyword IS NULL OR c.name LIKE %:keyword% OR c.addr1 LIKE %:keyword%) AND " +
        "(:minLat IS NULL OR (c.mapY IS NOT NULL AND c.mapX IS NOT NULL AND " +
        "  c.mapY BETWEEN :minLat AND :maxLat AND c.mapX BETWEEN :minLng AND :maxLng)) AND " +
        OPERATING)
    List<Camping> findForFilter(
        @Param("doNm") String doNm,
        @Param("sigunguNm") String sigunguNm,
        @Param("keyword") String keyword,
        @Param("minLat") Double minLat, @Param("maxLat") Double maxLat,
        @Param("minLng") Double minLng, @Param("maxLng") Double maxLng
    );

    // 상세 조회는 폐업 여부와 무관하게 열어둡니다. (링크로 직접 들어온 경우 404 대신 정보를 보여주고,
    // 폐업 표시는 manageSttus 값으로 화면에서 처리합니다.)
    @Query("SELECT c FROM Camping c LEFT JOIN FETCH c.images WHERE c.id = :id")
    Optional<Camping> findByIdWithImages(@Param("id") Long id);

    @Query("SELECT c FROM Camping c LEFT JOIN FETCH c.images WHERE c.contentId = :contentId")
    Optional<Camping> findByContentIdWithImages(@Param("contentId") String contentId);

    // 별보기 지수 랭킹용: 좌표가 있는 운영 중인 캠핑장
    @Query("SELECT c FROM Camping c WHERE c.mapX IS NOT NULL AND c.mapY IS NOT NULL AND " + OPERATING)
    List<Camping> findAllWithLocation();

    // 동기화 upsert용: contentId ↔ DB id 매핑 (전체 로우 로딩 없이 경량 조회)
    // 폐업 로우도 갱신 대상이라 여기서는 거르지 않습니다.
    @Query("SELECT c.contentId AS contentId, c.id AS id FROM Camping c")
    List<ContentIdView> findAllContentIdMap();

    interface ContentIdView {
        String getContentId();
        Long getId();
    }
}
