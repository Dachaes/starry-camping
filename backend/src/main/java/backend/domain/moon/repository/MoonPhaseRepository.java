package backend.domain.moon.repository;

import backend.domain.moon.entity.MoonPhase;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

public interface MoonPhaseRepository extends JpaRepository<MoonPhase, LocalDate> {
    List<MoonPhase> findByDateBetween(LocalDate start, LocalDate end);

    /** 동시 요청이 같은 날짜를 저장해도 오류가 나지 않도록, 이미 있는 날짜는 건너뛴다. */
    @Modifying
    @Transactional
    @Query(value = """
        INSERT INTO moon_phase (date, moon_age, illumination, phase_code, phase_name, phase_emoji)
        VALUES (:#{#p.date}, :#{#p.moonAge}, :#{#p.illumination}, :#{#p.phaseCode}, :#{#p.phaseName}, :#{#p.phaseEmoji})
        ON CONFLICT (date) DO NOTHING
        """, nativeQuery = true)
    int insertIgnore(@Param("p") MoonPhase phase);
}
