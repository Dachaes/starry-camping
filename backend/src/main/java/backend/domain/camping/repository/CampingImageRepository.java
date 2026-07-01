package backend.domain.camping.repository;

import backend.domain.camping.entity.CampingImage;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CampingImageRepository extends JpaRepository<CampingImage, Long> {
    void deleteByCampingId(Long campingId);
}
