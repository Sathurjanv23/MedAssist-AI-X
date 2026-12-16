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
