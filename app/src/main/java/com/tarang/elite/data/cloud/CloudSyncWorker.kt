package com.tarang.elite.data.cloud

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.tarang.elite.TarangApp
import java.util.concurrent.TimeUnit

/** Automatic backup. Only uploads when something changed, and only on a network connection. */
class CloudSyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? TarangApp ?: return Result.success()
        if (app.container.cloudSession.account.value == null) return Result.success()
        return when (val r = app.container.cloudBackup.backup()) {
            is CloudResult.Ok -> Result.success()
            is CloudResult.Fail -> if (r.message == CloudBackup.CLOUD_HAS_DATA) Result.success() else Result.retry()
        }
    }

    companion object {
        private val constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

        /** Every 6 hours in the background. */
        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<CloudSyncWorker>(6, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork("cloud_backup", ExistingPeriodicWorkPolicy.KEEP, request)
        }

        /** Soon after the app goes to the background, so the day's logging is safe within minutes. */
        fun soon(context: Context) {
            val request = OneTimeWorkRequestBuilder<CloudSyncWorker>()
                .setConstraints(constraints)
                .setInitialDelay(2, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork("cloud_backup_soon", ExistingWorkPolicy.REPLACE, request)
        }
    }
}
