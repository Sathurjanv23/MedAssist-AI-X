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

test("buildReportImportCandidates rejects null, undefined, blank, boolean, array, and object values while preserving 0", () => {
  const candidates = buildReportImportCandidates({
    id: "rep-val",
    reportDate: "2026-12-10T09:00:00Z",
    labValues: [
      { name: "Weight", value: null, unit: "kg" },
      { name: "Weight", value: undefined, unit: "kg" },
      { name: "Steps", value: "", unit: "steps" },
      { name: "Steps", value: "   ", unit: "steps" },
      { name: "Sleep", value: true, unit: "hrs" },
      { name: "Sleep", value: false, unit: "hrs" },
      { name: "Water", value: [], unit: "L" },
      { name: "Water", value: {}, unit: "L" },
      { name: "Steps", value: 0, unit: "steps" },
    ],
  });

  assert.equal(candidates.length, 9);
  for (let i = 0; i < 8; i++) {
    assert.equal(candidates[i].supported, false, `index ${i} should be rejected`);
    assert.equal(candidates[i].value, null, `index ${i} value should be null`);
    assert.equal(candidates[i].selected, false);
  }
  assert.equal(candidates[8].supported, true);
  assert.equal(candidates[8].value, 0);
  assert.equal(candidates[8].unit, "steps");
  assert.equal(candidates[8].selected, false);
});

test("buildReportImportCandidates converts mL->L, m->cm, minutes->hrs and rejects unsupported or missing units", () => {
  const candidates = buildReportImportCandidates({
    id: "rep-units",
    reportDate: "2026-12-10T09:00:00Z",
    labValues: [
      { name: "Water", value: 500, unit: "mL" },
      { name: "Height", value: 1.75, unit: "m" },
      { name: "Sleep", value: 90, unit: "minutes" },
      { name: "Weight", value: 70, unit: "" },
      { name: "Weight", value: 70, unit: "stones" },
    ],
  });

  assert.equal(candidates.length, 5);
  assert.equal(candidates[0].value, 0.5);
  assert.equal(candidates[0].unit, "L");
  assert.equal(candidates[0].supported, true);

  assert.equal(candidates[1].value, 175);
  assert.equal(candidates[1].unit, "cm");
  assert.equal(candidates[1].supported, true);

  assert.equal(candidates[2].value, 1.5);
  assert.equal(candidates[2].unit, "hrs");
  assert.equal(candidates[2].supported, true);

  assert.equal(candidates[3].supported, false);
  assert.equal(candidates[3].selected, false);

  assert.equal(candidates[4].supported, false);
  assert.equal(candidates[4].selected, false);
});

test("buildReportImportCandidates rejects 0 weight/height, fractional steps, missing report.id, and preserves 1 mL precision", () => {
  assert.deepEqual(
    buildReportImportCandidates({ labValues: [{ name: "Weight", value: 70, unit: "kg" }] }),
    []
  );

  const candidates = buildReportImportCandidates({
    id: "rep-prec",
    reportDate: "not-a-date",
    labValues: [
      { name: "Weight", value: 0, unit: "kg" },
      { name: "Height", value: 0, unit: "cm" },
      { name: "Steps", value: 1234.5, unit: "steps" },
      { name: "Water", value: 1, unit: "mL" },
      { name: "Water", value: 0, unit: "L" },
    ],
  });

  assert.equal(candidates.length, 5);
  assert.equal(candidates[0].supported, false);
  assert.equal(candidates[1].supported, false);
  assert.equal(candidates[2].supported, false);
  assert.equal(candidates[3].supported, true);
  assert.equal(candidates[3].value, 0.001);
  assert.equal(candidates[3].unit, "L");
  assert.equal(candidates[3].recordedAt, null);
  assert.equal(candidates[4].supported, true);
  assert.equal(candidates[4].value, 0);
});

test("buildReportImportCandidates rejects impossible calendar dates like 2026-02-30", () => {
  const candidates = buildReportImportCandidates({
    id: "rep-cal",
    reportDate: "2026-02-30T10:00:00Z",
    labValues: [{ name: "Weight", value: 70, unit: "kg" }],
  });

  assert.equal(candidates.length, 1);
  assert.equal(candidates[0].recordedAt, null);
  assert.equal(candidates[0].dateNeedsReview, true);
});

test("buildReportImportCandidates rejects non-ISO and ambiguous dates and preserves raw fields on rejected branches", () => {
  const nonIso = buildReportImportCandidates({
    id: "rep-noniso",
    reportDate: "02/30/2026",
    labValues: [
      { name: "Cholesterol", value: 180, unit: "mg/dL" },
      { name: "Weight", value: 70, unit: "stones" },
    ],
  });
  assert.equal(nonIso[0].recordedAt, null);
  assert.equal(nonIso[0].dateNeedsReview, true);
  assert.equal(nonIso[0].rawValue, 180);
  assert.equal(nonIso[0].rawUnit, "mg/dL");
  assert.equal(nonIso[1].rawValue, 70);
  assert.equal(nonIso[1].rawUnit, "stones");
  assert.equal(nonIso[1].dateNeedsReview, true);

  const ambiguous = buildReportImportCandidates({
    id: "rep-ambig",
    reportDate: "03/04/2026",
    labValues: [{ name: "Weight", value: 70, unit: "kg" }],
  });
  assert.equal(ambiguous[0].recordedAt, null);
  assert.equal(ambiguous[0].dateNeedsReview, true);
});

test("buildReportImportCandidates preserves rawValue/rawUnit and flags missing reportDate for review", () => {
  const candidates = buildReportImportCandidates({
    id: "rep-raw",
    createdAt: "2026-12-15T08:00:00Z",
    labValues: [{ name: "Water", value: 500, unit: "mL" }],
  });

  assert.equal(candidates.length, 1);
  assert.equal(candidates[0].rawValue, 500);
  assert.equal(candidates[0].rawUnit, "mL");
  assert.equal(candidates[0].value, 0.5);
  assert.equal(candidates[0].unit, "L");
  assert.equal(candidates[0].recordedAt, null);
  assert.equal(candidates[0].dateNeedsReview, true);
});
