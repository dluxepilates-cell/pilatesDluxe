package com.pilatesdluxe.booking.dto;

import com.pilatesdluxe.booking.Booking;

import java.time.LocalDate;

public record BookingResponse(Long id, ScheduleSummary schedule, LocalDate bookingDate,
                              String status, Long creditId) {

    public static BookingResponse from(Booking booking) {
        return new BookingResponse(booking.getId(), ScheduleSummary.from(booking.getSchedule()),
                booking.getBookingDate(), booking.getStatus().name(), booking.getCreditId());
    }
}
