package backend.domain.astronomy.repository;

import backend.domain.astronomy.entity.AstroConstellationLinePoint;
import backend.domain.astronomy.entity.AstroConstellationLinePointId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface AstroConstellationLinePointRepository
        extends JpaRepository<AstroConstellationLinePoint, AstroConstellationLinePointId> {

    @Query("SELECT p FROM AstroConstellationLinePoint p ORDER BY p.constellationCode ASC, p.lineNo ASC, p.pointNo ASC")
    List<AstroConstellationLinePoint> findAllOrdered();
}
