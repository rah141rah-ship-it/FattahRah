import test from "node:test";
import assert from "node:assert/strict";
import { mkdtemp, writeFile, rm } from "node:fs/promises";
import os from "node:os";
import path from "node:path";
import { runCommand, recognizePdf } from "../src/pdf-ocr-worker.js";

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

function makeTextPdf(text) {
  const stream = `BT /F1 18 Tf 20 80 Td (${text}) Tj ET`;
  const objects = [
    "<< /Type /Catalog /Pages 2 0 R >>",
    "<< /Type /Pages /Kids [3 0 R] /Count 1 >>",
    "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 420 180] /Resources << /Font << /F1 4 0 R >> >> /Contents 5 0 R >>",
    "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>",
    `<< /Length ${Buffer.byteLength(stream)} >>\nstream\n${stream}\nendstream`
  ];
  let pdf = "%PDF-1.4\n";
  const offsets = [0];
  for (let i = 0; i < objects.length; i += 1) {
    offsets.push(Buffer.byteLength(pdf));
    pdf += `${i + 1} 0 obj\n${objects[i]}\nendobj\n`;
  }
  const xrefOffset = Buffer.byteLength(pdf);
  pdf += `xref\n0 ${objects.length + 1}\n0000000000 65535 f \n`;
  for (const offset of offsets.slice(1)) pdf += `${String(offset).padStart(10, "0")} 00000 n \n`;
  pdf += `trailer\n<< /Size ${objects.length + 1} /Root 1 0 R >>\nstartxref\n${xrefOffset}\n%%EOF\n`;
  return Buffer.from(pdf, "binary");
}

test("Tesseract installation includes Persian and English trained data", async () => {
  const languages = await runCommand("tesseract", ["--list-langs"]);
  assert.match(languages.toString("utf8"), /fas/);
  assert.match(languages.toString("utf8"), /eng/);
});

test("OCR worker renders a PDF page and recognizes its text", async () => {
  const directory = await mkdtemp(path.join(os.tmpdir(), "fattahrah-ocr-test-"));
  const filePath = path.join(directory, "sample.pdf");
  try {
    await writeFile(filePath, makeTextPdf("FATTAH RAH OCR TEST"));
    const text = await recognizePdf({ filePath, pageCount: 1, tempRoot: directory });
    assert.match(text, /FATTAH/i);
    assert.match(text, /صفحه 1/);
  } finally {
    await rm(directory, { recursive: true, force: true });
  }
});

test("OCR worker recognizes Persian text from a scanned PDF page", async () => {
  const directory = await mkdtemp(path.join(os.tmpdir(), "fattahrah-persian-ocr-test-"));
  const filePath = path.join(directory, "persian-scan.pdf");
  const script = [
    "from PIL import Image, ImageDraw, ImageFont",
    "import sys",
    "font = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf', 96)",
    "image = Image.new('RGB', (2400, 420), 'white')",
    "draw = ImageDraw.Draw(image)",
    "draw.text((1300, 90), 'قانون و مقررات راه و راهداری', font=font, fill='black', direction='rtl', language='fa', anchor='ra')",
    "image.save(sys.argv[1], 'PDF', resolution=200)"
  ].join("\n");
  try {
    await runCommand("python3", ["-c", script, filePath]);
    const text = await recognizePdf({ filePath, pageCount: 1, tempRoot: directory });
    assert.match(text, /قانون/);
  } finally {
    await rm(directory, { recursive: true, force: true });
  }
});
