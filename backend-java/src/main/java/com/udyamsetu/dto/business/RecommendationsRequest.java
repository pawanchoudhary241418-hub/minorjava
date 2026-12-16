package com.udyamsetu.dto.business;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

public record RecommendationsRequest(
        @NotNull @DecimalMin("0") @JsonProperty("investment_budget") BigDecimal investmentBudget,
        @Pattern(regexp = "rural|semi_urban|urban") String environment,
        @Size(min = 2, max = 100) String state,
        @Size(min = 2, max = 120) String district,
        @Size(min = 2, max = 160) String village,
        @DecimalMin("0") @JsonProperty("available_space_sqm") BigDecimal availableSpaceSqm,
        @Size(max = 30) List<String> skills,
        @Size(max = 30) List<String> interests,
        @Pattern(regexp = "low|medium|high") @JsonProperty("risk_tolerance") String riskTolerance,
        @Min(1) @Max(20) Integer limit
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
        return FeasibilityRequest.normalize(skills);
    }

    @Override
    public List<String> interests() {
        return FeasibilityRequest.normalize(interests);
    }

    public int resolvedLimit() {
        return limit == null ? 10 : limit;
    }
}
