package com.udyamsetu.dto.plan;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.udyamsetu.entity.BusinessPlanEntity;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class BusinessPlanDtos {
    private BusinessPlanDtos(){}
    public record GenerateRequest(@JsonProperty("business_idea_id") UUID businessIdeaId,
            @Size(min=2,max=160) @JsonProperty("business_name") String businessName,
            @Size(min=2,max=120) @JsonProperty("business_category") String businessCategory,
            @Size(max=1000) @JsonProperty("target_customers") String targetCustomers,
            @Pattern(regexp="en|hi|ur|mr") String language,
            @JsonProperty("investment_inputs") Map<String,Object> investmentInputs,
            @JsonProperty("monthly_financial_inputs") Map<String,Object> monthlyFinancialInputs) {
        @AssertTrue(message="Provide a catalog business idea or both a business name and category")
        @JsonProperty(access=JsonProperty.Access.READ_ONLY)
        public boolean isValidBusinessSource(){return businessIdeaId!=null||(businessName!=null&&businessCategory!=null);}
    }
    public record CreateRequest(@Size(min=2,max=180) String title,
            @Pattern(regexp="en|hi|ur|mr") String language,
            @JsonProperty("business_idea_id") UUID businessIdeaId,
            @NotNull @JsonProperty("plan_data") Map<String,Object> planData) {}
    public record UpdateRequest(@Size(min=2,max=180) String title,
            @Pattern(regexp="en|hi|ur|mr") String language,
            @JsonProperty("plan_data") Map<String,Object> planData) {}
    public record PlanRead(UUID id,String title,String language,@JsonProperty("business_idea_id") UUID businessIdeaId,
            @JsonProperty("plan_data") Map<String,Object> planData,@JsonProperty("created_at") Instant createdAt,
            @JsonProperty("updated_at") Instant updatedAt){
        public static PlanRead from(BusinessPlanEntity p){return new PlanRead(p.getId(),p.getTitle(),p.getLanguage(),
                p.getBusinessIdeaId(),p.getPlanData(),p.getCreatedAt(),p.getUpdatedAt());}
    }
    public record PlanList(List<PlanRead> items,long total) {}
}
