package com.mryk814.androidkit.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.ListenableWorker
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.Operation
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

/**
 * Outbox 送出 Worker を WorkManager へ共通設定で登録するヘルパー。
 * 既定では `NetworkType.CONNECTED`、`ExistingWorkPolicy.APPEND_OR_REPLACE`、指数バックオフを使用する。
 */
object OutboxWorkScheduler {
    fun <W : ListenableWorker> buildRequest(
        workerClass: Class<W>,
        backoffInitialMillis: Long = OutboxPolicy.BACKOFF_INITIAL_MILLIS,
        initialDelayMillis: Long = 0L,
        inputData: Data = Data.EMPTY,
        tags: Set<String> = emptySet(),
    ): OneTimeWorkRequest {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val builder = OneTimeWorkRequest.Builder(workerClass)
            .setConstraints(constraints)
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                backoffInitialMillis,
                TimeUnit.MILLISECONDS,
            )

        if (initialDelayMillis > 0L) {
            builder.setInitialDelay(initialDelayMillis, TimeUnit.MILLISECONDS)
        }
        if (inputData != Data.EMPTY) {
            builder.setInputData(inputData)
        }
        for (tag in tags) {
            builder.addTag(tag)
        }
        return builder.build()
    }

    inline fun <reified W : ListenableWorker> buildRequest(
        backoffInitialMillis: Long = OutboxPolicy.BACKOFF_INITIAL_MILLIS,
        initialDelayMillis: Long = 0L,
        inputData: Data = Data.EMPTY,
        tags: Set<String> = emptySet(),
    ): OneTimeWorkRequest = buildRequest(
        workerClass = W::class.java,
        backoffInitialMillis = backoffInitialMillis,
        initialDelayMillis = initialDelayMillis,
        inputData = inputData,
        tags = tags,
    )

    fun <W : ListenableWorker> enqueue(
        context: Context,
        uniqueWorkName: String,
        workerClass: Class<W>,
        backoffInitialMillis: Long = OutboxPolicy.BACKOFF_INITIAL_MILLIS,
        initialDelayMillis: Long = 0L,
        existingWorkPolicy: ExistingWorkPolicy = ExistingWorkPolicy.APPEND_OR_REPLACE,
        inputData: Data = Data.EMPTY,
        tags: Set<String> = emptySet(),
    ): Operation {
        val request = buildRequest(
            workerClass = workerClass,
            backoffInitialMillis = backoffInitialMillis,
            initialDelayMillis = initialDelayMillis,
            inputData = inputData,
            tags = tags,
        )
        return WorkManager.getInstance(context).enqueueUniqueWork(
            uniqueWorkName,
            existingWorkPolicy,
            request,
        )
    }

    inline fun <reified W : ListenableWorker> enqueue(
        context: Context,
        uniqueWorkName: String,
        backoffInitialMillis: Long = OutboxPolicy.BACKOFF_INITIAL_MILLIS,
        initialDelayMillis: Long = 0L,
        existingWorkPolicy: ExistingWorkPolicy = ExistingWorkPolicy.APPEND_OR_REPLACE,
        inputData: Data = Data.EMPTY,
        tags: Set<String> = emptySet(),
    ): Operation = enqueue(
        context = context,
        uniqueWorkName = uniqueWorkName,
        workerClass = W::class.java,
        backoffInitialMillis = backoffInitialMillis,
        initialDelayMillis = initialDelayMillis,
        existingWorkPolicy = existingWorkPolicy,
        inputData = inputData,
        tags = tags,
    )
}
