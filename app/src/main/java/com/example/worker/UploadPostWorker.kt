package com.example.worker

import android.app.Application
import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.AppContainer

class UploadPostWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val postId = inputData.getString("POST_ID") ?: return Result.failure()
        val app = applicationContext as? Application ?: return Result.failure()
        val container = AppContainer.getInstance(app)
        val post = container.database.socialFeedPostDao().getPostById(postId) ?: return Result.success()

        if (post.syncStatus == "SYNCED") return Result.success()

        val cloudClient = container.cloudClient
        if (!cloudClient.isConfigured) {
            return Result.retry()
        }

        return try {
            val cloudResult = cloudClient.upsertSocialFeedPostCloud(post.copy(syncStatus = "SYNCED"))
            if (cloudResult.isSuccess) {
                container.database.socialFeedPostDao().updateSyncStatus(post.id, "SYNCED")
                Result.success()
            } else {
                Result.retry()
            }
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
