-- Track OCR processing independently from PDF storage and document review.
ALTER TABLE document_pdf_assets
  DROP CONSTRAINT IF EXISTS document_pdf_assets_extracted_text_length_check;

ALTER TABLE document_pdf_assets
  ADD CONSTRAINT document_pdf_assets_extracted_text_length_check
  CHECK (extracted_text_length >= 0 AND extracted_text_length <= 2000000);

ALTER TABLE document_pdf_assets
  ADD COLUMN IF NOT EXISTS ocr_status VARCHAR(20) NOT NULL DEFAULT 'NOT_REQUIRED'
    CHECK (ocr_status IN ('NOT_REQUIRED','PENDING','PROCESSING','COMPLETED','FAILED')),
  ADD COLUMN IF NOT EXISTS ocr_error TEXT NOT NULL DEFAULT '',
  ADD COLUMN IF NOT EXISTS ocr_completed_at TIMESTAMPTZ;

CREATE TABLE IF NOT EXISTS pdf_ocr_jobs (
  id BIGSERIAL PRIMARY KEY,
  asset_id BIGINT NOT NULL UNIQUE REFERENCES document_pdf_assets(id) ON DELETE CASCADE,
  base_body_text TEXT NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'PENDING'
    CHECK (status IN ('PENDING','PROCESSING','COMPLETED','FAILED')),
  attempts INTEGER NOT NULL DEFAULT 0 CHECK (attempts >= 0 AND attempts <= 3),
  available_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  locked_at TIMESTAMPTZ,
  last_error TEXT NOT NULL DEFAULT '',
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS pdf_ocr_jobs_queue_idx
  ON pdf_ocr_jobs(status, available_at, created_at)
  WHERE status IN ('PENDING','PROCESSING');
