package backend.domain.moon.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * 날짜별 달 위상 (위치 무관, 지구 전체 동일).
 * KASI API로 월 1회 조회 후 영구 보존.
 */
@Entity
@Table(name = "moon_phase")
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MoonPhase {

    @Id
    @Column(name = "date")
    private LocalDate date;

    @Column(name = "moon_age", precision = 5, scale = 2, nullable = false)
    private BigDecimal moonAge;

    @Column(name = "illumination", columnDefinition = "SMALLINT", nullable = false)
    private short illumination;

    @Column(name = "phase_code", length = 20, nullable = false)
    private String phaseCode;

    @Column(name = "phase_name", length = 30, nullable = false)
    private String phaseName;

    @Column(name = "phase_emoji", length = 5, nullable = false)
    private String phaseEmoji;

    @Column(name = "fetched_at", insertable = false, updatable = false)
    private OffsetDateTime fetchedAt;
}
