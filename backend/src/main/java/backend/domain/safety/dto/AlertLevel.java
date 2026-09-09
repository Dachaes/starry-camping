package backend.domain.safety.dto;

/** 재난·기상 경보 심각도. 프론트 배지 색상 구분용으로 출처가 달라도 4단계로 정규화한다. */
public enum AlertLevel {
    INFO,     // 관심
    CAUTION,  // 주의
    WARNING,  // 경계
    DANGER    // 심각
}
