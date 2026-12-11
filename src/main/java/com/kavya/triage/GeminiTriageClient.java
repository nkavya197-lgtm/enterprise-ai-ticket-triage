package com.kavya.triage;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Calls the Gemini API to classify a ticket. Returns empty when no API key is
 * configured or when the call fails, so the caller can fall back to rules.
 * The key is read from the GEMINI_API_KEY environment variable and is never
 * stored in the repository.
 */
@Service
public class GeminiTriageClient {
    private static final Logger log = LoggerFactory.getLogger(GeminiTriageClient.class);
    private static final Set<String> CATEGORIES = Set.of(
            "Authentication", "Payments", "Billing", "Access", "Performance", "General");
    private static final Set<String> PRIORITIES = Set.of("HIGH", "MEDIUM", "LOW");

    private final String apiKey;
    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public GeminiTriageClient(@Value("${gemini.api.key:}") String apiKey) {
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.restClient = RestClient.create("https://generativelanguage.googleapis.com");
        this.objectMapper = new ObjectMapper();
    }

    public Optional<TriageService.TriageResult> triage(String title, String description) {
        if (apiKey.isBlank()) {
            log.info("Gemini skipped: no API key configured");
            return Optional.empty();
        }
        try {
            String prompt = "You classify enterprise support tickets. Reply with ONLY a JSON object, "
                    + "no markdown, no extra text, with keys category, priority, suggestedAction. "
                    + "category must be exactly one of: Authentication, Payments, Billing, Access, Performance, General. "
                    + "priority must be exactly one of: HIGH, MEDIUM, LOW. "
                    + "suggestedAction is one short sentence telling the support engineer what to check first.\n\n"
                    + "Title: " + title + "\nDescription: " + description;
            Map<String, Object> body = Map.of(
                    "contents", List.of(Map.of(
                            "parts", List.of(Map.of("text", prompt)))));
            String response = restClient.post()
                    .uri("/v1beta/models/gemini-3.8-flash:generateContent?key={key}", apiKey)
                    .body(body)
                    .retrieve()
                    .body(String.class);
            return parse(response);
        } catch (Exception e) {
            log.warn("Gemini triage failed, falling back to rules: {}", e.getMessage());
            return Optional.empty();
        }
    }

    private Optional<TriageService.TriageResult> parse(String response) {
        try {
            JsonNode root = objectMapper.readTree(response);
            String text = root.path("candidates").path(0)
                    .path("content").path("parts").path(0).path("text").asText("");
            text = text.trim();
            if (text.startsWith("```")) {
                text = text.replaceFirst("(?s)^```[a-zA-Z]*\\s*", "").replaceFirst("(?s)\\s*```$", "");
            }
            JsonNode json = objectMapper.readTree(text);
            String category = json.path("category").asText("");
            String priority = json.path("priority").asText("");
            String action = json.path("suggestedAction").asText("");
            if (!CATEGORIES.contains(category) || !PRIORITIES.contains(priority) || action.isBlank()) {
                log.warn("Gemini returned an invalid triage result, falling back to rules: {}", text);
                return Optional.empty();
            }
            return Optional.of(new TriageService.TriageResult(category, priority, action, "GEMINI"));
        } catch (Exception e) {
            log.warn("Could not parse Gemini response, falling back to rules: {}", e.getMessage());
            return Optional.empty();
        }
    }
}
