package backend.domain.lightpollution.service;

import backend.common.util.GeoUtil;
import backend.domain.lightpollution.dto.LightPollutionDto;
import backend.domain.lightpollution.entity.LightPollution;
import backend.domain.lightpollution.repository.LightPollutionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class LightPollutionService {

    private final LightPollutionRepository lightPollutionRepository;

    // Python 스크립트 기본값과 동일
    private static final int GRID_ROUND = 3;

    /**
     * 위경도 → 기상청 격자(nx, ny) 변환 → DB 조회.
     * 정확한 격자가 없으면 인접 격자 중 가장 가까운 값 반환.
     */
    public LightPollutionDto getByLatLng(double lat, double lng) {
        int[] g = GeoUtil.latLngToNxNy(lat, lng);
        int nx = (int) Math.round((double) g[0] / GRID_ROUND) * GRID_ROUND;
        int ny = (int) Math.round((double) g[1] / GRID_ROUND) * GRID_ROUND;

        Optional<LightPollution> exact = lightPollutionRepository.findByNxAndNy(nx, ny);
        if (exact.isPresent()) {
            return LightPollutionDto.from(exact.get());
        }

        // 정확한 격자 미존재 시 ±6 범위(2 그리드 단위)에서 가장 가까운 격자 반환
        return lightPollutionRepository
            .findNearest(nx, ny, GRID_ROUND * 2, PageRequest.of(0, 1))
            .stream()
            .findFirst()
            .map(LightPollutionDto::from)
            .orElseThrow(() -> new IllegalArgumentException(
                "해당 좌표 근처에 빛 공해 데이터가 없습니다. (lat=" + lat + ", lng=" + lng + ")"
            ));
    }
}
