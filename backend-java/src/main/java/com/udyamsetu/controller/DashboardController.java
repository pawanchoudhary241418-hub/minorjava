package com.udyamsetu.controller;

import com.udyamsetu.dto.common.ApiResponse;
import com.udyamsetu.entity.BusinessPlanEntity;
import com.udyamsetu.entity.FinancialRecordEntity;
import com.udyamsetu.entity.SavedBusinessEntity;
import com.udyamsetu.repository.*;
import com.udyamsetu.security.UserPrincipal;
import com.udyamsetu.web.exception.ApiException;
import java.time.Instant;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {
    private final SavedBusinessRepository saved;
    private final BusinessPlanRepository plans;
    private final FinancialRecordRepository records;

    public DashboardController(SavedBusinessRepository saved,BusinessPlanRepository plans,FinancialRecordRepository records){
        this.saved=saved;this.plans=plans;this.records=records;
    }

    @GetMapping("/summary")
    public ApiResponse<Map<String,Object>> summary(@AuthenticationPrincipal UserPrincipal p){
        if(p==null)throw new ApiException(HttpStatus.UNAUTHORIZED,"HTTP_ERROR","Authentication is required",null,null);
        UUID user=p.user().getId();
        List<BusinessPlanEntity> created=plans.findTop8ByUserIdOrderByCreatedAtDescIdDesc(user);
        List<BusinessPlanEntity> updated=plans.findRecentlyUpdatedByUserId(user,org.springframework.data.domain.PageRequest.of(0,8));
        List<FinancialRecordEntity> calculations=records.findByUserIdOrderByCreatedAtDescIdDesc(user,
                org.springframework.data.domain.PageRequest.of(0,8)).getContent();
        List<Map<String,Object>> activity=new ArrayList<>();
        for(BusinessPlanEntity plan:created) activity.add(Map.of("kind","plan_created","title",plan.getTitle(),"at",plan.getCreatedAt(),"id",plan.getId()));
        for(BusinessPlanEntity plan:updated) if(plan.getUpdatedAt().isAfter(plan.getCreatedAt()))
            activity.add(Map.of("kind","plan_updated","title",plan.getTitle(),"at",plan.getUpdatedAt(),"id",plan.getId()));
        for(FinancialRecordEntity record:calculations) activity.add(Map.of("kind","calculation_saved","title",record.getRecordType(),"at",record.getCreatedAt(),"id",record.getId()));
        for(SavedBusinessEntity s:saved.findByUserIdOrdered(user)) activity.add(Map.of("kind","business_saved","title",s.getBusinessIdea().getName(),"at",s.getCreatedAt(),"id",s.getBusinessIdea().getId()));
        activity.sort((a,b)->((Instant)b.get("at")).compareTo((Instant)a.get("at")));
        List<Map<String,Object>> recentPlans=created.stream().limit(5).map(DashboardController::planSummary).toList();
        List<Map<String,Object>> updatedPlans=updated.stream().limit(5).map(DashboardController::planSummary).toList();
        List<Map<String,Object>> recentCalculations=calculations.stream().limit(5).map(r->Map.<String,Object>of(
                "id",r.getId(),"record_type",r.getRecordType(),"created_at",r.getCreatedAt())).toList();
        Map<String,Object> counts=Map.of("saved_businesses",saved.countByIdUserId(user),
                "business_plans",plans.countByUserId(user),"financial_records",records.countByUserId(user));
        Map<String,Object> data=new LinkedHashMap<>();
        data.put("counts",counts);data.put("recent_plans",recentPlans);data.put("updated_plans",updatedPlans);
        data.put("recent_calculations",recentCalculations);data.put("activity",activity.stream().limit(8).toList());
        List<BusinessPlanEntity> latestCandidates = new ArrayList<>();
        latestCandidates.addAll(created);
        latestCandidates.addAll(updated);
        BusinessPlanEntity latest = latestCandidates.stream()
                .sorted(Comparator.comparing(BusinessPlanEntity::getUpdatedAt).reversed())
                .findFirst().orElse(null);
        data.put("latest_plan_financials", financials(latest));
        return ApiResponse.ok(data);
    }
    private static Map<String,Object> planSummary(BusinessPlanEntity p){
        Map<String,Object> d=p.getPlanData()==null?Map.of():p.getPlanData();
        String[] keys={"business_overview","target_customers","market_opportunity","products_services","operational_plan","implementation_roadmap"};
        long sections=Arrays.stream(keys).filter(k->d.get(k)!=null).count();
        return Map.of("id",p.getId(),"title",p.getTitle(),"created_at",p.getCreatedAt(),"updated_at",p.getUpdatedAt(),
                "sections_recorded",sections,"sections_total",keys.length);
    }

    private static Map<String,Object> financials(BusinessPlanEntity p){
        if(p==null)return null;
        Map<String,Object> d=p.getPlanData()==null?Map.of():p.getPlanData();
        Map<String,Object> result=new LinkedHashMap<>();
        result.put("plan_title",p.getTitle());
        for(String key:List.of("required_investment","estimated_monthly_revenue","estimated_monthly_expenses","estimated_monthly_profit")){
            Object value=d.get(key);
            result.put(key,value instanceof Map<?,?> amountMap && amountMap.get("amount")!=null?amountMap.get("amount"):null);
        }
        return result;
    }
}
