package ir.fattahrah.app.data

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.security.MessageDigest

/**
 * Imports the bundled PDF archive and registers its metadata in Room.
 * PDF text extraction is deliberately deferred to a separate indexing task.
 */
object TransportSafetyLibraryImporter {
    private const val ASSET_ZIP = "transport_safety_library.zip"
    private const val ASSET_MANIFEST = "transport_safety_library_manifest.json"
    private const val ROOT = "transport_safety_library"

    suspend fun importIfNeeded(context: Context, database: FattahRahDatabase): ImportSummary {
        return try {
            importInternal(context, database)
        } catch (error: Exception) {
            ImportSummary(0, 0, "ورود کتابخانه انجام نشد: ${error.localizedMessage ?: "خطای نامشخص"}")
        }
    }

    private suspend fun importInternal(context: Context, database: FattahRahDatabase): ImportSummary {
        val root = File(context.filesDir, ROOT)
        val manifestFile = File(root, "manifest.json")
        val bundledManifest = context.assets.open(ASSET_MANIFEST)
            .bufferedReader(Charsets.UTF_8).use { it.readText() }
        val mustExtract = !manifestFile.exists() ||
            runCatching { manifestFile.readText(Charsets.UTF_8) != bundledManifest }.getOrDefault(true)

        if (mustExtract) {
            context.assets.open(ASSET_ZIP).use { archive ->
                root.deleteRecursively()
                check(root.mkdirs() || root.isDirectory) { "فضای ذخیره‌سازی در دسترس نیست" }
                OfflineLibraryArchiveExtractor.extract(archive, root)
            }
        }
        check(manifestFile.isFile) { "فهرست بسته PDF پیدا نشد" }
        check(manifestFile.readText(Charsets.UTF_8) == bundledManifest) { "نسخه فهرست PDF با بسته یکسان نیست" }
        return importExtractedLibrary(root, database)
    }

    /**
     * Shared archive-to-Room path used by instrumentation tests and production.
     * The manifest is also checked against the copy contained in the archive.
     */
    internal suspend fun importArchive(
        archive: InputStream,
        bundledManifest: String,
        root: File,
        database: FattahRahDatabase
    ): ImportSummary {
        root.deleteRecursively()
        check(root.mkdirs() || root.isDirectory) { "فضای ذخیره‌سازی در دسترس نیست" }
        OfflineLibraryArchiveExtractor.extract(archive, root)
        val manifestFile = File(root, "manifest.json")
        check(manifestFile.isFile) { "فهرست بسته PDF پیدا نشد" }
        check(manifestFile.readText(Charsets.UTF_8) == bundledManifest) {
            "نسخه فهرست PDF با بسته یکسان نیست"
        }
        return importExtractedLibrary(root, database)
    }

    private suspend fun importExtractedLibrary(root: File, database: FattahRahDatabase): ImportSummary {
        val manifest = JSONObject(File(root, "manifest.json").readText(Charsets.UTF_8))
        val files = manifest.optJSONArray("files")
            ?: return ImportSummary(0, 0, "فهرست PDF خالی است.")
        var imported = 0
        var failed = 0

        for (index in 0 until files.length()) {
            try {
                val item = files.getJSONObject(index)
                val fileName = item.getString("file")
                require(fileName == File(fileName).name && fileName.endsWith(".pdf", true))
                val pdfFile = File(root, fileName)
                val hasPdfHeader = pdfFile.isFile && pdfFile.inputStream().use { input ->
                    val header = ByteArray(5)
                    input.read(header) == 5 && header.contentEquals("%PDF-".toByteArray())
                }
                if (!hasPdfHeader) {
                    failed++
                    continue
                }

                val actualHash = sha256(pdfFile)
                val expectedHash = item.optString("sha256")
                if (expectedHash.isNotBlank() && !actualHash.equals(expectedHash, true)) {
                    failed++
                    continue
                }

                val sources = item.optJSONArray("source_pages")
                val firstSource = if (sources != null && sources.length() > 0) {
                    sources.getJSONObject(0)
                } else JSONObject()
                val pageTitle = firstSource.optString("source_page_title")
                var title = item.optString("title").trim()
                if (title.length < 5 || title.equals("دانلود", true) || title.equals("download", true)) {
                    title = pageTitle.ifBlank { fileName.substringBeforeLast(".pdf") }
                }
                if (title.isBlank()) title = fileName.substringBeforeLast(".pdf")
                val sourceUrl = item.optString("source_url")
                val existing = database.documentDao().findBySourceUrl(sourceUrl)
                val sameTitle = database.documentDao().findByTitle(title)
                if (sameTitle != null && sameTitle.sourceUrl != sourceUrl) title += " — $fileName"

                val docId = if (existing != null) {
                    existing.id
                } else {
                    database.documentDao().insert(
                        DocumentEntity(
                            title = title,
                            category = item.optString("category", "ضوابط، نشریات و استانداردهای فنی"),
                            issuer = "منبع فنی: transportsafety.ir؛ مرجع انتشار طبق شناسنامه PDF",
                            documentNumber = "",
                            status = DocumentStatus.SOURCE_APPROVED,
                            sourceName = "وبگاه transportsafety.ir؛ منبع مورد تأیید مالک پروژه",
                            sourceUrl = sourceUrl,
                            bodyText = "",
                            versionLabel = "نسخه موجود در وبگاه منبع؛ SHA-256: " + actualHash.take(12),
                            localFileName = fileName
                        )
                    )
                }

                // PDF text extraction is deferred; the verified local PDF remains available.
                database.documentDao().updateOfflineContent(docId, existing?.bodyText.orEmpty(), fileName)
                val topics = item.optJSONArray("topic_ids")
                if (topics != null) {
                    val ids = (0 until topics.length()).map { topics.getString(it) }
                    database.legalTopicDao().addDocumentTopics(
                        ids.distinct().map { DocumentTopicCrossRef(docId, it) }
                    )
                }
                imported++
            } catch (_: Exception) {
                failed++
            }
        }
        return ImportSummary(imported, failed, "از ${files.length()} فایل PDF، $imported فایل وارد شد و $failed فایل ناموفق بود.")
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}

data class ImportSummary(val imported: Int, val failed: Int, val message: String)
