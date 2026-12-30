/**
 * @typedef {{ label: string; unit: string }} MetricMeta
 * @typedef {{ metric?: string; currentValue?: unknown; recordedAt?: unknown }} RawTrendRecord
 * @typedef {{ ts: number; recordedAt: string; dateLabel: string; value: number; unit: string; label: string }} TrendChartPoint
 * @typedef {{ latest: number; first: number; delta: number; min: number; max: number; count: number }} TrendSeriesSummary
 */

/** @type {Record<string, MetricMeta>} */
export const METRIC_META = {
  weight_kg: { label: "Weight", unit: "kg" },
  height_cm: { label: "Height", unit: "cm" },
  sleep_hours: { label: "Sleep", unit: "hrs" },
  daily_steps: { label: "Daily Steps", unit: "steps" },
  water_litres: { label: "Water Intake", unit: "L" },
};

/**
 * @param {RawTrendRecord[] | null | undefined} trends
 * @param {string | null | undefined} metric
 * @returns {TrendChartPoint[]}
 */
export function buildTrendChartSeries(trends, metric) {
  if (!Array.isArray(trends) || !metric) {
    return [];
  }
  const meta = METRIC_META[metric] || { label: metric, unit: "" };
  /** @type {TrendChartPoint[]} */
  const points = [];
  for (const t of trends) {
    if (!t || t.metric !== metric) continue;
    if (typeof t.currentValue !== "number" || !Number.isFinite(t.currentValue)) continue;
    if (typeof t.recordedAt !== "string" || t.recordedAt.trim() === "") continue;
    const ts = new Date(t.recordedAt).getTime();
    if (Number.isNaN(ts)) continue;
    points.push({
      ts,
      recordedAt: t.recordedAt,
      dateLabel: new Date(ts).toLocaleDateString(),
      value: t.currentValue,
      unit: meta.unit,
      label: meta.label,
    });
  }
  return points.sort((a, b) => a.ts - b.ts);
}

/**
 * Computes summary statistics (latest, first/previous, delta, min, max, count)
 * for a chronologically sorted trend series returned by buildTrendChartSeries.
 * @param {TrendChartPoint[] | null | undefined} series
 * @returns {TrendSeriesSummary | null}
 */
export function summarizeTrendSeries(series) {
  if (!Array.isArray(series) || series.length === 0) return null;
  const firstPoint = series[0];
  const latestPoint = series[series.length - 1];
  if (!firstPoint || !latestPoint) return null;
  const first = firstPoint.value;
  const latest = latestPoint.value;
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
 * @param {unknown} value
 * @param {string} [unit]
 * @returns {string}
 */
export function formatMetricValue(value, unit = "") {
  if (typeof value !== "number" || !Number.isFinite(value)) return "—";
  const rounded = Number(value.toFixed(2));
  return unit ? `${rounded} ${unit}` : `${rounded}`;
}

/**
 * Returns an ISO-8601 UTC cutoff timestamp for a chart range ("7d", "30d", "90d", "all"),
 * or undefined when "all" or an unrecognized range is provided.
 * @param {string} range
 * @param {number} [nowMs]
 * @returns {string | undefined}
 */
export function getRangeCutoffIso(range, nowMs = Date.now()) {
  /** @type {Record<string, number>} */
  const daysMap = { "7d": 7, "30d": 30, "90d": 90 };
  const days = daysMap[range];
  if (!days || !Number.isFinite(nowMs)) return undefined;
  return new Date(nowMs - days * 86400000).toISOString();
}
