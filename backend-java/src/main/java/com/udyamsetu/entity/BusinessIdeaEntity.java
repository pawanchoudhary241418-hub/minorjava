package com.udyamsetu.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "business_ideas")
public class BusinessIdeaEntity {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "id", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private UUID id;

    @Column(name = "slug", nullable = false, unique = true, length = 100)
    private String slug;

    @Column(name = "name", nullable = false, length = 160)
    private String name;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private BusinessCategoryEntity category;

    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "target_customer", nullable = false, length = 500)
    private String targetCustomer;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "required_skills", nullable = false, columnDefinition = "JSON")
    private List<String> requiredSkills = List.of();

    @Column(name = "difficulty_level", nullable = false, length = 20)
    private String difficultyLevel;

    @Column(name = "rural_suitability", nullable = false)
    private boolean ruralSuitability = true;

    @Column(name = "urban_suitability", nullable = false)
    private boolean urbanSuitability = false;

    @Column(name = "minimum_investment", nullable = false, precision = 14, scale = 2)
    private BigDecimal minimumInvestment;

    @Column(name = "maximum_investment", nullable = false, precision = 14, scale = 2)
    private BigDecimal maximumInvestment;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "equipment_requirements", nullable = false, columnDefinition = "JSON")
    private List<String> equipmentRequirements = List.of();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "raw_material_requirements", nullable = false, columnDefinition = "JSON")
    private List<String> rawMaterialRequirements = List.of();

    @Column(name = "expected_monthly_revenue_min", nullable = false, precision = 14, scale = 2)
    private BigDecimal expectedMonthlyRevenueMin;

    @Column(name = "expected_monthly_revenue_max", nullable = false, precision = 14, scale = 2)
    private BigDecimal expectedMonthlyRevenueMax;

    @Column(name = "expected_monthly_expenses_min", nullable = false, precision = 14, scale = 2)
    private BigDecimal expectedMonthlyExpensesMin;

    @Column(name = "expected_monthly_expenses_max", nullable = false, precision = 14, scale = 2)
    private BigDecimal expectedMonthlyExpensesMax;

    @Column(name = "expected_monthly_profit_min", nullable = false, precision = 14, scale = 2)
    private BigDecimal expectedMonthlyProfitMin;

    @Column(name = "expected_monthly_profit_max", nullable = false, precision = 14, scale = 2)
    private BigDecimal expectedMonthlyProfitMax;

    @Column(name = "required_space_sqm", precision = 12, scale = 2)
    private BigDecimal requiredSpaceSqm;

    @Column(name = "workers_min", nullable = false)
    private int workersMin = 1;

    @Column(name = "workers_max", nullable = false)
    private int workersMax = 1;

    @Column(name = "risk_level", nullable = false, length = 10)
    private String riskLevel;

    @Column(name = "scalability", nullable = false, length = 20)
    private String scalability;

    @Column(name = "seasonal_dependency", nullable = false)
    private boolean seasonalDependency = false;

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
    public BusinessCategoryEntity getCategory() { return category; }
    public void setCategory(BusinessCategoryEntity category) { this.category = category; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getTargetCustomer() { return targetCustomer; }
    public void setTargetCustomer(String targetCustomer) { this.targetCustomer = targetCustomer; }
    public List<String> getRequiredSkills() { return requiredSkills; }
    public void setRequiredSkills(List<String> requiredSkills) { this.requiredSkills = requiredSkills; }
    public String getDifficultyLevel() { return difficultyLevel; }
    public void setDifficultyLevel(String difficultyLevel) { this.difficultyLevel = difficultyLevel; }
    public boolean isRuralSuitability() { return ruralSuitability; }
    public void setRuralSuitability(boolean ruralSuitability) { this.ruralSuitability = ruralSuitability; }
    public boolean isUrbanSuitability() { return urbanSuitability; }
    public void setUrbanSuitability(boolean urbanSuitability) { this.urbanSuitability = urbanSuitability; }
    public BigDecimal getMinimumInvestment() { return minimumInvestment; }
    public void setMinimumInvestment(BigDecimal minimumInvestment) { this.minimumInvestment = minimumInvestment; }
    public BigDecimal getMaximumInvestment() { return maximumInvestment; }
    public void setMaximumInvestment(BigDecimal maximumInvestment) { this.maximumInvestment = maximumInvestment; }
    public List<String> getEquipmentRequirements() { return equipmentRequirements; }
    public void setEquipmentRequirements(List<String> equipmentRequirements) { this.equipmentRequirements = equipmentRequirements; }
    public List<String> getRawMaterialRequirements() { return rawMaterialRequirements; }
    public void setRawMaterialRequirements(List<String> rawMaterialRequirements) { this.rawMaterialRequirements = rawMaterialRequirements; }
    public BigDecimal getExpectedMonthlyRevenueMin() { return expectedMonthlyRevenueMin; }
    public void setExpectedMonthlyRevenueMin(BigDecimal expectedMonthlyRevenueMin) { this.expectedMonthlyRevenueMin = expectedMonthlyRevenueMin; }
    public BigDecimal getExpectedMonthlyRevenueMax() { return expectedMonthlyRevenueMax; }
    public void setExpectedMonthlyRevenueMax(BigDecimal expectedMonthlyRevenueMax) { this.expectedMonthlyRevenueMax = expectedMonthlyRevenueMax; }
    public BigDecimal getExpectedMonthlyExpensesMin() { return expectedMonthlyExpensesMin; }
    public void setExpectedMonthlyExpensesMin(BigDecimal expectedMonthlyExpensesMin) { this.expectedMonthlyExpensesMin = expectedMonthlyExpensesMin; }
    public BigDecimal getExpectedMonthlyExpensesMax() { return expectedMonthlyExpensesMax; }
    public void setExpectedMonthlyExpensesMax(BigDecimal expectedMonthlyExpensesMax) { this.expectedMonthlyExpensesMax = expectedMonthlyExpensesMax; }
    public BigDecimal getExpectedMonthlyProfitMin() { return expectedMonthlyProfitMin; }
    public void setExpectedMonthlyProfitMin(BigDecimal expectedMonthlyProfitMin) { this.expectedMonthlyProfitMin = expectedMonthlyProfitMin; }
    public BigDecimal getExpectedMonthlyProfitMax() { return expectedMonthlyProfitMax; }
    public void setExpectedMonthlyProfitMax(BigDecimal expectedMonthlyProfitMax) { this.expectedMonthlyProfitMax = expectedMonthlyProfitMax; }
    public BigDecimal getRequiredSpaceSqm() { return requiredSpaceSqm; }
    public void setRequiredSpaceSqm(BigDecimal requiredSpaceSqm) { this.requiredSpaceSqm = requiredSpaceSqm; }
    public int getWorkersMin() { return workersMin; }
    public void setWorkersMin(int workersMin) { this.workersMin = workersMin; }
    public int getWorkersMax() { return workersMax; }
    public void setWorkersMax(int workersMax) { this.workersMax = workersMax; }
    public String getRiskLevel() { return riskLevel; }
    public void setRiskLevel(String riskLevel) { this.riskLevel = riskLevel; }
    public String getScalability() { return scalability; }
    public void setScalability(String scalability) { this.scalability = scalability; }
    public boolean isSeasonalDependency() { return seasonalDependency; }
    public void setSeasonalDependency(boolean seasonalDependency) { this.seasonalDependency = seasonalDependency; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
