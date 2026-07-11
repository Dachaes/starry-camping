package backend.domain.astronomy.repository;

import backend.domain.astronomy.entity.AstroConstellationContent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AstroConstellationContentRepository extends JpaRepository<AstroConstellationContent, String> {

    List<AstroConstellationContent> findByFeaturedTrue();
}
