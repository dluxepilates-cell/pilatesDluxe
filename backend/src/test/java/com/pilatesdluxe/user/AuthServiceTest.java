package com.pilatesdluxe.user;

import com.pilatesdluxe.common.ConflictException;
import com.pilatesdluxe.common.UnauthorizedException;
import com.pilatesdluxe.config.AppProperties;
import com.pilatesdluxe.security.CookieUtils;
import com.pilatesdluxe.security.JwtService;
import com.pilatesdluxe.user.dto.AuthResponse;
import com.pilatesdluxe.user.dto.LoginRequest;
import com.pilatesdluxe.user.dto.RegisterRequest;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

// CHANGE: auth service tests cover registration, login, refresh rotation and revocation
class AuthServiceTest {

    private UserRepository userRepository;
    private AuthService authService;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    private static final String SECRET_32 = "unit-test-secret-key-that-is-long-enough!!";
    private static final String RAW_REFRESH = "raw-refresh-token-value-for-tests";

    @BeforeEach
    void setUp() {
        userRepository = org.mockito.Mockito.mock(UserRepository.class);
        JwtService jwtService = new JwtService(new AppProperties(
                new AppProperties.Jwt(SECRET_32, 15, 7, "pilates-dluxe"),
                new AppProperties.Cors(List.of("http://localhost:5173")),
                new AppProperties.Admin("admin@test.in", "pw"),
                14));
        authService = new AuthService(userRepository, new BCryptPasswordEncoder(), jwtService,
                new AppProperties(new AppProperties.Jwt(SECRET_32, 15, 7, "pilates-dluxe"),
                        new AppProperties.Cors(List.of()), new AppProperties.Admin("a@b.in", "p"), 14));
    }

    private static String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    @Test
    void registerCreatesUserAndSetsRefreshCookie() {
        when(userRepository.existsByEmailIgnoreCase("new@test.in")).thenReturn(false);
        when(userRepository.save(any())).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(7L);
            return u;
        });
        MockHttpServletResponse response = new MockHttpServletResponse();

        AuthResponse auth = authService.register(
                new RegisterRequest("Test Member", "new@test.in", "9811244019", "Password1"), response);

        assertThat(auth.user().id()).isEqualTo(7L);
        assertThat(auth.user().role()).isEqualTo("USER"); // CHANGE: self-signup is always USER role
        assertThat(auth.accessToken()).isNotBlank();
        // CHANGE: refresh token must arrive as HttpOnly cookie, never in the JSON body
        String setCookie = response.getHeader("Set-Cookie");
        assertThat(setCookie).contains(CookieUtils.REFRESH_COOKIE).contains("HttpOnly").contains("SameSite=None");
    }

    @Test
    void registerRejectsDuplicateEmail() {
        when(userRepository.existsByEmailIgnoreCase("dup@test.in")).thenReturn(true);
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertThatThrownBy(() -> authService.register(
                new RegisterRequest("Dup", "dup@test.in", null, "Password1"), response))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void loginFailsOnWrongPassword() {
        User user = User.builder()
                .id(1L).email("member@test.in").passwordHash(encoder.encode("Password1")).role(Role.USER)
                .build();
        when(userRepository.findByEmailIgnoreCase("member@test.in")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.login(new LoginRequest("member@test.in", "WrongPass1"),
                new MockHttpServletResponse()))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessageContaining("Invalid"); // CHANGE: same message as unknown email (no user enumeration)
    }

    @Test
    void loginFailsForUnknownEmail() {
        when(userRepository.findByEmailIgnoreCase("ghost@test.in")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new LoginRequest("ghost@test.in", "Password1"),
                new MockHttpServletResponse()))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void refreshRotatesTokenWhenHashMatches() {
        User user = User.builder()
                .id(1L).email("member@test.in").passwordHash("x").role(Role.USER)
                .refreshTokenHash(sha256Hex(RAW_REFRESH))
                .refreshTokenExpiresAt(Instant.now().plusSeconds(3600))
                .build();
        when(userRepository.findByRefreshTokenHash(sha256Hex(RAW_REFRESH))).thenReturn(Optional.of(user));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie(CookieUtils.REFRESH_COOKIE, RAW_REFRESH));
        MockHttpServletResponse response = new MockHttpServletResponse();

        AuthResponse auth = authService.refresh(request, response);

        assertThat(auth.accessToken()).isNotBlank();
        // CHANGE: rotation - stored hash must change after every refresh
        assertThat(user.getRefreshTokenHash()).isNotEqualTo(sha256Hex(RAW_REFRESH));
    }

    @Test
    void refreshRejectsExpiredToken() {
        User user = User.builder()
                .id(1L).email("member@test.in").passwordHash("x").role(Role.USER)
                .refreshTokenHash(sha256Hex(RAW_REFRESH))
                .refreshTokenExpiresAt(Instant.now().minusSeconds(10))
                .build();
        when(userRepository.findByRefreshTokenHash(sha256Hex(RAW_REFRESH))).thenReturn(Optional.of(user));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie(CookieUtils.REFRESH_COOKIE, RAW_REFRESH));

        assertThatThrownBy(() -> authService.refresh(request, new MockHttpServletResponse()))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessageContaining("expired");
    }
}
