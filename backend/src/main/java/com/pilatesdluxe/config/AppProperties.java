package com.pilatesdluxe.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

// CHANGE: typed properties bind env vars (JWT_SECRET, CORS_ORIGIN, ADMIN_EMAIL/...) into one auditable record
@ConfigurationProperties(prefix = "app")
public record AppProperties(Jwt jwt, Cors cors, Admin admin, int advanceDays) {

    public record Jwt(String secret, long accessTtlMinutes, long refreshTtlDays, String issuer) {}

    public record Cors(List<String> allowedOrigins) {}

    public record Admin(String email, String password) {}

    // CHANGE: booking.advance-days binds to advanceDays property (max days ahead members may book)
    public AppProperties {
        if (advanceDays <= 0) advanceDays = 14;
    }
}
