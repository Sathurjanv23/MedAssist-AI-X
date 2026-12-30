const DEFAULT_API_URL = "http://localhost:8080";
const DEFAULT_WS_URL = "ws://localhost:8080/ws";

const FORBIDDEN_PUBLIC_ENV_PATTERNS = [
  /SECRET/i,
  /PASSWORD/i,
  /PRIVATE_KEY/i,
  /MONGODB_URI/i,
  /AWS_ACCESS_KEY/i,
  /SMTP_PASS/i,
];

function parseUrl(name, raw, allowedProtocols) {
  let parsed;
  try {
    parsed = new URL(raw);
  } catch {
    throw new Error(`Invalid ${name}: expected a valid URL.`);
  }
  if (!allowedProtocols.includes(parsed.protocol)) {
    throw new Error(
      `Invalid ${name}: protocol must be one of ${allowedProtocols.join(", ")}.`
    );
  }
  return raw.replace(/\/+$/, "");
}

/**
 * Validates public NEXT_PUBLIC_* frontend environment variables and blocks
 * accidental exposure of server-only secrets under the NEXT_PUBLIC_ prefix.
 */
export function validatePublicEnv(env = process.env) {
  const keys = Object.keys(env || {});
  const leakedKeys = keys.filter(
    (key) =>
      key.startsWith("NEXT_PUBLIC_") &&
      FORBIDDEN_PUBLIC_ENV_PATTERNS.some((pattern) => pattern.test(key))
  );

  if (leakedKeys.length > 0) {
    throw new Error(
      `Forbidden server-only secret exposed via public env prefix: ${leakedKeys.join(", ")}`
    );
  }

  const rawApiUrl = (env?.NEXT_PUBLIC_API_URL || DEFAULT_API_URL).trim();
  const rawWsUrl = (env?.NEXT_PUBLIC_WS_URL || DEFAULT_WS_URL).trim();

  const apiUrl = parseUrl("NEXT_PUBLIC_API_URL", rawApiUrl, ["http:", "https:"]);
  const wsUrl = parseUrl("NEXT_PUBLIC_WS_URL", rawWsUrl, ["ws:", "wss:"]);

  return { apiUrl, wsUrl };
}

export function getPublicEnv(env = process.env) {
  return validatePublicEnv(env);
}
