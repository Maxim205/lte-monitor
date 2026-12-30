package com.example.ltemonitor.notifications

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object LteMonitorScheduler {
    fun start(context: Context) {
        val constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        val firstCheck = OneTimeWorkRequestBuilder<LteMonitorWorker>()
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            "lte-monitor-first-check", ExistingWorkPolicy.KEEP, firstCheck
        )
        val periodic = PeriodicWorkRequestBuilder<LteMonitorWorker>(15, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "lte-monitor-background-check", ExistingPeriodicWorkPolicy.UPDATE, periodic
        )
    }
}
