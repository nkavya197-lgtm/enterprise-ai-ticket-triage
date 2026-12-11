package com.kavya.triage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class TriageService {
    private static final Logger log = LoggerFactory.getLogger(TriageService.class);

    private final GeminiTriageClient gemini;

    public TriageService(GeminiTriageClient gemini) {
        this.gemini = gemini;
    }

    public TriageResult triage(String title, String description) {
        try {
            Optional<TriageResult> ai = gemini.triage(title, description);
            if (ai.isPresent()) {
                log.info("Triaged by Gemini: {} / {}", ai.get().category(), ai.get().priority());
                return ai.get();
            }
        } catch (Exception e) {
            log.warn("Gemini triage failed, falling back to rules: {}", e.getMessage());
        }
        return ruleTriage(title, description);
    }

    private TriageResult ruleTriage(String title, String description) {
        String text = (title + " " + description).toLowerCase();
        if (text.contains("login") || text.contains("otp") || text.contains("password")) {
            return new TriageResult("Authentication", "HIGH", "Check identity logs, OTP flow, and recent password-reset changes.", "RULE");
        }
        if (text.contains("payment") || text.contains("checkout")) {
            return new TriageResult("Payments", "HIGH", "Verify payment gateway status and order-status sync job.", "RULE");
        }
        if (text.contains("invoice") || text.contains("billing")) {
            return new TriageResult("Billing", "MEDIUM", "Compare invoice calculation inputs with order summary and tax rules.", "RULE");
        }
        if (text.contains("access") || text.contains("dashboard") || text.contains("permission")) {
            return new TriageResult("Access", "MEDIUM", "Verify user role, approval status, and dashboard permissions.", "RULE");
        }
        if (text.contains("slow") || text.contains("timeout") || text.contains("monthly report")) {
            return new TriageResult("Performance", "MEDIUM", "Check slow queries, indexes, and API latency before escalation.", "RULE");
        }
        return new TriageResult("General", "MEDIUM", "Collect logs, reproduce the issue, and route to the module owner.", "RULE");
    }

    public record TriageResult(String category, String priority, String suggestedAction, String source) {}
}
