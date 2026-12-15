package com.medassist.report.service.impl;

import com.medassist.ai.service.AIService;
import com.medassist.common.exception.FileException;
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
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReportOwnershipAndDeletionTest {

    @Test
    void getAndDeleteReport_enforcesOwnershipAndDeletesExtractedS3Key() {
        MedicalReportRepository repo = mock(MedicalReportRepository.class);
        S3StorageService storage = mock(S3StorageService.class);
        when(storage.extractStorageKey(anyString(), anyString())).thenCallRealMethod();

        ReportServiceImpl service = new ReportServiceImpl(
                repo, storage, mock(AIService.class), mock(TimelineService.class), mock(OcrService.class));

        String presignedUrl = "https://medassist-bucket.s3.us-east-1.amazonaws.com/reports/owner-1/rep-1.pdf?X-Amz-Signature=abc";
        MedicalReport report = MedicalReport.builder()
                .id("rep-1")
                .userId("owner-1")
                .fileUrl(presignedUrl)
                .status("COMPLETED")
                .build();

        when(repo.findByIdAndUserId("rep-1", "owner-1")).thenReturn(Optional.of(report));
        when(repo.findByIdAndUserId("rep-1", "other-2")).thenReturn(Optional.empty());

        // Non-owner cannot read or delete
        assertThrows(ResourceNotFoundException.class, () -> service.getReportById("other-2", "rep-1"));
        assertThrows(ResourceNotFoundException.class, () -> service.deleteReport("other-2", "rep-1"));
        verify(storage, never()).deleteFile(anyString());
        verify(repo, never()).delete(report);

        // Owner can delete and extracted S3 key (not presigned URL) is passed to deleteFile
        service.deleteReport("owner-1", "rep-1");
        verify(storage).deleteFile("reports/owner-1/rep-1.pdf");
        verify(repo).delete(report);
    }

    @Test
    void deleteReport_whenStorageFails_preservesReportRecordAndRejectsForeignKey() {
        MedicalReportRepository repo = mock(MedicalReportRepository.class);
        S3StorageService storage = mock(S3StorageService.class);
        when(storage.extractStorageKey(anyString(), anyString())).thenCallRealMethod();

        ReportServiceImpl service = new ReportServiceImpl(
                repo, storage, mock(AIService.class), mock(TimelineService.class), mock(OcrService.class));

        MedicalReport report = MedicalReport.builder()
                .id("rep-2")
                .userId("owner-1")
                .storageKey("reports/owner-1/rep-2.pdf")
                .status("COMPLETED")
                .build();
        when(repo.findByIdAndUserId("rep-2", "owner-1")).thenReturn(Optional.of(report));
        doThrow(new FileException("S3 unavailable")).when(storage).deleteFile("reports/owner-1/rep-2.pdf");

        assertThrows(FileException.class, () -> service.deleteReport("owner-1", "rep-2"));
        verify(repo, never()).delete(report);

        assertEquals("reports/owner-1/rep-2.pdf",
                storage.extractStorageKey("reports/owner-1/rep-2.pdf", "owner-1"));
        assertThrows(FileException.class,
                () -> storage.extractStorageKey("reports/other-user/secret.pdf", "owner-1"));
    }
}
