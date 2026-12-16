package com.udyamsetu.controller;

import com.udyamsetu.dto.assistant.AssistantDtos.*;
import com.udyamsetu.dto.common.ApiResponse;
import com.udyamsetu.repository.GovernmentSchemeRepository;
import com.udyamsetu.security.UserPrincipal;
import com.udyamsetu.service.nlp.GeminiClient;
import com.udyamsetu.web.exception.ApiException;
import jakarta.validation.Valid;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/assistant")
public class AssistantController {
    private final GeminiClient gemini;
    private final GovernmentSchemeRepository schemes;
    public AssistantController(GeminiClient gemini,GovernmentSchemeRepository schemes){this.gemini=gemini;this.schemes=schemes;}

    @PostMapping("/chat")
    public ApiResponse<Reply> chat(@Valid @RequestBody ChatRequest r,@AuthenticationPrincipal UserPrincipal p){
        if(p==null)throw new ApiException(HttpStatus.UNAUTHORIZED,"HTTP_ERROR","Authentication is required",null,null);
        if(!gemini.isConfigured())throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,"HTTP_ERROR","AI assistant is not configured",null,null);
        if((r.calculationType()==null)!=(r.calculationInputs()==null))
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,"VALIDATION_ERROR","calculation_type and calculation_inputs must be supplied together",null,null);
        String language=r.language()==null?p.user().getPreferredLanguage():r.language();
        String schemeContext=schemes.findByActiveTrueOrderByNameAsc().stream().limit(20).map(s ->
                s.getName()+" ["+s.getVerificationStatus()+"]: "+s.getEligibilitySummary()+" Source: "+s.getOfficialSourceUrl())
                .collect(Collectors.joining("\n"));
        String prompt="Respond in language "+language+". Scheme context:\\n"+schemeContext+"\\nCalculation context: "+
                (r.calculationInputs()==null?"none":r.calculationInputs())+"\\nUser message: "+r.message();
        try{
            String answer=gemini.generate(prompt);
            return ApiResponse.ok(new Reply(answer,language,r.calculationInputs()==null?null:Map.of(
                    "calculator",r.calculationType(),"inputs",r.calculationInputs(),"currency","INR")));
        }catch(IllegalStateException ex){
            throw new ApiException(HttpStatus.BAD_GATEWAY,"HTTP_ERROR","Assistant could not complete this request",null,null);
        }
    }
}
