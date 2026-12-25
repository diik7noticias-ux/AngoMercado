package com.example.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

sealed interface ChatAttachment {
    val url: String
    val sizeBytes: Long
    val encryptionKey: String

    data class Audio(
        override val url: String,
        val durationSec: Int,
        val fileName: String,
        override val sizeBytes: Long,
        override val encryptionKey: String = "",
    ) : ChatAttachment

    data class FileItem(
        override val url: String,
        val fileName: String,
        val mimeType: String,
        override val sizeBytes: Long,
        override val encryptionKey: String = "",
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
        encryptionKey: String = "",
    ): String {
        val safeUrl = url.replace("|", "%7C").trim()
        val safeName = fileName.replace("|", "_").replace("]]", "").trim().take(60)
        val safeKey = encryptionKey.replace("|", "").replace("]]", "").trim()
        val keySegment = if (safeKey.isNotBlank()) "|$safeKey" else ""
        return "$AUDIO_PREFIX$safeUrl|${durationSec.coerceAtLeast(0)}|${sizeBytes.coerceAtLeast(0L)}|$safeName$keySegment$SUFFIX"
    }

    fun encodeFile(
        url: String,
        fileName: String,
        mimeType: String,
        sizeBytes: Long,
        encryptionKey: String = "",
    ): String {
        val safeUrl = url.replace("|", "%7C").trim()
        val safeName = fileName.replace("|", "_").replace("]]", "").trim().take(80)
        val safeMime = mimeType.replace("|", "_").replace("]]", "").trim().ifBlank { "application/octet-stream" }
        val safeKey = encryptionKey.replace("|", "").replace("]]", "").trim()
        val keySegment = if (safeKey.isNotBlank()) "|$safeKey" else ""
        return "$FILE_PREFIX$safeUrl|$safeName|$safeMime|${sizeBytes.coerceAtLeast(0L)}$keySegment$SUFFIX"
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
                val key = parts.getOrNull(4)?.trim().orEmpty()
                return ChatAttachment.Audio(
                    url = url,
                    durationSec = duration,
                    fileName = name,
                    sizeBytes = size,
                    encryptionKey = key,
                )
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
                val key = parts.getOrNull(4)?.trim().orEmpty()
                return ChatAttachment.FileItem(
                    url = url,
                    fileName = name,
                    mimeType = mime,
                    sizeBytes = size,
                    encryptionKey = key,
                )
            }
        }
        return null
    }

    fun friendlyPreviewText(rawText: String): String {
        return when (val att = decode(rawText)) {
            is ChatAttachment.Audio -> "🎤 ${com.example.i18n.AppI18n.get("Áudio")} (${formatDuration(att.durationSec)})"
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
        if (bytes <= 0L) return com.example.i18n.AppI18n.get("Ficheiro")
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return when {
            mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
            kb >= 1.0 -> String.format(Locale.US, "%.0f KB", kb)
            else -> "$bytes B"
        }
    }
}

data class PublishFileAttachment(
    val kind: String,
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val url: String,
    val sizeLabel: String = ChatAttachmentCodec.formatFileSize(sizeBytes),
    val thumbnailUrl: String = "",
)

data class ParsedPublishDescription(
    val cleanText: String,
    val attachments: List<PublishFileAttachment>,
)

/**
 * Codifica, compõe e extrai anexos Filebin em publicações (Feed Social e Mercado)
 * mantendo compatibilidade total com Room/Supabase e com publicações antigas.
 */
object PublishAttachmentCodec {
    private const val PREFIX = "[[KNX_PUB_FILE|"
    private const val SUFFIX = "]]"
    private val TOKEN_REGEX = Regex("\\[\\[KNX_PUB_FILE\\|([^\\]]+)\\]\\]")
    private val LEGACY_LINE_REGEX = Regex(
        "^(?:🎬\\s*Vídeo|🎵\\s*Áudio|📄\\s*Documento):\\s*(.+?)\\s*(?:\\(([^)]+)\\))?\\s*[—-]\\s*(https?://\\S+)\\s*$",
    )
    private val AUTO_TITLE_PREFIXES = listOf("🎬 Vídeo:", "🎵 Áudio:", "📄 Documento:", "[[KNX_PUB_FILE|")

    fun encode(item: PublishFileAttachment): String {
        val safeKind = item.kind.uppercase().replace("|", "_").replace("]]", "").trim()
            .ifBlank { "DOCUMENT" }
        val safeName = item.fileName.replace("|", "_").replace("]]", "").trim().take(80)
            .ifBlank { "ficheiro" }
        val safeMime = item.mimeType.replace("|", "_").replace("]]", "").trim()
            .ifBlank { ChatFileHelper.inferMimeType(safeName) }
        val safeUrl = item.url.replace("|", "%7C").replace("]]", "").trim()
        val safeThumb = item.thumbnailUrl.replace("|", "%7C").replace("]]", "").trim()
        val thumbSegment = if (safeThumb.isNotBlank()) "|thumb=$safeThumb" else ""
        return "$PREFIX$safeKind|$safeName|$safeMime|${item.sizeBytes.coerceAtLeast(0L)}|$safeUrl$thumbSegment$SUFFIX"
    }

    fun composeDescription(
        userText: String,
        attachments: List<PublishFileAttachment>,
    ): String {
        val cleanCaption = userText.trim()
        if (attachments.isEmpty()) return cleanCaption
        val tokens = attachments
            .filter { it.url.isNotBlank() }
            .joinToString("\n") { encode(it) }
        return when {
            cleanCaption.isBlank() -> tokens
            tokens.isBlank() -> cleanCaption
            else -> "$cleanCaption\n$tokens"
        }
    }

    fun extract(rawDescription: String): ParsedPublishDescription {
        if (rawDescription.isBlank()) {
            return ParsedPublishDescription(cleanText = "", attachments = emptyList())
        }

        val extracted = mutableListOf<PublishFileAttachment>()
        val seenUrls = LinkedHashSet<String>()

        // 1. Extrair tokens estruturados [[KNX_PUB_FILE|...]] em qualquer posição
        var withoutTokens = TOKEN_REGEX.replace(rawDescription) { match ->
            val parts = match.groupValues[1].split("|")
            if (parts.size >= 5) {
                val kind = parts[0].trim().ifBlank { "DOCUMENT" }
                val fileName = parts[1].trim().ifBlank { "ficheiro" }
                val mimeType = parts[2].trim().ifBlank { ChatFileHelper.inferMimeType(fileName) }
                val sizeBytes = parts[3].trim().toLongOrNull() ?: 0L
                val lastPart = parts.lastOrNull().orEmpty().trim()
                val hasThumb = parts.size >= 6 && lastPart.startsWith("thumb=")
                val thumbnailUrl = if (hasThumb) lastPart.removePrefix("thumb=").trim() else ""
                val url = if (hasThumb) {
                    parts.subList(4, parts.size - 1).joinToString("|").trim()
                } else {
                    parts.drop(4).joinToString("|").trim()
                }
                if (url.isNotBlank() && seenUrls.add(url)) {
                    extracted += PublishFileAttachment(
                        kind = kind,
                        fileName = fileName,
                        mimeType = mimeType,
                        sizeBytes = sizeBytes,
                        url = url,
                        thumbnailUrl = thumbnailUrl,
                    )
                }
            }
            ""
        }

        // 2. Extrair também o formato antigo em texto corrido ("🎬 Vídeo: nome (6.5 MB) — https://...")
        val remainingLines = mutableListOf<String>()
        withoutTokens.lines().forEach { line ->
            val trimmedLine = line.trim()
            val legacyMatch = LEGACY_LINE_REGEX.matchEntire(trimmedLine)
            if (legacyMatch != null) {
                val fileName = legacyMatch.groupValues[1].trim().ifBlank { "ficheiro" }
                val sizeLabel = legacyMatch.groupValues[2].trim().ifBlank { "Ficheiro" }
                val url = legacyMatch.groupValues[3].trim()
                val kind = when {
                    trimmedLine.startsWith("🎬") -> "VIDEO"
                    trimmedLine.startsWith("🎵") -> "AUDIO"
                    else -> "DOCUMENT"
                }
                if (url.isNotBlank() && seenUrls.add(url)) {
                    extracted += PublishFileAttachment(
                        kind = kind,
                        fileName = fileName,
                        mimeType = ChatFileHelper.inferMimeType(fileName),
                        sizeBytes = 0L,
                        url = url,
                        sizeLabel = sizeLabel,
                    )
                }
            } else {
                remainingLines += line
            }
        }

        val cleanText = remainingLines
            .joinToString("\n")
            .replace(Regex("\\n{3,}"), "\n\n")
            .trim()

        return ParsedPublishDescription(
            cleanText = cleanText,
            attachments = extracted,
        )
    }

    fun kindDisplayLabel(kind: String): String = when (kind.uppercase()) {
        "VIDEO" -> com.example.i18n.AppI18n.get("Vídeo")
        "AUDIO" -> com.example.i18n.AppI18n.get("Áudio")
        else -> com.example.i18n.AppI18n.get("Documento")
    }

    fun cleanTitleIfAutoAttachment(
        rawTitle: String,
        parsed: ParsedPublishDescription,
    ): String {
        val trimmed = rawTitle.trim()
        if (trimmed.isBlank()) return ""
        if (parsed.attachments.isNotEmpty() && AUTO_TITLE_PREFIXES.any { trimmed.startsWith(it) }) {
            return ""
        }
        return trimmed
    }

    fun friendlyPreviewText(rawDescription: String): String {
        val parsed = extract(rawDescription)
        if (parsed.cleanText.isNotBlank()) return parsed.cleanText
        val first = parsed.attachments.firstOrNull() ?: return rawDescription.trim()
        val emoji = when (first.kind.uppercase()) {
            "VIDEO" -> "🎬"
            "AUDIO" -> "🎵"
            else -> "📄"
        }
        return "$emoji ${first.fileName}"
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

class SimpleCookieJar : CookieJar {
    private val cookieStore = ConcurrentHashMap<String, MutableList<Cookie>>()

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        val host = url.host
        val list = cookieStore.getOrPut(host) { mutableListOf() }
        synchronized(list) {
            list.addAll(cookies)
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val host = url.host
        val list = cookieStore[host] ?: return emptyList()
        synchronized(list) {
            val now = System.currentTimeMillis()
            list.removeIf { it.expiresAt < now }
            return list.toList()
        }
    }
}

/**
 * Utilitário para resolver metadados/cópia segura de URI (SAF) e descarregar/abrir
 * ficheiros do chat usando OkHttpClient + FileProvider.
 */
object ChatFileHelper {

    private val downloadExecutor = Executors.newCachedThreadPool()

    /**
     * Encrypts a validated plaintext chat attachment into a temporary `.bin` file
     * using a fresh random AES-256-GCM key. Returns `(encryptedFile, keyBase64)`.
     */
    fun encryptChatFileToTemp(context: Context, sourceFile: File): Result<Pair<File, String>> {
        val dir = File(context.cacheDir, "chat_uploads").apply { if (!exists()) mkdirs() }
        val keyBase64 = ChatMediaCrypto.generateKeyBase64()
        val encryptedFile = File(dir, "kx_enc_${System.currentTimeMillis()}_${java.util.UUID.randomUUID().toString().take(6)}.bin")
        return ChatMediaCrypto.encryptFile(sourceFile, encryptedFile, keyBase64)
            .map { it to keyBase64 }
    }

    private fun postToMain(block: () -> Unit) {
        val mainLooper = runCatching { Looper.getMainLooper() }.getOrNull()
        if (mainLooper != null && Looper.myLooper() != mainLooper) {
            Handler(mainLooper).post(block)
        } else {
            block()
        }
    }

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
     * Faz download em background reutilizando integralmente [FilebinUploadHelper.downloadFileWithRetry]
     * (apenas HTTPS, CookieJar em memória, retry contra HTML intersticial, verificação de magic bytes
     * e inspeção de .zip). Quando [encryptionKey] está presente, descarrega o blob cifrado,
     * desencripta em AES-256-GCM validando a tag de autenticidade e só depois revalida e abre o ficheiro.
     */
    fun downloadAndOpenFile(
        context: Context,
        url: String,
        filename: String,
        mimeType: String,
        encryptionKey: String = "",
        onStateChange: (downloading: Boolean, message: String?) -> Unit,
    ) {
        if (FilebinUploadHelper.isDangerousFile(filename, mimeType)) {
            postToMain {
                onStateChange(false, com.example.i18n.AppI18n.get("Download bloqueado por segurança (.exe, .apk, .bat não permitidos)."))
            }
            return
        }

        val appContext = context.applicationContext
        val downloadDir = appContext.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
        if (downloadDir == null) {
            postToMain { onStateChange(false, com.example.i18n.AppI18n.get("Pasta de transferências indisponível.")) }
            return
        }
        if (!downloadDir.exists()) downloadDir.mkdirs()

        val displaySafeName = FilebinUploadHelper.sanitizeUploadFilename(filename)
        val cacheName = FilebinUploadHelper.buildCacheFilename(url, filename)
        val localFile = File(downloadDir, cacheName)

        if (localFile.exists() && localFile.length() > 0L &&
            !FilebinUploadHelper.isHtmlInterstitialFile(localFile, displaySafeName)
        ) {
            val validationError = FilebinUploadHelper.validatePlaintextFile(localFile, displaySafeName, mimeType)
            if (validationError != null) {
                runCatching { localFile.delete() }
                postToMain { onStateChange(false, validationError) }
                return
            }
            postToMain { openFileWithFileProvider(appContext, localFile, mimeType, onStateChange) }
            return
        }

        postToMain { onStateChange(true, com.example.i18n.AppI18n.format("A descarregar %s...", displaySafeName)) }

        val cleanKey = encryptionKey.trim()
        val isEncrypted = cleanKey.isNotBlank()

        downloadExecutor.execute {
            if (!isEncrypted) {
                val res = FilebinUploadHelper.downloadFileWithRetry(
                    url = url,
                    destFile = localFile,
                    expectedFileName = displaySafeName,
                    expectedMimeType = mimeType,
                )
                res.onSuccess { savedFile ->
                    postToMain {
                        openFileWithFileProvider(appContext, savedFile, mimeType, onStateChange)
                    }
                }.onFailure { err ->
                    postToMain {
                        onStateChange(
                            false,
                            err.message?.let { com.example.i18n.AppI18n.translateDynamic(it) }
                                ?: com.example.i18n.AppI18n.get("Link expirado ou bloqueado pelo servidor."),
                        )
                    }
                }
                return@execute
            }

            if (!ChatMediaCrypto.isValidKey(cleanKey)) {
                postToMain {
                    onStateChange(false, com.example.i18n.AppI18n.get("Não foi possível verificar a integridade do ficheiro."))
                }
                return@execute
            }

            val encTemp = File(downloadDir, "${cacheName}.${System.currentTimeMillis()}.enc.part")
            val plainTemp = File(downloadDir, "${cacheName}.${System.currentTimeMillis()}.plain.part")
            try {
                val dlRes = FilebinUploadHelper.downloadFileWithRetry(
                    url = url,
                    destFile = encTemp,
                    expectedFileName = "data.bin",
                    expectedMimeType = "application/octet-stream",
                    skipContentInspection = true,
                )
                if (dlRes.isFailure) {
                    val msg = dlRes.exceptionOrNull()?.message
                        ?.let { com.example.i18n.AppI18n.translateDynamic(it) }
                        ?: com.example.i18n.AppI18n.get("Link expirado ou bloqueado pelo servidor.")
                    postToMain { onStateChange(false, msg) }
                    return@execute
                }

                val decRes = ChatMediaCrypto.decryptFile(encTemp, plainTemp, cleanKey)
                runCatching { encTemp.delete() }
                if (decRes.isFailure) {
                    runCatching { plainTemp.delete() }
                    postToMain {
                        onStateChange(false, com.example.i18n.AppI18n.get("Não foi possível verificar a integridade do ficheiro."))
                    }
                    return@execute
                }

                val validationError = FilebinUploadHelper.validatePlaintextFile(plainTemp, displaySafeName, mimeType)
                if (validationError != null) {
                    runCatching { plainTemp.delete() }
                    postToMain { onStateChange(false, validationError) }
                    return@execute
                }

                if (localFile.exists()) runCatching { localFile.delete() }
                if (!plainTemp.renameTo(localFile)) {
                    plainTemp.copyTo(localFile, overwrite = true)
                    plainTemp.delete()
                }
                postToMain {
                    openFileWithFileProvider(appContext, localFile, mimeType, onStateChange)
                }
            } catch (_: Exception) {
                runCatching { encTemp.delete() }
                runCatching { plainTemp.delete() }
                postToMain {
                    onStateChange(false, com.example.i18n.AppI18n.get("Link expirado ou bloqueado pelo servidor."))
                }
            }
        }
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
            onStateChange(false, com.example.i18n.AppI18n.get("Ficheiro aberto."))
        } catch (_: ActivityNotFoundException) {
            onStateChange(
                false,
                com.example.i18n.AppI18n.format(
                    "Ficheiro guardado, mas não há app instalada para abrir (%s).",
                    file.extension.uppercase(),
                ),
            )
        } catch (e: Exception) {
            onStateChange(
                false,
                com.example.i18n.AppI18n.format(
                    "Erro ao abrir ficheiro: %s",
                    e.message ?: com.example.i18n.AppI18n.get("falha"),
                ),
            )
        }
    }

    /**
     * Extrai a capa (primeiro frame válido) de um vídeo utilizando MediaMetadataRetriever
     * e guarda em JPEG dentro de product_media/.
     */
    fun extractVideoThumbnailToMediaDir(context: Context, videoFile: File): File? {
        if (!videoFile.exists() || !videoFile.isFile) return null
        val mediaDir = File(context.filesDir, "product_media").apply {
            if (!exists()) mkdirs()
        }
        val destFile = File(mediaDir, "vid_cover_${System.currentTimeMillis()}.jpg")
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(videoFile.absolutePath)
            val frame = retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: return null
            try {
                FileOutputStream(destFile).use { out ->
                    frame.compress(Bitmap.CompressFormat.JPEG, 82, out)
                }
            } finally {
                frame.recycle()
            }
            destFile.takeIf { it.exists() && it.length() > 0L }
        } catch (_: Exception) {
            runCatching { destFile.delete() }
            null
        } finally {
            runCatching { retriever.release() }
        }
    }
}
