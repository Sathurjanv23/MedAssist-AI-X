package com.medassist.health.service;

import com.medassist.health.dto.request.ReportImportConfirmRequest;
import com.medassist.health.dto.response.HealthTwinResponse;
import com.medassist.health.dto.response.ReportImportCandidateResponse;
import com.medassist.health.dto.response.ReportImportConfirmResponse;
import com.medassist.health.model.HealthData;
import java.time.LocalDateTime;
import java.util.List;

public interface HealthService {
    HealthData getHealthData(String userId);
    HealthData updateHealthData(String userId, HealthData healthData);
    HealthTwinResponse getHealthTwin(String userId);
    List<HealthTwinResponse.HealthTrendResponse> getHealthTrends(
            String userId, String metric, LocalDateTime from, LocalDateTime to, int page, int size);
    long countHealthTrends(String userId, String metric, LocalDateTime from, LocalDateTime to);
    java.util.Map.Entry<Long, List<HealthTwinResponse.HealthTrendResponse>> getHealthTrendsWithCount(
            String userId, String metric, LocalDateTime from, LocalDateTime to, int page, int size);
    void recalculateHealthScore(String userId);
    List<ReportImportCandidateResponse> previewReportImport(String userId, String reportId);
    ReportImportConfirmResponse confirmReportImport(String userId, String reportId, ReportImportConfirmRequest request);
}

