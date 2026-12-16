package com.udyamsetu.dto.business;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.udyamsetu.entity.BusinessCategoryEntity;
import com.udyamsetu.entity.BusinessIdeaEntity;
import com.udyamsetu.entity.MarketEvidenceEntity;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class BusinessDtos {

    public static final String ESTIMATE_NOTICE =
            "Indicative INR estimates only; actual costs, revenue, and profit vary and are not guaranteed.";
    public static final String ESTIMATE_BASIS =
            "These ranges come from the seeded business catalog. The catalog does not record a source, sample geography, or estimation method; they are not verified local results.";
    public static final String MARKET_EVIDENCE_UNAVAILABLE =
            "No source-attributed village or district market evidence is available for this idea and location. Local population, demand, and competitor conditions have not been verified.";

    private BusinessDtos() {}

    public record BusinessCategoryRead(
            UUID id,
            String slug,
            String name,
            String description
    ) {
        public static BusinessCategoryRead from(BusinessCategoryEntity entity) {
            return new BusinessCategoryRead(entity.getId(), entity.getSlug(), entity.getName(), entity.getDescription());
        }
    }

    public record BusinessIdeaRead(
            UUID id,
            String slug,
            String name,
            BusinessCategoryRead category,
            String description,
            @JsonProperty("target_customer") String targetCustomer,
            @JsonProperty("required_skills") List<String> requiredSkills,
            @JsonProperty("difficulty_level") String difficultyLevel,
            @JsonProperty("rural_suitability") boolean ruralSuitability,
            @JsonProperty("urban_suitability") boolean urbanSuitability,
            @JsonProperty("minimum_investment") double minimumInvestment,
            @JsonProperty("maximum_investment") double maximumInvestment,
            @JsonProperty("equipment_requirements") List<String> equipmentRequirements,
            @JsonProperty("raw_material_requirements") List<String> rawMaterialRequirements,
            @JsonProperty("expected_monthly_revenue_min") double expectedMonthlyRevenueMin,
            @JsonProperty("expected_monthly_revenue_max") double expectedMonthlyRevenueMax,
            @JsonProperty("expected_monthly_expenses_min") double expectedMonthlyExpensesMin,
            @JsonProperty("expected_monthly_expenses_max") double expectedMonthlyExpensesMax,
            @JsonProperty("expected_monthly_profit_min") double expectedMonthlyProfitMin,
            @JsonProperty("expected_monthly_profit_max") double expectedMonthlyProfitMax,
            @JsonProperty("required_space_sqm") Double requiredSpaceSqm,
            @JsonProperty("workers_min") int workersMin,
            @JsonProperty("workers_max") int workersMax,
            @JsonProperty("risk_level") String riskLevel,
            String scalability,
            @JsonProperty("seasonal_dependency") boolean seasonalDependency,
            @JsonProperty("financial_estimate_notice") String financialEstimateNotice,
            @JsonProperty("financial_estimate_basis") String financialEstimateBasis,
            @JsonProperty("financial_estimates_verified") boolean financialEstimatesVerified
    ) {
        public static BusinessIdeaRead from(BusinessIdeaEntity entity) {
            return new BusinessIdeaRead(
                    entity.getId(),
                    entity.getSlug(),
                    entity.getName(),
                    BusinessCategoryRead.from(entity.getCategory()),
                    entity.getDescription(),
                    entity.getTargetCustomer(),
                    entity.getRequiredSkills() == null ? List.of() : entity.getRequiredSkills(),
                    entity.getDifficultyLevel(),
                    entity.isRuralSuitability(),
                    entity.isUrbanSuitability(),
                    entity.getMinimumInvestment().doubleValue(),
                    entity.getMaximumInvestment().doubleValue(),
                    entity.getEquipmentRequirements() == null ? List.of() : entity.getEquipmentRequirements(),
                    entity.getRawMaterialRequirements() == null ? List.of() : entity.getRawMaterialRequirements(),
                    entity.getExpectedMonthlyRevenueMin().doubleValue(),
                    entity.getExpectedMonthlyRevenueMax().doubleValue(),
                    entity.getExpectedMonthlyExpensesMin().doubleValue(),
                    entity.getExpectedMonthlyExpensesMax().doubleValue(),
                    entity.getExpectedMonthlyProfitMin().doubleValue(),
                    entity.getExpectedMonthlyProfitMax().doubleValue(),
                    entity.getRequiredSpaceSqm() == null ? null : entity.getRequiredSpaceSqm().doubleValue(),
                    entity.getWorkersMin(),
                    entity.getWorkersMax(),
                    entity.getRiskLevel(),
                    entity.getScalability(),
                    entity.isSeasonalDependency(),
                    ESTIMATE_NOTICE,
                    ESTIMATE_BASIS,
                    false
            );
        }
    }

    public record BusinessIdeaPage(
            List<BusinessIdeaRead> items,
            long total,
            int limit,
            int offset
    ) {}

    public record MarketEvidenceRead(
            UUID id,
            @JsonProperty("geography_level") String geographyLevel,
            @JsonProperty("geography_name") String geographyName,
            String state,
            String district,
            String subdistrict,
            String village,
            @JsonProperty("category_slug") String categorySlug,
            @JsonProperty("evidence_type") String evidenceType,
            Double value,
            String unit,
            @JsonProperty("source_name") String sourceName,
            @JsonProperty("source_url") String sourceUrl,
            @JsonProperty("source_reference_date") LocalDate sourceReferenceDate,
            @JsonProperty("collected_at") Instant collectedAt,
            @JsonProperty("verified_at") LocalDate verifiedAt,
            @JsonProperty("verification_status") String verificationStatus,
            String methodology
    ) {
        public static MarketEvidenceRead from(MarketEvidenceEntity e) {
            return new MarketEvidenceRead(
                    e.getId(), e.getGeographyLevel(), e.getGeographyName(), e.getState(),
                    e.getDistrict(), e.getSubdistrict(), e.getVillage(), e.getCategorySlug(),
                    e.getEvidenceType(), e.getValue() == null ? null : e.getValue().doubleValue(),
                    e.getUnit(), e.getSourceName(), e.getSourceUrl(), e.getSourceReferenceDate(),
                    e.getCollectedAt(), e.getVerifiedAt(), e.getVerificationStatus(), e.getMethodology()
            );
        }
    }

    public record MarketEvidenceList(
            String status,
            List<MarketEvidenceRead> records,
            String message
    ) {}

    public record SaveBusinessRequest(
            @jakarta.validation.constraints.NotNull @JsonProperty("business_id") UUID businessId
    ) {}

    public record SavedBusinessRead(
            @JsonProperty("created_at") Instant createdAt,
            BusinessIdeaRead business
    ) {}

    public record SavedBusinessList(List<SavedBusinessRead> items) {}

    public record FeasibilityResult(
            @JsonProperty("business_idea") BusinessIdeaRead businessIdea,
            @JsonProperty("feasibility_score") int feasibilityScore,
            @JsonProperty("feasibility_category") String feasibilityCategory,
            @JsonProperty("score_breakdown") java.util.Map<String, Integer> scoreBreakdown,
            List<String> strengths,
            List<String> risks,
            @JsonProperty("missing_requirements") List<String> missingRequirements,
            @JsonProperty("recommendation_explanation") String recommendationExplanation,
            @JsonProperty("evidence_assumptions") List<String> evidenceAssumptions,
            @JsonProperty("market_evidence_status") String marketEvidenceStatus,
            @JsonProperty("market_evidence_notice") String marketEvidenceNotice,
            @JsonProperty("market_evidence") List<MarketEvidenceRead> marketEvidence,
            @JsonProperty("estimate_notice") String estimateNotice
    ) {}

    public record BusinessRecommendation(
            BusinessIdeaRead business,
            @JsonProperty("recommendation_score") int recommendationScore,
            @JsonProperty("score_breakdown") java.util.Map<String, Integer> scoreBreakdown,
            @JsonProperty("suitability_explanation") String suitabilityExplanation,
            List<String> advantages,
            List<String> disadvantages,
            @JsonProperty("required_skills") List<String> requiredSkills,
            @JsonProperty("missing_requirements") List<String> missingRequirements,
            @JsonProperty("evidence_assumptions") List<String> evidenceAssumptions,
            @JsonProperty("market_evidence_status") String marketEvidenceStatus,
            @JsonProperty("market_evidence_notice") String marketEvidenceNotice,
            @JsonProperty("market_evidence") List<MarketEvidenceRead> marketEvidence
    ) {}

    public record RecommendationsResult(
            @JsonProperty("scoring_method") String scoringMethod,
            java.util.Map<String, Integer> weights,
            List<BusinessRecommendation> items,
            @JsonProperty("estimate_notice") String estimateNotice
    ) {}

    public interface AssessmentInput {
        BigDecimal investmentBudget();
        String environment();
        String state();
        String district();
        String village();
        BigDecimal availableSpaceSqm();
        List<String> skills();
        List<String> interests();
        String riskTolerance();
    }
}
