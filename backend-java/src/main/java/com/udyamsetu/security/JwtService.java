package com.udyamsetu.security;

import com.udyamsetu.config.UdyamProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    private final UdyamProperties properties;

    public JwtService(UdyamProperties properties) {
        this.properties = properties;
    }

    public record AccessTokenClaims(UUID userId, UUID sessionId) {}

    public record IssuedToken(String token, int expiresInSeconds) {}

    public static class TokenConfigurationException extends RuntimeException {
        public TokenConfigurationException(String message) {
            super(message);
        }
    }

    private SecretKey signingKey() {
        String secret = properties.getSecretKey() == null ? "" : properties.getSecretKey();
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new TokenConfigurationException("JWT signing secret is not configured");
        }
        return Keys.hmacShaKeyFor(bytes);
    }

    public IssuedToken createAccessToken(UUID userId, UUID sessionId) {
        SecretKey key = signingKey();
        int expiresIn = properties.getAccessTokenExpireMinutes() * 60;
        Instant now = Instant.now();
        Instant exp = now.plusSeconds(expiresIn);
        String token = Jwts.builder()
                .subject(userId.toString())
                .claim("sid", sessionId.toString())
                .claim("type", "access")
                .issuedAt(Date.from(now))
                .expiration(Date.from(exp))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
        return new IssuedToken(token, expiresIn);
    }

    public AccessTokenClaims decodeAccessToken(String token) {
        SecretKey key = signingKey();
        Claims claims = Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
        if (!"access".equals(claims.get("type", String.class))) {
            throw new JwtException("Invalid token type");
        }
        String sub = claims.getSubject();
        String sid = claims.get("sid", String.class);
        if (sub == null || sid == null || claims.getIssuedAt() == null || claims.getExpiration() == null) {
            throw new JwtException("Missing required token claims");
        }
        try {
            return new AccessTokenClaims(UUID.fromString(sub), UUID.fromString(sid));
        } catch (IllegalArgumentException ex) {
            throw new JwtException("Invalid token subject");
        }
    }
}
