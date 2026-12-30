package com.medassist.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Backend Environment Startup Validator Tests")
class EnvironmentStartupValidatorTest {

    private static final String VALID_SECRET = "synthetic-test-jwt-secret-key-at-least-64-characters-long-0123456789";

    @Test
    @DisplayName("Passes when all required properties are valid")
    void shouldPassWithValidConfiguration() {
        EnvironmentStartupValidator validator = new EnvironmentStartupValidator(
                VALID_SECRET,
                3_600_000L,
                604_800_000L,
                "medassist_test",
                "http://localhost:11434",
                "http://localhost:5001"
        );
        assertThatCode(validator::validate).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Rejects short JWT secret without leaking the secret value")
    void shouldRejectShortJwtSecretWithoutLeakingSecret() {
        String shortSecret = "super-sensitive-short-secret";
        EnvironmentStartupValidator validator = new EnvironmentStartupValidator(
                shortSecret,
                3_600_000L,
                604_800_000L,
                "medassist_test",
                "http://localhost:11434",
                "http://localhost:5001"
        );
        assertThatThrownBy(validator::validate)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("jwt.secret")
                .hasMessageNotContaining(shortSecret);
    }

    @Test
    @DisplayName("Rejects refresh expiration shorter than or equal to access expiration")
    void shouldRejectInvalidTokenExpirationOrder() {
        EnvironmentStartupValidator validator = new EnvironmentStartupValidator(
                VALID_SECRET,
                3_600_000L,
                3_600_000L,
                "medassist_test",
                "http://localhost:11434",
                "http://localhost:5001"
        );
        assertThatThrownBy(validator::validate)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("jwt.refresh-expiration");
    }

    @Test
    @DisplayName("Rejects invalid AI/OCR URLs and blank MongoDB database name")
    void shouldRejectInvalidUrlsAndBlankDatabase() {
        EnvironmentStartupValidator validator = new EnvironmentStartupValidator(
                VALID_SECRET,
                3_600_000L,
                604_800_000L,
                "   ",
                "ftp://invalid-scheme",
                "not a valid uri"
        );
        assertThatThrownBy(validator::validate)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("spring.data.mongodb.database")
                .hasMessageContaining("ai.service.url")
                .hasMessageContaining("ocr.service.url");
    }
}
