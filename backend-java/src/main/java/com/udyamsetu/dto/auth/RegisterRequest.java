package com.udyamsetu.dto.auth;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@JsonIgnoreProperties(ignoreUnknown = false)
public record RegisterRequest(
        @NotBlank @Size(min = 2, max = 120) @JsonProperty("full_name") String fullName,
        @NotBlank @Email @Size(max = 320) String email,
        @NotBlank @Size(min = 7, max = 20) @JsonProperty("phone_number") String phoneNumber,
        @NotBlank String password,
        @JsonProperty("preferred_language") String preferredLanguage
) {
    public String resolvedLanguage() {
        return preferredLanguage == null ? "en" : preferredLanguage;
    }
}
