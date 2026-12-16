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
    .filter((t) => t && t.metric === metric && typeof t.currentValue === "number" && Number.isFinite(t.currentValue))
    .map((t) => {
      const ts = t.recordedAt ? new Date(t.recordedAt).getTime() : 0;
      const safeTs = Number.isNaN(ts) ? 0 : ts;
      return {
        ts: safeTs,
        recordedAt: t.recordedAt || "",
        dateLabel: t.recordedAt ? new Date(t.recordedAt).toLocaleDateString() : "",
        value: t.currentValue,
        unit: meta.unit,
        label: meta.label,
      };
    })
    .sort((a, b) => a.ts - b.ts);
}
