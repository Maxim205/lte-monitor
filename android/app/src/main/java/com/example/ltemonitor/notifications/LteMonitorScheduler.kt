package com.example.ltemonitor.notifications

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object LteMonitorScheduler {
    fun start(context: Context) {
        val request = PeriodicWorkRequestBuilder<LteMonitorWorker>(15, TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "lte-monitor-background-check",
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }
}
