package com.medassist.ai.service;

import com.medassist.ai.repository.ChatRepository;
import com.medassist.report.model.MedicalReport;
import com.medassist.report.repository.MedicalReportRepository;
import com.medassist.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AIServiceReportSafetyGuardTest {

    @Test
    void analyzeReportAppliesSafetyGuardDisclaimerToSummary() throws Exception {
        OllamaClient ollamaClient = mock(OllamaClient.class);
        ContextBuilder contextBuilder = mock(ContextBuilder.class);
        when(contextBuilder.buildUserContext("user-1")).thenReturn("Age: 30");
        when(ollamaClient.generate(anyString(), anyString())).thenReturn("""
                {
                  "summary": "Hemoglobin is slightly below reference range.",
                  "riskLevel": "LOW",
                  "keyFindings": ["Hemoglobin 11.8 g/dL"],
                  "recommendations": ["Eat iron-rich foods"],
                  "doctorQuestions": ["Do I need iron supplements?"]
                }
                """);

        AIService aiService = new AIService(
                ollamaClient,
                contextBuilder,
                new SafetyGuard(),
                mock(ChatRepository.class),
                mock(MedicalReportRepository.class),
                mock(UserRepository.class));
        ReflectionTestUtils.setField(aiService, "medicalModel", "meditron");

        MedicalReport.AnalysisResult result = aiService.analyzeReport("Hemoglobin: 11.8 g/dL", "user-1").get();
        assertNotNull(result);
        assertNotNull(result.getSummary());
        assertTrue(result.getSummary().contains("healthcare professional")
                || result.getSummary().contains("medical advice")
                || result.getSummary().contains("Disclaimer"));
    }
}
