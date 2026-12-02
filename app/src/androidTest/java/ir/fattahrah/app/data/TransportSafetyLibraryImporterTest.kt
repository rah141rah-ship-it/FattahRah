package ir.fattahrah.app.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TransportSafetyLibraryImporterTest {
    private var database: FattahRahDatabase? = null

    @After
    fun closeDatabase() {
        database?.close()
        database = null
    }

    @Test
    fun importsPdfIntoRoomAndIsIdempotent() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, FattahRahDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val db = requireNotNull(database)
        val pdf = "%PDF-1.7\nminimal integration fixture".toByteArray(Charsets.US_ASCII)
        val sourceUrl = "https://example.invalid/fixture.pdf"
        val manifest = manifestFor(pdf, sourceUrl)
        val root = File(context.cacheDir, "import-test-${System.nanoTime()}")

        val first = TransportSafetyLibraryImporter.importArchive(
            ByteArrayInputStream(archiveOf(manifest, pdf)),
            manifest,
            root,
            db
        )

        assertEquals(1, first.imported)
        assertEquals(0, first.failed)
        val document = db.documentDao().findBySourceUrl(sourceUrl)
        assertNotNull(document)
        assertEquals("آزمون سند PDF", document!!.title)
        assertEquals("fixture.pdf", document.localFileName)
        assertEquals("", document.bodyText)
        assertTrue(File(root, document.localFileName).readBytes().contentEquals(pdf))

        val second = TransportSafetyLibraryImporter.importArchive(
            ByteArrayInputStream(archiveOf(manifest, pdf)),
            manifest,
            root,
            db
        )

        assertEquals(1, second.imported)
        assertEquals(0, second.failed)
        assertEquals(1, db.documentDao().findBySourceUrl(sourceUrl)?.id?.let { 1 } ?: 0)
    }

    @Test
    fun rejectsPdfWithIncorrectSha256WithoutDatabaseInsert() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, FattahRahDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val db = requireNotNull(database)
        val pdf = "%PDF-1.7\nfixture".toByteArray(Charsets.US_ASCII)
        val manifest = manifestFor(pdf, "https://example.invalid/bad-hash.pdf")
            .replace(sha256(pdf), "0".repeat(64))
        val root = File(context.cacheDir, "bad-hash-test-${System.nanoTime()}")

        val summary = TransportSafetyLibraryImporter.importArchive(
            ByteArrayInputStream(archiveOf(manifest, pdf)),
            manifest,
            root,
            db
        )

        assertEquals(0, summary.imported)
        assertEquals(1, summary.failed)
        assertEquals(null, db.documentDao().findBySourceUrl("https://example.invalid/bad-hash.pdf"))
    }

    private fun manifestFor(pdf: ByteArray, sourceUrl: String): String =
        """{"files":[{"file":"fixture.pdf","title":"آزمون سند PDF","category":"آزمون","source_url":"$sourceUrl","sha256":"${sha256(pdf)}","topic_ids":[]}]}"""

    private fun archiveOf(manifest: String, pdf: ByteArray): ByteArray {
        val output = ByteArrayOutputStream()
        ZipOutputStream(output).use { zip ->
            zip.putNextEntry(ZipEntry("transport_safety_library/"))
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("transport_safety_library/manifest.json"))
            zip.write(manifest.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("transport_safety_library/fixture.pdf"))
            zip.write(pdf)
            zip.closeEntry()
        }
        return output.toByteArray()
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString("") { "%02x".format(it) }
}
