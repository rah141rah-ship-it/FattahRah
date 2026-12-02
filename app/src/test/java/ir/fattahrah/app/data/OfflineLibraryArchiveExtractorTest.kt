package ir.fattahrah.app.data

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class OfflineLibraryArchiveExtractorTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun extractsRootDirectoryManifestAndPdf() {
        val pdfBytes = "%PDF-1.7\nfixture".toByteArray(Charsets.US_ASCII)
        val archive = zipOf(
            "transport_safety_library/" to ByteArray(0),
            "transport_safety_library/manifest.json" to """{"files":[{"file":"sample.pdf"}]}""".toByteArray(),
            "transport_safety_library/sample.pdf" to pdfBytes
        )
        val destination = File(temporaryFolder.root, "library")

        OfflineLibraryArchiveExtractor.extract(ByteArrayInputStream(archive), destination)

        assertTrue(File(destination, "manifest.json").isFile)
        assertArrayEquals(pdfBytes, File(destination, "sample.pdf").readBytes())
        assertEquals(
            """{"files":[{"file":"sample.pdf"}]}""",
            File(destination, "manifest.json").readText()
        )
    }

    @Test
    fun normalizesWindowsSeparators() {
        val archive = zipOf(
            "transport_safety_library\\sample.pdf" to "%PDF-1.7".toByteArray()
        )
        val destination = File(temporaryFolder.root, "windows-path")

        OfflineLibraryArchiveExtractor.extract(ByteArrayInputStream(archive), destination)

        assertTrue(File(destination, "sample.pdf").isFile)
    }

    @Test
    fun rejectsParentTraversal() {
        val archive = zipOf(
            "transport_safety_library/../outside.txt" to "not allowed".toByteArray()
        )
        val destination = File(temporaryFolder.root, "unsafe")
        val outside = File(temporaryFolder.root, "outside.txt")

        try {
            OfflineLibraryArchiveExtractor.extract(ByteArrayInputStream(archive), destination)
            throw AssertionError("Expected unsafe ZIP path to be rejected")
        } catch (expected: IllegalArgumentException) {
            assertEquals("Invalid library archive path", expected.message)
        }

        assertFalse(outside.exists())
    }

    @Test
    fun rejectsWindowsParentTraversal() {
        val archive = zipOf(
            "transport_safety_library\\\\..\\\\outside.txt" to "not allowed".toByteArray()
        )
        val destination = File(temporaryFolder.root, "unsafe-windows")
        val outside = File(temporaryFolder.root, "outside.txt")

        try {
            OfflineLibraryArchiveExtractor.extract(ByteArrayInputStream(archive), destination)
            throw AssertionError("Expected Windows-style traversal to be rejected")
        } catch (expected: IllegalArgumentException) {
            assertEquals("Invalid library archive path", expected.message)
        }

        assertFalse(outside.exists())
    }

    @Test
    fun rejectsAbsoluteArchivePaths() {
        val archive = zipOf(
            "/outside.txt" to "not allowed".toByteArray()
        )
        val destination = File(temporaryFolder.root, "unsafe-absolute")

        try {
            OfflineLibraryArchiveExtractor.extract(ByteArrayInputStream(archive), destination)
            throw AssertionError("Expected absolute ZIP path to be rejected")
        } catch (expected: IllegalArgumentException) {
            assertEquals("Invalid library archive path", expected.message)
        }
    }

    private fun zipOf(vararg entries: Pair<String, ByteArray>): ByteArray {
        val bytes = ByteArrayOutputStream()
        ZipOutputStream(bytes).use { zip ->
            entries.forEach { (name, content) ->
                zip.putNextEntry(ZipEntry(name))
                if (!name.endsWith("/")) zip.write(content)
                zip.closeEntry()
            }
        }
        return bytes.toByteArray()
    }
}
