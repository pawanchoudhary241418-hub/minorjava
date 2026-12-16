package com.udyamsetu.dto.scheme;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.udyamsetu.entity.GovernmentSchemeEntity;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class SchemeDtos {
    private SchemeDtos() {}

    public record SchemeRead(UUID id, String slug, String name, String description,
            @JsonProperty("target_beneficiaries") String targetBeneficiaries,
            @JsonProperty("eligibility_summary") String eligibilitySummary,
            @JsonProperty("financial_assistance") String financialAssistance,
            List<String> benefits, @JsonProperty("required_documents") List<String> requiredDocuments,
            @JsonProperty("document_checklist_status") String documentChecklistStatus,
            @JsonProperty("application_process") String applicationProcess,
            @JsonProperty("official_source_url") String officialSourceUrl,
            @JsonProperty("verification_status") String verificationStatus,
            @JsonProperty("status_note") String statusNote,
            @JsonProperty("last_verified_at") LocalDate lastVerifiedAt,
            @JsonProperty("verification_warning") String verificationWarning) {
        public static SchemeRead from(GovernmentSchemeEntity e) {
            String warning = null;
            if (!"verified".equals(e.getVerificationStatus())) warning = e.getStatusNote();
            else if (java.time.temporal.ChronoUnit.DAYS.between(e.getLastVerifiedAt(), java.time.LocalDate.now()) > 180)
                warning = "Internal review is overdue; confirm current terms with the official source.";
            return new SchemeRead(e.getId(), e.getSlug(), e.getName(), e.getDescription(),
                    e.getTargetBeneficiaries(), e.getEligibilitySummary(), e.getFinancialAssistance(),
                    e.getBenefits(), e.getRequiredDocuments(), e.getDocumentChecklistStatus(),
                    e.getApplicationProcess(), e.getOfficialSourceUrl(), e.getVerificationStatus(),
                    e.getStatusNote(), e.getLastVerifiedAt(), warning);
        }
    }

    public record SchemeList(List<SchemeRead> items, long total) {}

    public record RecommendationRequest(
            @JsonProperty("business_idea_id") UUID businessIdeaId,
            @JsonProperty("business_category") @Size(min=2,max=80) String businessCategory,
            @Size(min=2,max=80) String state,
            @Pattern(regexp="rural|semi_urban|urban") String environment,
            @DecimalMin("0.01") @JsonProperty("project_cost") BigDecimal projectCost,
            @DecimalMin("0.01") @JsonProperty("loan_amount") BigDecimal loanAmount,
            @Min(0) @Max(120) @JsonProperty("applicant_age") Integer applicantAge,
            @DecimalMin("0") @JsonProperty("annual_income") BigDecimal annualIncome,
            @Pattern(regexp="manufacturing|services|trading|agri_allied") @JsonProperty("business_sector") String businessSector,
            @JsonProperty("is_greenfield") Boolean isGreenfield,
            @Size(max=50) @JsonProperty("provided_documents") List<String> providedDocuments,
            @Size(max=8) @JsonProperty("beneficiary_profile") List<String> beneficiaryProfile
    ) {
        @AssertTrue(message="Provide a business idea or business category")
        @JsonProperty(access=JsonProperty.Access.READ_ONLY)
        public boolean isValidContext() { return businessIdeaId != null || (businessCategory != null && !businessCategory.isBlank()); }
    }

    public record EligibilityCheck(String field, String status, String explanation,
            @JsonProperty("source_url") String sourceUrl,
            @JsonProperty("verified_at") LocalDate verifiedAt) {}

    public record Recommendation(SchemeRead scheme,
            @JsonProperty("relevance_score") int relevanceScore,
            @JsonProperty("relevance_explanation") String relevanceExplanation,
            @JsonProperty("checks_to_confirm") List<String> checksToConfirm,
            @JsonProperty("eligibility_confirmed") boolean eligibilityConfirmed,
            @JsonProperty("eligibility_status") String eligibilityStatus,
            @JsonProperty("eligibility_checks") List<EligibilityCheck> eligibilityChecks,
            @JsonProperty("eligibility_notice") String eligibilityNotice) {}

    public record RecommendationList(List<Recommendation> items,
            String notice) {}
}
