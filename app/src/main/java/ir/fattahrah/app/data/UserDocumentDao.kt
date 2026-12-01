package ir.fattahrah.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDocumentDao {
    @Insert
    suspend fun insert(document: UserDocumentEntity): Long

    @Update
    suspend fun update(document: UserDocumentEntity)

    @Query("SELECT * FROM user_documents")
    suspend fun getAll(): List<UserDocumentEntity>

    @Query("SELECT * FROM user_documents WHERE filePath = :filePath LIMIT 1")
    suspend fun findByFilePath(filePath: String): UserDocumentEntity?

    @Query("SELECT * FROM user_documents WHERE category = :category ORDER BY createdAt DESC")
    fun observeByCategory(category: String): Flow<List<UserDocumentEntity>>

    @Query("DELETE FROM user_documents WHERE id = :id")
    suspend fun deleteById(id: Long)
}
