package backend.domain.astronomy.entity;

import jakarta.persistence.*;
import lombok.Getter;

import java.time.LocalDateTime;

@Entity
@Table(name = "astro_star")
@Getter
public class AstroStar {

    @Id
    @Column(name = "hip_id")
    private Integer hipId;

    @Column(name = "ra_deg")
    private Double raDeg;

    @Column(name = "dec_deg")
    private Double decDeg;

    @Column(name = "magnitude")
    private Float magnitude;

    @Column(name = "bv_index")
    private Float bvIndex;

    @Column(name = "proper_name")
    private String properName;

    @Column(name = "proper_name_ko")
    private String properNameKo;

    @Column(name = "designation")
    private String designation;

    @Column(name = "bayer")
    private String bayer;

    @Column(name = "flamsteed")
    private String flamsteed;

    @Column(name = "variable_name")
    private String variableName;

    @Column(name = "gliese")
    private String gliese;

    @Column(name = "hd")
    private String hd;

    @Column(name = "source_key")
    private String sourceKey;

    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", insertable = false, updatable = false)
    private LocalDateTime updatedAt;
}
