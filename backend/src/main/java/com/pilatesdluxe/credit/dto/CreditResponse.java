package com.pilatesdluxe.credit.dto;

import com.pilatesdluxe.credit.UserPlanCredit;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record CreditResponse(Long id, Long planId, String planName, Integer totalSessions,
                             Integer remainingSessions, BigDecimal pricePaid, String status,
                             Instant purchasedAt, LocalDate expiresAt) {

    public static CreditResponse from(UserPlanCredit credit) {
        return new CreditResponse(credit.getId(), credit.getPlan().getId(), credit.getPlan().getName(),
                credit.getTotalSessions(), credit.getRemainingSessions(), credit.getPricePaid(),
                credit.getStatus().name(), credit.getPurchasedAt(), credit.getExpiresAt());
    }
}
