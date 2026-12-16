package com.medassist.health.service;

import com.medassist.health.dto.response.ReportImportCandidateResponse;
import com.medassist.report.model.MedicalReport;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ReportImportMapperTest {

    private final ReportImportMapper mapper = new ReportImportMapper();

    @Test
    void mapsSupportedMetricsConvertsUnitsAndPreservesRawValues() {
        MedicalReport.LabValue water = MedicalReport.LabValue.builder().name("Water").value("1").unit("mL").build();
        MedicalReport.LabValue height = MedicalReport.LabValue.builder().name("Height").value("1.75").unit("m").build();
        MedicalReport.LabValue sleep = MedicalReport.LabValue.builder().name("Sleep").value("90").unit("minutes").build();
        MedicalReport.LabValue steps = MedicalReport.LabValue.builder().name("Steps").value("0").unit("steps").build();

        MedicalReport report = MedicalReport.builder()
                .id("rep-1")
                .analysisResult(MedicalReport.AnalysisResult.builder()
                        .labValues(List.of(water, height, sleep, steps))
                        .build())
                .build();

        List<ReportImportCandidateResponse> result = mapper.buildCandidates(report);
        assertEquals(4, result.size());

        assertTrue(result.get(0).isSupported());
        assertEquals(0.001, result.get(0).getValue());
        assertEquals("L", result.get(0).getUnit());
        assertEquals("1", result.get(0).getRawValue());
        assertEquals("mL", result.get(0).getRawUnit());
        assertTrue(result.get(0).isDateNeedsReview());

        assertEquals(175.0, result.get(1).getValue());
        assertEquals("cm", result.get(1).getUnit());

        assertEquals(1.5, result.get(2).getValue());
        assertEquals("hrs", result.get(2).getUnit());

        assertTrue(result.get(3).isSupported());
        assertEquals(0.0, result.get(3).getValue());
    }

    @Test
    void rejectsZeroWeightFractionalStepsUnsupportedUnitsAndFlagsMissingDate() {
        MedicalReport report = MedicalReport.builder()
                .id("rep-2")
                .analysisResult(MedicalReport.AnalysisResult.builder()
                        .labValues(List.of(
                                MedicalReport.LabValue.builder().name("Weight").value("0").unit("kg").build(),
                                MedicalReport.LabValue.builder().name("Steps").value("10.5").unit("steps").build(),
                                MedicalReport.LabValue.builder().name("Weight").value("70").unit("stones").build(),
                                MedicalReport.LabValue.builder().name("Cholesterol").value("180").unit("mg/dL").build()
                        ))
                        .build())
                .build();

        List<ReportImportCandidateResponse> result = mapper.buildCandidates(report);
        assertEquals(4, result.size());
        for (ReportImportCandidateResponse c : result) {
            assertFalse(c.isSupported());
            assertTrue(c.isDateNeedsReview());
            assertNotNull(c.getReason());
        }
    }
}
