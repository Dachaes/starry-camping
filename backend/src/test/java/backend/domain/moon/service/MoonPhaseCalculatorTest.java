package backend.domain.moon.service;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MoonPhaseCalculatorTest {

    /** 기대값은 KASI 월령 API의 실제 응답 */
    @ParameterizedTest
    @CsvSource({
        "2026-07-01, 16.4", "2026-07-13, 28.4", "2026-07-14, 0.1", "2026-08-12, 29.1",
        "2026-08-13, 0.8", "2026-08-31, 18.8", "2026-12-08, 29.2", "2026-12-09, 0.5", "2026-12-31, 22.5"
    })
    void 계산한_월령이_KASI_값과_일치한다(LocalDate date, double kasiAge) {
        assertEquals(kasiAge, MoonPhaseCalculator.moonAge(date), 0.11);
    }
}
