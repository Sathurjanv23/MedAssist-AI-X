import test from "node:test";
import assert from "node:assert/strict";
import {
  buildTrendChartSeries,
  summarizeTrendSeries,
  formatMetricValue,
  getRangeCutoffIso,
  METRIC_META,
} from "../src/lib/trendChart.js";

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
    {
      metric: "weight_kg",
      currentValue: Number.POSITIVE_INFINITY,
      recordedAt: "2026-12-10T10:00:00Z",
    },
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

test("summarizeTrendSeries computes latest, first, delta, min, max, and count", () => {
  assert.equal(summarizeTrendSeries([]), null);
  assert.equal(summarizeTrendSeries(null), null);

  const single = summarizeTrendSeries([{ value: 0 }]);
  assert.deepEqual(single, {
    latest: 0,
    first: 0,
    delta: 0,
    min: 0,
    max: 0,
    count: 1,
  });

  const multi = summarizeTrendSeries([{ value: 70.2 }, { value: 69.5 }, { value: 71.0 }]);
  assert.deepEqual(multi, {
    latest: 71.0,
    first: 70.2,
    delta: 0.8,
    min: 69.5,
    max: 71.0,
    count: 3,
  });
});

test("formatMetricValue formats numbers with consistent precision and unit", () => {
  assert.equal(formatMetricValue(0, "steps"), "0 steps");
  assert.equal(formatMetricValue(7.5, "hrs"), "7.5 hrs");
  assert.equal(formatMetricValue(70.256, "kg"), "70.26 kg");
  assert.equal(formatMetricValue(8000), "8000");
  assert.equal(formatMetricValue(null, "kg"), "—");
  assert.equal(formatMetricValue(NaN, "kg"), "—");
});

test("getRangeCutoffIso computes deterministic UTC ISO boundaries", () => {
  const now = Date.UTC(2026, 11, 16, 12, 0, 0);
  assert.equal(getRangeCutoffIso("7d", now), "2026-12-09T12:00:00.000Z");
  assert.equal(getRangeCutoffIso("30d", now), "2026-11-16T12:00:00.000Z");
  assert.equal(getRangeCutoffIso("90d", now), "2026-09-17T12:00:00.000Z");
  assert.equal(getRangeCutoffIso("all", now), undefined);
  assert.equal(getRangeCutoffIso("invalid", now), undefined);
});
