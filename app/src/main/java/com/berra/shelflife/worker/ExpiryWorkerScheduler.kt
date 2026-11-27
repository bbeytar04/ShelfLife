
package com.berra.shelflife.worker

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object ExpiryWorkerScheduler {

    fun schedule(context: Context) {

        val workRequest =
            PeriodicWorkRequestBuilder<ExpiryCheckWorker>(
                1,
                TimeUnit.DAYS
            ).build()

        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(
                "expiry_check_work",
                ExistingPeriodicWorkPolicy.KEEP,
                workRequest
            )
    }
}
