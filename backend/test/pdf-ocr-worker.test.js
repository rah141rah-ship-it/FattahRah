import test from "node:test";
import assert from "node:assert/strict";
import { runCommand } from "../src/pdf-ocr-worker.js";

test("OCR command runner captures bounded stdout", async () => {
  const result = await runCommand(process.execPath, ["-e", "process.stdout.write('سلام OCR')"]);
  assert.equal(result.toString("utf8"), "سلام OCR");
});

test("OCR command runner rejects commands that exceed the timeout", async () => {
  await assert.rejects(
    () => runCommand(process.execPath, ["-e", "setTimeout(() => {}, 1000)"], { timeoutMs: 30 }),
    error => error.code === "OCR_TIMEOUT"
  );
});

test("OCR command runner enforces an output ceiling", async () => {
  await assert.rejects(
    () => runCommand(process.execPath, ["-e", "process.stdout.write('x'.repeat(5000))"], { maxOutputBytes: 100 }),
    error => error.code === "OCR_OUTPUT_LIMIT"
  );
});
