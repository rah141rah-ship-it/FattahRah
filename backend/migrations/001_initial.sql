CREATE TABLE IF NOT EXISTS documents (
  id BIGSERIAL PRIMARY KEY,
  title VARCHAR(500) NOT NULL,
  category VARCHAR(120) NOT NULL,
  issuer VARCHAR(300) NOT NULL,
  document_number VARCHAR(120) NOT NULL DEFAULT '',
  approval_date VARCHAR(40) NOT NULL DEFAULT '',
  publication_date VARCHAR(40) NOT NULL DEFAULT '',
  effective_date VARCHAR(40) NOT NULL DEFAULT '',
  status VARCHAR(20) NOT NULL DEFAULT 'UNVERIFIED'
    CHECK (status IN ('VERIFIED','AMENDED','REPEALED','UNVERIFIED')),
  source_name VARCHAR(300) NOT NULL,
  source_url TEXT NOT NULL CHECK (source_url ~ '^https://'),
  created_by TEXT NOT NULL,
  current_version_id BIGINT,
  published_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS document_versions (
  id BIGSERIAL PRIMARY KEY,
  document_id BIGINT NOT NULL REFERENCES documents(id) ON DELETE RESTRICT,
  version_number INTEGER NOT NULL CHECK (version_number > 0),
  body_text TEXT NOT NULL CHECK (length(trim(body_text)) > 0),
  source_name VARCHAR(300) NOT NULL,
  source_url TEXT NOT NULL CHECK (source_url ~ '^https://'),
  change_summary TEXT NOT NULL DEFAULT '',
  effective_from VARCHAR(40) NOT NULL DEFAULT '',
  review_status VARCHAR(20) NOT NULL DEFAULT 'DRAFT'
    CHECK (review_status IN ('DRAFT','IN_REVIEW','APPROVED','REJECTED','PUBLISHED','ARCHIVED')),
  created_by TEXT NOT NULL,
  reviewed_by TEXT,
  review_reason TEXT,
  reviewed_at TIMESTAMPTZ,
  published_by TEXT,
  published_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  UNIQUE(document_id, version_number)
);
ALTER TABLE documents
  ADD CONSTRAINT documents_current_version_fk
  FOREIGN KEY(current_version_id) REFERENCES document_versions(id) ON DELETE RESTRICT;

CREATE TABLE IF NOT EXISTS audit_events (
  id BIGSERIAL PRIMARY KEY,
  actor_id TEXT NOT NULL,
  action VARCHAR(80) NOT NULL,
  entity_type VARCHAR(80) NOT NULL,
  entity_id TEXT NOT NULL,
  reason TEXT NOT NULL DEFAULT '',
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS documents_published_updated_idx ON documents(updated_at DESC) WHERE published_at IS NOT NULL;
CREATE INDEX IF NOT EXISTS versions_document_history_idx ON document_versions(document_id, version_number DESC);
CREATE INDEX IF NOT EXISTS audit_entity_idx ON audit_events(entity_type, entity_id, created_at DESC);

CREATE OR REPLACE FUNCTION prevent_published_version_mutation() RETURNS trigger AS $$
BEGIN
  IF TG_OP = 'DELETE' THEN
    IF OLD.review_status IN ('PUBLISHED','ARCHIVED') THEN
      RAISE EXCEPTION 'Published document versions cannot be deleted';
    END IF;
    RETURN OLD;
  END IF;
  IF OLD.review_status IN ('PUBLISHED','ARCHIVED') THEN
    IF OLD.review_status = 'PUBLISHED'
       AND NEW.review_status = 'ARCHIVED'
       AND (to_jsonb(NEW) - 'review_status') = (to_jsonb(OLD) - 'review_status') THEN
      RETURN NEW;
    END IF;
    RAISE EXCEPTION 'Published document versions are immutable';
  END IF;
  RETURN NEW;
END;
$$ LANGUAGE plpgsql;
CREATE TRIGGER document_versions_immutable
BEFORE UPDATE OR DELETE ON document_versions
FOR EACH ROW EXECUTE FUNCTION prevent_published_version_mutation();

CREATE OR REPLACE FUNCTION prevent_audit_mutation() RETURNS trigger AS $$
BEGIN
  RAISE EXCEPTION 'Audit events are append-only';
END;
$$ LANGUAGE plpgsql;
CREATE TRIGGER audit_events_append_only
BEFORE UPDATE OR DELETE ON audit_events
FOR EACH ROW EXECUTE FUNCTION prevent_audit_mutation();
