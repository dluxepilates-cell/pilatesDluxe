package com.pilatesdluxe.security;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.ResponseCookie;

// CHANGE: refresh token travels ONLY in an HttpOnly cookie (unreadable by JS) - never in localStorage
public final class CookieUtils {

    public static final String REFRESH_COOKIE = "refresh_token";

    private CookieUtils() {
    }

    /** SameSite=None + Secure keeps the cookie working across the Vercel frontend and Render API domains. */
    public static void setRefreshCookie(HttpServletResponse response, String token, long maxAgeSeconds) {
        ResponseCookie cookie = ResponseCookie.from(REFRESH_COOKIE, token)
                .httpOnly(true)
                .secure(true)
                .sameSite("None")
                .path("/api/v1/auth") // CHANGE: cookie scoped to auth endpoints only - reduces exposure
                .maxAge(maxAgeSeconds)
                .build();
        response.addHeader("Set-Cookie", cookie.toString());
    }

    public static void clearRefreshCookie(HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from(REFRESH_COOKIE, "")
                .httpOnly(true)
                .secure(true)
                .sameSite("None")
                .path("/api/v1/auth")
                .maxAge(0) // CHANGE: maxAge=0 instructs the browser to delete the cookie immediately
                .build();
        response.addHeader("Set-Cookie", cookie.toString());
    }

    public static String extractRefreshCookie(HttpServletRequest request) {
        if (request.getCookies() == null) return null;
        for (Cookie cookie : request.getCookies()) {
            if (REFRESH_COOKIE.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }
}
