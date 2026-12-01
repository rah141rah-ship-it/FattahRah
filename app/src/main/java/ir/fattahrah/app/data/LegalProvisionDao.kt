package ir.fattahrah.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LegalProvisionDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(provision: LegalProvisionEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(provisions: List<LegalProvisionEntity>): List<Long>

    @Query("""
        SELECT * FROM legal_provisions
        WHERE documentId = :documentId
        ORDER BY sortOrder ASC, id ASC
    """)
    fun observeByDocument(documentId: Long): Flow<List<LegalProvisionEntity>>

    @Query("""
        SELECT * FROM legal_provisions
        WHERE documentId = :documentId
        ORDER BY sortOrder ASC, id ASC
    """)
    suspend fun getByDocument(documentId: Long): List<LegalProvisionEntity>

    @Query("""
        SELECT * FROM legal_provisions
        WHERE documentId = :documentId AND provisionKey = :provisionKey
        LIMIT 1
    """)
    suspend fun findByKey(documentId: Long, provisionKey: String): LegalProvisionEntity?

    @Query("""
        SELECT * FROM legal_provisions
        WHERE numberLabel LIKE '%' || :query || '%'
           OR heading LIKE '%' || :query || '%'
           OR bodyText LIKE '%' || :query || '%'
        ORDER BY documentId ASC, sortOrder ASC
        LIMIT 200
    """)
    suspend fun search(query: String): List<LegalProvisionEntity>

    @Query("SELECT COUNT(*) FROM legal_provisions WHERE documentId = :documentId")
    suspend fun countForDocument(documentId: Long): Int
}
