package com.finsmart.Finsmart_Finances.service;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class GeminiClientService {

    private static final Logger logger = LoggerFactory.getLogger(GeminiClientService.class);
    private static final String AI_STUDIO_BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models";
    private static final String VERTEX_EXPRESS_BASE_URL = "https://aiplatform.googleapis.com/v1/publishers/google/models";

    private final WebClient webClient;
    private final ObjectMapper objectMapper;

    @Value("${gemini.api.key:}")
    private String apiKey;

    @Value("${gemini.model:gemini-3.1-flash-lite}")
    private String model;

    @Value("${gemini.api.base-url:}")
    private String configuredBaseUrl;

    public GeminiClientService(ObjectMapper objectMapper) {
        this.webClient = WebClient.builder().build();
        this.objectMapper = objectMapper;
    }

    public String getModel() {
        return model;
    }

    public boolean isConfigured() {
        return apiKey != null && !apiKey.trim().isEmpty();
    }

    public String generateContent(String systemInstruction, List<Map<String, Object>> contents, boolean jsonMode) {
        if (!isConfigured()) {
            throw new IllegalStateException("GEMINI_API_KEY environment variable is not configured on the backend.");
        }

        String baseUrl = resolveBaseUrl();
        List<String> modelsToTry = buildModelOrder();

        Map<String, Object> payload = new HashMap<>();
        if (systemInstruction != null && !systemInstruction.isBlank()) {
            payload.put("systemInstruction", Map.of(
                "parts", List.of(Map.of("text", systemInstruction))
            ));
        }
        payload.put("contents", contents);

        Map<String, Object> generationConfig = new HashMap<>();
        generationConfig.put("temperature", jsonMode ? 0.3 : 0.6);
        if (jsonMode) {
            generationConfig.put("responseMimeType", "application/json");
        }
        payload.put("generationConfig", generationConfig);

        RuntimeException lastError = null;
        for (int attempt = 0; attempt < 2; attempt++) {
            for (String candidateModel : modelsToTry) {
                String endpoint = String.format("%s/%s:generateContent", baseUrl, candidateModel);
                try {
                    String rawResponse = webClient.post()
                        .uri(endpoint)
                        .header("x-goog-api-key", apiKey.trim())
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(payload)
                        .retrieve()
                        .bodyToMono(String.class)
                        .timeout(Duration.ofSeconds(30))
                        .block();

                    return extractTextFromResponse(rawResponse);
                } catch (WebClientResponseException ex) {
                    int code = ex.getStatusCode().value();
                    logger.warn("Gemini API HTTP error {} on model {} (attempt {})", code, candidateModel, attempt + 1);
                    if (code == 503 || code == 429) {
                        lastError = new IllegalStateException("AI service is temporarily busy. Please try again in a moment.");
                    } else if (code == 404) {
                        lastError = new IllegalStateException("Configured AI model is unavailable.");
                    } else {
                        throw new RuntimeException("Gemini API request failed (" + code + "). Please check your API key and model configuration.");
                    }
                } catch (Exception ex) {
                    logger.warn("Gemini API call error ({}) on model {} (attempt {})", ex.getClass().getSimpleName(), candidateModel, attempt + 1);
                    lastError = new IllegalStateException("AI service timed out or could not be reached. Please try again.");
                }
            }
            if (attempt == 0) {
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
        throw lastError != null ? lastError : new IllegalStateException("AI service is temporarily unavailable. Please try again.");
    }

    private List<String> buildModelOrder() {
        List<String> order = new java.util.ArrayList<>();
        order.add(model);
        for (String fallback : List.of("gemini-3.1-flash-lite", "gemini-3.5-flash-lite", "gemini-flash-lite-latest")) {
            if (!order.contains(fallback)) {
                order.add(fallback);
            }
        }
        return order;
    }

    private String resolveBaseUrl() {
        if (configuredBaseUrl != null && !configuredBaseUrl.trim().isEmpty()) {
            return configuredBaseUrl.trim().replaceAll("/+$", "");
        }
        return AI_STUDIO_BASE_URL;
    }

    private String extractTextFromResponse(String rawResponse) {
        if (rawResponse == null || rawResponse.isBlank()) {
            throw new RuntimeException("Empty response from Gemini API.");
        }
        try {
            JsonNode root = objectMapper.readTree(rawResponse);
            JsonNode candidates = root.path("candidates");
            if (!candidates.isArray() || candidates.isEmpty()) {
                throw new RuntimeException("Gemini API returned no candidates.");
            }
            JsonNode parts = candidates.get(0).path("content").path("parts");
            StringBuilder sb = new StringBuilder();
            if (parts.isArray()) {
                for (JsonNode part : parts) {
                    if (part.path("thought").asBoolean(false)) {
                        continue;
                    }
                    if (part.has("text")) {
                        sb.append(part.get("text").asText());
                    }
                }
            }
            String text = sb.toString().trim();
            if (text.isEmpty()) {
                throw new RuntimeException("Gemini API returned an empty text response.");
            }
            return text;
        } catch (RuntimeException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new RuntimeException("Failed to parse Gemini API response: " + ex.getMessage());
        }
    }
}
