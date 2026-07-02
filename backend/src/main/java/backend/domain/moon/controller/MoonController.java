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
                      "location은 KASI 지역명(예: 서울).")
    @GetMapping
    public MoonCalendarResponseDto getCalendar(
        @RequestParam(defaultValue = "#{T(java.time.LocalDate).now().toString()}")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,

        @RequestParam(defaultValue = "#{T(java.time.LocalDate).now().plusDays(6).toString()}")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end,

        @RequestParam(defaultValue = "서울") String location
    ) {
        if (end.isBefore(start)) end = start.plusDays(6);
        if (end.isAfter(start.plusDays(30))) end = start.plusDays(30);
        return moonService.getCalendar(start, end, location);
    }
}
