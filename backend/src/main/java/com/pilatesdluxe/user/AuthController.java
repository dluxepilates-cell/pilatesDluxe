package com.pilatesdluxe.user;

import com.pilatesdluxe.security.SecurityUser;
import com.pilatesdluxe.user.dto.AuthResponse;
import com.pilatesdluxe.user.dto.LoginRequest;
import com.pilatesdluxe.user.dto.RegisterRequest;
import com.pilatesdluxe.user.dto.UserResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

// CHANGE: REST auth endpoints replace the demo's in-memory mock (register/login/refresh/logout/me)
@Tag(name = "Auth")
@RestController
@RequestMapping("/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "Create a member account and get an access token")
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request, HttpServletResponse response) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request, response));
    }

    @Operation(summary = "Login with email + password; sets HttpOnly refresh cookie")
    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request, HttpServletResponse response) {
        return authService.login(request, response);
    }

    @Operation(summary = "Exchange the refresh cookie for a new access token (rotates the cookie)")
    @PostMapping("/refresh")
    public AuthResponse refresh(HttpServletRequest request, HttpServletResponse response) {
        return authService.refresh(request, response);
    }

    @Operation(summary = "Revoke the refresh token and clear the cookie")
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@AuthenticationPrincipal SecurityUser principal, HttpServletResponse response) {
        if (principal != null) {
            authService.logout(principal.getId(), response);
        }
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Profile of the currently authenticated user")
    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal SecurityUser principal) {
        return UserResponse.from(principal.getUser());
    }
}
