package com.udyamsetu.service.nlp;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.udyamsetu.config.UdyamProperties;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class GeminiClient {
    private final UdyamProperties properties;
    private final ObjectMapper mapper;
    private final HttpClient http;

    public GeminiClient(UdyamProperties properties,ObjectMapper mapper){
        this.properties=properties;this.mapper=mapper;
        this.http=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    }
    public boolean isConfigured(){return properties.getGeminiApiKey()!=null&&!properties.getGeminiApiKey().isBlank();}
    public String generate(String prompt){
        if(!isConfigured()) throw new IllegalStateException("Gemini is not configured");
        try{
            Map<String,Object> body=Map.of("systemInstruction",Map.of("parts",java.util.List.of(Map.of("text","You are Udyam Setu. Respond only in the requested language and provide practical, non-guaranteed business guidance."))),
                    "contents",java.util.List.of(Map.of("role","user","parts",java.util.List.of(Map.of("text",prompt)))),
                    "generationConfig",Map.of("maxOutputTokens",properties.getAssistantMaxOutputTokens(),"thinkingConfig",Map.of("thinkingLevel",properties.getGeminiThinkingLevel().toUpperCase())));
            URI uri=URI.create("https://generativelanguage.googleapis.com/v1beta/models/"+properties.getGeminiModel()+":generateContent");
            HttpRequest request=HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds((long)properties.getGeminiTimeoutSeconds()))
                    .header("Content-Type","application/json").header("x-goog-api-key",properties.getGeminiApiKey())
                    .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body))).build();
            HttpResponse<String> response=http.send(request,HttpResponse.BodyHandlers.ofString());
            if(response.statusCode()!=200) throw new IllegalStateException("Gemini request failed with HTTP "+response.statusCode());
            JsonNode root=mapper.readTree(response.body());
            String text=root.path("candidates").path(0).path("content").path("parts").path(0).path("text").asText("");
            if(text.isBlank())throw new IllegalStateException("Gemini returned no usable text");
            return text.trim();
        }catch(Exception ex){
            if(ex instanceof IllegalStateException)throw (IllegalStateException)ex;
            throw new IllegalStateException("Gemini could not complete the request",ex);
        }
    }
}
