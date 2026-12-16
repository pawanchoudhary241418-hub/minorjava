package com.udyamsetu.service.seed;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.udyamsetu.entity.*;
import com.udyamsetu.repository.*;
import com.udyamsetu.security.PasswordService;
import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class SeedDataService implements ApplicationRunner {
    private final ObjectMapper mapper;
    private final UdyamConfig config;
    private final BusinessCategoryRepository categories;
    private final BusinessIdeaRepository ideas;
    private final GovernmentSchemeRepository schemes;
    private final UserRepository users;
    private final PasswordService passwords;

    public SeedDataService(ObjectMapper mapper, UdyamConfig config, BusinessCategoryRepository categories,
            BusinessIdeaRepository ideas, GovernmentSchemeRepository schemes, UserRepository users,
            PasswordService passwords) {
        this.mapper=mapper;this.config=config;this.categories=categories;this.ideas=ideas;this.schemes=schemes;
        this.users=users;this.passwords=passwords;
    }

    @Transactional
    @Override
    public void run(ApplicationArguments args) throws Exception {
        if(!config.seedOnStartup())return;
        if (config.demoUserSeedOnStartup()) {
            seedDemoUser();
        }
        seedCatalog();
        seedSchemes();
    }

    private void seedDemoUser() {
        String email = "demo@udyamsetu.in";
        if (users.existsByEmail(email)) {
            return;
        }
        UserEntity user = new UserEntity();
        user.setFullName("Udyam Demo User");
        user.setEmail(email);
        user.setPhoneNumber("+919876543210");
        user.setHashedPassword(passwords.hashPassword("Demo@12345"));
        user.setActive(true);
        user.setVerified(true);
        user.setPreferredLanguage("en");
        users.save(user);
    }

    private void seedCatalog() throws Exception {
        try(InputStream in=getClass().getResourceAsStream("/data/business_catalog.json")){
            if(in==null)return;
            JsonNode root=mapper.readTree(in);
            Map<String,BusinessCategoryEntity> bySlug=new HashMap<>();
            for(JsonNode c:root.path("categories")){
                BusinessCategoryEntity e=categories.findBySlug(c.path("slug").asText()).orElseGet(BusinessCategoryEntity::new);
                e.setSlug(c.path("slug").asText());e.setName(c.path("name").asText());e.setDescription(c.path("description").asText());e.setActive(true);
                categories.save(e);bySlug.put(e.getSlug(),e);
            }
            for(JsonNode i:root.path("ideas")){
                BusinessIdeaEntity e=ideas.findBySlug(i.path("slug").asText()).orElseGet(BusinessIdeaEntity::new);
                e.setSlug(i.path("slug").asText());e.setName(i.path("name").asText());e.setCategory(bySlug.get(i.path("category").asText()));
                e.setDescription(i.path("description").asText());e.setTargetCustomer(i.path("target_customer").asText());
                e.setRequiredSkills(toStrings(i.path("required_skills")));e.setDifficultyLevel(i.path("difficulty_level").asText());
                e.setRuralSuitability(i.path("rural_suitability").asBoolean());e.setUrbanSuitability(i.path("urban_suitability").asBoolean());
                e.setMinimumInvestment(decimal(i.path("investment").get(0)));e.setMaximumInvestment(decimal(i.path("investment").get(1)));
                e.setEquipmentRequirements(toStrings(i.path("equipment")));e.setRawMaterialRequirements(toStrings(i.path("materials")));
                e.setExpectedMonthlyRevenueMin(decimal(i.path("revenue").get(0)));e.setExpectedMonthlyRevenueMax(decimal(i.path("revenue").get(1)));
                e.setExpectedMonthlyExpensesMin(decimal(i.path("expenses").get(0)));e.setExpectedMonthlyExpensesMax(decimal(i.path("expenses").get(1)));
                e.setExpectedMonthlyProfitMin(decimal(i.path("profit").get(0)));e.setExpectedMonthlyProfitMax(decimal(i.path("profit").get(1)));
                e.setRequiredSpaceSqm(decimal(i.path("space_sqm")));e.setWorkersMin(i.path("workers").get(0).asInt());e.setWorkersMax(i.path("workers").get(1).asInt());
                e.setRiskLevel(i.path("risk").asText());e.setScalability(i.path("scalability").asText());e.setSeasonalDependency(i.path("seasonal").asBoolean());e.setActive(true);
                ideas.save(e);
            }
        }
    }
    private void seedSchemes() throws Exception {
        try(InputStream in=getClass().getResourceAsStream("/data/government_schemes.json")){
            if(in==null)return;
            JsonNode root=mapper.readTree(in);
            for(JsonNode s:root.path("schemes")){
                GovernmentSchemeEntity e=schemes.findBySlug(s.path("slug").asText()).orElseGet(GovernmentSchemeEntity::new);
                if(e.getId()!=null)continue; // Reruns and manually reviewed rows must not reset maintained data.
                e.setSlug(s.path("slug").asText());e.setName(s.path("name").asText());e.setDescription(s.path("description").asText());
                e.setTargetBeneficiaries(s.path("target_beneficiaries").asText());e.setEligibilitySummary(s.path("eligibility_summary").asText());
                e.setFinancialAssistance(s.path("financial_assistance").asText());e.setBenefits(toStrings(s.path("benefits")));
                e.setRequiredDocuments(toStrings(s.path("required_documents")));e.setDocumentChecklistStatus(s.path("document_checklist_status").asText());
                e.setApplicationProcess(s.path("application_process").asText());e.setOfficialSourceUrl(s.path("official_source_url").asText());
                e.setVerificationStatus(s.path("verification_status").asText());e.setStatusNote(s.path("status_note").asText());
                e.setLastVerifiedAt(LocalDate.parse(s.path("last_verified_at").asText()));e.setBusinessTags(toStrings(s.path("business_tags")));
                e.setBeneficiaryTags(toStrings(s.path("beneficiary_tags")));e.setStates(toStrings(s.path("states")));
                JsonNode eligibilityRulesNode = s.get("eligibility_rules");
                e.setEligibilityRules(eligibilityRulesNode == null || eligibilityRulesNode.isNull() || !eligibilityRulesNode.isArray()
                        ? List.of()
                        : mapper.convertValue(eligibilityRulesNode, new TypeReference<List<Map<String,Object>>>(){}));
                e.setEligibilityRulesComplete(s.path("eligibility_rules_complete").asBoolean(false));e.setActive(true);
                schemes.save(e);
            }
        }
    }
    private List<String> toStrings(JsonNode n){List<String> v=new ArrayList<>();if(n!=null&&n.isArray())n.forEach(x->v.add(x.asText()));return v;}
    private BigDecimal decimal(JsonNode n){if(n==null||n.isMissingNode()||n.isNull())return BigDecimal.ZERO;return new BigDecimal(n.asText()).setScale(2,java.math.RoundingMode.HALF_UP);}
}
