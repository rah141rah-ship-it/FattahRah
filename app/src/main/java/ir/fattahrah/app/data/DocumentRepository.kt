package ir.fattahrah.app.data

import kotlinx.coroutines.flow.Flow

class DocumentRepository(private val dao: DocumentDao) {
    fun observeDocuments(): Flow<List<DocumentEntity>> = dao.observeAll()

    fun observeVerifiedDocuments(): Flow<List<DocumentEntity>> =
        dao.observeByStatus(DocumentStatus.VERIFIED)

    fun observeDocumentCount(): Flow<Int> = dao.observeCount()

    suspend fun search(query: String): List<DocumentEntity> {
        val terms = query.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (terms.isEmpty()) return emptyList()
        val expression = terms.take(8).joinToString(" AND ") {
            "\"" + it.replace("\"", "") + "\""
        }
        return dao.searchFullText(expression)
    }

    suspend fun getDocument(id: Long): DocumentEntity? = dao.findById(id)

    /**
     * Public catalogue insertion is gated by metadata and source validation.
     * This is a client-side safeguard; production publishing must also be authorized
     * and validated by the central server.
     */
    suspend fun publish(document: DocumentEntity): Result<Long> {
        val validation = DocumentValidation.validateForPublication(document)
        if (!validation.isValid) {
            return Result.failure(
                IllegalArgumentException(validation.errors.joinToString("\\n"))
            )
        }
        return runCatching { dao.insert(document) }
    }
}
