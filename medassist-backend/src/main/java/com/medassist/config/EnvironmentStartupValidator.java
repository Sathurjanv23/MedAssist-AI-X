package com.medassist.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Validates required backend configuration at startup and fails fast with
 * safe, actionable error messages (never logging secret values).
 */
@Slf4j
@Component
public class EnvironmentStartupValidator implements InitializingBean {

    private static final int MIN_JWT_SECRET_BYTES = 32;

    private final String jwtSecret;
    private final long jwtExpiration;
    private final long jwtRefreshExpiration;
    private final String mongoDatabase;
    private final String aiServiceUrl;
    private final String ocrServiceUrl;

    public EnvironmentStartupValidator(
            @Value("${jwt.secret:}") String jwtSecret,
            @Value("${jwt.expiration:0}") long jwtExpiration,
            @Value("${jwt.refresh-expiration:0}") long jwtRefreshExpiration,
            @Value("${spring.data.mongodb.database:}") String mongoDatabase,
            @Value("${ai.service.url:}") String aiServiceUrl,
            @Value("${ocr.service.url:}") String ocrServiceUrl) {
        this.jwtSecret = jwtSecret;
        this.jwtExpiration = jwtExpiration;
        this.jwtRefreshExpiration = jwtRefreshExpiration;
        this.mongoDatabase = mongoDatabase;
        this.aiServiceUrl = aiServiceUrl;
        this.ocrServiceUrl = ocrServiceUrl;
    }

    @Override
    public void afterPropertiesSet() {
        validate();
    }

    public void validate() {
        List<String> errors = new ArrayList<>();

        if (jwtSecret == null || jwtSecret.isBlank()) {
            errors.add("jwt.secret (JWT_SECRET) must be set and non-blank.");
        } else if (jwtSecret.getBytes(StandardCharsets.UTF_8).length < MIN_JWT_SECRET_BYTES) {
            errors.add("jwt.secret (JWT_SECRET) must be at least " + MIN_JWT_SECRET_BYTES + " bytes long.");
        }

        if (jwtExpiration <= 0) {
            errors.add("jwt.expiration (JWT_EXPIRATION) must be greater than 0 milliseconds.");
        }

        if (jwtRefreshExpiration <= 0) {
            errors.add("jwt.refresh-expiration (JWT_REFRESH_EXPIRATION) must be greater than 0 milliseconds.");
        } else if (jwtExpiration > 0 && jwtRefreshExpiration <= jwtExpiration) {
            errors.add("jwt.refresh-expiration must be greater than jwt.expiration.");
        }

        if (mongoDatabase == null || mongoDatabase.isBlank()) {
            errors.add("spring.data.mongodb.database (MONGODB_DATABASE) must be non-blank.");
        }

        validateHttpUrl("ai.service.url (AI_SERVICE_URL)", aiServiceUrl, errors);
        validateHttpUrl("ocr.service.url (OCR_SERVICE_URL)", ocrServiceUrl, errors);

        if (!errors.isEmpty()) {
            String message = "Invalid MedAssist backend configuration:\n - " + String.join("\n - ", errors);
            throw new IllegalStateException(message);
        }

        log.info("Backend startup environment configuration validated successfully (database={})", mongoDatabase);
    }

    private void validateHttpUrl(String name, String value, List<String> errors) {
        if (value == null || value.isBlank()) {
            errors.add(name + " must be set to a valid http:// or https:// URL.");
            return;
        }
        try {
            URI uri = URI.create(value.trim());
            String scheme = uri.getScheme();
            if (scheme == null || (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme))
                    || uri.getHost() == null || uri.getHost().isBlank()) {
                errors.add(name + " must be a valid http:// or https:// URL with a hostname.");
            }
        } catch (IllegalArgumentException ex) {
            errors.add(name + " is not a valid URI.");
        }
    }
}
