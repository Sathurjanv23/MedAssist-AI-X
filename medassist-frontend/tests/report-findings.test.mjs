import test from "node:test";
import assert from "node:assert/strict";

test("normalizes backend keyFindings and labValues contracts", () => {
  const analysisResult = {
    keyFindings: ["Fasting glucose 140 mg/dL"],
    labValues: [{ name: "Glucose", value: "140", unit: "mg/dL" }],
  };

  const findings = analysisResult.findings ?? analysisResult.keyFindings ?? [];
  assert.equal(findings.length, 1);
  assert.equal(findings[0], "Fasting glucose 140 mg/dL");

  const entries = analysisResult.labValues.map((item) => [
    item.name,
    [item.value, item.unit].filter(Boolean).join(" "),
  ]);
  assert.deepEqual(entries, [["Glucose", "140 mg/dL"]]);
});
