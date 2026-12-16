package com.udyamsetu.service.finance;

import com.udyamsetu.dto.financial.CalculatorDtos.*;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class FinancialCalculatorService {
    private static final BigDecimal CENT = new BigDecimal("0.01");
    private static final String NOTICE = "Indicative INR estimates only; actual costs, revenue, and profit vary and are not guaranteed.";

    private BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }
    private BigDecimal zero(BigDecimal value) { return value == null ? BigDecimal.ZERO : value; }

    public Map<String, Object> investment(InvestmentRequest r) {
        Map<String, Object> result = new LinkedHashMap<>();
        BigDecimal equipment = zero(r.equipmentCost()), setup = zero(r.setupCost()), inventory = zero(r.initialInventory());
        BigDecimal license = zero(r.licenseAndRegistrationCost()), capital = zero(r.workingCapital());
        result.put("equipment_cost", money(equipment));
        result.put("setup_cost", money(setup));
        result.put("initial_inventory", money(inventory));
        result.put("license_and_registration_cost", money(license));
        result.put("working_capital", money(capital));
        result.put("total_estimated_investment", money(equipment.add(setup).add(inventory).add(license).add(capital)));
        result.put("currency", "INR");
        result.put("estimate_notice", NOTICE);
        return result;
    }

    public Map<String, Object> profit(ProfitRequest r) {
        Map<String, Object> result = new LinkedHashMap<>();
        BigDecimal revenue = zero(r.monthlyRevenue());
        Map<String, BigDecimal> expenses = new LinkedHashMap<>();
        expenses.put("raw_material_expenses", zero(r.rawMaterialExpenses()));
        expenses.put("rent", zero(r.rent()));
        expenses.put("electricity", zero(r.electricity()));
        expenses.put("salaries", zero(r.salaries()));
        expenses.put("transportation", zero(r.transportation()));
        expenses.put("other_expenses", zero(r.otherExpenses()));
        BigDecimal total = expenses.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        result.put("monthly_revenue", money(revenue));
        expenses.forEach((key, value) -> result.put(key, money(value)));
        result.put("total_monthly_expenses", money(total));
        result.put("estimated_net_monthly_profit", money(revenue.subtract(total)));
        result.put("currency", "INR");
        result.put("estimate_notice", NOTICE);
        return result;
    }

    public Map<String, Object> emi(EmiRequest r) {
        Map<String, Object> result = new LinkedHashMap<>();
        BigDecimal principal = r.loanPrincipal();
        BigDecimal monthlyRate = r.annualInterestRate().divide(new BigDecimal("1200"), MathContext.DECIMAL32);
        BigDecimal emi;
        if (monthlyRate.compareTo(BigDecimal.ZERO) == 0) {
            emi = principal.divide(BigDecimal.valueOf(r.loanDurationMonths()), MathContext.DECIMAL32);
        } else {
            BigDecimal factor = BigDecimal.ONE.add(monthlyRate).pow(r.loanDurationMonths(), MathContext.DECIMAL32);
            emi = principal.multiply(monthlyRate).multiply(factor)
                    .divide(factor.subtract(BigDecimal.ONE), MathContext.DECIMAL32);
        }
        BigDecimal repayment = emi.multiply(BigDecimal.valueOf(r.loanDurationMonths())).setScale(2, RoundingMode.HALF_UP);
        result.put("monthly_emi", money(emi));
        result.put("total_repayment", repayment);
        result.put("total_interest", money(repayment.subtract(principal)));
        result.put("currency", "INR");
        result.put("estimate_notice", NOTICE);
        return result;
    }

    public Map<String, Object> breakEven(BreakEvenRequest r) {
        Map<String, Object> result = new LinkedHashMap<>();
        BigDecimal contribution = r.sellingPricePerUnit().subtract(r.variableCostPerUnit());
        if (contribution.compareTo(BigDecimal.ZERO) <= 0) throw new IllegalArgumentException("Selling price must exceed variable cost per unit");
        BigDecimal exact = r.fixedMonthlyCosts().divide(contribution, MathContext.DECIMAL32);
        BigDecimal exactRounded = exact.setScale(2, RoundingMode.HALF_UP);
        int whole = exact.setScale(0, RoundingMode.CEILING).intValue();
        result.put("contribution_per_unit", money(contribution));
        result.put("exact_break_even_units", exactRounded);
        result.put("break_even_units", whole);
        result.put("break_even_revenue", money(exact.multiply(r.sellingPricePerUnit())));
        result.put("revenue_at_whole_unit_break_even", money(BigDecimal.valueOf(whole).multiply(r.sellingPricePerUnit())));
        result.put("currency", "INR");
        result.put("estimate_notice", NOTICE);
        return result;
    }
}
