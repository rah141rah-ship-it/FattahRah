package ir.fattahrah.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [DocumentEntity::class, DocumentFts::class, DocumentVersionEntity::class],
    version = 3,
    exportSchema = false
)
abstract class FattahRahDatabase : RoomDatabase() {
    abstract fun documentDao(): DocumentDao
    abstract fun documentVersionDao(): DocumentVersionDao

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

        @Volatile private var INSTANCE: FattahRahDatabase? = null

        fun getInstance(context: Context): FattahRahDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FattahRahDatabase::class.java,
                    "fattahrah_documents.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
