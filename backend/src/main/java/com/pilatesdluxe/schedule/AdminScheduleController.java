package com.pilatesdluxe.schedule;

import com.pilatesdluxe.schedule.dto.ScheduleRequest;
import com.pilatesdluxe.schedule.dto.ScheduleResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Admin: Schedules")
@RestController
@RequestMapping("/v1/admin/schedules")
@RequiredArgsConstructor
public class AdminScheduleController {

    private final ScheduleService scheduleService;

    @Operation(summary = "List every schedule including inactive ones")
    @GetMapping
    public List<ScheduleResponse> listAll() {
        return scheduleService.getAllSchedules();
    }

    @Operation(summary = "Create a class slot")
    @PostMapping
    public ResponseEntity<ScheduleResponse> create(@Valid @RequestBody ScheduleRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(scheduleService.createSchedule(request));
    }

    @Operation(summary = "Update a class slot")
    @PutMapping("/{id}")
    public ScheduleResponse update(@PathVariable Long id, @Valid @RequestBody ScheduleRequest request) {
        return scheduleService.updateSchedule(id, request);
    }

    @Operation(summary = "Delete a class slot (blocked if bookings exist)")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        scheduleService.deleteSchedule(id);
        return ResponseEntity.noContent().build();
    }
}
