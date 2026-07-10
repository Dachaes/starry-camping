package backend.domain.astronomy.entity;

import jakarta.persistence.*;
import lombok.Getter;

import java.time.LocalDateTime;

@Entity
@Table(name = "astro_constellation")
@Getter
public class AstroConstellation {

    @Id
    @Column(name = "code", length = 3)
    private String code;

    @Column(name = "latin_name")
    private String latinName;

    @Column(name = "genitive_name")
    private String genitiveName;

    @Column(name = "english_name")
    private String englishName;

    @Column(name = "korean_name")
    private String koreanName;

    @Column(name = "display_rank")
    private Integer displayRank;

    @Column(name = "label_ra_deg")
    private Double labelRaDeg;

    @Column(name = "label_dec_deg")
    private Double labelDecDeg;

    @Column(name = "display_config", columnDefinition = "JSONB")
    private String displayConfig;

    @Column(name = "source_key")
    private String sourceKey;

    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", insertable = false, updatable = false)
    private LocalDateTime updatedAt;
}
