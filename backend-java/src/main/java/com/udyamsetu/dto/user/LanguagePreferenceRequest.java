package com.udyamsetu.dto.user;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;

@JsonIgnoreProperties(ignoreUnknown = false)
public record LanguagePreferenceRequest(
        @NotBlank @JsonProperty("preferred_language") String preferredLanguage
) {}
