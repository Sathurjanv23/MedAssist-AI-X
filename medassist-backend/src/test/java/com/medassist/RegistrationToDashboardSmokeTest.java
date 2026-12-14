package com.medassist;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RegistrationToDashboardSmokeTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void registrationToDashboard_happyPathAndAuthGuards() throws Exception {
        // F01-102: Unauthenticated dashboard/health-twin access is denied
        mockMvc.perform(get("/api/health/twin"))
                .andExpect(status().isUnauthorized());

        // F01-101: Malformed registration input is rejected
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Test\",\"lastName\":\"User\",\"email\":\"not-an-email\",\"password\":\"SecurePass1@\",\"gender\":\"MALE\"}"))
                .andExpect(status().isBadRequest());

        // F01-100: Synthetic registration -> authenticated dashboard/health-twin fetch
        String uniqueEmail = "smoke-" + UUID.randomUUID() + "@example.com";
        String registerPayload = String.format(
                "{\"firstName\":\"Smoke\",\"lastName\":\"Tester\",\"email\":\"%s\",\"password\":\"SecurePass1@\",\"gender\":\"FEMALE\"}",
                uniqueEmail);

        MvcResult regResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerPayload))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode regJson = objectMapper.readTree(regResult.getResponse().getContentAsString());
        String accessToken = regJson.path("data").path("accessToken").asText();
        assertNotNull(accessToken);
        assertFalse(accessToken.isBlank());

        mockMvc.perform(get("/api/health/twin")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk());
    }
}
