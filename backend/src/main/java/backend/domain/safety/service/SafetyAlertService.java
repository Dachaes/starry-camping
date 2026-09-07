package backend.domain.safety.service;

import backend.domain.safety.dto.AlertCategory;
import backend.domain.safety.dto.AlertLevel;
import backend.domain.safety.dto.SafetyAlertDto;
import backend.external.forestfire.ForestFireClient;
import backend.external.forestfire.dto.ForestFireItem;
import backend.external.kmawarn.KmaWarnClient;
import backend.external.kmawarn.dto.EarthquakeItem;
import backend.external.kmawarn.dto.WeatherWarningItem;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * 위치 기반 재난·기상 정보 집계.
 * 기상특보·지진·산불위험을 각각 조회해 동일한 카드 형태로 합친다.
 *
 * <p>캐시는 출처별로 분리한다. 원본 발표 주기가 제각각이라 한 TTL로 묶으면
 * 갱신이 느린 자료(산불 3시간 발표)를 불필요하게 자주 호출하게 되고,
 * data.go.kr 개발계정 일일 호출 한도를 빠르게 소진한다.
 *
 * <p>조회에 실패한 출처는 카드를 만들지 않고 캐시도 남기지 않는다(다음 요청에서 재시도).
 * 실패를 "정보 없음"으로 표시하면 안전 정보에서 잘못된 안심을 주기 때문이다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SafetyAlertService {

    private final KmaWarnClient kmaWarnClient;
    private final ForestFireClient forestFireClient;
    private final StringRedisTemplate redis;

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final TypeReference<List<SafetyAlertDto>> LIST_TYPE = new TypeReference<>() {};
    private static final ZoneId KST = ZoneId.of("Asia/Seoul");
    private static final DateTimeFormatter YMD = DateTimeFormatter.ofPattern("yyyyMMdd");

    // 출처별 TTL — 원본 발표 주기에 맞춘다
    private static final Duration WEATHER_TTL     = Duration.ofMinutes(10);  // 특보는 수시 발표
    private static final Duration EARTHQUAKE_TTL  = Duration.ofMinutes(30);  // 발생 자체가 드묾
    private static final Duration FOREST_FIRE_TTL = Duration.ofHours(3);     // 원본이 3시간 간격 발표

    private static final int WARNING_ROWS = 10;
    private static final int EARTHQUAKE_ROWS = 5;
    private static final int EARTHQUAKE_LOOKBACK_DAYS = 3;  // API 제약: 오늘 기준 3일 전까지만 조회 가능

    /** 위경도 기준 재난·기상 정보 카드 목록 */
    public List<SafetyAlertDto> getAlerts(double lat, double lng) {
        AlertRegionMapper.Region region = AlertRegionMapper.nearest(lat, lng);

        List<SafetyAlertDto> alerts = new ArrayList<>();
        alerts.addAll(cached("safety::alerts::weather::" + region.stnId(),
            WEATHER_TTL, () -> weatherAlerts(region)));
        // 지진은 전국 공통 자료라 지역과 무관하게 캐시 키 하나를 공유한다
        alerts.addAll(cached("safety::alerts::earthquake",
            EARTHQUAKE_TTL, this::earthquakeAlerts));
        alerts.addAll(cached("safety::alerts::forestfire::" + region.areaCode(),
            FOREST_FIRE_TTL, () -> forestFireAlerts(region)));
        return alerts;
    }

    /**
     * Redis 캐시 경유 조회.
     * loader가 null을 반환하면(조회 실패) 캐시하지 않고 빈 목록을 돌려준다.
     */
    private List<SafetyAlertDto> cached(String key, Duration ttl, Supplier<List<SafetyAlertDto>> loader) {
        try {
            String hit = redis.opsForValue().get(key);
            if (hit != null) return MAPPER.readValue(hit, LIST_TYPE);
        } catch (Exception e) {
            log.warn("재난정보 캐시 조회 실패 [{}]: {}", key, e.getMessage());
        }

        List<SafetyAlertDto> loaded = loader.get();
        if (loaded == null) return List.of();

        try {
            redis.opsForValue().set(key, MAPPER.writeValueAsString(loaded), ttl);
        } catch (Exception e) {
            log.warn("재난정보 캐시 저장 실패 [{}]: {}", key, e.getMessage());
        }
        return loaded;
    }

    // ── 기상특보 ────────────────────────────────────────────────────────

    private List<SafetyAlertDto> weatherAlerts(AlertRegionMapper.Region region) {
        List<WeatherWarningItem> items = kmaWarnClient.fetchWarnings(region.stnId(), WARNING_ROWS);
        if (items == null) return null;

        return items.stream().map(w -> {
            String title = w.title();
            String kind = warningKind(title);
            boolean isAlarm = title.contains("경보");
            return new SafetyAlertDto(
                AlertCategory.WEATHER,
                isAlarm ? AlertLevel.WARNING : AlertLevel.CAUTION,
                isAlarm ? "경보" : "주의보",
                warningIcon(kind),
                kind + (isAlarm ? " 경보" : " 주의보"),
                title,
                region.name(),
                w.tmFc(),
                "기상청"
            );
        }).toList();
    }

    /** 특보 제목에서 종류를 추출 (호우·강풍·대설 등). 매칭 실패 시 "기상" */
    private String warningKind(String title) {
        String[] kinds = {"호우", "강풍", "대설", "폭염", "한파", "건조", "풍랑", "태풍", "황사", "안개"};
        for (String k : kinds) {
            if (title.contains(k)) return k;
        }
        return "기상";
    }

    private String warningIcon(String kind) {
        return switch (kind) {
            case "호우"        -> "🌧️";
            case "강풍", "풍랑" -> "💨";
            case "대설", "한파" -> "❄️";
            case "폭염"        -> "🌡️";
            case "건조"        -> "🔥";
            case "태풍"        -> "🌀";
            case "황사", "안개" -> "🌫️";
            default           -> "⚠️";
        };
    }

    // ── 지진 ───────────────────────────────────────────────────────────

    private List<SafetyAlertDto> earthquakeAlerts() {
        LocalDate today = LocalDate.now(KST);
        List<EarthquakeItem> items = kmaWarnClient.fetchEarthquakes(
            today.minusDays(EARTHQUAKE_LOOKBACK_DAYS).format(YMD), today.format(YMD), EARTHQUAKE_ROWS);

        if (items == null) return null;

        // 조회에 성공했는데 결과가 없을 때만 "안정 상태" 카드를 노출한다
        if (items.isEmpty()) {
            return List.of(new SafetyAlertDto(
                AlertCategory.EARTHQUAKE, AlertLevel.INFO, "관심", "📡",
                "지진 정보", "최근 " + EARTHQUAKE_LOOKBACK_DAYS + "일간 발표된 지진 통보 없음",
                "전국", null, "기상청"
            ));
        }

        // 해외 지진(예: 일본)은 "국내영향없음"으로 국내 캠퍼에게는 무의미한 정보라 제외한다.
        // 국내 지진은 inT(최대진도)가 채워져 있는 반면 해외 지진은 비어 있어 이를 판별 기준으로 쓴다.
        List<SafetyAlertDto> domestic = items.stream()
            .filter(e -> e.intensity() != null && !e.intensity().isBlank())
            .map(e -> {
                double mag = e.magnitude() != null ? e.magnitude() : 0;
                return new SafetyAlertDto(
                    AlertCategory.EARTHQUAKE,
                    earthquakeLevel(mag),
                    earthquakeLabel(mag),
                    "📡",
                    "지진 정보",
                    (e.magnitude() != null ? "규모 " + e.magnitude() + " " : "")
                        + (e.location() != null ? e.location() : ""),
                    e.location(),
                    e.occurredAt(),
                    "기상청"
                );
            }).toList();

        if (domestic.isEmpty()) {
            return List.of(new SafetyAlertDto(
                AlertCategory.EARTHQUAKE, AlertLevel.INFO, "관심", "📡",
                "지진 정보", "최근 " + EARTHQUAKE_LOOKBACK_DAYS + "일간 국내 지진 없음",
                "전국", null, "기상청"
            ));
        }
        return domestic;
    }

    private AlertLevel earthquakeLevel(double mag) {
        if (mag >= 5.0) return AlertLevel.DANGER;
        if (mag >= 4.0) return AlertLevel.WARNING;
        if (mag >= 3.0) return AlertLevel.CAUTION;
        return AlertLevel.INFO;
    }

    private String earthquakeLabel(double mag) {
        if (mag >= 5.0) return "심각";
        if (mag >= 4.0) return "경계";
        if (mag >= 3.0) return "주의";
        return "관심";
    }

    // ── 산불위험 ────────────────────────────────────────────────────────

    private List<SafetyAlertDto> forestFireAlerts(AlertRegionMapper.Region region) {
        List<ForestFireItem> items = forestFireClient.fetchDangerIndex(region.areaCode());
        if (items == null) return null;
        if (items.isEmpty()) return List.of();

        // 시도 내 여러 시군구가 오면 가장 위험한 값을 대표로 사용
        ForestFireItem worst = items.stream()
            .max((a, b) -> Double.compare(a.dangerIndex(), b.dangerIndex()))
            .orElseThrow();

        double idx = worst.dangerIndex();
        return List.of(new SafetyAlertDto(
            AlertCategory.FOREST_FIRE,
            forestFireLevel(idx),
            forestFireLabel(idx),
            "🔥",
            "산불 위험",
            "산불위험지수 " + Math.round(idx) + " (" + forestFireLabel(idx) + ")",
            worst.regionName() != null ? worst.regionName() : region.name(),
            worst.analyzedAt(),
            "산림청"
        ));
    }

    // 산림청 산불위험지수 공식 등급 기준
    private AlertLevel forestFireLevel(double idx) {
        if (idx >= 86) return AlertLevel.DANGER;
        if (idx >= 66) return AlertLevel.WARNING;
        if (idx >= 51) return AlertLevel.CAUTION;
        return AlertLevel.INFO;
    }

    private String forestFireLabel(double idx) {
        if (idx >= 86) return "심각";
        if (idx >= 66) return "높음";
        if (idx >= 51) return "다소 높음";
        return "낮음";
    }
}
