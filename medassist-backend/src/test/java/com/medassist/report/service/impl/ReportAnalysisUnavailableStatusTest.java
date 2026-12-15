package com.medassist.report.service.impl;

import com.medassist.ai.service.AIService;
import com.medassist.report.dto.response.ReportResponse;
import com.medassist.report.model.MedicalReport;
import com.medassist.report.repository.MedicalReportRepository;
import com.medassist.storage.service.S3StorageService;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ReportAnalysisUnavailableStatusTest {

    @Test
    void analyzeReportAsyncMarksFailedWhenAiReturnsUnavailable() throws Exception {
        MedicalReportRepository reportRepository = mock(MedicalReportRepository.class);
        S3StorageService s3StorageService = mock(S3StorageService.class);
        AIService aiService = mock(AIService.class);

        MedicalReport report = MedicalReport.builder()
                .id("rep-1")
                .userId("user-1")
                .extractedText("Hemoglobin: 13.5 g/dL")
                .status("PROCESSING")
                .build();

        when(reportRepository.findByIdAndUserId("rep-1", "user-1")).thenReturn(Optional.of(report));
        when(reportRepository.save(any(MedicalReport.class))).thenAnswer(inv -> inv.getArgument(0));
        when(aiService.analyzeReport(anyString(), anyString())).thenReturn(
                CompletableFuture.completedFuture(
                        MedicalReport.AnalysisResult.builder()
                                .riskLevel("UNAVAILABLE")
                                .summary("AI analysis is temporarily unavailable.")
                                .build()
                )
        );

        ReportServiceImpl service = new ReportServiceImpl(
                reportRepository,
                s3StorageService,
                aiService,
                null,
                null
        );

        ReportResponse response = service.analyzeReportAsync("rep-1", "user-1").get();
        assertEquals("FAILED", response.getStatus());
        assertNotEquals("COMPLETED", response.getStatus());
    }
}
