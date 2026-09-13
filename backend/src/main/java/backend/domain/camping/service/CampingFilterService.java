package backend.domain.camping.service;

import backend.domain.camping.dto.CampingFilterItemDto;
import backend.domain.camping.entity.Camping;
import backend.domain.camping.repository.CampingRepository;
import backend.domain.starindex.dto.StarScoreDto;
import backend.domain.starindex.service.StarIndexService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * 지도 화면의 조건 검색.
 *
 * 처리 순서: DB 1차 필터 → 거리 계산 → 쉼표 필드 필터 → 별보기 지수 계산 → 정렬 → 상한
 * 별보기 지수는 외부 API가 필요해 가장 마지막, 가장 좁혀진 대상에만 겁니다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CampingFilterService {

    private final CampingRepository campingRepository;
    private final StarIndexService starIndexService;

    /** 별보기 지수를 실제로 계산할 최대 개수. 넘으면 빛공해·달밝기 기준 상위만 계산합니다. */
    private static final int STAR_SCORE_LIMIT = 300;

    /** 응답 최대 건수. 지도 마커와 카드가 같은 결과를 쓰기 때문에 페이지로 자르지 않습니다. */
    private static final int MAX_SIZE = 200;
    private static final int DEFAULT_SIZE = 100;

    public enum SortBy { STAR_SCORE, DISTANCE, NAME }

    public record Request(
        String doNm,
        String sigunguNm,
        String keyword,
        Double lat,
        Double lng,
        Double radiusKm,
        List<String> induty,
        List<String> sbrs,
        Double minStarScore,
        SortBy sort,
        Integer size
    ) {}

    public record Result(int totalMatched, int returned, List<CampingFilterItemDto> items) {}

    public Result search(Request req) {
        boolean hasLocation = req.lat() != null && req.lng() != null;
        double radiusKm = req.radiusKm() != null ? req.radiusKm() : 0;

        // ── 1) DB 1차 필터 (지역·키워드·바운딩박스) ──────────────────
        Double minLat = null, maxLat = null, minLng = null, maxLng = null;
        if (hasLocation && radiusKm > 0) {
            double latDelta = radiusKm / 111.0;
            double lngDelta = radiusKm / (111.0 * Math.cos(Math.toRadians(req.lat())));
            minLat = req.lat() - latDelta;
            maxLat = req.lat() + latDelta;
            minLng = req.lng() - lngDelta;
            maxLng = req.lng() + lngDelta;
        }

        List<Camping> candidates = campingRepository.findForFilter(
            blankToNull(req.doNm()), blankToNull(req.sigunguNm()), blankToNull(req.keyword()),
            minLat, maxLat, minLng, maxLng
        );

        // ── 2) 쉼표 필드 필터: 야영장 구분 OR, 부대시설 AND ───────────
        List<String> induty = normalize(req.induty());
        List<String> sbrs = normalize(req.sbrs());

        List<Camping> filtered = candidates.stream()
            .filter(c -> induty.isEmpty() || induty.stream().anyMatch(v -> containsToken(c.getIndutyList(), v)))
            .filter(c -> sbrs.isEmpty() || sbrs.stream().allMatch(v -> containsToken(c.getSbrsCl(), v)))
            .toList();

        // ── 3) 정확한 거리 (바운딩박스는 사각형이라 반경 밖이 섞여 있음) ──
        Map<Long, Double> distances = new java.util.HashMap<>();
        if (hasLocation) {
            filtered = filtered.stream()
                .filter(c -> c.getMapY() != null && c.getMapX() != null)
                .filter(c -> {
                    double d = haversine(req.lat(), req.lng(), c.getMapY(), c.getMapX());
                    if (radiusKm > 0 && d > radiusKm) return false;
                    distances.put(c.getId(), Math.round(d * 10.0) / 10.0);
                    return true;
                })
                .toList();
        }

        int totalMatched = filtered.size();

        // ── 4) 별보기 지수: 좁혀진 대상에만 계산 ─────────────────────
        boolean needsStar = req.minStarScore() != null || req.sort() == SortBy.STAR_SCORE;
        Map<Long, StarScoreDto> scores = needsStar
            ? starIndexService.scoreCampings(filtered, STAR_SCORE_LIMIT)
            : Map.of();

        if (req.minStarScore() != null) {
            double min = req.minStarScore();
            filtered = filtered.stream()
                .filter(c -> {
                    StarScoreDto s = scores.get(c.getId());
                    return s != null && s.score() >= min;
                })
                .toList();
            totalMatched = filtered.size();
        }

        // ── 5) 정렬 + 상한 ───────────────────────────────────────────
        SortBy sort = req.sort() != null ? req.sort() : SortBy.STAR_SCORE;
        Comparator<Camping> comparator = switch (sort) {
            // 점수가 없는 캠핑장(1단계에서 잘린 곳)은 뒤로 보냅니다.
            case STAR_SCORE -> Comparator.comparingDouble(
                (Camping c) -> scores.containsKey(c.getId()) ? -scores.get(c.getId()).score() : Double.MAX_VALUE);
            case DISTANCE -> Comparator.comparingDouble(
                (Camping c) -> distances.getOrDefault(c.getId(), Double.MAX_VALUE));
            case NAME -> Comparator.comparing(Camping::getName, Comparator.nullsLast(String::compareTo));
        };

        int size = Math.min(req.size() != null && req.size() > 0 ? req.size() : DEFAULT_SIZE, MAX_SIZE);

        List<CampingFilterItemDto> items = filtered.stream()
            .sorted(comparator)
            .limit(size)
            .map(c -> {
                StarScoreDto s = scores.get(c.getId());
                return CampingFilterItemDto.of(
                    c, distances.get(c.getId()),
                    s != null ? s.score() : null,
                    s != null ? s.grade() : null
                );
            })
            .toList();

        log.info("[캠핑장 필터] 1차 {}건 → 조건 통과 {}건 → 반환 {}건", candidates.size(), totalMatched, items.size());

        return new Result(totalMatched, items.size(), items);
    }

    /** "전기,온수" 같은 쉼표 문자열에 해당 값이 항목으로 들어있는지. 부분 문자열 오탐을 막습니다. */
    private boolean containsToken(String csv, String token) {
        if (csv == null || csv.isBlank()) return false;

        return Arrays.stream(csv.split(","))
            .map(String::trim)
            .anyMatch(v -> v.equals(token));
    }

    private List<String> normalize(List<String> values) {
        if (values == null) return List.of();

        return values.stream()
            .filter(v -> v != null && !v.isBlank())
            .map(String::trim)
            .distinct()
            .toList();
    }

    private String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s;
    }

    /** Haversine 공식으로 두 좌표 간 거리(km) */
    private double haversine(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
            + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
            * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 6371.0 * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
