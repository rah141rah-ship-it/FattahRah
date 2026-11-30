package ir.fattahrah.app.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import ir.fattahrah.app.BuildConfig
import java.util.concurrent.TimeUnit

object FattahRahSyncScheduler {
    private const val PERIODIC_WORK = "fattahrah-public-catalog-periodic"
    private const val INITIAL_WORK = "fattahrah-public-catalog-initial"

    fun schedule(context: Context) {
        val baseUrl = BuildConfig.API_BASE_URL.trim()
        if (!baseUrl.startsWith("https://")) return

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val initial = OneTimeWorkRequestBuilder<PublicCatalogSyncWorker>()
            .setConstraints(constraints)
            .setBackoffCriteria(
                androidx.work.BackoffPolicy.EXPONENTIAL,
                30,
                TimeUnit.SECONDS
            )
            .build()

        val periodic = PeriodicWorkRequestBuilder<PublicCatalogSyncWorker>(12, TimeUnit.HOURS)
            .setConstraints(constraints)
            .setBackoffCriteria(
                androidx.work.BackoffPolicy.EXPONENTIAL,
                1,
                TimeUnit.HOURS
            )
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            INITIAL_WORK,
            ExistingWorkPolicy.KEEP,
            initial
        )
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIODIC_WORK,
            ExistingPeriodicWorkPolicy.UPDATE,
            periodic
        )
    }
}
