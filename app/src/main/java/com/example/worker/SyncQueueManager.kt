package com.example.worker

import android.content.Context
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit

class SyncQueueManager(private val context: Context) {
    val workManager: WorkManager? = runCatching {
        WorkManager.getInstance(context.applicationContext)
    }.onFailure { err ->
        Log.w("SyncQueueManager", "WorkManager indisponível no arranque: ${err.message}")
    }.getOrNull()

    fun schedulePostUpload(postId: String) {
        val wm = workManager ?: return
        runCatching {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val uploadRequest = OneTimeWorkRequestBuilder<UploadPostWorker>()
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
                .setInputData(workDataOf("POST_ID" to postId))
                .addTag("upload_post_$postId")
                .build()

            wm.enqueue(uploadRequest)
        }.onFailure { err ->
            Log.w("SyncQueueManager", "Falha ao agendar upload de post: ${err.message}")
        }
    }

    fun scheduleWalletSync(txId: String, recipientAccount: String, amountDt: Long, note: String) {
        val wm = workManager ?: return
        runCatching {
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

            wm.enqueueUniqueWork(
                "sync_wallet_$txId",
                androidx.work.ExistingWorkPolicy.KEEP,
                syncRequest,
            )
        }.onFailure { err ->
            Log.w("SyncQueueManager", "Falha ao agendar sync de carteira: ${err.message}")
        }
    }

    fun schedulePublicationLifecycleSweep() {
        val wm = workManager ?: return
        runCatching {
            val request = androidx.work.PeriodicWorkRequestBuilder<PublicationLifecycleWorker>(
                1,
                TimeUnit.HOURS,
            )
                .addTag("publication_lifecycle_sweep")
                .build()

            wm.enqueueUniquePeriodicWork(
                "konexao_publication_lifecycle_sweep",
                androidx.work.ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }.onFailure { err ->
            Log.w("SyncQueueManager", "Falha ao agendar limpeza periódica: ${err.message}")
        }
    }

    fun scheduleNotificationSync() {
        val wm = workManager ?: return
        runCatching {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = androidx.work.PeriodicWorkRequestBuilder<NotificationSyncWorker>(
                15,
                TimeUnit.MINUTES,
            )
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
                .addTag("konexao_notification_sync")
                .build()

            wm.enqueueUniquePeriodicWork(
                "konexao_notification_sync",
                androidx.work.ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }.onFailure { err ->
            Log.w("SyncQueueManager", "Falha ao agendar sincronização de notificações: ${err.message}")
        }
    }
}
