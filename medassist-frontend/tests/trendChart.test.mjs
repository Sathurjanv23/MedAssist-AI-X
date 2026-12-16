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

test("buildTrendChartSeries excludes missing, null, empty, and invalid timestamps", () => {
  const input = [
    { metric: "weight_kg", currentValue: 70 },
    { metric: "weight_kg", currentValue: 71, recordedAt: null },
    { metric: "weight_kg", currentValue: 72, recordedAt: "" },
    { metric: "weight_kg", currentValue: 73, recordedAt: "not-a-date" },
    { metric: "weight_kg", currentValue: Number.NaN, recordedAt: "2026-12-10T10:00:00Z" },
    { metric: "weight_kg", currentValue: Number.POSITIVE_INFINITY, recordedAt: "2026-12-10T10:00:00Z" },
    { metric: "weight_kg", currentValue: 74.5, recordedAt: "2026-12-12T08:30:00Z" },
  ];

  const series = buildTrendChartSeries(input, "weight_kg");
  assert.equal(series.length, 1);
  assert.equal(series[0].value, 74.5);
});

test("buildTrendChartSeries handles empty input and single observation", () => {
  assert.deepEqual(buildTrendChartSeries([], "sleep_hours"), []);
  assert.deepEqual(buildTrendChartSeries(null, "sleep_hours"), []);

  const single = buildTrendChartSeries(
    [{ metric: "sleep_hours", currentValue: 7.5, recordedAt: "2026-12-15T07:00:00Z" }],
    "sleep_hours"
  );
  assert.equal(single.length, 1);
  assert.equal(single[0].value, 7.5);
});
