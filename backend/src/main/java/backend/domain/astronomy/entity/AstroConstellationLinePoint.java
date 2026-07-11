package backend.domain.astronomy.entity;

import jakarta.persistence.*;
import lombok.Getter;

@Entity
@Table(name = "astro_constellation_line_point")
@IdClass(AstroConstellationLinePointId.class)
@Getter
public class AstroConstellationLinePoint {

    @Id
    @Column(name = "constellation_code", length = 3)
    private String constellationCode;

    @Id
    @Column(name = "line_no")
    private int lineNo;

    @Id
    @Column(name = "point_no")
    private int pointNo;

    @Column(name = "ra_deg")
    private Double raDeg;

    @Column(name = "dec_deg")
    private Double decDeg;

    @Column(name = "hip_id")
    private Integer hipId;
}
