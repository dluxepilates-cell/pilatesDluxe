package com.pilatesdluxe.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// CHANGE: request validation moved server-side (was client-only in the demo) - mirrors the Zod schema on the SPA
public record RegisterRequest(

        @NotBlank(message = "Name is required")
        @Size(min = 2, max = 100, message = "Name must be 2-100 characters")
        String name,

        @NotBlank(message = "Email is required")
        @Email(message = "Enter a valid email address")
        @Size(max = 150)
        String email,

        // CHANGE: optional Indian mobile number (+91 / 10-digit) - nullable
        @Pattern(regexp = "^(\\+91)?[6-9]\\d{9}$", message = "Enter a valid 10-digit Indian mobile number")
        @Size(max = 15)
        String phone,

        @NotBlank(message = "Password is required")
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{8,72}$",
                message = "Password must be 8+ characters with at least one letter and one number")
        String password
) {}
