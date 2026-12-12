package com.kavya.triage;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class GeminiTriageClientTest {

    @Test
    void noApiKeyReturnsEmptySoRulesTakeOver() {
        assertThat(new GeminiTriageClient("").triage("Login fails", "OTP issue")).isEmpty();
        assertThat(new GeminiTriageClient(null).triage("Login fails", "OTP issue")).isEmpty();
        assertThat(new GeminiTriageClient("   ").triage("Login fails", "OTP issue")).isEmpty();
    }
}
