package com.example.util

import com.example.i18n.AppI18n
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

object RateLimitHelper {
    /**
     * Verifica no Supabase (RPC `check_rate_limit`) se o utilizador/dispositivo
     * ainda tem quota disponível para realizar uma ação sensível.
     * Se o RPC retornar 404 (ainda não criado no SQL Editor) ou houver falha transitória de rede,
     * permite continuar para não bloquear o app; se retornar `ok = false` (`RATE_LIMIT_EXCEEDED`), bloqueia.
     */
    suspend fun checkRateLimit(
        supabaseUrl: String,
        anonKey: String,
        client: OkHttpClient,
        actionKey: String,
        maxLimit: Int = 10,
        windowSeconds: Int = 60,
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        if (supabaseUrl.isBlank() || anonKey.isBlank() || actionKey.isBlank()) {
            return@withContext Result.success(true)
        }
        val cleanUrl = supabaseUrl.trimEnd('/')
        val payload = JSONObject().apply {
            put("p_key", actionKey.take(120))
            put("p_max", maxLimit.coerceAtLeast(1))
            put("p_window_seconds", windowSeconds.coerceAtLeast(1))
        }
        val req = Request.Builder()
            .url("$cleanUrl/rest/v1/rpc/check_rate_limit")
            .header("apikey", anonKey)
            .header("Authorization", "Bearer $anonKey")
            .header("Content-Type", "application/json")
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        val response = runCatching {
            client.newCall(req).execute().use { resp ->
                resp.code to (resp.body?.string().orEmpty())
            }
        }.getOrElse {
            return@withContext Result.success(true)
        }

        val (code, raw) = response
        if (code == 404) {
            return@withContext Result.success(true)
        }
        if (code !in 200..299) {
            return@withContext Result.success(true)
        }

        val root = runCatching { JSONObject(raw.ifBlank { "{}" }) }.getOrNull()
            ?: return@withContext Result.success(true)
        if (root.optBoolean("ok", true)) {
            Result.success(true)
        } else {
            val retryAfter = root.optInt("retry_after_seconds", windowSeconds)
            Result.failure(
                IllegalStateException(
                    AppI18n.format(
                        "Muitas ações num curto espaço de tempo. Aguarde %ds antes de tentar novamente.",
                        retryAfter,
                    ),
                ),
            )
        }
    }
}
