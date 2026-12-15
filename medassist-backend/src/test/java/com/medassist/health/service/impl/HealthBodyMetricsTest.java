package com.medassist.health.service.impl;

import com.medassist.common.exception.BadRequestException;
import com.medassist.health.dto.response.HealthTwinResponse;
import com.medassist.health.model.HealthData;
import com.medassist.health.repository.HealthDataRepository;
import com.medassist.medicine.repository.MedicineRepository;
import com.medassist.report.repository.MedicalReportRepository;
import com.medassist.user.repository.MedicalProfileRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class HealthBodyMetricsTest {

    private HealthServiceImpl createService(HealthDataRepository repo) {
        return new HealthServiceImpl(
                repo,
                mock(MedicalProfileRepository.class),
                mock(MedicalReportRepository.class),
                mock(MedicineRepository.class)
        );
    }

    @Test
    void updateHealthDataRejectsInvalidWeightOrHeight() {
        HealthDataRepository repo = mock(HealthDataRepository.class);
        when(repo.findByUserId("user-1")).thenReturn(Optional.empty());
        HealthServiceImpl service = createService(repo);

        assertThrows(BadRequestException.class, () -> service.updateHealthData("user-1",
                HealthData.builder().bodyMetrics(HealthData.BodyMetrics.builder().weightKg(-5.0).build()).build()));
        assertThrows(BadRequestException.class, () -> service.updateHealthData("user-1",
                HealthData.builder().bodyMetrics(HealthData.BodyMetrics.builder().heightCm(350.0).build()).build()));
    }

    @Test
    void updateHealthDataPersistsBodyMetricsAndComputesBmiInTwinResponse() {
        HealthDataRepository repo = mock(HealthDataRepository.class);
        HealthData holder = HealthData.builder().userId("user-1").build();
        when(repo.findByUserId("user-1")).thenReturn(Optional.of(holder));
        when(repo.save(any(HealthData.class))).thenAnswer(inv -> inv.getArgument(0));

        HealthServiceImpl service = createService(repo);
        service.updateHealthData("user-1", HealthData.builder()
                .bodyMetrics(HealthData.BodyMetrics.builder().weightKg(70.0).heightCm(175.0).build())
                .build());

        HealthTwinResponse twin = service.getHealthTwin("user-1");
        assertNotNull(twin.getBodyMetrics());
        assertEquals(70.0, twin.getBodyMetrics().getWeightKg());
        assertEquals(175.0, twin.getBodyMetrics().getHeightCm());
        assertEquals(22.9, twin.getBodyMetrics().getBmi());
    }
}
