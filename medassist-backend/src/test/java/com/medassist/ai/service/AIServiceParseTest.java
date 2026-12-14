package com.medassist.ai.service;

import com.medassist.ai.repository.ChatRepository;
import com.medassist.report.model.MedicalReport;
import com.medassist.report.repository.MedicalReportRepository;
import com.medassist.user.repository.UserRepository;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;

class AIServiceParseTest {

    private final AIService aiService = new AIService(
            mock(OllamaClient.class),
            mock(ContextBuilder.class),
            mock(SafetyGuard.class),
            mock(ChatRepository.class),
            mock(MedicalReportRepository.class),
            mock(UserRepository.class)
    );

    @Test
    void parseAnalysisResult_parsesValidJsonWithHighRisk() {
        String json = """
                {
                  "summary": "Elevated glucose observed.",
                  "keyFindings": ["Fasting glucose 140 mg/dL"],
                  "riskLevel": "HIGH",
                  "recommendations": ["Schedule follow-up"],
                  "doctorQuestions": ["Should I repeat fasting labs?"]
                }
                """;

        MedicalReport.AnalysisResult result = aiService.parseAnalysisResult(json);

        assertNotNull(result);
        assertEquals("HIGH", result.getRiskLevel());
        assertEquals("Elevated glucose observed.", result.getSummary());
        assertEquals(List.of("Fasting glucose 140 mg/dL"), result.getKeyFindings());
        assertEquals(List.of("Schedule follow-up"), result.getRecommendations());
        assertEquals(List.of("Should I repeat fasting labs?"), result.getDoctorQuestions());
    }

    @Test
    void parseAnalysisResult_handlesFencedJsonAndMissingRiskAsUnknown() {
        String fenced = """
                ```json
                {
                  "summary": "Partial report.",
                  "keyFindings": ["Hemoglobin 12.1 g/dL"]
                }
                ```
                """;

        MedicalReport.AnalysisResult result = aiService.parseAnalysisResult(fenced);

        assertEquals("UNKNOWN", result.getRiskLevel());
        assertNotEquals("LOW", result.getRiskLevel());
        assertEquals(List.of("Hemoglobin 12.1 g/dL"), result.getKeyFindings());
    }

    @Test
    void parseAnalysisResult_malformedOrEmptyNeverDefaultsToLow() {
        MedicalReport.AnalysisResult empty = aiService.parseAnalysisResult("   ");
        assertEquals("UNKNOWN", empty.getRiskLevel());
        assertNotEquals("LOW", empty.getRiskLevel());

        MedicalReport.AnalysisResult malformed = aiService.parseAnalysisResult("not valid json");
        assertEquals("UNKNOWN", malformed.getRiskLevel());
        assertNotEquals("LOW", malformed.getRiskLevel());
        assertEquals("not valid json", malformed.getSummary());
    }
}
