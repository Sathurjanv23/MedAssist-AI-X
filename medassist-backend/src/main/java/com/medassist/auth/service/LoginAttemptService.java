package com.medassist.auth.service;

import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class LoginAttemptService {

    static final int MAX_ATTEMPTS = 5;
    static final long LOCK_DURATION_SECONDS = 900;

    private static final class AttemptState {
        int failures;
        Instant lockedUntil;
    }

    private final Map<String, AttemptState> attempts = new ConcurrentHashMap<>();

    public boolean isBlocked(String key) {
        if (key == null || key.isBlank()) {
            return false;
        }
        AttemptState state = attempts.get(key.trim().toLowerCase());
        if (state == null || state.lockedUntil == null) {
            return false;
        }
        if (state.lockedUntil.isAfter(Instant.now())) {
            return true;
        }
        attempts.remove(key.trim().toLowerCase());
        return false;
    }

    public void recordFailure(String key) {
        if (key == null || key.isBlank()) {
            return;
        }
        String normalized = key.trim().toLowerCase();
        attempts.compute(normalized, (k, existing) -> {
            AttemptState state = existing != null ? existing : new AttemptState();
            state.failures++;
            if (state.failures >= MAX_ATTEMPTS) {
                state.lockedUntil = Instant.now().plusSeconds(LOCK_DURATION_SECONDS);
            }
            return state;
        });
    }

    public void reset(String key) {
        if (key != null && !key.isBlank()) {
            attempts.remove(key.trim().toLowerCase());
        }
    }
}
