package ir.fattahrah.app.data
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
@Dao interface LegalTopicDao {
 @Insert(onConflict=OnConflictStrategy.REPLACE) suspend fun upsertTopics(topics:List<LegalTopicEntity>)
 @Insert(onConflict=OnConflictStrategy.IGNORE) suspend fun addDocumentTopics(links:List<DocumentTopicCrossRef>)
 @Query("SELECT * FROM legal_topics WHERE parentId IS NULL ORDER BY sortOrder") fun observeRootTopics():Flow<List<LegalTopicEntity>>
 @Query("SELECT * FROM legal_topics WHERE parentId=:parentId ORDER BY sortOrder") fun observeChildren(parentId:String):Flow<List<LegalTopicEntity>>
 @Query("""SELECT documents.* FROM documents INNER JOIN document_topic_cross_ref ON documents.id=document_topic_cross_ref.documentId WHERE document_topic_cross_ref.topicId=:topicId ORDER BY documents.updatedAt DESC""")
 fun observeDocuments(topicId:String):Flow<List<DocumentEntity>>
}
