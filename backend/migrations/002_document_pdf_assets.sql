CREATE TABLE IF NOT EXISTS document_pdf_assets (
  id BIGSERIAL PRIMARY KEY,
  document_id BIGINT NOT NULL REFERENCES documents(id) ON DELETE RESTRICT,
  version_id BIGINT NOT NULL REFERENCES document_versions(id) ON DELETE RESTRICT,
  original_name VARCHAR(180) NOT NULL,
  storage_key VARCHAR(80) NOT NULL UNIQUE,
  sha256 CHAR(64) NOT NULL,
  byte_size BIGINT NOT NULL CHECK (byte_size > 0 AND byte_size <= 26214400),
  page_count INTEGER NOT NULL CHECK (page_count > 0 AND page_count <= 1000),
  extracted_text_length INTEGER NOT NULL CHECK (extracted_text_length > 0 AND extracted_text_length <= 2000000),
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  UNIQUE(version_id, sha256)
);

CREATE INDEX IF NOT EXISTS document_pdf_assets_version_idx
  ON document_pdf_assets(version_id, created_at DESC);
