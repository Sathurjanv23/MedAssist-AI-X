package com.medassist.ai.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SafetyGuardTest {

    private final SafetyGuard safetyGuard = new SafetyGuard();

    @Test
    void processResponse_includesMedicalDisclaimerAndPreservesUncertainty() {
        String raw = "Your fasting glucose is 140 mg/dL.";
        String processed = safetyGuard.processResponse(raw);

        assertNotNull(processed);
        assertTrue(processed.contains("140 mg/dL"));
        assertTrue(processed.toLowerCase().contains("consult") || processed.toLowerCase().contains("doctor")
                || processed.toLowerCase().contains("healthcare"));
    }

    @Test
    void getBlockedResponse_returnsSafeNonEmptyGuidance() {
        String blocked = safetyGuard.getBlockedResponse();
        assertNotNull(blocked);
        assertFalse(blocked.isBlank());
    }
}
