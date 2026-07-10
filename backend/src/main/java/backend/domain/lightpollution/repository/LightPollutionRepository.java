package backend.domain.lightpollution.repository;

import backend.domain.lightpollution.entity.LightPollution;
import backend.domain.lightpollution.entity.LightPollutionId;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface LightPollutionRepository extends JpaRepository<LightPollution, LightPollutionId> {

    Optional<LightPollution> findByNxAndNy(int nx, int ny);

    // 정확한 격자가 없을 때 Manhattan 거리 기준 가장 가까운 격자 반환
    @Query("""
        SELECT l FROM LightPollution l
        WHERE ABS(l.nx - :nx) <= :range
          AND ABS(l.ny - :ny) <= :range
        ORDER BY ABS(l.nx - :nx) + ABS(l.ny - :ny)
        """)
    List<LightPollution> findNearest(
        @Param("nx") int nx,
        @Param("ny") int ny,
        @Param("range") int range,
        Pageable pageable
    );

    // 타일 생성용: 위경도 범위 내 모든 포인트 조회
    @Query("""
        SELECT l FROM LightPollution l
        WHERE l.latitude  BETWEEN :latMin AND :latMax
          AND l.longitude BETWEEN :lngMin AND :lngMax
        """)
    List<LightPollution> findByLatLngBounds(
        @Param("latMin") double latMin,
        @Param("latMax") double latMax,
        @Param("lngMin") double lngMin,
        @Param("lngMax") double lngMax
    );
}
