import { lbsToKg, inchesToCm } from "./units.js";

const METRIC_ALIASES = {
  weight: "weight_kg",
  weight_kg: "weight_kg",
  "body weight": "weight_kg",
  height: "height_cm",
  height_cm: "height_cm",
  "body height": "height_cm",
  sleep: "sleep_hours",
  sleep_hours: "sleep_hours",
  steps: "daily_steps",
  daily_steps: "daily_steps",
  water: "water_litres",
  water_litres: "water_litres",
};

function parseMeasurementValue(raw) {
  if (raw === null || raw === undefined || typeof raw === "boolean" || typeof raw === "object") {
    return NaN;
  }
  if (typeof raw === "string") {
    const trimmed = raw.trim();
    if (trimmed === "") return NaN;
    const parsed = Number(trimmed);
    return Number.isFinite(parsed) ? parsed : NaN;
  }
  if (typeof raw === "number") {
    return Number.isFinite(raw) ? raw : NaN;
  }
  return NaN;
}

/**
 * Maps raw AI-extracted report measurements/labValues into validated Health Twin
 * import candidates. Every candidate defaults to `selected: false` so users must
 * explicitly review and confirm before importing.
 */
export function buildReportImportCandidates(report) {
  if (!report || !Array.isArray(report.labValues)) return [];
  const recordedAt = report.reportDate || report.createdAt || null;
  const candidates = [];

  for (let i = 0; i < report.labValues.length; i++) {
    const item = report.labValues[i];
    if (!item || typeof item !== "object") continue;

    const rawName = String(item.name || item.metric || "").trim().toLowerCase();
    const targetMetric = METRIC_ALIASES[rawName] || null;
    const rawNum = parseMeasurementValue(item.value);
    const rawUnit = String(item.unit || "").trim().toLowerCase();

    if (!targetMetric) {
      candidates.push({
        id: `${report.id || "report"}-${i}`,
        name: item.name || item.metric || "Unknown",
        metric: null,
        value: Number.isFinite(rawNum) ? rawNum : null,
        unit: item.unit || "",
        recordedAt,
        source: `report:${report.id || "unknown"}`,
        supported: false,
        reason: "Not a supported Health Twin metric",
        selected: false,
      });
      continue;
    }

    if (!Number.isFinite(rawNum) || rawNum < 0) {
      candidates.push({
        id: `${report.id || "report"}-${i}`,
        name: item.name || targetMetric,
        metric: targetMetric,
        value: null,
        unit: item.unit || "",
        recordedAt,
        source: `report:${report.id || "unknown"}`,
        supported: false,
        reason: "Invalid or negative measurement value",
        selected: false,
      });
      continue;
    }

    let normalizedValue = rawNum;
    let normalizedUnit = null;
    if (targetMetric === "weight_kg") {
      if (rawUnit === "kg" || rawUnit === "kgs" || rawUnit === "kilogram" || rawUnit === "kilograms") {
        normalizedUnit = "kg";
      } else if (rawUnit === "lb" || rawUnit === "lbs" || rawUnit === "pound" || rawUnit === "pounds") {
        normalizedValue = Number(lbsToKg(rawNum));
        normalizedUnit = "kg";
      }
    } else if (targetMetric === "height_cm") {
      if (rawUnit === "cm" || rawUnit === "centimetre" || rawUnit === "centimetres" || rawUnit === "centimeter" || rawUnit === "centimeters") {
        normalizedUnit = "cm";
      } else if (rawUnit === "m" || rawUnit === "metre" || rawUnit === "metres" || rawUnit === "meter" || rawUnit === "meters") {
        normalizedValue = rawNum * 100;
        normalizedUnit = "cm";
      } else if (rawUnit === "in" || rawUnit === "inch" || rawUnit === "inches") {
        normalizedValue = Number(inchesToCm(rawNum));
        normalizedUnit = "cm";
      }
    } else if (targetMetric === "sleep_hours") {
      if (rawUnit === "hr" || rawUnit === "hrs" || rawUnit === "hour" || rawUnit === "hours" || rawUnit === "h") {
        normalizedUnit = "hrs";
      } else if (rawUnit === "min" || rawUnit === "mins" || rawUnit === "minute" || rawUnit === "minutes") {
        normalizedValue = rawNum / 60;
        normalizedUnit = "hrs";
      }
    } else if (targetMetric === "daily_steps") {
      if (rawUnit === "step" || rawUnit === "steps" || rawUnit === "count") {
        normalizedUnit = "steps";
      }
    } else if (targetMetric === "water_litres") {
      if (rawUnit === "l" || rawUnit === "litre" || rawUnit === "litres" || rawUnit === "liter" || rawUnit === "liters") {
        normalizedUnit = "L";
      } else if (rawUnit === "ml" || rawUnit === "millilitre" || rawUnit === "millilitres" || rawUnit === "milliliter" || rawUnit === "milliliters") {
        normalizedValue = rawNum / 1000;
        normalizedUnit = "L";
      }
    }

    if (!normalizedUnit || !Number.isFinite(normalizedValue)) {
      candidates.push({
        id: `${report.id || "report"}-${i}`,
        name: item.name || targetMetric,
        metric: targetMetric,
        value: null,
        unit: item.unit || "",
        recordedAt,
        source: `report:${report.id || "unknown"}`,
        supported: false,
        reason: rawUnit ? `Unsupported unit "${item.unit}" for ${targetMetric}` : `Missing unit for ${targetMetric}`,
        selected: false,
      });
      continue;
    }

    candidates.push({
      id: `${report.id || "report"}-${i}`,
      name: item.name || targetMetric,
      metric: targetMetric,
      value: Number(normalizedValue.toFixed(2)),
      unit: normalizedUnit,
      recordedAt,
      source: `report:${report.id || "unknown"}`,
      supported: true,
      reason: null,
      selected: false,
    });
  }

  return candidates;
}
