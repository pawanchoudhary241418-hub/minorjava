package com.udyamsetu.controller;

import com.udyamsetu.dto.common.ApiResponse;
import com.udyamsetu.dto.scheme.SchemeDtos;
import com.udyamsetu.entity.GovernmentSchemeEntity;
import com.udyamsetu.repository.BusinessIdeaRepository;
import com.udyamsetu.repository.GovernmentSchemeRepository;
import com.udyamsetu.service.scheme.SchemeService;
import com.udyamsetu.web.exception.ApiException;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/schemes")
public class SchemeController {
    private final GovernmentSchemeRepository schemes;
    private final SchemeService service;
    private final BusinessIdeaRepository ideas;

    public SchemeController(GovernmentSchemeRepository schemes, SchemeService service, BusinessIdeaRepository ideas) {
        this.schemes=schemes; this.service=service; this.ideas=ideas;
    }

    @GetMapping
    public ApiResponse<SchemeDtos.SchemeList> listSchemes(@RequestParam(defaultValue="50") int limit,
            @RequestParam(defaultValue="0") int offset) {
        limit=Math.min(100,Math.max(1,limit)); offset=Math.max(0,offset);
        List<GovernmentSchemeEntity> all=schemes.findByActiveTrueOrderByNameAsc();
        int to=Math.min(offset+limit,all.size());
        List<SchemeDtos.SchemeRead> items=offset<all.size()?all.subList(offset,to).stream().map(SchemeDtos.SchemeRead::from).toList():List.of();
        return ApiResponse.ok(new SchemeDtos.SchemeList(items,all.size()));
    }

    @PostMapping("/recommend")
    public ApiResponse<SchemeDtos.RecommendationList> recommend(@Valid @RequestBody SchemeDtos.RecommendationRequest request) {
        if (request.businessIdeaId()!=null && ideas.findByIdAndActiveTrue(request.businessIdeaId()).isEmpty())
            throw new ApiException(HttpStatus.NOT_FOUND,"HTTP_ERROR","Business idea not found",null,null);
        List<SchemeDtos.Recommendation> items=service.recommend(request);
        return ApiResponse.ok(new SchemeDtos.RecommendationList(items,
                "This is an advisory relevance filter, not a government eligibility decision or loan approval."));
    }

    @GetMapping("/{schemeId}")
    public ApiResponse<SchemeDtos.SchemeRead> detail(@PathVariable String schemeId) {
        GovernmentSchemeEntity scheme=null;
        try { scheme=schemes.findByIdAndActiveTrue(UUID.fromString(schemeId)).orElse(null); }
        catch (IllegalArgumentException ignored) {}
        if(scheme==null) scheme=schemes.findBySlugAndActiveTrue(schemeId).orElse(null);
        if(scheme==null) throw new ApiException(HttpStatus.NOT_FOUND,"HTTP_ERROR","Government scheme not found",null,null);
        return ApiResponse.ok(SchemeDtos.SchemeRead.from(scheme));
    }
}
