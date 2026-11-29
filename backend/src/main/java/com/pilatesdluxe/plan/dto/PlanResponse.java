package com.pilatesdluxe.plan.dto;

import com.pilatesdluxe.plan.Plan;

import java.math.BigDecimal;

public record PlanResponse(Long id, String name, String description, Integer sessionCount,
                           Integer validityDays, BigDecimal priceInr, String badge, Boolean active) {

    public static PlanResponse from(Plan plan) {
        return new PlanResponse(plan.getId(), plan.getName(), plan.getDescription(), plan.getSessionCount(),
                plan.getValidityDays(), plan.getPriceInr(), plan.getBadge(), plan.getActive());
    }
}
