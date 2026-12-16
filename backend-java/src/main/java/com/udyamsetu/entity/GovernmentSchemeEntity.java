package com.udyamsetu.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "government_schemes")
public class GovernmentSchemeEntity {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "id", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private UUID id;

    @Column(name = "slug", nullable = false, unique = true, length = 80)
    private String slug;

    @Column(name = "name", nullable = false, length = 180)
    private String name;

    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "target_beneficiaries", nullable = false, columnDefinition = "TEXT")
    private String targetBeneficiaries;

    @Column(name = "eligibility_summary", nullable = false, columnDefinition = "TEXT")
    private String eligibilitySummary;

    @Column(name = "financial_assistance", nullable = false, columnDefinition = "TEXT")
    private String financialAssistance;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "benefits", nullable = false, columnDefinition = "JSON")
    private List<String> benefits = List.of();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "required_documents", nullable = false, columnDefinition = "JSON")
    private List<String> requiredDocuments = List.of();

    @Column(name = "document_checklist_status", nullable = false, length = 240)
    private String documentChecklistStatus;

    @Column(name = "application_process", nullable = false, columnDefinition = "TEXT")
    private String applicationProcess;

    @Column(name = "official_source_url", nullable = false, length = 500)
    private String officialSourceUrl;

    @Column(name = "verification_status", nullable = false, length = 32)
    private String verificationStatus;

    @Column(name = "status_note", nullable = false, columnDefinition = "TEXT")
    private String statusNote;

    @Column(name = "last_verified_at", nullable = false)
    private LocalDate lastVerifiedAt;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "business_tags", nullable = false, columnDefinition = "JSON")
    private List<String> businessTags = List.of();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "beneficiary_tags", nullable = false, columnDefinition = "JSON")
    private List<String> beneficiaryTags = List.of();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "states", nullable = false, columnDefinition = "JSON")
    private List<String> states = List.of();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "eligibility_rules", nullable = false, columnDefinition = "JSON")
    private List<Map<String, Object>> eligibilityRules = List.of();

    @Column(name = "eligibility_rules_complete", nullable = false)
    private boolean eligibilityRulesComplete = false;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        Instant now = Instant.now();
        if (createdAt == null) {
            createdAt = now;
        }
        if (updatedAt == null) {
            updatedAt = now;
        }
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getTargetBeneficiaries() { return targetBeneficiaries; }
    public void setTargetBeneficiaries(String targetBeneficiaries) { this.targetBeneficiaries = targetBeneficiaries; }
    public String getEligibilitySummary() { return eligibilitySummary; }
    public void setEligibilitySummary(String eligibilitySummary) { this.eligibilitySummary = eligibilitySummary; }
    public String getFinancialAssistance() { return financialAssistance; }
    public void setFinancialAssistance(String financialAssistance) { this.financialAssistance = financialAssistance; }
    public List<String> getBenefits() { return benefits; }
    public void setBenefits(List<String> benefits) { this.benefits = benefits; }
    public List<String> getRequiredDocuments() { return requiredDocuments; }
    public void setRequiredDocuments(List<String> requiredDocuments) { this.requiredDocuments = requiredDocuments; }
    public String getDocumentChecklistStatus() { return documentChecklistStatus; }
    public void setDocumentChecklistStatus(String documentChecklistStatus) { this.documentChecklistStatus = documentChecklistStatus; }
    public String getApplicationProcess() { return applicationProcess; }
    public void setApplicationProcess(String applicationProcess) { this.applicationProcess = applicationProcess; }
    public String getOfficialSourceUrl() { return officialSourceUrl; }
    public void setOfficialSourceUrl(String officialSourceUrl) { this.officialSourceUrl = officialSourceUrl; }
    public String getVerificationStatus() { return verificationStatus; }
    public void setVerificationStatus(String verificationStatus) { this.verificationStatus = verificationStatus; }
    public String getStatusNote() { return statusNote; }
    public void setStatusNote(String statusNote) { this.statusNote = statusNote; }
    public LocalDate getLastVerifiedAt() { return lastVerifiedAt; }
    public void setLastVerifiedAt(LocalDate lastVerifiedAt) { this.lastVerifiedAt = lastVerifiedAt; }
    public List<String> getBusinessTags() { return businessTags; }
    public void setBusinessTags(List<String> businessTags) { this.businessTags = businessTags; }
    public List<String> getBeneficiaryTags() { return beneficiaryTags; }
    public void setBeneficiaryTags(List<String> beneficiaryTags) { this.beneficiaryTags = beneficiaryTags; }
    public List<String> getStates() { return states; }
    public void setStates(List<String> states) { this.states = states; }
    public List<Map<String, Object>> getEligibilityRules() { return eligibilityRules; }
    public void setEligibilityRules(List<Map<String, Object>> eligibilityRules) { this.eligibilityRules = eligibilityRules; }
    public boolean isEligibilityRulesComplete() { return eligibilityRulesComplete; }
    public void setEligibilityRulesComplete(boolean eligibilityRulesComplete) { this.eligibilityRulesComplete = eligibilityRulesComplete; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
