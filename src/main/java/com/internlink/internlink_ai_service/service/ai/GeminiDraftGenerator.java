package com.internlink.internlink_ai_service.service.ai;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;

@Component
public class GeminiDraftGenerator implements AiDraftGenerator {

    private final RestClient restClient;
    private final String apiKey;
    private final String model;

    public GeminiDraftGenerator(@Value("${app.gemini.api-key:}") String apiKey,
                                 @Value("${app.gemini.model:gemini-2.0-flash}") String model,
                                 @Value("${app.gemini.base-url:https://generativelanguage.googleapis.com}") String baseUrl,
                                 @Value("${app.gemini.connect-timeout-ms:3000}") long connectTimeoutMs,
                                 @Value("${app.gemini.read-timeout-ms:8000}") long readTimeoutMs) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(connectTimeoutMs))
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofMillis(readTimeoutMs));

        this.restClient = RestClient.builder().baseUrl(baseUrl).requestFactory(requestFactory).build();
        this.apiKey = apiKey;
        this.model = model;
    }

    @Override
    public String generateDraft(String prompt) {
        if (apiKey.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "AI document generation is not configured");
        }

        Map<String, Object> requestBody = Map.of(
                "contents", List.of(Map.of("parts", List.of(Map.of("text", prompt)))));

        Map<?, ?> response;
        try {
            response = restClient.post()
                    .uri("/v1beta/models/{model}:generateContent?key={apiKey}", model, apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .retrieve()
                    .body(Map.class);
        } catch (RestClientException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "AI provider request failed", ex);
        }

        return extractText(response);
    }

    @SuppressWarnings("unchecked")
    static String extractText(Map<?, ?> response) {
        try {
            List<Object> candidates = (List<Object>) response.get("candidates");
            Map<String, Object> firstCandidate = (Map<String, Object>) candidates.get(0);
            Map<String, Object> content = (Map<String, Object>) firstCandidate.get("content");
            List<Object> parts = (List<Object>) content.get("parts");
            Map<String, Object> firstPart = (Map<String, Object>) parts.get(0);
            return (String) firstPart.get("text");
        } catch (RuntimeException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "AI provider returned an unexpected response", ex);
        }
    }
}
