import test from "node:test";
import assert from "node:assert/strict";
import { kgToLbs, lbsToKg, cmToInches, inchesToCm } from "../src/lib/units.js";

test("kgToLbs and lbsToKg convert accurately", () => {
  assert.equal(kgToLbs(70), 154.3);
  assert.equal(lbsToKg(154.3), 70);
});

test("cmToInches and inchesToCm convert accurately", () => {
  assert.equal(cmToInches(175), 68.9);
  assert.equal(inchesToCm(68.9), 175);
});

test("repeated metric-imperial-metric conversion preserves canonical value", () => {
  const originalKg = 72.4;
  const lbs = kgToLbs(originalKg);
  const backToKg = lbsToKg(lbs);
  assert.ok(Math.abs(backToKg - originalKg) <= 0.1);
});
