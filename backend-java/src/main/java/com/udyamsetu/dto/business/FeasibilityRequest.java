package com.udyamsetu.dto.business;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record FeasibilityRequest(
        @NotNull @JsonProperty("business_idea_id") UUID businessIdeaId,
        @NotNull @DecimalMin("0") @JsonProperty("investment_budget") BigDecimal investmentBudget,
        @Pattern(regexp = "rural|semi_urban|urban") String environment,
        @Size(min = 2, max = 100) String state,
        @Size(min = 2, max = 120) String district,
        @Size(min = 2, max = 160) String village,
        @DecimalMin("0") @JsonProperty("available_space_sqm") BigDecimal availableSpaceSqm,
        @Size(max = 30) List<String> skills,
        @Size(max = 30) List<String> interests,
        @Pattern(regexp = "low|medium|high") @JsonProperty("risk_tolerance") String riskTolerance
) implements BusinessDtos.AssessmentInput {

    @Override
    public String environment() {
        return environment == null ? "rural" : environment;
    }

    @Override
    public String riskTolerance() {
        return riskTolerance == null ? "medium" : riskTolerance;
    }

    @Override
    public List<String> skills() {
        return normalize(skills);
    }

    @Override
    public List<String> interests() {
        return normalize(interests);
    }

    static List<String> normalize(List<String> values) {
        if (values == null) {
            return List.of();
        }
        return values.stream()
                .filter(v -> v != null && !v.isBlank())
                .map(v -> v.trim().toLowerCase())
                .distinct()
                .toList();
    }
}
