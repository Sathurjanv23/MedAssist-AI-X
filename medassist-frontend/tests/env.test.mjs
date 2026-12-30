import test from "node:test";
import assert from "node:assert/strict";
import { validatePublicEnv } from "../src/lib/env.js";

test("validatePublicEnv returns defaults when variables are unset", () => {
  const result = validatePublicEnv({});
  assert.equal(result.apiUrl, "http://localhost:8080");
  assert.equal(result.wsUrl, "ws://localhost:8080/ws");
});

test("validatePublicEnv accepts valid HTTPS/WSS URLs and trims trailing slashes", () => {
  const result = validatePublicEnv({
    NEXT_PUBLIC_API_URL: "https://api.medassist.ai///",
    NEXT_PUBLIC_WS_URL: "wss://api.medassist.ai/ws/",
  });
  assert.equal(result.apiUrl, "https://api.medassist.ai");
  assert.equal(result.wsUrl, "wss://api.medassist.ai/ws");
});

test("validatePublicEnv rejects invalid API and WebSocket URL protocols", () => {
  assert.throws(
    () => validatePublicEnv({ NEXT_PUBLIC_API_URL: "ftp://api.medassist.ai" }),
    /Invalid NEXT_PUBLIC_API_URL/
  );
  assert.throws(
    () => validatePublicEnv({ NEXT_PUBLIC_WS_URL: "http://api.medassist.ai/ws" }),
    /Invalid NEXT_PUBLIC_WS_URL/
  );
});

test("validatePublicEnv rejects server-only secrets prefixed with NEXT_PUBLIC_", () => {
  assert.throws(
    () =>
      validatePublicEnv({
        NEXT_PUBLIC_JWT_SECRET: "synthetic-placeholder",
      }),
    /Forbidden server-only secret exposed/
  );
  assert.throws(
    () =>
      validatePublicEnv({
        NEXT_PUBLIC_MONGODB_URI: "mongodb://localhost:27017/test",
      }),
    /Forbidden server-only secret exposed/
  );
});
