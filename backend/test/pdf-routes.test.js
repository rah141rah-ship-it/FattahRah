import test from "node:test";
import assert from "node:assert/strict";
import Fastify from "fastify";
import { mkdtemp, readFile, readdir, rm } from "node:fs/promises";
import os from "node:os";
import path from "node:path";
import { pdfRoutes } from "../src/pdf-routes.js";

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
  for (const offset of offsets.slice(1)) pdf += `${String(offset).padStart(10, "0")} 00000 n \n`;
  pdf += `trailer\n<< /Size ${objects.length + 1} /Root 1 0 R >>\nstartxref\n${xrefOffset}\n%%EOF\n`;
  return Buffer.from(pdf, "binary");
}

function multipartPdf(buffer) {
  const boundary = "----FattahRahTestBoundary";
  const head = Buffer.from(
    `--${boundary}\r\nContent-Disposition: form-data; name="file"; filename="sample.pdf"\r\nContent-Type: application/pdf\r\n\r\n`
  );
  const tail = Buffer.from(`\r\n--${boundary}--\r\n`);
  return {
    payload: Buffer.concat([head, buffer, tail]),
    contentType: `multipart/form-data; boundary=${boundary}`
  };
}

test("uploads PDF into draft storage, rejects duplicate and serves only stored asset", async () => {
  const storage = await mkdtemp(path.join(os.tmpdir(), "fattahrah-pdf-test-"));
  const previousStorage = process.env.PDF_STORAGE_DIR;
  process.env.PDF_STORAGE_DIR = storage;
  let stored = null;
  let nextAssetId = 40;

  const client = {
    async query(sql, params = []) {
      if (sql === "BEGIN" || sql === "COMMIT" || sql === "ROLLBACK") return { rowCount: 0, rows: [] };
      if (sql.includes("SELECT id,document_id,created_by,review_status")) {
        return { rowCount: 1, rows: [{ id: 8, document_id: 12, created_by: "tester", review_status: "DRAFT" }] };
      }
      if (sql.includes("SELECT id,version_id FROM document_pdf_assets")) {
        return stored && stored.sha256 === params[1]
          ? { rowCount: 1, rows: [{ id: stored.id, version_id: 8 }] }
          : { rowCount: 0, rows: [] };
      }
      if (sql.includes("INSERT INTO document_pdf_assets")) {
        stored = {
          id: ++nextAssetId,
          storage_key: params[3],
          sha256: params[4],
          byte_size: params[5]
        };
        return { rowCount: 1, rows: [{ id: stored.id }] };
      }
      return { rowCount: 1, rows: [] };
    },
    release() {}
  };
  const pool = {
    async connect() { return client; },
    async query() {
      if (!stored) return { rowCount: 0, rows: [] };
      return { rowCount: 1, rows: [{
        storage_key: stored.storage_key,
        original_name: "sample.pdf",
        byte_size: stored.byte_size
      }] };
    }
  };

  const app = Fastify();
  app.decorateRequest("principal", null);
  app.addHook("preHandler", async request => {
    request.principal = { subject: "tester", roles: ["editor"] };
  });
  await app.register(pdfRoutes, { pool });
  await app.ready();

  try {
    const pdf = makeTextPdf("FattahRah Upload Integration PDF");
    const multipart = multipartPdf(pdf);
    const uploaded = await app.inject({
      method: "POST",
      url: "/api/v1/admin/documents/12/versions/8/pdf",
      headers: { "content-type": multipart.contentType },
      payload: multipart.payload
    });
    assert.equal(uploaded.statusCode, 201, uploaded.body);
    const uploadResult = uploaded.json();
    assert.equal(uploadResult.page_count, 1);
    assert.ok(uploadResult.extracted_text_length > 20);
    assert.equal(uploadResult.workflow_status, "DRAFT");
    assert.equal((await readdir(storage)).length, 1);

    const duplicate = await app.inject({
      method: "POST",
      url: "/api/v1/admin/documents/12/versions/8/pdf",
      headers: { "content-type": multipart.contentType },
      payload: multipart.payload
    });
    assert.equal(duplicate.statusCode, 200, duplicate.body);
    assert.equal(duplicate.json().duplicate, true);
    assert.equal((await readdir(storage)).length, 1);

    const download = await app.inject({ method: "GET", url: "/api/v1/documents/12/pdf" });
    assert.equal(download.statusCode, 200);
    assert.match(download.headers["content-type"], /application\/pdf/);
    assert.deepEqual(download.rawPayload, pdf);
    assert.deepEqual(await readFile(path.join(storage, stored.storage_key)), pdf);
  } finally {
    await app.close();
    if (previousStorage === undefined) delete process.env.PDF_STORAGE_DIR;
    else process.env.PDF_STORAGE_DIR = previousStorage;
    await rm(storage, { recursive: true, force: true });
  }
});
