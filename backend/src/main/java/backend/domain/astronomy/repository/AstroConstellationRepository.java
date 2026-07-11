package backend.domain.astronomy.repository;

import backend.domain.astronomy.entity.AstroConstellation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface AstroConstellationRepository extends JpaRepository<AstroConstellation, String> {

    @Query("SELECT c FROM AstroConstellation c ORDER BY c.displayRank ASC NULLS LAST, c.code ASC")
    List<AstroConstellation> findAllOrdered();
}
