package com.medassist.health.service.impl;

import com.medassist.health.model.HealthData;
import com.medassist.health.repository.HealthDataRepository;
import com.medassist.medicine.repository.MedicineRepository;
import com.medassist.report.repository.MedicalReportRepository;
import com.medassist.user.repository.MedicalProfileRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class HealthDataNestedPartialUpdateTest {

    @Test
    void updateHealthDataPreservesExistingNestedFieldsWhenOmitted() {
        HealthDataRepository repo = mock(HealthDataRepository.class);
        HealthData existing = HealthData.builder()
                .userId("user-1")
                .sleepData(HealthData.SleepData.builder()
                        .avgHoursPerNight(7.0)
                        .quality("good")
                        .bedtime(23)
                        .wakeTime(6)
                        .build())
                .activityData(HealthData.ActivityData.builder()
                        .stepsPerDay(8000)
                        .primaryExercise("Running")
                        .build())
                .nutritionData(HealthData.NutritionData.builder()
                        .dailyCalories(2000)
                        .waterLitres(2.2)
                        .build())
                .build();

        when(repo.findByUserId("user-1")).thenReturn(Optional.of(existing));
        when(repo.save(any(HealthData.class))).thenAnswer(inv -> inv.getArgument(0));

        HealthServiceImpl service = new HealthServiceImpl(
                repo,
                mock(MedicalProfileRepository.class),
                mock(MedicalReportRepository.class),
                mock(MedicineRepository.class)
        );

        HealthData partial = HealthData.builder()
                .sleepData(HealthData.SleepData.builder().avgHoursPerNight(8.0).build())
                .activityData(HealthData.ActivityData.builder().stepsPerDay(9500).build())
                .nutritionData(HealthData.NutritionData.builder().waterLitres(2.8).build())
                .build();

        HealthData saved = service.updateHealthData("user-1", partial);
        assertEquals(8.0, saved.getSleepData().getAvgHoursPerNight());
        assertEquals("good", saved.getSleepData().getQuality());
        assertEquals(23, saved.getSleepData().getBedtime());
        assertEquals(9500, saved.getActivityData().getStepsPerDay());
        assertEquals("Running", saved.getActivityData().getPrimaryExercise());
        assertEquals(2.8, saved.getNutritionData().getWaterLitres());
        assertEquals(2000, saved.getNutritionData().getDailyCalories());
    }
}
