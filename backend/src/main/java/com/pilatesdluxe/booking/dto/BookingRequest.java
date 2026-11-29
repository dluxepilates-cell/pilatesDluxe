package com.pilatesdluxe.booking.dto;

import jakarta.validation.constraints.NotNull;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

public record BookingRequest(

        @NotNull(message = "Schedule id is required")
        Long scheduleId,

        // CHANGE: explicit class date - schedules are weekly recurring slots, bookings are per date
        @NotNull(message = "Booking date is required")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate bookingDate
) {}
