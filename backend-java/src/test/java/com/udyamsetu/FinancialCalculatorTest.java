package com.udyamsetu;

import static org.junit.jupiter.api.Assertions.*;

import com.udyamsetu.dto.financial.CalculatorDtos.*;
import com.udyamsetu.service.finance.FinancialCalculatorService;
import java.math.BigDecimal;
import java.util.Map;
import org.junit.jupiter.api.Test;

class FinancialCalculatorTest {
    private final FinancialCalculatorService service = new FinancialCalculatorService();

    @Test
    void investmentAndProfitPreserveExpectedTotals() {
        Map<String,Object> investment = service.investment(new InvestmentRequest(
                new BigDecimal("100"), new BigDecimal("50"), new BigDecimal("25"),
                new BigDecimal("10"), new BigDecimal("15"), false, null));
        assertEquals(new BigDecimal("200.00"), investment.get("total_estimated_investment"));

        Map<String,Object> profit = service.profit(new ProfitRequest(
                new BigDecimal("1000"), new BigDecimal("300"), new BigDecimal("100"),
                new BigDecimal("50"), new BigDecimal("200"), new BigDecimal("75"),
                new BigDecimal("25"), false, null));
        assertEquals(new BigDecimal("250.00"), profit.get("estimated_net_monthly_profit"));
    }

    @Test
    void emiAndBreakEvenUseDecimalRounding() {
        Map<String,Object> emi = service.emi(new EmiRequest(
                new BigDecimal("100000"), new BigDecimal("12"), 12, false, null));
        assertEquals("8884.88", ((BigDecimal)emi.get("monthly_emi")).toPlainString());

        Map<String,Object> breakEven = service.breakEven(new BreakEvenRequest(
                new BigDecimal("1000"), new BigDecimal("20"), new BigDecimal("30"), false, null));
        assertEquals(100, breakEven.get("break_even_units"));
        assertEquals(new BigDecimal("3000.00"), breakEven.get("break_even_revenue"));
    }
}
