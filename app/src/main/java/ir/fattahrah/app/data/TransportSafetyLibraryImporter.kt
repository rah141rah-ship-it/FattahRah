package ir.fattahrah.app.data

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.zip.ZipInputStream

/**
 * Copies the bundled transportsafety.ir PDFs to private storage and registers
 * their metadata. PDF text parsing is intentionally deferred so first launch
 * does not consume excessive memory on large devices or large documents.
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
        val bundledManifest = context.assets.open(ASSET_MANIFEST).bufferedReader(Charsets.UTF_8).use { it.readText() }
        val mustExtract = !manifestFile.exists() ||
            runCatching { manifestFile.readText(Charsets.UTF_8) != bundledManifest }.getOrDefault(true)

        if (mustExtract) {
            val asset = context.assets.open(ASSET_ZIP)
            root.deleteRecursively()
            check(root.mkdirs() || root.isDirectory) { "فضای ذخیره‌سازی در دسترس نیست" }
            ZipInputStream(asset).use { zip ->
                val rootPath = root.canonicalPath
                var entry = zip.nextEntry
                while (entry != null) {
                    // ZIPs created by different tools may include the root directory
                    // entry with or without a trailing slash. It is not a file to extract.
                    val archiveName = entry.name.replace('\\\\', '/')
                    require(!archiveName.startsWith("/") && !archiveName.split('/').contains("..")) {
                        "Invalid library archive path"
                    }
                    val relativeName = when {
                        archiveName == "transport_safety_library" ||
                            archiveName == "transport_safety_library/" -> ""
                        archiveName.startsWith("transport_safety_library/") ->
                            archiveName.removePrefix("transport_safety_library/")
                        else -> archiveName
                    }
                    if (relativeName.isNotBlank() && relativeName != ".") {
                        val out = File(root, relativeName).canonicalFile
                        require(out.path.startsWith(rootPath + File.separator)) {
                            "Invalid library archive path"
                        }
                        if (entry.isDirectory) {
                            out.mkdirs()
                        } else {
                            out.parentFile?.mkdirs()
                            FileOutputStream(out).use { output -> zip.copyTo(output) }
                        }
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }
        }

        check(manifestFile.exists()) { "فهرست بسته PDF پیدا نشد" }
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
                val hasPdfHeader = pdfFile.exists() && pdfFile.inputStream().use { input ->
                    val header = ByteArray(5)
                    input.read(header) == 5 && header.contentEquals("%PDF-".toByteArray())
                }
                if (!hasPdfHeader) {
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

                // Keep startup import lightweight: searchable text extraction is deferred.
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
        return ImportSummary(imported, failed, "تعداد فایل‌های کتابخانه: ${files.length()}")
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
