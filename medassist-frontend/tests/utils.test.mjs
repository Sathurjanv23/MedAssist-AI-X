import test from "node:test";
import assert from "node:assert/strict";
import {
  calculateBMI,
  getBMICategory,
  getHealthGrade,
  getRiskColor,
  formatFileSize,
  slugify,
  truncate,
  cn,
} from "../src/lib/utils.js";
import { buildSyntheticUser, buildSyntheticTrendPoint } from "./helpers/syntheticFixtures.mjs";

test("calculateBMI and getBMICategory classify standard BMI ranges accurately", () => {
  assert.equal(calculateBMI(70, 175), 22.9);
  assert.equal(getBMICategory(17.5).category, "Underweight");
  assert.equal(getBMICategory(22.9).category, "Normal");
  assert.equal(getBMICategory(27.0).category, "Overweight");
  assert.equal(getBMICategory(32.5).category, "Obese");
});

test("getHealthGrade and getRiskColor return expected bands", () => {
  assert.equal(getHealthGrade(95).grade, "Excellent");
  assert.equal(getHealthGrade(80).grade, "Good");
  assert.equal(getHealthGrade(65).grade, "Fair");
  assert.equal(getHealthGrade(40).grade, "Poor");

  assert.ok(getRiskColor("LOW").includes("emerald"));
  assert.ok(getRiskColor("MEDIUM").includes("amber"));
  assert.ok(getRiskColor("HIGH").includes("red-500"));
  assert.ok(getRiskColor("CRITICAL").includes("animate-pulse"));
  assert.ok(getRiskColor("UNKNOWN").includes("muted"));
});

test("formatFileSize, slugify, truncate, and cn format strings cleanly", () => {
  assert.equal(formatFileSize(512), "512 B");
  assert.equal(formatFileSize(2048), "2.0 KB");
  assert.equal(formatFileSize(3 * 1024 * 1024), "3.0 MB");

  assert.equal(slugify("Complete Blood Count (CBC)"), "complete-blood-count-cbc");
  assert.equal(truncate("short", 10), "short");
  assert.equal(truncate("1234567890abcdef", 10), "1234567890...");
  assert.equal(cn("px-2", "px-4", false && "hidden"), "px-4");
});

test("syntheticFixtures produce non-PII @example.com defaults", () => {
  const user = buildSyntheticUser();
  const trend = buildSyntheticTrendPoint();
  assert.ok(user.email.endsWith("@example.com"));
  assert.equal(trend.metric, "weight_kg");
});
