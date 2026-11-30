package ir.fattahrah.app.sync

import android.content.Context
import androidx.room.withTransaction
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import ir.fattahrah.app.BuildConfig
import ir.fattahrah.app.data.DocumentEntity
import ir.fattahrah.app.data.DocumentStatus
import ir.fattahrah.app.data.DocumentVersionEntity
import ir.fattahrah.app.data.FattahRahDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant

class PublicCatalogSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    private val database = FattahRahDatabase.getInstance(appContext)

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val baseUrl = BuildConfig.API_BASE_URL.trim().trimEnd('/')
        if (!baseUrl.startsWith("https://")) return@withContext Result.failure()

        try {
            var offset = 0
            val pageSize = 100
            while (true) {
                val page = getJson("$baseUrl/api/v1/documents?limit=$pageSize&offset=$offset")
                val items = page.optJSONArray("items") ?: break
                if (items.length() == 0) break

                for (index in 0 until items.length()) {
                    syncDocument(baseUrl, items.getJSONObject(index))
                }

                if (items.length() < pageSize) break
                offset += pageSize
            }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    private suspend fun syncDocument(baseUrl: String, summary: JSONObject) {
        val remoteId = summary.getLong("id")
        val detail = getJson("$baseUrl/api/v1/documents/$remoteId")
        val currentRemoteVersionId = detail.optLong("current_version_id").takeIf { it > 0 }

        val localDocument = database.documentDao().findByRemoteId(remoteId)
        val document = DocumentEntity(
            id = localDocument?.id ?: 0,
            remoteId = remoteId,
            title = detail.optString("title"),
            category = detail.optString("category"),
            issuer = detail.optString("issuer"),
            documentNumber = detail.optString("document_number"),
            approvalDate = detail.optString("approval_date"),
            publicationDate = detail.optString("publication_date"),
            effectiveDate = detail.optString("effective_date"),
            status = localStatus(detail.optString("status")),
            sourceName = detail.optString("source_name"),
            sourceUrl = detail.optString("source_url"),
            bodyText = detail.optString("body_text"),
            versionLabel = detail.optInt("version_number").takeIf { it > 0 }?.let { "نسخه $it" } ?: "",
            updatedAt = parseTime(detail.optString("updated_at"))
        )

        val versionSummaries = getJson("$baseUrl/api/v1/documents/$remoteId/versions")
            .optJSONArray("items") ?: return
        val downloadedVersions = ArrayList<Pair<JSONObject, JSONObject>>(versionSummaries.length())
        for (index in 0 until versionSummaries.length()) {
            val versionSummary = versionSummaries.getJSONObject(index)
            val remoteVersionId = versionSummary.getLong("id")
            val versionDetail = getJson("$baseUrl/api/v1/documents/$remoteId/versions/$remoteVersionId")
            downloadedVersions.add(versionSummary to versionDetail)
        }

        database.withTransaction {
            val documentId = database.documentDao().insert(document)
            for ((versionSummary, versionDetail) in downloadedVersions) {
                val remoteVersionId = versionSummary.getLong("id")
                val existing = database.documentVersionDao().findByRemoteId(remoteVersionId)
                database.documentVersionDao().insert(
                    DocumentVersionEntity(
                        id = existing?.id ?: 0,
                        documentId = documentId,
                        versionLabel = "نسخه " + versionSummary.optInt("version_number"),
                        status = versionSummary.optString("review_status"),
                        bodyText = versionDetail.optString("body_text"),
                        sourceName = versionDetail.optString("source_name"),
                        sourceUrl = versionDetail.optString("source_url"),
                        effectiveFrom = versionDetail.optString("effective_from"),
                        recordedAt = parseTime(versionDetail.optString("published_at")),
                        changeSummary = versionDetail.optString("change_summary"),
                        isCurrent = remoteVersionId == currentRemoteVersionId,
                        remoteVersionId = remoteVersionId
                    )
                )
            }
        }
    }

    private fun getJson(address: String): JSONObject {
        val connection = URL(address).openConnection() as HttpURLConnection
        connection.requestMethod = "GET"
        connection.connectTimeout = 12_000
        connection.readTimeout = 30_000
        connection.setRequestProperty("Accept", "application/json")
        try {
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) throw IOException("Catalog API returned HTTP $code")
            return JSONObject(body)
        } finally {
            connection.disconnect()
        }
    }

    private fun localStatus(value: String): String = when (value.uppercase()) {
        "VERIFIED" -> DocumentStatus.VERIFIED
        "AMENDED" -> DocumentStatus.AMENDED
        "REPEALED" -> DocumentStatus.REPEALED
        else -> DocumentStatus.UNVERIFIED
    }

    private fun parseTime(value: String): Long = try {
        Instant.parse(value).toEpochMilli()
    } catch (_: Exception) {
        System.currentTimeMillis()
    }
}
