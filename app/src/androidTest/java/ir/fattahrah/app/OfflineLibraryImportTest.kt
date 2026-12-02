package ir.fattahrah.app

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import ir.fattahrah.app.data.FattahRahDatabase
import ir.fattahrah.app.data.TransportSafetyLibraryImporter
import ir.fattahrah.app.data.seedLegalTopics
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class OfflineLibraryImportTest {
    @Test
    fun bundledArchiveExtractsEveryPdfAndRegistersIt() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(
            context,
            FattahRahDatabase::class.java
        ).build()

        try {
            // The production startup seeds topic rows before linking imported PDFs.
            seedLegalTopics(database)
            val summary = TransportSafetyLibraryImporter.importIfNeeded(context, database)
            assertTrue(summary.message, !summary.message.startsWith("ورود کتابخانه انجام نشد"))
            assertTrue(summary.message, summary.imported > 0)
            assertEquals(summary.message, 0, summary.failed)

            val libraryRoot = File(context.filesDir, "transport_safety_library")
            val manifestFile = File(libraryRoot, "manifest.json")
            assertTrue("Extracted manifest is missing", manifestFile.isFile)

            val manifest = JSONObject(manifestFile.readText(Charsets.UTF_8))
            val files = manifest.getJSONArray("files")
            assertTrue("Bundled manifest contains no PDFs", files.length() > 0)

            for (index in 0 until files.length()) {
                val fileName = files.getJSONObject(index).getString("file")
                assertEquals("Manifest entry must be a plain PDF filename", fileName, File(fileName).name)
                val pdf = File(libraryRoot, fileName)
                assertTrue("Missing extracted PDF: $fileName", pdf.isFile)
                val header = pdf.inputStream().use { input ->
                    ByteArray(5).also { bytes ->
                        assertEquals("Short PDF header: $fileName", 5, input.read(bytes))
                    }
                }
                assertEquals("Invalid PDF header: $fileName", "%PDF-", String(header, Charsets.US_ASCII))
            }

            assertEquals("Not every bundled PDF was imported", files.length(), summary.imported)
        } finally {
            database.close()
        }
    }
}
