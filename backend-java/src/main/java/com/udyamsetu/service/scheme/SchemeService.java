package com.udyamsetu.service.scheme;

import com.udyamsetu.dto.scheme.SchemeDtos.*;
import com.udyamsetu.entity.BusinessIdeaEntity;
import com.udyamsetu.entity.GovernmentSchemeEntity;
import com.udyamsetu.repository.BusinessIdeaRepository;
import com.udyamsetu.repository.GovernmentSchemeRepository;
import java.math.BigDecimal;
import java.net.URI;
import java.time.LocalDate;
import java.util.*;
import org.springframework.stereotype.Service;

@Service
public class SchemeService {
    private final GovernmentSchemeRepository schemes;
    private final BusinessIdeaRepository ideas;

    public SchemeService(GovernmentSchemeRepository schemes, BusinessIdeaRepository ideas) {
        this.schemes = schemes; this.ideas = ideas;
    }

    public List<Recommendation> recommend(RecommendationRequest r) {
        BusinessIdeaEntity idea = r.businessIdeaId() == null ? null :
                ideas.findByIdAndActiveTrue(r.businessIdeaId()).orElse(null);
        List<Recommendation> output = new ArrayList<>();
        for (GovernmentSchemeEntity scheme : schemes.findByActiveTrueOrderByNameAsc()) {
            Set<String> terms = businessTerms(r, idea);
            boolean businessMatch = scheme.getBusinessTags().stream().anyMatch(tag ->
                    terms.contains(tag) || String.join(" ", terms).contains(tag.replace("_"," ")));
            boolean beneficiaryMatch = r.beneficiaryProfile() != null &&
                    scheme.getBeneficiaryTags().stream().anyMatch(r.beneficiaryProfile()::contains);
            boolean locationMatch = "rural".equals(r.environment()) &&
                    scheme.getBeneficiaryTags().contains("rural_poor_household");
            if (!businessMatch && !beneficiaryMatch && !locationMatch) continue;
            int score = (businessMatch ? 45 : 0) + (beneficiaryMatch ? 40 : 0) + (locationMatch ? 15 : 0);
            List<String> reasons = new ArrayList<>();
            if (businessMatch) reasons.add("The stated business idea or category is related to this scheme's published focus areas.");
            if (beneficiaryMatch) reasons.add("A supplied beneficiary profile appears in the scheme's target-group summary.");
            if (locationMatch) reasons.add("The rural location is consistent with the mission's rural livelihood focus.");
            List<String> checks = new ArrayList<>();
            if (!"verified".equals(scheme.getVerificationStatus())) checks.add(scheme.getStatusNote());
            checks.add("Confirm current scheme availability, detailed eligibility, documents, and application steps with the official source.");
            checks.add("A bank, ministry, or implementing agency makes the actual eligibility and funding decision.");
            if (r.projectCost() != null) checks.add("Project cost alone does not establish an eligible loan amount or approval.");
            if (r.state() != null) checks.add("Verify state-specific implementation details for " + r.state() + " with the local implementing agency.");
            var eligibility = eligibility(scheme, r);
            output.add(new Recommendation(SchemeRead.from(scheme), score, String.join(" ", reasons), checks,
                    false, eligibility.status, eligibility.checks,
                    "This rules-based check is informational and is not a government eligibility or approval decision."));
        }
        output.sort(Comparator.<Recommendation>comparingInt(x -> -x.relevanceScore()).thenComparing(x -> x.scheme().name()));
        return output;
    }

    private Set<String> businessTerms(RecommendationRequest r, BusinessIdeaEntity idea) {
        Set<String> terms = new HashSet<>();
        String raw = String.join(" ", r.businessCategory()==null?"":r.businessCategory(),
                idea==null?"":idea.getName(), idea==null?"":idea.getCategory().getSlug(),
                idea==null?"":idea.getCategory().getName()).toLowerCase(Locale.ROOT).replace("-","_").replace("/"," ");
        for (String p : raw.replace(","," ").split("\\s+")) if (p.length()>2) terms.add(p);
        if (raw.contains("food") || raw.contains("processing")) terms.add("food_processing");
        if (raw.contains("agriculture") || raw.contains("agri") || raw.contains("farming")) terms.add("agriculture_allied");
        if (raw.contains("retail") || raw.contains("grocery") || raw.contains("kirana")) terms.addAll(List.of("retail","trading"));
        if (idea != null) idea.getRequiredSkills().forEach(s -> terms.add(s.toLowerCase(Locale.ROOT).replace(" ","_")));
        return terms;
    }

    private record EligibilityResult(String status, List<EligibilityCheck> checks) {}
    private EligibilityResult eligibility(GovernmentSchemeEntity scheme, RecommendationRequest r) {
        List<EligibilityCheck> checks = new ArrayList<>();
        Map<String,Object> context = new LinkedHashMap<>();
        context.put("state",r.state()); context.put("annual_income",r.annualIncome());
        context.put("applicant_age",r.applicantAge()); context.put("business_category",r.businessCategory());
        context.put("business_sector",r.businessSector()); context.put("project_cost",r.projectCost());
        context.put("loan_amount",r.loanAmount()); context.put("beneficiary_profile",r.beneficiaryProfile());
        context.put("is_greenfield",r.isGreenfield()); context.put("provided_documents",r.providedDocuments());
        for (Map<String,Object> rule : scheme.getEligibilityRules()) {
            String field = String.valueOf(rule.getOrDefault("field","eligibility_rule"));
            EligibilityCheck unknown = new EligibilityCheck(field,"UNKNOWN",
                    "This condition has no valid same-scheme official source and verification date; it was not evaluated.",null,null);
            String source = rule.get("source_url") instanceof String s ? s : null;
            LocalDate verifiedAt = null;
            try {
                if (source != null) {
                    URI uri = URI.create(source);
                    URI schemeUri = URI.create(scheme.getOfficialSourceUrl());
                    if (uri.getScheme()!=null && uri.getScheme().equals("https") &&
                            Objects.equals(uri.getHost(),schemeUri.getHost()) &&
                            rule.get("verified_at") instanceof String date)
                        verifiedAt = LocalDate.parse(date);
                }
            } catch (Exception ignored) {}
            Object actual = context.get(field);
            if (source == null || verifiedAt == null || verifiedAt.isAfter(LocalDate.now()) ||
                    actual == null || (actual instanceof Collection<?> c && c.isEmpty())) {
                if (source != null && verifiedAt != null && (actual == null || (actual instanceof Collection<?> c && c.isEmpty())))
                    unknown = new EligibilityCheck(field,"UNKNOWN","Provide "+field.replace('_',' ')+" to evaluate this source-backed condition.",source,verifiedAt);
                checks.add(unknown);
                continue;
            }
            try {
                boolean passed = compare(actual, String.valueOf(rule.get("op")), rule.get("value"));
                checks.add(new EligibilityCheck(field,passed?"PASS":"FAIL",
                        String.valueOf(rule.getOrDefault("source_note","Source-backed "+field.replace('_',' ')+" condition.")),
                        source,verifiedAt));
            } catch (Exception ex) {
                checks.add(new EligibilityCheck(field,"UNKNOWN","This condition could not be evaluated from the supplied information.",source,verifiedAt));
            }
        }
        if (!scheme.isEligibilityRulesComplete()) checks.add(new EligibilityCheck("rules_completeness","UNKNOWN",
                "The complete official criteria and document checklist are not structured and verified.",null,null));
        String status = checks.stream().anyMatch(c -> "FAIL".equals(c.status())) ? "FAIL" :
                checks.stream().anyMatch(c -> "UNKNOWN".equals(c.status())) ? "UNKNOWN" : "PASS";
        if (checks.isEmpty()) status="UNKNOWN";
        return new EligibilityResult(status,checks);
    }
    private boolean compare(Object actual, String op, Object expected) {
        if (Set.of("gt","gte","lt","lte").contains(op)) {
            BigDecimal a=new BigDecimal(actual.toString()), e=new BigDecimal(expected.toString());
            return switch(op) { case "gt"->a.compareTo(e)>0; case "gte"->a.compareTo(e)>=0;
                    case "lt"->a.compareTo(e)<0; default->a.compareTo(e)<=0; };
        }
        if ("eq".equals(op)) return actual.toString().equalsIgnoreCase(String.valueOf(expected));
        if ("in".equals(op)) {
            String value=actual.toString().toLowerCase(Locale.ROOT);
            return ((Collection<?>)expected).stream().anyMatch(v->v.toString().equalsIgnoreCase(value));
        }
        if ("any_of".equals(op)) {
            Set<String> a=new HashSet<>(); if(actual instanceof Collection<?> c)c.forEach(v->a.add(v.toString().toLowerCase(Locale.ROOT)));
            Set<String> e=new HashSet<>(); if(expected instanceof Collection<?> c)c.forEach(v->e.add(v.toString().toLowerCase(Locale.ROOT)));
            a.retainAll(e); return !a.isEmpty();
        }
        throw new IllegalArgumentException("Unsupported eligibility operator");
    }
}
