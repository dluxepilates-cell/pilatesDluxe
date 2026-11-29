package com.pilatesdluxe.security;

import com.pilatesdluxe.config.AppProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

// CHANGE: CSRF defence for the cookie-authenticated endpoints - cross-site POSTs are rejected by
// checking the Origin header against the configured allowed origins (state-changing cookie endpoints only)
@Component
@RequiredArgsConstructor
public class OriginCheckFilter extends OncePerRequestFilter {

    private final AppProperties appProperties;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        // CHANGE: only the endpoints that authenticate via HttpOnly cookie need Origin validation
        return !(request.getRequestURI().endsWith("/v1/auth/refresh") || request.getRequestURI().endsWith("/v1/auth/logout"));
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain) throws ServletException, IOException {
        String origin = request.getHeader("Origin");
        // CHANGE: requests without an Origin header (same-origin, curl, tests) are permitted;
        // browsers always attach Origin to cross-site POSTs, which is exactly what we block here
        if (origin != null && !isAllowedOrigin(origin)) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType("application/json");
            response.getWriter().write("{\"status\":403,\"error\":\"Forbidden\",\"message\":\"Cross-origin request rejected\"}");
            return;
        }
        filterChain.doFilter(request, response);
    }

    private boolean isAllowedOrigin(String origin) {
        List<String> allowed = appProperties.cors().allowedOrigins();
        return allowed.contains(origin); // CHANGE: strict equality against CORS_ORIGIN list - no wildcards
    }
}
