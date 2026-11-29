package com.pilatesdluxe.user.dto;

import com.pilatesdluxe.booking.dto.BookingResponse;
import com.pilatesdluxe.credit.dto.CreditResponse;

import java.time.Instant;
import java.util.List;

// CHANGE: admin drill-down for one member - profile, all credit bundles, and their bookings
public record AdminMemberDetailResponse(
        Long id,
        String name,
        String email,
        String phone,
        Instant joinedAt,
        List<CreditResponse> credits,
        List<BookingResponse> upcomingBookings,
        List<BookingResponse> history) {
}
