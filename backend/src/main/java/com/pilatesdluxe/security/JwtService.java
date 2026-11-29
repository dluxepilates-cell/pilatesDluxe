package com.pilatesdluxe.security;

import com.pilatesdluxe.config.AppProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;

// CHANGE: real JWT issuing/verification replaces the demo's fake OTP session
@Service
public class JwtService {

    private final SecretKey key;
    private final AppProperties.Jwt props;

    public JwtService(AppProperties appProperties) {
        this.props = appProperties.jwt();
        byte[] secretBytes = props.secret().getBytes(StandardCharsets.UTF_8);
        // CHANGE: fail fast at startup if JWT_SECRET is too weak for HMAC-SHA256 (min 32 bytes)
        if (secretBytes.length < 32) {
            throw new IllegalStateException("JWT_SECRET must be at least 32 characters");
        }
        this.key = Keys.hmacShaKeyFor(secretBytes);
    }

    public String generateAccessToken(Long userId, String email, String role) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .issuer(props.issuer())
                .claim("email", email)
                .claim("role", role)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(props.accessTtlMinutes() * 60)))
                .signWith(key)
                .compact();
    }

    public long getAccessTtlSeconds() {
        return props.accessTtlMinutes() * 60;
    }

    /** Parses and validates a token; returns all claims if the signature and expiry are valid. */
    public Optional<Claims> parseValidatedClaims(String token) {
        try {
            return Optional.of(Jwts.parser()
                    .verifyWith(key)
                    .requireIssuer(props.issuer())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload());
        } catch (JwtException | IllegalArgumentException e) {
            // CHANGE: invalid/expired tokens silently fail auth so the 401 entry point answers uniformly
            return Optional.empty();
        }
    }
}
