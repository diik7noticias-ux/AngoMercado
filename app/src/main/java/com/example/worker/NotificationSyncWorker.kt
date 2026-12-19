package com.example.worker

import android.app.Application
import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.AppContainer

/**
 * Worker periódico em background (mínimo 15 min imposto pelo Android WorkManager)
 * para sincronizar novas mensagens, conexões e notificações mesmo com o app fechado.
 */
class NotificationSyncWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            val app = applicationContext as? Application ?: return Result.success()
            val container = AppContainer.getInstance(app)
            val profile = container.productRepository.getSellerProfile()
            if (profile == null) {
                return Result.success()
            }
            runCatching { container.socialChatRepository.syncConnectionsFromCloud() }
            runCatching {
                container.socialChatRepository.syncConversationsAndMessagesFromCloud(
                    activeConversationId = container.activeChatConversationId.value,
                )
            }
            runCatching { container.productRepository.syncNotificationsFromCloud() }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}
