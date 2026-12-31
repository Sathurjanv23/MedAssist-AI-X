package com.medassist.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Enforces production-only security invariants at startup so insecure
 * development/example defaults cannot accidentally run in production.
 */
@Slf4j
@Component
@Profile("prod")
public class ProductionProfileValidator implements InitializingBean {

    private static final int MIN_PROD_JWT_SECRET_BYTES = 64;
    private static final List<String> FORBIDDEN_SECRET_MARKERS = List.of(
            "development_mode_only",
            "your-super-secret",
            "test-jwt-secret",
            "changeme",
            "default"
    );
    private static final List<String> FORBIDDEN_AWS_DEFAULTS = List.of(
            "test",
            "minioaccess",
            "miniosecret",
            "your-aws-access-key-id",
            "your-aws-secret-access-key"
    );

    private final String jwtSecret;
    private final String mongoUri;
    private final String awsAccessKey;
    private final String awsSecretKey;
    private final boolean swaggerUiEnabled;

    public ProductionProfileValidator(
            @Value("${jwt.secret:}") String jwtSecret,
            @Value("${spring.data.mongodb.uri:}") String mongoUri,
            @Value("${aws.access-key:}") String awsAccessKey,
            @Value("${aws.secret-key:}") String awsSecretKey,
            @Value("${springdoc.swagger-ui.enabled:false}") boolean swaggerUiEnabled) {
        this.jwtSecret = jwtSecret;
        this.mongoUri = mongoUri;
        this.awsAccessKey = awsAccessKey;
        this.awsSecretKey = awsSecretKey;
        this.swaggerUiEnabled = swaggerUiEnabled;
    }

    @Override
    public void afterPropertiesSet() {
        validate();
    }

    public void validate() {
        List<String> violations = new ArrayList<>();

        if (jwtSecret == null || jwtSecret.getBytes(StandardCharsets.UTF_8).length < MIN_PROD_JWT_SECRET_BYTES) {
            violations.add("Production jwt.secret must be at least 64 bytes (512 bits for HS512).");
        } else {
            String lowerSecret = jwtSecret.toLowerCase(Locale.ROOT);
            for (String marker : FORBIDDEN_SECRET_MARKERS) {
                if (lowerSecret.contains(marker)) {
                    violations.add("Production jwt.secret must not use a development, test, or placeholder value.");
                    break;
                }
            }
        }

        if (mongoUri == null || mongoUri.isBlank()) {
            violations.add("Production spring.data.mongodb.uri must be explicitly configured.");
        } else {
            String lowerUri = mongoUri.toLowerCase(Locale.ROOT);
            if (lowerUri.contains("localhost") || lowerUri.contains("127.0.0.1")) {
                violations.add("Production spring.data.mongodb.uri must not point to localhost/127.0.0.1.");
            }
        }

        if (isForbiddenAwsValue(awsAccessKey) || isForbiddenAwsValue(awsSecretKey)) {
            violations.add("Production AWS credentials must not use development/placeholder defaults.");
        }

        if (swaggerUiEnabled) {
            violations.add("springdoc.swagger-ui.enabled must be false in production.");
        }

        if (!violations.isEmpty()) {
            throw new IllegalStateException(
                    "Insecure production configuration rejected:\n - " + String.join("\n - ", violations));
        }

        log.info("Production profile security invariants verified.");
    }

    private boolean isForbiddenAwsValue(String value) {
        if (value == null || value.isBlank()) {
            return false;
        }
        return FORBIDDEN_AWS_DEFAULTS.contains(value.trim().toLowerCase(Locale.ROOT));
    }
}
