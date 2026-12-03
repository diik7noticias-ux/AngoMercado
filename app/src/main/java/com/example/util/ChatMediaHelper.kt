package com.example.util

import android.app.DownloadManager
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

sealed interface ChatAttachment {
    val url: String
    val sizeBytes: Long

    data class Audio(
        override val url: String,
        val durationSec: Int,
        val fileName: String,
        override val sizeBytes: Long,
    ) : ChatAttachment

    data class FileItem(
        override val url: String,
        val fileName: String,
        val mimeType: String,
        override val sizeBytes: Long,
    ) : ChatAttachment
}

/**
 * Codifica e descodifica mensagens de áudio e ficheiros dentro do campo texto
 * mantendo total compatibilidade com Room e Supabase.
 */
object ChatAttachmentCodec {
    private const val AUDIO_PREFIX = "[[KNX_AUDIO|"
    private const val FILE_PREFIX = "[[KNX_FILE|"
    private const val SUFFIX = "]]"

    fun encodeAudio(
        url: String,
        durationSec: Int,
        sizeBytes: Long,
        fileName: String = "audio.m4a",
    ): String {
        val safeUrl = url.replace("|", "%7C").trim()
        val safeName = fileName.replace("|", "_").replace("]]", "").trim().take(60)
        return "$AUDIO_PREFIX$safeUrl|${durationSec.coerceAtLeast(0)}|${sizeBytes.coerceAtLeast(0L)}|$safeName$SUFFIX"
    }

    fun encodeFile(
        url: String,
        fileName: String,
        mimeType: String,
        sizeBytes: Long,
    ): String {
        val safeUrl = url.replace("|", "%7C").trim()
        val safeName = fileName.replace("|", "_").replace("]]", "").trim().take(80)
        val safeMime = mimeType.replace("|", "_").replace("]]", "").trim().ifBlank { "application/octet-stream" }
        return "$FILE_PREFIX$safeUrl|$safeName|$safeMime|${sizeBytes.coerceAtLeast(0L)}$SUFFIX"
    }

    fun decode(rawText: String): ChatAttachment? {
        val trimmed = rawText.trim()
        if (trimmed.startsWith(AUDIO_PREFIX) && trimmed.endsWith(SUFFIX)) {
            val inner = trimmed.removePrefix(AUDIO_PREFIX).removeSuffix(SUFFIX)
            val parts = inner.split("|")
            if (parts.size >= 3) {
                val url = parts[0].trim()
                if (url.isBlank()) return null
                val duration = parts[1].toIntOrNull() ?: 0
                val size = parts[2].toLongOrNull() ?: 0L
                val name = parts.getOrNull(3)?.ifBlank { "audio.m4a" } ?: "audio.m4a"
                return ChatAttachment.Audio(url = url, durationSec = duration, fileName = name, sizeBytes = size)
            }
        } else if (trimmed.startsWith(FILE_PREFIX) && trimmed.endsWith(SUFFIX)) {
            val inner = trimmed.removePrefix(FILE_PREFIX).removeSuffix(SUFFIX)
            val parts = inner.split("|")
            if (parts.size >= 4) {
                val url = parts[0].trim()
                if (url.isBlank()) return null
                val name = parts[1].ifBlank { "ficheiro" }
                val mime = parts[2].ifBlank { "application/octet-stream" }
                val size = parts[3].toLongOrNull() ?: 0L
                return ChatAttachment.FileItem(url = url, fileName = name, mimeType = mime, sizeBytes = size)
            }
        }
        return null
    }

    fun friendlyPreviewText(rawText: String): String {
        return when (val att = decode(rawText)) {
            is ChatAttachment.Audio -> "🎤 Áudio (${formatDuration(att.durationSec)})"
            is ChatAttachment.FileItem -> "📎 ${att.fileName}"
            null -> rawText
        }
    }

    fun formatDuration(seconds: Int): String {
        val safe = seconds.coerceAtLeast(0)
        val mins = safe / 60
        val secs = safe % 60
        return String.format(Locale.US, "%d:%02d", mins, secs)
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "Ficheiro"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return when {
            mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
            kb >= 1.0 -> String.format(Locale.US, "%.0f KB", kb)
            else -> "$bytes B"
        }
    }
}

/**
 * Gravador de áudio AAC (.m4a) com suporte a Pausar, Retomar, Cancelar e Confirmar.
 */
class ChatAudioRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    var isRecording: Boolean = false
        private set
    var isPaused: Boolean = false
        private set

    fun start(): Boolean {
        release()
        return try {
            val dir = File(context.cacheDir, "chat_audio").apply { if (!exists()) mkdirs() }
            val file = File(dir, "konexao_audio_${System.currentTimeMillis()}.m4a")
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setAudioSamplingRate(44100)
            mr.setAudioEncodingBitRate(96000)
            mr.setOutputFile(file.absolutePath)
            mr.prepare()
            mr.start()

            recorder = mr
            outputFile = file
            isRecording = true
            isPaused = false
            true
        } catch (_: Exception) {
            release()
            false
        }
    }

    fun pause(): Boolean {
        val mr = recorder ?: return false
        if (!isRecording || isPaused) return false
        return try {
            mr.pause()
            isPaused = true
            true
        } catch (_: Exception) {
            false
        }
    }

    fun resume(): Boolean {
        val mr = recorder ?: return false
        if (!isRecording || !isPaused) return false
        return try {
            mr.resume()
            isPaused = false
            true
        } catch (_: Exception) {
            false
        }
    }

    fun stop(): File? {
        val mr = recorder
        val file = outputFile
        if (mr != null && isRecording) {
            try {
                if (isPaused) {
                    runCatching { mr.resume() }
                }
                mr.stop()
            } catch (_: Exception) {
                runCatching { file?.delete() }
                release()
                return null
            }
        }
        try {
            mr?.reset()
            mr?.release()
        } catch (_: Exception) {
        }
        recorder = null
        isRecording = false
        isPaused = false
        return file?.takeIf { it.exists() && it.length() > 0L }
    }

    fun cancel() {
        val file = outputFile
        release()
        runCatching { file?.delete() }
    }

    fun release() {
        val mr = recorder
        if (mr != null) {
            if (isRecording) {
                runCatching { mr.stop() }
            }
            runCatching { mr.reset() }
            runCatching { mr.release() }
        }
        recorder = null
        isRecording = false
        isPaused = false
        outputFile = null
    }
}

/**
 * Utilitário para resolver metadados/cópia segura de URI (SAF) e descarregar/abrir
 * ficheiros do chat usando DownloadManager + FileProvider.
 */
object ChatFileHelper {

    data class PickedFileInfo(
        val file: File,
        val displayName: String,
        val mimeType: String,
    )

    fun resolvePickedFileDetails(context: Context, uri: Uri): Pair<String, String> {
        var displayName = "ficheiro_${System.currentTimeMillis()}"
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (cursor.moveToFirst() && nameIdx >= 0) {
                val found = cursor.getString(nameIdx)?.trim().orEmpty()
                if (found.isNotBlank()) displayName = found
            }
        }
        val mime = context.contentResolver.getType(uri)?.takeIf { it.isNotBlank() }
            ?: inferMimeType(displayName)
        return displayName to mime
    }

    fun copyUriToTempFile(context: Context, uri: Uri, displayName: String, mimeType: String): PickedFileInfo? {
        val dir = File(context.cacheDir, "chat_uploads").apply { if (!exists()) mkdirs() }
        val safeName = FilebinUploadHelper.sanitizeUploadFilename(displayName)
        val destFile = File(dir, "${System.currentTimeMillis()}_$safeName")
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    val buffer = ByteArray(8 * 1024)
                    var read: Int
                    while (input.read(buffer).also { read = it } != -1) {
                        output.write(buffer, 0, read)
                    }
                    output.flush()
                }
            } ?: return null
            if (!destFile.exists() || destFile.length() <= 0L) {
                destFile.delete()
                return null
            }
            PickedFileInfo(
                file = destFile,
                displayName = displayName,
                mimeType = mimeType.ifBlank { "application/octet-stream" },
            )
        } catch (_: Exception) {
            runCatching { destFile.delete() }
            null
        }
    }

    fun inferMimeType(filename: String): String {
        val ext = filename.substringAfterLast('.', "").lowercase()
        if (ext.isBlank()) return "application/octet-stream"
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
    }

    /**
     * Faz download via DownloadManager e abre o ficheiro via FileProvider assim que concluir.
     */
    fun downloadAndOpenFile(
        context: Context,
        url: String,
        filename: String,
        mimeType: String,
        onStateChange: (downloading: Boolean, message: String?) -> Unit,
    ) {
        if (FilebinUploadHelper.isDangerousFile(filename, mimeType)) {
            onStateChange(false, "Download bloqueado por segurança (.exe, .apk, .bat não permitidos).")
            return
        }

        val appContext = context.applicationContext
        val downloadDir = appContext.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
        if (downloadDir == null) {
            onStateChange(false, "Pasta de transferências indisponível.")
            return
        }
        if (!downloadDir.exists()) downloadDir.mkdirs()

        val safeName = FilebinUploadHelper.sanitizeUploadFilename(filename)
        val localFile = File(downloadDir, safeName)

        // Se já foi descarregado anteriormente e é válido, abre diretamente via FileProvider
        if (localFile.exists() && localFile.length() > 0L) {
            if (FilebinUploadHelper.isHtmlInterstitialFile(localFile, safeName)) {
                runCatching { localFile.delete() }
            } else {
                openFileWithFileProvider(appContext, localFile, mimeType, onStateChange)
                return
            }
        }

        val dm = appContext.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
        if (dm == null) {
            onStateChange(false, "Gestor de transferências indisponível.")
            return
        }

        onStateChange(true, "A transferir $safeName...")
        val request = DownloadManager.Request(Uri.parse(url))
            .setTitle(safeName)
            .setDescription("Transferência Konexão")
            .addRequestHeader("Cookie", "verified=true")
            .addRequestHeader("User-Agent", "Mozilla/5.0")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalFilesDir(appContext, Environment.DIRECTORY_DOWNLOADS, safeName)
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(true)

        val downloadId = try {
            dm.enqueue(request)
        } catch (e: Exception) {
            onStateChange(false, "Erro ao iniciar download: ${e.message ?: "falha"}")
            return
        }

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                val completedId = intent?.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L) ?: -1L
                if (completedId != downloadId) return
                runCatching { appContext.unregisterReceiver(this) }

                val query = DownloadManager.Query().setFilterById(downloadId)
                dm.query(query)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val statusIdx = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
                        val status = if (statusIdx >= 0) cursor.getInt(statusIdx) else DownloadManager.STATUS_FAILED
                        if (status == DownloadManager.STATUS_SUCCESSFUL && localFile.exists() && localFile.length() > 0L) {
                            if (FilebinUploadHelper.isHtmlInterstitialFile(localFile, safeName)) {
                                runCatching { localFile.delete() }
                                onStateChange(false, "Link expirado ou bloqueado pelo servidor.")
                            } else {
                                openFileWithFileProvider(appContext, localFile, mimeType, onStateChange)
                            }
                        } else {
                            runCatching { localFile.delete() }
                            onStateChange(false, "Falha ao transferir o ficheiro.")
                        }
                    } else {
                        onStateChange(false, "Transferência cancelada.")
                    }
                } ?: onStateChange(false, "Não foi possível verificar o estado da transferência.")
            }
        }

        ContextCompat.registerReceiver(
            appContext,
            receiver,
            IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE),
            ContextCompat.RECEIVER_EXPORTED,
        )
    }

    fun openFileWithFileProvider(
        context: Context,
        file: File,
        mimeType: String,
        onStateChange: (downloading: Boolean, message: String?) -> Unit,
    ) {
        try {
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file,
            )
            val resolvedMime = mimeType.takeIf { it.isNotBlank() && it != "*/*" }
                ?: inferMimeType(file.name)
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, resolvedMime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(viewIntent)
            onStateChange(false, "Ficheiro aberto.")
        } catch (_: ActivityNotFoundException) {
            onStateChange(false, "Ficheiro guardado, mas não há app instalada para abrir (${file.extension.uppercase()}).")
        } catch (e: Exception) {
            onStateChange(false, "Erro ao abrir ficheiro: ${e.message ?: "falha"}")
        }
    }
}
