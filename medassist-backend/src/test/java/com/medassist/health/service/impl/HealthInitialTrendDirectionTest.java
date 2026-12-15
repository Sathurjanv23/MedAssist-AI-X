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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class HealthInitialTrendDirectionTest {

    @Test
    void firstObservationUsesInitialDirectionAndUnchangedSubsequentUsesStable() {
        HealthDataRepository repo = mock(HealthDataRepository.class);
        HealthData holder = HealthData.builder().userId("user-1").build();
        when(repo.findByUserId("user-1")).thenReturn(Optional.of(holder));
        when(repo.save(any(HealthData.class))).thenAnswer(inv -> inv.getArgument(0));

        HealthServiceImpl service = new HealthServiceImpl(
                repo,
                mock(MedicalProfileRepository.class),
                mock(MedicalReportRepository.class),
                mock(MedicineRepository.class)
        );

        service.updateHealthData("user-1", HealthData.builder()
                .sleepData(HealthData.SleepData.builder().avgHoursPerNight(7.5).build())
                .build());
        service.updateHealthData("user-1", HealthData.builder()
                .sleepData(HealthData.SleepData.builder().avgHoursPerNight(7.5).build())
                .build());

        HealthTwinResponse twin = service.getHealthTwin("user-1");
        assertEquals(2, twin.getTrends().size());
        assertEquals("INITIAL", twin.getTrends().get(0).getDirection());
        assertEquals("STABLE", twin.getTrends().get(1).getDirection());
    }
}
