package com.medshield.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Centralized OpenAI API client with retry logic, rate limiting, and error
 * handling
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OpenAIClientService {

    @Value("${openai.api.key}")
    private String apiKey;

    @Value("${openai.api.url}")
    private String apiUrl;

    @Value("${openai.model:gpt-4}")
    private String defaultModel;

    @Value("${openai.retry.max-attempts:3}")
    private int maxRetryAttempts;

    @Value("${openai.retry.backoff-ms:1000}")
    private long retryBackoffMs;

    @Value("${openai.timeout-seconds:30}")
    private int timeoutSeconds;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Send a chat completion request to OpenAI with retry logic
     */
    public String chatCompletion(List<Map<String, String>> messages, Double temperature, Integer maxTokens) {
        return chatCompletion(messages, temperature, maxTokens, defaultModel);
    }

    /**
     * Send a chat completion request to OpenAI with specific model
     */
    public String chatCompletion(List<Map<String, String>> messages, Double temperature, Integer maxTokens,
            String model) {
        int attempt = 0;
        Exception lastException = null;

        while (attempt < maxRetryAttempts) {
            try {
                return executeChatCompletion(messages, temperature, maxTokens, model);
            } catch (RestClientException e) {
                lastException = e;
                attempt++;

                if (attempt < maxRetryAttempts) {
                    long backoff = retryBackoffMs * (long) Math.pow(2, attempt - 1);
                    log.warn("OpenAI API call failed (attempt {}/{}). Retrying in {}ms...",
                            attempt, maxRetryAttempts, backoff, e);

                    try {
                        Thread.sleep(backoff);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw new RuntimeException("Retry interrupted", ie);
                    }
                } else {
                    log.error("OpenAI API call failed after {} attempts", maxRetryAttempts, e);
                }
            }
        }

        throw new RuntimeException("Failed to call OpenAI API after " + maxRetryAttempts + " attempts", lastException);
    }

    /**
     * Execute the actual API call
     */
    private String executeChatCompletion(List<Map<String, String>> messages, Double temperature, Integer maxTokens,
            String model) {
        try {
            // Prepare request body
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", model);
            requestBody.put("messages", messages);

            if (temperature != null) {
                requestBody.put("temperature", temperature);
            }

            if (maxTokens != null) {
                requestBody.put("max_tokens", maxTokens);
            }

            // Prepare headers
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(apiKey);

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

            // Make API call
            long startTime = System.currentTimeMillis();
            ResponseEntity<String> response = restTemplate.exchange(
                    apiUrl,
                    HttpMethod.POST,
                    entity,
                    String.class);
            long duration = System.currentTimeMillis() - startTime;

            log.debug("OpenAI API call completed in {}ms", duration);

            // Parse response
            JsonNode responseBody = objectMapper.readTree(response.getBody());
            String content = responseBody.get("choices").get(0).get("message").get("content").asText();

            // Log token usage for cost tracking
            if (responseBody.has("usage")) {
                JsonNode usage = responseBody.get("usage");
                log.info("OpenAI API usage - Model: {}, Prompt tokens: {}, Completion tokens: {}, Total tokens: {}",
                        model,
                        usage.get("prompt_tokens").asInt(),
                        usage.get("completion_tokens").asInt(),
                        usage.get("total_tokens").asInt());
            }

            return content;

        } catch (Exception e) {
            log.error("Error executing OpenAI API call", e);
            throw new RuntimeException("Failed to execute OpenAI API call", e);
        }
    }

    /**
     * Check if the service is configured and ready
     */
    public boolean isConfigured() {
        return apiKey != null && !apiKey.isEmpty() && !apiKey.equals("${OPENAI_API_KEY:}");
    }
}
