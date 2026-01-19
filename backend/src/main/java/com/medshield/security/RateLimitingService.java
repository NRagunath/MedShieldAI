package com.medshield.security;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class RateLimitingService {

    private final RedisTemplate<String, String> redisTemplate;

    private static final int DEFAULT_LIMIT = 100; // requests per window
    private static final int DEFAULT_WINDOW_SECONDS = 60; // 1 minute window

    /**
     * Check if request is allowed under rate limit
     */
    public boolean isAllowed(String key, int limit, int windowSeconds) {
        try {
            String redisKey = "rate_limit:" + key;
            String currentCount = redisTemplate.opsForValue().get(redisKey);

            if (currentCount == null) {
                // First request in window
                redisTemplate.opsForValue().set(redisKey, "1", Duration.ofSeconds(windowSeconds));
                return true;
            }

            int count = Integer.parseInt(currentCount);
            if (count >= limit) {
                log.warn("Rate limit exceeded for key: {}", key);
                return false;
            }

            // Increment counter
            redisTemplate.opsForValue().increment(redisKey);
            return true;

        } catch (Exception e) {
            log.error("Error checking rate limit", e);
            // Fail open - allow request if Redis is down
            return true;
        }
    }

    /**
     * Check rate limit with default values
     */
    public boolean isAllowed(String key) {
        return isAllowed(key, DEFAULT_LIMIT, DEFAULT_WINDOW_SECONDS);
    }

    /**
     * Check rate limit for user by ID
     */
    public boolean isAllowedForUser(String userId) {
        return isAllowed("user:" + userId, 1000, 3600); // 1000 requests per hour
    }

    /**
     * Check rate limit for IP address
     */
    public boolean isAllowedForIp(String ipAddress) {
        return isAllowed("ip:" + ipAddress, 500, 3600); // 500 requests per hour
    }

    /**
     * Check rate limit for specific endpoint
     */
    public boolean isAllowedForEndpoint(String userId, String endpoint) {
        return isAllowed("endpoint:" + userId + ":" + endpoint, 50, 60); // 50 requests per minute
    }

    /**
     * Check rate limit for authentication attempts
     */
    public boolean isAllowedAuthAttempt(String identifier) {
        return isAllowed("auth:" + identifier, 5, 300); // 5 attempts per 5 minutes
    }

    /**
     * Block a key temporarily
     */
    public void blockKey(String key, int durationSeconds) {
        String redisKey = "blocked:" + key;
        redisTemplate.opsForValue().set(redisKey, "blocked", Duration.ofSeconds(durationSeconds));
    }

    /**
     * Check if a key is blocked
     */
    public boolean isBlocked(String key) {
        String redisKey = "blocked:" + key;
        return redisTemplate.hasKey(redisKey);
    }

    /**
     * Get remaining requests for a key
     */
    public int getRemainingRequests(String key, int limit) {
        try {
            String redisKey = "rate_limit:" + key;
            String currentCount = redisTemplate.opsForValue().get(redisKey);

            if (currentCount == null) {
                return limit;
            }

            int count = Integer.parseInt(currentCount);
            return Math.max(0, limit - count);
        } catch (Exception e) {
            log.error("Error getting remaining requests", e);
            return limit;
        }
    }

    /**
     * Get time until rate limit reset
     */
    public long getTimeUntilReset(String key) {
        try {
            String redisKey = "rate_limit:" + key;
            Long ttl = redisTemplate.getExpire(redisKey, TimeUnit.SECONDS);
            return ttl != null ? ttl : 0;
        } catch (Exception e) {
            log.error("Error getting TTL", e);
            return 0;
        }
    }
}
