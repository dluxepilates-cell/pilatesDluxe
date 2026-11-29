package com.pilatesdluxe.schedule.dto;

import jakarta.validation.constraints.*;

import java.time.LocalTime;

// CHANGE: server-side validation for schedule CRUD (mirrors the Zod schema used by the admin form)
public record ScheduleRequest(

        @NotBlank(message = "Class type is required")
        @Size(min = 2, max = 120, message = "Class type must be 2-120 characters")
        String classType,

        @NotBlank(message = "Trainer name is required")
        @Size(min = 2, max = 120, message = "Trainer name must be 2-120 characters")
        String trainerName,

        @NotNull(message = "Day of week is required")
        @Min(value = 1, message = "Day must be 1 (Monday)")
        @Max(value = 7, message = "Day must be 7 (Sunday)")
        Integer dayOfWeek,

        @NotNull(message = "Start time is required")
        LocalTime startTime,

        @NotNull(message = "Duration is required")
        @Min(value = 30, message = "Duration must be at least 30 minutes")
        @Max(value = 180, message = "Duration must be at most 180 minutes")
        Integer durationMinutes,

        @NotNull(message = "Capacity is required")
        @Min(value = 1, message = "Capacity must be at least 1")
        @Max(value = 30, message = "Capacity must be at most 30")
        Integer capacity,

        Boolean active
) {}
