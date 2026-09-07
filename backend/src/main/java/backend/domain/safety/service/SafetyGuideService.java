package backend.domain.safety.service;

import backend.domain.safety.dto.GuideCategory;
import backend.domain.safety.dto.SafetyGuideDto;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;

/**
 * 캠핑 안전 콘텐츠(가이드/행동요령) 제공.
 * classpath의 safety-guides.json을 기동 시 1회 로딩해 메모리에서 서빙한다.
 *
 * <p>콘텐츠 출처 — 항목별 출처는 각 항목의 source 필드 참고.
 * <ul>
 *   <li>화재 예방 수칙: 소방청 (대한민국 정책브리핑 www.korea.kr)</li>
 *   <li>화기 취급·개인 안전·시설물 안전수칙: 원주소방서</li>
 *   <li>그 외 항목: 자체 작성 (source = null)</li>
 * </ul>
 */
@Slf4j
@Service
public class SafetyGuideService {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private List<SafetyGuideDto> guides = List.of();

    @PostConstruct
    void load() {
        try (var in = new ClassPathResource("safety/safety-guides.json").getInputStream()) {
            guides = MAPPER.readValue(in, new TypeReference<List<SafetyGuideDto>>() {})
                .stream()
                .sorted(Comparator.comparing(SafetyGuideDto::category)
                    .thenComparingInt(SafetyGuideDto::displayOrder))
                .toList();
            log.info("[Safety] 안전 가이드 {}건 로딩 완료", guides.size());
        } catch (Exception e) {
            log.error("[Safety] safety-guides.json 로딩 실패: {}", e.getMessage());
        }
    }

    /** 안전 콘텐츠 조회. category가 null이면 전체 반환 */
    public List<SafetyGuideDto> getGuides(GuideCategory category) {
        if (category == null) return guides;
        return guides.stream().filter(g -> g.category() == category).toList();
    }
}
