package com.medassist.ai.service;

import com.medassist.ai.repository.ChatRepository;
import com.medassist.report.model.MedicalReport;
import com.medassist.report.repository.MedicalReportRepository;
import com.medassist.user.repository.UserRepository;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;

class AIServiceLabValuesParsingTest {

    @Test
    void parseAnalysisResultPreservesStructuredLabValues() {
        AIService service = new AIService(
                mock(OllamaClient.class),
                mock(ContextBuilder.class),
                new SafetyGuard(),
                mock(ChatRepository.class),
                mock(MedicalReportRepository.class),
                mock(UserRepository.class));

        String json = """
                {
                  "summary": "Hemoglobin is slightly low.",
                  "riskLevel": "LOW",
                  "keyFindings": ["Hemoglobin 11.8 g/dL"],
                  "recommendations": ["Follow up with physician"],
                  "doctorQuestions": ["Should I retest in 3 months?"],
                  "labValues": [
                    {
                      "name": "Hemoglobin",
                      "value": "11.8",
                      "unit": "g/dL",
                      "referenceRange": "13.5-17.5",
                      "status": "low"
                    },
                    {
                      "name": "",
                      "value": "100"
                    }
                  ]
                }
                """;

        MedicalReport.AnalysisResult result = service.parseAnalysisResult(json);
        assertNotNull(result.getLabValues());
        assertEquals(1, result.getLabValues().size());
        MedicalReport.LabValue lab = result.getLabValues().get(0);
        assertEquals("Hemoglobin", lab.getName());
        assertEquals("11.8", lab.getValue());
        assertEquals("g/dL", lab.getUnit());
        assertEquals("13.5-17.5", lab.getReferenceRange());
        assertEquals("LOW", lab.getStatus());
    }
}
