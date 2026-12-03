import { createHash } from "node:crypto";
import { readdir, readFile } from "node:fs/promises";
import path from "node:path";
import { fileURLToPath, pathToFileURL } from "node:url";
import pg from "pg";

const { Pool } = pg;
const here = path.dirname(fileURLToPath(import.meta.url));
const migrationDir = path.resolve(here, "../migrations");
const LOCK_KEY = 741_2026_12;

async function isLegacySchemaComplete(client) {
  const result = await client.query(`
    SELECT
      to_regclass('public.documents') IS NOT NULL AS documents,
      to_regclass('public.document_pdf_assets') IS NOT NULL AS pdf_assets,
      to_regclass('public.pdf_ocr_jobs') IS NOT NULL AS ocr_jobs,
      EXISTS (SELECT 1 FROM pg_trigger WHERE tgname='document_versions_immutable' AND NOT tgisinternal) AS immutable_trigger,
      EXISTS (SELECT 1 FROM pg_trigger WHERE tgname='audit_events_append_only' AND NOT tgisinternal) AS audit_trigger,
      EXISTS (SELECT 1 FROM pg_constraint WHERE conname='document_versions_id_document_unique') AS version_document_constraint,
      EXISTS (SELECT 1 FROM pg_constraint WHERE conname='document_pdf_assets_version_document_fk') AS pdf_document_fk,
      EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema='public' AND table_name='document_pdf_assets' AND column_name='ocr_status') AS ocr_status_column
  `);
  return Object.values(result.rows[0]).every(Boolean);
}

export async function applyMigrations(pool, directory = migrationDir, logger = console) {
  const client = await pool.connect();
  let locked = false;
  let baselined = 0;
  try {
    await client.query("SELECT pg_advisory_lock($1)", [LOCK_KEY]);
    locked = true;
    await client.query(`
      CREATE TABLE IF NOT EXISTS schema_migrations (
        migration_name TEXT PRIMARY KEY,
        checksum CHAR(64) NOT NULL,
        applied_at TIMESTAMPTZ NOT NULL DEFAULT now()
      )
    `);

    const files = (await readdir(directory))
      .filter(name => /^\\d+_[a-z0-9_-]+\\.sql$/i.test(name))
      .sort((a, b) => a.localeCompare(b, "en"));

    if (!files.length) throw new Error("No numbered SQL migration files found");

    const applied = await client.query("SELECT migration_name,checksum FROM schema_migrations");
    const appliedByName = new Map(applied.rows.map(row => [row.migration_name, row.checksum]));

    const legacyFiles = files.filter(name => /^00[1-4]_/.test(name));
    if (applied.rows.length === 0 && legacyFiles.length === 4 && await isLegacySchemaComplete(client)) {
      await client.query("BEGIN");
      try {
        for (const name of legacyFiles) {
          const sql = await readFile(path.join(directory, name), "utf8");
          const checksum = createHash("sha256").update(sql).digest("hex");
          await client.query(
            "INSERT INTO schema_migrations(migration_name,checksum) VALUES($1,$2)",
            [name, checksum]
          );
          appliedByName.set(name, checksum);
        }
        await client.query("COMMIT");
        baselined = legacyFiles.length;
      } catch (error) {
        await client.query("ROLLBACK");
        throw error;
      }
      logger.info?.("Existing complete FattahRah schema registered in schema_migrations");
    }

    const newlyApplied = [];
    for (const name of files) {
      const sql = await readFile(path.join(directory, name), "utf8");
      const checksum = createHash("sha256").update(sql).digest("hex");
      if (appliedByName.has(name)) {
        if (appliedByName.get(name).trim() !== checksum) {
          throw new Error(`Applied migration checksum mismatch: ${name}. Restore the original migration or create a reviewed forward migration.`);
        }
        continue;
      }

      await client.query("BEGIN");
      try {
        await client.query(sql);
        await client.query(
          "INSERT INTO schema_migrations(migration_name,checksum) VALUES($1,$2)",
          [name, checksum]
        );
        await client.query("COMMIT");
        newlyApplied.push(name);
        logger.info?.({ migration: name }, "Database migration applied");
      } catch (error) {
        await client.query("ROLLBACK");
        throw new Error(`Migration ${name} failed: ${error.message}`, { cause: error });
      }
    }
    return { applied: newlyApplied, baselined };
  } finally {
    if (locked) await client.query("SELECT pg_advisory_unlock($1)", [LOCK_KEY]).catch(() => {});
    client.release();
  }
}

if (process.argv[1] && import.meta.url === pathToFileURL(path.resolve(process.argv[1])).href) {
  if (!process.env.DATABASE_URL) throw new Error("DATABASE_URL is required");
  const pool = new Pool({
    connectionString: process.env.DATABASE_URL,
    ssl: process.env.PGSSL === "disable" ? false : { rejectUnauthorized: true },
    max: 1
  });
  try {
    const result = await applyMigrations(pool);
    process.stdout.write(`Migrations complete: ${result.applied.length} applied, ${result.baselined} baselined.\\n`);
  } finally {
    await pool.end();
  }
}
