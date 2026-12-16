package com.udyamsetu.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "market_evidence")
public class MarketEvidenceEntity {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "id", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private UUID id;

    @Column(name = "geography_level", nullable = false, length = 20)
    private String geographyLevel;

    @Column(name = "geography_name", nullable = false, length = 160)
    private String geographyName;

    @Column(name = "state", nullable = false, length = 100)
    private String state;

    @Column(name = "district", length = 120)
    private String district;

    @Column(name = "subdistrict", length = 120)
    private String subdistrict;

    @Column(name = "village", length = 160)
    private String village;

    @Column(name = "category_slug", length = 80)
    private String categorySlug;

    @Column(name = "evidence_type", nullable = false, length = 32)
    private String evidenceType;

    @Column(name = "value", precision = 16, scale = 2)
    private BigDecimal value;

    @Column(name = "unit", nullable = false, length = 40)
    private String unit;

    @Column(name = "source_name", nullable = false, length = 180)
    private String sourceName;

    @Column(name = "source_url", nullable = false, length = 1000)
    private String sourceUrl;

    @Column(name = "source_reference_date")
    private LocalDate sourceReferenceDate;

    @Column(name = "collected_at", nullable = false)
    private Instant collectedAt;

    @Column(name = "verified_at")
    private LocalDate verifiedAt;

    @Column(name = "verification_status", nullable = false, length = 20)
    private String verificationStatus = "unverified";

    @Column(name = "methodology", nullable = false, columnDefinition = "TEXT")
    private String methodology;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        Instant now = Instant.now();
        if (collectedAt == null) {
            collectedAt = now;
        }
        if (createdAt == null) {
            createdAt = now;
        }
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getGeographyLevel() { return geographyLevel; }
    public void setGeographyLevel(String geographyLevel) { this.geographyLevel = geographyLevel; }
    public String getGeographyName() { return geographyName; }
    public void setGeographyName(String geographyName) { this.geographyName = geographyName; }
    public String getState() { return state; }
    public void setState(String state) { this.state = state; }
    public String getDistrict() { return district; }
    public void setDistrict(String district) { this.district = district; }
    public String getSubdistrict() { return subdistrict; }
    public void setSubdistrict(String subdistrict) { this.subdistrict = subdistrict; }
    public String getVillage() { return village; }
    public void setVillage(String village) { this.village = village; }
    public String getCategorySlug() { return categorySlug; }
    public void setCategorySlug(String categorySlug) { this.categorySlug = categorySlug; }
    public String getEvidenceType() { return evidenceType; }
    public void setEvidenceType(String evidenceType) { this.evidenceType = evidenceType; }
    public BigDecimal getValue() { return value; }
    public void setValue(BigDecimal value) { this.value = value; }
    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }
    public String getSourceName() { return sourceName; }
    public void setSourceName(String sourceName) { this.sourceName = sourceName; }
    public String getSourceUrl() { return sourceUrl; }
    public void setSourceUrl(String sourceUrl) { this.sourceUrl = sourceUrl; }
    public LocalDate getSourceReferenceDate() { return sourceReferenceDate; }
    public void setSourceReferenceDate(LocalDate sourceReferenceDate) { this.sourceReferenceDate = sourceReferenceDate; }
    public Instant getCollectedAt() { return collectedAt; }
    public void setCollectedAt(Instant collectedAt) { this.collectedAt = collectedAt; }
    public LocalDate getVerifiedAt() { return verifiedAt; }
    public void setVerifiedAt(LocalDate verifiedAt) { this.verifiedAt = verifiedAt; }
    public String getVerificationStatus() { return verificationStatus; }
    public void setVerificationStatus(String verificationStatus) { this.verificationStatus = verificationStatus; }
    public String getMethodology() { return methodology; }
    public void setMethodology(String methodology) { this.methodology = methodology; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
