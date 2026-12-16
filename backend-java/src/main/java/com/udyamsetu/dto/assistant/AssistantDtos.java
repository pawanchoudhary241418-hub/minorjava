package com.udyamsetu.dto.assistant;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Map;

public final class AssistantDtos {
    private AssistantDtos(){}
    public record ChatRequest(@Size(min=1,max=4000) String message,
            @Pattern(regexp="en|hi|ur|mr") String language,
            @JsonProperty("calculation_type") @Pattern(regexp="investment|profit|emi|break-even") String calculationType,
            @JsonProperty("calculation_inputs") Map<String,Object> calculationInputs) {}
    public record Reply(String answer,String language,Object calculation) {}
}
