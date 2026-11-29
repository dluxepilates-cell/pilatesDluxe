package com.pilatesdluxe.schedule.dto;

import com.pilatesdluxe.schedule.Schedule;

import java.time.LocalTime;

// CHANGE: seatsLeft computed per requested date so the SPA can disable full slots instantly
public record ScheduleResponse(Long id, String classType, String trainerName, Integer dayOfWeek,
                               LocalTime startTime, LocalTime endTime, Integer durationMinutes,
                               Integer capacity, Long bookedCount, Long seatsLeft, Boolean active) {

    public static ScheduleResponse from(Schedule schedule, long bookedCount) {
        long seatsLeft = Math.max(0, schedule.getCapacity() - bookedCount);
        return new ScheduleResponse(schedule.getId(), schedule.getClassType(), schedule.getTrainerName(),
                schedule.getDayOfWeek(), schedule.getStartTime(), schedule.getEndTime(), schedule.getDurationMinutes(),
                schedule.getCapacity(), bookedCount, seatsLeft, schedule.getActive());
    }
}
