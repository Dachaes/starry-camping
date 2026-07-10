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

    Optional<Camping> findByContentId(String contentId);

    Page<Camping> findByDoNmAndSigunguNm(String doNm, String sigunguNm, Pageable pageable);

    Page<Camping> findByDoNm(String doNm, Pageable pageable);

    @Query("SELECT c FROM Camping c WHERE c.name LIKE %:keyword% OR c.addr1 LIKE %:keyword% OR c.sigunguNm LIKE %:keyword%")
    Page<Camping> searchByKeyword(@Param("keyword") String keyword, Pageable pageable);

    // 위경도 바운딩박스 안의 캠핑장 — 서비스 레이어에서 Haversine 거리 정렬
    @Query("SELECT c FROM Camping c WHERE " +
        "c.mapY IS NOT NULL AND c.mapX IS NOT NULL AND " +
        "c.mapY BETWEEN :minLat AND :maxLat AND " +
        "c.mapX BETWEEN :minLng AND :maxLng")
    List<Camping> findNearby(
        @Param("minLat") double minLat, @Param("maxLat") double maxLat,
        @Param("minLng") double minLng, @Param("maxLng") double maxLng
    );

    // 상세 조회: images FETCH JOIN (N+1 방지)
    @Query("SELECT c FROM Camping c LEFT JOIN FETCH c.images WHERE c.id = :id")
    Optional<Camping> findByIdWithImages(@Param("id") Long id);

    @Query("SELECT c FROM Camping c LEFT JOIN FETCH c.images WHERE c.contentId = :contentId")
    Optional<Camping> findByContentIdWithImages(@Param("contentId") String contentId);

    // 별보기 지수 랭킹용: 좌표가 있는 전체 캠핑장
    @Query("SELECT c FROM Camping c WHERE c.mapX IS NOT NULL AND c.mapY IS NOT NULL")
    List<Camping> findAllWithLocation();

    // 동기화 upsert용: contentId ↔ DB id 매핑 (전체 로우 로딩 없이 경량 조회)
    @Query("SELECT c.contentId AS contentId, c.id AS id FROM Camping c")
    List<ContentIdView> findAllContentIdMap();

    interface ContentIdView {
        String getContentId();
        Long getId();
    }
}
