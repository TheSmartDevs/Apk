package com.example.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class ReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return runCatching {
            SmartNotificationEngine.runEvaluationAndPost(applicationContext)
            Result.success()
        }.getOrElse {
            Result.retry()
        }
    }
}
