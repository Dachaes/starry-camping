package backend.domain.moon.controller;

import backend.domain.moon.dto.MoonCalendarResponseDto;
import backend.domain.moon.service.MoonService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@Tag(name = "Moon", description = "달력 / 달 위상 API")
@RestController
@RequestMapping("/api/v1/moon")
@RequiredArgsConstructor
public class MoonController {

    private final MoonService moonService;

    @Operation(summary = "달 달력 조회",
        description = "지정 기간의 달 위상·출몰시각 정보를 반환합니다. " +
                      "start/end 미입력 시 오늘부터 7일.")
    @GetMapping
    public MoonCalendarResponseDto getCalendar(
        @RequestParam double lat,
        @RequestParam double lng,

        @RequestParam(required = false)
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,

        @RequestParam(required = false)
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end
    ) {
        if (start == null) start = LocalDate.now();
        if (end   == null) end   = start.plusDays(6);
        if (end.isBefore(start))        end = start.plusDays(6);
        if (end.isAfter(start.plusDays(30))) end = start.plusDays(30);

        return moonService.getCalendar(start, end, lat, lng);
    }
}
