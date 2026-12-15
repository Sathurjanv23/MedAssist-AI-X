package com.medassist.health.service.impl;

import com.medassist.health.dto.response.HealthTwinResponse;
import com.medassist.health.model.HealthData;
import com.medassist.health.repository.HealthDataRepository;
import com.medassist.medicine.repository.MedicineRepository;
import com.medassist.report.repository.MedicalReportRepository;
import com.medassist.user.repository.MedicalProfileRepository;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class HealthTwinTrendMappingTest {

    @Test
    void getHealthTwinMapsHealthTrendsIntoResponseTrends() {
        HealthDataRepository repo = mock(HealthDataRepository.class);
        LocalDateTime now = LocalDateTime.now();
        HealthData data = HealthData.builder()
                .userId("user-1")
                .healthTrends(List.of(
                        HealthData.HealthTrend.builder()
                                .metric("sleep_hours")
                                .direction("STABLE")
                                .previousValue(null)
                                .currentValue(0.0)
                                .recordedAt(now)
                                .build()
                ))
                .build();

        when(repo.findByUserId("user-1")).thenReturn(Optional.of(data));

        HealthServiceImpl service = new HealthServiceImpl(
                repo,
                mock(MedicalProfileRepository.class),
                mock(MedicalReportRepository.class),
                mock(MedicineRepository.class)
        );

        HealthTwinResponse response = service.getHealthTwin("user-1");
        assertNotNull(response.getTrends());
        assertEquals(1, response.getTrends().size());
        HealthTwinResponse.HealthTrendResponse trend = response.getTrends().get(0);
        assertEquals("sleep_hours", trend.getMetric());
        assertEquals("STABLE", trend.getDirection());
        assertNull(trend.getPreviousValue());
        assertEquals(0.0, trend.getCurrentValue());
        assertEquals(now, trend.getRecordedAt());
    }
}
