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

class HealthDataPartialUpdateTest {

    @Test
    void updateHealthDataPreservesExistingSectionsWhenOmitted() {
        HealthDataRepository repo = mock(HealthDataRepository.class);
        HealthData existing = HealthData.builder()
                .userId("user-1")
                .sleepData(HealthData.SleepData.builder().avgHoursPerNight(7.5).build())
                .activityData(HealthData.ActivityData.builder().stepsPerDay(8500).build())
                .build();

        when(repo.findByUserId("user-1")).thenReturn(Optional.of(existing));
        when(repo.save(any(HealthData.class))).thenAnswer(inv -> inv.getArgument(0));

        HealthServiceImpl service = new HealthServiceImpl(
                repo,
                mock(MedicalProfileRepository.class),
                mock(MedicalReportRepository.class),
                mock(MedicineRepository.class)
        );

        HealthData partialUpdate = HealthData.builder()
                .sleepData(HealthData.SleepData.builder().avgHoursPerNight(8.0).build())
                .build();

        HealthData saved = service.updateHealthData("user-1", partialUpdate);
        assertNotNull(saved.getSleepData());
        assertEquals(8.0, saved.getSleepData().getAvgHoursPerNight());
        assertNotNull(saved.getActivityData());
        assertEquals(8500, saved.getActivityData().getStepsPerDay());
    }
}
