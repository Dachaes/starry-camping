package backend.domain.moon.service;

import backend.domain.moon.dto.*;
import backend.domain.moon.entity.MoonPhase;
import backend.domain.moon.repository.MoonPhaseRepository;
import backend.external.kasi.KasiLocationMapper;
import backend.external.kasi.KasiMoonAgeClient;
import backend.external.kasi.KasiRiseSetClient;
import backend.external.kasi.dto.RiseSetItem;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class MoonService {

    private final KasiMoonAgeClient moonAgeClient;
    private final KasiRiseSetClient riseSetClient;
    private final MoonPhaseRepository moonPhaseRepository;
    private final StringRedisTemplate redis;

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final TypeReference<RiseSetItem> RISE_SET_TYPE = new TypeReference<>() {};
    private static final long RISE_SET_TTL_HOURS = 24;
    // 대체 지역 값은 짧게 두어, KASI가 해당 지역 데이터를 공개하면 곧 실제 값으로 바뀌게 한다.
    private static final long FALLBACK_TTL_HOURS = 6;
    private static final int FULL_MOON_SEARCH_DAYS = 34; // 삭망월(최대 약 30.5일) + 탐색 여유 3일

    /**
     * 달력 응답 생성:
     * - today: 오늘 달 정보 + 관련 달 지는 시각
     * - nextFullMoon: 다음 보름달
     * - calendar: 요청 기간(start~end) 일별 달 정보
     */
    public MoonCalendarResponseDto getCalendar(LocalDate start, LocalDate end, double lat, double lng) {
        String location = KasiLocationMapper.nearest(lat, lng);
        String fallback = KasiLocationMapper.fallback(lat, lng);
        // 1) 필요한 날짜 범위 (start-1 ~ end+1 : 관련 달지는 시각 계산용)
        LocalDate fetchStart = start.minusDays(1);
        LocalDate fetchEnd   = end.plusDays(1);

        // 2) 달 위상(DB / KASI fallback)
        Map<LocalDate, MoonPhase> phases = ensurePhases(fetchStart, fetchEnd);

        // 3) 출몰시각 (Redis / KASI 병렬)
        Map<LocalDate, RiseSetItem> riseSets = fetchRiseSetsParallel(fetchStart, fetchEnd, location, fallback);

        // 4) 오늘 데이터
        LocalDate today = LocalDate.now();
        TodayMoonDto todayDto = buildToday(today, phases, riseSets);

        // 5) 다음 보름달 (요청 기간 밖일 수 있어 따로 조회)
        NextFullMoonDto nextFull = findNextFullMoon(today, ensurePhases(today, today.plusDays(FULL_MOON_SEARCH_DAYS)));

        // 6) 달력 목록
        List<MoonDayDto> calendar = new ArrayList<>();
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            MoonPhase ph   = phases.get(d);
            RiseSetItem rs = riseSets.get(d);
            if (ph == null || rs == null) continue;
            calendar.add(toMoonDayDto(d, ph, rs));
        }

        return new MoonCalendarResponseDto(todayDto, nextFull, calendar);
    }

    // ──────────────────────── 달 위상 DB 보장 ────────────────────────

    private Map<LocalDate, MoonPhase> ensurePhases(LocalDate from, LocalDate to) {
        List<MoonPhase> existing = moonPhaseRepository.findByDateBetween(from, to);
        Map<LocalDate, MoonPhase> map = existing.stream()
            .collect(Collectors.toMap(MoonPhase::getDate, p -> p));

        // 없는 달(year-month)만 KASI 호출
        Set<YearMonth> needed = new LinkedHashSet<>();
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            if (!map.containsKey(d)) needed.add(new YearMonth(d.getYear(), d.getMonthValue()));
        }

        for (YearMonth ym : needed) {
            Map<LocalDate, Double> ages = fetchKasiAges(ym);
            int calculated = 0;
            LocalDate first = LocalDate.of(ym.year(), ym.month(), 1);
            for (LocalDate d = first; d.getMonthValue() == ym.month(); d = d.plusDays(1)) {
                if (map.containsKey(d)) continue;
                Double age = ages.get(d);
                if (age == null) {
                    age = MoonPhaseCalculator.moonAge(d);
                    calculated++;
                }
                MoonPhase phase = buildPhase(d, age);
                map.put(d, phase);
                try {
                    moonPhaseRepository.insertIgnore(phase);
                } catch (Exception ex) {
                    log.error("월령 저장 실패 {}: {}", d, ex.getMessage());
                }
            }
            log.info("월령 저장: {}-{} (KASI에 없어 계산한 날짜 {}건)", ym.year(), ym.month(), calculated);
        }
        return map;
    }

    /** KASI 조회에 실패하면 빈 Map. 빠진 날짜는 호출부에서 계산값으로 채운다. */
    private Map<LocalDate, Double> fetchKasiAges(YearMonth ym) {
        try {
            return moonAgeClient.fetchMonthMoonAges(ym.year(), ym.month());
        } catch (Exception ex) {
            log.warn("KASI 월령 조회 실패 {}-{}, 계산값 사용: {}", ym.year(), ym.month(), ex.getMessage());
            return Map.of();
        }
    }

    private MoonPhase buildPhase(LocalDate date, double age) {
        String code  = MoonPhaseCalculator.phaseCode(age);
        int illum    = MoonPhaseCalculator.illumination(age);
        return MoonPhase.builder()
            .date(date)
            .moonAge(BigDecimal.valueOf(age))
            .illumination((short) illum)
            .phaseCode(code)
            .phaseName(MoonPhaseCalculator.phaseName(code))
            .phaseEmoji(MoonPhaseCalculator.phaseEmoji(code))
            .build();
    }

    // ──────────────────────── 출몰시각 (Redis + KASI 병렬) ────────────────────────

    private Map<LocalDate, RiseSetItem> fetchRiseSetsParallel(LocalDate from, LocalDate to, String location, String fallback) {
        List<LocalDate> dates = new ArrayList<>();
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) dates.add(d);

        List<CompletableFuture<Map.Entry<LocalDate, RiseSetItem>>> futures = dates.stream()
            .map(d -> CompletableFuture.supplyAsync(() -> {
                RiseSetItem item = getRiseSet(d, location, fallback);
                return item != null ? Map.entry(d, item) : null;
            }))
            .toList();

        CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new)).join();

        Map<LocalDate, RiseSetItem> result = new LinkedHashMap<>();
        for (var f : futures) {
            try {
                var entry = f.get();
                if (entry != null) result.put(entry.getKey(), entry.getValue());
            } catch (Exception ex) {
                log.error("출몰시각 future 오류: {}", ex.getMessage());
            }
        }
        return result;
    }

    /**
     * 해당 지역에 데이터가 없으면 가까운 대체 도시, 그다음 서울 값을 쓴다.
     * 통신 오류·호출 제한이면 추가 호출 없이 null (캐시하지 않아 다음 요청 때 재시도).
     */
    private RiseSetItem getRiseSet(LocalDate date, String location, String fallback) {
        try {
            for (String candidate : new LinkedHashSet<>(List.of(location, fallback, "서울"))) {
                Optional<RiseSetItem> found = findRiseSet(date, candidate);
                if (found.isEmpty()) continue;
                if (!candidate.equals(location)) {
                    log.info("출몰시각 [{}][{}] 데이터 없음, {} 값 사용", date, location, candidate);
                    cacheRiseSet(date, location, found.get(), FALLBACK_TTL_HOURS);
                }
                return found.get();
            }
            log.warn("출몰시각 데이터 없음 [{}][{}]", date, location);
        } catch (Exception ex) {
            log.error("출몰시각 조회 실패 [{}][{}]: {}", date, location, ex.getMessage());
        }
        return null;
    }

    private Optional<RiseSetItem> findRiseSet(LocalDate date, String location) throws JsonProcessingException {
        String cached = redis.opsForValue().get(riseSetKey(date, location));
        if (cached != null) return Optional.of(MAPPER.readValue(cached, RISE_SET_TYPE));

        Optional<RiseSetItem> item = riseSetClient.fetchRiseSet(date, location);
        if (item.isPresent()) cacheRiseSet(date, location, item.get(), RISE_SET_TTL_HOURS);
        return item;
    }

    private void cacheRiseSet(LocalDate date, String location, RiseSetItem item, long ttlHours) throws JsonProcessingException {
        redis.opsForValue().set(riseSetKey(date, location), MAPPER.writeValueAsString(item), ttlHours, TimeUnit.HOURS);
    }

    private static String riseSetKey(LocalDate date, String location) {
        return "kasi::riseSet::" + date + "::" + location;
    }

    // ──────────────────────── 오늘 달 정보 ────────────────────────

    private TodayMoonDto buildToday(LocalDate today, Map<LocalDate, MoonPhase> phases, Map<LocalDate, RiseSetItem> riseSets) {
        MoonPhase ph   = phases.get(today);
        RiseSetItem rs = riseSets.get(today);
        if (ph == null || rs == null) return null;

        RelevantMoonsetDto relMoonset = getRelevantMoonset(today, rs, riseSets);

        return new TodayMoonDto(
            today.toString(),
            MoonPhaseCalculator.weekday(today),
            ph.getMoonAge().doubleValue(),
            ph.getIllumination(),
            ph.getPhaseCode(),
            ph.getPhaseName(),
            ph.getPhaseEmoji(),
            rs.moonrise(),
            rs.moontransit(),
            rs.moonset(),
            rs.sunrise(),
            rs.sunset(),
            rs.astronomicalTwilightMorning(),
            rs.astronomicalTwilightEvening(),
            relMoonset
        );
    }

    /**
     * Python get_relevant_moonset 이식:
     * moonset > moonrise → 오늘 moonset 사용
     * 아니면 내일 moonset 사용
     */
    private RelevantMoonsetDto getRelevantMoonset(LocalDate today, RiseSetItem rs, Map<LocalDate, RiseSetItem> riseSets) {
        Integer riseMin = MoonPhaseCalculator.timeToMinutes(rs.moonrise());
        Integer setMin  = MoonPhaseCalculator.timeToMinutes(rs.moonset());

        if (riseMin != null && setMin != null && setMin > riseMin) {
            return new RelevantMoonsetDto(today.toString(), rs.moonset(), false);
        }

        // 내일 moonset
        LocalDate tomorrow = today.plusDays(1);
        RiseSetItem nextRs = riseSets.get(tomorrow);
        if (nextRs != null && nextRs.moonset() != null) {
            return new RelevantMoonsetDto(tomorrow.toString(), nextRs.moonset(), true);
        }
        return new RelevantMoonsetDto(today.toString(), rs.moonset(), false);
    }

    // ──────────────────────── 다음 보름달 ────────────────────────

    private NextFullMoonDto findNextFullMoon(LocalDate today, Map<LocalDate, MoonPhase> phases) {
        MoonPhase todayPhase = phases.get(today);
        if (todayPhase == null) return null;

        double currentAge = todayPhase.getMoonAge().doubleValue();
        double daysUntilFull = (MoonPhaseCalculator.FULL_MOON_AGE - currentAge + MoonPhaseCalculator.SYNODIC)
                               % MoonPhaseCalculator.SYNODIC;
        if (daysUntilFull < 1) daysUntilFull += MoonPhaseCalculator.SYNODIC;

        // ±3일 범위에서 가장 가까운 FULL_MOON 코드 날짜를 찾음
        LocalDate estimated = today.plusDays(Math.round(daysUntilFull));
        for (int offset = 0; offset <= 3; offset++) {
            for (int sign : new int[]{1, -1}) {
                LocalDate candidate = estimated.plusDays((long) offset * sign);
                MoonPhase ph = phases.get(candidate);
                if (ph != null && "FULL_MOON".equals(ph.getPhaseCode()) && !candidate.isBefore(today)) {
                    return new NextFullMoonDto(
                        candidate.toString(),
                        MoonPhaseCalculator.weekday(candidate),
                        ph.getMoonAge().doubleValue(),
                        (int) (candidate.toEpochDay() - today.toEpochDay())
                    );
                }
            }
        }
        // 그래도 없으면 위상 코드 무관하게 estimated 사용
        MoonPhase ph = phases.get(estimated);
        if (ph == null) return null;
        return new NextFullMoonDto(
            estimated.toString(),
            MoonPhaseCalculator.weekday(estimated),
            ph.getMoonAge().doubleValue(),
            (int) (estimated.toEpochDay() - today.toEpochDay())
        );
    }

    // ──────────────────────── 달력 항목 ────────────────────────

    private MoonDayDto toMoonDayDto(LocalDate date, MoonPhase ph, RiseSetItem rs) {
        return new MoonDayDto(
            date.toString(),
            MoonPhaseCalculator.weekday(date),
            ph.getMoonAge().doubleValue(),
            ph.getIllumination(),
            ph.getPhaseCode(),
            ph.getPhaseName(),
            ph.getPhaseEmoji(),
            rs.sunrise(),
            rs.sunset(),
            rs.moonrise(),
            rs.moontransit(),
            rs.moonset(),
            rs.astronomicalTwilightMorning(),
            rs.astronomicalTwilightEvening()
        );
    }

    // ──────────────────────── 내부 레코드 ────────────────────────

    private record YearMonth(int year, int month) {}
}
