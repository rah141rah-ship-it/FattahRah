package ir.fattahrah.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [DocumentEntity::class, DocumentFts::class], version = 1, exportSchema = false)
abstract class FattahRahDatabase : RoomDatabase() {
    abstract fun documentDao(): DocumentDao

    companion object {
        @Volatile private var INSTANCE: FattahRahDatabase? = null

        fun getInstance(context: Context): FattahRahDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FattahRahDatabase::class.java,
                    "fattahrah_documents.db"
                ).build().also { INSTANCE = it }
            }
    }
}
