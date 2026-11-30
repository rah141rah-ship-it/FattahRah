package ir.fattahrah.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LegalDocumentDao {
    @Query("SELECT * FROM documents ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<LegalDocument>>

    @Query("""
        SELECT documents.* FROM documents
        INNER JOIN documents_fts ON documents.id = documents_fts.rowid
        WHERE documents_fts MATCH :matchQuery
        ORDER BY documents.updatedAt DESC
        LIMIT 100
    """)
    suspend fun search(matchQuery: String): List<LegalDocument>

    @Query("SELECT * FROM documents WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): LegalDocument?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(document: LegalDocument): Long

    @Query("SELECT COUNT(*) FROM documents")
    suspend fun count(): Int
}
