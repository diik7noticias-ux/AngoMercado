package com.example.worker

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.RemoteInput
import com.example.data.AppContainer
import com.example.i18n.AppI18n
import com.example.util.LocalNotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Recebe respostas rápidas enviadas diretamente da notificação (RemoteInput),
 * grava localmente no Room e envia ao Supabase em background.
 */
class MessageReplyReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != LocalNotificationHelper.ACTION_REPLY_MESSAGE) return

        val replyText = RemoteInput.getResultsFromIntent(intent)
            ?.getCharSequence(LocalNotificationHelper.KEY_REPLY_TEXT)
            ?.toString()
            ?.trim()
            .orEmpty()
        val conversationId = intent.getStringExtra(LocalNotificationHelper.EXTRA_CONVERSATION_ID)
            ?.trim()
            .orEmpty()
        val senderName = intent.getStringExtra(LocalNotificationHelper.EXTRA_SENDER_NAME)
            ?.trim()
            .orEmpty()
            .ifBlank { AppI18n.get("Contacto Konexão") }

        if (replyText.isBlank() || conversationId.isBlank()) return

        val pendingResult = goAsync()
        val app = context.applicationContext as? Application
        if (app == null) {
            pendingResult.finish()
            return
        }

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            var sentOk = false
            try {
                val container = AppContainer.getInstance(app)
                val profile = container.productRepository.getSellerProfile()
                val conversation = container.database.chatDao().getConversationById(conversationId)
                if (profile != null && conversation != null) {
                    container.socialChatRepository.sendTextMessage(
                        conversation = conversation,
                        rawText = replyText,
                        senderId = profile.deviceId.ifBlank { container.installationActorId },
                        senderName = profile.name.ifBlank { AppI18n.get("Eu") },
                    )
                    container.database.chatDao().markConversationRead(conversationId)
                    sentOk = true
                }
            } catch (_: Throwable) {
                sentOk = false
            } finally {
                LocalNotificationHelper.updateNotificationAfterReply(
                    context = app,
                    conversationId = conversationId,
                    senderName = senderName,
                    replyText = replyText,
                    success = sentOk,
                )
                pendingResult.finish()
            }
        }
    }
}
