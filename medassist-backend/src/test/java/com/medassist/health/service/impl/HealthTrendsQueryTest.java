package com.medassist.health.service.impl;

import com.medassist.common.exception.BadRequestException;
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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class HealthTrendsQueryTest {

    private HealthServiceImpl createService(HealthDataRepository repo) {
        return new HealthServiceImpl(
                repo,
                mock(MedicalProfileRepository.class),
                mock(MedicalReportRepository.class),
                mock(MedicineRepository.class)
        );
    }

    @Test
    void getHealthTrendsValidatesPaginationAndDateRange() {
        HealthServiceImpl service = createService(mock(HealthDataRepository.class));
        LocalDateTime now = LocalDateTime.now();

        assertThrows(BadRequestException.class, () -> service.getHealthTrends("u1", null, null, null, -1, 10));
        assertThrows(BadRequestException.class, () -> service.getHealthTrends("u1", null, null, null, 0, 0));
        assertThrows(BadRequestException.class, () -> service.getHealthTrends("u1", null, null, null, 0, 101));
        assertThrows(BadRequestException.class,
                () -> service.getHealthTrends("u1", null, now.plusDays(1), now, 0, 10));
    }

    @Test
    void getHealthTrendsFiltersByMetricAndDateRangeAndPaginatesNewestFirst() {
        HealthDataRepository repo = mock(HealthDataRepository.class);
        LocalDateTime t1 = LocalDateTime.of(2026, 12, 1, 10, 0);
        LocalDateTime t2 = LocalDateTime.of(2026, 12, 5, 10, 0);
        LocalDateTime t3 = LocalDateTime.of(2026, 12, 10, 10, 0);

        HealthData data = HealthData.builder()
                .userId("u1")
                .healthTrends(List.of(
                        HealthData.HealthTrend.builder().metric("sleep_hours").currentValue(7.0).recordedAt(t1).build(),
                        HealthData.HealthTrend.builder().metric("weight_kg").currentValue(70.0).recordedAt(t2).build(),
                        HealthData.HealthTrend.builder().metric("sleep_hours").currentValue(8.0).recordedAt(t3).build()
                ))
                .build();

        when(repo.findByUserId("u1")).thenReturn(Optional.of(data));

        HealthServiceImpl service = createService(repo);
        List<HealthTwinResponse.HealthTrendResponse> sleepOnly =
                service.getHealthTrends("u1", "sleep_hours", t1, t3, 0, 1);

        assertEquals(1, sleepOnly.size());
        assertEquals(8.0, sleepOnly.get(0).getCurrentValue());

        List<HealthTwinResponse.HealthTrendResponse> page2 =
                service.getHealthTrends("u1", "sleep_hours", t1, t3, 1, 1);
        assertEquals(1, page2.size());
        assertEquals(7.0, page2.get(0).getCurrentValue());

        List<HealthTwinResponse.HealthTrendResponse> overflowPage =
                service.getHealthTrends("u1", "sleep_hours", t1, t3, Integer.MAX_VALUE, 20);
        assertEquals(0, overflowPage.size());

        assertEquals(2L, service.countHealthTrends("u1", "sleep_hours", t1, t3));
        assertEquals(3L, service.countHealthTrends("u1", null, null, null));

        org.mockito.Mockito.clearInvocations(repo);
        java.util.Map.Entry<Long, List<HealthTwinResponse.HealthTrendResponse>> singleRead =
                service.getHealthTrendsWithCount("u1", "sleep_hours", t1, t3, 0, 1);
        assertEquals(2L, singleRead.getKey());
        assertEquals(1, singleRead.getValue().size());
        org.mockito.Mockito.verify(repo, org.mockito.Mockito.times(1)).findByUserId("u1");
    }
}
