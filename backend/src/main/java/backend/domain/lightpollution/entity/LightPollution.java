package backend.domain.lightpollution.entity;

import jakarta.persistence.*;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(name = "light_pollution")
@IdClass(LightPollutionId.class)
@Getter
public class LightPollution {

    @Id
    @Column(name = "nx")
    private int nx;

    @Id
    @Column(name = "ny")
    private int ny;

    @Column(name = "latitude")
    private Double latitude;

    @Column(name = "longitude")
    private Double longitude;

    // SMALLINT → Short
    @Column(name = "source_year", columnDefinition = "SMALLINT")
    private Short sourceYear;

    // NUMERIC(6,3) → BigDecimal
    @Column(name = "mpsas", precision = 6, scale = 3)
    private BigDecimal mpsas;

    @Column(name = "brightness_ratio")
    private Double brightnessRatio;

    @Column(name = "bortle", columnDefinition = "SMALLINT")
    private Short bortle;

    @Column(name = "data_version", length = 50)
    private String dataVersion;

    @Column(name = "fetched_at", insertable = false, updatable = false)
    private OffsetDateTime fetchedAt;
}
