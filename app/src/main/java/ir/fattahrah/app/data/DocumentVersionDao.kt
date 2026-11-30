package ir.fattahrah.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

@Dao
interface DocumentVersionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(version: DocumentVersionEntity): Long

    @Query("SELECT * FROM document_versions WHERE remoteVersionId = :remoteId LIMIT 1")
    suspend fun findByRemoteId(remoteId: Long): DocumentVersionEntity?

    @Query("UPDATE document_versions SET isCurrent = 0 WHERE documentId = :documentId")
    suspend fun clearCurrentVersion(documentId: Long)

    @Query("""
        SELECT * FROM document_versions
        WHERE documentId = :documentId
        ORDER BY recordedAt DESC, id DESC
    """)
    suspend fun getHistory(documentId: Long): List<DocumentVersionEntity>

    @Query("""
        SELECT * FROM document_versions
        WHERE documentId = :documentId AND isCurrent = 1
        ORDER BY recordedAt DESC, id DESC
        LIMIT 1
    """)
    suspend fun getCurrentVersion(documentId: Long): DocumentVersionEntity?

    @Transaction
    suspend fun addVersion(version: DocumentVersionEntity): Long {
        clearCurrentVersion(version.documentId)
        return insert(version.copy(isCurrent = true))
    }
}
