package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.i18n.AppI18n
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.net.URI
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

sealed interface InAppUpdateState {
    data object Idle : InAppUpdateState
    data class Downloading(
        val progressPercent: Int?,
        val downloadedBytes: Long,
        val totalBytes: Long,
    ) : InAppUpdateState
    data class ReadyToInstall(
        val apkFile: File,
        val versionCode: Int,
    ) : InAppUpdateState
    data class Error(
        val message: String,
        val fallbackUrl: String,
    ) : InAppUpdateState
}

object InAppApkUpdater {
    private const val TAG = "InAppApkUpdater"
    private const val UPDATES_DIR = "updates"
    private const val MAX_APK_BYTES = 250L * 1024L * 1024L
    private const val DEFAULT_FALLBACK_URL = "https://bit.ly/KonexaoOficial"
    private val ALLOWED_HOSTS = setOf(
        "github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com",
    )

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .addNetworkInterceptor { chain ->
                val reqUrl = chain.request().url
                if (!reqUrl.isHttps || !isAllowedHost(reqUrl.host)) {
                    throw SecurityException("Untrusted update host: ${reqUrl.host}")
                }
                chain.proceed(chain.request())
            }
            .build()
    }

    fun isTrustedApkUrl(url: String?): Boolean {
        val clean = url?.trim().orEmpty()
        if (clean.isBlank()) return false
        return runCatching {
            val uri = URI(clean)
            uri.scheme.equals("https", ignoreCase = true) &&
                isAllowedHost(uri.host.orEmpty()) &&
                uri.path.orEmpty().lowercase().endsWith(".apk")
        }.getOrDefault(false)
    }

    private fun isAllowedHost(host: String): Boolean {
        val lower = host.trim().lowercase()
        return ALLOWED_HOSTS.any { lower == it || lower.endsWith(".$it") }
    }

    fun resolveSafeFallbackUrl(candidate: String?): String {
        val clean = candidate?.trim().orEmpty()
        return clean.takeIf { it.startsWith("https://", ignoreCase = true) }
            ?: DEFAULT_FALLBACK_URL
    }

    fun cleanupOldApks(context: Context) {
        runCatching {
            val dir = File(context.cacheDir, UPDATES_DIR)
            if (dir.exists()) {
                dir.listFiles()?.forEach { it.delete() }
            }
        }
    }

    suspend fun downloadAndVerifyApk(
        context: Context,
        apkUrl: String,
        expectedSha256: String,
        targetVersionCode: Int,
        fallbackUrl: String,
        onProgress: (InAppUpdateState.Downloading) -> Unit,
    ): InAppUpdateState = withContext(Dispatchers.IO) {
        val safeFallback = resolveSafeFallbackUrl(fallbackUrl)
        val cleanUrl = apkUrl.trim()
        if (!isTrustedApkUrl(cleanUrl)) {
            return@withContext InAppUpdateState.Error(
                message = AppI18n.get("Link direto da atualização inválido. Use o navegador."),
                fallbackUrl = safeFallback,
            )
        }

        val updatesDir = File(context.cacheDir, UPDATES_DIR).apply {
            if (!exists()) mkdirs()
        }
        // Clean older APKs first so cache stays lean
        updatesDir.listFiles()?.forEach { it.delete() }

        val targetFile = File(updatesDir, "konexao-v${targetVersionCode.coerceAtLeast(1)}.apk")
        val tempFile = File(updatesDir, "konexao-downloading.tmp")
        if (tempFile.exists()) tempFile.delete()

        runCatching {
            val req = Request.Builder()
                .url(cleanUrl)
                .header("Accept", "application/vnd.android.package-archive,application/octet-stream,*/*")
                .get()
                .build()

            val digest = MessageDigest.getInstance("SHA-256")
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("HTTP ${resp.code}")
                }
                val body = resp.body ?: throw IllegalStateException("Empty body")
                val totalBytes = body.contentLength()
                if (totalBytes > MAX_APK_BYTES) {
                    throw SecurityException("APK exceeds size limit")
                }

                var downloadedBytes = 0L
                var lastReportedPercent = -1
                var lastReportedAtMs = 0L
                val buffer = ByteArray(32 * 1024)

                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            downloadedBytes += read
                            if (downloadedBytes > MAX_APK_BYTES) {
                                throw SecurityException("APK exceeds size limit")
                            }
                            digest.update(buffer, 0, read)
                            output.write(buffer, 0, read)

                            val now = System.currentTimeMillis()
                            val percent = if (totalBytes > 0L) {
                                ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 100)
                            } else {
                                null
                            }
                            if (percent != lastReportedPercent && (now - lastReportedAtMs >= 120L || percent == 100)) {
                                lastReportedPercent = percent ?: -1
                                lastReportedAtMs = now
                                onProgress(
                                    InAppUpdateState.Downloading(
                                        progressPercent = percent,
                                        downloadedBytes = downloadedBytes,
                                        totalBytes = totalBytes,
                                    ),
                                )
                            }
                        }
                        output.flush()
                    }
                }

                if (downloadedBytes < 100_000L) {
                    throw IllegalStateException("Downloaded APK is too small")
                }
            }

            val normalizedExpected = expectedSha256.trim().lowercase()
            if (normalizedExpected.matches(Regex("^[0-9a-f]{64}$"))) {
                val actualSha256 = digest.digest().joinToString("") { "%02x".format(it) }
                if (!actualSha256.equals(normalizedExpected, ignoreCase = true)) {
                    tempFile.delete()
                    return@withContext InAppUpdateState.Error(
                        message = AppI18n.get("A verificação de segurança do ficheiro falhou. Use o navegador para baixar."),
                        fallbackUrl = safeFallback,
                    )
                }
            }

            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }

            InAppUpdateState.ReadyToInstall(
                apkFile = targetFile,
                versionCode = targetVersionCode,
            )
        }.getOrElse { err ->
            Log.w(TAG, "Falha no download interno da atualização: ${err.message}")
            tempFile.delete()
            InAppUpdateState.Error(
                message = AppI18n.get("Não foi possível baixar a atualização agora. Pode abrir no navegador."),
                fallbackUrl = safeFallback,
            )
        }
    }

    /**
     * Launches Android's system package installer for the verified APK.
     * Returns true if the installer intent was launched, false if permission settings were opened instead.
     */
    fun launchApkInstaller(context: Context, apkFile: File): Boolean {
        if (!apkFile.exists()) {
            Toast.makeText(
                context,
                AppI18n.get("Ficheiro de atualização não encontrado. Baixe novamente."),
                Toast.LENGTH_SHORT,
            ).show()
            return false
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            Toast.makeText(
                context,
                AppI18n.get("Permita instalar atualizações da Konexão e toque em Instalar novamente."),
                Toast.LENGTH_LONG,
            ).show()
            runCatching {
                val permIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}"),
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(permIntent)
            }
            return false
        }

        return runCatching {
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile,
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
            true
        }.onFailure { err ->
            Log.w(TAG, "Erro ao abrir instalador: ${err.message}")
            Toast.makeText(
                context,
                AppI18n.get("Não foi possível abrir o instalador. Use o link no navegador."),
                Toast.LENGTH_LONG,
            ).show()
        }.getOrDefault(false)
    }

    fun openFallbackBrowser(context: Context, url: String?) {
        val target = resolveSafeFallbackUrl(url)
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(target)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                },
            )
        }.onFailure {
            Toast.makeText(
                context,
                AppI18n.get("Não foi possível abrir o link de atualização."),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }
}
