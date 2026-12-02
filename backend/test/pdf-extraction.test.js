import test from "node:test";
import assert from "node:assert/strict";
import { extractPdfText } from "../src/pdf-routes.js";

function makeTextPdf(text) {
  const stream = `BT /F1 12 Tf 20 80 Td (${text}) Tj ET`;
  const objects = [
    "<< /Type /Catalog /Pages 2 0 R >>",
    "<< /Type /Pages /Kids [3 0 R] /Count 1 >>",
    "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 300 144] /Resources << /Font << /F1 4 0 R >> >> /Contents 5 0 R >>",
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
  for (const offset of offsets.slice(1)) {
    pdf += `${String(offset).padStart(10, "0")} 00000 n \n`;
  }
  pdf += `trailer\n<< /Size ${objects.length + 1} /Root 1 0 R >>\nstartxref\n${xrefOffset}\n%%EOF\n`;
  return Buffer.from(pdf, "binary");
}

test("extracts searchable text and page count from a real PDF byte buffer", async () => {
  const result = await extractPdfText(makeTextPdf("FattahRah Test PDF"));
  assert.equal(result.pageCount, 1);
  assert.match(result.text, /FattahRah Test PDF/);
  assert.match(result.text, /صفحه 1/);
});

test("marks image-only or textless PDFs for asynchronous OCR", async () => {
  const result = await extractPdfText(makeTextPdf(""));
  assert.equal(result.pageCount, 1);
  assert.equal(result.text, "");
  assert.equal(result.needsOcr, true);
});

test("rejects malformed PDF data", async () => {
  await assert.rejects(() => extractPdfText(Buffer.from("%PDF-not-a-valid-document")));
});
