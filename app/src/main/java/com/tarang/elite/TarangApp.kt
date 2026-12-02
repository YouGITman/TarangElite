package com.tarang.elite

import android.app.Application
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.tarang.elite.data.health.HealthSyncWorker
import com.tarang.elite.di.AppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class TarangApp : Application() {

    lateinit var container: AppContainer
        private set

    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        appScope.launch { container.programme.ensureSeeded() }
        appScope.launch { container.nutrition.ensureSupplementsSeeded() }
        com.tarang.elite.data.reminders.ReminderNotifications.ensureChannels(this)
        appScope.launch { container.reminders.rescheduleAll() }

        val request = PeriodicWorkRequestBuilder<HealthSyncWorker>(6, TimeUnit.HOURS).build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "health_sync",
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
        com.tarang.elite.data.cloud.CloudSyncWorker.schedule(this)
    }
}
