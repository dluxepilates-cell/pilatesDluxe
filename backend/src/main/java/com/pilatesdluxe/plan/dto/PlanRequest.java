package com.pilatesdluxe.plan.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

// CHANGE: admin plan payload validated server-side; price in INR with sane bounds (₹100 - ₹2,00,000)
public record PlanRequest(

        @NotBlank(message = "Plan name is required")
        @Size(min = 2, max = 120, message = "Plan name must be 2-120 characters")
        String name,

        @Size(max = 500, message = "Description must be at most 500 characters")
        String description,

        @NotNull(message = "Session count is required")
        @Min(value = 1, message = "Plan must include at least 1 session")
        @Max(value = 200, message = "Session count must be at most 200")
        Integer sessionCount,

        @NotNull(message = "Validity is required")
        @Min(value = 1, message = "Validity must be at least 1 day")
        @Max(value = 365, message = "Validity must be at most 365 days")
        Integer validityDays,

        @NotNull(message = "Price is required")
        @DecimalMin(value = "100.00", message = "Price must be at least ₹100")
        @DecimalMax(value = "200000.00", message = "Price must be at most ₹2,00,000")
        @Digits(integer = 8, fraction = 2, message = "Price can have at most 2 decimals")
        BigDecimal priceInr,

        @Size(max = 60, message = "Badge must be at most 60 characters")
        String badge,

        Boolean active
) {}
