import test from "node:test";
import assert from "node:assert/strict";
import Fastify from "fastify";
import { mkdtemp, readFile, readdir, rm } from "node:fs/promises";
import os from "node:os";
import path from "node:path";
import { randomUUID } from "node:crypto";
import { pdfRoutes } from "../src/pdf-routes.js";
import { claimPdfOcrJob, completePdfOcrJob, failPdfOcrJob } from "../src/pdf-ocr-worker.js";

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


test("PDF upload route integrates with real PostgreSQL, protects draft files and enforces ownership", {
  skip: !process.env.TEST_DATABASE_URL
}, async () => {
  const { default: pg } = await import("pg");
  const { Pool } = pg;
  const pool = new Pool({ connectionString: process.env.TEST_DATABASE_URL, max: 3 });
  const storage = await mkdtemp(path.join(os.tmpdir(), "fattahrah-pdf-pg-"));
  const previousStorage = process.env.PDF_STORAGE_DIR;
  process.env.PDF_STORAGE_DIR = storage;
  const marker = randomUUID();
  let documentId;
  let versionId;
  let otherDocumentId;
  let ocrVersionId;
  let editedOcrVersionId;
  const app = Fastify();
  app.decorateRequest("principal", null);
  app.addHook("preHandler", async request => {
    request.principal = {
      subject: request.headers["x-test-user"] || `route-ci-${marker}`,
      roles: request.headers["x-test-admin"] === "true" ? ["admin"] : ["editor"]
    };
  });
  await app.register(pdfRoutes, { pool });
  await app.ready();

  try {
    const document = await pool.query(
      `INSERT INTO documents(title,category,issuer,source_name,source_url,created_by)
       VALUES($1,'آزمون','مرجع CI','CI','https://example.test/ci',$2) RETURNING id`,
      [`PDF route ${marker}`, `route-ci-${marker}`]
    );
    documentId = document.rows[0].id;
    const version = await pool.query(
      `INSERT INTO document_versions(document_id,version_number,body_text,source_name,source_url,created_by)
       VALUES($1,1,'متن اولیه پیش‌نویس','CI','https://example.test/ci',$2) RETURNING id`,
      [documentId, `route-ci-${marker}`]
    );
    versionId = version.rows[0].id;
    await pool.query("UPDATE documents SET current_version_id=$2 WHERE id=$1", [documentId, versionId]);

    const pdf = makeTextPdf("FattahRah Real PostgreSQL PDF Route");
    const multipart = multipartPdf(pdf);
    const uploaded = await app.inject({
      method: "POST",
      url: `/api/v1/admin/documents/${documentId}/versions/${versionId}/pdf`,
      headers: { "content-type": multipart.contentType },
      payload: multipart.payload
    });
    assert.equal(uploaded.statusCode, 201, uploaded.body);
    assert.equal(uploaded.json().workflow_status, "DRAFT");

    const persisted = await pool.query(
      `SELECT a.sha256,a.byte_size,a.storage_key,v.body_text
         FROM document_pdf_assets a
         JOIN document_versions v ON v.id=a.version_id
        WHERE a.document_id=$1 AND a.version_id=$2`,
      [documentId, versionId]
    );
    assert.equal(persisted.rowCount, 1);
    assert.ok(persisted.rows[0].body_text.includes("FattahRah Real PostgreSQL PDF Route"));
    assert.equal(Number(persisted.rows[0].byte_size), pdf.length);

    const duplicate = await app.inject({
      method: "POST",
      url: `/api/v1/admin/documents/${documentId}/versions/${versionId}/pdf`,
      headers: { "content-type": multipart.contentType },
      payload: multipart.payload
    });
    assert.equal(duplicate.statusCode, 200);
    assert.equal(duplicate.json().duplicate, true);

    const hiddenDraftPdf = await app.inject({ method: "GET", url: `/api/v1/documents/${documentId}/pdf` });
    assert.equal(hiddenDraftPdf.statusCode, 404, "draft PDFs must not be publicly accessible");
    assert.deepEqual(await readFile(path.join(storage, persisted.rows[0].storage_key)), pdf);


    const ocrVersion = await pool.query(
      `INSERT INTO document_versions(document_id,version_number,body_text,source_name,source_url,created_by)
       VALUES($1,2,'متن دستی پیش از OCR','CI','https://example.test/ci',$2) RETURNING id`,
      [documentId, `route-ci-${marker}`]
    );
    ocrVersionId = ocrVersion.rows[0].id;
    const scannedPdf = makeTextPdf("");
    const scannedMultipart = multipartPdf(scannedPdf);
    const queued = await app.inject({
      method: "POST",
      url: `/api/v1/admin/documents/${documentId}/versions/${ocrVersionId}/pdf`,
      headers: { "content-type": scannedMultipart.contentType },
      payload: scannedMultipart.payload
    });
    assert.equal(queued.statusCode, 201, queued.body);
    assert.equal(queued.json().ocr_status, "PENDING");
    assert.equal(queued.json().extracted_text_length, 0);
    const queuedState = await pool.query(
      `SELECT a.ocr_status,a.extracted_text_length,v.body_text,j.status,j.base_body_text
         FROM document_pdf_assets a
         JOIN document_versions v ON v.id=a.version_id
         JOIN pdf_ocr_jobs j ON j.asset_id=a.id
        WHERE a.version_id=$1`,
      [ocrVersionId]
    );
    assert.equal(queuedState.rowCount, 1);
    assert.equal(queuedState.rows[0].ocr_status, "PENDING");
    assert.equal(queuedState.rows[0].status, "PENDING");
    assert.equal(queuedState.rows[0].body_text, "متن دستی پیش از OCR");

    const pendingStatus = await app.inject({
      method: "GET",
      url: `/api/v1/admin/pdf-assets/${queued.json().asset_id}/ocr-status`
    });
    assert.equal(pendingStatus.statusCode, 200);
    assert.equal(pendingStatus.json().ocr_status, "PENDING");
    const otherEditorStatus = await app.inject({
      method: "GET",
      url: `/api/v1/admin/pdf-assets/${queued.json().asset_id}/ocr-status`,
      headers: { "x-test-user": "another-editor" }
    });
    assert.equal(otherEditorStatus.statusCode, 403);
    const adminStatus = await app.inject({
      method: "GET",
      url: `/api/v1/admin/pdf-assets/${queued.json().asset_id}/ocr-status`,
      headers: { "x-test-user": "admin-user", "x-test-admin": "true" }
    });
    assert.equal(adminStatus.statusCode, 200);

    assert.equal(queuedState.rows[0].base_body_text, "متن دستی پیش از OCR");
    const claimedJob = await claimPdfOcrJob(pool);
    assert.ok(claimedJob);
    assert.equal(Number(claimedJob.asset_id), Number(queued.json().asset_id));
    assert.equal(claimedJob.base_body_text, "متن دستی پیش از OCR");
    const recognizedText = "[صفحه 1]\nمتن OCR فارسی برای آزمون یکپارچگی";
    await completePdfOcrJob(pool, claimedJob, recognizedText);
    const completedState = await pool.query(
      `SELECT a.ocr_status,a.extracted_text_length,j.status,v.body_text
         FROM document_pdf_assets a
         JOIN document_versions v ON v.id=a.version_id
         JOIN pdf_ocr_jobs j ON j.asset_id=a.id
        WHERE a.version_id=$1`,
      [ocrVersionId]
    );
    assert.equal(completedState.rows[0].ocr_status, "COMPLETED");
    assert.equal(completedState.rows[0].status, "COMPLETED");
    assert.equal(completedState.rows[0].body_text, recognizedText);
    assert.equal(completedState.rows[0].extracted_text_length, recognizedText.length);
    const completedStatus = await app.inject({
      method: "GET",
      url: `/api/v1/admin/pdf-assets/${queued.json().asset_id}/ocr-status`
    });
    assert.equal(completedStatus.statusCode, 200);
    assert.equal(completedStatus.json().ocr_status, "COMPLETED");

    const editedOcrVersion = await pool.query(
      `INSERT INTO document_versions(document_id,version_number,body_text,source_name,source_url,created_by)
       VALUES($1,3,'متن اولیه نسخه سوم','CI','https://example.test/ci',$2) RETURNING id`,
      [documentId, `route-ci-${marker}`]
    );
    editedOcrVersionId = editedOcrVersion.rows[0].id;
    const queuedAgain = await app.inject({
      method: "POST",
      url: `/api/v1/admin/documents/${documentId}/versions/${editedOcrVersionId}/pdf`,
      headers: { "content-type": scannedMultipart.contentType },
      payload: scannedMultipart.payload
    });
    assert.equal(queuedAgain.statusCode, 201, queuedAgain.body);
    const changedDraftJob = await claimPdfOcrJob(pool);
    assert.ok(changedDraftJob);
    await pool.query(
      "UPDATE pdf_ocr_jobs SET locked_at=now()-interval '4 minutes' WHERE id=$1",
      [changedDraftJob.job_id]
    );
    const recoveredDraftJob = await claimPdfOcrJob(pool);
    assert.equal(recoveredDraftJob.job_id, changedDraftJob.job_id);
    assert.equal(recoveredDraftJob.attempts, 2);
    await pool.query(
      "UPDATE document_versions SET body_text='متن ویرایش‌شده پس از صف' WHERE id=$1",
      [editedOcrVersionId]
    );
    await assert.rejects(
      completePdfOcrJob(pool, recoveredDraftJob, "[صفحه 1] متن OCR نباید جایگزین شود"),
      error => error.code === "OCR_DRAFT_CHANGED"
    );
    await failPdfOcrJob(pool, recoveredDraftJob, Object.assign(
      new Error("پیش‌نویس هنگام OCR ویرایش شد"),
      { permanent: true }
    ));
    const preservedDraft = await pool.query(
      `SELECT a.ocr_status,j.status,v.body_text
         FROM document_pdf_assets a
         JOIN pdf_ocr_jobs j ON j.asset_id=a.id
         JOIN document_versions v ON v.id=a.version_id
        WHERE a.version_id=$1`,
      [editedOcrVersionId]
    );
    assert.equal(preservedDraft.rows[0].ocr_status, "FAILED");
    assert.equal(preservedDraft.rows[0].status, "FAILED");
    assert.equal(preservedDraft.rows[0].body_text, "متن ویرایش‌شده پس از صف");

    const other = await pool.query(
      `INSERT INTO documents(title,category,issuer,source_name,source_url,created_by)
       VALUES($1,'آزمون','مرجع CI','CI','https://example.test/ci',$2) RETURNING id`,
      [`Mismatched PDF owner ${marker}`, `route-ci-${marker}`]
    );
    otherDocumentId = other.rows[0].id;
    await assert.rejects(
      pool.query(
        `INSERT INTO document_pdf_assets
          (document_id,version_id,original_name,storage_key,sha256,byte_size,page_count,extracted_text_length)
         VALUES($1,$2,'mismatch.pdf',$3,$4,100,1,20)`,
        [otherDocumentId, versionId, `mismatch-${marker}.pdf`, "b".repeat(64)]
      ),
      /foreign key|violates foreign key/i
    );
  } finally {
    await app.close();
    if (documentId) {
      await pool.query("UPDATE documents SET current_version_id=NULL WHERE id=$1", [documentId]).catch(() => {});
      await pool.query("DELETE FROM document_pdf_assets WHERE document_id=$1", [documentId]).catch(() => {});
      await pool.query("DELETE FROM document_versions WHERE document_id=$1", [documentId]).catch(() => {});
      await pool.query("DELETE FROM documents WHERE id=$1", [documentId]).catch(() => {});
    }
    if (otherDocumentId) await pool.query("DELETE FROM documents WHERE id=$1", [otherDocumentId]).catch(() => {});
    await pool.end();
    if (previousStorage === undefined) delete process.env.PDF_STORAGE_DIR;
    else process.env.PDF_STORAGE_DIR = previousStorage;
    await rm(storage, { recursive: true, force: true });
  }
});
