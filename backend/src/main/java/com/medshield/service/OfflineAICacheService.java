package com.medshield.service;

import com.medshield.dto.ChatResponse;
import com.medshield.model.AICacheEntry;
import com.medshield.repository.AICacheEntryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.event.EventListener;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class OfflineAICacheService {

    private final AICacheEntryRepository cacheRepository;
    private final RedisTemplate<String, Object> redisTemplate;
    private final OpenAIClientService openAIClientService;

    @Value("${ai.cache.warmup.enabled:true}")
    private boolean cacheWarmupEnabled;

    @Value("${ai.cache.warmup.scenarios:choking,bleeding,cpr,burns,fractures,heart_attack,stroke}")
    private String[] warmupScenarios;

    private static final String REDIS_CACHE_PREFIX = "ai:cache:";
    private static final long REDIS_TTL_HOURS = 24;

    /**
     * Warm up cache on application startup
     */
    @EventListener(ApplicationReadyEvent.class)
    public void warmUpCache() {
        if (!cacheWarmupEnabled) {
            log.info("Cache warmup disabled");
            return;
        }

        log.info("Starting AI cache warmup for {} scenarios", warmupScenarios.length);

        for (String scenario : warmupScenarios) {
            try {
                String cacheKey = generateCacheKey(scenario, "en");

                // Check if already cached
                Optional<AICacheEntry> existing = cacheRepository.findByCacheKey(cacheKey);
                if (existing.isPresent()) {
                    log.debug("Cache entry already exists for scenario: {}", scenario);
                    // Update Redis cache
                    updateRedisCache(cacheKey, existing.get().getCachedResponse());
                    continue;
                }

                // Generate and cache response
                ChatResponse response = generateEmergencyResponse(scenario);
                cacheResponse(cacheKey, scenario, "en", response);

                log.info("Cached response for scenario: {}", scenario);

                // Small delay to avoid rate limiting
                Thread.sleep(500);

            } catch (Exception e) {
                log.error("Error warming up cache for scenario: {}", scenario, e);
            }
        }

        log.info("AI cache warmup completed");
    }

    /**
     * Get cached response or generate new one
     */
    @Transactional
    public ChatResponse getCachedOrGenerate(String emergencyType, String language) {
        String cacheKey = generateCacheKey(emergencyType, language);

        // Try Redis first (fast)
        ChatResponse redisResponse = getFromRedis(cacheKey);
        if (redisResponse != null) {
            log.debug("Cache hit (Redis) for key: {}", cacheKey);
            updateHitCount(cacheKey);
            return redisResponse;
        }

        // Try database (persistent)
        Optional<AICacheEntry> dbEntry = cacheRepository.findByCacheKey(cacheKey);
        if (dbEntry.isPresent()) {
            log.debug("Cache hit (DB) for key: {}", cacheKey);
            AICacheEntry entry = dbEntry.get();
            entry.incrementHitCount();
            cacheRepository.save(entry);

            ChatResponse response = convertToResponse(entry.getCachedResponse());
            updateRedisCache(cacheKey, entry.getCachedResponse());
            return response;
        }

        // Generate new response
        log.debug("Cache miss for key: {}. Generating new response", cacheKey);
        ChatResponse newResponse = generateEmergencyResponse(emergencyType);
        cacheResponse(cacheKey, emergencyType, language, newResponse);

        return newResponse;
    }

    /**
     * Get fallback response when offline
     */
    public ChatResponse getFallbackResponse(String emergencyType) {
        String cacheKey = generateCacheKey(emergencyType, "en");

        // Try to get from cache
        Optional<AICacheEntry> cached = cacheRepository.findByCacheKey(cacheKey);
        if (cached.isPresent()) {
            ChatResponse response = convertToResponse(cached.get().getCachedResponse());
            response.setOffline(true);
            return response;
        }

        // Return hardcoded fallback
        return getHardcodedFallback(emergencyType);
    }

    /**
     * Cache a response in both Redis and database
     */
    @Transactional
    public void cacheResponse(String cacheKey, String emergencyType, String language, ChatResponse response) {
        // Convert response to map for storage
        Map<String, Object> responseMap = convertToMap(response);

        // Save to database
        AICacheEntry entry = AICacheEntry.builder()
                .cacheKey(cacheKey)
                .cachedResponse(responseMap)
                .emergencyType(emergencyType)
                .language(language)
                .hitCount(0L)
                .build();

        cacheRepository.save(entry);

        // Save to Redis
        updateRedisCache(cacheKey, responseMap);

        log.info("Cached response for key: {}", cacheKey);
    }

    /**
     * Invalidate cache entry
     */
    @Transactional
    public void invalidateCache(String emergencyType, String language) {
        String cacheKey = generateCacheKey(emergencyType, language);

        // Remove from Redis
        redisTemplate.delete(REDIS_CACHE_PREFIX + cacheKey);

        // Remove from database
        cacheRepository.findByCacheKey(cacheKey).ifPresent(cacheRepository::delete);

        log.info("Invalidated cache for key: {}", cacheKey);
    }

    /**
     * Get cache statistics
     */
    public Map<String, Object> getCacheStats() {
        long totalEntries = cacheRepository.count();
        List<AICacheEntry> mostAccessed = cacheRepository.findMostAccessed();

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalEntries", totalEntries);
        stats.put("mostAccessedScenarios", mostAccessed.stream()
                .limit(10)
                .map(entry -> Map.of(
                        "scenario", entry.getEmergencyType(),
                        "hits", entry.getHitCount(),
                        "lastAccessed", entry.getLastAccessedAt()))
                .toList());

        return stats;
    }

    private ChatResponse generateEmergencyResponse(String emergencyType) {
        if (!openAIClientService.isConfigured()) {
            return getHardcodedFallback(emergencyType);
        }

        try {
            String prompt = String.format(
                    "Provide emergency first-aid guidance for: %s. " +
                            "Include: 1) Urgency level (1-10), 2) Immediate actions, " +
                            "3) Step-by-step instructions, 4) When to seek emergency help. " +
                            "Keep response clear and concise.",
                    emergencyType);

            List<Map<String, String>> messages = List.of(
                    Map.of("role", "system", "content",
                            "You are an AI first-aid assistant providing emergency medical guidance."),
                    Map.of("role", "user", "content", prompt));

            String content = openAIClientService.chatCompletion(messages, 0.3, 500);
            int urgencyScore = extractUrgencyScore(content);

            return ChatResponse.builder()
                    .message(content)
                    .urgencyScore(urgencyScore)
                    .timestamp(System.currentTimeMillis())
                    .offline(false)
                    .confidenceScore(0.9)
                    .build();

        } catch (Exception e) {
            log.error("Error generating emergency response", e);
            return getHardcodedFallback(emergencyType);
        }
    }

    private ChatResponse getHardcodedFallback(String emergencyType) {
        Map<String, ChatResponse> fallbacks = Map.of(
                "choking", ChatResponse.builder()
                        .message("⚠️ CHOKING EMERGENCY (Urgency: 10/10)\n\n" +
                                "IMMEDIATE ACTIONS:\n" +
                                "1. Call emergency services immediately\n" +
                                "2. If conscious: Perform Heimlich maneuver\n" +
                                "3. If unconscious: Begin CPR\n\n" +
                                "HEIMLICH MANEUVER:\n" +
                                "- Stand behind the person\n" +
                                "- Make a fist above navel\n" +
                                "- Grasp fist with other hand\n" +
                                "- Quick upward thrusts\n" +
                                "- Repeat until object dislodges")
                        .urgencyScore(10)
                        .timestamp(System.currentTimeMillis())
                        .offline(true)
                        .confidenceScore(0.95)
                        .build(),

                "bleeding", ChatResponse.builder()
                        .message("⚠️ SEVERE BLEEDING (Urgency: 9/10)\n\n" +
                                "IMMEDIATE ACTIONS:\n" +
                                "1. Call emergency services\n" +
                                "2. Apply direct pressure with clean cloth\n" +
                                "3. Elevate injured area above heart\n" +
                                "4. Do NOT remove cloth if soaked - add more on top\n" +
                                "5. Apply pressure to pressure points if needed")
                        .urgencyScore(9)
                        .timestamp(System.currentTimeMillis())
                        .offline(true)
                        .confidenceScore(0.95)
                        .build(),

                "cpr", ChatResponse.builder()
                        .message("⚠️ CPR REQUIRED (Urgency: 10/10)\n\n" +
                                "IMMEDIATE ACTIONS:\n" +
                                "1. Call emergency services immediately\n" +
                                "2. Check for breathing and pulse\n" +
                                "3. Begin chest compressions:\n" +
                                "   - 30 compressions (100-120 per minute)\n" +
                                "   - 2 rescue breaths\n" +
                                "   - Repeat until help arrives\n" +
                                "4. Use AED if available")
                        .urgencyScore(10)
                        .timestamp(System.currentTimeMillis())
                        .offline(true)
                        .confidenceScore(0.95)
                        .build());

        return fallbacks.getOrDefault(emergencyType.toLowerCase(),
                ChatResponse.builder()
                        .message("Emergency guidance unavailable offline. Please call emergency services immediately.")
                        .urgencyScore(8)
                        .timestamp(System.currentTimeMillis())
                        .offline(true)
                        .confidenceScore(0.5)
                        .build());
    }

    private String generateCacheKey(String emergencyType, String language) {
        return String.format("%s:%s", emergencyType.toLowerCase(), language.toLowerCase());
    }

    private ChatResponse getFromRedis(String cacheKey) {
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> cached = (Map<String, Object>) redisTemplate.opsForValue()
                    .get(REDIS_CACHE_PREFIX + cacheKey);

            if (cached != null) {
                return convertToResponse(cached);
            }
        } catch (Exception e) {
            log.warn("Error reading from Redis cache", e);
        }
        return null;
    }

    private void updateRedisCache(String cacheKey, Map<String, Object> response) {
        try {
            redisTemplate.opsForValue().set(
                    REDIS_CACHE_PREFIX + cacheKey,
                    response,
                    REDIS_TTL_HOURS,
                    TimeUnit.HOURS);
        } catch (Exception e) {
            log.warn("Error updating Redis cache", e);
        }
    }

    private void updateHitCount(String cacheKey) {
        cacheRepository.findByCacheKey(cacheKey).ifPresent(entry -> {
            entry.incrementHitCount();
            cacheRepository.save(entry);
        });
    }

    private Map<String, Object> convertToMap(ChatResponse response) {
        Map<String, Object> map = new HashMap<>();
        map.put("message", response.getMessage());
        map.put("urgencyScore", response.getUrgencyScore());
        map.put("timestamp", response.getTimestamp());
        map.put("offline", response.isOffline());
        if (response.getConfidenceScore() != null) {
            map.put("confidenceScore", response.getConfidenceScore());
        }
        return map;
    }

    private ChatResponse convertToResponse(Map<String, Object> map) {
        return ChatResponse.builder()
                .message((String) map.get("message"))
                .urgencyScore(((Number) map.get("urgencyScore")).intValue())
                .timestamp(((Number) map.get("timestamp")).longValue())
                .offline((Boolean) map.getOrDefault("offline", false))
                .confidenceScore(
                        map.containsKey("confidenceScore") ? ((Number) map.get("confidenceScore")).doubleValue() : null)
                .build();
    }

    private int extractUrgencyScore(String content) {
        for (int i = 10; i >= 1; i--) {
            if (content.contains(i + "/10") || content.contains("Urgency: " + i)) {
                return i;
            }
        }
        if (content.toUpperCase().contains("CRITICAL"))
            return 10;
        if (content.toUpperCase().contains("SEVERE"))
            return 9;
        if (content.toUpperCase().contains("HIGH"))
            return 7;
        return 5;
    }
}
