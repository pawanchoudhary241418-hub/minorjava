package com.udyamsetu.dto.auth;

import com.fasterxml.jackson.annotation.JsonProperty;

public record TokenResponse(
        @JsonProperty("access_token") String accessToken,
        @JsonProperty("token_type") String tokenType,
        @JsonProperty("expires_in") int expiresIn
) {
    public TokenResponse(String accessToken, int expiresIn) {
        this(accessToken, "bearer", expiresIn);
    }
}
