package backend.domain.astronomy.entity;

import jakarta.persistence.*;
import lombok.Getter;

import java.time.LocalDateTime;

@Entity
@Table(name = "astro_constellation_content")
@Getter
public class AstroConstellationContent {

    @Id
    @Column(name = "constellation_code", length = 3)
    private String constellationCode;

    @Column(name = "best_season", length = 20)
    private String bestSeason;

    @Column(name = "best_months", columnDefinition = "smallint[]")
    private Short[] bestMonths;

    @Column(name = "description_ko", columnDefinition = "TEXT")
    private String descriptionKo;

    @Column(name = "observation_tip_ko", columnDefinition = "TEXT")
    private String observationTipKo;

    @Column(name = "audio_url", columnDefinition = "TEXT")
    private String audioUrl;

    @Column(name = "featured")
    private Boolean featured;

    @Column(name = "updated_at", insertable = false, updatable = false)
    private LocalDateTime updatedAt;
}
