package backend.domain.astronomy.repository;

import backend.domain.astronomy.entity.AstroStar;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface AstroStarRepository extends JpaRepository<AstroStar, Integer> {

    @Query("SELECT s FROM AstroStar s WHERE s.magnitude IS NOT NULL AND s.magnitude <= :maxMagnitude ORDER BY s.magnitude ASC")
    List<AstroStar> findByMaxMagnitude(@Param("maxMagnitude") float maxMagnitude);
}
