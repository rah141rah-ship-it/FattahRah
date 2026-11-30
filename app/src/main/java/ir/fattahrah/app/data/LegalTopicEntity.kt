package ir.fattahrah.app.data
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
@Entity(tableName="legal_topics", indices=[Index("parentId")])
data class LegalTopicEntity(@androidx.room.PrimaryKey val id:String,val title:String,val parentId:String?,val sortOrder:Int)
@Entity(tableName="document_topic_cross_ref",primaryKeys=["documentId","topicId"],foreignKeys=[
 ForeignKey(entity=DocumentEntity::class,parentColumns=["id"],childColumns=["documentId"],onDelete=ForeignKey.CASCADE),
 ForeignKey(entity=LegalTopicEntity::class,parentColumns=["id"],childColumns=["topicId"],onDelete=ForeignKey.CASCADE)
],indices=[Index("topicId"),Index("documentId")])
data class DocumentTopicCrossRef(val documentId:Long,val topicId:String)
