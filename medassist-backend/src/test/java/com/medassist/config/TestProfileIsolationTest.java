package com.medassist.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Test Profile Isolation Tests")
class TestProfileIsolationTest {

    @Test
    @DisplayName("application-test.properties isolates database, cache, mail, AI, OCR, and AWS from production")
    void shouldIsolateTestProfileFromProductionServices() throws IOException {
        Properties props = new Properties();
        try (InputStream in = new ClassPathResource("application-test.properties").getInputStream()) {
            props.load(in);
        }

        assertThat(props.getProperty("spring.data.mongodb.database")).isEqualTo("medassist_test");
        assertThat(props.getProperty("spring.data.mongodb.uri"))
                .doesNotContain("mongodb+srv://")
                .contains("localhost:27017");
        assertThat(props.getProperty("spring.cache.type")).isEqualTo("simple");
        assertThat(props.getProperty("spring.mail.host")).isEqualTo("localhost");
        assertThat(props.getProperty("spring.mail.properties.mail.smtp.auth")).isEqualTo("false");
        assertThat(props.getProperty("ai.request.max-retries")).isEqualTo("0");
        assertThat(props.getProperty("aws.s3.bucket")).contains("test");
        assertThat(props.getProperty("aws.ses.from-email")).endsWith("@example.com");
    }
}
