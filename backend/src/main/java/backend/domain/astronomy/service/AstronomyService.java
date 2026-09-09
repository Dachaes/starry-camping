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


    /**
     * 전체 별자리 조회
     */
    @Cacheable("astronomy-constellations")
    public List<ConstellationResponse> getAllConstellations() {

        List<AstroConstellation> constellations =
                constellationRepository.findAllOrdered();

        Map<String, AstroConstellationContent> contentMap =
                buildContentMap();

        return constellations.stream()
                .map(c ->
                        ConstellationResponse.from(
                                c,
                                contentMap.get(c.getCode())
                        )
                )
                .collect(Collectors.toCollection(ArrayList::new));
    }


    /**
     * Featured 별자리 조회
     */
    @Cacheable("astronomy-featured")
    public List<ConstellationDetailResponse> getFeaturedConstellations() {

        List<AstroConstellationContent> featuredContents =
                contentRepository.findByFeaturedTrue();

        /*
         * 이 List는 Redis에 직접 저장되는 반환값이 아니라
         * Repository 조회용 내부 변수이므로 toList() 사용해도 무방
         */
        List<String> codes = featuredContents.stream()
                .map(AstroConstellationContent::getConstellationCode)
                .toList();

        Map<String, AstroConstellation> constellationMap =
                constellationRepository.findAllById(codes)
                        .stream()
                        .collect(
                                Collectors.toMap(
                                        AstroConstellation::getCode,
                                        c -> c
                                )
                        );

        /*
         * Redis에 직접 캐시되는 반환값이므로
         * ArrayList로 명확하게 생성
         */
        return featuredContents.stream()
                .filter(cc ->
                        constellationMap.containsKey(
                                cc.getConstellationCode()
                        )
                )
                .map(cc ->
                        ConstellationDetailResponse.from(
                                constellationMap.get(
                                        cc.getConstellationCode()
                                ),
                                cc
                        )
                )
                .collect(Collectors.toCollection(ArrayList::new));
    }


    /**
     * 별자리 상세 조회
     */
    @Cacheable(
            value = "astronomy-constellation-detail",
            key = "#code"
    )
    public ConstellationDetailResponse getConstellationDetail(String code) {

        String upperCode = code.toUpperCase();

        AstroConstellation constellation =
                constellationRepository.findById(upperCode)
                        .orElseThrow(
                                () -> new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "별자리를 찾을 수 없습니다: " + upperCode
                                )
                        );

        AstroConstellationContent content =
                contentRepository.findById(upperCode)
                        .orElse(null);

        return ConstellationDetailResponse.from(
                constellation,
                content
        );
    }


    /**
     * 별 조회
     */
    @Cacheable(
            value = "astronomy-stars",
            key = "#maxMagnitude"
    )
    public List<StarResponse> getStars(float maxMagnitude) {

        return starRepository.findByMaxMagnitude(maxMagnitude)
                .stream()
                .map(StarResponse::from)
                .collect(Collectors.toCollection(ArrayList::new));
    }


    /**
     * 별자리 선 조회
     */
    @Cacheable("astronomy-lines")
    public List<ConstellationLineResponse> getConstellationLines() {

        return buildLineResponses();
    }


    /**
     * 천문 카탈로그 조회
     */
    @Cacheable(
            value = "astronomy-catalog",
            key = "#maxMagnitude"
    )
    public AstronomyCatalogResponse getCatalog(float maxMagnitude) {

        List<AstroConstellation> constellations =
                constellationRepository.findAllOrdered();

        Map<String, AstroConstellationContent> contentMap =
                buildContentMap();


        /*
         * Catalog DTO 내부에 들어가는 List도
         * ArrayList로 만들어서 직렬화 안정성 확보
         */
        List<ConstellationDetailResponse> constellationResponses =
                constellations.stream()
                        .map(c ->
                                ConstellationDetailResponse.from(
                                        c,
                                        contentMap.get(c.getCode())
                                )
                        )
                        .collect(
                                Collectors.toCollection(ArrayList::new)
                        );


        List<StarResponse> stars =
                starRepository.findByMaxMagnitude(maxMagnitude)
                        .stream()
                        .map(StarResponse::from)
                        .collect(
                                Collectors.toCollection(ArrayList::new)
                        );


        List<ConstellationLineResponse> lines =
                buildLineResponses();


        return new AstronomyCatalogResponse(
                "1",
                Instant.now(),
                constellationResponses,
                stars,
                lines
        );
    }


    /**
     * 별자리 Content Map 생성
     */
    private Map<String, AstroConstellationContent> buildContentMap() {

        return contentRepository.findAll()
                .stream()
                .collect(
                        Collectors.toMap(
                                AstroConstellationContent::getConstellationCode,
                                cc -> cc
                        )
                );
    }


    /**
     * 별자리 선 데이터 구성
     */
    private List<ConstellationLineResponse> buildLineResponses() {

        List<AstroConstellationLinePoint> allPoints =
                linePointRepository.findAllOrdered();


        /*
         * 이미 정렬된 상태이므로
         * LinkedHashMap으로 순서를 유지
         */
        Map<
                String,
                Map<Integer, List<ConstellationLinePointResponse>>
                > grouped = new LinkedHashMap<>();


        for (AstroConstellationLinePoint p : allPoints) {

            grouped
                    .computeIfAbsent(
                            p.getConstellationCode(),
                            k -> new LinkedHashMap<>()
                    )
                    .computeIfAbsent(
                            p.getLineNo(),
                            k -> new ArrayList<>()
                    )
                    .add(
                            ConstellationLinePointResponse.from(p)
                    );
        }


        /*
         * 내부 LineGroup List와
         * 최상위 Response List 모두 ArrayList로 생성
         */
        return grouped.entrySet()
                .stream()
                .map(entry -> {

                    List<ConstellationLineResponse.LineGroup> lineGroups =
                            entry.getValue()
                                    .entrySet()
                                    .stream()
                                    .map(lineEntry ->
                                            new ConstellationLineResponse.LineGroup(
                                                    lineEntry.getKey(),
                                                    lineEntry.getValue()
                                            )
                                    )
                                    .collect(
                                            Collectors.toCollection(
                                                    ArrayList::new
                                            )
                                    );

                    return new ConstellationLineResponse(
                            entry.getKey(),
                            lineGroups
                    );
                })
                .collect(
                        Collectors.toCollection(ArrayList::new)
                );
    }
}