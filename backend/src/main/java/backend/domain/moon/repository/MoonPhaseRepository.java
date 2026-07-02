package backend.domain.moon.repository;

import backend.domain.moon.entity.MoonPhase;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface MoonPhaseRepository extends JpaRepository<MoonPhase, LocalDate> {
    List<MoonPhase> findByDateBetween(LocalDate start, LocalDate end);
}
