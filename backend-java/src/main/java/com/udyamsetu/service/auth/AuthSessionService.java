package com.udyamsetu.service.auth;

import com.udyamsetu.config.UdyamProperties;
import com.udyamsetu.entity.AuthSessionEntity;
import com.udyamsetu.repository.AuthSessionRepository;
import com.udyamsetu.web.exception.ApiException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;

@Service
public class AuthSessionService {

    public static final String REFRESH_COOKIE = "udyam_refresh";
    public static final String CSRF_COOKIE = "udyam_csrf";
    public static final long SESSION_MAX_AGE_SECONDS = 30L * 24 * 60 * 60;
    public static final long SESSION_IDLE_AGE_SECONDS = 7L * 24 * 60 * 60;
    public static final long CONCURRENT_REFRESH_GRACE_SECONDS = 5L;
    public static final String COOKIE_PATH = "/api/v1/auth";

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final Base64.Encoder URL_ENCODER = Base64.getUrlEncoder().withoutPadding();

    private final UdyamProperties properties;
    private final AuthSessionRepository authSessionRepository;

    public AuthSessionService(UdyamProperties properties, AuthSessionRepository authSessionRepository) {
        this.properties = properties;
        this.authSessionRepository = authSessionRepository;
    }

    public String opaqueToken() {
        byte[] bytes = new byte[48];
        SECURE_RANDOM.nextBytes(bytes);
        return URL_ENCODER.encodeToString(bytes);
    }

    public String tokenHash(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(token.getBytes(StandardCharsets.US_ASCII));
            return HexFormat.of().formatHex(hashed);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }

    public AuthSessionEntity newRefreshRow(UUID userId, UUID sessionId, String rawToken, Instant expiresAt) {
        AuthSessionEntity entity = new AuthSessionEntity();
        entity.setId(UUID.randomUUID());
        entity.setSessionId(sessionId);
        entity.setUserId(userId);
        entity.setTokenHash(tokenHash(rawToken));
        entity.setCreatedAt(Instant.now());
        entity.setExpiresAt(expiresAt);
        return entity;
    }

    public void validateOrigin(HttpServletRequest request) {
        String origin = request.getHeader("Origin");
        if (origin == null || !properties.getCorsOrigins().contains(origin)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Request origin is not allowed");
        }
    }

    public void validateOriginIfPresent(HttpServletRequest request) {
        String origin = request.getHeader("Origin");
        if (origin != null && !origin.isEmpty() && !properties.getCorsOrigins().contains(origin)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Request origin is not allowed");
        }
    }

    public void validateCsrf(HttpServletRequest request) {
        String cookieVal = getCookie(request, CSRF_COOKIE);
        String headerVal = request.getHeader("X-CSRF-Token");
        if (cookieVal == null || cookieVal.isEmpty() || headerVal == null || headerVal.isEmpty()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "CSRF validation failed");
        }
        boolean equal = MessageDigest.isEqual(
                cookieVal.getBytes(StandardCharsets.UTF_8),
                headerVal.getBytes(StandardCharsets.UTF_8)
        );
        if (!equal) {
            throw new ApiException(HttpStatus.FORBIDDEN, "CSRF validation failed");
        }
    }

    public String getCookie(HttpServletRequest request, String name) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (name.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }

    public void setAuthCookies(HttpServletResponse response, String refresh, String csrf, Instant expiresAt) {
        long maxAge = Math.max(0L, Duration.between(Instant.now(), expiresAt).getSeconds());
        boolean secure = properties.isCookieSecure();
        ResponseCookie refreshCookie = ResponseCookie.from(REFRESH_COOKIE, refresh)
                .maxAge(maxAge)
                .httpOnly(true)
                .secure(secure)
                .sameSite("Lax")
                .path(COOKIE_PATH)
                .build();
        ResponseCookie csrfCookie = ResponseCookie.from(CSRF_COOKIE, csrf)
                .maxAge(maxAge)
                .httpOnly(false)
                .secure(secure)
                .sameSite("Lax")
                .path("/")
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, refreshCookie.toString());
        response.addHeader(HttpHeaders.SET_COOKIE, csrfCookie.toString());
    }

    public void clearAuthCookies(HttpServletResponse response) {
        boolean secure = properties.isCookieSecure();
        ResponseCookie refreshCookie = ResponseCookie.from(REFRESH_COOKIE, "")
                .maxAge(0)
                .httpOnly(true)
                .secure(secure)
                .sameSite("Lax")
                .path(COOKIE_PATH)
                .build();
        ResponseCookie csrfCookie = ResponseCookie.from(CSRF_COOKIE, "")
                .maxAge(0)
                .httpOnly(false)
                .secure(secure)
                .sameSite("Lax")
                .path("/")
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, refreshCookie.toString());
        response.addHeader(HttpHeaders.SET_COOKIE, csrfCookie.toString());
    }

    public void revokeSession(UUID sessionId, String reason, Instant now) {
        authSessionRepository.revokeSession(sessionId, reason, now != null ? now : Instant.now());
    }

    public void revokeUserSessions(UUID userId, String reason, Instant now) {
        authSessionRepository.revokeUserSessions(userId, reason, now != null ? now : Instant.now());
    }
}
