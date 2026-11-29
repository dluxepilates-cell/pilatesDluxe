package com.pilatesdluxe.dashboard;

import com.pilatesdluxe.booking.BookingService;
import com.pilatesdluxe.booking.dto.BookingResponse;
import com.pilatesdluxe.credit.CreditService;
import com.pilatesdluxe.credit.dto.CreditResponse;

import java.util.List;

// CHANGE: single dashboard payload (credits + upcoming + history + stats) keeps the SPA to one query
public record DashboardResponse(List<CreditResponse> credits,
                                List<BookingResponse> upcomingBookings,
                                List<BookingResponse> history,
                                Stats stats) {

    public record Stats(int sessionsUsed, int sessionsRemaining, int upcomingCount) {}
}
