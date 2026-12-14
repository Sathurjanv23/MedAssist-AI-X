package com.medassist.report.service.impl;

import com.medassist.ai.service.AIService;
import com.medassist.common.exception.BadRequestException;
import com.medassist.health.service.TimelineService;
import com.medassist.ocr.service.OcrService;
import com.medassist.report.repository.MedicalReportRepository;
import com.medassist.storage.service.S3StorageService;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

class ReportUploadValidationTest {

    @Test
    void uploadAndProcess_rejectsEmptyOrUnsupportedFilesBeforeStorage() {
        S3StorageService storage = mock(S3StorageService.class);
        MedicalReportRepository repo = mock(MedicalReportRepository.class);
        ReportServiceImpl service = new ReportServiceImpl(
                repo, storage, mock(AIService.class), mock(TimelineService.class), mock(OcrService.class));

        MockMultipartFile emptyFile = new MockMultipartFile(
                "file", "empty.pdf", "application/pdf", new byte[0]);
        assertThrows(BadRequestException.class, () -> service.uploadAndProcess("u1", emptyFile, "LAB"));

        MockMultipartFile badType = new MockMultipartFile(
                "file", "malware.exe", "application/x-msdownload", "MZ".getBytes());
        assertThrows(BadRequestException.class, () -> service.uploadAndProcess("u1", badType, "LAB"));

        verifyNoInteractions(storage);
        verifyNoInteractions(repo);
    }
}
