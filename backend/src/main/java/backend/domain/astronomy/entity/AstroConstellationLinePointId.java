package backend.domain.astronomy.entity;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class AstroConstellationLinePointId implements Serializable {
    private String constellationCode;
    private int lineNo;
    private int pointNo;
}
