package com.pilatesdluxe.user;

import com.pilatesdluxe.common.ConflictException;
import com.pilatesdluxe.common.UnauthorizedException;
import com.pilatesdluxe.config.AppProperties;
import com.pilatesdluxe.security.CookieUtils;
import com.pilatesdluxe.security.JwtService;
import com.pilatesdluxe.user.dto.AuthResponse;
import com.pilatesdluxe.user.dto.LoginRequest;
import com.pilatesdluxe.user.dto.RegisterRequest;
import com.pilatesdluxe.user.dto.UserResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.HexFormat;

// CHANGE: real credential service replaces the demo's mock OTP/demo login
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AppProperties appProperties;
    private final SecureRandom secureRandom = new SecureRandom();

    @Transactional
    public AuthResponse register(RegisterRequest request, HttpServletResponse response) {
        // CHANGE: duplicate email rejected explicitly (DB unique constraint is the second line of defence)
        if (userRepository.existsByEmailIgnoreCase(request.email())) {
            throw new ConflictException("An account with this email already exists");
        }
        User user = User.builder()
                .name(request.name().trim())
                .email(request.email().trim().toLowerCase())
                .phone(request.phone())
                .passwordHash(passwordEncoder.encode(request.password()))
                .role(Role.USER) // CHANGE: self-registration always creates USER - admins only via bootstrap
                .build();
        user = userRepository.save(user);

        issueAndStoreRefreshToken(user, response);
        return buildAuthResponse(user);
    }

    @Transactional
    public AuthResponse login(LoginRequest request, HttpServletResponse response) {
        User user = userRepository.findByEmailIgnoreCase(request.email().trim())
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));
        // CHANGE: BCrypt compare; identical error message for unknown email / wrong password (no user enumeration)
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new UnauthorizedException("Invalid email or password");
        }
        issueAndStoreRefreshToken(user, response);
        return buildAuthResponse(user);
    }

    @Transactional
    public AuthResponse refresh(HttpServletRequest request, HttpServletResponse response) {
        String token = CookieUtils.extractRefreshCookie(request);
        if (token == null) {
            throw new UnauthorizedException("Missing refresh token");
        }
        // CHANGE: lookup by SHA-256 hash directly (never store or match raw tokens)
        User user = userRepository.findByRefreshTokenHash(sha256Hex(token)).orElse(null);
        if (user == null || user.getRefreshTokenExpiresAt() == null
                || user.getRefreshTokenExpiresAt().isBefore(Instant.now())) {
            throw new UnauthorizedException("Invalid or expired refresh token");
        }
        // CHANGE: rotation - every refresh invalidates the previous token (limits replay window)
        issueAndStoreRefreshToken(user, response);
        return buildAuthResponse(user);
    }

    @Transactional
    public void logout(Long userId, HttpServletResponse response) {
        // CHANGE: server-side revocation clears the stored hash so a stolen refresh token dies immediately
        userRepository.findById(userId).ifPresent(u -> {
            u.setRefreshTokenHash(null);
            u.setRefreshTokenExpiresAt(null);
        });
        CookieUtils.clearRefreshCookie(response);
    }

    private void issueAndStoreRefreshToken(User user, HttpServletResponse response) {
        byte[] bytes = new byte[48];
        secureRandom.nextBytes(bytes);
        String token = java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        user.setRefreshTokenHash(sha256Hex(token)); // CHANGE: only the hash is persisted, never the raw token
        user.setRefreshTokenExpiresAt(Instant.now().plusSeconds(appProperties.jwt().refreshTtlDays() * 86400));
        CookieUtils.setRefreshCookie(response, token, appProperties.jwt().refreshTtlDays() * 86400);
    }

    private AuthResponse buildAuthResponse(User user) {
        String accessToken = jwtService.generateAccessToken(user.getId(), user.getEmail(), user.getRole().name());
        return new AuthResponse(accessToken, "Bearer", jwtService.getAccessTtlSeconds(), UserResponse.from(user));
    }

    private String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
