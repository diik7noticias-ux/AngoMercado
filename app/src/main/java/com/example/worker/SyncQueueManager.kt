package com.example.worker

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit

class SyncQueueManager(private val context: Context) {
    val workManager: WorkManager = WorkManager.getInstance(context)

    fun schedulePostUpload(postId: String) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val uploadRequest = OneTimeWorkRequestBuilder<UploadPostWorker>()
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
            .setInputData(workDataOf("POST_ID" to postId))
            .addTag("upload_post_$postId")
            .build()

        workManager.enqueue(uploadRequest)
    }

    fun scheduleWalletSync(txId: String, recipientAccount: String, amountDt: Long, note: String) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val syncRequest = OneTimeWorkRequestBuilder<SyncWalletWorker>()
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
            .setInputData(
                workDataOf(
                    "TX_ID" to txId,
                    "RECIPIENT" to recipientAccount,
                    "AMOUNT" to amountDt,
                    "NOTE" to note,
                ),
            )
            .addTag("sync_wallet_$txId")
            .build()

        workManager.enqueueUniqueWork(
            "sync_wallet_$txId",
            androidx.work.ExistingWorkPolicy.KEEP,
            syncRequest,
        )
    }

    fun schedulePublicationLifecycleSweep() {
        val request = androidx.work.PeriodicWorkRequestBuilder<PublicationLifecycleWorker>(
            1,
            TimeUnit.HOURS,
        )
            .addTag("publication_lifecycle_sweep")
            .build()

        workManager.enqueueUniquePeriodicWork(
            "konexao_publication_lifecycle_sweep",
            androidx.work.ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }
}
