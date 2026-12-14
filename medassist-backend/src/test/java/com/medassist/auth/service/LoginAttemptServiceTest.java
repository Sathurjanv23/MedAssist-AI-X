package com.medassist.auth.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoginAttemptServiceTest {

    @Test
    void blocksAfterMaxFailuresAndResetsOnSuccess() {
        LoginAttemptService service = new LoginAttemptService();
        String email = "User@Example.com";

        for (int i = 0; i < LoginAttemptService.MAX_ATTEMPTS - 1; i++) {
            service.recordFailure(email);
            assertFalse(service.isBlocked(email));
        }

        service.recordFailure(email);
        assertTrue(service.isBlocked("user@example.com"));

        service.reset(email);
        assertFalse(service.isBlocked(email));
    }
}
