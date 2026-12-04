package com.kavya.triage;

import org.springframework.stereotype.Service;

@Service
public class TriageService {
    public TriageResult triage(String title, String description) {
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
