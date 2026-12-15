package com.medassist.report.service.impl;

import com.medassist.ai.service.AIService;
import com.medassist.health.service.TimelineService;
import com.medassist.ocr.service.OcrService;
import com.medassist.report.model.MedicalReport;
import com.medassist.report.repository.MedicalReportRepository;
import com.medassist.storage.service.S3StorageService;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReportPaginationAndHistoryTest {

    @Test
    void getUserReports_returnsPagedOwnerReportsWithSignedUrls() {
        MedicalReportRepository repo = mock(MedicalReportRepository.class);
        S3StorageService storage = mock(S3StorageService.class);
        ReportServiceImpl service = new ReportServiceImpl(
                repo, storage, mock(AIService.class), mock(TimelineService.class), mock(OcrService.class));

        PageRequest pageable = PageRequest.of(0, 2);
        MedicalReport r1 = MedicalReport.builder()
                .id("rep-1").userId("owner-1").storageKey("reports/owner-1/rep-1.pdf").status("COMPLETED").build();
        MedicalReport r2 = MedicalReport.builder()
                .id("rep-2").userId("owner-1").storageKey("reports/owner-1/rep-2.pdf").status("PENDING").build();

        when(repo.findByUserIdOrderByCreatedAtDesc("owner-1", pageable))
                .thenReturn(new PageImpl<>(List.of(r1, r2), pageable, 2));
        when(storage.generateSignedUrl("reports/owner-1/rep-1.pdf")).thenReturn("https://signed/1");
        when(storage.generateSignedUrl("reports/owner-1/rep-2.pdf")).thenReturn("https://signed/2");

        var page = service.getUserReports("owner-1", pageable);

        assertEquals(2, page.getContent().size());
        assertEquals("https://signed/1", page.getContent().get(0).getFileUrl());
        assertEquals("https://signed/2", page.getContent().get(1).getFileUrl());
        verify(repo).findByUserIdOrderByCreatedAtDesc("owner-1", pageable);
    }
}
