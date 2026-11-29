package com.example.worker

import android.app.Application
import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.AppContainer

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
            // Idempotência: verificar no Supabase se a transação (UUID) já foi processada
            val remoteTxsResult = cloudClient.fetchWalletTransactionsCloud(tx.deviceId)
            val alreadyProcessed = remoteTxsResult.getOrNull()?.any { it.id == tx.id } == true

            if (alreadyProcessed) {
                container.database.walletTransactionDao().updateSyncStatus(tx.id, "SYNCED")
                Result.success()
            } else {
                if (recipientAccount.isNotBlank() && amountDt > 0L) {
                    val transferRes = cloudClient.transferDtCloud(
                        senderDeviceId = tx.deviceId,
                        recipientAccount = recipientAccount,
                        amountDt = amountDt,
                        note = note,
                    )
                    if (transferRes.isSuccess && transferRes.getOrNull()?.ok == true) {
                        cloudClient.upsertWalletTransactionCloud(tx.copy(syncStatus = "SYNCED"))
                        container.database.walletTransactionDao().updateSyncStatus(tx.id, "SYNCED")
                        Result.success()
                    } else if (transferRes.isSuccess && transferRes.getOrNull()?.ok == false) {
                        Result.retry()
                    } else {
                        Result.retry()
                    }
                } else {
                    val uploadResult = cloudClient.upsertWalletTransactionCloud(tx.copy(syncStatus = "SYNCED"))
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
