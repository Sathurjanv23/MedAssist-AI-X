package com.medassist.health.service.impl;

import com.medassist.health.model.HealthData;
import com.medassist.health.repository.HealthDataRepository;
import com.medassist.medicine.repository.MedicineRepository;
import com.medassist.report.repository.MedicalReportRepository;
import com.medassist.user.repository.MedicalProfileRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class HealthTrendPersistenceTest {

    @Test
    void updateHealthDataRecordsTrendDirectionAndValues() {
        HealthDataRepository repo = mock(HealthDataRepository.class);
        HealthData existing = HealthData.builder()
                .userId("user-1")
                .sleepData(HealthData.SleepData.builder().avgHoursPerNight(6.5).build())
                .activityData(HealthData.ActivityData.builder().stepsPerDay(9000).build())
                .build();

        when(repo.findByUserId("user-1")).thenReturn(Optional.of(existing));
        when(repo.save(any(HealthData.class))).thenAnswer(inv -> inv.getArgument(0));

        HealthServiceImpl service = new HealthServiceImpl(
                repo,
                mock(MedicalProfileRepository.class),
                mock(MedicalReportRepository.class),
                mock(MedicineRepository.class)
        );

        HealthData update = HealthData.builder()
                .sleepData(HealthData.SleepData.builder().avgHoursPerNight(8.0).build())
                .activityData(HealthData.ActivityData.builder().stepsPerDay(7500).build())
                .build();

        HealthData saved = service.updateHealthData("user-1", update);
        assertNotNull(saved.getHealthTrends());
        assertEquals(2, saved.getHealthTrends().size());

        HealthData.HealthTrend sleepTrend = saved.getHealthTrends().get(0);
        assertEquals("sleep_hours", sleepTrend.getMetric());
        assertEquals("UP", sleepTrend.getDirection());
        assertEquals(6.5, sleepTrend.getPreviousValue());
        assertEquals(8.0, sleepTrend.getCurrentValue());

        HealthData.HealthTrend stepsTrend = saved.getHealthTrends().get(1);
        assertEquals("daily_steps", stepsTrend.getMetric());
        assertEquals("DOWN", stepsTrend.getDirection());
        assertEquals(9000.0, stepsTrend.getPreviousValue());
        assertEquals(7500.0, stepsTrend.getCurrentValue());
    }
}
