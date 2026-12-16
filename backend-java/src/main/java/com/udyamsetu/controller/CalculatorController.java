package com.udyamsetu.controller;

import com.udyamsetu.dto.common.ApiResponse;
import com.udyamsetu.dto.financial.CalculatorDtos.*;
import com.udyamsetu.entity.FinancialRecordEntity;
import com.udyamsetu.repository.BusinessIdeaRepository;
import com.udyamsetu.repository.FinancialRecordRepository;
import com.udyamsetu.security.UserPrincipal;
import com.udyamsetu.service.finance.FinancialCalculatorService;
import com.udyamsetu.web.exception.ApiException;
import jakarta.validation.Valid;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class CalculatorController {
    private final FinancialCalculatorService calculator;
    private final FinancialRecordRepository records;
    private final BusinessIdeaRepository ideas;

    public CalculatorController(FinancialCalculatorService calculator, FinancialRecordRepository records, BusinessIdeaRepository ideas) {
        this.calculator = calculator; this.records = records; this.ideas = ideas;
    }

    @PostMapping("/calculators/investment")
    public ApiResponse<Map<String, Object>> investment(@Valid @RequestBody InvestmentRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        Map<String,Object> inputs=new LinkedHashMap<>();
        inputs.put("equipment_cost",request.equipmentCost());inputs.put("setup_cost",request.setupCost());
        inputs.put("initial_inventory",request.initialInventory());inputs.put("license_and_registration_cost",request.licenseAndRegistrationCost());
        inputs.put("working_capital",request.workingCapital());
        return calculate("investment", request.saveHistory(), request.businessIdeaId(), principal,
                calculator.investment(request), inputs);
    }

    @PostMapping("/calculators/profit")
    public ApiResponse<Map<String, Object>> profit(@Valid @RequestBody ProfitRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        Map<String,Object> inputs=new LinkedHashMap<>();
        inputs.put("monthly_revenue",request.monthlyRevenue());inputs.put("raw_material_expenses",request.rawMaterialExpenses());
        inputs.put("rent",request.rent());inputs.put("electricity",request.electricity());inputs.put("salaries",request.salaries());
        inputs.put("transportation",request.transportation());inputs.put("other_expenses",request.otherExpenses());
        return calculate("profit", request.saveHistory(), request.businessIdeaId(), principal,
                calculator.profit(request), inputs);
    }

    @PostMapping("/calculators/emi")
    public ApiResponse<Map<String, Object>> emi(@Valid @RequestBody EmiRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        Map<String,Object> inputs=new LinkedHashMap<>();
        inputs.put("loan_principal",request.loanPrincipal());inputs.put("annual_interest_rate",request.annualInterestRate());
        inputs.put("loan_duration_months",request.loanDurationMonths());
        return calculate("emi", request.saveHistory(), request.businessIdeaId(), principal,
                calculator.emi(request), inputs);
    }

    @PostMapping("/calculators/break-even")
    public ApiResponse<Map<String, Object>> breakEven(@Valid @RequestBody BreakEvenRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        Map<String,Object> inputs=new LinkedHashMap<>();
        inputs.put("fixed_monthly_costs",request.fixedMonthlyCosts());inputs.put("variable_cost_per_unit",request.variableCostPerUnit());
        inputs.put("selling_price_per_unit",request.sellingPricePerUnit());
        return calculate("break_even", request.saveHistory(), request.businessIdeaId(), principal,
                calculator.breakEven(request), inputs);
    }

    @Transactional
    private ApiResponse<Map<String, Object>> calculate(String type, boolean save, UUID businessId,
            UserPrincipal principal, Map<String, Object> result, Map<String, Object> inputs) {
        if (save && principal == null) throw new ApiException(HttpStatus.UNAUTHORIZED, "HTTP_ERROR", "Sign in to save this calculation to financial history", null, null);
        if (businessId != null && !ideas.existsByIdAndActiveTrue(businessId))
            throw new ApiException(HttpStatus.NOT_FOUND, "HTTP_ERROR", "Business idea not found", null, null);
        if (save) {
            FinancialRecordEntity record = new FinancialRecordEntity();
            record.setUserId(principal.user().getId());
            record.setBusinessIdeaId(businessId);
            record.setRecordType(type);
            record.setInputs(new java.util.LinkedHashMap<>(inputs));
            record.setResults(new java.util.LinkedHashMap<>(result));
            records.save(record);
        }
        return ApiResponse.ok(result);
    }

    @GetMapping("/financial-history")
    public ApiResponse<Map<String, Object>> history(@AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "20") int limit, @RequestParam(defaultValue = "0") int offset) {
        limit = Math.min(100, Math.max(1, limit)); offset = Math.max(0, offset);
        Page<FinancialRecordEntity> page = records.findByUserIdOrderByCreatedAtDescIdDesc(
                principal.user().getId(), PageRequest.of(offset / limit, limit));
        java.util.List<Map<String, Object>> items = page.stream().map(r -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", r.getId());
            item.put("record_type", r.getRecordType());
            item.put("inputs", r.getInputs());
            item.put("results", r.getResults());
            item.put("created_at", r.getCreatedAt());
            item.put("business_idea_id", r.getBusinessIdeaId());
            return item;
        }).toList();
        return ApiResponse.ok(Map.of("items", items, "total", page.getTotalElements(), "limit", limit, "offset", offset));
    }

    @GetMapping("/financial-history/{recordId}")
    public ApiResponse<Map<String, Object>> historyDetail(@PathVariable UUID recordId,
            @AuthenticationPrincipal UserPrincipal principal) {
        FinancialRecordEntity r = records.findByIdAndUserId(recordId, principal.user().getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "HTTP_ERROR", "Financial record not found", null, null));
        Map<String, Object> detail = new LinkedHashMap<>();
        detail.put("id", r.getId());
        detail.put("record_type", r.getRecordType());
        detail.put("inputs", r.getInputs());
        detail.put("results", r.getResults());
        detail.put("created_at", r.getCreatedAt());
        detail.put("business_idea_id", r.getBusinessIdeaId());
        return ApiResponse.ok(detail);
    }

    @DeleteMapping("/financial-history/{recordId}")
    public ApiResponse<Map<String, Object>> deleteHistory(@PathVariable UUID recordId,
            @AuthenticationPrincipal UserPrincipal principal) {
        FinancialRecordEntity r = records.findByIdAndUserId(recordId, principal.user().getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "HTTP_ERROR", "Financial record not found", null, null));
        records.delete(r);
        return ApiResponse.ok(Map.of("id", recordId));
    }
}
