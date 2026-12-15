package com.medassist.report.service.impl;

import com.medassist.ai.service.AIService;
import com.medassist.common.exception.ResourceNotFoundException;
import com.medassist.health.service.TimelineService;
import com.medassist.ocr.service.OcrService;
import com.medassist.report.model.MedicalReport;
import com.medassist.report.repository.MedicalReportRepository;
import com.medassist.storage.service.S3StorageService;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ReportProcessingStatusTest {

    @Test
    void getProcessingStatus_returnsStatusForOwnerAndDeniesOtherUsers() {
        MedicalReportRepository repo = mock(MedicalReportRepository.class);
        S3StorageService storage = mock(S3StorageService.class);
        ReportServiceImpl service = new ReportServiceImpl(
                repo, storage, mock(AIService.class), mock(TimelineService.class), mock(OcrService.class));

        MedicalReport report = MedicalReport.builder()
                .id("rep-status-1")
                .userId("owner-1")
                .storageKey("reports/owner-1/rep-status-1.pdf")
                .status("PROCESSING")
                .build();

        when(repo.findByIdAndUserId("rep-status-1", "owner-1")).thenReturn(Optional.of(report));
        when(repo.findByIdAndUserId("rep-status-1", "other-2")).thenReturn(Optional.empty());
        when(storage.generateSignedUrl("reports/owner-1/rep-status-1.pdf"))
                .thenReturn("https://medassist-bucket.s3.amazonaws.com/reports/owner-1/rep-status-1.pdf?sig=1");

        var response = service.getProcessingStatus("owner-1", "rep-status-1");
        assertEquals("PROCESSING", response.getStatus());

        assertThrows(ResourceNotFoundException.class,
                () -> service.getProcessingStatus("other-2", "rep-status-1"));
    }
}
