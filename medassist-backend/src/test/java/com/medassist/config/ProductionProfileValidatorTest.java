package com.medassist.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Production Profile Security Validator Tests")
class ProductionProfileValidatorTest {

    private static final String STRONG_SYNTHETIC_SECRET =
            "9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08";

    @Test
    @DisplayName("Passes when production configuration satisfies all security invariants")
    void shouldPassWithValidProductionConfiguration() {
        ProductionProfileValidator validator = new ProductionProfileValidator(
                STRONG_SYNTHETIC_SECRET,
                "mongodb+srv://cluster.example.net/medassist_prod",
                "AKIAEXAMPLE000000001",
                "synthetic-prod-key-value-not-real",
                false
        );
        assertThatCode(validator::validate).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Rejects dev placeholder JWT secret, localhost MongoDB, test AWS keys, and enabled Swagger")
    void shouldRejectInsecureProductionDefaultsWithoutLeakingSecrets() {
        String devSecret = "medassist_default_jwt_secret_key_for_development_mode_only_123456789";
        ProductionProfileValidator validator = new ProductionProfileValidator(
                devSecret,
                "mongodb://localhost:27017/medassist",
                "test",
                "miniosecret",
                true
        );
        assertThatThrownBy(validator::validate)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("jwt.secret")
                .hasMessageContaining("spring.data.mongodb.uri")
                .hasMessageContaining("AWS credentials")
                .hasMessageContaining("swagger-ui")
                .hasMessageNotContaining(devSecret);
    }

    @Test
    @DisplayName("application-prod.properties disables Swagger and restricts Actuator health details")
    void shouldVerifyProdPropertiesHardening() throws IOException {
        Properties props = new Properties();
        try (InputStream in = new ClassPathResource("application-prod.properties").getInputStream()) {
            props.load(in);
        }
        assertThat(props.getProperty("springdoc.swagger-ui.enabled")).isEqualTo("false");
        assertThat(props.getProperty("springdoc.api-docs.enabled")).isEqualTo("false");
        assertThat(props.getProperty("management.endpoint.health.show-details")).isEqualTo("never");
        assertThat(props.getProperty("management.endpoint.health.show-components")).isEqualTo("never");
        assertThat(props.getProperty("server.error.include-binding-errors")).isEqualTo("never");
    }
}
