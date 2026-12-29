import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";

const SRC_ROOT = path.resolve(process.cwd(), "src");

function collectSourceFiles(dir) {
  if (!fs.existsSync(dir)) return [];
  const entries = fs.readdirSync(dir, { withFileTypes: true });
  const files = [];
  for (const entry of entries) {
    const full = path.join(dir, entry.name);
    if (entry.isDirectory()) {
      files.push(...collectSourceFiles(full));
    } else if (/\.(js|jsx|ts|tsx|mjs)$/.test(entry.name)) {
      files.push(full);
    }
  }
  return files;
}

function extractImportSpecifiers(content) {
  const specs = [];
  const regex = /(?:import|export)\s+(?:[^'"]*?\s+from\s+)?["']([^"']+)["']/g;
  let match;
  while ((match = regex.exec(content)) !== null) {
    specs.push(match[1]);
  }
  return specs;
}

test("src/lib modules must not import from src/app or src/components", () => {
  const libFiles = collectSourceFiles(path.join(SRC_ROOT, "lib"));
  const violations = [];
  for (const file of libFiles) {
    const specs = extractImportSpecifiers(fs.readFileSync(file, "utf8"));
    for (const spec of specs) {
      if (spec.startsWith("@/app") || spec.startsWith("@/components")) {
        violations.push(`${path.relative(SRC_ROOT, file)} -> ${spec}`);
      }
    }
  }
  assert.deepEqual(violations, []);
});

test("src/store modules must not import from src/app or src/components", () => {
  const storeFiles = collectSourceFiles(path.join(SRC_ROOT, "store"));
  const violations = [];
  for (const file of storeFiles) {
    const specs = extractImportSpecifiers(fs.readFileSync(file, "utf8"));
    for (const spec of specs) {
      if (spec.startsWith("@/app") || spec.startsWith("@/components")) {
        violations.push(`${path.relative(SRC_ROOT, file)} -> ${spec}`);
      }
    }
  }
  assert.deepEqual(violations, []);
});

test("src/components modules must not import from src/app", () => {
  const componentFiles = collectSourceFiles(path.join(SRC_ROOT, "components"));
  const violations = [];
  for (const file of componentFiles) {
    const specs = extractImportSpecifiers(fs.readFileSync(file, "utf8"));
    for (const spec of specs) {
      if (spec.startsWith("@/app")) {
        violations.push(`${path.relative(SRC_ROOT, file)} -> ${spec}`);
      }
    }
  }
  assert.deepEqual(violations, []);
});
