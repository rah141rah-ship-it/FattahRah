package ir.fattahrah.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [DocumentEntity::class, DocumentFts::class, DocumentVersionEntity::class, UserDocumentEntity::class, LegalTopicEntity::class, DocumentTopicCrossRef::class, LegalProvisionEntity::class, ProvisionTopicCrossRef::class],
    version = 8,
    exportSchema = false
)
abstract class FattahRahDatabase : RoomDatabase() {
    abstract fun documentDao(): DocumentDao
    abstract fun documentVersionDao(): DocumentVersionDao
    abstract fun userDocumentDao(): UserDocumentDao
    abstract fun legalTopicDao(): LegalTopicDao
    abstract fun legalProvisionDao(): LegalProvisionDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS document_versions (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        documentId INTEGER NOT NULL,
                        versionLabel TEXT NOT NULL,
                        status TEXT NOT NULL,
                        bodyText TEXT NOT NULL,
                        sourceName TEXT NOT NULL,
                        sourceUrl TEXT NOT NULL,
                        effectiveFrom TEXT NOT NULL,
                        recordedAt INTEGER NOT NULL,
                        changeSummary TEXT NOT NULL,
                        isCurrent INTEGER NOT NULL,
                        FOREIGN KEY(documentId) REFERENCES documents(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_document_versions_documentId ON document_versions(documentId)"
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_document_versions_documentId_isCurrent ON document_versions(documentId, isCurrent)"
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE documents ADD COLUMN remoteId INTEGER")
                database.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_documents_remoteId ON documents(remoteId)")
                database.execSQL("ALTER TABLE document_versions ADD COLUMN remoteVersionId INTEGER")
                database.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_document_versions_remoteVersionId ON document_versions(remoteVersionId)")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS user_documents (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        category TEXT NOT NULL,
                        description TEXT NOT NULL,
                        originalFileName TEXT NOT NULL,
                        mimeType TEXT NOT NULL,
                        filePath TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                """.trimIndent())
                database.execSQL("CREATE INDEX IF NOT EXISTS index_user_documents_category ON user_documents(category)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_user_documents_createdAt ON user_documents(createdAt)")
            }
        }


        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS legal_topics (
                        id TEXT NOT NULL PRIMARY KEY,
                        title TEXT NOT NULL,
                        parentId TEXT,
                        sortOrder INTEGER NOT NULL
                    )
                """.trimIndent())
                database.execSQL("CREATE INDEX IF NOT EXISTS index_legal_topics_parentId ON legal_topics(parentId)")
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS document_topic_cross_ref (
                        documentId INTEGER NOT NULL,
                        topicId TEXT NOT NULL,
                        PRIMARY KEY(documentId, topicId),
                        FOREIGN KEY(documentId) REFERENCES documents(id) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(topicId) REFERENCES legal_topics(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                """.trimIndent())
                database.execSQL("CREATE INDEX IF NOT EXISTS index_document_topic_cross_ref_topicId ON document_topic_cross_ref(topicId)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_document_topic_cross_ref_documentId ON document_topic_cross_ref(documentId)")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS legal_provisions (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        documentId INTEGER NOT NULL,
                        parentId INTEGER,
                        provisionKey TEXT NOT NULL,
                        provisionType TEXT NOT NULL,
                        numberLabel TEXT NOT NULL,
                        heading TEXT NOT NULL,
                        bodyText TEXT NOT NULL,
                        validityStatus TEXT NOT NULL,
                        effectiveFrom TEXT NOT NULL,
                        sourceUrl TEXT NOT NULL,
                        sourceNote TEXT NOT NULL,
                        sortOrder INTEGER NOT NULL,
                        checkedAt INTEGER NOT NULL,
                        FOREIGN KEY(documentId) REFERENCES documents(id) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(parentId) REFERENCES legal_provisions(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                """.trimIndent())
                database.execSQL("CREATE INDEX IF NOT EXISTS index_legal_provisions_documentId ON legal_provisions(documentId)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_legal_provisions_parentId ON legal_provisions(parentId)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_legal_provisions_validityStatus ON legal_provisions(validityStatus)")
                database.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_legal_provisions_documentId_provisionKey ON legal_provisions(documentId, provisionKey)")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS provision_topic_cross_ref (
                        provisionId INTEGER NOT NULL,
                        topicId TEXT NOT NULL,
                        PRIMARY KEY(provisionId, topicId),
                        FOREIGN KEY(provisionId) REFERENCES legal_provisions(id) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(topicId) REFERENCES legal_topics(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                """.trimIndent())
                database.execSQL("CREATE INDEX IF NOT EXISTS index_provision_topic_cross_ref_topicId ON provision_topic_cross_ref(topicId)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_provision_topic_cross_ref_provisionId ON provision_topic_cross_ref(provisionId)")
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE documents ADD COLUMN localFileName TEXT NOT NULL DEFAULT ''")
            }
        }

        @Volatile private var INSTANCE: FattahRahDatabase? = null

        fun getInstance(context: Context): FattahRahDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FattahRahDatabase::class.java,
                    "fattahrah_documents.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
