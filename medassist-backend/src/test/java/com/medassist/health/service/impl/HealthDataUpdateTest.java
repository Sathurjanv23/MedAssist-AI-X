package com.medassist.health.service.impl;

import com.medassist.common.exception.BadRequestException;
import com.medassist.health.model.HealthData;
import com.medassist.health.repository.HealthDataRepository;
import com.medassist.medicine.repository.MedicineRepository;
import com.medassist.report.repository.MedicalReportRepository;
import com.medassist.user.repository.MedicalProfileRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class HealthDataUpdateTest {

    private HealthServiceImpl createService(HealthDataRepository repo) {
        return new HealthServiceImpl(
                repo,
                mock(MedicalProfileRepository.class),
                mock(MedicalReportRepository.class),
                mock(MedicineRepository.class)
        );
    }

    @Test
    void updateHealthDataRejectsNullOrEmptyPayload() {
        HealthDataRepository repo = mock(HealthDataRepository.class);
        HealthServiceImpl service = createService(repo);

        assertThrows(BadRequestException.class, () -> service.updateHealthData("user-1", null));
        assertThrows(BadRequestException.class,
                () -> service.updateHealthData("user-1", HealthData.builder().build()));
    }

    @Test
    void updateHealthDataPersistsMetricsAndRecalculatesScore() {
        HealthDataRepository repo = mock(HealthDataRepository.class);
        when(repo.findByUserId("user-1")).thenReturn(Optional.empty());
        when(repo.save(any(HealthData.class))).thenAnswer(inv -> inv.getArgument(0));

        HealthServiceImpl service = createService(repo);
        HealthData input = HealthData.builder()
                .sleepData(HealthData.SleepData.builder().avgHoursPerNight(8.0).build())
                .build();

        HealthData saved = service.updateHealthData("user-1", input);
        verify(repo).save(any(HealthData.class));
        assertNotNull(saved.getHealthScore());
    }
}
