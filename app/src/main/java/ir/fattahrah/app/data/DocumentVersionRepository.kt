package ir.fattahrah.app.data

/**
 * Captures immutable local snapshots. Authorization to publish legal content
 * must be enforced by the central backend, not by this offline repository.
 */
class DocumentVersionRepository(
    private val documents: DocumentDao,
    private val versions: DocumentVersionDao
) {
    suspend fun captureCurrentDocument(
        documentId: Long,
        changeSummary: String = "ثبت نسخه"
    ): Result<Long> = runCatching {
        val document = documents.findById(documentId)
            ?: throw IllegalArgumentException("سند موردنظر پیدا نشد.")

        versions.addVersion(
            DocumentVersionEntity(
                documentId = document.id,
                versionLabel = document.versionLabel.ifBlank { "نسخه ثبت‌شده" },
                status = document.status,
                bodyText = document.bodyText,
                sourceName = document.sourceName,
                sourceUrl = document.sourceUrl,
                effectiveFrom = document.effectiveDate,
                changeSummary = changeSummary,
                isCurrent = true
            )
        )
    }

    suspend fun getHistory(documentId: Long): List<DocumentVersionEntity> =
        versions.getHistory(documentId)

    suspend fun getCurrentVersion(documentId: Long): DocumentVersionEntity? =
        versions.getCurrentVersion(documentId)
}
