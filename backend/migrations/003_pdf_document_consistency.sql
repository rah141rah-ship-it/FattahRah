-- Ensure a PDF asset cannot point at a version belonging to another document.
ALTER TABLE document_versions
  ADD CONSTRAINT document_versions_id_document_unique UNIQUE (id, document_id);

ALTER TABLE document_pdf_assets
  ADD CONSTRAINT document_pdf_assets_version_document_fk
  FOREIGN KEY (version_id, document_id)
  REFERENCES document_versions(id, document_id)
  ON DELETE RESTRICT;
