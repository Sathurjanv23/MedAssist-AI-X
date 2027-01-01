import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";

const frontendRoot = process.cwd();
const repoRoot = path.resolve(frontendRoot, "..");

test("frontend Node LTS runtime contract stays aligned across .nvmrc, package.json, Dockerfile, and CI", () => {
  const nvmrc = fs.readFileSync(path.join(frontendRoot, ".nvmrc"), "utf8").trim();
  const pkg = JSON.parse(fs.readFileSync(path.join(frontendRoot, "package.json"), "utf8"));
  const dockerfile = fs.readFileSync(path.join(frontendRoot, "Dockerfile"), "utf8");
  const frontendCi = fs.readFileSync(
    path.join(repoRoot, ".github", "workflows", "frontend-ci.yml"),
    "utf8"
  );

  assert.equal(nvmrc, "22", ".nvmrc must pin Node 22 LTS");
  assert.equal(pkg.engines?.node, ">=22.0.0", "package.json engines.node must require >=22.0.0");
  assert.match(
    pkg.devDependencies?.["@types/node"] ?? "",
    /^\^?22\b/,
    "@types/node must match Node 22 LTS"
  );
  assert.match(
    dockerfile,
    /FROM\s+node:22-alpine\s+AS\s+runner/,
    "Dockerfile runner must use node:22-alpine"
  );
  assert.match(frontendCi, /node-version:\s*['"]?22['"]?/, "frontend-ci.yml must run Node 22");
});
