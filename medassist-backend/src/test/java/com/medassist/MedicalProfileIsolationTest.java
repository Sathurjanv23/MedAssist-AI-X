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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MedicalProfileIsolationTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void profileAccess_isIsolatedPerAuthenticatedUser() throws Exception {
        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized());

        String emailA = "profile-a-" + UUID.randomUUID() + "@example.com";
        String emailB = "profile-b-" + UUID.randomUUID() + "@example.com";

        String tokenA = registerAndGetToken(emailA, "Alice");
        String tokenB = registerAndGetToken(emailB, "Bob");

        MvcResult resA = mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andReturn();
        MvcResult resB = mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andReturn();

        String returnedEmailA = objectMapper.readTree(resA.getResponse().getContentAsString())
                .path("data").path("email").asText();
        String returnedEmailB = objectMapper.readTree(resB.getResponse().getContentAsString())
                .path("data").path("email").asText();

        assertEquals(emailA, returnedEmailA);
        assertEquals(emailB, returnedEmailB);
        assertNotEquals(returnedEmailA, returnedEmailB);
    }

    private String registerAndGetToken(String email, String firstName) throws Exception {
        String payload = String.format(
                "{\"firstName\":\"%s\",\"lastName\":\"Tester\",\"email\":\"%s\",\"password\":\"SecurePass1@\",\"gender\":\"FEMALE\"}",
                firstName, email);
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.path("data").path("accessToken").asText();
    }
}
