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

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReportOwnershipAndDeletionTest {

    @Test
    void getAndDeleteReport_enforcesOwnershipAndCleansUpStorage() {
        MedicalReportRepository repo = mock(MedicalReportRepository.class);
        S3StorageService storage = mock(S3StorageService.class);
        ReportServiceImpl service = new ReportServiceImpl(
                repo, storage, mock(AIService.class), mock(TimelineService.class), mock(OcrService.class));

        MedicalReport report = MedicalReport.builder()
                .id("rep-1")
                .userId("owner-1")
                .fileUrl("s3://bucket/owner-1/rep-1.pdf")
                .status("COMPLETED")
                .build();

        when(repo.findByIdAndUserId("rep-1", "owner-1")).thenReturn(Optional.of(report));
        when(repo.findByIdAndUserId("rep-1", "other-2")).thenReturn(Optional.empty());

        // Non-owner cannot read or delete
        assertThrows(ResourceNotFoundException.class, () -> service.getReportById("other-2", "rep-1"));
        assertThrows(ResourceNotFoundException.class, () -> service.deleteReport("other-2", "rep-1"));
        verify(storage, never()).deleteFile("s3://bucket/owner-1/rep-1.pdf");
        verify(repo, never()).delete(report);

        // Owner can delete and storage is cleaned up
        service.deleteReport("owner-1", "rep-1");
        verify(storage).deleteFile("s3://bucket/owner-1/rep-1.pdf");
        verify(repo).delete(report);
    }
}
