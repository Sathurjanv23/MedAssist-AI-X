package com.medassist.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Graceful Shutdown Configuration Tests")
class GracefulShutdownConfigTest {

    @Test
    @DisplayName("application.properties enables graceful HTTP and scheduler shutdown")
    void shouldEnableGracefulShutdown() throws IOException {
        Properties props = new Properties();
        try (InputStream in = new ClassPathResource("application.properties").getInputStream()) {
            props.load(in);
        }

        assertThat(props.getProperty("server.shutdown")).isEqualTo("graceful");
        assertThat(props.getProperty("spring.lifecycle.timeout-per-shutdown-phase")).isEqualTo("30s");
        assertThat(props.getProperty("spring.task.scheduling.shutdown.await-termination")).isEqualTo("true");
        assertThat(props.getProperty("spring.task.scheduling.shutdown.await-termination-period")).isEqualTo("30s");
    }
}
