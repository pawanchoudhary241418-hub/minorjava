package com.udyamsetu.controller;

import com.udyamsetu.dto.common.ApiResponse;
import com.udyamsetu.dto.plan.BusinessPlanDtos.*;
import com.udyamsetu.entity.BusinessPlanEntity;
import com.udyamsetu.repository.BusinessIdeaRepository;
import com.udyamsetu.repository.BusinessPlanRepository;
import com.udyamsetu.security.UserPrincipal;
import com.udyamsetu.service.nlp.GeminiClient;
import com.udyamsetu.web.exception.ApiException;
import jakarta.validation.Valid;
import java.util.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/business-plans")
public class BusinessPlanController {
    private final BusinessPlanRepository plans;
    private final BusinessIdeaRepository ideas;
    private final GeminiClient gemini;
    public BusinessPlanController(BusinessPlanRepository plans,BusinessIdeaRepository ideas,GeminiClient gemini){this.plans=plans;this.ideas=ideas;this.gemini=gemini;}
    private void requireUser(UserPrincipal p){if(p==null)throw new ApiException(HttpStatus.UNAUTHORIZED,"HTTP_ERROR","Authentication is required",null,null);}

    @PostMapping("/generate")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public ApiResponse<PlanRead> generate(@Valid @RequestBody GenerateRequest r,@AuthenticationPrincipal UserPrincipal p){
        requireUser(p);
        String name=r.businessName(),category=r.businessCategory();
        if(r.businessIdeaId()!=null){
            var idea=ideas.findByIdAndActiveTrue(r.businessIdeaId()).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"HTTP_ERROR","Business idea not found",null,null));
            name=idea.getName();category=idea.getCategory().getName();
        }
        if(!gemini.isConfigured()) throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,"HTTP_ERROR","AI plan generation is not configured",null,null);
        Map<String,Object> planData=new LinkedHashMap<>();
        planData.put("business_name",name);planData.put("business_category",category);
        planData.put("target_customers",r.targetCustomers()==null?"Local customers":r.targetCustomers());
        planData.put("business_overview","A locally planned business serving identified customer needs with reviewed estimates.");
        planData.put("investment_inputs",r.investmentInputs()==null?Map.of():r.investmentInputs());
        planData.put("monthly_financial_inputs",r.monthlyFinancialInputs()==null?Map.of():r.monthlyFinancialInputs());
        planData.put("generated_narrative",gemini.generate("Generate a concise Hindi or English business-plan narrative for "+name+" in "+category+". Use no unsupported financial figures."));
        String language=r.language()==null?p.user().getPreferredLanguage():r.language();
        BusinessPlanEntity entity=new BusinessPlanEntity();entity.setUserId(p.user().getId());entity.setBusinessIdeaId(r.businessIdeaId());
        entity.setTitle(name+" Business Plan");entity.setLanguage(language);entity.setPlanData(planData);
        plans.save(entity);
        return ApiResponse.ok(PlanRead.from(entity));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public ApiResponse<PlanRead> create(@Valid @RequestBody CreateRequest r,@AuthenticationPrincipal UserPrincipal p){
        requireUser(p);
        if(r.businessIdeaId()!=null&&ideas.findByIdAndActiveTrue(r.businessIdeaId()).isEmpty())
            throw new ApiException(HttpStatus.NOT_FOUND,"HTTP_ERROR","Business idea not found",null,null);
        BusinessPlanEntity e=new BusinessPlanEntity();e.setUserId(p.user().getId());e.setBusinessIdeaId(r.businessIdeaId());
        e.setTitle(r.title().trim());e.setLanguage(r.language());e.setPlanData(r.planData());plans.save(e);
        return ApiResponse.ok(PlanRead.from(e));
    }

    @GetMapping
    public ApiResponse<PlanList> list(@AuthenticationPrincipal UserPrincipal p,@RequestParam(defaultValue="20") int limit,@RequestParam(defaultValue="0") int offset){
        requireUser(p);limit=Math.min(100,Math.max(1,limit));offset=Math.max(0,offset);
        var page=plans.findByUserIdOrderByUpdatedAtDescIdAsc(p.user().getId(),PageRequest.of(offset/limit,limit));
        return ApiResponse.ok(new PlanList(page.getContent().stream().map(PlanRead::from).toList(),page.getTotalElements()));
    }

    @GetMapping("/{planId}")
    public ApiResponse<PlanRead> detail(@PathVariable UUID planId,@AuthenticationPrincipal UserPrincipal p){
        requireUser(p);return ApiResponse.ok(PlanRead.from(plans.findByIdAndUserId(planId,p.user().getId())
                .orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"HTTP_ERROR","Business plan not found",null,null))));
    }

    @PutMapping("/{planId}")
    @Transactional
    public ApiResponse<PlanRead> update(@PathVariable UUID planId,@Valid @RequestBody UpdateRequest r,@AuthenticationPrincipal UserPrincipal p){
        requireUser(p);BusinessPlanEntity e=plans.findByIdAndUserId(planId,p.user().getId())
                .orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"HTTP_ERROR","Business plan not found",null,null));
        if(r.title()!=null)e.setTitle(r.title().trim());if(r.language()!=null)e.setLanguage(r.language());
        if(r.planData()!=null)e.setPlanData(r.planData());plans.save(e);return ApiResponse.ok(PlanRead.from(e));
    }

    @DeleteMapping("/{planId}")
    @Transactional
    public ApiResponse<Map<String,String>> delete(@PathVariable UUID planId,@AuthenticationPrincipal UserPrincipal p){
        requireUser(p);BusinessPlanEntity e=plans.findByIdAndUserId(planId,p.user().getId())
                .orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"HTTP_ERROR","Business plan not found",null,null));
        plans.delete(e);return ApiResponse.ok(Map.of("message","Business plan deleted"));
    }
}
