package com.udyamsetu.dto.financial;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.AssertTrue;
import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

public final class CalculatorDtos {
    private CalculatorDtos() {}

    public record InvestmentRequest(
        @DecimalMin("0") @JsonProperty("equipment_cost") BigDecimal equipmentCost,
        @DecimalMin("0") @JsonProperty("setup_cost") BigDecimal setupCost,
        @DecimalMin("0") @JsonProperty("initial_inventory") BigDecimal initialInventory,
        @DecimalMin("0") @JsonProperty("license_and_registration_cost") BigDecimal licenseAndRegistrationCost,
        @DecimalMin("0") @JsonProperty("working_capital") BigDecimal workingCapital,
        @JsonProperty("save_history") boolean saveHistory,
        @JsonProperty("business_idea_id") UUID businessIdeaId
    ) {}

    public record ProfitRequest(
        @NotNull @DecimalMin("0") @JsonProperty("monthly_revenue") BigDecimal monthlyRevenue,
        @DecimalMin("0") @JsonProperty("raw_material_expenses") BigDecimal rawMaterialExpenses,
        @DecimalMin("0") BigDecimal rent,
        @DecimalMin("0") BigDecimal electricity,
        @DecimalMin("0") BigDecimal salaries,
        @DecimalMin("0") BigDecimal transportation,
        @DecimalMin("0") @JsonProperty("other_expenses") BigDecimal otherExpenses,
        @JsonProperty("save_history") boolean saveHistory,
        @JsonProperty("business_idea_id") UUID businessIdeaId
    ) {}

    public record EmiRequest(
        @NotNull @DecimalMin(value = "0.01") @JsonProperty("loan_principal") BigDecimal loanPrincipal,
        @NotNull @DecimalMin("0") @DecimalMax("100") @JsonProperty("annual_interest_rate") BigDecimal annualInterestRate,
        @NotNull @Min(1) @Max(600) @JsonProperty("loan_duration_months") int loanDurationMonths,
        @JsonProperty("save_history") boolean saveHistory,
        @JsonProperty("business_idea_id") UUID businessIdeaId
    ) {}

    public record BreakEvenRequest(
        @NotNull @DecimalMin("0") @JsonProperty("fixed_monthly_costs") BigDecimal fixedMonthlyCosts,
        @NotNull @DecimalMin("0") @JsonProperty("variable_cost_per_unit") BigDecimal variableCostPerUnit,
        @NotNull @DecimalMin(value = "0.01") @JsonProperty("selling_price_per_unit") BigDecimal sellingPricePerUnit,
        @JsonProperty("save_history") boolean saveHistory,
        @JsonProperty("business_idea_id") UUID businessIdeaId
    ) {
        @AssertTrue(message = "Selling price must exceed variable cost per unit")
        @JsonProperty(access = JsonProperty.Access.READ_ONLY)
        public boolean isValidContribution() {
            return sellingPricePerUnit != null && variableCostPerUnit != null
                    && sellingPricePerUnit.compareTo(variableCostPerUnit) > 0;
        }
    }

    public record HistoryList(long total, int limit, int offset, java.util.List<Map<String, Object>> items) {}
}
