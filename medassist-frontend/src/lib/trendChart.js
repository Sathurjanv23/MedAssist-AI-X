export const METRIC_META = {
  weight_kg: { label: "Weight", unit: "kg" },
  height_cm: { label: "Height", unit: "cm" },
  sleep_hours: { label: "Sleep", unit: "hrs" },
  daily_steps: { label: "Daily Steps", unit: "steps" },
  water_litres: { label: "Water Intake", unit: "L" },
};

export function buildTrendChartSeries(trends, metric) {
  if (!Array.isArray(trends) || !metric) {
    return [];
  }
  const meta = METRIC_META[metric] || { label: metric, unit: "" };
  return trends
    .filter((t) => {
      if (!t || t.metric !== metric) return false;
      if (typeof t.currentValue !== "number" || !Number.isFinite(t.currentValue)) return false;
      if (typeof t.recordedAt !== "string" || t.recordedAt.trim() === "") return false;
      const ts = new Date(t.recordedAt).getTime();
      return !Number.isNaN(ts);
    })
    .map((t) => {
      const ts = new Date(t.recordedAt).getTime();
      return {
        ts,
        recordedAt: t.recordedAt,
        dateLabel: new Date(ts).toLocaleDateString(),
        value: t.currentValue,
        unit: meta.unit,
        label: meta.label,
      };
    })
    .sort((a, b) => a.ts - b.ts);
}

/**
 * Computes summary statistics (latest, first/previous, delta, min, max, count)
 * for a chronologically sorted trend series returned by buildTrendChartSeries.
 */
export function summarizeTrendSeries(series) {
  if (!Array.isArray(series) || series.length === 0) return null;
  const first = series[0].value;
  const latest = series[series.length - 1].value;
  let min = first;
  let max = first;
  for (const point of series) {
    if (point.value < min) min = point.value;
    if (point.value > max) max = point.value;
  }
  return {
    latest,
    first,
    delta: Number((latest - first).toFixed(2)),
    min,
    max,
    count: series.length,
  };
}

/**
 * Formats a numeric measurement value with consistent decimal precision
 * (up to 2 decimals, stripping trailing zeros) and optional unit.
 */
export function formatMetricValue(value, unit = "") {
  if (typeof value !== "number" || !Number.isFinite(value)) return "—";
  const rounded = Number(value.toFixed(2));
  return unit ? `${rounded} ${unit}` : `${rounded}`;
}

/**
 * Returns an ISO-8601 UTC cutoff timestamp for a chart range ("7d", "30d", "90d", "all"),
 * or undefined when "all" or an unrecognized range is provided.
 */
export function getRangeCutoffIso(range, nowMs = Date.now()) {
  const daysMap = { "7d": 7, "30d": 30, "90d": 90 };
  const days = daysMap[range];
  if (!days || !Number.isFinite(nowMs)) return undefined;
  return new Date(nowMs - days * 86400000).toISOString();
}
