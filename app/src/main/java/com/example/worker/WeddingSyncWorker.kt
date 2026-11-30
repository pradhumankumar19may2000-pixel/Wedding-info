package com.example.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.core.AppContainer
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class WeddingSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = AppContainer.getInstance(applicationContext)
        val prefs = container.prefsStore.preferencesFlow.first()
        if (!prefs.autoRefreshEnabled) return Result.success()

        val location = prefs.savedLocation ?: return Result.success()
        val syncResult = container.discoveryRepository.discoverAndSync(
            location = location,
            radiusKm = prefs.radiusKm.km
        )

        return if (syncResult.isSuccess) Result.success() else Result.retry()
    }

    companion object {
        private const val WORK_NAME = "periodic_public_wedding_discovery"

        fun scheduleOrCancel(context: Context, enabled: Boolean) {
            val wm = WorkManager.getInstance(context)
            if (!enabled) {
                wm.cancelUniqueWork(WORK_NAME)
                return
            }

            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = PeriodicWorkRequestBuilder<WeddingSyncWorker>(12, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()

            wm.enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
