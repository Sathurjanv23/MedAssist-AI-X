import test from "node:test";
import assert from "node:assert/strict";
import { buildTrendChartSeries, METRIC_META } from "../src/lib/trendChart.js";

test("buildTrendChartSeries sorts chronologically and preserves zero values", () => {
  const input = [
    { metric: "daily_steps", currentValue: 8500, recordedAt: "2026-12-10T10:00:00" },
    { metric: "daily_steps", currentValue: 0, recordedAt: "2026-12-08T10:00:00" },
    { metric: "weight_kg", currentValue: 70, recordedAt: "2026-12-09T10:00:00" },
    { metric: "daily_steps", currentValue: null, recordedAt: "2026-12-11T10:00:00" },
  ];

  const series = buildTrendChartSeries(input, "daily_steps");
  assert.equal(series.length, 2);
  assert.equal(series[0].value, 0);
  assert.equal(series[1].value, 8500);
  assert.equal(series[0].unit, METRIC_META.daily_steps.unit);
});
