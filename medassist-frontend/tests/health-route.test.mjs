import test from "node:test";
import assert from "node:assert/strict";
import { GET } from "../src/app/api/health/route.js";

test("GET /api/health returns 200 OK with service status payload", async () => {
  const response = await GET();
  assert.equal(response.status, 200);
  const body = await response.json();
  assert.equal(body.status, "ok");
  assert.equal(body.service, "medassist-frontend");
  assert.ok(typeof body.timestamp === "string" && !Number.isNaN(Date.parse(body.timestamp)));
});
