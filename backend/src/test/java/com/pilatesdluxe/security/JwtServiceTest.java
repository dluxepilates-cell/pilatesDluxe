package com.pilatesdluxe.security;

import com.pilatesdluxe.config.AppProperties;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// CHANGE: unit tests added for the auth-critical path (none existed in the demo)
class JwtServiceTest {

    private static final String SECRET_32 = "unit-test-secret-key-that-is-long-enough!!";
    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        this.jwtService = new JwtService(props(SECRET_32));
    }

    private AppProperties props(String secret) {
        return new AppProperties(new AppProperties.Jwt(secret, 15, 7, "pilates-dluxe"),
                new AppProperties.Cors(List.of("http://localhost:5173")),
                new AppProperties.Admin("admin@test.in", "pw"),
                14);
    }

    @Test
    void generatesTokenWithExpectedClaims() {
        String token = jwtService.generateAccessToken(42L, "member@test.in", "USER");
        Optional<Claims> claims = jwtService.parseValidatedClaims(token);
        assertThat(claims).isPresent();
        assertThat(claims.get().getSubject()).isEqualTo("42");
        assertThat(claims.get().get("email", String.class)).isEqualTo("member@test.in");
        assertThat(claims.get().get("role", String.class)).isEqualTo("USER");
    }

    @Test
    void rejectsTamperedToken() {
        String token = jwtService.generateAccessToken(42L, "member@test.in", "USER");
        // CHANGE: flipping a character simulates a forged token - must fail signature verification
        String tampered = token.substring(0, token.length() - 3) + "xxx";
        assertThat(jwtService.parseValidatedClaims(tampered)).isEmpty();
    }

    @Test
    void rejectsGarbageToken() {
        assertThat(jwtService.parseValidatedClaims("not-a-jwt")).isEmpty();
    }

    @Test
    void failsFastOnShortSecret() {
        // CHANGE: enforces the 32-byte minimum so prod can never boot with a weak JWT_SECRET
        assertThatThrownBy(() -> new JwtService(props("short-secret")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("32");
    }
}
