package com.medassist.auth.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Slf4j
@Component
public class AuthAuditLogger {

    public String formatEvent(String eventType, String subjectId, String outcome) {
        String safeSubject = (subjectId == null || subjectId.isBlank()) ? "anonymous" : subjectId;
        String safeOutcome = (outcome == null || outcome.isBlank()) ? "UNKNOWN" : outcome;
        return String.format("AUTH_AUDIT event=%s subject=%s outcome=%s ts=%s",
                eventType, safeSubject, safeOutcome, Instant.now());
    }

    public void logEvent(String eventType, String subjectId, String outcome) {
        log.info(formatEvent(eventType, subjectId, outcome));
    }
}
