package com.medassist.integration;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Shared base class for reproducible backend service integration tests running
 * against the isolated {@code test} profile (never production services).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = "management.health.mail.enabled=false")
public abstract class AbstractIntegrationTest {

    @Autowired
    protected MockMvc mockMvc;
}
