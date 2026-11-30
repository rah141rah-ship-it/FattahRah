package ir.fattahrah.app.data

import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.PrimaryKey
import androidx.room.ColumnInfo

@Entity(tableName = "documents")
data class LegalDocument(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val issuer: String = "",
    val documentNumber: String = "",
    val approvalDate: String = "",
    val publicationDate: String = "",
    val effectiveDate: String = "",
    val status: String = "بررسی‌نشده",
    val sourceUrl: String = "",
    val bodyText: String,
    val category: String = "عمومی",
    val updatedAt: Long = System.currentTimeMillis(),
    val isVerified: Boolean = false
)

@Fts4(contentEntity = LegalDocument::class)
@Entity(tableName = "documents_fts")
data class LegalDocumentFts(
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "bodyText") val bodyText: String,
    @ColumnInfo(name = "category") val category: String
)
