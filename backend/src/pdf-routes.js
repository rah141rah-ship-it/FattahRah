import multipart from "@fastify/multipart";
import { createReadStream } from "node:fs";
import { mkdir, writeFile, unlink } from "node:fs/promises";
import { createHash, randomUUID } from "node:crypto";
import path from "node:path";
import { getDocument } from "pdfjs-dist/legacy/build/pdf.mjs";

const MAX_PDF_BYTES = 25 * 1024 * 1024;
const MAX_PAGES = 1000;
const MAX_TEXT_CHARS = 2_000_000;

function safeOriginalName(name) {
  return path.basename(String(name || "document.pdf"))
    .replace(/[\u0000-\u001f\u007f]/g, "")
    .replace(/[^\p{L}\p{N}._ -]/gu, "_")
    .slice(0, 180) || "document.pdf";
}

export async function extractPdfText(buffer) {
  const task = getDocument({
    data: new Uint8Array(buffer),
    isEvalSupported: false,
    useSystemFonts: true,
    disableFontFace: true
  });
  const pdf = await task.promise;
  try {
    if (!pdf.numPages || pdf.numPages > MAX_PAGES) {
      throw Object.assign(new Error("تعداد صفحات PDF خارج از محدوده مجاز است."), { statusCode: 422 });
    }
    const pages = [];
    let total = 0;
    for (let pageNumber = 1; pageNumber <= pdf.numPages; pageNumber += 1) {
      const page = await pdf.getPage(pageNumber);
      const content = await page.getTextContent();
      const line = content.items
        .filter((item) => typeof item.str === "string")
        .map((item) => item.str)
        .join(" ")
        .replace(/[ \t]+/g, " ")
        .trim();
      if (line) {
        const chunk = `[صفحه ${pageNumber}]\n${line}`;
        total += chunk.length;
        if (total > MAX_TEXT_CHARS) {
          throw Object.assign(new Error("متن استخراج‌شده از سقف مجاز بیشتر است."), { statusCode: 422 });
        }
        pages.push(chunk);
      }
      page.cleanup();
    }
    const text = pages.join("\n\n").trim();
    return { text, pageCount: pdf.numPages, needsOcr: text.length < 20 };
  } finally {
    await pdf.destroy();
  }
}

function canEdit(request) {
  const roles = request.principal?.roles || [];
  return roles.includes("editor") || roles.includes("admin");
}

export async function pdfRoutes(app, { pool }) {
  await app.register(multipart, {
    limits: { files: 1, fileSize: MAX_PDF_BYTES, fields: 0, parts: 1 }
  });

  app.post("/api/v1/admin/documents/:documentId/versions/:versionId/pdf", { bodyLimit: MAX_PDF_BYTES + 1024 * 1024 }, async (request, reply) => {
    if (!canEdit(request)) {
      return reply.code(request.principal ? 403 : 401).send({
        code: request.principal ? "FORBIDDEN" : "UNAUTHENTICATED",
        message: "Editor role required"
      });
    }
    const documentId = Number(request.params.documentId);
    const versionId = Number(request.params.versionId);
    if (!Number.isSafeInteger(documentId) || documentId < 1 ||
        !Number.isSafeInteger(versionId) || versionId < 1) {
      return reply.code(400).send({ code: "INVALID_ID", message: "Invalid document or version id" });
    }

    let part;
    let buffer;
    try {
      part = await request.file();
      if (!part || part.fieldname !== "file") {
        return reply.code(400).send({ code: "PDF_REQUIRED", message: "فایل PDF با فیلد file ارسال شود." });
      }
      if (part.mimetype !== "application/pdf" && !String(part.filename).toLowerCase().endsWith(".pdf")) {
        return reply.code(415).send({ code: "UNSUPPORTED_MEDIA", message: "فقط فایل PDF پذیرفته می‌شود." });
      }
      buffer = await part.toBuffer();
    } catch (error) {
      const status = error.statusCode === 413 ? 413 : 400;
      return reply.code(status).send({
        code: status === 413 ? "FILE_TOO_LARGE" : "INVALID_UPLOAD",
        message: status === 413 ? "حداکثر حجم PDF برابر ۲۵ مگابایت است." : "بارگذاری فایل کامل نشد."
      });
    }

    if (!buffer || buffer.length < 8 || buffer.indexOf(Buffer.from("%PDF-")) < 0 ||
        buffer.indexOf(Buffer.from("%PDF-")) > 1024) {
      return reply.code(415).send({ code: "INVALID_PDF", message: "ساختار فایل PDF معتبر نیست." });
    }

    let extracted;
    try {
      extracted = await extractPdfText(buffer);
    } catch (error) {
      request.log.warn({ err: error }, "PDF text extraction failed");
      return reply.code(error.statusCode || 422).send({
        code: error.code || "PDF_PARSE_FAILED",
        message: error.statusCode ? error.message : "خواندن ساختار PDF ناموفق بود."
      });
    }

    const sha256 = createHash("sha256").update(buffer).digest("hex");
    const storageRoot = path.resolve(process.env.PDF_STORAGE_DIR || "/var/lib/fattahrah/pdfs");
    const storageKey = `${randomUUID()}.pdf`;
    const storagePath = path.join(storageRoot, storageKey);
    const client = await pool.connect();
    let fileWritten = false;

    try {
      await client.query("BEGIN");
      const version = await client.query(
        `SELECT id,document_id,created_by,review_status
           FROM document_versions
          WHERE id=$1 AND document_id=$2
          FOR UPDATE`,
        [versionId, documentId]
      );
      if (!version.rowCount) {
        await client.query("ROLLBACK");
        return reply.code(404).send({ code: "VERSION_NOT_FOUND", message: "نسخه موردنظر پیدا نشد." });
      }
      const current = version.rows[0];
      if (current.created_by !== request.principal.subject || current.review_status !== "DRAFT") {
        await client.query("ROLLBACK");
        return reply.code(409).send({
          code: "DRAFT_LOCKED",
          message: "PDF فقط برای پیش‌نویس متعلق به ثبت‌کننده و پیش از ارسال برای بازبینی قابل ثبت است."
        });
      }
      const duplicate = await client.query(
        "SELECT id,version_id FROM document_pdf_assets WHERE version_id=$1 AND sha256=$2",
        [versionId, sha256]
      );
      if (duplicate.rowCount) {
        await client.query("ROLLBACK");
        return reply.send({
          duplicate: true,
          asset_id: duplicate.rows[0].id,
          version_id: versionId,
          sha256
        });
      }

      await mkdir(storageRoot, { recursive: true });
      await writeFile(storagePath, buffer, { flag: "wx", mode: 0o640 });
      fileWritten = true;

      const asset = await client.query(
        `INSERT INTO document_pdf_assets
           (document_id,version_id,original_name,storage_key,sha256,byte_size,page_count,extracted_text_length,ocr_status)
         VALUES($1,$2,$3,$4,$5,$6,$7,$8,$9)
         RETURNING id`,
        [documentId,versionId,safeOriginalName(part.filename),storageKey,sha256,buffer.length,extracted.pageCount,extracted.text.length,extracted.needsOcr ? "PENDING" : "NOT_REQUIRED"]
      );
      if (extracted.needsOcr) {
        await client.query(
          "INSERT INTO pdf_ocr_jobs(asset_id,base_body_text) SELECT $1,body_text FROM document_versions WHERE id=$2",
          [asset.rows[0].id, versionId]
        );
      } else {
        await client.query(
          "UPDATE document_versions SET body_text=$2 WHERE id=$1 AND review_status='DRAFT'",
          [versionId,extracted.text]
        );
      }
      await client.query(
        "INSERT INTO audit_events(actor_id,action,entity_type,entity_id,reason) VALUES($1,$2,$3,$4,$5)",
        [request.principal.subject,"PDF_UPLOADED","document_pdf_asset",asset.rows[0].id,`sha256:${sha256}; pages:${extracted.pageCount}; ocr:${extracted.needsOcr ? "PENDING" : "NOT_REQUIRED"}`]
      );
      await client.query("COMMIT");
      return reply.code(201).send({
        asset_id: asset.rows[0].id,
        document_id: documentId,
        version_id: versionId,
        sha256,
        byte_size: buffer.length,
        page_count: extracted.pageCount,
        extracted_text_length: extracted.text.length,
        ocr_status: extracted.needsOcr ? "PENDING" : "NOT_REQUIRED",
        workflow_status: "DRAFT"
      });
    } catch (error) {
      await client.query("ROLLBACK").catch(() => {});
      if (fileWritten) await unlink(storagePath).catch(() => {});
      request.log.error(error);
      return reply.code(500).send({ code: "PDF_STORE_FAILED", message: "ذخیره PDF و متن استخراج‌شده ناموفق بود.", request_id: request.id });
    } finally {
      client.release();
    }
  });


  app.get("/api/v1/admin/pdf-assets/:assetId/ocr-status", async (request, reply) => {
    if (!canEdit(request)) {
      return reply.code(request.principal ? 403 : 401).send({
        code: request.principal ? "FORBIDDEN" : "UNAUTHENTICATED",
        message: "Editor role required"
      });
    }
    const assetId = Number(request.params.assetId);
    if (!Number.isSafeInteger(assetId) || assetId < 1) {
      return reply.code(400).send({ code: "INVALID_ID", message: "Invalid PDF asset id" });
    }
    const result = await pool.query(
      `SELECT a.id,a.ocr_status,a.ocr_error,a.ocr_completed_at,a.page_count,a.extracted_text_length,
              v.review_status,v.created_by
         FROM document_pdf_assets a
         JOIN document_versions v ON v.id=a.version_id
        WHERE a.id=$1`,
      [assetId]
    );
    if (!result.rowCount) return reply.code(404).send({ code: "PDF_NOT_FOUND", message: "PDF asset not found" });
    const asset = result.rows[0];
    if (asset.created_by !== request.principal.subject && !request.principal.roles.includes("admin")) {
      return reply.code(403).send({ code: "FORBIDDEN", message: "Only the draft owner can inspect OCR status" });
    }
    return {
      asset_id: asset.id,
      ocr_status: asset.ocr_status,
      ocr_error: asset.ocr_error,
      ocr_completed_at: asset.ocr_completed_at,
      page_count: asset.page_count,
      extracted_text_length: asset.extracted_text_length,
      workflow_status: asset.review_status
    };
  });

  app.get("/api/v1/documents/:id/pdf", async (request, reply) => {
    const documentId = Number(request.params.id);
    if (!Number.isSafeInteger(documentId) || documentId < 1) {
      return reply.code(400).send({ code: "INVALID_ID", message: "Invalid document id" });
    }
    const result = await pool.query(
      `SELECT a.storage_key,a.original_name,a.byte_size
         FROM documents d
         JOIN document_pdf_assets a ON a.version_id=d.current_version_id
        WHERE d.id=$1 AND d.published_at IS NOT NULL
        ORDER BY a.created_at DESC LIMIT 1`,
      [documentId]
    );
    if (!result.rowCount) return reply.code(404).send({ code: "PDF_NOT_FOUND", message: "برای نسخه منتشرشده PDF ثبت نشده است." });
    const storageRoot = path.resolve(process.env.PDF_STORAGE_DIR || "/var/lib/fattahrah/pdfs");
    const storagePath = path.resolve(storageRoot, result.rows[0].storage_key);
    if (path.dirname(storagePath) !== storageRoot) {
      return reply.code(500).send({ code: "INVALID_STORAGE_KEY", message: "Invalid PDF storage key" });
    }
    try {
      await import("node:fs/promises").then(({ access }) => access(storagePath));
    } catch {
      return reply.code(404).send({ code: "PDF_FILE_MISSING", message: "فایل PDF روی مخزن پیدا نشد." });
    }
    reply.header("Content-Type", "application/pdf");
    reply.header("Content-Length", String(result.rows[0].byte_size));
    reply.header("Content-Disposition", 'inline; filename="document.pdf"');
    reply.header("X-Content-Type-Options", "nosniff");
    return reply.send(createReadStream(storagePath));
  });
}
