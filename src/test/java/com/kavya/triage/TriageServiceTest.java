package com.kavya.triage;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TriageServiceTest {

    private TriageService rulesOnly() {
        GeminiTriageClient gemini = mock(GeminiTriageClient.class);
        when(gemini.triage(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString()))
                .thenReturn(Optional.empty());
        return new TriageService(gemini);
    }

    @Test
    void loginOtpIsAuthenticationHigh() {
        var r = rulesOnly().triage("Login OTP not received", "Users cannot login, OTP delayed");
        assertThat(r.category()).isEqualTo("Authentication");
        assertThat(r.priority()).isEqualTo("HIGH");
        assertThat(r.source()).isEqualTo("RULE");
    }

    @Test
    void checkoutFailureIsPaymentsHigh() {
        var r = rulesOnly().triage("Checkout broken", "Payment fails at checkout");
        assertThat(r.category()).isEqualTo("Payments");
        assertThat(r.priority()).isEqualTo("HIGH");
    }

    @Test
    void invoiceMismatchIsBillingMedium() {
        var r = rulesOnly().triage("Invoice total wrong", "Billing amount does not match order");
        assertThat(r.category()).isEqualTo("Billing");
        assertThat(r.priority()).isEqualTo("MEDIUM");
    }

    @Test
    void dashboardAccessIsAccessMedium() {
        var r = rulesOnly().triage("No dashboard access", "Permission denied for reports dashboard");
        assertThat(r.category()).isEqualTo("Access");
        assertThat(r.priority()).isEqualTo("MEDIUM");
    }

    @Test
    void slowReportIsPerformanceMedium() {
        var r = rulesOnly().triage("Monthly report slow", "Report generation timeout");
        assertThat(r.category()).isEqualTo("Performance");
        assertThat(r.priority()).isEqualTo("MEDIUM");
    }

    @Test
    void unknownIssueIsGeneral() {
        var r = rulesOnly().triage("Button colour odd", "The submit button looks different");
        assertThat(r.category()).isEqualTo("General");
        assertThat(r.source()).isEqualTo("RULE");
    }

    @Test
    void geminiResultIsPreferredWhenAvailable() {
        GeminiTriageClient gemini = mock(GeminiTriageClient.class);
        when(gemini.triage("t", "d")).thenReturn(Optional.of(
                new TriageService.TriageResult("General", "HIGH", "Check crash logs", "GEMINI")));
        var r = new TriageService(gemini).triage("t", "d");
        assertThat(r.source()).isEqualTo("GEMINI");
        assertThat(r.priority()).isEqualTo("HIGH");
    }

    @Test
    void geminiExceptionFallsBackToRules() {
        GeminiTriageClient gemini = mock(GeminiTriageClient.class);
        when(gemini.triage("Login fails", "password reset loop"))
                .thenThrow(new RuntimeException("api down"));
        var r = new TriageService(gemini).triage("Login fails", "password reset loop");
        assertThat(r.category()).isEqualTo("Authentication");
        assertThat(r.source()).isEqualTo("RULE");
    }
}
