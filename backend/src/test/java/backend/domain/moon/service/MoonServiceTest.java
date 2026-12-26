package backend.domain.moon.service;

import backend.domain.moon.dto.MoonCalendarResponseDto;
import backend.domain.moon.repository.MoonPhaseRepository;
import backend.external.kasi.KasiMoonAgeClient;
import backend.external.kasi.KasiRiseSetClient;
import backend.external.kasi.dto.RiseSetItem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class MoonServiceTest {

    private static final double GAPYEONG_LAT = 37.8314;
    private static final double GAPYEONG_LNG = 127.5100;

    private final KasiMoonAgeClient moonAgeClient = mock(KasiMoonAgeClient.class);
    private final KasiRiseSetClient riseSetClient = mock(KasiRiseSetClient.class);
    private final MoonPhaseRepository repository = mock(MoonPhaseRepository.class);
    private final StringRedisTemplate redis = mock(StringRedisTemplate.class);
    @SuppressWarnings("unchecked")
    private final ValueOperations<String, String> values = mock(ValueOperations.class);

    private final MoonService service = new MoonService(moonAgeClient, riseSetClient, repository, redis);
    private final LocalDate today = LocalDate.now();

    @BeforeEach
    void setUp() {
        when(redis.opsForValue()).thenReturn(values);
        when(repository.findByDateBetween(any(), any())).thenReturn(List.of());
        when(moonAgeClient.fetchMonthMoonAges(anyInt(), anyInt())).thenReturn(Map.of());
        when(riseSetClient.fetchRiseSet(any(), anyString())).thenReturn(Optional.empty());
    }

    private MoonCalendarResponseDto call() {
        return service.getCalendar(today, today.plusDays(6), GAPYEONG_LAT, GAPYEONG_LNG);
    }

    private void riseSetExistsAt(String location) {
        when(riseSetClient.fetchRiseSet(any(), eq(location))).thenAnswer(i -> Optional.of(new RiseSetItem(
            i.getArgument(0).toString(), location, "07:44", "17:18", "21:09", "03:12", "10:18", "06:10", "18:52")));
    }

    @Test
    void KASI_월령이_없으면_계산값으로_채우고_다음_보름달도_찾는다() {
        riseSetExistsAt("가평");

        MoonCalendarResponseDto result = call();

        assertEquals(7, result.calendar().size());
        assertEquals(MoonPhaseCalculator.moonAge(today), result.today().moonAge());
        assertNotNull(result.nextFullMoon());
        verify(repository, atLeast(28)).insertIgnore(any());
    }

    @Test
    void KASI_월령_조회가_실패해도_달력이_나온다() {
        riseSetExistsAt("가평");
        when(moonAgeClient.fetchMonthMoonAges(anyInt(), anyInt())).thenThrow(new RuntimeException("429"));

        assertEquals(7, call().calendar().size());
    }

    @Test
    void 지역_출몰시각이_없으면_가까운_도시_값을_짧게_캐시한다() {
        riseSetExistsAt("춘천");

        assertEquals(7, call().calendar().size());

        verify(values).set(eq("kasi::riseSet::" + today + "::춘천"), anyString(), eq(24L), eq(TimeUnit.HOURS));
        verify(values).set(eq("kasi::riseSet::" + today + "::가평"), anyString(), eq(6L), eq(TimeUnit.HOURS));
        verify(riseSetClient, never()).fetchRiseSet(any(), eq("서울"));
    }

    @Test
    void 통신_오류면_대체_지역을_호출하지_않고_캐시하지_않는다() {
        when(riseSetClient.fetchRiseSet(any(), eq("가평"))).thenThrow(new RuntimeException("429"));

        assertTrue(call().calendar().isEmpty());

        verify(riseSetClient, never()).fetchRiseSet(any(), eq("춘천"));
        verify(values, never()).set(anyString(), anyString(), anyLong(), any());
    }
}
