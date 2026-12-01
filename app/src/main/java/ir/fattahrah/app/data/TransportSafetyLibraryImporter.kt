package ir.fattahrah.app.data

import android.content.Context
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.zip.ZipInputStream

/**
 * Imports the bundled transportsafety.ir PDF library into app-private storage,
 * extracts searchable text, and links every document to its taxonomy topics.
 */
object TransportSafetyLibraryImporter {
    private const val ASSET_ZIP = "transport_safety_library.zip"
    private const val ASSET_MANIFEST = "transport_safety_library_manifest.json"
    private const val ROOT = "transport_safety_library"
    private const val MAX_TEXT_CHARS = 750_000

    suspend fun importIfNeeded(context: Context, database: FattahRahDatabase): ImportSummary {
        val root = File(context.filesDir, ROOT)
        val manifestFile = File(root, "manifest.json")
        val bundledManifest = runCatching {
            context.assets.open(ASSET_MANIFEST).bufferedReader(Charsets.UTF_8).use { it.readText() }
        }.getOrNull()
        val mustExtract = !manifestFile.exists() ||
            (bundledManifest != null && runCatching { manifestFile.readText(Charsets.UTF_8) != bundledManifest }.getOrDefault(true))
        if (mustExtract) {
            val asset = runCatching { context.assets.open(ASSET_ZIP) }.getOrNull()
                ?: return ImportSummary(0, 0, "بسته کتابخانه آفلاین در این نسخه موجود نیست.")
            root.deleteRecursively()
            root.mkdirs()
            ZipInputStream(asset).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    val relativeName = entry.name.removePrefix("transport_safety_library/")
                    val out = File(root, relativeName).canonicalFile
                    require(out.path.startsWith(root.canonicalPath + File.separator) || out == root) {
                        "Invalid library archive path"
                    }
                    if (entry.isDirectory) out.mkdirs() else {
                        out.parentFile?.mkdirs()
                        FileOutputStream(out).use { output -> zip.copyTo(output) }
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }
        }
        if (!manifestFile.exists()) return ImportSummary(0, 0, "فهرست بسته PDF پیدا نشد.")

        PDFBoxResourceLoader.init(context)
        val manifest = JSONObject(manifestFile.readText(Charsets.UTF_8))
        val files = manifest.optJSONArray("files") ?: return ImportSummary(0, 0, "فهرست PDF خالی است.")
        var imported = 0
        var failed = 0

        for (index in 0 until files.length()) {
            try {
                val item = files.getJSONObject(index)
                val fileName = item.getString("file")
                require(fileName == File(fileName).name && fileName.endsWith(".pdf", true))
                val pdfFile = File(root, fileName)
                if (!pdfFile.exists() || !pdfFile.readBytes().take(5).toByteArray().contentEquals("%PDF-".toByteArray())) {
                    failed++
                    continue
                }
                val expectedHash = item.optString("sha256")
                val actualHash = sha256(pdfFile)
                if (expectedHash.isNotBlank() && !actualHash.equals(expectedHash, true)) {
                    failed++
                    continue
                }

                val sources = item.optJSONArray("source_pages")
                val firstSource = if (sources != null && sources.length() > 0) sources.getJSONObject(0) else JSONObject()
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
                val docId = if (existing != null) existing.id else {
                    val inserted = database.documentDao().insert(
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
                    inserted
                }

                val bodyText = if (existing?.versionLabel?.contains(actualHash.take(12)) == true &&
                    existing.localFileName == fileName && existing.bodyText.isNotBlank()) {
                    existing.bodyText
                } else {
                    extractText(pdfFile)
                }
                database.documentDao().updateOfflineContent(docId, bodyText, fileName)
                val topics = item.optJSONArray("topic_ids")
                if (topics != null) {
                    val ids = (0 until topics.length()).map { topics.getString(it) }
                    database.legalTopicDao().addDocumentTopics(ids.distinct().map { DocumentTopicCrossRef(docId, it) })
                }
                imported++
            } catch (_: Exception) {
                failed++
            }
        }
        return ImportSummary(imported, failed, "تعداد فایل‌های کتابخانه: ${files.length()}")
    }

    private fun extractText(file: File): String {
        return try {
            PDDocument.load(file).use { document ->
                val text = PDFTextStripper().getText(document)
                if (text.length > MAX_TEXT_CHARS) text.take(MAX_TEXT_CHARS) else text
            }
        } catch (_: Exception) {
            ""
        }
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
