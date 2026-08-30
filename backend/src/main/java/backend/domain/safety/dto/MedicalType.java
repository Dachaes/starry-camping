package backend.domain.safety.dto;

/** 주변 의료시설 조회 타입 */
public enum MedicalType {
    ALL,        // 응급실 + 병의원 + 약국 통합
    EMERGENCY,  // 응급의료기관 (응급실)
    HOSPITAL,   // 병·의원
    PHARMACY    // 약국
}
