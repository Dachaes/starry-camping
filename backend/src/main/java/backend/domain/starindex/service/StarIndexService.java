package backend.domain.starindex.service;

import backend.common.util.GeoUtil;
import backend.domain.camping.entity.Camping;
import backend.domain.camping.repository.CampingRepository;
import backend.domain.lightpollution.entity.LightPollution;
import backend.domain.lightpollution.repository.LightPollutionRepository;
import backend.domain.lightpollution.service.LightPollutionService;
import backend.domain.moon.repository.MoonPhaseRepository;
import backend.domain.starindex.dto.StarFactorDto;
import backend.domain.starindex.dto.StarIndexDto;
import backend.domain.starindex.dto.StarRankDto;
import backend.domain.starindex.dto.StarScoreDto;
import backend.domain.weather.dto.StarWeatherFactorDto;
import backend.domain.weather.service.WeatherService;
import backend.external.openmeteo.OpenMeteoClient;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class StarIndexService {

    private final OpenMeteoClient openMeteoClient;
    private final WeatherService weatherService;
    private final LightPollutionService lightPollutionService;
    private final LightPollutionRepository lightPollutionRepository;
    private final MoonPhaseRepository moonPhaseRepository;
    private final CampingRepository campingRepository;
    private final StringRedisTemplate redis;

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static final double W_WEATHER  = 0.10;
    private static final double W_HUMIDITY = 0.08;
    private static final double W_AIR      = 0.07;
    private static final double W_LIGHT    = 0.25;
    private static final double W_CLOUD    = 0.35;
    private static final double W_MOON     = 0.15;

    private static final int STAGE1_CANDIDATES = 200;
    private static final int MAX_N = 50;

    // ═══════════════════════════════════════════════════════════════
    // 단일 지점 별보기 지수
    // ═══════════════════════════════════════════════════════════════

    public StarIndexDto calculate(double lat, double lng) {
        // KMA: 날씨·습도·구름 (5km 한국 전용 격자, Redis 1시간 캐시)
        List<StarWeatherFactorDto> kmaFactors = weatherService.getCachedStarFactors(lat, lng);
        // Open-Meteo: 대기질(PM10/PM2.5)만 사용
        JsonNode air = openMeteoClient.fetchAirQuality(lat, lng, 1);

        KmaFactorResult kma      = calcKmaFactors(kmaFactors);
        StarFactorDto airFactor   = calcAirQuality(air);
        StarFactorDto lightFactor = calcLightPollution(lat, lng);
        StarFactorDto moonFactor  = calcMoon();

        double total = round1(
            kma.weather().score()  * W_WEATHER +
            kma.humidity().score() * W_HUMIDITY +
            airFactor.score()      * W_AIR +
            lightFactor.score()    * W_LIGHT +
            kma.cloud().score()    * W_CLOUD +
            moonFactor.score()     * W_MOON
        );

        return new StarIndexDto(total, grade(total),
            kma.weather(), kma.humidity(), airFactor, lightFactor, kma.cloud(), moonFactor);
    }

    // ═══════════════════════════════════════════════════════════════
    // 캐시 사전 워밍 (스케줄러 호출)
    // ═══════════════════════════════════════════════════════════════

    public void prefetchCache() {
        List<Camping> campings = campingRepository.findAllWithLocation();

        Map<String, Short> bortleMap = lightPollutionRepository.findAll().stream()
            .filter(l -> l.getBortle() != null)
            .collect(Collectors.toMap(l -> l.getNx() + "_" + l.getNy(), LightPollution::getBortle, (a, b) -> a));

        int moonScore = moonPhaseRepository.findById(LocalDate.now())
            .map(mp -> 100 - (int) mp.getIllumination()).orElse(50);

        record Cand(double score, double lat, double lng, String kmaKey) {}

        List<Cand> top200 = campings.stream()
            .map(c -> {
                int[] g = GeoUtil.latLngToNxNy(c.getMapY(), c.getMapX());
                int nx = Math.round((float) g[0] / 3) * 3;
                int ny = Math.round((float) g[1] / 3) * 3;
                Short bortle = bortleMap.get(nx + "_" + ny);
                if (bortle == null) bortle = nearestBortle(bortleMap, nx, ny);
                int bortleVal = bortle != null ? bortle : 9;
                int lightScore = (int) Math.round((9.0 - bortleVal) / 8.0 * 100.0);
                return new Cand(lightScore * W_LIGHT + moonScore * W_MOON, c.getMapY(), c.getMapX(), nx + "_" + ny);
            })
            .sorted(Comparator.comparingDouble(Cand::score).reversed())
            .limit(STAGE1_CANDIDATES)
            .toList();

        // KMA 유니크 격자 사전 워밍
        Map<String, double[]> kmaGridCoords = new LinkedHashMap<>();
        for (Cand cd : top200) {
            kmaGridCoords.putIfAbsent(cd.kmaKey(), new double[]{cd.lat(), cd.lng()});
        }
        // rawGrid 캐시가 (var, tmfc, tmef) 기준으로 공유되므로 순차 실행으로도 충분
        // 첫 격자에서 SKY/PTY/REH 3개 API 호출 후 캐시, 이후 격자는 캐시 히트
        for (double[] coords : kmaGridCoords.values()) {
            try { weatherService.getCachedStarFactors(coords[0], coords[1]); }
            catch (Exception e) { log.warn("[StarIndex] KMA 캐시 워밍 실패: {}", e.getMessage()); }
        }

        // Open-Meteo 대기질: 유니크 0.5° 격자만 갱신
        Map<String, double[]> airGridMap = new LinkedHashMap<>();
        top200.forEach(cd -> {
            double glat = gridRound(cd.lat());
            double glng = gridRound(cd.lng());
            airGridMap.putIfAbsent(glat + "_" + glng, new double[]{glat, glng});
        });
        List<CompletableFuture<Void>> airFutures = new ArrayList<>(airGridMap.values()).stream()
            .map(coords -> CompletableFuture.runAsync(() -> forceRefreshAirGrid(coords[0], coords[1])))
            .toList();
        CompletableFuture.allOf(airFutures.toArray(CompletableFuture[]::new)).join();

        log.info("[StarIndex] 캐시 갱신 완료: KMA {}개 격자, 대기질 {}개 격자",
            kmaGridCoords.size(), airGridMap.size());
    }

    private void forceRefreshAirGrid(double lat, double lng) {
        String aKey = "starIndex::air::" + lat + "_" + lng;
        try {
            JsonNode a = openMeteoClient.fetchAirQuality(lat, lng, 1);
            redis.opsForValue().set(aKey, MAPPER.writeValueAsString(a), 1, TimeUnit.HOURS);
        } catch (Exception e) {
            log.error("[StarIndex] 대기질 격자 갱신 실패 [{},{}]: {}", lat, lng, e.getMessage());
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // 지정한 캠핑장 목록의 별보기 지수 (필터 검색용)
    // ═══════════════════════════════════════════════════════════════

    /**
     * 주어진 캠핑장들의 별보기 지수를 계산해 campingId → 점수로 돌려줍니다.
     *
     * topLocations와 같은 2단계 퍼널을 씁니다.
     *   1단계: 빛공해+달밝기(둘 다 DB)로 점수를 매겨 상위 stage1Limit개만 남김
     *   2단계: 남은 대상만 0.5° 격자로 묶어 날씨·대기질 API 호출 (Redis 1시간 캐시)
     *
     * 1단계에서 잘린 캠핑장은 결과 Map에 담기지 않습니다. 별보기 지수 정렬·하한 필터에
     * 쓰이는 값이라, 점수가 낮아 어차피 화면에 안 나올 대상까지 API를 부르지 않기 위함입니다.
     */
    public Map<Long, StarScoreDto> scoreCampings(List<Camping> campings, int stage1Limit) {
        List<Camping> targets = campings.stream()
            .filter(c -> c.getMapY() != null && c.getMapX() != null)
            .toList();

        if (targets.isEmpty()) return Map.of();

        Map<String, Short> bortleMap = lightPollutionRepository.findAll().stream()
            .filter(l -> l.getBortle() != null)
            .collect(Collectors.toMap(l -> l.getNx() + "_" + l.getNy(), LightPollution::getBortle, (a, b) -> a));

        int moonIllum = moonPhaseRepository.findById(LocalDate.now())
            .map(mp -> (int) mp.getIllumination()).orElse(50);
        int moonScore = 100 - moonIllum;

        record Candidate(Camping camping, int lightScore, String kmaKey) {}

        // ── 1단계: DB 값만으로 후보 압축 (외부 API 호출 0회) ──────────
        List<Candidate> candidates = targets.parallelStream()
            .map(c -> {
                int[] g = GeoUtil.latLngToNxNy(c.getMapY(), c.getMapX());
                int nx = Math.round((float) g[0] / 3) * 3;
                int ny = Math.round((float) g[1] / 3) * 3;
                Short bortle = bortleMap.get(nx + "_" + ny);
                if (bortle == null) bortle = nearestBortle(bortleMap, nx, ny);
                int bortleVal = bortle != null ? bortle : 9;
                int lightScore = (int) Math.round((9.0 - bortleVal) / 8.0 * 100.0);
                return new Candidate(c, lightScore, nx + "_" + ny);
            })
            .sorted(Comparator.comparingInt(Candidate::lightScore).reversed())
            .limit(Math.max(1, stage1Limit))
            .toList();

        // ── 2단계: 유니크 격자별로만 외부 조회 ────────────────────────
        Map<String, double[]> kmaGridCoords = new HashMap<>();
        for (Candidate cd : candidates) {
            kmaGridCoords.putIfAbsent(cd.kmaKey(),
                new double[]{cd.camping().getMapY(), cd.camping().getMapX()});
        }
        Map<String, List<StarWeatherFactorDto>> kmaMap = new ConcurrentHashMap<>();
        CompletableFuture.allOf(kmaGridCoords.entrySet().stream()
            .map(e -> CompletableFuture.runAsync(() -> {
                try {
                    kmaMap.put(e.getKey(), weatherService.getCachedStarFactors(e.getValue()[0], e.getValue()[1]));
                } catch (Exception ex) {
                    log.warn("[StarIndex] KMA 조회 실패 [{}]: {}", e.getKey(), ex.getMessage());
                }
            }))
            .toArray(CompletableFuture[]::new)).join();

        Map<GridKey, double[]> uniqueAirGrids = candidates.stream()
            .collect(Collectors.toMap(
                cd -> toGrid(cd.camping().getMapY(), cd.camping().getMapX()),
                cd -> new double[]{gridRound(cd.camping().getMapY()), gridRound(cd.camping().getMapX())},
                (a, b) -> a
            ));
        Map<GridKey, JsonNode> airMap = new ConcurrentHashMap<>();
        CompletableFuture.allOf(uniqueAirGrids.entrySet().stream()
            .map(e -> CompletableFuture.runAsync(() ->
                airMap.put(e.getKey(), fetchAirCached(e.getValue()[0], e.getValue()[1]))))
            .toArray(CompletableFuture[]::new)).join();

        log.info("[StarIndex] 필터 검색 점수 계산: 대상 {}개(전체 {}개), KMA {}개 격자, 대기질 {}개 격자",
            candidates.size(), targets.size(), kmaGridCoords.size(), uniqueAirGrids.size());

        Map<Long, StarScoreDto> result = new HashMap<>();
        for (Candidate cd : candidates) {
            Camping c = cd.camping();
            KmaFactorResult kma = calcKmaFactors(kmaMap.get(cd.kmaKey()));
            StarFactorDto airFactor = calcAirQuality(airMap.get(toGrid(c.getMapY(), c.getMapX())));

            double total = round1(
                kma.weather().score()  * W_WEATHER +
                kma.humidity().score() * W_HUMIDITY +
                airFactor.score()      * W_AIR +
                cd.lightScore()        * W_LIGHT +
                kma.cloud().score()    * W_CLOUD +
                moonScore              * W_MOON
            );

            result.put(c.getId(), new StarScoreDto(total, grade(total)));
        }

        return result;
    }

    // ═══════════════════════════════════════════════════════════════
    // 전국 별보기 지수 TOP N
    // ═══════════════════════════════════════════════════════════════

    public List<StarRankDto> topLocations(int n) {
        n = Math.min(n, MAX_N);

        List<Camping> campings = campingRepository.findAllWithLocation();

        Map<String, Short> bortleMap = lightPollutionRepository.findAll().stream()
            .filter(l -> l.getBortle() != null)
            .collect(Collectors.toMap(
                l -> l.getNx() + "_" + l.getNy(),
                LightPollution::getBortle,
                (a, b) -> a
            ));

        int moonIllum = moonPhaseRepository.findById(LocalDate.now())
            .map(mp -> (int) mp.getIllumination()).orElse(50);
        int moonScore = 100 - moonIllum;
        String moonDetail = moonPhaseRepository.findById(LocalDate.now())
            .map(mp -> moonIllum + "% (" + mp.getPhaseName() + ")")
            .orElse(moonIllum + "%");
        StarFactorDto moonFactor = new StarFactorDto(moonScore, W_MOON, moonDetail);

        record Candidate(Camping camping, int lightScore, int bortleVal, String kmaKey) {}

        List<Candidate> top200 = campings.parallelStream()
            .map(c -> {
                int[] g = GeoUtil.latLngToNxNy(c.getMapY(), c.getMapX());
                int nx = Math.round((float) g[0] / 3) * 3;
                int ny = Math.round((float) g[1] / 3) * 3;
                Short bortle = bortleMap.get(nx + "_" + ny);
                if (bortle == null) bortle = nearestBortle(bortleMap, nx, ny);
                int bortleVal = bortle != null ? bortle : 9;
                int lightScore = (int) Math.round((9.0 - bortleVal) / 8.0 * 100.0);
                return new Candidate(c, lightScore, bortleVal, nx + "_" + ny);
            })
            .sorted(Comparator.comparingInt((Candidate cd) ->
                -(cd.lightScore() * (int)(W_LIGHT * 100) + moonScore * (int)(W_MOON * 100))))
            .limit(STAGE1_CANDIDATES)
            .toList();

        // ── KMA: 유니크 격자별 병렬 조회 ───────────────────────────────
        Map<String, double[]> kmaGridCoords = new HashMap<>();
        for (Candidate cd : top200) {
            kmaGridCoords.putIfAbsent(cd.kmaKey(), new double[]{cd.camping().getMapY(), cd.camping().getMapX()});
        }
        Map<String, List<StarWeatherFactorDto>> kmaMap = new ConcurrentHashMap<>();
        List<CompletableFuture<Void>> kmaFutures = kmaGridCoords.entrySet().stream()
            .map(e -> CompletableFuture.runAsync(() -> {
                try {
                    kmaMap.put(e.getKey(), weatherService.getCachedStarFactors(e.getValue()[0], e.getValue()[1]));
                } catch (Exception ex) {
                    log.warn("[StarIndex] KMA 조회 실패 [{}]: {}", e.getKey(), ex.getMessage());
                }
            }))
            .toList();
        CompletableFuture.allOf(kmaFutures.toArray(CompletableFuture[]::new)).join();

        // ── Open-Meteo 대기질: 유니크 0.5° 격자별 병렬 조회 ───────────
        Map<GridKey, double[]> uniqueAirGrids = top200.stream()
            .collect(Collectors.toMap(
                cd -> toGrid(cd.camping().getMapY(), cd.camping().getMapX()),
                cd -> new double[]{ gridRound(cd.camping().getMapY()), gridRound(cd.camping().getMapX()) },
                (a, b) -> a
            ));
        Map<GridKey, JsonNode> airMap = new ConcurrentHashMap<>();
        List<CompletableFuture<Void>> airFutures = uniqueAirGrids.entrySet().stream()
            .map(e -> CompletableFuture.runAsync(() ->
                airMap.put(e.getKey(), fetchAirCached(e.getValue()[0], e.getValue()[1]))))
            .toList();
        CompletableFuture.allOf(airFutures.toArray(CompletableFuture[]::new)).join();

        log.info("별보기 지수 랭킹: 캠핑장 {}개, KMA {}개 격자, 대기질 {}개 격자",
            top200.size(), kmaGridCoords.size(), uniqueAirGrids.size());

        // ── 최종 점수 계산 ──────────────────────────────────────────────
        List<StarRankDto> ranked = new ArrayList<>();
        for (Candidate cd : top200) {
            Camping c = cd.camping();
            KmaFactorResult kma   = calcKmaFactors(kmaMap.get(cd.kmaKey()));
            JsonNode air          = airMap.get(toGrid(c.getMapY(), c.getMapX()));
            StarFactorDto airFactor   = calcAirQuality(air);
            StarFactorDto lightFactor = new StarFactorDto(cd.lightScore(), W_LIGHT, "Bortle " + cd.bortleVal());

            double total = round1(
                kma.weather().score()  * W_WEATHER +
                kma.humidity().score() * W_HUMIDITY +
                airFactor.score()      * W_AIR +
                lightFactor.score()    * W_LIGHT +
                kma.cloud().score()    * W_CLOUD +
                moonFactor.score()     * W_MOON
            );

            ranked.add(new StarRankDto(0, c.getId(), c.getContentId(), c.getName(),
                c.getDoNm(), c.getSigunguNm(), c.getMapY(), c.getMapX(),
                c.getThumbnailUrl(), c.getMainImageUrl(),
                total, grade(total),
                kma.weather(), kma.humidity(), airFactor, lightFactor, kma.cloud(), moonFactor));
        }

        List<StarRankDto> result = new ArrayList<>();
        ranked.stream()
            .sorted(Comparator.comparingDouble(StarRankDto::totalScore).reversed())
            .limit(n)
            .forEach(r -> result.add(new StarRankDto(
                result.size() + 1,
                r.campingId(), r.contentId(), r.name(), r.doNm(), r.sigunguNm(),
                r.lat(), r.lng(), r.thumbnailUrl(), r.mainImageUrl(), r.totalScore(), r.grade(),
                r.weather(), r.humidity(), r.airQuality(), r.lightPollution(),
                r.cloudCover(), r.moonBrightness()
            )));

        return result;
    }

    // ═══════════════════════════════════════════════════════════════
    // 대기질 캐시 (Redis 1시간, Open-Meteo)
    // ═══════════════════════════════════════════════════════════════

    private JsonNode fetchAirCached(double lat, double lng) {
        String aKey = "starIndex::air::" + lat + "_" + lng;
        try {
            String cached = redis.opsForValue().get(aKey);
            if (cached != null) return MAPPER.readTree(cached);
            JsonNode a = openMeteoClient.fetchAirQuality(lat, lng, 1);
            redis.opsForValue().set(aKey, MAPPER.writeValueAsString(a), 1, TimeUnit.HOURS);
            return a;
        } catch (Exception e) {
            log.error("대기질 캐시 처리 실패 [{},{}]: {}", lat, lng, e.getMessage());
            return null;
        }
    }

    // ═══════════════════════════════════════════════════════════════
    // KMA 점수 계산
    // ═══════════════════════════════════════════════════════════════

    private record KmaFactorResult(StarFactorDto weather, StarFactorDto humidity, StarFactorDto cloud) {}

    private KmaFactorResult calcKmaFactors(List<StarWeatherFactorDto> factors) {
        if (factors == null || factors.isEmpty()) {
            return new KmaFactorResult(
                new StarFactorDto(50, W_WEATHER, "데이터 없음"),
                new StarFactorDto(50, W_HUMIDITY, "데이터 없음"),
                new StarFactorDto(50, W_CLOUD, "데이터 없음")
            );
        }
        StarWeatherFactorDto f = factors.get(0);

        // 하늘상태: 1=맑음(100), 3=구름많음(40), 4=흐림(10)
        int sky = f.skyCode() != null ? f.skyCode() : 1;
        int skyScore = switch (sky) {
            case 1 -> 100;
            case 3 -> 40;
            case 4 -> 10;
            default -> 50;
        };

        // 강수형태: 0=없음(100), 1=비(0), 2=비/눈(5), 3=눈(20), 4=소나기(0)
        int pty = f.precipTypeCode() != null ? f.precipTypeCode() : 0;
        int ptyScore = switch (pty) {
            case 0 -> 100;
            case 1 -> 0;
            case 2 -> 5;
            case 3 -> 20;
            case 4 -> 0;
            default -> 50;
        };

        // 날씨 점수 = 하늘+강수 중 나쁜 쪽
        int weatherScore = Math.min(skyScore, ptyScore);
        String weatherDetail = f.skyDescription() + (pty != 0 ? "/" + f.precipTypeDescription() : "");

        // 습도
        int hum = f.humidity() != null ? f.humidity() : 50;
        int humScore;
        if (hum <= 30)      humScore = 100;
        else if (hum <= 50) humScore = 80;
        else if (hum <= 70) humScore = 60;
        else if (hum <= 85) humScore = 30;
        else                humScore = 10;

        // 구름량은 하늘상태 코드로 대체 (KMA sky = 구름지표)
        return new KmaFactorResult(
            new StarFactorDto(weatherScore, W_WEATHER, weatherDetail),
            new StarFactorDto(humScore, W_HUMIDITY, hum + "%"),
            new StarFactorDto(skyScore, W_CLOUD, f.skyDescription())
        );
    }

    // ═══════════════════════════════════════════════════════════════
    // 점수 계산 (공통)
    // ═══════════════════════════════════════════════════════════════

    private StarFactorDto calcAirQuality(JsonNode air) {
        if (air == null || air.isMissingNode()) return new StarFactorDto(70, W_AIR, "데이터 없음");
        JsonNode cur = air.path("current");
        double pm10 = cur.path("pm10").asDouble(-1);
        double pm25 = cur.path("pm2_5").asDouble(-1);
        int score = Math.min(
            pm10 < 0 ? 70 : pm10GradeScore(pm10),
            pm25 < 0 ? 70 : pm25GradeScore(pm25)
        );
        return new StarFactorDto(score, W_AIR,
            String.format("PM10 %.0f / PM2.5 %.0f", Math.max(pm10, 0), Math.max(pm25, 0)));
    }

    private StarFactorDto calcLightPollution(double lat, double lng) {
        try {
            var dto = lightPollutionService.getByLatLng(lat, lng);
            int score = (int) Math.round((9.0 - dto.bortle()) / 8.0 * 100.0);
            return new StarFactorDto(score, W_LIGHT, "Bortle " + dto.bortle());
        } catch (Exception e) {
            return new StarFactorDto(50, W_LIGHT, "데이터 없음");
        }
    }

    private StarFactorDto calcMoon() {
        return moonPhaseRepository.findById(LocalDate.now())
            .map(mp -> {
                int illum = mp.getIllumination();
                return new StarFactorDto(100 - illum, W_MOON, illum + "% (" + mp.getPhaseName() + ")");
            })
            .orElseGet(() -> new StarFactorDto(50, W_MOON, "데이터 없음"));
    }

    // ═══════════════════════════════════════════════════════════════
    // 보조 메서드
    // ═══════════════════════════════════════════════════════════════

    private record GridKey(double lat, double lng) {}
    private GridKey toGrid(double lat, double lng) { return new GridKey(gridRound(lat), gridRound(lng)); }
    private double gridRound(double v) { return Math.round(v * 2.0) / 2.0; }

    private Short nearestBortle(Map<String, Short> map, int nx, int ny) {
        for (int d = 3; d <= 12; d += 3) {
            for (int dx = -d; dx <= d; dx += 3) {
                for (int dy = -d; dy <= d; dy += 3) {
                    Short b = map.get((nx + dx) + "_" + (ny + dy));
                    if (b != null) return b;
                }
            }
        }
        return null;
    }

    private static int pm10GradeScore(double v) {
        if (v <= 30)  return 100;
        if (v <= 80)  return 70;
        if (v <= 150) return 30;
        return 0;
    }
    private static int pm25GradeScore(double v) {
        if (v <= 15)  return 100;
        if (v <= 35)  return 70;
        if (v <= 75)  return 30;
        return 0;
    }

    private static String grade(double score) {
        if (score >= 80) return "최상";
        if (score >= 65) return "좋음";
        if (score >= 50) return "보통";
        if (score >= 35) return "나쁨";
        return "매우나쁨";
    }

    private static double round1(double v) { return Math.round(v * 10.0) / 10.0; }
}
