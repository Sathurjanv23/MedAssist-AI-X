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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class HealthFirstObservationTrendTest {

    @Test
    void firstObservationsForNewUserRecordTrendsWithNullPreviousValueAndManualSource() {
        HealthDataRepository repo = mock(HealthDataRepository.class);
        HealthData holder = HealthData.builder().userId("new-user").build();
        when(repo.findByUserId("new-user")).thenReturn(Optional.of(holder));
        when(repo.save(any(HealthData.class))).thenAnswer(inv -> inv.getArgument(0));

        HealthServiceImpl service = new HealthServiceImpl(
                repo,
                mock(MedicalProfileRepository.class),
                mock(MedicalReportRepository.class),
                mock(MedicineRepository.class)
        );

        service.updateHealthData("new-user", HealthData.builder()
                .sleepData(HealthData.SleepData.builder().avgHoursPerNight(7.5).build())
                .activityData(HealthData.ActivityData.builder().stepsPerDay(0).build())
                .nutritionData(HealthData.NutritionData.builder().waterLitres(2.0).build())
                .build());

        HealthTwinResponse twin = service.getHealthTwin("new-user");
        assertNotNull(twin.getTrends());
        assertEquals(3, twin.getTrends().size());

        assertEquals("sleep_hours", twin.getTrends().get(0).getMetric());
        assertNull(twin.getTrends().get(0).getPreviousValue());
        assertEquals(7.5, twin.getTrends().get(0).getCurrentValue());
        assertEquals("MANUAL", twin.getTrends().get(0).getSource());

        assertEquals("daily_steps", twin.getTrends().get(1).getMetric());
        assertNull(twin.getTrends().get(1).getPreviousValue());
        assertEquals(0.0, twin.getTrends().get(1).getCurrentValue());

        assertEquals("water_litres", twin.getTrends().get(2).getMetric());
        assertNull(twin.getTrends().get(2).getPreviousValue());
        assertEquals(2.0, twin.getTrends().get(2).getCurrentValue());
    }
}
