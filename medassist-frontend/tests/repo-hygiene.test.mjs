import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import path from "node:path";

const repoRoot = path.resolve(process.cwd(), "..");

test("repository .gitattributes enforces LF line endings for cross-platform formatting", () => {
  const gitattributesPath = path.join(repoRoot, ".gitattributes");
  assert.equal(fs.existsSync(gitattributesPath), true, ".gitattributes must exist");
  const content = fs.readFileSync(gitattributesPath, "utf8");
  assert.match(content, /\*\s+text=auto\s+eol=lf/);
});

test("OCR service uses modern pymupdf import instead of deprecated fitz alias", () => {
  const ocrAppPath = path.join(repoRoot, "medassist-backend", "docker", "ocr-service", "app.py");
  const content = fs.readFileSync(ocrAppPath, "utf8");
  assert.match(content, /^import pymupdf\b/m);
  assert.doesNotMatch(content, /^import fitz\b/m);
});
