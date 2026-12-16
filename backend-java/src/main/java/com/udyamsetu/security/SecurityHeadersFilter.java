package com.udyamsetu.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.udyamsetu.config.UdyamProperties;
import com.udyamsetu.dto.common.ApiResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class SecurityHeadersFilter extends OncePerRequestFilter {

    private static final Map<String, Integer> PRODUCTION_LIMITS = Map.of(
            "/api/v1/auth/register", 5,
            "/api/v1/auth/login", 10,
            "/api/v1/support/tickets", 10,
            "/api/v1/assistant/chat", 20
    );

    private final UdyamProperties properties;
    private final RateLimiterRegistry rateLimiterRegistry;
    private final ObjectMapper objectMapper;

    public SecurityHeadersFilter(
            UdyamProperties properties,
            RateLimiterRegistry rateLimiterRegistry,
            ObjectMapper objectMapper
    ) {
        this.properties = properties;
        this.rateLimiterRegistry = rateLimiterRegistry;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        if (properties.isProduction() && !properties.getAllowedHosts().isEmpty()) {
            String host = request.getServerName() == null ? "" : request.getServerName().toLowerCase();
            if (!properties.getAllowedHosts().contains(host)) {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                objectMapper.writeValue(response.getWriter(), ApiResponse.fail("HTTP_ERROR", "Invalid host header"));
                return;
            }
        }

        if (properties.isProduction() && "POST".equalsIgnoreCase(request.getMethod())) {
            Integer limit = PRODUCTION_LIMITS.get(request.getRequestURI());
            if (limit != null) {
                String peer = request.getRemoteAddr() == null ? "unknown" : request.getRemoteAddr();
                if (!rateLimiterRegistry.productionEndpointLimiter(request.getRequestURI(), limit).allow(peer)) {
                    response.setStatus(429);
                    response.setHeader("Retry-After", "60");
                    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
                    objectMapper.writeValue(
                            response.getWriter(),
                            ApiResponse.fail("RATE_LIMITED", "Too many requests; try again shortly")
                    );
                    return;
                }
            }
        }

        filterChain.doFilter(request, response);

        if (request.getRequestURI().startsWith("/api/")) {
            response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        }
        if (properties.isProduction()) {
            response.setHeader("X-Content-Type-Options", "nosniff");
            response.setHeader("X-Frame-Options", "DENY");
            response.setHeader("Referrer-Policy", "strict-origin-when-cross-origin");
            response.setHeader("Permissions-Policy", "camera=(), geolocation=(), microphone=()");
            response.setHeader("Cross-Origin-Opener-Policy", "same-origin");
            response.setHeader("X-Permitted-Cross-Domain-Policies", "none");
            response.setHeader("Strict-Transport-Security", "max-age=31536000; includeSubDomains");
            String contentType = response.getContentType();
            if (contentType == null || !contentType.startsWith("text/html")) {
                response.setHeader("Content-Security-Policy", "default-src 'none'; frame-ancestors 'none'; base-uri 'none'");
            }
        }
    }
}
