package backend.domain.safety.dto;

/**
 * 재난·기상 정보 카드. 기상특보·지진·산불 등 출처가 달라도 동일한 형태로 반환한다.
 *
 * @param category   정보 종류
 * @param level      심각도 (배지 색상 구분용)
 * @param levelLabel 심각도 표시 문구 (예: 주의보, 경계, 관심)
 * @param icon       프론트 표시용 이모지
 * @param title      카드 제목 (예: 호우 주의보)
 * @param summary    한 줄 요약
 * @param region     대상 지역
 * @param announcedAt 발표·발생 시각 (원본 문자열)
 * @param source     출처 기관
 */
public record SafetyAlertDto(
    AlertCategory category,
    AlertLevel level,
    String levelLabel,
    String icon,
    String title,
    String summary,
    String region,
    String announcedAt,
    String source
) {}
