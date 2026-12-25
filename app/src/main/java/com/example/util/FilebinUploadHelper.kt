package com.example.util

import android.os.Handler
import android.os.Looper
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okio.BufferedSink
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.URLEncoder
import java.text.Normalizer
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.security.MessageDigest
import java.util.zip.ZipInputStream

/**
 * Helper para upload e download universal de ficheiros e áudio no Konexão.
 *
 * Implementa:
 * - Bloqueio de segurança para extensões perigosas (.exe, .apk, .bat)
 * - Cascata transparente de 3 servidores externos (principal + 2 fallbacks) caso um falhe
 * - Streaming em chunks de 8KB com reporte de progresso
 * - Validação de integridade e deteção de páginas HTML intersticiais
 */
object FilebinUploadHelper {

    private const val FILEBIN_BASE_URL = "https://filebin.net"
    private const val POMF2_UPLOAD_URL = "https://pomf2.lain.la/upload.php"
    private const val TEMP_SH_UPLOAD_URL = "https://temp.sh/upload"
    private const val POMF2_MAX_FILE_BYTES = 1024L * 1024L * 1024L // 1 GiB
    private const val CHUNK_SIZE_BYTES = 8 * 1024 // 8KB
    private const val BROWSER_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"

    internal data class UploadEndpoints(
        val filebinBaseUrl: String = FILEBIN_BASE_URL,
        val pomf2UploadUrl: String = POMF2_UPLOAD_URL,
        val tempShUploadUrl: String = TEMP_SH_UPLOAD_URL,
    )

    private val BLOCKED_EXTENSIONS = setOf(
        "exe", "apk", "bat", "cmd", "sh", "msi", "vbs",
        "jar", "dex", "so", "scr", "com", "pif", "ps1", "hta", "cpl",
    )
    private val BLOCKED_MIME_TYPES = setOf(
        "application/vnd.android.package-archive",
        "application/x-msdownload",
        "application/x-dosexec",
        "application/x-msdos-program",
        "application/x-bat",
        "application/bat",
        "application/x-sh",
        "application/x-shellscript",
        "application/java-archive",
        "application/x-msi",
    )

    private val uploadExecutor = Executors.newCachedThreadPool()

    private val inMemoryCookieJar = object : CookieJar {
        private val store = ConcurrentHashMap<String, MutableList<Cookie>>()

        override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
            val host = url.host
            val list = store.getOrPut(host) { mutableListOf() }
            synchronized(list) {
                for (cookie in cookies) {
                    list.removeAll { it.name == cookie.name }
                    list.add(cookie)
                }
            }
        }

        override fun loadForRequest(url: HttpUrl): List<Cookie> {
            val list = store[url.host] ?: return emptyList()
            val now = System.currentTimeMillis()
            return synchronized(list) {
                list.removeAll { it.expiresAt < now }
                list.toList()
            }
        }
    }

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .cookieJar(inMemoryCookieJar)
            .followRedirects(true)
            .followSslRedirects(true)
            .connectTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(180, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    internal fun isTempShDownloadUrl(url: String): Boolean {
        val trimmed = url.trim()
        return Regex("^https?://(?:www\\.)?temp\\.sh/.+", RegexOption.IGNORE_CASE)
            .containsMatchIn(trimmed)
    }

    internal fun sanitizeServerErrorText(raw: String?): String {
        val base = raw?.takeIf { it.isNotBlank() } ?: com.example.i18n.AppI18n.get("falha de ligação")
        return base
            .replace(Regex("https?://[^\\s]+", RegexOption.IGNORE_CASE), "servidor Konexão")
            .replace(Regex("filebin(\\.net)?", RegexOption.IGNORE_CASE), "servidor Konexão")
            .replace(Regex("pomf2(\\.lain\\.la)?", RegexOption.IGNORE_CASE), "servidor Konexão")
            .replace(Regex("lain\\.la", RegexOption.IGNORE_CASE), "servidor Konexão")
            .replace(Regex("temp\\.sh", RegexOption.IGNORE_CASE), "servidor Konexão")
            .replace(Regex("(?:servidor\\s+)+Konexão", RegexOption.IGNORE_CASE), "servidor Konexão")
    }

    /**
     * Descarrega um ficheiro usando CookieJar persistente em memória, redirecionamentos S3,
     * cabeçalhos de navegador, método adequado por servidor e segunda tentativa automática
     * caso o servidor devolva página HTML intersticial.
     */
    fun downloadFileWithRetry(
        url: String,
        destFile: File,
        expectedFileName: String,
        expectedMimeType: String? = null,
        skipContentInspection: Boolean = false,
        onProgress: (Float) -> Unit = {},
    ): Result<File> = downloadFileWithRetryInternal(
        url = url,
        destFile = destFile,
        expectedFileName = expectedFileName,
        expectedMimeType = expectedMimeType,
        skipContentInspection = skipContentInspection,
        client = httpClient,
        onProgress = onProgress,
    )

    internal fun isAllowedDownloadUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (trimmed.startsWith("https://", ignoreCase = true)) return true
        if (trimmed.startsWith("http://127.0.0.1", ignoreCase = true) ||
            trimmed.startsWith("http://localhost", ignoreCase = true)
        ) {
            return true
        }
        return false
    }

    internal fun downloadFileWithRetryInternal(
        url: String,
        destFile: File,
        expectedFileName: String,
        expectedMimeType: String? = null,
        skipContentInspection: Boolean = false,
        client: OkHttpClient = httpClient,
        onProgress: (Float) -> Unit = {},
    ): Result<File> {
        if (!isAllowedDownloadUrl(url)) {
            return Result.failure(
                SecurityException(com.example.i18n.AppI18n.get("Link de transferência inseguro (apenas HTTPS permitido).")),
            )
        }
        if (!skipContentInspection && isDangerousFile(expectedFileName, expectedMimeType)) {
            return Result.failure(
                SecurityException(com.example.i18n.AppI18n.get("Ficheiro bloqueado por segurança (extensão não permitida).")),
            )
        }

        destFile.parentFile?.mkdirs()
        val tempFile = File(destFile.parentFile, "${destFile.name}.${System.currentTimeMillis()}.part")
        val usePostDownload = isTempShDownloadUrl(url)

        return try {
            fun executeAttempt(): Boolean {
                if (tempFile.exists()) tempFile.delete()
                val requestBuilder = Request.Builder()
                    .url(url)
                    .header(
                        "User-Agent",
                        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36",
                    )
                    .header("Accept", "application/octet-stream, */*")
                val request = if (usePostDownload) {
                    requestBuilder.post(ByteArray(0).toRequestBody(null)).build()
                } else {
                    requestBuilder.get().build()
                }

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return false
                    val contentType = response.header("Content-Type").orEmpty().lowercase()
                    val expectedExt = expectedFileName.trim().lowercase().substringAfterLast('.', "")
                    if (contentType.contains("text/html") && expectedExt != "html" && expectedExt != "htm") {
                        return false
                    }
                    val body = response.body ?: return false
                    val total = body.contentLength().coerceAtLeast(1L)
                    body.byteStream().use { input ->
                        FileOutputStream(tempFile).use { output ->
                            val buffer = ByteArray(8 * 1024)
                            var bytesRead: Int
                            var downloaded = 0L
                            while (input.read(buffer).also { bytesRead = it } != -1) {
                                output.write(buffer, 0, bytesRead)
                                downloaded += bytesRead
                                onProgress((downloaded.toFloat() / total.toFloat()).coerceIn(0.05f, 0.99f))
                            }
                            output.flush()
                        }
                    }
                    return tempFile.exists() && tempFile.length() > 0L
                }
            }

            var success = executeAttempt()
            if (!success || isHtmlInterstitialFile(tempFile, expectedFileName)) {
                success = executeAttempt()
            }

            if (!success || !tempFile.exists() || tempFile.length() <= 0L) {
                tempFile.delete()
                return Result.failure(
                    IllegalStateException(com.example.i18n.AppI18n.get("Link expirado ou bloqueado pelo servidor Konexão.")),
                )
            }

            if (isHtmlInterstitialFile(tempFile, expectedFileName)) {
                tempFile.delete()
                return Result.failure(
                    IllegalStateException(com.example.i18n.AppI18n.get("Link expirado ou bloqueado pelo servidor Konexão.")),
                )
            }

            if (!skipContentInspection) {
                validatePlaintextFile(tempFile, expectedFileName, expectedMimeType)?.let { errorMsg ->
                    tempFile.delete()
                    return Result.failure(SecurityException(errorMsg))
                }
            }

            if (destFile.exists()) destFile.delete()
            if (!tempFile.renameTo(destFile)) {
                tempFile.copyTo(destFile, overwrite = true)
                tempFile.delete()
            }
            onProgress(1f)
            Result.success(destFile)
        } catch (e: Exception) {
            tempFile.delete()
            Result.failure(IllegalStateException(sanitizeServerErrorText(e.message)))
        }
    }

    /**
     * Verifica se o ficheiro possui extensão ou MIME perigoso (.exe, .apk, .bat, etc.).
     */
    fun isDangerousFile(filename: String, mimeType: String? = null): Boolean {
        val cleanName = filename.trim().substringBefore('?').substringBefore('#').lowercase()
        val ext = cleanName.substringAfterLast('.', "")
        if (ext in BLOCKED_EXTENSIONS) return true
        val cleanMime = mimeType?.trim()?.lowercase().orEmpty()
        if (cleanMime in BLOCKED_MIME_TYPES) return true
        return false
    }

    /**
     * Validates a plaintext file against blocked extensions/MIME types, executable magic bytes
     * (MZ/ELF/DEX), and dangerous archive entries inside .zip files.
     * Returns null when safe, or a localized error message when blocked.
     */
    fun validatePlaintextFile(
        file: File,
        expectedFileName: String,
        expectedMimeType: String? = null,
    ): String? {
        if (isDangerousFile(expectedFileName, expectedMimeType)) {
            return com.example.i18n.AppI18n.get("Ficheiro bloqueado por segurança (extensão não permitida).")
        }
        if (hasExecutableMagicBytes(file) || containsDangerousZipContent(file, expectedFileName)) {
            return com.example.i18n.AppI18n.get("Ficheiro bloqueado por conter conteúdo executável proibido.")
        }
        return null
    }

    /**
     * Builds a collision-free local cache filename by embedding a short SHA-256 hash of [url]
     * before the sanitized file extension (e.g., `fatura_a1b2c3d4.pdf`).
     */
    fun buildCacheFilename(url: String, displayName: String): String {
        val sanitized = sanitizeUploadFilename(displayName)
        val digest = MessageDigest.getInstance("SHA-256").digest(url.trim().toByteArray(Charsets.UTF_8))
        val shortHash = buildString(8) {
            for (i in 0 until 4) {
                append(String.format(Locale.US, "%02x", digest[i].toInt() and 0xFF))
            }
        }
        val dotIdx = sanitized.lastIndexOf('.')
        return if (dotIdx > 0 && dotIdx < sanitized.length - 1) {
            val ext = sanitized.substring(dotIdx)
            val base = sanitized.substring(0, dotIdx).take((90 - ext.length).coerceAtLeast(8))
            "${base}_$shortHash$ext"
        } else {
            "${sanitized.take(80)}_$shortHash"
        }
    }

    internal fun hasExecutableMagicBytes(file: File): Boolean {
        if (!file.exists() || !file.isFile || file.length() < 4L) return false
        return try {
            val header = ByteArray(4)
            val read = FileInputStream(file).use { it.read(header) }
            if (read < 4) return false
            val isPeMz = header[0] == 0x4D.toByte() && header[1] == 0x5A.toByte()
            val isElf = header[0] == 0x7F.toByte() &&
                header[1] == 0x45.toByte() &&
                header[2] == 0x4C.toByte() &&
                header[3] == 0x46.toByte()
            val isDex = header[0] == 0x64.toByte() &&
                header[1] == 0x65.toByte() &&
                header[2] == 0x78.toByte() &&
                header[3] == 0x0A.toByte()
            isPeMz || isElf || isDex
        } catch (_: Exception) {
            true
        }
    }

    /**
     * Inspeciona os nomes internos de um ficheiro .zip (sem extrair para o disco)
     * para bloquear executáveis escondidos (.exe, .apk, .bat).
     * Fail-closed: ficheiros .zip ilegíveis ou corrompidos são bloqueados.
     */
    fun containsDangerousZipContent(file: File, displayName: String = file.name): Boolean {
        val ext = displayName.trim().lowercase().substringAfterLast('.', "")
        if (ext != "zip") return false
        return try {
            ZipInputStream(FileInputStream(file)).use { zis ->
                var inspected = 0
                var entry = zis.nextEntry
                while (entry != null && inspected < 10_000) {
                    if (!entry.isDirectory && isDangerousFile(entry.name)) {
                        return true
                    }
                    inspected++
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
            false
        } catch (_: Exception) {
            true
        }
    }

    /**
     * Deteta se um ficheiro transferido é na verdade uma página HTML/anúncio
     * devolvida pelo servidor em vez do ficheiro original esperado.
     */
    fun isHtmlInterstitialFile(file: File, expectedFilename: String): Boolean {
        val expectedExt = expectedFilename.trim().lowercase().substringAfterLast('.', "")
        if (expectedExt == "html" || expectedExt == "htm" || expectedExt == "xhtml") {
            return false
        }
        if (!file.exists() || !file.isFile || file.length() <= 0L) return false
        return try {
            val sample = ByteArray(512)
            val read = FileInputStream(file).use { it.read(sample) }
            if (read <= 0) return false
            val head = String(sample, 0, read, Charsets.UTF_8).trimStart().lowercase()
            head.startsWith("<!doctype html") ||
                head.startsWith("<html") ||
                (head.startsWith("<head") && head.contains("<title")) ||
                (head.contains("<html") && head.contains("<body"))
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Normaliza o nome do ficheiro para envio seguro preservando sempre a extensão.
     */
    fun sanitizeUploadFilename(rawFilename: String): String {
        val cleaned = rawFilename
            .trim()
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .substringBefore('?')
            .substringBefore('#')
        val normalized = Normalizer.normalize(cleaned, Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .replace(Regex("[\\r\\n\\t]+"), "_")
            .replace(Regex("\\s+"), "_")
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .replace(Regex("_+"), "_")
            .trim('_', '.')

        if (normalized.isBlank()) {
            return "ficheiro_${System.currentTimeMillis()}"
        }

        val dotIdx = normalized.lastIndexOf('.')
        return if (dotIdx > 0 && dotIdx < normalized.length - 1) {
            val rawExt = normalized.substring(dotIdx + 1).lowercase(Locale.ROOT)
                .replace(Regex("[^a-z0-9]"), "")
                .take(10)
            val extSuffix = if (rawExt.isNotBlank()) ".$rawExt" else ""
            val maxBaseLen = (100 - extSuffix.length).coerceAtLeast(8)
            val base = normalized.substring(0, dotIdx).trim('_', '.').take(maxBaseLen).ifBlank { "ficheiro" }
            "$base$extSuffix"
        } else {
            normalized.take(100)
        }
    }

    /**
     * Gera um nome canónico curto, anónimo e limpo para envio externo (ex.: `kx_1734864000_a1b2c3.mp4`),
     * preservando sempre a extensão original e evitando erros por caracteres especiais, tamanho ou exposição do nome.
     */
    internal fun buildCanonicalUploadFilename(rawFilename: String, @Suppress("UNUSED_PARAMETER") authorName: String = ""): String {
        val sanitized = sanitizeUploadFilename(rawFilename)
        val ext = sanitized.substringAfterLast('.', "")
            .takeIf { sanitized.contains('.') && it.length in 1..10 }
            ?.lowercase(Locale.ROOT)
            ?.replace(Regex("[^a-z0-9]"), "")
            .orEmpty()
        val extSuffix = if (ext.isNotBlank()) ".$ext" else ""

        val timestamp = System.currentTimeMillis() / 1000L
        val shortId = UUID.randomUUID().toString().replace("-", "").take(6).lowercase(Locale.ROOT)
        return "kx_${timestamp}_$shortId$extSuffix"
    }

    private fun extractSanitizedErrorSnippet(responseBody: String): String {
        val trimmed = responseBody.trim()
        if (trimmed.isBlank()) return ""
        val lower = trimmed.lowercase(Locale.ROOT)
        if (lower.startsWith("<!doctype") || lower.startsWith("<html") || lower.contains("<body")) {
            return ""
        }
        val clean = trimmed.replace(Regex("\\s+"), " ").take(80)
        return sanitizeServerErrorText(clean)
    }

    /**
     * RequestBody que envia o ficheiro em chunks de 8KB reportando o progresso (0.0f .. 1.0f).
     */
    class ChunkedProgressRequestBody(
        private val file: File,
        private val contentTypeMedia: MediaType?,
        private val chunkSize: Int = CHUNK_SIZE_BYTES,
        private val onProgress: (Float) -> Unit = {},
    ) : RequestBody() {

        override fun contentType(): MediaType? = contentTypeMedia

        override fun contentLength(): Long = file.length()

        override fun writeTo(sink: BufferedSink) {
            val totalBytes = file.length().coerceAtLeast(1L)
            val buffer = ByteArray(chunkSize)
            var uploaded = 0L

            FileInputStream(file).use { input ->
                var read: Int
                while (input.read(buffer).also { read = it } != -1) {
                    sink.write(buffer, 0, read)
                    uploaded += read
                    val progress = (uploaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                    onProgress(progress)
                }
            }
            sink.flush()
        }
    }

    /**
     * Analisa o JSON devolvido pelo servidor principal ("A Manobra"), validando a integridade
     * e montando o link definitivo a partir de 'bin.id' e 'file.filename'.
     */
    fun parseAndValidateFilebinResponse(
        responseBody: String,
        expectedFileSize: Long,
    ): Result<String> = parseAndValidateFilebinResponse(
        responseBody = responseBody,
        expectedFileSize = expectedFileSize,
        baseUrl = FILEBIN_BASE_URL,
    )

    internal fun parseAndValidateFilebinResponse(
        responseBody: String,
        expectedFileSize: Long,
        baseUrl: String,
    ): Result<String> {
        if (responseBody.isBlank()) {
            return Result.failure(IllegalStateException(com.example.i18n.AppI18n.get("Resposta vazia do servidor Konexão.")))
        }
        return runCatching {
            val json = try {
                JSONObject(responseBody)
            } catch (_: Exception) {
                throw IllegalStateException(com.example.i18n.AppI18n.get("Resposta inválida do servidor Konexão."))
            }
            val binObj = json.optJSONObject("bin")
                ?: throw IllegalStateException(com.example.i18n.AppI18n.get("Campo 'bin' ausente na resposta do servidor Konexão."))
            val fileObj = json.optJSONObject("file")
                ?: throw IllegalStateException(com.example.i18n.AppI18n.get("Campo 'file' ausente na resposta do servidor Konexão."))

            val serverBinId = binObj.optString("id").trim()
            val serverFilename = fileObj.optString("filename").trim()
            if (serverBinId.isBlank() || serverFilename.isBlank()) {
                throw IllegalStateException(com.example.i18n.AppI18n.get("Metadados inválidos na resposta do servidor Konexão."))
            }

            // Validação de integridade: garantir que o ficheiro aceite não tem tamanho 0
            val serverBytes = fileObj.optLong("bytes", -1L)
            if (serverBytes == 0L) {
                throw IllegalStateException(com.example.i18n.AppI18n.get("O servidor Konexão rejeitou ou gravou o ficheiro com 0 bytes."))
            }
            if (serverBytes > 0L && expectedFileSize > 0L && serverBytes != expectedFileSize) {
                throw IllegalStateException(
                    com.example.i18n.AppI18n.format(
                        "Divergência de integridade no servidor Konexão: enviado %d bytes, recebido %d bytes.",
                        expectedFileSize,
                        serverBytes,
                    ),
                )
            }

            val encodedBin = encodePathSegment(serverBinId)
            val encodedFile = encodePathSegment(serverFilename)
            "${baseUrl.trimEnd('/')}/$encodedBin/$encodedFile"
        }
    }

    /**
     * Analisa o JSON devolvido pelo servidor de fallback 1 (`files[].url`, `files[].size`)
     * garantindo integridade e ocultando qualquer nome de infraestrutura externa.
     */
    internal fun parseAndValidatePomf2Response(
        responseBody: String,
        expectedFileSize: Long,
    ): Result<String> {
        if (responseBody.isBlank()) {
            return Result.failure(IllegalStateException(com.example.i18n.AppI18n.get("Resposta vazia do servidor Konexão.")))
        }
        return runCatching {
            val json = try {
                JSONObject(responseBody)
            } catch (_: Exception) {
                throw IllegalStateException(com.example.i18n.AppI18n.get("Resposta inválida do servidor Konexão."))
            }
            if (!json.optBoolean("success", false)) {
                throw IllegalStateException(com.example.i18n.AppI18n.get("O servidor Konexão recusou o carregamento do ficheiro."))
            }
            val filesArray = json.optJSONArray("files")
                ?: throw IllegalStateException(com.example.i18n.AppI18n.get("Metadados inválidos na resposta do servidor Konexão."))
            if (filesArray.length() == 0) {
                throw IllegalStateException(com.example.i18n.AppI18n.get("Metadados inválidos na resposta do servidor Konexão."))
            }
            val firstFile = filesArray.optJSONObject(0)
                ?: throw IllegalStateException(com.example.i18n.AppI18n.get("Metadados inválidos na resposta do servidor Konexão."))

            val serverUrl = firstFile.optString("url").trim()
            if (!serverUrl.startsWith("http://", ignoreCase = true) &&
                !serverUrl.startsWith("https://", ignoreCase = true)
            ) {
                throw IllegalStateException(com.example.i18n.AppI18n.get("Link inválido devolvido pelo servidor Konexão."))
            }

            val serverSize = firstFile.optLong("size", -1L)
            if (serverSize == 0L) {
                throw IllegalStateException(com.example.i18n.AppI18n.get("O servidor Konexão rejeitou ou gravou o ficheiro com 0 bytes."))
            }
            if (serverSize > 0L && expectedFileSize > 0L && serverSize != expectedFileSize) {
                throw IllegalStateException(
                    com.example.i18n.AppI18n.format(
                        "Divergência de integridade no servidor Konexão: enviado %d bytes, recebido %d bytes.",
                        expectedFileSize,
                        serverSize,
                    ),
                )
            }
            serverUrl
        }
    }

    /**
     * Analisa a resposta em texto simples devolvida pelo servidor de fallback 2.
     */
    internal fun parseAndValidateTempShResponse(responseBody: String): Result<String> {
        val candidate = responseBody.trim().lineSequence().firstOrNull()?.trim().orEmpty()
        if (candidate.isBlank()) {
            return Result.failure(IllegalStateException(com.example.i18n.AppI18n.get("Resposta vazia do servidor Konexão.")))
        }
        val lower = candidate.lowercase()
        if (lower.startsWith("<!doctype") ||
            lower.startsWith("<html") ||
            candidate.any { it.isWhitespace() } ||
            (!lower.startsWith("https://") && !lower.startsWith("http://"))
        ) {
            return Result.failure(IllegalStateException(com.example.i18n.AppI18n.get("Resposta inválida do servidor Konexão.")))
        }
        return Result.success(candidate)
    }

    private fun encodePathSegment(segment: String): String =
        URLEncoder.encode(segment, "UTF-8").replace("+", "%20")

    private fun postToMain(block: () -> Unit) {
        val mainLooper = runCatching { Looper.getMainLooper() }.getOrNull()
        if (mainLooper != null && Looper.myLooper() != mainLooper) {
            Handler(mainLooper).post(block)
        } else {
            block()
        }
    }

    /**
     * Envia um ficheiro com cascata automática de 3 servidores externos.
     */
    fun uploadToFilebin(
        file: File,
        mimeType: String?,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit,
        authorName: String = "",
    ) {
        uploadToFilebin(
            file = file,
            mimeType = mimeType,
            onProgress = {},
            onSuccess = onSuccess,
            onError = onError,
            authorName = authorName,
        )
    }

    /**
     * Envia um ficheiro em chunks de 8KB reportando progresso e alternando automaticamente
     * entre os 3 servidores externos (principal -> fallback 1 -> fallback 2) de forma
     * totalmente transparente para o utilizador.
     */
    fun uploadToFilebin(
        file: File,
        mimeType: String?,
        onProgress: (Float) -> Unit,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit,
        authorName: String = "",
        skipContentInspection: Boolean = false,
    ) {
        if (!file.exists() || !file.isFile) {
            postToMain { onError(com.example.i18n.AppI18n.get("Ficheiro não encontrado para envio.")) }
            return
        }
        val expectedSize = file.length()
        if (expectedSize <= 0L) {
            postToMain { onError(com.example.i18n.AppI18n.get("O ficheiro está vazio (0 bytes) e não pode ser enviado.")) }
            return
        }
        if (!skipContentInspection &&
            (isDangerousFile(file.name, mimeType) ||
                hasExecutableMagicBytes(file) ||
                containsDangerousZipContent(file, file.name))
        ) {
            postToMain { onError(com.example.i18n.AppI18n.get("Por segurança, ficheiros .exe, .apk e .bat (mesmo dentro de .zip) são bloqueados.")) }
            return
        }

        uploadExecutor.execute {
            val result = uploadWithCascadeSync(
                file = file,
                mimeType = mimeType,
                authorName = authorName,
                client = httpClient,
                endpoints = UploadEndpoints(),
                onProgress = { progress -> postToMain { onProgress(progress) } },
            )
            result.onSuccess { finalUrl ->
                postToMain {
                    onProgress(1f)
                    onSuccess(finalUrl)
                }
            }.onFailure { err ->
                postToMain {
                    onError(err.message ?: com.example.i18n.AppI18n.get("Erro de rede no servidor Konexão."))
                }
            }
        }
    }

    internal fun uploadWithCascadeSync(
        file: File,
        mimeType: String?,
        authorName: String = "",
        client: OkHttpClient = httpClient,
        endpoints: UploadEndpoints = UploadEndpoints(),
        onProgress: (Float) -> Unit = {},
    ): Result<String> {
        val expectedSize = file.length()
        val resolvedMime = mimeType?.trim()?.takeIf { it.isNotBlank() } ?: "application/octet-stream"
        val mediaType = resolvedMime.toMediaTypeOrNull() ?: "application/octet-stream".toMediaTypeOrNull()
        val safeFilename = buildCanonicalUploadFilename(file.name, authorName)
        val attemptErrors = mutableListOf<String>()

        // Tentativa 1: Servidor principal (Filebin.net)
        uploadViaPrimaryFilebin(
            file = file,
            safeFilename = safeFilename,
            expectedSize = expectedSize,
            mediaType = mediaType,
            client = client,
            baseUrl = endpoints.filebinBaseUrl,
            onProgress = onProgress,
        ).onSuccess { return Result.success(it) }
            .onFailure { err -> attemptErrors.add("S1: ${sanitizeServerErrorText(err.message)}") }

        onProgress(0f)

        // Tentativa 2: Fallback 1 (pomf2.lain.la — até 1 GiB, URL direto permanente enquanto ativo)
        if (expectedSize <= POMF2_MAX_FILE_BYTES) {
            uploadViaPomf2(
                file = file,
                safeFilename = safeFilename,
                expectedSize = expectedSize,
                mediaType = mediaType,
                client = client,
                uploadUrl = endpoints.pomf2UploadUrl,
                onProgress = onProgress,
            ).onSuccess { return Result.success(it) }
                .onFailure { err -> attemptErrors.add("S2: ${sanitizeServerErrorText(err.message)}") }

            onProgress(0f)
        }

        // Tentativa 3: Fallback 2 (temp.sh — até 4 GiB)
        uploadViaTempSh(
            file = file,
            safeFilename = safeFilename,
            mediaType = mediaType,
            client = client,
            uploadUrl = endpoints.tempShUploadUrl,
            onProgress = onProgress,
        ).onSuccess { return Result.success(it) }
            .onFailure { err -> attemptErrors.add("S3: ${sanitizeServerErrorText(err.message)}") }

        val summary = if (attemptErrors.isNotEmpty()) {
            com.example.i18n.AppI18n.format("Falha ao carregar para o servidor Konexão (%s).", attemptErrors.joinToString(" | "))
        } else {
            com.example.i18n.AppI18n.get("Falha ao carregar para o servidor Konexão.")
        }
        return Result.failure(IllegalStateException(summary))
    }

    private fun uploadViaPrimaryFilebin(
        file: File,
        safeFilename: String,
        expectedSize: Long,
        mediaType: MediaType?,
        client: OkHttpClient,
        baseUrl: String,
        onProgress: (Float) -> Unit,
    ): Result<String> {
        return try {
            val postUrl = "${baseUrl.trimEnd('/')}/konexao_${System.currentTimeMillis()}/${encodePathSegment(safeFilename)}"
            val requestBody = ChunkedProgressRequestBody(
                file = file,
                contentTypeMedia = mediaType,
                chunkSize = CHUNK_SIZE_BYTES,
                onProgress = onProgress,
            )
            val request = Request.Builder()
                .url(postUrl)
                .header("Accept", "application/json")
                .header("User-Agent", BROWSER_USER_AGENT)
                .post(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                val bodyString = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val snippet = extractSanitizedErrorSnippet(bodyString)
                    val detail = if (snippet.isNotBlank()) "HTTP ${response.code}: $snippet" else "HTTP ${response.code}"
                    return Result.failure(IllegalStateException(detail))
                }
                parseAndValidateFilebinResponse(bodyString, expectedSize, baseUrl = baseUrl)
            }
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(com.example.i18n.AppI18n.format("Erro de rede: %s", sanitizeServerErrorText(e.message))),
            )
        }
    }

    private fun uploadViaPomf2(
        file: File,
        safeFilename: String,
        expectedSize: Long,
        mediaType: MediaType?,
        client: OkHttpClient,
        uploadUrl: String,
        onProgress: (Float) -> Unit,
    ): Result<String> {
        return try {
            val fileBody = ChunkedProgressRequestBody(
                file = file,
                contentTypeMedia = mediaType,
                chunkSize = CHUNK_SIZE_BYTES,
                onProgress = onProgress,
            )
            val multipartBody = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("files[]", safeFilename, fileBody)
                .build()
            val request = Request.Builder()
                .url(uploadUrl)
                .header("Accept", "application/json")
                .header("User-Agent", BROWSER_USER_AGENT)
                .post(multipartBody)
                .build()

            client.newCall(request).execute().use { response ->
                val bodyString = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val snippet = extractSanitizedErrorSnippet(bodyString)
                    val detail = if (snippet.isNotBlank()) "HTTP ${response.code}: $snippet" else "HTTP ${response.code}"
                    return Result.failure(IllegalStateException(detail))
                }
                parseAndValidatePomf2Response(bodyString, expectedSize)
            }
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(com.example.i18n.AppI18n.format("Erro de rede: %s", sanitizeServerErrorText(e.message))),
            )
        }
    }

    private fun uploadViaTempSh(
        file: File,
        safeFilename: String,
        mediaType: MediaType?,
        client: OkHttpClient,
        uploadUrl: String,
        onProgress: (Float) -> Unit,
    ): Result<String> {
        return try {
            val fileBody = ChunkedProgressRequestBody(
                file = file,
                contentTypeMedia = mediaType,
                chunkSize = CHUNK_SIZE_BYTES,
                onProgress = onProgress,
            )
            val multipartBody = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("file", safeFilename, fileBody)
                .build()
            val request = Request.Builder()
                .url(uploadUrl)
                .header("User-Agent", BROWSER_USER_AGENT)
                .post(multipartBody)
                .build()

            client.newCall(request).execute().use { response ->
                val bodyString = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val snippet = extractSanitizedErrorSnippet(bodyString)
                    val detail = if (snippet.isNotBlank()) "HTTP ${response.code}: $snippet" else "HTTP ${response.code}"
                    return Result.failure(IllegalStateException(detail))
                }
                parseAndValidateTempShResponse(bodyString)
            }
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(com.example.i18n.AppI18n.format("Erro de rede: %s", sanitizeServerErrorText(e.message))),
            )
        }
    }
}
