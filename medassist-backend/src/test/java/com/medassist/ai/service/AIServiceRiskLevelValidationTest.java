package com.medassist.ai.service;

import com.medassist.ai.repository.ChatRepository;
import com.medassist.report.model.MedicalReport;
import com.medassist.report.repository.MedicalReportRepository;
import com.medassist.user.repository.UserRepository;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

class AIServiceRiskLevelValidationTest {

    private AIService createService() {
        return new AIService(
                mock(OllamaClient.class),
                mock(ContextBuilder.class),
                new SafetyGuard(),
                mock(ChatRepository.class),
                mock(MedicalReportRepository.class),
                mock(UserRepository.class));
    }

    @Test
    void parseAnalysisResultNormalizesUnrecognizedRiskLevelToUnknown() {
        AIService service = createService();
        String json = """
                {
                  "summary": "Lab values reviewed.",
                  "riskLevel": "NORMAL_SAFE",
                  "keyFindings": ["Hemoglobin within range"],
                  "recommendations": ["Follow up"],
                  "doctorQuestions": ["Any concerns?"]
                }
                """;

        MedicalReport.AnalysisResult result = service.parseAnalysisResult(json);
        assertEquals("UNKNOWN", result.getRiskLevel());
    }

    @Test
    void parseAnalysisResultPreservesValidRiskLevel() {
        AIService service = createService();
        String json = """
                {
                  "summary": "Elevated glucose.",
                  "riskLevel": "high",
                  "keyFindings": ["Glucose 210 mg/dL"],
                  "recommendations": ["Consult doctor"],
                  "doctorQuestions": ["Should I test A1C?"]
                }
                """;

        MedicalReport.AnalysisResult result = service.parseAnalysisResult(json);
        assertEquals("HIGH", result.getRiskLevel());
    }
}
