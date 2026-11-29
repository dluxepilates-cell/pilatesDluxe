package com.pilatesdluxe.user.dto;

import java.time.Instant;
import java.time.LocalDate;

// CHANGE: admin member roster row (rebuilds the demo's "Member Roster & Expiry Alerts" on real DB data)
public record AdminMemberResponse(
        Long id,
        String name,
        String email,
        String phone,
        Instant joinedAt,
        String planName,          // plan of the earliest-expiring usable bundle (null when none)
        Integer remainingSessions, // sum of remaining sessions across usable bundles
        Integer activeCredits,    // number of usable bundles
        LocalDate expiresAt,      // earliest usable expiry (null when none)
        String status,            // ACTIVE | EXPIRING_SOON | NO_CREDITS
        Long upcomingCount) {
}
