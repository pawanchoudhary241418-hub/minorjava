package com.udyamsetu.controller;

import com.udyamsetu.dto.auth.PasswordChangeRequest;
import com.udyamsetu.dto.auth.RegisterRequest;
import com.udyamsetu.dto.auth.TokenResponse;
import com.udyamsetu.dto.common.ApiResponse;
import com.udyamsetu.dto.user.MessageResponse;
import com.udyamsetu.dto.user.UserPublic;
import com.udyamsetu.security.RateLimiterRegistry;
import com.udyamsetu.security.UserPrincipal;
import com.udyamsetu.service.auth.AuthService;
import com.udyamsetu.service.auth.AuthSessionService;
import com.udyamsetu.web.exception.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;
    private final AuthSessionService sessionService;
    private final RateLimiterRegistry rateLimiterRegistry;

    public AuthController(
            AuthService authService,
            AuthSessionService sessionService,
            RateLimiterRegistry rateLimiterRegistry
    ) {
        this.authService = authService;
        this.sessionService = sessionService;
        this.rateLimiterRegistry = rateLimiterRegistry;
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<UserPublic>> register(@Valid @RequestBody RegisterRequest request) {
        UserPublic created = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(created));
    }

    @PostMapping(value = "/login", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    public TokenResponse login(
            @RequestParam("username") String username,
            @RequestParam("password") String password,
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        String clientHost = request.getRemoteAddr() == null ? "unknown" : request.getRemoteAddr();
        if (!rateLimiterRegistry.authLoginLimiter().allow(clientHost)) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Too many sign-in attempts; try again shortly");
        }
        sessionService.validateOriginIfPresent(request);
        return authService.login(username, password, response);
    }

    @PostMapping("/refresh")
    public TokenResponse refresh(HttpServletRequest request, HttpServletResponse response) {
        sessionService.validateOrigin(request);
        sessionService.validateCsrf(request);
        String presented = sessionService.getCookie(request, AuthSessionService.REFRESH_COOKIE);
        return authService.refresh(presented, response);
    }

    @PostMapping("/logout")
    public ApiResponse<MessageResponse> logout(HttpServletRequest request, HttpServletResponse response) {
        sessionService.validateOrigin(request);
        String presented = sessionService.getCookie(request, AuthSessionService.REFRESH_COOKIE);
        if (presented != null && !presented.isEmpty()) {
            sessionService.validateCsrf(request);
        }
        authService.logout(presented, response);
        return ApiResponse.ok(new MessageResponse("Signed out"));
    }

    @PostMapping("/change-password")
    public ApiResponse<MessageResponse> changePassword(
            @Valid @RequestBody PasswordChangeRequest request,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletResponse response
    ) {
        authService.changePassword(principal.user(), request, response);
        return ApiResponse.ok(new MessageResponse("Password updated"));
    }
}
