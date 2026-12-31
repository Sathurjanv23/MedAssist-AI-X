package com.medassist.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Development Profile Configuration Tests")
class DevProfileConfigTest {

    @Test
    @DisplayName("application-dev.properties uses safe local defaults and aligned OCR port 5001")
    void shouldUseSafeLocalDefaults() throws IOException {
        Properties props = new Properties();
        try (InputStream in = new ClassPathResource("application-dev.properties").getInputStream()) {
            props.load(in);
        }

        assertThat(props.getProperty("spring.data.mongodb.uri"))
                .contains("localhost:27017")
                .contains("medassist_dev");
        assertThat(props.getProperty("ocr.service.url"))
                .contains("OCR_SERVICE_URL")
                .contains("5001");
        assertThat(props.getProperty("spring.cache.type")).contains("simple");
        assertThat(props.getProperty("spring.mail.host")).contains("localhost");
        assertThat(props.getProperty("springdoc.swagger-ui.enabled")).isEqualTo("true");
    }
}
