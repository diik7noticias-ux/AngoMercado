package com.example.worker

import android.app.Application
import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.AppContainer

/**
 * Worker periódico em background para garantir que o ciclo de vida (contagem regressiva,
 * desativação de patrocínios vencidos e eliminação de publicações expiradas) funcione
 * de forma autónoma no dispositivo, sem depender apenas do Supabase.
 */
class PublicationLifecycleWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            val app = applicationContext as? Application ?: return Result.success()
            val container = AppContainer.getInstance(app)
            container.sweepExpiredPublications()
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}
