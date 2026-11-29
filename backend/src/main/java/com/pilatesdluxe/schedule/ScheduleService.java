package com.pilatesdluxe.schedule;

import com.pilatesdluxe.booking.BookingRepository;
import com.pilatesdluxe.booking.BookingStatus;
import com.pilatesdluxe.common.BadRequestException;
import com.pilatesdluxe.common.ConflictException;
import com.pilatesdluxe.common.ResourceNotFoundException;
import com.pilatesdluxe.config.AppProperties;
import com.pilatesdluxe.schedule.dto.ScheduleRequest;
import com.pilatesdluxe.schedule.dto.ScheduleResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

// CHANGE: schedules are fully DB-driven; admins can create/modify live - no redeploy needed
@Service
@RequiredArgsConstructor
public class ScheduleService {

    private final ScheduleRepository scheduleRepository;
    private final BookingRepository bookingRepository;
    private final AppProperties appProperties;

    /** Public grid: active schedules for a chosen date, including live seat counts. */
    @Transactional(readOnly = true)
    public List<ScheduleResponse> getActiveSchedulesForDate(LocalDate date) {
        return scheduleRepository.findAllByActiveTrueOrderByDayOfWeekAscStartTimeAsc().stream()
                .filter(s -> s.getDayOfWeek() == date.getDayOfWeek().getValue())
                // CHANGE: seat availability is computed per date, not globally
                .map(s -> ScheduleResponse.from(s, bookingRepository.countByScheduleIdAndBookingDateAndStatus(
                        s.getId(), date, BookingStatus.BOOKED)))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ScheduleResponse> getAllSchedules() {
        // CHANGE: admin listing ignores date (capacity/bookedCount not needed in CRUD table)
        return scheduleRepository.findAllByOrderByIdAsc().stream()
                .map(s -> ScheduleResponse.from(s, 0))
                .toList();
    }

    @Transactional
    public ScheduleResponse createSchedule(ScheduleRequest request) {
        Schedule schedule = Schedule.builder()
                .classType(request.classType().trim())
                .trainerName(request.trainerName().trim())
                .dayOfWeek(request.dayOfWeek())
                .startTime(request.startTime())
                .durationMinutes(request.durationMinutes())
                .capacity(request.capacity())
                .active(request.active() == null || request.active())
                .build();
        return ScheduleResponse.from(scheduleRepository.save(schedule), 0);
    }

    @Transactional
    public ScheduleResponse updateSchedule(Long id, ScheduleRequest request) {
        Schedule schedule = scheduleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Schedule not found: " + id));
        schedule.setClassType(request.classType().trim());
        schedule.setTrainerName(request.trainerName().trim());
        schedule.setDayOfWeek(request.dayOfWeek());
        schedule.setStartTime(request.startTime());
        schedule.setDurationMinutes(request.durationMinutes());
        schedule.setCapacity(request.capacity());
        if (request.active() != null) schedule.setActive(request.active());
        return ScheduleResponse.from(scheduleRepository.save(schedule), 0);
    }

    @Transactional
    public void deleteSchedule(Long id) {
        Schedule schedule = scheduleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Schedule not found: " + id));
        // CHANGE: schedules with any booking rows are kept (history integrity) - deactivate instead
        if (bookingRepository.existsByScheduleId(id)) {
            throw new ConflictException("Schedule has booking history; deactivate it instead of deleting");
        }
        scheduleRepository.delete(schedule);
    }

    /** Shared validation used by BookingService for the requested date. */
    public void validateBookable(Schedule schedule, LocalDate date) {
        if (!Boolean.TRUE.equals(schedule.getActive())) {
            throw new BadRequestException("This class is no longer open for booking");
        }
        if (date.getDayOfWeek().getValue() != schedule.getDayOfWeek()) {
            throw new BadRequestException("Selected date does not match the class day");
        }
        LocalDate today = LocalDate.now();
        // CHANGE: booking window guard - not in the past, and within configured advance days
        if (date.isBefore(today)) {
            throw new BadRequestException("Cannot book a class in the past");
        }
        if (date.isAfter(today.plusDays(appProperties.advanceDays()))) {
            throw new BadRequestException("Booking opens at most " + appProperties.advanceDays() + " days in advance");
        }
    }
}
