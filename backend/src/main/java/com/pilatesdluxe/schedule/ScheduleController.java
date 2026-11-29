package com.pilatesdluxe.schedule;

import com.pilatesdluxe.schedule.dto.ScheduleResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@Tag(name = "Schedules (public)")
@RestController
@RequestMapping("/v1/schedules")
@RequiredArgsConstructor
public class ScheduleController {

    private final ScheduleService scheduleService;

    @Operation(summary = "Weekly class grid with live seat availability for a date (public)")
    @GetMapping
    public List<ScheduleResponse> listForDate(
            // CHANGE: ?date=2026-11-29 returns that day's classes + seats left (defaults to today)
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return scheduleService.getActiveSchedulesForDate(date != null ? date : LocalDate.now());
    }
}
