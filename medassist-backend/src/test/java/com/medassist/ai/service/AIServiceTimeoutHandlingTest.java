package com.medassist.ai.service;

import com.medassist.ai.repository.ChatRepository;
import com.medassist.report.model.MedicalReport;
import com.medassist.report.repository.MedicalReportRepository;
import com.medassist.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AIServiceTimeoutHandlingTest {

    @Test
    void analyzeReportReturnsUnavailableWhenOllamaThrowsTimeout() throws Exception {
        OllamaClient ollamaClient = mock(OllamaClient.class);
        ContextBuilder contextBuilder = mock(ContextBuilder.class);

        when(contextBuilder.buildUserContext("user-1")).thenReturn("Age: 30");
        when(ollamaClient.generate(anyString(), anyString()))
                .thenThrow(new RuntimeException("Read timed out"));

        AIService aiService = new AIService(
                ollamaClient,
                contextBuilder,
                new SafetyGuard(),
                mock(ChatRepository.class),
                mock(MedicalReportRepository.class),
                mock(UserRepository.class));
        ReflectionTestUtils.setField(aiService, "medicalModel", "meditron");

        CompletableFuture<MedicalReport.AnalysisResult> future =
                aiService.analyzeReport("Hemoglobin: 13.8 g/dL", "user-1");
        MedicalReport.AnalysisResult result = future.get();

        assertNotNull(result);
        assertEquals("UNAVAILABLE", result.getRiskLevel());
        assertNotNull(result.getSummary());
        assertEquals("meditron", result.getAiModel());
        assertNotNull(result.getAnalyzedAt());
    }
}
