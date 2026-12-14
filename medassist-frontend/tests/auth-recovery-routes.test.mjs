import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";

const authDir = path.join(process.cwd(), "src", "app", "(auth)");

test("auth recovery and verification pages target expected API endpoints", () => {
  const forgot = fs.readFileSync(path.join(authDir, "forgot-password", "page.jsx"), "utf8");
  const reset = fs.readFileSync(path.join(authDir, "reset-password", "page.jsx"), "utf8");
  const verify = fs.readFileSync(path.join(authDir, "verify-email", "page.jsx"), "utf8");

  assert.match(forgot, /\/api\/auth\/forgot-password/);
  assert.match(reset, /\/api\/auth\/reset-password/);
  assert.match(verify, /\/api\/auth\/verify-email/);
});
