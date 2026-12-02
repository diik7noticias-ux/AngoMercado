package com.example.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AppNotificationEntity
import com.example.data.PaymentReceiptEntity
import com.example.data.ReceiptStatus
import com.example.data.SellerPlanType

object LocalNotificationHelper {

    const val PAYMENT_CHANNEL_ID = "angomercado_payments"
    private const val PAYMENT_CHANNEL_NAME = "Estado de Pagamentos"
    private const val PAYMENT_CHANNEL_DESC = "Alertas imediatos quando um comprovativo é confirmado ou rejeitado."

    private const val CONNECTION_CHANNEL_ID = "angomercado_connections"
    private const val CONNECTION_CHANNEL_NAME = "Conexões e Mensagens"

    private const val SOCIAL_UPDATES_CHANNEL_ID = "angomercado_updates"
    private const val SOCIAL_UPDATES_CHANNEL_NAME = "Publicações e Comentários"
    private const val SOCIAL_UPDATES_CHANNEL_DESC = "Alertas em tempo real de publicações de conexões, comentários e pedidos."

    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    const val EXTRA_TARGET_PRODUCT_ID = "extra_target_product_id"
    const val EXTRA_OPEN_COMMENTS = "extra_open_comments"
    const val EXTRA_SUGGESTED_TITLE = "extra_suggested_title"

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

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            if (manager.getNotificationChannel(PAYMENT_CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    PAYMENT_CHANNEL_ID,
                    PAYMENT_CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = PAYMENT_CHANNEL_DESC
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
            if (manager.getNotificationChannel(CONNECTION_CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CONNECTION_CHANNEL_ID,
                    CONNECTION_CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = "Alertas quando um pedido de conexão é aceite ou recebido."
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
            if (manager.getNotificationChannel(SOCIAL_UPDATES_CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    SOCIAL_UPDATES_CHANNEL_ID,
                    SOCIAL_UPDATES_CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = SOCIAL_UPDATES_CHANNEL_DESC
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
                    "✅ Carregamento Confirmado" to
                        "Foram confirmados ${FormatUtils.formatDt(receipt.amountKz)} na sua Carteira Konexão (Op. ${receipt.transactionRef})."
                } else {
                    val planLabel = when (receipt.planType) {
                        SellerPlanType.MONTHLY -> "Plano Mensal (30 dias)"
                        SellerPlanType.DAILY -> "Plano Diário (24 horas)"
                        else -> "Plano Semanal (7 dias)"
                    }
                    "✅ Pagamento Confirmado" to
                        "O seu $planLabel (Op. ${receipt.transactionRef}) foi confirmado e ativado!"
                }
            }
            ReceiptStatus.REJECTED -> {
                val reason = receipt.rejectionReason.trim().ifBlank {
                    "Não foi possível confirmar o valor transferido."
                }
                "❌ Comprovativo Rejeitado" to
                    "Op. ${receipt.transactionRef}: $reason"
            }
            else -> return
        }

        val pendingIntent = buildLaunchIntent(context, receipt.id)

        val notification = NotificationCompat.Builder(context, PAYMENT_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_receipt)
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

        val title = "🤝 Conexão aceite!"
        val body = if (isAgent) {
            "$peerName aceitou o teu pedido de conexão."
        } else {
            "$peerName aceitou o teu pedido de conexão. Já podes enviar mensagem!"
        }

        val pendingIntent = buildLaunchIntent(
            context = context,
            notificationId = notificationId,
            targetProductId = "MENU:CONNECTIONS",
            openComments = false,
        )

        val notification = NotificationCompat.Builder(context, CONNECTION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_receipt)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notificationId.hashCode(), notification)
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

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification_receipt)
            .setContentTitle(notif.title)
            .setContentText(notif.message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(notif.message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notif.id.hashCode(), notification)
        } catch (_: SecurityException) {
            // Permission revoked concurrently
        }
    }
}
