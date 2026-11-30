package ir.fattahrah.app.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "user_documents", indices = [Index("category"), Index("createdAt")])
data class UserDocumentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String,
    val description: String = "",
    val originalFileName: String,
    val mimeType: String,
    val filePath: String,
    val createdAt: Long = System.currentTimeMillis()
)
