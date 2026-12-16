package com.udyamsetu.controller;

import com.udyamsetu.dto.business.BusinessDtos.*;
import com.udyamsetu.dto.business.BusinessDtos;
import com.udyamsetu.dto.business.FeasibilityRequest;
import com.udyamsetu.dto.business.RecommendationsRequest;
import com.udyamsetu.dto.common.ApiResponse;
import com.udyamsetu.entity.*;
import com.udyamsetu.repository.*;
import com.udyamsetu.security.UserPrincipal;
import com.udyamsetu.service.feasibility.BusinessScoringService;
import com.udyamsetu.web.exception.ApiException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class BusinessController {
    private final BusinessCategoryRepository categories;
    private final BusinessIdeaRepository ideas;
    private final MarketEvidenceRepository evidenceRepository;
    private final SavedBusinessRepository savedRepository;
    private final BusinessScoringService scoring;

    public BusinessController(BusinessCategoryRepository categories, BusinessIdeaRepository ideas,
            MarketEvidenceRepository evidenceRepository, SavedBusinessRepository savedRepository,
            BusinessScoringService scoring) {
        this.categories = categories; this.ideas = ideas; this.evidenceRepository = evidenceRepository;
        this.savedRepository = savedRepository; this.scoring = scoring;
    }

    @GetMapping("/business-categories")
    public ApiResponse<List<BusinessCategoryRead>> businessCategories() {
        return ApiResponse.ok(categories.findByActiveTrueOrderByNameAsc().stream().map(BusinessCategoryRead::from).toList());
    }

    @GetMapping("/businesses")
    public ApiResponse<BusinessIdeaPage> businesses(
            @RequestParam(required=false) String category,
            @RequestParam(name="min_investment", required=false) java.math.BigDecimal minInvestment,
            @RequestParam(name="max_investment", required=false) java.math.BigDecimal maxInvestment,
            @RequestParam(required=false) String search,
            @RequestParam(defaultValue="20") @Min(1) @Max(100) int limit,
            @RequestParam(defaultValue="0") @Min(0) int offset) {
        if (minInvestment != null && maxInvestment != null && minInvestment.compareTo(maxInvestment) > 0)
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "VALIDATION_ERROR", "min_investment cannot exceed max_investment", null, null);
        List<BusinessIdeaEntity> all = ideas.findByActiveTrueOrderBySlugAsc().stream()
                .filter(i -> category == null || i.getCategory().getSlug().equalsIgnoreCase(category))
                .filter(i -> minInvestment == null || i.getMaximumInvestment().compareTo(minInvestment) >= 0)
                .filter(i -> maxInvestment == null || i.getMinimumInvestment().compareTo(maxInvestment) <= 0)
                .filter(i -> search == null || (i.getName()+" "+i.getDescription()+" "+i.getSlug())
                        .toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT)))
                .toList();
        int to = Math.min(offset + limit, all.size());
        List<BusinessIdeaRead> items = offset < all.size()
                ? all.subList(offset, to).stream().map(BusinessIdeaRead::from).toList() : List.of();
        return ApiResponse.ok(new BusinessIdeaPage(items, all.size(), limit, offset));
    }

    @GetMapping("/businesses/{businessId}")
    public ApiResponse<BusinessIdeaRead> businessDetail(@PathVariable UUID businessId) {
        BusinessIdeaEntity idea = ideas.findByIdAndActiveTrue(businessId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "HTTP_ERROR", "Business idea not found", null, null));
        return ApiResponse.ok(BusinessIdeaRead.from(idea));
    }

    @PostMapping("/businesses/feasibility")
    public ApiResponse<FeasibilityResult> feasibility(@Valid @RequestBody FeasibilityRequest request) {
        BusinessIdeaEntity idea = ideas.findByIdAndActiveTrue(request.businessIdeaId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "HTTP_ERROR", "Business idea not found", null, null));
        List<MarketEvidenceRead> evidence = request.state() == null ? List.of()
                : marketEvidenceRecords(request.state(), request.district(), request.village(), idea.getCategory().getSlug(), 100);
        var details = scoring.feasibilityAnalysis(idea, request);
        boolean available = !evidence.isEmpty();
        return ApiResponse.ok(new FeasibilityResult(BusinessIdeaRead.from(idea), details.feasibilityScore(),
                details.feasibilityCategory(), details.scoreBreakdown(), details.strengths(), details.risks(),
                details.missingRequirements(), details.recommendationExplanation(), details.evidenceAssumptions(),
                available ? "available" : "unavailable",
                available ? "Source-attributed observations are attached below; they are context, not proof of future demand."
                        : "No source-attributed local market observations match this location and category. Local demand and competition were not verified.",
                evidence, BusinessDtos.ESTIMATE_NOTICE));
    }

    @PostMapping("/businesses/recommendations")
    public ApiResponse<RecommendationsResult> recommendations(@Valid @RequestBody RecommendationsRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        if (principal == null) throw new ApiException(HttpStatus.UNAUTHORIZED, "HTTP_ERROR", "Authentication is required", null, null);
        List<BusinessRecommendation> items = ideas.findByActiveTrueOrderBySlugAsc().stream()
                .map(idea -> new AbstractMap.SimpleEntry<>(idea, scoring.recommendationDetails(idea, request)))
                .sorted(Comparator.<AbstractMap.SimpleEntry<BusinessIdeaEntity, BusinessScoringService.RecommendationDetails>>comparingInt(
                        e -> -e.getValue().recommendationScore()).thenComparing(e -> e.getKey().getSlug()))
                .limit(request.resolvedLimit())
                .map(e -> {
                    BusinessIdeaEntity idea = e.getKey();
                    var d = e.getValue();
                    List<MarketEvidenceRead> evidence = request.state() == null ? List.of()
                            : marketEvidenceRecords(request.state(), request.district(), request.village(), idea.getCategory().getSlug(), 100);
                    boolean available = !evidence.isEmpty();
                    return new BusinessRecommendation(BusinessIdeaRead.from(idea), d.recommendationScore(),
                            d.scoreBreakdown(), d.suitabilityExplanation(), d.advantages(), d.disadvantages(),
                            d.requiredSkills(), d.missingRequirements(), d.evidenceAssumptions(),
                            available ? "available" : "unavailable",
                            available ? "Source-attributed observations are attached in the market evidence endpoint; they are context, not a demand prediction."
                                    : "No source-attributed local market observations match this location and category. Local demand and competition were not verified.",
                            evidence);
                }).toList();
        return ApiResponse.ok(new RecommendationsResult(
                "Deterministic, explainable rule-based score; not an AI prediction",
                BusinessScoringService.RECOMMENDATION_WEIGHTS, items, BusinessDtos.ESTIMATE_NOTICE));
    }

    @GetMapping("/market-evidence")
    public ApiResponse<MarketEvidenceList> marketEvidence(@RequestParam String state,
            @RequestParam(required=false) String district, @RequestParam(required=false) String village,
            @RequestParam(required=false) String category,
            @RequestParam(defaultValue="100") @Min(1) @Max(100) int limit) {
        if (state.length() < 2) throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "VALIDATION_ERROR", "Request validation failed", null, null);
        List<MarketEvidenceRead> records = marketEvidenceRecords(state, district, village, category, limit);
        return ApiResponse.ok(new MarketEvidenceList(records.isEmpty() ? "unavailable" : "available", records,
                records.isEmpty() ? "No local market evidence has been collected for the requested coverage. No estimate or synthetic result was substituted."
                        : "Records include their source, geographic coverage, dates, and verification state."));
    }

    private List<MarketEvidenceRead> marketEvidenceRecords(String state, String district, String village, String category, int limit) {
        return evidenceRepository.findAll().stream()
                .filter(e -> e.getState().equalsIgnoreCase(state))
                .filter(e -> district == null || district.equalsIgnoreCase(e.getDistrict()))
                .filter(e -> village == null || village.equalsIgnoreCase(e.getVillage()))
                .filter(e -> category == null || category.equalsIgnoreCase(e.getCategorySlug()))
                .limit(limit).map(MarketEvidenceRead::from).toList();
    }

    @PostMapping("/businesses/saved")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public ApiResponse<SavedBusinessRead> saveBusiness(@Valid @RequestBody SaveBusinessRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        if (principal == null) throw new ApiException(HttpStatus.UNAUTHORIZED, "HTTP_ERROR", "Authentication is required", null, null);
        BusinessIdeaEntity idea = ideas.findByIdAndActiveTrue(request.businessId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "HTTP_ERROR", "Business idea not found", null, null));
        try {
            SavedBusinessEntity saved = new SavedBusinessEntity();
            saved.setId(new SavedBusinessId(principal.user().getId(), idea.getId()));
            saved.setUser(principal.user());
            saved.setBusinessIdea(idea);
            saved.setCreatedAt(java.time.Instant.now());
            savedRepository.save(saved);
            savedRepository.flush();
            return ApiResponse.ok(new SavedBusinessRead(saved.getCreatedAt(), BusinessIdeaRead.from(idea)));
        } catch (DataIntegrityViolationException ex) {
            throw new ApiException(HttpStatus.CONFLICT, "HTTP_ERROR", "Business idea is already saved", null, null);
        }
    }

    @GetMapping("/businesses/saved")
    public ApiResponse<SavedBusinessList> savedBusinesses(@AuthenticationPrincipal UserPrincipal principal) {
        if (principal == null) throw new ApiException(HttpStatus.UNAUTHORIZED, "HTTP_ERROR", "Authentication is required", null, null);
        List<SavedBusinessRead> items = savedRepository.findByUserIdOrdered(principal.user().getId()).stream()
                .map(s -> new SavedBusinessRead(s.getCreatedAt(), BusinessIdeaRead.from(s.getBusinessIdea()))).toList();
        return ApiResponse.ok(new SavedBusinessList(items));
    }

    @DeleteMapping("/businesses/saved/{businessId}")
    @Transactional
    public ApiResponse<Map<String, String>> removeSaved(@PathVariable UUID businessId,
            @AuthenticationPrincipal UserPrincipal principal) {
        if (principal == null) throw new ApiException(HttpStatus.UNAUTHORIZED, "HTTP_ERROR", "Authentication is required", null, null);
        SavedBusinessId id = new SavedBusinessId(principal.user().getId(), businessId);
        SavedBusinessEntity saved = savedRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "HTTP_ERROR", "Saved business idea not found", null, null));
        savedRepository.delete(saved);
        return ApiResponse.ok(Map.of("message", "Saved business idea removed"));
    }
}
