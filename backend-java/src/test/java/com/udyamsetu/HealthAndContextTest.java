package com.udyamsetu;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.springframework.http.MediaType;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import com.udyamsetu.repository.BusinessCategoryRepository;
import com.udyamsetu.repository.UserRepository;

@SpringBootTest(properties = {
        "udyam.seed-on-startup=true",
        "udyam.demo-user-seed-on-startup=false"
})
@AutoConfigureMockMvc
class HealthAndContextTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private BusinessCategoryRepository categoryRepository;

    @Test
    void productionStyleSeedKeepsCatalogButNotDemoAccount() {
        assertTrue(categoryRepository.count() > 0);
        assertFalse(userRepository.existsByEmail("demo@udyamsetu.in"));
    }

    @Test
    void rootAndHealthEndpointsWork() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.name").value("Udyam Setu Backend"))
                .andExpect(jsonPath("$.data.status").value("ok"));

        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("ok"));

        mockMvc.perform(get("/api/v1/health/db"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("ok"));
    }

    @Test
    void publicInvestmentCalculatorReturnsFastApiEnvelope() throws Exception {
        mockMvc.perform(post("/api/v1/calculators/investment")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"equipment_cost":100,"setup_cost":50,"initial_inventory":25,
                                 "license_and_registration_cost":10,"working_capital":15}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.currency").value("INR"))
                .andExpect(jsonPath("$.data.total_estimated_investment").value(200.00));
    }
}
