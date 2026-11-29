package com.pilatesdluxe.credit.dto;

import jakarta.validation.constraints.NotNull;

public record PurchaseRequest(

        @NotNull(message = "Plan id is required")
        Long planId
) {}
