import { spawn } from "node:child_process";
import { mkdtemp, rm, stat } from "node:fs/promises";
import os from "node:os";
import path from "node:path";

const POLL_MS = 2500;
const MAX_OCR_PAGES = 100;
const MAX_OCR_DURATION_MS = 15 * 60 * 1000;
const MAX_TEXT_CHARS = 2_000_000;
const COMMAND_TIMEOUT_MS = 45_000;
const MAX_IMAGE_BYTES = 15 * 1024 * 1024;

export function runCommand(command, args, { timeoutMs = COMMAND_TIMEOUT_MS, maxOutputBytes = MAX_TEXT_CHARS * 4 } = {}) {
  return new Promise((resolve, reject) => {
    const child = spawn(command, args, { stdio: ["ignore", "pipe", "pipe"] });
    const stdout = [];
    const stderr = [];
    let outputBytes = 0;
    let settled = false;
    const finish = (error, value) => {
      if (settled) return;
      settled = true;
      clearTimeout(timer);
      if (error) reject(error);
      else resolve(value);
    };
    const timer = setTimeout(() => {
      child.kill("SIGKILL");
      finish(Object.assign(new Error(`Command timed out: ${command}`), { code: "OCR_TIMEOUT" }));
    }, timeoutMs);
    child.on("error", error => finish(Object.assign(error, { code: error.code || "OCR_TOOL_MISSING" })));
    child.stdout.on("data", chunk => {
      outputBytes += chunk.length;
      if (outputBytes > maxOutputBytes) {
        child.kill("SIGKILL");
        finish(Object.assign(new Error("OCR output exceeded configured limit"), { code: "OCR_OUTPUT_LIMIT" }));
        return;
      }
      stdout.push(chunk);
    });
    child.stderr.on("data", chunk => {
      if (Buffer.concat(stderr).length < 16_384) stderr.push(chunk);
    });
    child.on("close", code => {
      if (code !== 0) {
        finish(Object.assign(new Error(Buffer.concat(stderr).toString("utf8").slice(0, 2000) || `${command} exited with code ${code}`), {
          code: "OCR_COMMAND_FAILED"
        }));
      } else {
        finish(null, Buffer.concat(stdout));
      }
    });
  });
}

function cleanOcrText(value) {
  return String(value || "")
    .replace(/\r/g, "")
    .replace(/[\u0000-\u0008\u000b\u000c\u000e-\u001f]/g, "")
    .split("\n")
    .map(line => line.replace(/[ \t]+/g, " ").trim())
    .filter(Boolean)
    .join("\n")
    .trim();
}

export async function recognizePdf({ filePath, pageCount, tempRoot = os.tmpdir() }) {
  if (!Number.isInteger(pageCount) || pageCount < 1 || pageCount > MAX_OCR_PAGES) {
    throw Object.assign(new Error(`OCR is limited to ${MAX_OCR_PAGES} pages per PDF`), { code: "OCR_PAGE_LIMIT", permanent: true });
  }
  const workDir = await mkdtemp(path.join(tempRoot, "fattahrah-ocr-"));
  const pages = [];
  let totalChars = 0;
  const deadline = Date.now() + MAX_OCR_DURATION_MS;
  try {
    for (let pageNumber = 1; pageNumber <= pageCount; pageNumber += 1) {
      const remainingMs = deadline - Date.now();
      if (remainingMs <= 0) {
        throw Object.assign(new Error("OCR exceeded the 15-minute document processing limit"), { code: "OCR_DOCUMENT_TIMEOUT", permanent: true });
      }
      const prefix = path.join(workDir, `page-${pageNumber}`);
      await runCommand("pdftoppm", [
        "-f", String(pageNumber), "-l", String(pageNumber),
        "-singlefile", "-png", "-scale-to", "2400",
        filePath, prefix
      ], { timeoutMs: Math.min(60_000, remainingMs), maxOutputBytes: 1024 });
      const imagePath = `${prefix}.png`;
      const imageInfo = await stat(imagePath);
      if (imageInfo.size < 100 || imageInfo.size > MAX_IMAGE_BYTES) {
        throw Object.assign(new Error(`Rendered page ${pageNumber} is outside the image size limit`), { code: "OCR_IMAGE_LIMIT", permanent: true });
      }
      const ocrRemainingMs = deadline - Date.now();
      if (ocrRemainingMs <= 0) {
        throw Object.assign(new Error("OCR exceeded the 15-minute document processing limit"), { code: "OCR_DOCUMENT_TIMEOUT", permanent: true });
      }
      const recognized = await runCommand("tesseract", [
        imagePath, "stdout", "-l", "fas+eng", "--oem", "1", "--psm", "6"
      ], { timeoutMs: Math.min(COMMAND_TIMEOUT_MS, ocrRemainingMs), maxOutputBytes: MAX_TEXT_CHARS * 4 });
      const line = cleanOcrText(recognized.toString("utf8"));
      if (line) {
        const chunk = `[صفحه ${pageNumber}]\n${line}`;
        totalChars += chunk.length;
        if (totalChars > MAX_TEXT_CHARS) {
          throw Object.assign(new Error("OCR text exceeded the maximum document text size"), { code: "OCR_TEXT_LIMIT", permanent: true });
        }
        pages.push(chunk);
      }
    }
    const text = pages.join("\n\n").trim();
    if (text.length < 20) {
      throw Object.assign(new Error("OCR did not produce enough readable text; inspect the source scan"), { code: "OCR_NO_TEXT", permanent: true });
    }
    return text;
  } finally {
    await rm(workDir, { recursive: true, force: true });
  }
}

export async function claimPdfOcrJob(pool) {
  const client = await pool.connect();
  try {
    await client.query("BEGIN");
    const selected = await client.query(
      `SELECT j.id AS job_id,j.asset_id,j.attempts,j.base_body_text,a.document_id,a.version_id,
              a.storage_key,a.page_count,v.review_status,v.body_text
         FROM pdf_ocr_jobs j
         JOIN document_pdf_assets a ON a.id=j.asset_id
         JOIN document_versions v ON v.id=a.version_id
        WHERE ((j.status='PENDING' AND j.available_at<=now())
           OR (j.status='PROCESSING' AND j.locked_at < now()-interval '3 minutes'))
          AND j.attempts < 3
        ORDER BY j.available_at,j.created_at
        LIMIT 1
        FOR UPDATE OF j SKIP LOCKED`
    );
    if (!selected.rowCount) {
      await client.query("COMMIT");
      return null;
    }
    const job = selected.rows[0];
    const updated = await client.query(
      `UPDATE pdf_ocr_jobs
          SET status='PROCESSING',attempts=attempts+1,locked_at=now(),updated_at=now()
        WHERE id=$1 RETURNING attempts`,
      [job.job_id]
    );
    await client.query(
      "UPDATE document_pdf_assets SET ocr_status='PROCESSING',ocr_error='' WHERE id=$1",
      [job.asset_id]
    );
    await client.query("COMMIT");
    return { ...job, attempts: updated.rows[0].attempts };
  } catch (error) {
    await client.query("ROLLBACK").catch(() => {});
    throw error;
  } finally {
    client.release();
  }
}

export async function completePdfOcrJob(pool, job, text) {
  const client = await pool.connect();
  try {
    await client.query("BEGIN");
    const lease = await client.query(
      "SELECT status,attempts FROM pdf_ocr_jobs WHERE id=$1 FOR UPDATE",
      [job.job_id]
    );
    if (!lease.rowCount || lease.rows[0].status !== "PROCESSING" ||
        Number(lease.rows[0].attempts) !== Number(job.attempts)) {
      throw Object.assign(new Error("OCR worker lease was superseded"), { code: "OCR_LEASE_LOST", permanent: true });
    }
    const current = await client.query(
      `SELECT v.review_status,v.body_text
         FROM document_versions v
        WHERE v.id=$1 AND v.document_id=$2
        FOR UPDATE`,
      [job.version_id, job.document_id]
    );
    if (!current.rowCount || current.rows[0].review_status !== "DRAFT" ||
        current.rows[0].body_text !== job.base_body_text) {
      throw Object.assign(new Error("Draft changed or was submitted while OCR was running; OCR result was not applied"), {
        code: "OCR_DRAFT_CHANGED", permanent: true
      });
    }
    await client.query(
      "UPDATE document_versions SET body_text=$2 WHERE id=$1 AND review_status='DRAFT'",
      [job.version_id, text]
    );
    await client.query(
      "UPDATE document_pdf_assets SET extracted_text_length=$2,ocr_status='COMPLETED',ocr_error='',ocr_completed_at=now() WHERE id=$1",
      [job.asset_id, text.length]
    );
    await client.query(
      "UPDATE pdf_ocr_jobs SET status='COMPLETED',locked_at=NULL,last_error='',updated_at=now() WHERE id=$1",
      [job.job_id]
    );
    await client.query(
      `INSERT INTO audit_events(actor_id,action,entity_type,entity_id,reason)
       VALUES('system:pdf-ocr','PDF_OCR_COMPLETED','document_pdf_asset',$1,$2)`,
      [String(job.asset_id), `pages:${job.page_count}; chars:${text.length}`]
    );
    await client.query("COMMIT");
  } catch (error) {
    await client.query("ROLLBACK").catch(() => {});
    throw error;
  } finally {
    client.release();
  }
}

export async function failPdfOcrJob(pool, job, error) {
  const client = await pool.connect();
  const message = String(error?.message || "OCR failed").slice(0, 2000);
  const permanentlyFailed = Boolean(error?.permanent) || job.attempts >= 3;
  try {
    await client.query("BEGIN");
    const changed = await client.query(
      `UPDATE pdf_ocr_jobs
          SET status=$2,locked_at=NULL,last_error=$3,
              available_at=CASE WHEN $6::boolean THEN now()+(interval '1 minute' * $4::integer) ELSE available_at END,
              updated_at=now()
        WHERE id=$1 AND status='PROCESSING' AND attempts=$5
        RETURNING asset_id`,
      [job.job_id, permanentlyFailed ? "FAILED" : "PENDING", message, job.attempts, job.attempts, !permanentlyFailed]
    );
    if (!changed.rowCount) {
      await client.query("COMMIT");
      return;
    }
    await client.query(
      "UPDATE document_pdf_assets SET ocr_status=$2,ocr_error=$3 WHERE id=$1",
      [job.asset_id, permanentlyFailed ? "FAILED" : "PENDING", message]
    );
    await client.query(
      `INSERT INTO audit_events(actor_id,action,entity_type,entity_id,reason)
       VALUES('system:pdf-ocr','PDF_OCR_FAILED','document_pdf_asset',$1,$2)`,
      [String(job.asset_id), message]
    );
    await client.query("COMMIT");
  } catch (dbError) {
    await client.query("ROLLBACK").catch(() => {});
    throw dbError;
  } finally {
    client.release();
  }
}


async function reapExhaustedJobs(pool) {
  await pool.query(
    `WITH exhausted AS (
       UPDATE pdf_ocr_jobs
          SET status='FAILED',locked_at=NULL,last_error='Worker lease expired after maximum attempts',updated_at=now()
        WHERE status='PROCESSING' AND attempts>=3
          AND locked_at < now()-interval '3 minutes'
        RETURNING asset_id
     )
     UPDATE document_pdf_assets a
        SET ocr_status='FAILED',ocr_error='Worker lease expired after maximum attempts'
       FROM exhausted e
      WHERE a.id=e.asset_id`
  );
}

export function startPdfOcrWorker(pool, logger = console) {
  let stopping = false;
  const delay = ms => new Promise(resolve => setTimeout(resolve, ms));
  const run = async () => {
    while (!stopping) {
      let job;
      try {
        await reapExhaustedJobs(pool);
        job = await claimPdfOcrJob(pool);
        if (!job) {
          await delay(POLL_MS);
          continue;
        }
        if (job.review_status !== "DRAFT") {
          throw Object.assign(new Error("OCR is only permitted for a draft version"), { permanent: true });
        }
        const storageRoot = path.resolve(process.env.PDF_STORAGE_DIR || "/var/lib/fattahrah/pdfs");
        const filePath = path.resolve(storageRoot, job.storage_key);
        if (path.dirname(filePath) !== storageRoot) {
          throw Object.assign(new Error("Invalid PDF storage key"), { permanent: true });
        }
        const heartbeat = setInterval(() => {
          pool.query(
            "UPDATE pdf_ocr_jobs SET locked_at=now(),updated_at=now() WHERE id=$1 AND status='PROCESSING' AND attempts=$2",
            [job.job_id, job.attempts]
          ).catch(error => logger.error?.({ err: error, jobId: job.job_id }, "OCR lease heartbeat failed"));
        }, 30_000);
        heartbeat.unref?.();
        try {
          const text = await recognizePdf({ filePath, pageCount: Number(job.page_count) });
          await completePdfOcrJob(pool, job, text);
          logger.info?.({ assetId: job.asset_id, pages: job.page_count }, "PDF OCR completed");
        } finally {
          clearInterval(heartbeat);
        }
      } catch (error) {
        logger.error?.({ err: error, assetId: job?.asset_id }, "PDF OCR job failed");
        if (job) {
          try { await failPdfOcrJob(pool, job, error); }
          catch (dbError) { logger.error?.({ err: dbError, jobId: job.job_id }, "Could not persist PDF OCR failure"); }
        } else {
          await delay(POLL_MS);
        }
      }
    }
  };
  const task = run().catch(error => logger.error?.({ err: error }, "PDF OCR worker stopped unexpectedly"));
  return async () => {
    stopping = true;
    await task;
  };
}
