package backend.domain.safety.dto;

/**
 * 안전 가이드/행동요령 카드 항목.
 *
 * @param id           항목 ID
 * @param category     구분 (GUIDE / ACTION)
 * @param icon         프론트 표시용 이모지
 * @param title        제목
 * @param summary      한 줄 요약
 * @param content      상세 내용
 * @param source       콘텐츠 출처 (공공기관 자료 인용 시 표기, 자체 작성이면 null)
 * @param displayOrder 노출 순서 (카테고리 내 오름차순)
 */
public record SafetyGuideDto(
    int id,
    GuideCategory category,
    String icon,
    String title,
    String summary,
    String content,
    String source,
    int displayOrder
) {}
