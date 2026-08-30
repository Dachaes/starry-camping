package backend.domain.safety.dto;

/** 재난·기상 정보 종류 */
public enum AlertCategory {
    WEATHER,      // 기상특보 (호우·강풍·대설·폭염 등)
    EARTHQUAKE,   // 지진
    FOREST_FIRE   // 산불위험
}
