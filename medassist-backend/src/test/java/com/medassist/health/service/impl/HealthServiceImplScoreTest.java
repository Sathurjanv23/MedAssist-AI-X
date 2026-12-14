package com.medassist.health.service.impl;

import com.medassist.health.model.HealthData;
import com.medassist.health.repository.HealthDataRepository;
import com.medassist.medicine.repository.MedicineRepository;
import com.medassist.report.repository.MedicalReportRepository;
import com.medassist.user.repository.MedicalProfileRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class HealthServiceImplScoreTest {

    private HealthServiceImpl createService(HealthDataRepository healthRepo) {
        return new HealthServiceImpl(
                healthRepo,
                mock(MedicalProfileRepository.class),
                mock(MedicalReportRepository.class),
                mock(MedicineRepository.class)
        );
    }

    @Test
    void optimalSleepAndActivity_producesNormalized100AndLowRisk() {
        HealthDataRepository healthRepo = mock(HealthDataRepository.class);
        HealthData hd = HealthData.builder()
                .userId("u1")
                .sleepData(HealthData.SleepData.builder().avgHoursPerNight(8.0).build())
                .activityData(HealthData.ActivityData.builder().stepsPerDay(10000).build())
                .build();
        when(healthRepo.findByUserId("u1")).thenReturn(Optional.of(hd));

        createService(healthRepo).recalculateHealthScore("u1");

        assertEquals(100, hd.getHealthScore());
        assertEquals("UNVALIDATED", hd.getRiskLevel());
        assertTrue(hd.getRecommendations().stream().anyMatch(r -> r.contains("not a clinical diagnosis")));
    }

    @Test
    void poorSleepAndLowActivity_producesZeroAndHighRisk() {
        HealthDataRepository healthRepo = mock(HealthDataRepository.class);
        HealthData hd = HealthData.builder()
                .userId("u2")
                .sleepData(HealthData.SleepData.builder().avgHoursPerNight(4.0).build())
                .activityData(HealthData.ActivityData.builder().stepsPerDay(1000).build())
                .build();
        when(healthRepo.findByUserId("u2")).thenReturn(Optional.of(hd));

        createService(healthRepo).recalculateHealthScore("u2");

        assertEquals(0, hd.getHealthScore());
        assertEquals("UNVALIDATED", hd.getRiskLevel());
    }

    @Test
    void nutritionOnlyWithoutScoredMetrics_setsUnknownRiskAndNullScore() {
        HealthDataRepository healthRepo = mock(HealthDataRepository.class);
        HealthData hd = HealthData.builder()
                .userId("u3")
                .nutritionData(HealthData.NutritionData.builder().build())
                .build();
        when(healthRepo.findByUserId("u3")).thenReturn(Optional.of(hd));

        createService(healthRepo).recalculateHealthScore("u3");

        assertNull(hd.getHealthScore());
        assertEquals("UNKNOWN", hd.getRiskLevel());
    }
}
