package com.udyamsetu.service.feasibility;

import com.udyamsetu.dto.business.BusinessDtos;
import com.udyamsetu.entity.BusinessIdeaEntity;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class BusinessScoringService {

    public static final Map<String, Integer> RECOMMENDATION_WEIGHTS = Map.of(
            "budget_match", 30,
            "location_suitability", 20,
            "skill_match", 15,
            "space_match", 15,
            "risk_compatibility", 10,
            "interest_match", 10
    );

    public record ScoreResult(int total, Map<String, Integer> breakdown) {}

    public record RecommendationDetails(
            int recommendationScore,
            Map<String, Integer> scoreBreakdown,
            String suitabilityExplanation,
            List<String> advantages,
            List<String> disadvantages,
            List<String> requiredSkills,
            List<String> missingRequirements,
            List<String> evidenceAssumptions
    ) {}

    public record FeasibilityDetails(
            int feasibilityScore,
            String feasibilityCategory,
            Map<String, Integer> scoreBreakdown,
            List<String> strengths,
            List<String> risks,
            List<String> missingRequirements,
            String recommendationExplanation,
            List<String> evidenceAssumptions
    ) {}

    private int budgetPoints(BigDecimal budget, BigDecimal min, BigDecimal max, int weight) {
        if (budget.compareTo(max) >= 0) return weight;
        if (budget.compareTo(min) >= 0) return Math.max(1, (int) Math.floor(weight * 0.8));
        if (min.compareTo(BigDecimal.ZERO) <= 0) return weight;
        double ratio = budget.divide(min, 12, RoundingMode.HALF_UP).doubleValue();
        return Math.min(weight, (int) Math.floor(weight * ratio));
    }

    private int locationPoints(BusinessIdeaEntity idea, String environment, int weight) {
        if ("rural".equals(environment)) {
            return idea.isRuralSuitability() ? weight : 0;
        }
        if ("urban".equals(environment)) {
            return idea.isUrbanSuitability() ? weight : 0;
        }
        if (idea.isRuralSuitability() && idea.isUrbanSuitability()) {
            return weight;
        }
        return (idea.isRuralSuitability() || idea.isUrbanSuitability()) ? (int) Math.floor(weight * 0.7) : 0;
    }

    private int skillPoints(BusinessIdeaEntity idea, List<String> skills, int weight) {
        List<String> required = idea.getRequiredSkills() == null ? List.of() : idea.getRequiredSkills();
        if (required.isEmpty()) return weight;
        if (skills.isEmpty()) return (int) Math.floor(weight / 2.0);
        long matches = required.stream()
                .map(s -> s.toLowerCase(Locale.ROOT))
                .filter(req -> skills.stream().anyMatch(s -> req.contains(s) || s.contains(req)))
                .count();
        return (int) Math.floor((weight * matches) / (double) required.size());
    }

    private int spacePoints(BusinessIdeaEntity idea, BigDecimal available, int weight) {
        BigDecimal required = idea.getRequiredSpaceSqm() == null ? BigDecimal.ZERO : idea.getRequiredSpaceSqm();
        if (required.compareTo(BigDecimal.ZERO) <= 0) return weight;
        if (available == null) return (int) Math.floor(weight / 2.0);
        double ratio = available.divide(required, 12, RoundingMode.HALF_UP).doubleValue();
        return Math.min(weight, (int) Math.floor(weight * ratio));
    }

    private int riskPoints(BusinessIdeaEntity idea, String tolerance, int weight) {
        int riskRank = rankLevel(idea.getRiskLevel());
        int toleranceRank = rankLevel(tolerance);
        return riskRank <= toleranceRank ? weight : (int) Math.floor(weight / 2.0);
    }

    private int interestPoints(BusinessIdeaEntity idea, List<String> interests, int weight) {
        if (interests.isEmpty()) return (int) Math.floor(weight / 2.0);
        String haystack = String.join(" ",
                idea.getName(),
                idea.getSlug(),
                idea.getCategory().getName(),
                idea.getCategory().getSlug(),
                idea.getDescription()
        ).toLowerCase(Locale.ROOT);
        boolean matched = interests.stream().anyMatch(i -> haystack.contains(i) || i.contains(haystack));
        return matched ? weight : 0;
    }

    private int rankLevel(String level) {
        return switch (level) {
            case "low" -> 1;
            case "medium" -> 2;
            case "high" -> 3;
            default -> 2;
        };
    }

    public ScoreResult recommendationScore(BusinessIdeaEntity idea, BusinessDtos.AssessmentInput request) {
        Map<String, Integer> parts = new LinkedHashMap<>();
        parts.put("budget_match", budgetPoints(request.investmentBudget(), idea.getMinimumInvestment(), idea.getMaximumInvestment(), 30));
        parts.put("location_suitability", locationPoints(idea, request.environment(), 20));
        parts.put("skill_match", skillPoints(idea, request.skills(), 15));
        parts.put("space_match", spacePoints(idea, request.availableSpaceSqm(), 15));
        parts.put("risk_compatibility", riskPoints(idea, request.riskTolerance(), 10));
        parts.put("interest_match", interestPoints(idea, request.interests(), 10));
        int total = parts.values().stream().mapToInt(Integer::intValue).sum();
        return new ScoreResult(total, parts);
    }

    public List<String> missingRequirements(BusinessIdeaEntity idea, BusinessDtos.AssessmentInput request) {
        List<String> missing = new ArrayList<>();
        if (request.investmentBudget().compareTo(idea.getMinimumInvestment()) < 0) {
            BigDecimal gap = idea.getMinimumInvestment().subtract(request.investmentBudget());
            missing.add("Additional estimated investment of INR " + formatWholeInr(gap) + " to reach the catalog minimum");
        }
        List<String> required = idea.getRequiredSkills() == null ? List.of() : idea.getRequiredSkills();
        List<String> unmatched = required.stream()
                .filter(skill -> {
                    String lower = skill.toLowerCase(Locale.ROOT);
                    return request.skills().stream().noneMatch(p -> lower.contains(p) || p.contains(lower));
                })
                .toList();
        if (!unmatched.isEmpty()) {
            missing.add("Skills to develop or source: " + String.join(", ", unmatched));
        }
        BigDecimal requiredSpace = idea.getRequiredSpaceSqm() == null ? BigDecimal.ZERO : idea.getRequiredSpaceSqm();
        if (requiredSpace.compareTo(BigDecimal.ZERO) > 0 && request.availableSpaceSqm() == null) {
            missing.add("Confirm access to about " + formatCompact(requiredSpace) + " square metres of space");
        } else if (requiredSpace.compareTo(BigDecimal.ZERO) > 0
                && request.availableSpaceSqm() != null
                && request.availableSpaceSqm().compareTo(requiredSpace) < 0) {
            BigDecimal extra = requiredSpace.subtract(request.availableSpaceSqm());
            missing.add("About " + formatCompact(extra) + " additional square metres of space");
        }
        boolean suitable = switch (request.environment()) {
            case "rural" -> idea.isRuralSuitability();
            case "urban" -> idea.isUrbanSuitability();
            default -> idea.isRuralSuitability() || idea.isUrbanSuitability();
        };
        if (!suitable) {
            missing.add("Catalog suitability for " + request.environment().replace('_', ' ') + " locations");
        }
        return missing;
    }

    public RecommendationDetails recommendationDetails(BusinessIdeaEntity idea, BusinessDtos.AssessmentInput request) {
        ScoreResult scoreResult = recommendationScore(idea, request);
        Map<String, Integer> breakdown = scoreResult.breakdown();
        List<String> missing = missingRequirements(idea, request);

        List<String> advantages = new ArrayList<>();
        if (breakdown.get("budget_match") >= 24) {
            advantages.add("Estimated investment range fits the stated budget");
        }
        if (breakdown.get("location_suitability") >= 14) {
            advantages.add("Catalog marks this idea suitable for " + request.environment().replace('_', ' ') + " settings");
        }
        if (breakdown.get("skill_match") >= 10) {
            advantages.add("Several required skills match the skills provided");
        }
        if (idea.getExpectedMonthlyProfitMin().compareTo(BigDecimal.ZERO) > 0) {
            advantages.add("Catalog includes a positive estimated monthly profit range");
        }

        List<String> disadvantages = new ArrayList<>();
        if ("high".equals(idea.getRiskLevel())) {
            disadvantages.add("Catalog risk level is high");
        } else if ("medium".equals(idea.getRiskLevel())) {
            disadvantages.add("Catalog risk level is medium");
        }
        if (idea.isSeasonalDependency()) {
            disadvantages.add("Demand or production may vary by season");
        }
        disadvantages.addAll(missing);

        String explanation = String.format(
                "Rule-based suitability score %d/100: budget %d/30, location %d/20, skills %d/15, space %d/15, risk %d/10, interests %d/10. This is a deterministic comparison, not an AI prediction. Local demand, population, competitor counts, and current local prices are not scoring inputs.",
                scoreResult.total(),
                breakdown.get("budget_match"),
                breakdown.get("location_suitability"),
                breakdown.get("skill_match"),
                breakdown.get("space_match"),
                breakdown.get("risk_compatibility"),
                breakdown.get("interest_match")
        );

        return new RecommendationDetails(
                scoreResult.total(),
                breakdown,
                explanation,
                advantages,
                disadvantages,
                idea.getRequiredSkills() == null ? List.of() : List.copyOf(idea.getRequiredSkills()),
                missing,
                List.of(
                        "Score inputs are the stated budget, environment, skills, space, risk tolerance, and interests.",
                        "Catalog financial ranges are indicative; their source geography and calculation method are not recorded.",
                        "No local population, demand, competitor, or price evidence is included in this score."
                )
        );
    }

    public FeasibilityDetails feasibilityAnalysis(BusinessIdeaEntity idea, BusinessDtos.AssessmentInput request) {
        ScoreResult rec = recommendationScore(idea, request);
        Map<String, Integer> recParts = rec.breakdown();
        Map<String, Integer> breakdown = new LinkedHashMap<>();
        breakdown.put("budget_match", (int) Math.floor((recParts.get("budget_match") * 25.0) / 30.0));
        breakdown.put("location_suitability", (int) Math.floor((recParts.get("location_suitability") * 15.0) / 20.0));
        breakdown.put("skill_match", recParts.get("skill_match"));
        breakdown.put("space_match", recParts.get("space_match"));
        breakdown.put("risk_compatibility", recParts.get("risk_compatibility"));
        breakdown.put("interest_match", recParts.get("interest_match"));
        int economics = idea.getExpectedMonthlyProfitMin().compareTo(BigDecimal.ZERO) > 0
                ? 10
                : (idea.getExpectedMonthlyProfitMax().compareTo(BigDecimal.ZERO) > 0 ? 5 : 0);
        breakdown.put("estimated_economics", economics);

        int score = Math.min(100, breakdown.values().stream().mapToInt(Integer::intValue).sum());
        String category;
        if (score >= 80) category = "Highly Suitable";
        else if (score >= 65) category = "Suitable";
        else if (score >= 45) category = "Potentially Suitable";
        else category = "Not Recommended";

        List<String> missing = missingRequirements(idea, request);
        List<String> strengths = new ArrayList<>();
        strengths.add("Investment budget earns " + breakdown.get("budget_match") + "/25 points");
        strengths.add("Location suitability earns " + breakdown.get("location_suitability") + "/15 points");
        if (breakdown.get("skill_match") >= 10) {
            strengths.add("Provided skills match some or all listed requirements");
        }
        if (economics > 0) {
            strengths.add("Catalog estimates a positive monthly profit range");
        }

        List<String> risks = new ArrayList<>();
        risks.add("Catalog risk level: " + idea.getRiskLevel());
        if (idea.isSeasonalDependency()) {
            risks.add("Seasonal production or demand may affect cash flow");
        }
        risks.addAll(missing);

        String explanation = String.format(
                "Score %d/100 uses budget (25), location (15), skills (15), space (15), risk (10), interests (10), and catalog estimated economics (10). The estimated monthly revenue range is INR %s–%s; expenses are INR %s–%s. These are catalog estimates, not guaranteed outcomes.",
                score,
                formatWholeInr(idea.getExpectedMonthlyRevenueMin()),
                formatWholeInr(idea.getExpectedMonthlyRevenueMax()),
                formatWholeInr(idea.getExpectedMonthlyExpensesMin()),
                formatWholeInr(idea.getExpectedMonthlyExpensesMax())
        );

        return new FeasibilityDetails(
                score,
                category,
                breakdown,
                strengths,
                risks,
                missing,
                explanation,
                List.of(
                        "Feasibility score combines user inputs with catalog suitability and catalog financial ranges.",
                        "Catalog financial ranges are indicative; their source geography and calculation method are not recorded.",
                        "No local population, demand, competitor, or price evidence is included in this assessment."
                )
        );
    }

    private String formatWholeInr(BigDecimal val) {
        NumberFormat nf = NumberFormat.getNumberInstance(Locale.US);
        nf.setMaximumFractionDigits(0);
        return nf.format(val.setScale(0, RoundingMode.HALF_UP));
    }

    private String formatCompact(BigDecimal val) {
        return val.stripTrailingZeros().toPlainString();
    }
}
