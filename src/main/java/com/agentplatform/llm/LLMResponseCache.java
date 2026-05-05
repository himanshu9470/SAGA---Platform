package com.agentplatform.llm;

import org.springframework.data.redis.core.StringRedisTemplate;
import java.time.Duration;

/**
 * Redis-backed cache for LLM responses. Keyed by an idempotency key so that
 * the same logical request always returns the same response — critical for
 * deterministic saga replay after partial failure.
 */
public class LLMResponseCache {

    private final StringRedisTemplate redis;
    private static final Duration TTL = Duration.ofHours(24);
    private static final String KEY_PREFIX = "llm:cache:";

    public LLMResponseCache(StringRedisTemplate redis) {
        this.redis = redis;
    }

    /**
     * Store a response. Also stores the original prompt for debugging.
     */
    public void put(String prompt, String idempotencyKey, String response) {
        String key = KEY_PREFIX + idempotencyKey;
        redis.opsForValue().set(key, response, TTL);
        redis.opsForValue().set(key + ":prompt", prompt, TTL);
    }

    /**
     * Retrieve a cached response, or {@code null} if not found.
     */
    public String get(String idempotencyKey) {
        return redis.opsForValue().get(KEY_PREFIX + idempotencyKey);
    }
}
