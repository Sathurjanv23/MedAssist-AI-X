package com.medassist.auth.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthAuditLoggerTest {

    @Test
    void formatEvent_includesEventSubjectOutcomeAndTimestamp() {
        AuthAuditLogger logger = new AuthAuditLogger();
        String line = logger.formatEvent("PASSWORD_RESET", "u-123", "SUCCESS");

        assertTrue(line.contains("AUTH_AUDIT"));
        assertTrue(line.contains("event=PASSWORD_RESET"));
        assertTrue(line.contains("subject=u-123"));
        assertTrue(line.contains("outcome=SUCCESS"));
        assertTrue(line.contains("ts="));
    }
}
