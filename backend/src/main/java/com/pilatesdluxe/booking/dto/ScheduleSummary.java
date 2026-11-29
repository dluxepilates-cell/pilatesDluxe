package com.pilatesdluxe.booking.dto;

import com.pilatesdluxe.schedule.Schedule;

import java.time.LocalDate;
import java.time.LocalTime;

// CHANGE: nested schedule summary so the dashboard/booking grid can render without extra calls
public record ScheduleSummary(Long id, String classType, String trainerName, Integer dayOfWeek,
                              LocalTime startTime, LocalTime endTime, Integer durationMinutes) {

    public static ScheduleSummary from(Schedule schedule) {
        return new ScheduleSummary(schedule.getId(), schedule.getClassType(), schedule.getTrainerName(),
                schedule.getDayOfWeek(), schedule.getStartTime(), schedule.getEndTime(), schedule.getDurationMinutes());
    }
}
