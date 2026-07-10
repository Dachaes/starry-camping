package backend.domain.lightpollution.service;

import backend.common.util.GeoUtil;
import backend.domain.lightpollution.dto.LightPollutionDto;
import backend.domain.lightpollution.entity.LightPollution;
import backend.domain.lightpollution.repository.LightPollutionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class LightPollutionService {

    private final LightPollutionRepository lightPollutionRepository;

    private static final int GRID_ROUND = 3;
    private static final int TILE_SIZE   = 256;
    private static final int RENDER_SIZE = 64;   // 64x64 렌더 후 256x256 스케일업

    /** 위경도 → Bortle 등급 반환 (기존 기능) */
    public LightPollutionDto getByLatLng(double lat, double lng) {
        int[] g = GeoUtil.latLngToNxNy(lat, lng);
        int nx = (int) Math.round((double) g[0] / GRID_ROUND) * GRID_ROUND;
        int ny = (int) Math.round((double) g[1] / GRID_ROUND) * GRID_ROUND;

        Optional<LightPollution> exact = lightPollutionRepository.findByNxAndNy(nx, ny);
        if (exact.isPresent()) return LightPollutionDto.from(exact.get());

        return lightPollutionRepository
            .findNearest(nx, ny, GRID_ROUND * 2, PageRequest.of(0, 1))
            .stream().findFirst()
            .map(LightPollutionDto::from)
            .orElseThrow(() -> new IllegalArgumentException(
                "해당 좌표 근처에 빛 공해 데이터가 없습니다. (lat=" + lat + ", lng=" + lng + ")"
            ));
    }

    /**
     * OSMDroid 오버레이용 빛공해 타일 PNG 생성.
     * Web Mercator z/x/y → lat/lng 범위 → DB 조회 → IDW 보간 → PNG 반환.
     */
    public byte[] generateTile(int z, int x, int y) throws IOException {
        // 1. 타일 → lat/lng 경계
        double latMax = tile2lat(y, z);
        double latMin = tile2lat(y + 1, z);
        double lngMin = tile2lng(x, z);
        double lngMax = tile2lng(x + 1, z);

        // 보간용 여백 30%
        double dLat = (latMax - latMin) * 0.3;
        double dLng = (lngMax - lngMin) * 0.3;
        List<LightPollution> points = lightPollutionRepository.findByLatLngBounds(
            latMin - dLat, latMax + dLat, lngMin - dLng, lngMax + dLng
        );

        // 2. 64×64 픽셀 렌더링
        BufferedImage small = new BufferedImage(RENDER_SIZE, RENDER_SIZE, BufferedImage.TYPE_INT_ARGB);
        for (int py = 0; py < RENDER_SIZE; py++) {
            double lat = latMax - (latMax - latMin) * py / (double) RENDER_SIZE;
            for (int px = 0; px < RENDER_SIZE; px++) {
                double lng = lngMin + (lngMax - lngMin) * px / (double) RENDER_SIZE;
                double bortle = interpolate(lat, lng, points);
                small.setRGB(px, py, bortleToArgb(bortle));
            }
        }

        // 3. 256×256 바이리니어 스케일업 (도시 불빛 블러 효과)
        BufferedImage tile = new BufferedImage(TILE_SIZE, TILE_SIZE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = tile.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.drawImage(small, 0, 0, TILE_SIZE, TILE_SIZE, null);
        g2.dispose();

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(tile, "PNG", baos);
        return baos.toByteArray();
    }

    // ── 타일 좌표 → 위경도 변환 (Web Mercator) ──────────────────────────────

    private static double tile2lat(int y, int z) {
        double n = Math.PI - 2.0 * Math.PI * y / Math.pow(2, z);
        return Math.toDegrees(Math.atan(Math.sinh(n)));
    }

    private static double tile2lng(int x, int z) {
        return x / Math.pow(2, z) * 360.0 - 180.0;
    }

    // ── IDW 보간 (Inverse Distance Weighting) ───────────────────────────────

    private static double interpolate(double lat, double lng, List<LightPollution> points) {
        if (points.isEmpty()) return 0.0; // 데이터 없음 → 투명

        double sumW = 0, sumV = 0;
        for (LightPollution p : points) {
            if (p.getLatitude() == null || p.getLongitude() == null || p.getBortle() == null) continue;
            double d2 = Math.pow(lat - p.getLatitude(), 2) + Math.pow(lng - p.getLongitude(), 2);
            if (d2 < 1e-9) return p.getBortle().doubleValue();
            double w = 1.0 / d2;
            sumW += w;
            sumV += w * p.getBortle().doubleValue();
        }
        return sumW > 0 ? sumV / sumW : 0.0;
    }

    // ── Bortle → ARGB 색상 (도시 불빛 스타일) ───────────────────────────────

    private static int bortleToArgb(double bortle) {
        if (bortle <= 0.0) return 0; // 데이터 없음 → 완전 투명

        // Bortle 1-2: 투명, 3-9: 점점 밝아지는 불빛
        if (bortle <= 2.0) return 0;

        double t = Math.min(1.0, (bortle - 2.0) / 7.0); // 0.0~1.0

        int alpha = (int) (t * 170); // 최대 alpha 170 (반투명)
        int r, g, b;

        if (t < 0.3) {
            // Bortle 3-4: 어두운 청록 (약한 오염)
            double s = t / 0.3;
            r = (int) (20 * s);
            g = (int) (60 * s);
            b = (int) (80 * (1.0 - s * 0.5));
        } else if (t < 0.65) {
            // Bortle 5-6: 황록~주황 (중간 오염)
            double s = (t - 0.3) / 0.35;
            r = (int) (20 + 200 * s);
            g = (int) (60 + 80 * (1.0 - s));
            b = (int) (50 * (1.0 - s));
        } else {
            // Bortle 7-9: 밝은 주황/흰빛 (도심)
            double s = (t - 0.65) / 0.35;
            r = 220 + (int) (35 * s);
            g = (int) (140 * (1.0 - s * 0.5));
            b = (int) (50 * (1.0 - s));
        }

        r = Math.min(255, Math.max(0, r));
        g = Math.min(255, Math.max(0, g));
        b = Math.min(255, Math.max(0, b));

        return (alpha << 24) | (r << 16) | (g << 8) | b;
    }
}
