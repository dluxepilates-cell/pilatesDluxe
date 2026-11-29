package com.pilatesdluxe.user.dto;

// CHANGE: accessToken returned in body (memory-only on SPA) while the refresh token rides the HttpOnly cookie
public record AuthResponse(String accessToken, String tokenType, long expiresIn, UserResponse user) {}
