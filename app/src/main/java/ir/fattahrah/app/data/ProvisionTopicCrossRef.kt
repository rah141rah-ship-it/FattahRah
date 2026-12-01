package ir.fattahrah.app.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * Links an individual article/paragraph to one or more legal taxonomy topics.
 * Document-level links remain available for documents without extracted provisions.
 */
@Entity(
    tableName = "provision_topic_cross_ref",
    primaryKeys = ["provisionId", "topicId"],
    foreignKeys = [
        ForeignKey(
            entity = LegalProvisionEntity::class,
            parentColumns = ["id"],
            childColumns = ["provisionId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = LegalTopicEntity::class,
            parentColumns = ["id"],
            childColumns = ["topicId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("topicId"), Index("provisionId")]
)
data class ProvisionTopicCrossRef(
    val provisionId: Long,
    val topicId: String
)
