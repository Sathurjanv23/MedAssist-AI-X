package com.medassist.ai.service;

import com.medassist.ai.repository.ChatRepository;
import com.medassist.report.model.MedicalReport;
import com.medassist.report.repository.MedicalReportRepository;
import com.medassist.user.repository.UserRepository;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AIServiceUnavailableTest {

    @Test
    void parseAnalysisResult_whenModelReturnsNullOrEmpty_neverDefaultsToLow() {
        OllamaClient ollamaClient = mock(OllamaClient.class);
        when(ollamaClient.generate(anyString())).thenThrow(new RuntimeException("Ollama unreachable"));

        AIService service = new AIService(
                ollamaClient,
                mock(ContextBuilder.class),
                new SafetyGuard(),
                mock(ChatRepository.class),
                mock(MedicalReportRepository.class),
                mock(UserRepository.class));

        MedicalReport.AnalysisResult result = service.parseAnalysisResult(null);
        assertNotNull(result);
        assertEquals("UNKNOWN", result.getRiskLevel());
        assertNotEquals("LOW", result.getRiskLevel());
    }
}
