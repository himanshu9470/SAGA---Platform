package com.agentplatform.llm;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.lang.Nullable;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;

/**
 * LLM client calling <b>Ollama (phi3:mini)</b> with idempotent caching via Redis.
 *
 * <p>Uses Java's built-in {@link HttpClient} — no extra SDK dependencies.
 * Ollama's REST API at {@code /api/generate} is called with {@code stream: false}
 * so a single JSON response is returned.
 *
 * <p>Every call is keyed by an idempotency key so that retried saga steps
 * produce identical LLM responses — no non-deterministic branching on retry.
 */
public class IdempotentLLMClient {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final String baseUrl;
    private final String model;
    private final HttpClient httpClient;

    @Nullable
    private final LLMResponseCache cache;

    /**
     * @param baseUrl Ollama base URL (e.g. {@code http://localhost:11434})
     * @param model   Ollama model name (e.g. {@code phi3:mini})
     * @param redis   Redis template for caching; may be {@code null} to disable caching
     */
    public IdempotentLLMClient(String baseUrl, String model,
                                @Nullable StringRedisTemplate redis) {
        this.baseUrl = baseUrl;
        this.model = model;
        this.cache = (redis != null) ? new LLMResponseCache(redis) : null;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    /**
     * Call Ollama with caching. If a response for the given idempotency key
     * already exists in Redis, return it without making an API call.
     *
     * @param prompt         the prompt to send to phi3:mini
     * @param idempotencyKey stable key for this logical request
     * @return the model's response text (cached or fresh)
     */
    public String call(String prompt, String idempotencyKey) {
        // 1. Check cache
        if (cache != null) {
            String cached = cache.get(idempotencyKey);
            if (cached != null) {
                System.out.println("[LLM] Cache hit for key: " + idempotencyKey);
                return cached;
            }
        }

        // 2. Call Ollama
        String preview = prompt.length() > 60
                ? prompt.substring(0, 60) + "…"
                : prompt;
        System.out.println("[LLM] Calling Ollama (" + model + ") — prompt: " + preview);

        String response = callOllama(prompt);

        // 3. Cache the response
        if (cache != null) {
            cache.put(prompt, idempotencyKey, response);
        }

        return response;
    }

    /**
     * Calls Ollama's {@code /api/generate} endpoint with streaming disabled.
     * Returns the full response text.
     *
     * @throws RuntimeException if the HTTP call fails or the response can't be parsed
     */
    private String callOllama(String prompt) {
        try {
            // Build JSON request body
            String requestBody = MAPPER.writeValueAsString(Map.of(
                    "model", model,
                    "prompt", prompt,
                    "stream", false,
                    "options", Map.of(
                            "temperature", 0.0,   // Deterministic: same input → same output
                            "num_predict", 50      // Cap response length
                    )
            ));

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/api/generate"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .timeout(Duration.ofSeconds(120)) // phi3:mini can be slow on first load
                    .build();

            HttpResponse<String> httpResponse = httpClient.send(
                    request, HttpResponse.BodyHandlers.ofString());

            if (httpResponse.statusCode() != 200) {
                throw new RuntimeException("Ollama returned HTTP " + httpResponse.statusCode()
                        + ": " + httpResponse.body());
            }

            // Parse response — Ollama returns { "response": "...", ... }
            JsonNode root = MAPPER.readTree(httpResponse.body());
            String responseText = root.get("response").asText().trim();

            System.out.println("[LLM] Ollama responded (" + responseText.length() + " chars)");
            return responseText;

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Ollama call interrupted", e);
        } catch (Exception e) {
            throw new RuntimeException("Ollama call failed: " + e.getMessage(), e);
        }
    }

    /** Generate a unique idempotency key. */
    public String generateIdempotencyKey() {
        return UUID.randomUUID().toString();
    }
}
