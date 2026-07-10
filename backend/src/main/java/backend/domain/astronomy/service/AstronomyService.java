package backend.domain.astronomy.service;

import backend.domain.astronomy.dto.*;
import backend.domain.astronomy.entity.AstroConstellation;
import backend.domain.astronomy.entity.AstroConstellationContent;
import backend.domain.astronomy.entity.AstroConstellationLinePoint;
import backend.domain.astronomy.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AstronomyService {

    private final AstroConstellationRepository constellationRepository;
    private final AstroConstellationContentRepository contentRepository;
    private final AstroStarRepository starRepository;
    private final AstroConstellationLinePointRepository linePointRepository;

    @Cacheable("astronomy-constellations")
    public List<ConstellationResponse> getAllConstellations() {
        List<AstroConstellation> constellations = constellationRepository.findAllOrdered();
        Map<String, AstroConstellationContent> contentMap = buildContentMap();
        return constellations.stream()
            .map(c -> ConstellationResponse.from(c, contentMap.get(c.getCode())))
            .toList();
    }

    @Cacheable("astronomy-featured")
    public List<ConstellationDetailResponse> getFeaturedConstellations() {
        List<AstroConstellationContent> featuredContents = contentRepository.findByFeaturedTrue();
        List<String> codes = featuredContents.stream()
            .map(AstroConstellationContent::getConstellationCode)
            .toList();
        Map<String, AstroConstellation> constellationMap = constellationRepository.findAllById(codes).stream()
            .collect(Collectors.toMap(AstroConstellation::getCode, c -> c));
        return featuredContents.stream()
            .filter(cc -> constellationMap.containsKey(cc.getConstellationCode()))
            .map(cc -> ConstellationDetailResponse.from(constellationMap.get(cc.getConstellationCode()), cc))
            .toList();
    }

    @Cacheable(value = "astronomy-constellation-detail", key = "#code")
    public ConstellationDetailResponse getConstellationDetail(String code) {
        String upperCode = code.toUpperCase();
        AstroConstellation constellation = constellationRepository.findById(upperCode)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "별자리를 찾을 수 없습니다: " + upperCode));
        AstroConstellationContent content = contentRepository.findById(upperCode).orElse(null);
        return ConstellationDetailResponse.from(constellation, content);
    }

    @Cacheable(value = "astronomy-stars", key = "#maxMagnitude")
    public List<StarResponse> getStars(float maxMagnitude) {
        return starRepository.findByMaxMagnitude(maxMagnitude).stream()
            .map(StarResponse::from)
            .toList();
    }

    @Cacheable("astronomy-lines")
    public List<ConstellationLineResponse> getConstellationLines() {
        return buildLineResponses();
    }

    @Cacheable(value = "astronomy-catalog", key = "#maxMagnitude")
    public AstronomyCatalogResponse getCatalog(float maxMagnitude) {
        List<AstroConstellation> constellations = constellationRepository.findAllOrdered();
        Map<String, AstroConstellationContent> contentMap = buildContentMap();

        List<ConstellationDetailResponse> constellationResponses = constellations.stream()
            .map(c -> ConstellationDetailResponse.from(c, contentMap.get(c.getCode())))
            .toList();

        List<StarResponse> stars = starRepository.findByMaxMagnitude(maxMagnitude).stream()
            .map(StarResponse::from)
            .toList();

        List<ConstellationLineResponse> lines = buildLineResponses();

        return new AstronomyCatalogResponse("1", Instant.now(), constellationResponses, stars, lines);
    }

    private Map<String, AstroConstellationContent> buildContentMap() {
        return contentRepository.findAll().stream()
            .collect(Collectors.toMap(AstroConstellationContent::getConstellationCode, cc -> cc));
    }

    private List<ConstellationLineResponse> buildLineResponses() {
        List<AstroConstellationLinePoint> allPoints = linePointRepository.findAllOrdered();

        // 이미 정렬된 상태이므로 LinkedHashMap으로 순서 유지하며 그룹핑
        Map<String, Map<Integer, List<ConstellationLinePointResponse>>> grouped = new LinkedHashMap<>();
        for (AstroConstellationLinePoint p : allPoints) {
            grouped
                .computeIfAbsent(p.getConstellationCode(), k -> new LinkedHashMap<>())
                .computeIfAbsent(p.getLineNo(), k -> new ArrayList<>())
                .add(ConstellationLinePointResponse.from(p));
        }

        return grouped.entrySet().stream()
            .map(entry -> new ConstellationLineResponse(
                entry.getKey(),
                entry.getValue().entrySet().stream()
                    .map(lineEntry -> new ConstellationLineResponse.LineGroup(lineEntry.getKey(), lineEntry.getValue()))
                    .toList()
            ))
            .toList();
    }
}
