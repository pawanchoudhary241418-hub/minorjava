package com.udyamsetu.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.udyamsetu.dto.common.ApiResponse;
import com.udyamsetu.entity.UserEntity;
import com.udyamsetu.repository.AuthSessionRepository;
import com.udyamsetu.repository.UserRepository;
import com.udyamsetu.service.auth.AuthSessionService;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import java.util.List;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final AuthSessionRepository authSessionRepository;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            AuthSessionRepository authSessionRepository,
            UserRepository userRepository,
            ObjectMapper objectMapper
    ) {
        this.jwtService = jwtService;
        this.authSessionRepository = authSessionRepository;
        this.userRepository = userRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }
        String token = authHeader.substring(7).trim();
        if (token.isEmpty()) {
            writeError(response, 401, "Invalid authentication credentials", true);
            return;
        }

        JwtService.AccessTokenClaims claims;
        try {
            claims = jwtService.decodeAccessToken(token);
        } catch (JwtService.TokenConfigurationException ex) {
            writeError(response, 503, "Authentication is unavailable", false);
            return;
        } catch (JwtException ex) {
            writeError(response, 401, "Invalid authentication credentials", true);
            return;
        }

        UserEntity user = null;
        try {
            Instant now = Instant.now();
            Instant idleCutoff = now.minusSeconds(AuthSessionService.SESSION_IDLE_AGE_SECONDS);
            boolean activeSession = authSessionRepository.isSessionActive(
                    claims.sessionId(), claims.userId(), now, idleCutoff
            );
            if (activeSession) {
                user = userRepository.findById(claims.userId()).orElse(null);
            }
        } catch (DataAccessException ex) {
            writeError(response, 503, "User service is unavailable", false);
            return;
        }

        if (user == null) {
            writeError(response, 401, "Invalid authentication credentials", true);
            return;
        }
        if (!user.isActive()) {
            writeError(response, 403, "Inactive account", false);
            return;
        }

        UserPrincipal principal = new UserPrincipal(user, claims.sessionId());
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(principal, null, List.of());
        SecurityContextHolder.getContext().setAuthentication(authentication);
        filterChain.doFilter(request, response);
    }

    private void writeError(HttpServletResponse response, int status, String message, boolean bearerChallenge)
            throws IOException {
        SecurityContextHolder.clearContext();
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        if (bearerChallenge) {
            response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
        }
        objectMapper.writeValue(response.getWriter(), ApiResponse.fail("HTTP_ERROR", message));
    }
}
