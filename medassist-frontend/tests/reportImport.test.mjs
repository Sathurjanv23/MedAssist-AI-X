import test from "node:test";
import assert from "node:assert/strict";
import { buildReportImportCandidates } from "../src/lib/reportImport.js";

test("buildReportImportCandidates maps, normalizes units, and defaults selected to false", () => {
  const candidates = buildReportImportCandidates({
    id: "rep-123",
    reportDate: "2026-12-10T09:00:00Z",
    labValues: [
      { name: "Weight", value: 154, unit: "lbs" },
      { name: "Height", value: 70, unit: "in" },
      { name: "Cholesterol", value: 180, unit: "mg/dL" },
      { name: "Sleep", value: -2, unit: "hrs" },
    ],
  });

  assert.equal(candidates.length, 4);

  assert.equal(candidates[0].metric, "weight_kg");
  assert.equal(candidates[0].unit, "kg");
  assert.equal(candidates[0].supported, true);
  assert.equal(candidates[0].selected, false);
  assert.equal(candidates[0].source, "report:rep-123");
  assert.equal(candidates[0].recordedAt, "2026-12-10T09:00:00Z");
  assert.equal(candidates[0].value, 69.9);

  assert.equal(candidates[1].metric, "height_cm");
  assert.equal(candidates[1].unit, "cm");
  assert.equal(candidates[1].value, 177.8);
  assert.equal(candidates[1].supported, true);
  assert.equal(candidates[1].selected, false);

  assert.equal(candidates[2].supported, false);
  assert.equal(candidates[2].selected, false);

  assert.equal(candidates[3].supported, false);
  assert.equal(candidates[3].selected, false);
});

test("buildReportImportCandidates handles missing or empty labValues safely", () => {
  assert.deepEqual(buildReportImportCandidates(null), []);
  assert.deepEqual(buildReportImportCandidates({ id: "rep-1" }), []);
});
