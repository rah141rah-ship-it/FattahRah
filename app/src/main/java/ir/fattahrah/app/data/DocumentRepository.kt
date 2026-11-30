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
        val expression = terms.joinToString(" AND ") { "\"${it.replace("\"", "\"\"")}\"" }
        return dao.searchFullText(expression)
    }

    suspend fun getDocument(id: Long): DocumentEntity? = dao.findById(id)
}
