package com.medassist.health.service.impl;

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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class HealthTwinServiceTest {

    private HealthServiceImpl createService(HealthDataRepository repo) {
        return new HealthServiceImpl(
                repo,
                mock(MedicalProfileRepository.class),
                mock(MedicalReportRepository.class),
                mock(MedicineRepository.class)
        );
    }

    @Test
    void getHealthTwinReturnsEmptyResponseWhenNoDataExists() {
        HealthDataRepository repo = mock(HealthDataRepository.class);
        when(repo.findByUserId("user-1")).thenReturn(Optional.empty());

        HealthServiceImpl service = createService(repo);
        HealthTwinResponse response = service.getHealthTwin("user-1");

        assertNotNull(response);
        assertNull(response.getHealthScore());
    }

    @Test
    void recalculateHealthScoreComputesBoundedScoreWhenMetricsPresent() {
        HealthDataRepository repo = mock(HealthDataRepository.class);
        HealthData data = HealthData.builder()
                .userId("user-1")
                .sleepData(HealthData.SleepData.builder().avgHoursPerNight(7.5).build())
                .activityData(HealthData.ActivityData.builder().stepsPerDay(9000).build())
                .build();

        when(repo.findByUserId("user-1")).thenReturn(Optional.of(data));
        when(repo.save(any(HealthData.class))).thenAnswer(inv -> inv.getArgument(0));

        HealthServiceImpl service = createService(repo);
        service.recalculateHealthScore("user-1");

        verify(repo).save(data);
        assertNotNull(data.getHealthScore());
        assertTrue(data.getHealthScore() >= 0 && data.getHealthScore() <= 100);
        assertEquals(data.getHealthScore(), service.getHealthTwin("user-1").getHealthScore());
    }
}
