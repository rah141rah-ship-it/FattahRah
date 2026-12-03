import Fastify from "fastify";
import helmet from "@fastify/helmet";
import cors from "@fastify/cors";
import rateLimit from "@fastify/rate-limit";
import pg from "pg";
import { createRemoteJWKSet, jwtVerify } from "jose";
import { draftSchema, versionSchema, reviewSchema, publishSchema } from "./validation.js";
import { pdfRoutes } from "./pdf-routes.js";
import { startPdfOcrWorker } from "./pdf-ocr-worker.js";
import { applyMigrations } from "./migrate.js";

const { Pool } = pg;
const required = ["DATABASE_URL", "OIDC_ISSUER", "OIDC_AUDIENCE", "OIDC_JWKS_URL"];
for (const key of required) {
  if (!process.env[key]) throw new Error(`Missing required environment variable: ${key}`);
}
const pool = new Pool({ connectionString: process.env.DATABASE_URL, ssl: process.env.PGSSL === "disable" ? false : { rejectUnauthorized: true }, max: 10 });
try {
  await applyMigrations(pool);
} catch (error) {
  await pool.end();
  throw error;
}
const jwks = createRemoteJWKSet(new URL(process.env.OIDC_JWKS_URL));
const app = Fastify({ logger: true, bodyLimit: 2_100_000, requestIdHeader: "x-request-id", trustProxy: true });

await app.register(helmet);
const allowedWebOrigins = (process.env.WEB_ALLOWED_ORIGINS || process.env.ADMIN_WEB_ORIGIN || "")
  .split(",").map((value) => value.trim()).filter(Boolean);
await app.register(cors, {
  origin: allowedWebOrigins.length ? allowedWebOrigins : false,
  methods: ["GET", "POST", "OPTIONS"],
  allowedHeaders: ["Authorization", "Content-Type"],
  maxAge: 600
});
await app.register(rateLimit, { max: 100, timeWindow: "1 minute" });

app.decorateRequest("principal", null);
app.addHook("preHandler", async (request, reply) => {
  if (request.url === "/health" || (request.method === "GET" && request.url.startsWith("/api/v1/documents"))) return;
  const header = request.headers.authorization || "";
  if (!header.startsWith("Bearer ")) return reply.code(401).send({ code: "UNAUTHENTICATED", message: "Bearer token required", request_id: request.id });
  try {
    const { payload } = await jwtVerify(header.slice(7), jwks, {
      issuer: process.env.OIDC_ISSUER,
      audience: process.env.OIDC_AUDIENCE
    });
    if (!payload.sub) throw new Error("Missing subject");
    const claim = process.env.OIDC_ROLES_CLAIM || "roles";
    const roles = Array.isArray(payload[claim]) ? payload[claim] : [];
    request.principal = { subject: payload.sub, roles };
  } catch {
    return reply.code(401).send({ code: "INVALID_TOKEN", message: "Token verification failed", request_id: request.id });
  }
});

function requireRole(role) {
  return async (request, reply) => {
    if (!request.principal?.roles?.includes(role) && !request.principal?.roles?.includes("admin")) {
      return reply.code(403).send({ code: "FORBIDDEN", message: "Insufficient role", request_id: request.id });
    }
  };
}
function requireAnyRole(...roles) {
  return async (request, reply) => {
    const assigned = request.principal?.roles || [];
    if (!assigned.includes("admin") && !roles.some((role) => assigned.includes(role))) {
      return reply.code(403).send({ code: "FORBIDDEN", message: "Insufficient role", request_id: request.id });
    }
  };
}
function badInput(reply, error, request) {
  return reply.code(400).send({ code: "INVALID_INPUT", message: "Request validation failed", details: error.issues, request_id: request.id });
}
async function audit(client, actor, action, entityType, entityId, reason = "") {
  await client.query(
    "INSERT INTO audit_events(actor_id, action, entity_type, entity_id, reason) VALUES($1,$2,$3,$4,$5)",
    [actor, action, entityType, String(entityId), reason]
  );
}

app.get("/health", async (request, reply) => {
  try {
    await pool.query("SELECT 1");
    return { status: "ok", database: "ok" };
  } catch {
    return reply.code(503).send({ status: "degraded", database: "unavailable" });
  }
});

app.get("/api/v1/documents", async (request) => {
  const limit = Math.min(Math.max(Number(request.query?.limit) || 25, 1), 100);
  const offset = Math.max(Number(request.query?.offset) || 0, 0);
  const result = await pool.query(
    "SELECT id,title,category,issuer,document_number,status,current_version_id,updated_at FROM documents WHERE published_at IS NOT NULL ORDER BY updated_at DESC LIMIT $1 OFFSET $2",
    [limit, offset]
  );
  return { items: result.rows, limit, offset };
});

app.get("/api/v1/documents/:id", async (request, reply) => {
  const id = Number(request.params.id);
  if (!Number.isSafeInteger(id) || id < 1) return reply.code(400).send({ code: "INVALID_ID", message: "Invalid document id" });
  const result = await pool.query(
    "SELECT d.*, v.version_number, v.body_text, v.source_name, v.source_url, v.effective_from, EXISTS(SELECT 1 FROM document_pdf_assets a WHERE a.version_id=v.id) AS pdf_available FROM documents d JOIN document_versions v ON v.id=d.current_version_id WHERE d.id=$1 AND d.published_at IS NOT NULL",
    [id]
  );
  if (!result.rowCount) return reply.code(404).send({ code: "NOT_FOUND", message: "Document not found" });
  return result.rows[0];
});

app.get("/api/v1/documents/:id/versions", async (request, reply) => {
  const id = Number(request.params.id);
  if (!Number.isSafeInteger(id) || id < 1) return reply.code(400).send({ code: "INVALID_ID", message: "Invalid document id" });
  const document = await pool.query("SELECT id FROM documents WHERE id=$1 AND published_at IS NOT NULL", [id]);
  if (!document.rowCount) return reply.code(404).send({ code: "NOT_FOUND", message: "Document not found" });
  const versions = await pool.query(
    "SELECT id,version_number,change_summary,effective_from,review_status,published_at FROM document_versions WHERE document_id=$1 AND review_status IN ('PUBLISHED','ARCHIVED') ORDER BY version_number DESC",
    [id]
  );
  return { items: versions.rows };
});

app.get("/api/v1/documents/search", async (request, reply) => {
  const query = typeof request.query?.q === "string" ? request.query.q.trim() : "";
  if (query.length < 2 || query.length > 120) {
    return reply.code(400).send({ code: "INVALID_QUERY", message: "Search query must contain 2 to 120 characters" });
  }
  const limit = Math.min(Math.max(Number(request.query?.limit) || 25, 1), 100);
  const offset = Math.max(Number(request.query?.offset) || 0, 0);
  const pattern = `%${query}%`;
  const result = await pool.query(
    `SELECT d.id,d.title,d.category,d.issuer,d.document_number,d.status,
            v.version_number,v.source_name,v.source_url
       FROM documents d
       JOIN document_versions v ON v.id=d.current_version_id
      WHERE d.published_at IS NOT NULL
        AND (d.title ILIKE $1 OR d.category ILIKE $1 OR d.issuer ILIKE $1
             OR d.document_number ILIKE $1 OR v.body_text ILIKE $1)
      ORDER BY d.updated_at DESC
      LIMIT $2 OFFSET $3`,
    [pattern,limit,offset]
  );
  return { items: result.rows, query, limit, offset };
});

app.get("/api/v1/documents/:id/versions/:versionId", async (request, reply) => {
  const documentId = Number(request.params.id);
  const versionId = Number(request.params.versionId);
  if (!Number.isSafeInteger(documentId) || documentId < 1 ||
      !Number.isSafeInteger(versionId) || versionId < 1) {
    return reply.code(400).send({ code: "INVALID_ID", message: "Invalid document or version id" });
  }
  const result = await pool.query(
    `SELECT id,document_id,version_number,body_text,source_name,source_url,
            change_summary,effective_from,review_status,published_at
       FROM document_versions
      WHERE document_id=$1 AND id=$2 AND review_status IN ('PUBLISHED','ARCHIVED')
        AND EXISTS (SELECT 1 FROM documents d WHERE d.id=$1 AND d.published_at IS NOT NULL)`,
    [documentId,versionId]
  );
  if (!result.rowCount) return reply.code(404).send({ code: "NOT_FOUND", message: "Published version not found" });
  return result.rows[0];
});

app.get("/api/v1/admin/session", { preHandler: requireAnyRole("editor","reviewer","publisher") }, async (request) => ({
  subject: request.principal.subject,
  roles: request.principal.roles
}));

app.get("/api/v1/admin/documents", { preHandler: requireAnyRole("editor","reviewer","publisher") }, async () => {
  const result = await pool.query(
    `SELECT d.id,d.title,d.category,d.issuer,d.document_number,d.status,d.created_by,d.updated_at,
            v.id AS latest_version_id,v.version_number AS latest_version_number,
            v.review_status AS latest_review_status,v.created_by AS latest_version_author
       FROM documents d
       LEFT JOIN LATERAL (
         SELECT id,version_number,review_status,created_by
           FROM document_versions
          WHERE document_id=d.id
          ORDER BY version_number DESC LIMIT 1
       ) v ON true
      ORDER BY d.updated_at DESC LIMIT 200`
  );
  return { items: result.rows };
});

app.get("/api/v1/admin/versions", { preHandler: requireAnyRole("editor","reviewer","publisher") }, async (request, reply) => {
  const status = typeof request.query?.status === "string" ? request.query.status : "ALL";
  const allowed = ["ALL","DRAFT","IN_REVIEW","APPROVED","REJECTED","PUBLISHED","ARCHIVED"];
  if (!allowed.includes(status)) return reply.code(400).send({ code: "INVALID_STATUS", message: "Unsupported workflow status" });
  const result = await pool.query(
    `SELECT v.id,v.document_id,d.title AS document_title,v.version_number,v.change_summary,
            v.effective_from,v.review_status,v.created_by,v.reviewed_by,v.review_reason,
            v.source_name,v.source_url,v.created_at,v.published_at,
            pdf.pdf_asset_id,pdf.ocr_status,pdf.ocr_error,pdf.pdf_created_by
       FROM document_versions v
       JOIN documents d ON d.id=v.document_id
       LEFT JOIN LATERAL (
         SELECT a.id AS pdf_asset_id,a.ocr_status,a.ocr_error,v.created_by AS pdf_created_by
           FROM document_pdf_assets a
          WHERE a.version_id=v.id
          ORDER BY a.created_at DESC LIMIT 1
       ) pdf ON true
      WHERE ($1='ALL' OR v.review_status=$1)
      ORDER BY v.created_at DESC LIMIT 200`,
    [status]
  );
  return { items: result.rows, status };
});

app.get("/api/v1/admin/versions/:id", { preHandler: requireAnyRole("editor","reviewer","publisher") }, async (request, reply) => {
  const id = Number(request.params.id);
  if (!Number.isSafeInteger(id) || id < 1) return reply.code(400).send({ code: "INVALID_ID", message: "Invalid version id" });
  const result = await pool.query(
    `SELECT v.id,v.document_id,d.title AS document_title,v.version_number,v.body_text,
            v.source_name,v.source_url,v.change_summary,v.effective_from,v.review_status,
            v.created_by,v.reviewed_by,v.review_reason,v.published_at
       FROM document_versions v
       JOIN documents d ON d.id=v.document_id
      WHERE v.id=$1`,
    [id]
  );
  if (!result.rowCount) return reply.code(404).send({ code: "NOT_FOUND", message: "Version not found" });
  return result.rows[0];
});

app.post("/api/v1/admin/documents", { preHandler: requireRole("editor") }, async (request, reply) => {
  const parsed = draftSchema.safeParse(request.body);
  if (!parsed.success) return badInput(reply, parsed.error, request);
  const d = parsed.data;
  const client = await pool.connect();
  try {
    await client.query("BEGIN");
    const result = await client.query(
      `INSERT INTO documents(title,category,issuer,document_number,approval_date,publication_date,effective_date,source_name,source_url,created_by)
       VALUES($1,$2,$3,$4,$5,$6,$7,$8,$9,$10) RETURNING id`,
      [d.title,d.category,d.issuer,d.documentNumber,d.approvalDate,d.publicationDate,d.effectiveDate,d.sourceName,d.sourceUrl,request.principal.subject]
    );
    const documentId = result.rows[0].id;
    await client.query(
      `INSERT INTO document_versions(document_id,version_number,body_text,source_name,source_url,change_summary,created_by)
       VALUES($1,1,$2,$3,$4,$5,$6)`,
      [documentId,d.bodyText,d.sourceName,d.sourceUrl,d.changeSummary,request.principal.subject]
    );
    await audit(client,request.principal.subject,"DRAFT_CREATED","document",documentId);
    await client.query("COMMIT");
    return reply.code(201).send({ id: documentId, workflow_status: "DRAFT" });
  } catch (error) {
    await client.query("ROLLBACK");
    request.log.error(error);
    return reply.code(500).send({ code: "INTERNAL_ERROR", message: "Could not create draft", request_id: request.id });
  } finally { client.release(); }
});

app.post("/api/v1/admin/documents/:id/versions", { preHandler: requireRole("editor") }, async (request, reply) => {
  const documentId = Number(request.params.id);
  if (!Number.isSafeInteger(documentId) || documentId < 1) return reply.code(400).send({ code: "INVALID_ID", message: "Invalid document id" });
  const parsed = versionSchema.safeParse(request.body);
  if (!parsed.success) return badInput(reply, parsed.error, request);
  const d = parsed.data;
  const client = await pool.connect();
  try {
    await client.query("BEGIN");
    const document = await client.query("SELECT id FROM documents WHERE id=$1 FOR UPDATE", [documentId]);
    if (!document.rowCount) {
      await client.query("ROLLBACK");
      return reply.code(404).send({ code: "NOT_FOUND", message: "Document not found" });
    }
    const number = await client.query("SELECT COALESCE(MAX(version_number),0)+1 AS next FROM document_versions WHERE document_id=$1", [documentId]);
    const result = await client.query(
      `INSERT INTO document_versions(document_id,version_number,body_text,source_name,source_url,change_summary,created_by)
       VALUES($1,$2,$3,$4,$5,$6,$7) RETURNING id`,
      [documentId,number.rows[0].next,d.bodyText,d.sourceName,d.sourceUrl,d.changeSummary,request.principal.subject]
    );
    const versionId = result.rows[0].id;
    await audit(client,request.principal.subject,"VERSION_DRAFT_CREATED","document_version",versionId,d.changeSummary);
    await client.query("COMMIT");
    return reply.code(201).send({ id: versionId, document_id: documentId, version_number: number.rows[0].next, workflow_status: "DRAFT" });
  } catch (error) {
    await client.query("ROLLBACK"); request.log.error(error);
    return reply.code(500).send({ code: "INTERNAL_ERROR", message: "Could not create version draft", request_id: request.id });
  } finally { client.release(); }
});

app.post("/api/v1/admin/versions/:id/submit", { preHandler: requireRole("editor") }, async (request, reply) => {
  const id = Number(request.params.id);
  if (!Number.isSafeInteger(id) || id < 1) return reply.code(400).send({ code: "INVALID_ID", message: "Invalid version id" });
  const client = await pool.connect();
  try {
    await client.query("BEGIN");
    const result = await client.query(
      "UPDATE document_versions SET review_status='IN_REVIEW' WHERE id=$1 AND created_by=$2 AND review_status='DRAFT' RETURNING id",
      [id,request.principal.subject]
    );
    if (!result.rowCount) {
      await client.query("ROLLBACK");
      return reply.code(409).send({ code: "INVALID_TRANSITION", message: "Draft cannot be submitted" });
    }
    await audit(client,request.principal.subject,"SUBMITTED_FOR_REVIEW","document_version",id);
    await client.query("COMMIT");
    return { id, workflow_status: "IN_REVIEW" };
  } catch (error) {
    await client.query("ROLLBACK");
    request.log.error(error);
    return reply.code(500).send({ code: "INTERNAL_ERROR", message: "Could not submit draft", request_id: request.id });
  } finally { client.release(); }
});

app.post("/api/v1/admin/versions/:id/review", { preHandler: requireRole("reviewer") }, async (request, reply) => {
  const id = Number(request.params.id);
  if (!Number.isSafeInteger(id) || id < 1) return reply.code(400).send({ code: "INVALID_ID", message: "Invalid version id" });
  const parsed = reviewSchema.safeParse(request.body);
  if (!parsed.success) return badInput(reply,parsed.error,request);
  const client = await pool.connect();
  try {
    await client.query("BEGIN");
    const current = await client.query("SELECT created_by,review_status FROM document_versions WHERE id=$1 FOR UPDATE",[id]);
    if (!current.rowCount || current.rows[0].review_status !== "IN_REVIEW" || current.rows[0].created_by === request.principal.subject) {
      await client.query("ROLLBACK");
      return reply.code(409).send({ code: "INVALID_REVIEW", message: "Review transition not allowed; author cannot review own version" });
    }
    const next = parsed.data.decision;
    await client.query("UPDATE document_versions SET review_status=$2,reviewed_by=$3,review_reason=$4,reviewed_at=now() WHERE id=$1",[id,next,request.principal.subject,parsed.data.reason]);
    await audit(client,request.principal.subject,next,"document_version",id,parsed.data.reason);
    await client.query("COMMIT");
    return { id, workflow_status: next };
  } catch (error) {
    await client.query("ROLLBACK"); request.log.error(error);
    return reply.code(500).send({ code: "INTERNAL_ERROR", message: "Review failed", request_id: request.id });
  } finally { client.release(); }
});

app.post("/api/v1/admin/versions/:id/publish", { preHandler: requireRole("publisher") }, async (request, reply) => {
  const id = Number(request.params.id);
  if (!Number.isSafeInteger(id) || id < 1) return reply.code(400).send({ code: "INVALID_ID", message: "Invalid version id" });
  const parsed = publishSchema.safeParse(request.body);
  if (!parsed.success) return badInput(reply,parsed.error,request);
  const client = await pool.connect();
  try {
    await client.query("BEGIN");
    const found = await client.query(
      "SELECT v.document_id,v.reviewed_by,v.created_by AS version_created_by,d.created_by AS document_created_by FROM document_versions v JOIN documents d ON d.id=v.document_id WHERE v.id=$1 AND v.review_status='APPROVED' FOR UPDATE",
      [id]
    );
    if (!found.rowCount ||
        found.rows[0].reviewed_by === request.principal.subject ||
        found.rows[0].version_created_by === request.principal.subject ||
        found.rows[0].document_created_by === request.principal.subject) {
      await client.query("ROLLBACK");
      return reply.code(409).send({ code: "NOT_APPROVED", message: "Only independently approved versions can be published" });
    }
    const documentId = found.rows[0].document_id;
    await client.query(
      "UPDATE document_versions SET review_status='ARCHIVED' WHERE document_id=$1 AND review_status='PUBLISHED'",
      [documentId]
    );
    await client.query(
      "UPDATE document_versions SET review_status='PUBLISHED',published_by=$2,published_at=now(),effective_from=$3 WHERE id=$1",
      [id,request.principal.subject,parsed.data.effectiveFrom]
    );
    await client.query(
      "UPDATE documents SET status=$2,current_version_id=$3,published_at=COALESCE(published_at,now()),updated_at=now() WHERE id=$1",
      [documentId,parsed.data.legalStatus,id]
    );
    await audit(client,request.principal.subject,"VERSION_PUBLISHED","document_version",id);
    await client.query("COMMIT");
    return { id, document_id: documentId, workflow_status: "PUBLISHED" };
  } catch (error) {
    await client.query("ROLLBACK"); request.log.error(error);
    return reply.code(500).send({ code: "INTERNAL_ERROR", message: "Publish failed", request_id: request.id });
  } finally { client.release(); }
});

await app.register(pdfRoutes, { pool });
const stopPdfOcrWorker = startPdfOcrWorker(pool, app.log);
app.addHook("onClose", async () => {
  await stopPdfOcrWorker();
  await pool.end();
});

app.setErrorHandler((error, request, reply) => {
  request.log.error(error);
  reply.code(500).send({ code: "INTERNAL_ERROR", message: "Unexpected server error", request_id: request.id });
});

const port = Number(process.env.PORT || 8080);
await app.listen({ host: "0.0.0.0", port });
