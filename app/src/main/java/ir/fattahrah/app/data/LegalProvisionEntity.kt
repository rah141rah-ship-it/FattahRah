package ir.fattahrah.app.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

object LegalProvisionStatus {
    const val SOURCE_TEXT_UNREVIEWED = "متن منبع رسمی؛ بازبینی حقوقی لازم"
    const val VERIFIED = "بازبینی حقوقی‌شده"
    const val AMENDED = "اصلاح‌شده"
    const val REPEALED = "منسوخ"
    const val SUSPENDED = "موقوف‌الاجرا"
    const val UNVERIFIED = "بررسی‌نشده"
}

/**
 * Article-level offline record. Parent-child links support articles, notes,
 * paragraphs and subparagraphs without flattening their legal hierarchy.
 */
@Entity(
    tableName = "legal_provisions",
    foreignKeys = [
        ForeignKey(
            entity = DocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["documentId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = LegalProvisionEntity::class,
            parentColumns = ["id"],
            childColumns = ["parentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("documentId"),
        Index("parentId"),
        Index("validityStatus"),
        Index(value = ["documentId", "provisionKey"], unique = true)
    ]
)
data class LegalProvisionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val documentId: Long,
    val parentId: Long? = null,
    val provisionKey: String,
    val provisionType: String,
    val numberLabel: String,
    val heading: String = "",
    val bodyText: String,
    val validityStatus: String = LegalProvisionStatus.UNVERIFIED,
    val effectiveFrom: String = "",
    val sourceUrl: String = "",
    val sourceNote: String = "",
    val sortOrder: Int = 0,
    val checkedAt: Long = System.currentTimeMillis()
)
