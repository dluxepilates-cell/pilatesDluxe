package com.pilatesdluxe.dashboard;

import com.pilatesdluxe.booking.BookingService;
import com.pilatesdluxe.credit.CreditService;
import com.pilatesdluxe.credit.dto.CreditResponse;
import com.pilatesdluxe.security.SecurityUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// CHANGE: dashboard endpoint aggregates remaining credits + booking history for the member portal
@Tag(name = "Dashboard")
@RestController
@RequestMapping("/v1/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final CreditService creditService;
    private final BookingService bookingService;

    @Operation(summary = "Everything the member dashboard needs in one call")
    @GetMapping("/me")
    public DashboardResponse me(@AuthenticationPrincipal SecurityUser principal) {
        var credits = creditService.getMyCredits(principal.getId());
        var upcoming = bookingService.upcoming(principal.getId());
        var history = bookingService.history(principal.getId());

        int sessionsUsed = credits.stream()
                .mapToInt(c -> Math.max(0, c.totalSessions() - c.remainingSessions()))
                .sum();
        // CHANGE: sessionsRemaining counts only bundles that are still ACTIVE (not exhausted/expired)
        int sessionsRemaining = credits.stream()
                .filter(c -> "ACTIVE".equals(c.status()))
                .mapToInt(CreditResponse::remainingSessions)
                .sum();
        return new DashboardResponse(credits, upcoming, history,
                new DashboardResponse.Stats(sessionsUsed, sessionsRemaining, upcoming.size()));
    }
}
