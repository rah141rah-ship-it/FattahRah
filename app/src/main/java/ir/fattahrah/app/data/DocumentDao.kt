package ir.fattahrah.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DocumentDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(document: DocumentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(documents: List<DocumentEntity>): List<Long>

    @Query("SELECT * FROM documents ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents WHERE status = :status ORDER BY updatedAt DESC")
    fun observeByStatus(status: String): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): DocumentEntity?

    @Query("SELECT * FROM documents WHERE title = :title LIMIT 1")
    suspend fun findByTitle(title: String): DocumentEntity?

    @Query("SELECT * FROM documents WHERE sourceUrl = :sourceUrl LIMIT 1")
    suspend fun findBySourceUrl(sourceUrl: String): DocumentEntity?

    @Query("UPDATE documents SET bodyText = :bodyText, localFileName = :localFileName, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateOfflineContent(id: Long, bodyText: String, localFileName: String, updatedAt: Long = System.currentTimeMillis())

    @Query("SELECT * FROM documents WHERE remoteId = :remoteId LIMIT 1")
    suspend fun findByRemoteId(remoteId: Long): DocumentEntity?

    @Query("""
        SELECT documents.* FROM documents
        INNER JOIN document_fts ON documents.id = document_fts.rowid
        WHERE document_fts MATCH :matchExpression
        ORDER BY documents.updatedAt DESC
        LIMIT 100
    """)
    suspend fun searchFullText(matchExpression: String): List<DocumentEntity>

    @Query("SELECT COUNT(*) FROM documents")
    fun observeCount(): Flow<Int>

    @Query("DELETE FROM documents WHERE id = :id")
    suspend fun deleteById(id: Long)
}
