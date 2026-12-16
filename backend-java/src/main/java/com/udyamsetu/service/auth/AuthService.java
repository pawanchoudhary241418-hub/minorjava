package com.udyamsetu.service.auth;

import com.udyamsetu.dto.auth.PasswordChangeRequest;
import com.udyamsetu.dto.auth.RegisterRequest;
import com.udyamsetu.dto.auth.TokenResponse;
import com.udyamsetu.dto.user.UserPublic;
import com.udyamsetu.entity.AuthSessionEntity;
import com.udyamsetu.entity.UserEntity;
import com.udyamsetu.repository.AuthSessionRepository;
import com.udyamsetu.repository.UserRepository;
import com.udyamsetu.security.JwtService;
import com.udyamsetu.security.PasswordService;
import com.udyamsetu.web.exception.ApiException;
import com.udyamsetu.web.exception.GlobalExceptionHandler;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final Pattern SIMPLE_EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final UserRepository userRepository;
    private final AuthSessionRepository authSessionRepository;
    private final PasswordService passwordService;
    private final JwtService jwtService;
    private final AuthSessionService sessionService;

    public AuthService(
            UserRepository userRepository,
            AuthSessionRepository authSessionRepository,
            PasswordService passwordService,
            JwtService jwtService,
            AuthSessionService sessionService
    ) {
        this.userRepository = userRepository;
        this.authSessionRepository = authSessionRepository;
        this.passwordService = passwordService;
        this.jwtService = jwtService;
        this.sessionService = sessionService;
    }

    @Transactional
    public UserPublic register(RegisterRequest request) {
        String fullName = validateField("full_name", () -> ValidationHelper.cleanFullName(request.fullName()));
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        String phone = validateField("phone_number", () -> ValidationHelper.normalizeIndianPhone(request.phoneNumber()));
        validateField("password", () -> {
            ValidationHelper.validatePasswordStrength(request.password());
            return null;
        });
        String language = validateField("preferred_language", () -> ValidationHelper.validateLanguage(request.resolvedLanguage()));

        if (userRepository.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists");
        }

        UserEntity user = new UserEntity();
        user.setFullName(fullName);
        user.setEmail(email);
        user.setPhoneNumber(phone);
        user.setHashedPassword(passwordService.hashPassword(request.password()));
        user.setPreferredLanguage(language);
        user.setActive(true);
        user.setVerified(false);

        try {
            UserEntity saved = userRepository.saveAndFlush(user);
            return UserPublic.from(saved);
        } catch (DataIntegrityViolationException ex) {
            if (userRepository.existsByEmail(email)) {
                throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists");
            }
            throw ex;
        }
    }

    @Transactional
    public TokenResponse login(String username, String password, HttpServletResponse response) {
        String candidateEmail = username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
        UserEntity user = SIMPLE_EMAIL.matcher(candidateEmail).matches()
                ? userRepository.findByEmail(candidateEmail).orElse(null)
                : null;

        if (user == null || !passwordService.verifyPassword(password, user.getHashedPassword()) || !user.isActive()) {
            throw new ApiException(
                    HttpStatus.UNAUTHORIZED,
                    "HTTP_ERROR",
                    "Email or password is incorrect",
                    null,
                    GlobalExceptionHandler.bearerHeaders()
            );
        }

        Instant now = Instant.now();
        UUID sessionId = UUID.randomUUID();
        String refreshToken = sessionService.opaqueToken();
        String csrfToken = sessionService.opaqueToken();
        Instant expiresAt = now.plusSeconds(AuthSessionService.SESSION_MAX_AGE_SECONDS);

        AuthSessionEntity refreshRow = sessionService.newRefreshRow(user.getId(), sessionId, refreshToken, expiresAt);
        JwtService.IssuedToken issued;
        try {
            issued = jwtService.createAccessToken(user.getId(), sessionId);
        } catch (JwtService.TokenConfigurationException ex) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Authentication is not configured");
        }

        authSessionRepository.save(refreshRow);
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        response.setHeader(HttpHeaders.PRAGMA, "no-cache");
        sessionService.setAuthCookies(response, refreshToken, csrfToken, expiresAt);
        return new TokenResponse(issued.token(), issued.expiresInSeconds());
    }

    @Transactional(noRollbackFor = ApiException.class)
    public TokenResponse refresh(String presentedToken, HttpServletResponse response) {
        if (presentedToken == null || presentedToken.isBlank()) {
            sessionService.clearAuthCookies(response);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Refresh session is invalid or expired");
        }

        Instant now = Instant.now();
        AuthSessionEntity current = authSessionRepository
                .findByTokenHashForUpdate(sessionService.tokenHash(presentedToken))
                .orElse(null);

        if (current == null || current.getRevokedAt() != null) {
            sessionService.clearAuthCookies(response);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Refresh session is invalid or expired");
        }

        Instant expiry = current.getExpiresAt();
        Instant idleCutoff = now.minusSeconds(AuthSessionService.SESSION_IDLE_AGE_SECONDS);
        if (!expiry.isAfter(now) || !current.getCreatedAt().isAfter(idleCutoff)) {
            sessionService.revokeSession(current.getSessionId(), "expired", now);
            sessionService.clearAuthCookies(response);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Refresh session is invalid or expired");
        }

        if (current.getConsumedAt() != null) {
            long elapsed = Duration.between(current.getConsumedAt(), now).getSeconds();
            if (AuthSessionService.CONCURRENT_REFRESH_GRACE_SECONDS > 0
                    && elapsed >= 0
                    && elapsed <= AuthSessionService.CONCURRENT_REFRESH_GRACE_SECONDS) {
                throw new ApiException(HttpStatus.CONFLICT, "A refresh is already in progress; retry shortly");
            }
            sessionService.revokeSession(current.getSessionId(), "refresh_reuse", now);
            sessionService.clearAuthCookies(response);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Refresh session was revoked");
        }

        String replacementToken = sessionService.opaqueToken();
        String csrfToken = sessionService.opaqueToken();
        AuthSessionEntity replacement = sessionService.newRefreshRow(
                current.getUserId(), current.getSessionId(), replacementToken, expiry
        );
        authSessionRepository.saveAndFlush(replacement);
        current.setConsumedAt(now);
        current.setReplacedById(replacement.getId());
        authSessionRepository.save(current);

        JwtService.IssuedToken issued;
        try {
            issued = jwtService.createAccessToken(current.getUserId(), current.getSessionId());
        } catch (JwtService.TokenConfigurationException ex) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Authentication is not configured");
        }

        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        response.setHeader(HttpHeaders.PRAGMA, "no-cache");
        sessionService.setAuthCookies(response, replacementToken, csrfToken, expiry);
        return new TokenResponse(issued.token(), issued.expiresInSeconds());
    }

    @Transactional
    public void logout(String presentedToken, HttpServletResponse response) {
        if (presentedToken != null && !presentedToken.isBlank()) {
            AuthSessionEntity current = authSessionRepository
                    .findByTokenHashForUpdate(sessionService.tokenHash(presentedToken))
                    .orElse(null);
            if (current != null) {
                sessionService.revokeSession(current.getSessionId(), "logout", Instant.now());
            }
        }
        sessionService.clearAuthCookies(response);
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
    }

    @Transactional
    public void changePassword(UserEntity user, PasswordChangeRequest request, HttpServletResponse response) {
        validateField("new_password", () -> {
            ValidationHelper.validatePasswordStrength(request.newPassword());
            return null;
        });
        if (!passwordService.verifyPassword(request.currentPassword(), user.getHashedPassword())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Current password is incorrect");
        }
        user.setHashedPassword(passwordService.hashPassword(request.newPassword()));
        userRepository.save(user);
        sessionService.revokeUserSessions(user.getId(), "password_change", Instant.now());
        sessionService.clearAuthCookies(response);
    }

    @FunctionalInterface
    public interface SupplierWithException<T> {
        T get();
    }

    public static <T> T validateField(String fieldName, SupplierWithException<T> validator) {
        try {
            return validator.get();
        } catch (IllegalArgumentException ex) {
            throw new ApiException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "VALIDATION_ERROR",
                    "Request validation failed",
                    List.of(Map.of("type", "value_error", "loc", List.of("body", fieldName), "msg", ex.getMessage())),
                    null
            );
        }
    }
}
