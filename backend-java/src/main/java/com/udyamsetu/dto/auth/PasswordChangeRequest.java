package com.udyamsetu.dto.auth;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;

@JsonIgnoreProperties(ignoreUnknown = false)
public record PasswordChangeRequest(
        @NotBlank @JsonProperty("current_password") String currentPassword,
        @NotBlank @JsonProperty("new_password") String newPassword
) {}
