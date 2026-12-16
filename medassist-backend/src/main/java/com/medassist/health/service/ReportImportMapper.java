package com.medassist.health.service;

import com.medassist.health.dto.response.ReportImportCandidateResponse;
import com.medassist.report.model.MedicalReport;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Component
public class ReportImportMapper {

    private static final Map<String, String> METRIC_ALIASES = Map.ofEntries(
            Map.entry("weight", "weight_kg"),
            Map.entry("weight_kg", "weight_kg"),
            Map.entry("body weight", "weight_kg"),
            Map.entry("height", "height_cm"),
            Map.entry("height_cm", "height_cm"),
            Map.entry("body height", "height_cm"),
            Map.entry("sleep", "sleep_hours"),
            Map.entry("sleep_hours", "sleep_hours"),
            Map.entry("steps", "daily_steps"),
            Map.entry("daily_steps", "daily_steps"),
            Map.entry("water", "water_litres"),
            Map.entry("water_litres", "water_litres")
    );

    public List<ReportImportCandidateResponse> buildCandidates(MedicalReport report) {
        if (report == null || report.getId() == null || report.getId().isBlank()) {
            return List.of();
        }
        if (report.getAnalysisResult() == null || report.getAnalysisResult().getLabValues() == null) {
            return List.of();
        }

        String reportId = report.getId().trim();
        LocalDateTime recordedAt = null;
        boolean dateNeedsReview = true;
        String source = "report:" + reportId;

        List<MedicalReport.LabValue> labValues = report.getAnalysisResult().getLabValues();
        List<ReportImportCandidateResponse> candidates = new ArrayList<>(labValues.size());

        for (int i = 0; i < labValues.size(); i++) {
            MedicalReport.LabValue item = labValues.get(i);
            if (item == null) {
                continue;
            }
            String candidateId = reportId + "-" + i;
            String rawName = item.getName() == null ? "" : item.getName().trim().toLowerCase(Locale.ROOT);
            String targetMetric = METRIC_ALIASES.get(rawName);
            String rawValue = item.getValue();
            String rawUnit = item.getUnit() == null ? "" : item.getUnit();
            String unitLower = rawUnit.trim().toLowerCase(Locale.ROOT);

            if (targetMetric == null) {
                candidates.add(rejected(candidateId, item.getName() != null ? item.getName() : "Unknown",
                        null, rawValue, rawUnit, recordedAt, dateNeedsReview, source,
                        "Not a supported Health Twin metric"));
                continue;
            }

            Double parsed = parseNumeric(rawValue);
            if (parsed == null || parsed < 0) {
                candidates.add(rejected(candidateId, item.getName(), targetMetric, rawValue, rawUnit,
                        recordedAt, dateNeedsReview, source, "Invalid or negative measurement value"));
                continue;
            }

            ConvertedValue converted = convertUnit(targetMetric, parsed, unitLower);
            if (converted == null || !Double.isFinite(converted.value)) {
                String reason = unitLower.isEmpty()
                        ? "Missing unit for " + targetMetric
                        : "Unsupported unit \"" + rawUnit + "\" for " + targetMetric;
                candidates.add(rejected(candidateId, item.getName(), targetMetric, rawValue, rawUnit,
                        recordedAt, dateNeedsReview, source, reason));
                continue;
            }

            if (("weight_kg".equals(targetMetric) || "height_cm".equals(targetMetric)) && converted.value <= 0) {
                String label = "weight_kg".equals(targetMetric) ? "Weight" : "Height";
                candidates.add(rejected(candidateId, item.getName(), targetMetric, rawValue, rawUnit,
                        recordedAt, dateNeedsReview, source, label + " must be greater than zero"));
                continue;
            }

            if ("daily_steps".equals(targetMetric) && converted.value != Math.rint(converted.value)) {
                candidates.add(rejected(candidateId, item.getName(), targetMetric, rawValue, rawUnit,
                        recordedAt, dateNeedsReview, source, "Daily steps must be a whole number"));
                continue;
            }

            double rounded = BigDecimal.valueOf(converted.value)
                    .setScale(4, RoundingMode.HALF_UP)
                    .doubleValue();

            candidates.add(ReportImportCandidateResponse.builder()
                    .id(candidateId)
                    .name(item.getName() != null ? item.getName() : targetMetric)
                    .metric(targetMetric)
                    .value(rounded)
                    .unit(converted.unit)
                    .rawValue(rawValue)
                    .rawUnit(rawUnit)
                    .recordedAt(recordedAt)
                    .dateNeedsReview(dateNeedsReview)
                    .source(source)
                    .supported(true)
                    .reason(null)
                    .build());
        }

        return candidates;
    }

    private static ReportImportCandidateResponse rejected(
            String id, String name, String metric, String rawValue, String rawUnit,
            LocalDateTime recordedAt, boolean dateNeedsReview, String source, String reason) {
        return ReportImportCandidateResponse.builder()
                .id(id)
                .name(name)
                .metric(metric)
                .value(null)
                .unit(rawUnit)
                .rawValue(rawValue)
                .rawUnit(rawUnit)
                .recordedAt(recordedAt)
                .dateNeedsReview(dateNeedsReview)
                .source(source)
                .supported(false)
                .reason(reason)
                .build();
    }

    private static Double parseNumeric(String raw) {
        if (raw == null) return null;
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) return null;
        try {
            double val = Double.parseDouble(trimmed);
            return Double.isFinite(val) ? val : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static ConvertedValue convertUnit(String metric, double val, String unit) {
        return switch (metric) {
            case "weight_kg" -> switch (unit) {
                case "kg", "kgs", "kilogram", "kilograms" -> new ConvertedValue(val, "kg");
                case "lb", "lbs", "pound", "pounds" -> new ConvertedValue(val / 2.20462, "kg");
                default -> null;
            };
            case "height_cm" -> switch (unit) {
                case "cm", "centimetre", "centimetres", "centimeter", "centimeters" -> new ConvertedValue(val, "cm");
                case "m", "metre", "metres", "meter", "meters" -> new ConvertedValue(val * 100.0, "cm");
                case "in", "inch", "inches" -> new ConvertedValue(val * 2.54, "cm");
                default -> null;
            };
            case "sleep_hours" -> switch (unit) {
                case "hr", "hrs", "hour", "hours", "h" -> new ConvertedValue(val, "hrs");
                case "min", "mins", "minute", "minutes" -> new ConvertedValue(val / 60.0, "hrs");
                default -> null;
            };
            case "daily_steps" -> switch (unit) {
                case "step", "steps", "count" -> new ConvertedValue(val, "steps");
                default -> null;
            };
            case "water_litres" -> switch (unit) {
                case "l", "litre", "litres", "liter", "liters" -> new ConvertedValue(val, "L");
                case "ml", "millilitre", "millilitres", "milliliter", "milliliters" -> new ConvertedValue(val / 1000.0, "L");
                default -> null;
            };
            default -> null;
        };
    }

    private record ConvertedValue(double value, String unit) {}
}
