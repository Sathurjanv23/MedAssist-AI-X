package com.medassist.report.service.impl;

import com.medassist.ai.service.AIService;
import com.medassist.common.exception.FileException;
import com.medassist.common.exception.ResourceNotFoundException;
import com.medassist.health.service.TimelineService;
import com.medassist.ocr.service.OcrService;
import com.medassist.report.model.MedicalReport;
import com.medassist.report.repository.MedicalReportRepository;
import com.medassist.storage.service.S3StorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectResponse;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReportOwnershipAndDeletionTest {

    private S3Client s3Client;
    private S3StorageService realStorage;
    private MedicalReportRepository repo;
    private ReportServiceImpl service;

    @BeforeEach
    void setUp() {
        s3Client = mock(S3Client.class);
        realStorage = new S3StorageService(s3Client, mock(S3Presigner.class));
        ReflectionTestUtils.setField(realStorage, "bucketName", "medassist-bucket");
        repo = mock(MedicalReportRepository.class);
        service = new ReportServiceImpl(
                repo, realStorage, mock(AIService.class), mock(TimelineService.class), mock(OcrService.class));
    }

    @Test
    void getAndDeleteReport_enforcesOwnershipAndDeletesExtractedS3Key() {
        String presignedUrl = "https://medassist-bucket.s3.us-east-1.amazonaws.com/reports/owner-1/rep-1.pdf?X-Amz-Signature=abc";
        MedicalReport report = MedicalReport.builder()
                .id("rep-1")
                .userId("owner-1")
                .fileUrl(presignedUrl)
                .status("COMPLETED")
                .build();

        when(repo.findByIdAndUserId("rep-1", "owner-1")).thenReturn(Optional.of(report));
        when(repo.findByIdAndUserId("rep-1", "other-2")).thenReturn(Optional.empty());
        when(s3Client.deleteObject(any(DeleteObjectRequest.class)))
                .thenReturn(DeleteObjectResponse.builder().build());

        assertThrows(ResourceNotFoundException.class, () -> service.getReportById("other-2", "rep-1"));
        assertThrows(ResourceNotFoundException.class, () -> service.deleteReport("other-2", "rep-1"));
        verify(s3Client, never()).deleteObject(any(DeleteObjectRequest.class));
        verify(repo, never()).delete(report);

        service.deleteReport("owner-1", "rep-1");
        verify(s3Client).deleteObject(DeleteObjectRequest.builder()
                .bucket("medassist-bucket")
                .key("reports/owner-1/rep-1.pdf")
                .build());
        verify(repo).delete(report);
    }

    @Test
    void deleteReport_whenS3ThrowsS3ExceptionOrSdkException_preservesReportRecord() {
        MedicalReport report = MedicalReport.builder()
                .id("rep-2")
                .userId("owner-1")
                .storageKey("reports/owner-1/rep-2.pdf")
                .status("COMPLETED")
                .build();
        when(repo.findByIdAndUserId("rep-2", "owner-1")).thenReturn(Optional.of(report));

        when(s3Client.deleteObject(any(DeleteObjectRequest.class)))
                .thenThrow(S3Exception.builder().message("Access Denied").statusCode(403).build());
        assertThrows(FileException.class, () -> service.deleteReport("owner-1", "rep-2"));
        verify(repo, never()).delete(report);

        when(s3Client.deleteObject(any(DeleteObjectRequest.class)))
                .thenThrow(SdkClientException.builder().message("Connection timeout").build());
        assertThrows(FileException.class, () -> service.deleteReport("owner-1", "rep-2"));
        verify(repo, never()).delete(report);
    }

    @Test
    void extractStorageKey_validatesBucketAndPrefix() {
        assertEquals("reports/owner-1/rep-2.pdf",
                realStorage.extractStorageKey("reports/owner-1/rep-2.pdf", "owner-1"));
        assertThrows(FileException.class,
                () -> realStorage.extractStorageKey("reports/other-user/secret.pdf", "owner-1"));
        assertThrows(FileException.class,
                () -> realStorage.extractStorageKey("https://wrong-bucket.s3.amazonaws.com/reports/owner-1/rep-2.pdf", "owner-1"));
        assertThrows(FileException.class,
                () -> realStorage.extractStorageKey("s3://wrong-bucket/reports/owner-1/rep-2.pdf", "owner-1"));
        assertThrows(FileException.class,
                () -> realStorage.extractStorageKey("ftp://medassist-bucket/reports/owner-1/rep-2.pdf", "owner-1"));
        assertThrows(FileException.class,
                () -> realStorage.extractStorageKey("https://[invalid-uri/reports/owner-1/rep-2.pdf", "owner-1"));
    }

    @Test
    void deleteReport_whenStorageReferenceMissing_preservesReportRecord() {
        MedicalReport report = MedicalReport.builder()
                .id("rep-missing")
                .userId("owner-1")
                .status("COMPLETED")
                .build();
        when(repo.findByIdAndUserId("rep-missing", "owner-1")).thenReturn(Optional.of(report));

        assertThrows(FileException.class, () -> service.deleteReport("owner-1", "rep-missing"));
        verify(s3Client, never()).deleteObject(any(DeleteObjectRequest.class));
        verify(repo, never()).delete(report);
    }

    @Test
    void getReportById_generatesFreshSignedUrlFromStorageKey() {
        S3StorageService mockStorage = mock(S3StorageService.class);
        ReportServiceImpl svc = new ReportServiceImpl(
                repo, mockStorage, mock(AIService.class), mock(TimelineService.class), mock(OcrService.class));
        MedicalReport report = MedicalReport.builder()
                .id("rep-signed")
                .userId("owner-1")
                .storageKey("reports/owner-1/rep-signed.pdf")
                .status("COMPLETED")
                .build();
        when(repo.findByIdAndUserId("rep-signed", "owner-1")).thenReturn(Optional.of(report));
        when(mockStorage.generateSignedUrl("reports/owner-1/rep-signed.pdf"))
                .thenReturn("https://medassist-bucket.s3.amazonaws.com/reports/owner-1/rep-signed.pdf?X-Amz-Expires=900");

        var response = svc.getReportById("owner-1", "rep-signed");
        assertEquals("https://medassist-bucket.s3.amazonaws.com/reports/owner-1/rep-signed.pdf?X-Amz-Expires=900",
                response.getFileUrl());
        verify(mockStorage).generateSignedUrl("reports/owner-1/rep-signed.pdf");
    }
}
