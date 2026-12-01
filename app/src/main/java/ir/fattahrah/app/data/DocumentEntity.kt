package ir.fattahrah.app.data

import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.PrimaryKey

object DocumentStatus {
    const val VERIFIED = "تأییدشده"
    const val AMENDED = "اصلاح‌شده"
    const val REPEALED = "منسوخ"
    const val UNVERIFIED = "بررسی‌نشده"
    const val SOURCE_APPROVED = "منبع تأییدشده توسط مالک پروژه"
}

@Entity(
    tableName = "documents",
    indices = [
        Index("category"),
        Index("status"),
        Index("updatedAt"),
        Index(value = ["remoteId"], unique = true)
    ]
)
data class DocumentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String,
    val issuer: String,
    val documentNumber: String = "",
    val approvalDate: String = "",
    val publicationDate: String = "",
    val effectiveDate: String = "",
    val status: String = DocumentStatus.UNVERIFIED,
    val sourceName: String = "",
    val sourceUrl: String = "",
    val bodyText: String = "",
    val versionLabel: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val remoteId: Long? = null,
    val localFileName: String = ""
)

@Fts4(contentEntity = DocumentEntity::class)
@Entity(tableName = "document_fts")
data class DocumentFts(
    val title: String,
    val category: String,
    val issuer: String,
    val documentNumber: String,
    val bodyText: String
)
