package com.example.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Shader
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.Person
import androidx.core.app.RemoteInput
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AppNotificationEntity
import com.example.data.PaymentReceiptEntity
import com.example.data.ReceiptStatus
import com.example.data.SellerPlanType
import com.example.i18n.AppI18n
import com.example.worker.MessageReplyReceiver
import java.io.File

object LocalNotificationHelper {

    const val PAYMENT_CHANNEL_ID = "angomercado_payments"
    private const val PAYMENT_CHANNEL_NAME = "Estado de Pagamentos"
    private const val PAYMENT_CHANNEL_DESC = "Alertas imediatos quando um comprovativo é confirmado ou rejeitado."

    private const val CONNECTION_CHANNEL_ID = "angomercado_connections"
    private const val CONNECTION_CHANNEL_NAME = "Conexões e Pedidos"

    const val MESSAGES_CHANNEL_ID = "angomercado_messages"
    private const val MESSAGES_CHANNEL_NAME = "Mensagens Diretas"
    private const val MESSAGES_CHANNEL_DESC = "Notificações de novas mensagens com resposta rápida."

    private const val SOCIAL_UPDATES_CHANNEL_ID = "angomercado_updates"
    private const val SOCIAL_UPDATES_CHANNEL_NAME = "Publicações e Comentários"
    private const val SOCIAL_UPDATES_CHANNEL_DESC = "Alertas de publicações de conexões, comentários e pedidos."

    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    const val EXTRA_TARGET_PRODUCT_ID = "extra_target_product_id"
    const val EXTRA_OPEN_COMMENTS = "extra_open_comments"
    const val EXTRA_SUGGESTED_TITLE = "extra_suggested_title"

    const val ACTION_REPLY_MESSAGE = "com.example.action.REPLY_MESSAGE"
    const val KEY_REPLY_TEXT = "key_reply_text"
    const val EXTRA_CONVERSATION_ID = "extra_conversation_id"
    const val EXTRA_SENDER_NAME = "extra_sender_name"

    private const val BRAND_COLOR = 0xFF1C2574.toInt()
    private const val GROUP_MESSAGES = "konexao_group_messages"
    private const val GROUP_GENERAL = "konexao_group_general"
    private const val SUMMARY_MESSAGES_ID = 9001
    private const val SUMMARY_GENERAL_ID = 9002

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun ensureChannel(context: Context, updateExisting: Boolean = false) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            if (updateExisting || manager.getNotificationChannel(MESSAGES_CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    MESSAGES_CHANNEL_ID,
                    AppI18n.get(MESSAGES_CHANNEL_NAME),
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = AppI18n.get(MESSAGES_CHANNEL_DESC)
                    enableVibration(true)
                    enableLights(true)
                    lightColor = BRAND_COLOR
                }
                manager.createNotificationChannel(channel)
            }
            if (updateExisting || manager.getNotificationChannel(PAYMENT_CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    PAYMENT_CHANNEL_ID,
                    AppI18n.get(PAYMENT_CHANNEL_NAME),
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = AppI18n.get(PAYMENT_CHANNEL_DESC)
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
            if (updateExisting || manager.getNotificationChannel(CONNECTION_CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CONNECTION_CHANNEL_ID,
                    AppI18n.get(CONNECTION_CHANNEL_NAME),
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = AppI18n.get("Alertas quando um pedido de conexão é aceite ou recebido.")
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
            if (updateExisting || manager.getNotificationChannel(SOCIAL_UPDATES_CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    SOCIAL_UPDATES_CHANNEL_ID,
                    AppI18n.get(SOCIAL_UPDATES_CHANNEL_NAME),
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = AppI18n.get(SOCIAL_UPDATES_CHANNEL_DESC)
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    private fun buildLaunchIntent(
        context: Context,
        notificationId: String,
        targetProductId: String? = null,
        openComments: Boolean = false,
        suggestedTitle: String? = null,
    ): PendingIntent {
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_NOTIFICATION_ID, notificationId)
            if (!targetProductId.isNullOrBlank()) {
                putExtra(EXTRA_TARGET_PRODUCT_ID, targetProductId)
            }
            putExtra(EXTRA_OPEN_COMMENTS, openComments)
            if (!suggestedTitle.isNullOrBlank()) {
                putExtra(EXTRA_SUGGESTED_TITLE, suggestedTitle)
            }
        }
        return PendingIntent.getActivity(
            context,
            notificationId.hashCode(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun createCircularAvatarBitmap(file: File?, sizePx: Int = 128): Bitmap? {
        if (file == null || !file.exists()) return null
        return runCatching {
            val raw = BitmapFactory.decodeFile(file.absolutePath) ?: return null
            val side = minOf(raw.width, raw.height)
            val x = (raw.width - side) / 2
            val y = (raw.height - side) / 2
            val square = Bitmap.createBitmap(raw, x, y, side, side)
            val scaled = Bitmap.createScaledBitmap(square, sizePx, sizePx, true)
            val output = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(output)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            }
            val radius = sizePx / 2f
            canvas.drawCircle(radius, radius, radius, paint)
            if (square != raw) square.recycle()
            if (scaled != square) scaled.recycle()
            raw.recycle()
            output
        }.getOrNull()
    }

    fun chatNotificationId(conversationId: String): Int =
        ("chat_msg_$conversationId").hashCode()

    fun notifyIncomingMessage(
        context: Context,
        conversationId: String,
        senderName: String,
        messageText: String,
        timestampMs: Long = System.currentTimeMillis(),
        senderAvatarFile: File? = null,
        contextTitle: String = "",
        unreadCount: Int = 1,
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)

        val cleanSender = senderName.trim().let {
            if (it.isBlank() || it == "Contacto Konexão") AppI18n.get("Contacto Konexão") else it
        }
        val cleanPreview = ChatAttachmentCodec.friendlyPreviewText(messageText)
            .ifBlank { AppI18n.get("Nova mensagem") }
        val notifId = chatNotificationId(conversationId)

        val avatarBitmap = createCircularAvatarBitmap(senderAvatarFile)
        val senderPersonBuilder = Person.Builder().setName(cleanSender)
        if (avatarBitmap != null) {
            senderPersonBuilder.setIcon(IconCompat.createWithBitmap(avatarBitmap))
        }
        val senderPerson = senderPersonBuilder.build()

        val mePerson = Person.Builder().setName(AppI18n.get("Você")).build()
        val messagingStyle = NotificationCompat.MessagingStyle(mePerson)
            .setGroupConversation(false)
            .addMessage(cleanPreview, timestampMs, senderPerson)
        if (contextTitle.isNotBlank() && !contextTitle.equals("Konexão Direta", ignoreCase = true)) {
            messagingStyle.setConversationTitle("$cleanSender • ${AppI18n.translateDynamic(contextTitle)}")
        }

        val openPendingIntent = buildLaunchIntent(
            context = context,
            notificationId = "chat_open_$conversationId",
            targetProductId = "CONVERSATION:$conversationId",
            openComments = false,
        )

        val remoteInput = RemoteInput.Builder(KEY_REPLY_TEXT)
            .setLabel(AppI18n.get("Escrever resposta..."))
            .build()

        val replyIntent = Intent(context, MessageReplyReceiver::class.java).apply {
            action = ACTION_REPLY_MESSAGE
            putExtra(EXTRA_CONVERSATION_ID, conversationId)
            putExtra(EXTRA_SENDER_NAME, cleanSender)
        }
        val replyFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val replyPendingIntent = PendingIntent.getBroadcast(
            context,
            ("chat_reply_$conversationId").hashCode(),
            replyIntent,
            replyFlags,
        )

        val replyAction = NotificationCompat.Action.Builder(
            R.drawable.ic_notification_receipt,
            AppI18n.get("Responder"),
            replyPendingIntent,
        )
            .addRemoteInput(remoteInput)
            .setAllowGeneratedReplies(true)
            .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_REPLY)
            .build()

        val readAction = NotificationCompat.Action.Builder(
            R.drawable.ic_notification_receipt,
            AppI18n.get("Ler mensagem"),
            openPendingIntent,
        )
            .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_MARK_AS_READ)
            .build()

        val builder = NotificationCompat.Builder(context, MESSAGES_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_receipt)
            .setColor(BRAND_COLOR)
            .setStyle(messagingStyle)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setGroup(GROUP_MESSAGES)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setNumber(unreadCount.coerceAtLeast(1))
            .setContentIntent(openPendingIntent)
            .addAction(readAction)
            .addAction(replyAction)
        if (avatarBitmap != null) {
            builder.setLargeIcon(avatarBitmap)
        }

        val summaryNotification = NotificationCompat.Builder(context, MESSAGES_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_receipt)
            .setColor(BRAND_COLOR)
            .setContentTitle(AppI18n.get("Konexão • Mensagens"))
            .setContentText(AppI18n.get("Novas mensagens recebidas"))
            .setStyle(NotificationCompat.InboxStyle().setSummaryText(AppI18n.get("Mensagens")))
            .setGroup(GROUP_MESSAGES)
            .setGroupSummary(true)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(
                buildLaunchIntent(
                    context = context,
                    notificationId = "chat_summary",
                    targetProductId = "MENU:CONVERSAS",
                    openComments = false,
                ),
            )
            .build()

        try {
            val nm = NotificationManagerCompat.from(context)
            nm.notify(notifId, builder.build())
            nm.notify(SUMMARY_MESSAGES_ID, summaryNotification)
        } catch (_: SecurityException) {
            // Permission revoked concurrently
        }
    }

    fun updateNotificationAfterReply(
        context: Context,
        conversationId: String,
        senderName: String,
        replyText: String,
        success: Boolean,
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)

        val notifId = chatNotificationId(conversationId)
        val openPendingIntent = buildLaunchIntent(
            context = context,
            notificationId = "chat_open_$conversationId",
            targetProductId = "CONVERSATION:$conversationId",
            openComments = false,
        )

        val statusBody = if (success) {
            AppI18n.format("Resposta enviada para %s: %s", senderName, replyText)
        } else {
            AppI18n.format("Não foi possível enviar a resposta para %s. Toque para abrir a conversa.", senderName)
        }

        val notification = NotificationCompat.Builder(context, MESSAGES_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_receipt)
            .setColor(BRAND_COLOR)
            .setContentTitle(AppI18n.get(if (success) "Resposta enviada" else "Falha ao responder"))
            .setContentText(statusBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(statusBody))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setTimeoutAfter(if (success) 4000L else 12000L)
            .setContentIntent(openPendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notifId, notification)
        } catch (_: SecurityException) {
            // Permission revoked concurrently
        }
    }

    fun notifyReceiptStatusChanged(context: Context, receipt: PaymentReceiptEntity) {
        if (receipt.status != ReceiptStatus.APPROVED && receipt.status != ReceiptStatus.REJECTED) {
            return
        }
        if (!hasNotificationPermission(context)) {
            return
        }

        ensureChannel(context)

        val (title, body) = when (receipt.status) {
            ReceiptStatus.APPROVED -> {
                if (receipt.planType == SellerPlanType.WALLET_TOPUP) {
                    "✅ ${AppI18n.get("Carregamento Confirmado")}" to AppI18n.format(
                        "Foram confirmados %s na sua Carteira Konexão (Op. %s).",
                        FormatUtils.formatDt(receipt.amountKz),
                        receipt.transactionRef,
                    )
                } else {
                    val planLabel = AppI18n.get(
                        when (receipt.planType) {
                            SellerPlanType.MONTHLY -> "Plano Mensal (30 dias)"
                            SellerPlanType.DAILY -> "Plano Diário (24 horas)"
                            else -> "Plano Semanal (7 dias)"
                        },
                    )
                    "✅ ${AppI18n.get("Pagamento Confirmado")}" to AppI18n.format(
                        "O seu %s (Op. %s) foi confirmado e ativado!",
                        planLabel,
                        receipt.transactionRef,
                    )
                }
            }
            ReceiptStatus.REJECTED -> {
                val reason = receipt.rejectionReason.trim().ifBlank {
                    AppI18n.get("Não foi possível confirmar o valor transferido.")
                }.let { AppI18n.translateDynamic(it) }
                "❌ ${AppI18n.get("Comprovativo Rejeitado")}" to
                    "Op. ${receipt.transactionRef}: $reason"
            }
            else -> return
        }

        val pendingIntent = buildLaunchIntent(context, receipt.id)

        val notification = NotificationCompat.Builder(context, PAYMENT_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_receipt)
            .setColor(BRAND_COLOR)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(receipt.id.hashCode(), notification)
        } catch (_: SecurityException) {
            // Permission revoked concurrently
        }
    }

    fun notifyConnectionAccepted(
        context: Context,
        peerName: String,
        notificationId: String,
        isAgent: Boolean = false,
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)

        val title = "🤝 ${AppI18n.get("Conexão aceite!")}"
        val body = if (isAgent) {
            AppI18n.format("%s aceitou o teu pedido de conexão.", peerName)
        } else {
            AppI18n.format("%s aceitou o teu pedido de conexão. Já podes enviar mensagem!", peerName)
        }

        val pendingIntent = buildLaunchIntent(
            context = context,
            notificationId = notificationId,
            targetProductId = "MENU:CONNECTIONS",
            openComments = false,
        )

        val notification = NotificationCompat.Builder(context, CONNECTION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_receipt)
            .setColor(BRAND_COLOR)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setGroup(GROUP_GENERAL)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(pendingIntent)
            .build()

        val summary = NotificationCompat.Builder(context, SOCIAL_UPDATES_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_receipt)
            .setColor(BRAND_COLOR)
            .setContentTitle(AppI18n.get("Konexão • Notificações"))
            .setContentText(AppI18n.get("Novas atividades na sua conta"))
            .setStyle(NotificationCompat.InboxStyle().setSummaryText(AppI18n.get("Notificações")))
            .setGroup(GROUP_GENERAL)
            .setGroupSummary(true)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            val nm = NotificationManagerCompat.from(context)
            nm.notify(notificationId.hashCode(), notification)
            nm.notify(SUMMARY_GENERAL_ID, summary)
        } catch (_: SecurityException) {
            // Permission revoked concurrently
        }
    }

    fun notifyGeneralAlert(
        context: Context,
        notif: AppNotificationEntity,
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)

        val channelId = when (notif.category) {
            "CONNECTION_REQUEST", "CONNECTION_ACCEPTED" -> CONNECTION_CHANNEL_ID
            else -> SOCIAL_UPDATES_CHANNEL_ID
        }

        val pendingIntent = buildLaunchIntent(
            context = context,
            notificationId = notif.id,
            targetProductId = notif.targetProductId,
            openComments = notif.openComments,
            suggestedTitle = notif.suggestedTitle,
        )

        val translatedTitle = AppI18n.translateDynamic(notif.title)
        val translatedMsg = AppI18n.translateDynamic(notif.message)

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification_receipt)
            .setColor(BRAND_COLOR)
            .setContentTitle(translatedTitle)
            .setContentText(translatedMsg)
            .setStyle(NotificationCompat.BigTextStyle().bigText(translatedMsg))
            .setGroup(GROUP_GENERAL)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(pendingIntent)
            .build()

        val summary = NotificationCompat.Builder(context, SOCIAL_UPDATES_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_receipt)
            .setColor(BRAND_COLOR)
            .setContentTitle(AppI18n.get("Konexão • Notificações"))
            .setContentText(AppI18n.get("Novas atividades na sua conta"))
            .setStyle(NotificationCompat.InboxStyle().setSummaryText(AppI18n.get("Notificações")))
            .setGroup(GROUP_GENERAL)
            .setGroupSummary(true)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            val nm = NotificationManagerCompat.from(context)
            nm.notify(notif.id.hashCode(), notification)
            nm.notify(SUMMARY_GENERAL_ID, summary)
        } catch (_: SecurityException) {
            // Permission revoked concurrently
        }
    }
}
