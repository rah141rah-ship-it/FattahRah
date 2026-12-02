import test from "node:test";
import assert from "node:assert/strict";
import pg from "pg";
import { randomUUID } from "node:crypto";

const { Pool } = pg;

test("PostgreSQL migrations enforce PDF metadata, version immutability and audit append-only", {
  skip: !process.env.TEST_DATABASE_URL
}, async () => {
  const pool = new Pool({ connectionString: process.env.TEST_DATABASE_URL, max: 2 });
  const marker = randomUUID();
  let documentId;
  let versionId;
  let auditId;

  try {
    const document = await pool.query(
      `INSERT INTO documents(title,category,issuer,source_name,source_url,created_by)
       VALUES($1,'آزمون','مرجع آزمایشی','منبع آزمون','https://example.test/source',$2)
       RETURNING id`,
      [`سند آزمون ${marker}`, `ci-${marker}`]
    );
    documentId = document.rows[0].id;

    const version = await pool.query(
      `INSERT INTO document_versions(document_id,version_number,body_text,source_name,source_url,created_by)
       VALUES($1,1,'متن استخراج‌شده برای آزمون پایگاه داده','منبع آزمون','https://example.test/source',$2)
       RETURNING id`,
      [documentId, `ci-${marker}`]
    );
    versionId = version.rows[0].id;
    await pool.query("UPDATE documents SET current_version_id=$2 WHERE id=$1", [documentId, versionId]);

    const asset = await pool.query(
      `INSERT INTO document_pdf_assets
        (document_id,version_id,original_name,storage_key,sha256,byte_size,page_count,extracted_text_length)
       VALUES($1,$2,'test.pdf',$3,$4,1234,1,48)
       RETURNING id`,
      [documentId,versionId,`${marker}.pdf`,"a".repeat(64)]
    );
    assert.ok(asset.rows[0].id);

    await assert.rejects(
      pool.query(
        `INSERT INTO document_pdf_assets
          (document_id,version_id,original_name,storage_key,sha256,byte_size,page_count,extracted_text_length)
         VALUES($1,$2,'duplicate.pdf',$3,$4,1234,1,48)`,
        [documentId,versionId,`duplicate-${marker}.pdf`,"a".repeat(64)]
      ),
      /duplicate key|unique constraint/i
    );

    await pool.query(
      "UPDATE document_versions SET review_status='PUBLISHED',published_at=now(),published_by='ci-publisher' WHERE id=$1",
      [versionId]
    );
    await assert.rejects(
      pool.query("UPDATE document_versions SET body_text='tampered' WHERE id=$1", [versionId]),
      /immutable/i
    );

    const audit = await pool.query(
      `INSERT INTO audit_events(actor_id,action,entity_type,entity_id,reason)
       VALUES($1,'CI_TEST','document',$2,'append-only test') RETURNING id`,
      [`ci-${marker}`,String(documentId)]
    );
    auditId = audit.rows[0].id;
    await assert.rejects(
      pool.query("UPDATE audit_events SET reason='changed' WHERE id=$1", [auditId]),
      /append-only/i
    );

    const queueSchema = await pool.query(
      "SELECT column_name FROM information_schema.columns WHERE table_name='pdf_ocr_jobs' AND column_name='base_body_text'"
    );
    assert.equal(queueSchema.rowCount, 1);

    const stored = await pool.query(
      "SELECT count(*)::int AS count FROM document_pdf_assets WHERE document_id=$1 AND version_id=$2",
      [documentId,versionId]
    );
    assert.equal(stored.rows[0].count, 1);
  } finally {
    await pool.end();
  }
});
