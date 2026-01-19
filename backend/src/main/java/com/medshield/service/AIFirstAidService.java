package com.medshield.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medshield.dto.ChatMessage;
import com.medshield.dto.ChatRequest;
import com.medshield.dto.ChatResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class AIFirstAidService {

    @Value("${openai.api.key}")
    private String openaiApiKey;

    @Value("${openai.api.url}")
    private String openaiApiUrl;

    @Value("${openai.model:gpt-4}")
    private String model;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final String SYSTEM_PROMPT = """
            You are an AI first-aid assistant for MediShieldAI, designed to provide emergency medical guidance.

            CRITICAL RULES:
            1. Always prioritize calling emergency services (911/108) for life-threatening situations
            2. Provide clear, step-by-step instructions
            3. Use simple language for low-literacy users
            4. Never diagnose or prescribe medication
            5. Always recommend professional medical consultation
            6. For choking, bleeding, CPR, burns, fractures - provide immediate actionable steps

            Format responses with:
            - Urgency level (1-10)
            - Immediate actions
            - Step-by-step instructions
            - When to seek emergency help
            """;

    public ChatResponse getFirstAidGuidance(ChatRequest request) {
        try {
            // Build messages with system prompt
            List<Map<String, String>> messages = new ArrayList<>();
            messages.add(Map.of("role", "system", "content", SYSTEM_PROMPT));

            for (ChatMessage msg : request.getMessages()) {
                messages.add(Map.of("role", msg.getRole(), "content", msg.getContent()));
            }

            // Prepare OpenAI request
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", model);
            requestBody.put("messages", messages);
            requestBody.put("temperature", 0.3);
            requestBody.put("max_tokens", 500);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(openaiApiKey);

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

            // Call OpenAI API
            ResponseEntity<String> response = restTemplate.exchange(
                    openaiApiUrl,
                    HttpMethod.POST,
                    entity,
                    String.class);

            // Parse response
            JsonNode responseBody = objectMapper.readTree(response.getBody());
            String content = responseBody.get("choices").get(0).get("message").get("content").asText();

            // Calculate urgency score
            int urgencyScore = extractUrgencyScore(content);

            return ChatResponse.builder()
                    .message(content)
                    .urgencyScore(urgencyScore)
                    .timestamp(System.currentTimeMillis())
                    .offline(false)
                    .build();

        } catch (Exception e) {
            log.error("Error calling OpenAI API", e);
            return getFallbackResponse(request.getMessages().get(request.getMessages().size() - 1).getContent());
        }
    }

    @Cacheable(value = "firstAidCache", key = "#emergencyType")
    public ChatResponse getCachedGuidance(String emergencyType) {
        return getFirstAidGuidance(ChatRequest.builder()
                .messages(List.of(ChatMessage.builder()
                        .role("user")
                        .content("How do I help someone who is " + emergencyType + "?")
                        .build()))
                .build());
    }

    private ChatResponse getFallbackResponse(String query) {
        Map<String, String> fallbackResponses = Map.of(
                "choking", "⚠️ CHOKING EMERGENCY (Urgency: 10/10)\n\n" +
                        "IMMEDIATE ACTIONS:\n" +
                        "1. Call emergency services immediately\n" +
                        "2. If conscious: Perform Heimlich maneuver\n" +
                        "3. If unconscious: Begin CPR\n\n" +
                        "HEIMLICH MANEUVER:\n" +
                        "- Stand behind the person\n" +
                        "- Make a fist above navel\n" +
                        "- Grasp fist with other hand\n" +
                        "- Quick upward thrusts\n" +
                        "- Repeat until object dislodges",

                "bleeding", "⚠️ SEVERE BLEEDING (Urgency: 9/10)\n\n" +
                        "IMMEDIATE ACTIONS:\n" +
                        "1. Call emergency services\n" +
                        "2. Apply direct pressure with clean cloth\n" +
                        "3. Elevate injured area above heart\n" +
                        "4. Do NOT remove cloth if soaked - add more on top\n" +
                        "5. Apply pressure to pressure points if needed");

        String lowerQuery = query.toLowerCase();
        for (Map.Entry<String, String> entry : fallbackResponses.entrySet()) {
            if (lowerQuery.contains(entry.getKey())) {
                return ChatResponse.builder()
                        .message(entry.getValue())
                        .urgencyScore(extractUrgencyScore(entry.getValue()))
                        .timestamp(System.currentTimeMillis())
                        .offline(true)
                        .build();
            }
        }

        return ChatResponse.builder()
                .message("I'm currently offline. For emergencies, please call emergency services immediately.")
                .urgencyScore(5)
                .timestamp(System.currentTimeMillis())
                .offline(true)
                .build();
    }

    private int extractUrgencyScore(String content) {
        if (content.contains("10/10") || content.contains("CRITICAL"))
            return 10;
        if (content.contains("9/10"))
            return 9;
        if (content.contains("8/10"))
            return 8;
        if (content.contains("7/10"))
            return 7;
        if (content.contains("6/10"))
            return 6;
        return 5;
    }
}
