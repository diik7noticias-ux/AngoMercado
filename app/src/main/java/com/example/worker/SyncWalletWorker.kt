package com.example.worker

import android.app.Application
import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.AppContainer
import com.example.i18n.AppI18n

class SyncWalletWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val txId = inputData.getString("TX_ID") ?: return Result.failure()
        val recipientAccount = inputData.getString("RECIPIENT").orEmpty()
        val amountDt = inputData.getLong("AMOUNT", 0L)
        val note = inputData.getString("NOTE").orEmpty()

        val app = applicationContext as? Application ?: return Result.failure()
        val container = AppContainer.getInstance(app)
        val tx = container.database.walletTransactionDao().getTransactionById(txId)
            ?: return Result.success()

        if (tx.syncStatus == "SYNCED") return Result.success()

        val cloudClient = container.cloudClient
        if (!cloudClient.isConfigured) {
            return Result.retry()
        }

        return try {
            val sellerPinHash = container.database.sellerProfileDao()
                .getProfileSnapshot()
                ?.takeIf { it.deviceId == tx.deviceId }
                ?.pinHash
                .orEmpty()

            // Idempotência: verificar no Supabase se a transação (UUID) já foi processada
            val remoteTxsResult = cloudClient.fetchWalletTransactionsCloud(tx.deviceId, sellerPinHash)
            val alreadyProcessed = remoteTxsResult.getOrNull()?.any { it.id == tx.id } == true

            if (alreadyProcessed) {
                container.database.walletTransactionDao().updateSyncStatus(tx.id, "SYNCED")
                Result.success()
            } else {
                if (recipientAccount.isNotBlank() && amountDt > 0L) {
                    val deviceSecret = container.securePrefs.getDeviceSecret()
                    val transferRes = cloudClient.transferDtCloud(
                        senderDeviceId = tx.deviceId,
                        recipientAccount = recipientAccount,
                        amountDt = amountDt,
                        note = note,
                        pinHash = sellerPinHash,
                        deviceSecret = deviceSecret,
                    )
                    val outcome = transferRes.getOrNull()
                    if (transferRes.isSuccess && outcome?.ok == true) {
                        cloudClient.upsertWalletTransactionCloud(tx.copy(syncStatus = "SYNCED"), sellerPinHash)
                        container.database.walletTransactionDao().updateSyncStatus(tx.id, "SYNCED")
                        Result.success()
                    } else if (transferRes.isSuccess && outcome?.ok == false) {
                        // Rejeição definitiva do servidor (saldo insuficiente, conta inválida, etc.):
                        // estornar dedução otimista local e marcar como FAILED em vez de tentar para sempre.
                        val profileDao = container.database.sellerProfileDao()
                        val currentProfile = profileDao.getProfileSnapshot()
                        if (currentProfile != null && currentProfile.deviceId == tx.deviceId) {
                            profileDao.saveProfile(
                                currentProfile.copy(
                                    walletBalanceKz = currentProfile.walletBalanceKz + amountDt,
                                    updatedAt = System.currentTimeMillis(),
                                ),
                            )
                        }
                        container.database.walletTransactionDao().updateSyncStatus(tx.id, "FAILED")
                        val reason = outcome.error
                            .ifBlank { AppI18n.get("Transferência recusada pelo servidor.") }
                            .let { AppI18n.translateDynamic(it) }
                        container.database.appNotificationDao().insertNotification(
                            com.example.data.AppNotificationEntity(
                                id = "notif_${tx.id.takeLast(8)}",
                                title = AppI18n.get("Transferência não concluída"),
                                message = AppI18n.format("%s O valor de %d DT foi reposto na sua carteira.", reason, amountDt),
                                category = "PAYMENT",
                                isRead = false,
                                createdAt = System.currentTimeMillis(),
                            ),
                        )
                        Result.failure()
                    } else {
                        Result.retry()
                    }
                } else {
                    val uploadResult = cloudClient.upsertWalletTransactionCloud(tx.copy(syncStatus = "SYNCED"), sellerPinHash)
                    if (uploadResult.isSuccess) {
                        container.database.walletTransactionDao().updateSyncStatus(tx.id, "SYNCED")
                        Result.success()
                    } else {
                        Result.retry()
                    }
                }
            }
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
