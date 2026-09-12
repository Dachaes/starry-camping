package backend.domain.camping.service;

import backend.domain.camping.dto.CampingDetailDto;
import backend.domain.camping.dto.CampingListDto;
import backend.domain.camping.entity.Camping;
import backend.domain.camping.repository.CampingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CampingService {

    private final CampingRepository campingRepository;
    private final CampingSyncService campingSyncService;

    /** 캠핑장 목록 조회 (지역 필터 지원). 폐업 캠핑장은 제외됩니다. */
    public Page<CampingListDto> list(String doNm, String sigunguNm, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("name"));
        Page<Camping> result;

        if (doNm != null && sigunguNm != null) {
            result = campingRepository.findOperatingByDoNmAndSigunguNm(doNm, sigunguNm, pageable);
        } else if (doNm != null) {
            result = campingRepository.findOperatingByDoNm(doNm, pageable);
        } else {
            result = campingRepository.findAllOperating(pageable);
        }

        return result.map(CampingListDto::from);
    }

    /**
     * 캠핑장 상세 조회 (이미지 포함, DB PK 기준).
     * 이미지가 아직 없으면 그자리에서 한 번 가져온다.
     * 전체를 미리 받아두지 않는 건 imageList가 캠핑장당 1호출이라 3천번을 돌려야 하기 때문.
     */
    public CampingDetailDto detail(Long id) {
        Camping camping = campingRepository.findByIdWithImages(id)
            .orElseThrow(() -> new IllegalArgumentException("캠핑장을 찾을 수 없습니다: " + id));

        if (!camping.getImages().isEmpty()) return CampingDetailDto.from(camping);

        List<String> fetched = List.of();
        try {
            fetched = campingSyncService.syncImagesIfMissing(camping.getContentId());
        } catch (Exception e) {
            // 이미지 때문에 상세 응답까지 죽으면 안 된다
            log.warn("온디맨드 이미지 동기화 실패 [contentId={}]: {}", camping.getContentId(), e.getMessage());
        }

        return CampingDetailDto.from(camping, fetched);
    }

    /** 키워드 검색 (캠핑장명 / 주소 / 시군구) */
    public Page<CampingListDto> search(String keyword, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        return campingRepository.searchByKeyword(keyword, pageable).map(CampingListDto::from);
    }

    /**
     * 위치 기반 주변 캠핑장 조회.
     * 1) 바운딩박스로 DB에서 1차 필터
     * 2) Haversine 거리 계산 후 오름차순 정렬
     * 3) size만큼 반환
     */
    public List<CampingListDto> nearby(double lat, double lng, double radiusKm, int size) {
        double latDelta = radiusKm / 111.0;
        double lngDelta = radiusKm / (111.0 * Math.cos(Math.toRadians(lat)));

        return campingRepository
            .findNearby(lat - latDelta, lat + latDelta, lng - lngDelta, lng + lngDelta)
            .stream()
            .filter(c -> c.getMapX() != null && c.getMapY() != null)
            .sorted(Comparator.comparingDouble(c -> haversine(lat, lng, c.getMapY(), c.getMapX())))
            .limit(size)
            .map(CampingListDto::from)
            .toList();
    }

    /** Haversine 공식으로 두 좌표 간 거리(km) 계산 */
    private double haversine(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
            + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
            * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 6371.0 * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
