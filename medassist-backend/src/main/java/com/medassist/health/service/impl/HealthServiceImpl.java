package com.medassist.health.service.impl;

import com.medassist.common.exception.BadRequestException;
import com.medassist.common.exception.ResourceNotFoundException;
import com.medassist.health.dto.request.ReportImportConfirmRequest;
import com.medassist.health.dto.response.HealthTwinResponse;
import com.medassist.health.dto.response.ReportImportCandidateResponse;
import com.medassist.health.dto.response.ReportImportConfirmResponse;
import com.medassist.health.model.HealthData;
import com.medassist.health.service.ReportImportMapper;
import com.medassist.report.model.MedicalReport;
import com.medassist.health.repository.HealthDataRepository;
import com.medassist.user.repository.MedicalProfileRepository;
import com.medassist.report.repository.MedicalReportRepository;
import com.medassist.medicine.repository.MedicineRepository;
import com.medassist.health.service.HealthService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class HealthServiceImpl implements HealthService {

    private final HealthDataRepository healthDataRepository;
    private final MedicalProfileRepository profileRepository;
    private final MedicalReportRepository reportRepository;
    private final MedicineRepository medicineRepository;
    private final ReportImportMapper reportImportMapper = new ReportImportMapper();

    @Override
    public HealthData getHealthData(String userId) {
        return healthDataRepository.findByUserId(userId)
                .orElseGet(HealthData::new);
    }

    @Override
    @org.springframework.cache.annotation.CacheEvict(value = "health_score", key = "#userId")
    public HealthData updateHealthData(String userId, HealthData data) {
        if (data == null || (!hasHealthContent(data) && data.getBodyMetrics() == null)) {
            throw new BadRequestException("At least one health metric must be provided");
        }

        HealthData existing = healthDataRepository.findByUserId(userId)
                .orElseGet(() -> HealthData.builder().userId(userId).build());
        if (data.getSleepData() != null) {
            mergeSleepData(existing, data.getSleepData());
        }
        if (data.getActivityData() != null) {
            mergeActivityData(existing, data.getActivityData());
        }
        if (data.getNutritionData() != null) {
            mergeNutritionData(existing, data.getNutritionData());
        }
        if (data.getBodyMetrics() != null) {
            mergeBodyMetrics(existing, data.getBodyMetrics());
        }
        recalculateScore(existing);
        return healthDataRepository.save(existing);
    }

    private void mergeSleepData(HealthData existing, HealthData.SleepData incoming) {
        if (existing.getSleepData() == null) {
            existing.setSleepData(HealthData.SleepData.builder().build());
        }
        HealthData.SleepData target = existing.getSleepData();
        if (incoming.getAvgHoursPerNight() != null) {
            recordTrend(existing, "sleep_hours", target.getAvgHoursPerNight(), incoming.getAvgHoursPerNight());
            target.setAvgHoursPerNight(incoming.getAvgHoursPerNight());
        }
        if (incoming.getQuality() != null) target.setQuality(incoming.getQuality());
        if (incoming.getBedtime() != null) target.setBedtime(incoming.getBedtime());
        if (incoming.getWakeTime() != null) target.setWakeTime(incoming.getWakeTime());
    }

    private void mergeActivityData(HealthData existing, HealthData.ActivityData incoming) {
        if (existing.getActivityData() == null) {
            existing.setActivityData(HealthData.ActivityData.builder().build());
        }
        HealthData.ActivityData target = existing.getActivityData();
        if (incoming.getStepsPerDay() != null) {
            Double prev = target.getStepsPerDay() != null ? target.getStepsPerDay().doubleValue() : null;
            recordTrend(existing, "daily_steps", prev, incoming.getStepsPerDay().doubleValue());
            target.setStepsPerDay(incoming.getStepsPerDay());
        }
        if (incoming.getActiveMinutesPerDay() != null) target.setActiveMinutesPerDay(incoming.getActiveMinutesPerDay());
        if (incoming.getExerciseDaysPerWeek() != null) target.setExerciseDaysPerWeek(incoming.getExerciseDaysPerWeek());
        if (incoming.getPrimaryExercise() != null) target.setPrimaryExercise(incoming.getPrimaryExercise());
        if (incoming.getCaloriesBurnedPerDay() != null) target.setCaloriesBurnedPerDay(incoming.getCaloriesBurnedPerDay());
    }

    private void mergeNutritionData(HealthData existing, HealthData.NutritionData incoming) {
        if (existing.getNutritionData() == null) {
            existing.setNutritionData(HealthData.NutritionData.builder().build());
        }
        HealthData.NutritionData target = existing.getNutritionData();
        if (incoming.getDailyCalories() != null) target.setDailyCalories(incoming.getDailyCalories());
        if (incoming.getProteinGrams() != null) target.setProteinGrams(incoming.getProteinGrams());
        if (incoming.getCarbGrams() != null) target.setCarbGrams(incoming.getCarbGrams());
        if (incoming.getFatGrams() != null) target.setFatGrams(incoming.getFatGrams());
        if (incoming.getWaterLitres() != null) {
            recordTrend(existing, "water_litres", target.getWaterLitres(), incoming.getWaterLitres());
            target.setWaterLitres(incoming.getWaterLitres());
        }
        if (incoming.getAvoidFoods() != null) target.setAvoidFoods(incoming.getAvoidFoods());
    }

    private void mergeBodyMetrics(HealthData existing, HealthData.BodyMetrics incoming) {
        if (incoming.getWeightKg() != null && (incoming.getWeightKg() <= 0 || incoming.getWeightKg() > 500)) {
            throw new BadRequestException("Weight must be between 0 and 500 kg");
        }
        if (incoming.getHeightCm() != null && (incoming.getHeightCm() <= 0 || incoming.getHeightCm() > 300)) {
            throw new BadRequestException("Height must be between 0 and 300 cm");
        }
        if (existing.getBodyMetrics() == null) {
            existing.setBodyMetrics(HealthData.BodyMetrics.builder().build());
        }
        HealthData.BodyMetrics target = existing.getBodyMetrics();
        if (incoming.getWeightKg() != null) {
            recordTrend(existing, "weight_kg", target.getWeightKg(), incoming.getWeightKg());
            target.setWeightKg(incoming.getWeightKg());
        }
        if (incoming.getHeightCm() != null) {
            recordTrend(existing, "height_cm", target.getHeightCm(), incoming.getHeightCm());
            target.setHeightCm(incoming.getHeightCm());
        }
    }

    private void recordTrend(HealthData existing, String metric, Double previousValue, Double currentValue) {
        if (currentValue == null) {
            return;
        }
        String direction = "INITIAL";
        if (previousValue != null) {
            if (currentValue > previousValue) direction = "UP";
            else if (currentValue < previousValue) direction = "DOWN";
            else direction = "STABLE";
        }
        if (existing.getHealthTrends() == null) {
            existing.setHealthTrends(new ArrayList<>());
        }
        existing.getHealthTrends().add(HealthData.HealthTrend.builder()
                .metric(metric)
                .direction(direction)
                .previousValue(previousValue)
                .currentValue(currentValue)
                .source("MANUAL")
                .recordedAt(java.time.LocalDateTime.now())
                .build());
        if (existing.getHealthTrends().size() > 50) {
            existing.setHealthTrends(new ArrayList<>(
                    existing.getHealthTrends().subList(existing.getHealthTrends().size() - 50, existing.getHealthTrends().size())));
        }
    }

    @Override
    @Cacheable(value = "health_score", key = "#userId")
    public HealthTwinResponse getHealthTwin(String userId) {
        return healthDataRepository.findByUserId(userId)
                .map(this::mapToHealthTwinResponse)
                .orElseGet(() -> HealthTwinResponse.builder().build());
    }

    @Override
    @CacheEvict(value = "health_score", key = "#userId")
    public void recalculateHealthScore(String userId) {
        healthDataRepository.findByUserId(userId).ifPresent(hd -> {
            recalculateScore(hd);
            healthDataRepository.save(hd);
        });
    }

    private void recalculateScore(HealthData hd) {
        int rawScore = 0;
        int maxScore = 0;
        boolean hasAnyData = false;
        List<String> insights = new ArrayList<>();
        List<String> recommendations = new ArrayList<>();

        // Sleep scoring
        if (hd.getSleepData() != null) {
            hasAnyData = true;
            if (hd.getSleepData().getAvgHoursPerNight() != null) {
                maxScore += 15;
                double sleep = hd.getSleepData().getAvgHoursPerNight();
                if (sleep >= 7 && sleep <= 9) {
                    rawScore += 15;
                } else if (sleep >= 6) {
                    rawScore += 8;
                    recommendations.add("Aim for 7-9 hours of sleep per night.");
                } else {
                    recommendations.add("Your sleep is significantly below recommended levels. Prioritize sleep health.");
                }
            }
        }

        // Activity scoring
        if (hd.getActivityData() != null) {
            hasAnyData = true;
            if (hd.getActivityData().getStepsPerDay() != null) {
                maxScore += 20;
                int steps = hd.getActivityData().getStepsPerDay();
                if (steps >= 10000) {
                    rawScore += 20;
                    insights.add("Excellent activity level!");
                } else if (steps >= 7500) {
                    rawScore += 13;
                } else if (steps >= 5000) {
                    rawScore += 7;
                    recommendations.add("Try to reach 10,000 steps per day.");
                } else {
                    recommendations.add("Increase your daily activity — even short walks help!");
                }
            }
        }

        if (hd.getNutritionData() != null) {
            hasAnyData = true;
        }

        if (hasAnyData && maxScore > 0) {
            int score = Math.max(0, Math.min(100, Math.round((rawScore * 100.0f) / maxScore)));
            hd.setHealthScore(score);
            hd.setAiInsights(insights);
            recommendations.add("Wellness estimate only — not a clinical diagnosis. Consult a healthcare professional for medical evaluation.");
            hd.setRecommendations(recommendations);
            // Do not emit unvalidated clinical risk labels (LOW/MODERATE/HIGH) from heuristic wellness inputs
            hd.setRiskLevel("UNVALIDATED");
        } else if (hasAnyData) {
            hd.setHealthScore(null);
            hd.setAiInsights(insights);
            hd.setRecommendations(recommendations);
            hd.setRiskLevel("UNKNOWN");
        } else {
            hd.setHealthScore(null);
            hd.setAiInsights(null);
            hd.setRecommendations(null);
            hd.setRiskLevel(null);
        }
    }

    private HealthTwinResponse mapToHealthTwinResponse(HealthData hd) {
        HealthTwinResponse.HealthTwinResponseBuilder builder = HealthTwinResponse.builder()
                .userId(hd.getUserId())
                .healthScore(hd.getHealthScore())
                .lifestyleScore(hd.getLifestyleScore())
                .riskScore(hd.getRiskScore())
                .riskLevel(hd.getRiskLevel())
                .aiInsights(hd.getAiInsights())
                .recommendations(hd.getRecommendations())
                .updatedAt(hd.getUpdatedAt());

        if (hd.getSleepData() != null) {
            builder.sleepData(HealthTwinResponse.SleepDataResponse.builder()
                    .avgHoursPerNight(hd.getSleepData().getAvgHoursPerNight())
                    .quality(hd.getSleepData().getQuality())
                    .bedtime(hd.getSleepData().getBedtime())
                    .wakeTime(hd.getSleepData().getWakeTime())
                    .build());
        }
        if (hd.getActivityData() != null) {
            builder.activityData(HealthTwinResponse.ActivityDataResponse.builder()
                    .stepsPerDay(hd.getActivityData().getStepsPerDay())
                    .activeMinutesPerDay(hd.getActivityData().getActiveMinutesPerDay())
                    .exerciseDaysPerWeek(hd.getActivityData().getExerciseDaysPerWeek())
                    .primaryExercise(hd.getActivityData().getPrimaryExercise())
                    .caloriesBurnedPerDay(hd.getActivityData().getCaloriesBurnedPerDay())
                    .build());
        }
        if (hd.getNutritionData() != null) {
            builder.nutritionData(HealthTwinResponse.NutritionDataResponse.builder()
                    .dailyCalories(hd.getNutritionData().getDailyCalories())
                    .proteinGrams(hd.getNutritionData().getProteinGrams())
                    .carbGrams(hd.getNutritionData().getCarbGrams())
                    .fatGrams(hd.getNutritionData().getFatGrams())
                    .waterLitres(hd.getNutritionData().getWaterLitres())
                    .build());
        }

        if (hd.getHealthTrends() != null) {
            List<HealthTwinResponse.HealthTrendResponse> trendResponses = hd.getHealthTrends().stream()
                    .map(t -> HealthTwinResponse.HealthTrendResponse.builder()
                            .metric(t.getMetric())
                            .direction(t.getDirection())
                            .previousValue(t.getPreviousValue())
                            .currentValue(t.getCurrentValue())
                            .source(t.getSource())
                            .recordedAt(t.getRecordedAt())
                            .build())
                    .toList();
            builder.trends(trendResponses);
        }
        if (hd.getBodyMetrics() != null) {
            Double w = hd.getBodyMetrics().getWeightKg();
            Double h = hd.getBodyMetrics().getHeightCm();
            Double bmi = null;
            if (w != null && h != null && w > 0 && h > 0) {
                double hM = h / 100.0;
                bmi = Math.round((w / (hM * hM)) * 10.0) / 10.0;
            }
            builder.bodyMetrics(HealthTwinResponse.BodyMetricsResponse.builder()
                    .weightKg(w)
                    .heightCm(h)
                    .bmi(bmi)
                    .build());
        }

        return builder.build();
    }

    @Override
    public java.util.Map.Entry<Long, List<HealthTwinResponse.HealthTrendResponse>> getHealthTrendsWithCount(
            String userId, String metric, java.time.LocalDateTime from, java.time.LocalDateTime to, int page, int size) {
        if (page < 0) {
            throw new BadRequestException("Page index must be >= 0");
        }
        if (size < 1 || size > 100) {
            throw new BadRequestException("Page size must be between 1 and 100");
        }
        if (from != null && to != null && from.isAfter(to)) {
            throw new BadRequestException("Start date must not be after end date");
        }

        HealthData hd = healthDataRepository.findByUserId(userId).orElse(null);
        if (hd == null || hd.getHealthTrends() == null) {
            return java.util.Map.entry(0L, List.of());
        }

        List<HealthTwinResponse.HealthTrendResponse> filtered = hd.getHealthTrends().stream()
                .filter(t -> metric == null || metric.isBlank() || metric.equalsIgnoreCase(t.getMetric()))
                .filter(t -> from == null || (t.getRecordedAt() != null && !t.getRecordedAt().isBefore(from)))
                .filter(t -> to == null || (t.getRecordedAt() != null && !t.getRecordedAt().isAfter(to)))
                .sorted((a, b) -> {
                    if (a.getRecordedAt() == null && b.getRecordedAt() == null) return 0;
                    if (a.getRecordedAt() == null) return 1;
                    if (b.getRecordedAt() == null) return -1;
                    return b.getRecordedAt().compareTo(a.getRecordedAt());
                })
                .map(t -> HealthTwinResponse.HealthTrendResponse.builder()
                        .metric(t.getMetric())
                        .direction(t.getDirection())
                        .previousValue(t.getPreviousValue())
                        .currentValue(t.getCurrentValue())
                        .source(t.getSource())
                        .recordedAt(t.getRecordedAt())
                        .build())
                .toList();

        long total = filtered.size();
        long fromIdxLong = (long) page * size;
        if (fromIdxLong >= total) {
            return java.util.Map.entry(total, List.of());
        }
        int fromIdx = (int) fromIdxLong;
        int toIdx = (int) Math.min(fromIdxLong + size, total);
        return java.util.Map.entry(total, filtered.subList(fromIdx, toIdx));
    }

    @Override
    public List<HealthTwinResponse.HealthTrendResponse> getHealthTrends(
            String userId, String metric, java.time.LocalDateTime from, java.time.LocalDateTime to, int page, int size) {
        if (page < 0) {
            throw new BadRequestException("Page index must be >= 0");
        }
        if (size < 1 || size > 100) {
            throw new BadRequestException("Page size must be between 1 and 100");
        }
        if (from != null && to != null && from.isAfter(to)) {
            throw new BadRequestException("Start date must not be after end date");
        }

        HealthData hd = healthDataRepository.findByUserId(userId).orElse(null);
        if (hd == null || hd.getHealthTrends() == null) {
            return List.of();
        }

        List<HealthTwinResponse.HealthTrendResponse> filtered = hd.getHealthTrends().stream()
                .filter(t -> metric == null || metric.isBlank() || metric.equalsIgnoreCase(t.getMetric()))
                .filter(t -> from == null || (t.getRecordedAt() != null && !t.getRecordedAt().isBefore(from)))
                .filter(t -> to == null || (t.getRecordedAt() != null && !t.getRecordedAt().isAfter(to)))
                .sorted((a, b) -> {
                    if (a.getRecordedAt() == null && b.getRecordedAt() == null) return 0;
                    if (a.getRecordedAt() == null) return 1;
                    if (b.getRecordedAt() == null) return -1;
                    return b.getRecordedAt().compareTo(a.getRecordedAt());
                })
                .map(t -> HealthTwinResponse.HealthTrendResponse.builder()
                        .metric(t.getMetric())
                        .direction(t.getDirection())
                        .previousValue(t.getPreviousValue())
                        .currentValue(t.getCurrentValue())
                        .source(t.getSource())
                        .recordedAt(t.getRecordedAt())
                        .build())
                .toList();

        long fromIdxLong = (long) page * size;
        if (fromIdxLong >= filtered.size()) {
            return List.of();
        }
        int fromIdx = (int) fromIdxLong;
        int toIdx = (int) Math.min(fromIdxLong + size, (long) filtered.size());
        return filtered.subList(fromIdx, toIdx);
    }

    @Override
    public long countHealthTrends(String userId, String metric, java.time.LocalDateTime from, java.time.LocalDateTime to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new BadRequestException("Start date must not be after end date");
        }
        HealthData hd = healthDataRepository.findByUserId(userId).orElse(null);
        if (hd == null || hd.getHealthTrends() == null) {
            return 0L;
        }
        return hd.getHealthTrends().stream()
                .filter(t -> metric == null || metric.isBlank() || metric.equalsIgnoreCase(t.getMetric()))
                .filter(t -> from == null || (t.getRecordedAt() != null && !t.getRecordedAt().isBefore(from)))
                .filter(t -> to == null || (t.getRecordedAt() != null && !t.getRecordedAt().isAfter(to)))
                .count();
    }

    private boolean hasHealthContent(HealthData data) {
        return data.getSleepData() != null || data.getActivityData() != null || data.getNutritionData() != null;
    }

    @Override
    public List<ReportImportCandidateResponse> previewReportImport(String userId, String reportId) {
        if (reportId == null || reportId.isBlank()) {
            throw new BadRequestException("Report ID is required");
        }
        MedicalReport report = reportRepository.findByIdAndUserId(reportId.trim(), userId)
                .orElseThrow(() -> new ResourceNotFoundException("Report", "id", reportId));
        return reportImportMapper.buildCandidates(report);
    }

    @Override
    @CacheEvict(value = "health_score", key = "#userId")
    public ReportImportConfirmResponse confirmReportImport(
            String userId, String reportId, ReportImportConfirmRequest request) {
        if (reportId == null || reportId.isBlank()) {
            throw new BadRequestException("Report ID is required");
        }
        if (request == null || request.getSelectedCandidateIds() == null || request.getSelectedCandidateIds().isEmpty()) {
            throw new BadRequestException("At least one measurement must be selected");
        }
        MedicalReport report = reportRepository.findByIdAndUserId(reportId.trim(), userId)
                .orElseThrow(() -> new ResourceNotFoundException("Report", "id", reportId));

        List<ReportImportCandidateResponse> candidates = reportImportMapper.buildCandidates(report);
        java.util.Set<String> validIds = candidates.stream()
                .map(ReportImportCandidateResponse::getId)
                .collect(java.util.stream.Collectors.toSet());
        java.util.Set<String> selectedIds = new java.util.LinkedHashSet<>();
        for (String rawId : request.getSelectedCandidateIds()) {
            if (rawId == null || rawId.isBlank() || !validIds.contains(rawId.trim())) {
                throw new BadRequestException("Unknown or invalid measurement candidate: " + rawId);
            }
            selectedIds.add(rawId.trim());
        }

        HealthData healthData = healthDataRepository.findByUserId(userId)
                .orElseGet(() -> HealthData.builder().userId(userId).build());
        if (healthData.getHealthTrends() == null) {
            healthData.setHealthTrends(new ArrayList<>());
        }

        int importedCount = 0;
        int skippedCount = 0;
        List<String> importedMetrics = new ArrayList<>();

        for (ReportImportCandidateResponse c : candidates) {
            if (!selectedIds.contains(c.getId())) {
                continue;
            }
            if (!c.isSupported() || c.getValue() == null) {
                skippedCount++;
                continue;
            }
            String source = c.getSource();
            String metric = c.getMetric();
            boolean alreadyImported = healthData.getHealthTrends().stream()
                    .anyMatch(t -> source.equals(t.getSource()) && metric.equals(t.getMetric()));
            if (alreadyImported) {
                skippedCount++;
                continue;
            }

            java.time.LocalDateTime recordedAt = request.getConfirmedRecordedAt() != null
                    ? request.getConfirmedRecordedAt()
                    : c.getRecordedAt();
            if (recordedAt == null) {
                throw new BadRequestException("Measurement date is required when the report has no recorded date");
            }

            healthData.getHealthTrends().add(HealthData.HealthTrend.builder()
                    .metric(metric)
                    .currentValue(c.getValue())
                    .direction("IMPORTED")
                    .source(source)
                    .recordedAt(recordedAt)
                    .build());
            importedCount++;
            importedMetrics.add(metric);
        }

        if (importedCount > 0) {
            healthDataRepository.save(healthData);
        }

        return ReportImportConfirmResponse.builder()
                .reportId(report.getId())
                .importedCount(importedCount)
                .skippedCount(skippedCount)
                .importedMetrics(importedMetrics)
                .build();
    }
}

