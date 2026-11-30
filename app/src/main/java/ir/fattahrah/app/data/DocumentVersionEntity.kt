package ir.fattahrah.app.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Immutable snapshot of a legal document at a specific publication point.
 * Previous snapshots remain available when a new version is recorded.
 */
@Entity(
    tableName = "document_versions",
    foreignKeys = [
        ForeignKey(
            entity = DocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["documentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["documentId"]),
        Index(value = ["documentId", "isCurrent"]),
        Index(value = ["remoteVersionId"], unique = true)
    ]
)
data class DocumentVersionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val documentId: Long,
    val versionLabel: String,
    val status: String,
    val bodyText: String,
    val sourceName: String,
    val sourceUrl: String,
    val effectiveFrom: String,
    val recordedAt: Long = System.currentTimeMillis(),
    val changeSummary: String = "",
    val isCurrent: Boolean = true,
    val remoteVersionId: Long? = null
)
