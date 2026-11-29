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
import com.example.data.PaymentReceiptEntity
import com.example.data.ReceiptStatus
import com.example.data.SellerPlanType

object LocalNotificationHelper {

    const val PAYMENT_CHANNEL_ID = "angomercado_payments"
    private const val PAYMENT_CHANNEL_NAME = "Estado de Pagamentos"
    private const val PAYMENT_CHANNEL_DESC = "Alertas imediatos quando um comprovativo é confirmado ou rejeitado."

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

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            receipt.id.hashCode(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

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

    private const val CONNECTION_CHANNEL_ID = "angomercado_connections"
    private const val CONNECTION_CHANNEL_NAME = "Conexões e Mensagens"

    fun notifyConnectionAccepted(
        context: Context,
        peerName: String,
        notificationId: String,
        isAgent: Boolean = false,
    ) {
        if (!hasNotificationPermission(context)) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            if (manager != null && manager.getNotificationChannel(CONNECTION_CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CONNECTION_CHANNEL_ID,
                    CONNECTION_CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = "Alertas quando um pedido de conexão é aceite."
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }

        val title = "🤝 Conexão aceite!"
        val body = if (isAgent) {
            "$peerName aceitou o teu pedido de conexão."
        } else {
            "$peerName aceitou o teu pedido de conexão. Já podes enviar mensagem!"
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId.hashCode(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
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
}

