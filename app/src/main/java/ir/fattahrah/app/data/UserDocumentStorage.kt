package ir.fattahrah.app.data

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * Stores owner-added files outside the app sandbox.
 * The selected SAF directory and its manifest survive app uninstall; after reinstall,
 * the owner reselects that directory and the manifest rebuilds Room metadata.
 */
object UserDocumentStorage {
    private const val PREFS = "fattahrah_user_document_storage"
    private const val TREE_URI = "tree_uri"
    private const val MANIFEST = "fattahrah_manifest.json"

    fun savedTreeUri(context: Context): Uri? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(TREE_URI, null)?.let(Uri::parse)

    fun rememberTree(context: Context, uri: Uri) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(TREE_URI, uri.toString()).apply()
    }

    fun root(context: Context, uri: Uri): DocumentFile? =
        DocumentFile.fromTreeUri(context, uri)?.takeIf { it.exists() && it.isDirectory }

    fun copyIntoRoot(
        context: Context,
        root: DocumentFile,
        source: Uri,
        displayName: String,
        mimeType: String
    ): DocumentFile {
        val safeName = UUID.randomUUID().toString() + extensionOf(displayName)
        val target = root.createFile(mimeType.ifBlank { "application/octet-stream" }, safeName)
            ?: throw IllegalStateException("ساخت فایل در پوشه انتخاب‌شده ممکن نشد.")
        try {
            context.contentResolver.openInputStream(source)?.use { input ->
                context.contentResolver.openOutputStream(target.uri, "w")?.use { output ->
                    input.copyTo(output)
                } ?: throw IllegalStateException("امکان نوشتن در پوشه انتخاب‌شده وجود ندارد.")
            } ?: throw IllegalStateException("امکان خواندن فایل انتخاب‌شده وجود ندارد.")
        } catch (e: Exception) {
            target.delete()
            throw e
        }
        return target
    }

    suspend fun restoreAndMigrate(context: Context, treeUri: Uri, dao: UserDocumentDao) {
        val root = root(context, treeUri)
            ?: throw IllegalStateException("پوشه انتخاب‌شده در دسترس نیست.")
        importManifest(context, root, dao)

        // Move documents from older app-private storage into the shared folder.
        dao.getAll().forEach { document ->
            if (!document.filePath.startsWith("content://")) {
                val oldFile = File(context.filesDir, document.filePath)
                if (oldFile.exists()) {
                    val shared = copyIntoRoot(
                        context, root, Uri.fromFile(oldFile),
                        document.originalFileName, document.mimeType
                    )
                    dao.update(document.copy(filePath = shared.uri.toString()))
                }
            }
        }
        writeManifest(context, root, dao.getAll())
    }

    suspend fun addToManifest(context: Context, treeUri: Uri, dao: UserDocumentDao) {
        val root = root(context, treeUri)
            ?: throw IllegalStateException("پوشه ذخیره‌سازی در دسترس نیست.")
        writeManifest(context, root, dao.getAll())
    }

    private suspend fun importManifest(context: Context, root: DocumentFile, dao: UserDocumentDao) {
        val manifest = root.findFile(MANIFEST) ?: return
        val content = context.contentResolver.openInputStream(manifest.uri)?.bufferedReader()?.use { it.readText() }
            ?: return
        val docs = JSONObject(content).optJSONArray("documents") ?: JSONArray()
        for (i in 0 until docs.length()) {
            val item = docs.optJSONObject(i) ?: continue
            val storedName = item.optString("storedName")
            if (storedName.isBlank()) continue
            val file = root.findFile(storedName) ?: continue
            if (!file.exists()) continue
            val uriString = file.uri.toString()
            if (dao.findByFilePath(uriString) != null) continue
            dao.insert(
                UserDocumentEntity(
                    title = item.optString("title", file.name ?: storedName),
                    category = item.optString("category", "اسناد بازیابی‌شده"),
                    description = item.optString("description", ""),
                    originalFileName = item.optString("originalFileName", file.name ?: storedName),
                    mimeType = item.optString("mimeType", file.type ?: "application/octet-stream"),
                    filePath = uriString,
                    createdAt = item.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }
    }

    private suspend fun writeManifest(context: Context, root: DocumentFile, documents: List<UserDocumentEntity>) {
        val array = JSONArray()
        documents.forEach { document ->
            if (!document.filePath.startsWith("content://")) return@forEach
            val file = DocumentFile.fromSingleUri(context, Uri.parse(document.filePath))
                ?.takeIf { it.exists() } ?: return@forEach
            array.put(
                JSONObject()
                    .put("title", document.title)
                    .put("category", document.category)
                    .put("description", document.description)
                    .put("originalFileName", document.originalFileName)
                    .put("mimeType", document.mimeType)
                    .put("createdAt", document.createdAt)
                    .put("storedName", file.name ?: return@forEach)
            )
        }
        val payload = JSONObject()
            .put("formatVersion", 1)
            .put("application", "FattahRah")
            .put("documents", array)
            .toString(2)

        val manifest = root.findFile(MANIFEST)
            ?: root.createFile("application/json", MANIFEST)
            ?: throw IllegalStateException("ساخت فهرست پشتیبان اسناد ممکن نشد.")
        context.contentResolver.openOutputStream(manifest.uri, "wt")?.use {
            it.write(payload.toByteArray(Charsets.UTF_8))
        } ?: throw IllegalStateException("به‌روزرسانی فهرست پشتیبان ممکن نشد.")
    }

    fun deleteStoredFile(context: Context, filePath: String): Boolean {
        return if (filePath.startsWith("content://")) {
            DocumentFile.fromSingleUri(context, Uri.parse(filePath))?.delete() ?: false
        } else {
            File(context.filesDir, filePath).delete()
        }
    }

    private fun extensionOf(name: String): String {
        val dot = name.lastIndexOf('.')
        return if (dot > 0 && dot < name.length - 1) name.substring(dot) else ""
    }
}
