package com.example.util

import android.os.Handler
import android.os.Looper
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okio.BufferedSink
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream

/**
 * Helper para upload universal de ficheiros e áudio no Chat Konexão via Filebin.net.
 *
 * Implementa:
 * - Bloqueio de segurança para extensões perigosas (.exe, .apk, .bat)
 * - Streaming em chunks de 8KB com reporte de progresso
 * - Leitura assíncrona do JSON de resposta (bin.id + file.filename) para compor a URL final
 * - Validação de integridade de tamanho antes e após o envio
 */
object FilebinUploadHelper {

    private const val FILEBIN_BASE_URL = "https://filebin.net"
    private const val CHUNK_SIZE_BYTES = 8 * 1024 // 8KB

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
            .writeTimeout(120, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .build()
    }

    /**
     * Descarrega um ficheiro usando CookieJar persistente em memória, redirecionamentos S3,
     * cabeçalhos de navegador e segunda tentativa automática caso o servidor devolva
     * página HTML intersticial (mesmo mecanismo usado com sucesso no Chat).
     */
    fun downloadFileWithRetry(
        url: String,
        destFile: File,
        expectedFileName: String,
        expectedMimeType: String? = null,
        onProgress: (Float) -> Unit = {},
    ): Result<File> {
        if (isDangerousFile(expectedFileName, expectedMimeType)) {
            return Result.failure(
                SecurityException("Ficheiro bloqueado por segurança (extensão não permitida)."),
            )
        }

        destFile.parentFile?.mkdirs()
        val tempFile = File(destFile.parentFile, "${destFile.name}.${System.currentTimeMillis()}.part")

        return try {
            fun executeAttempt(): Boolean {
                if (tempFile.exists()) tempFile.delete()
                val request = Request.Builder()
                    .url(url)
                    .header(
                        "User-Agent",
                        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36",
                    )
                    .header("Accept", "application/octet-stream, */*")
                    .get()
                    .build()

                httpClient.newCall(request).execute().use { response ->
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
                    IllegalStateException("Link expirado ou bloqueado pelo servidor Konexão."),
                )
            }

            if (isHtmlInterstitialFile(tempFile, expectedFileName)) {
                tempFile.delete()
                return Result.failure(
                    IllegalStateException("Link expirado ou bloqueado pelo servidor Konexão."),
                )
            }

            if (isDangerousFile(expectedFileName, expectedMimeType) ||
                containsDangerousZipContent(tempFile, expectedFileName)
            ) {
                tempFile.delete()
                return Result.failure(
                    SecurityException("Ficheiro bloqueado por conter conteúdo executável proibido."),
                )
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
            val safeMsg = (e.message ?: "verifique a ligação")
                .replace(Regex("https?://[^\\s]+", RegexOption.IGNORE_CASE), "servidor Konexão")
                .replace(Regex("filebin(\\.net)?", RegexOption.IGNORE_CASE), "servidor Konexão")
            Result.failure(IllegalStateException(safeMsg))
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
     * Inspeciona os nomes internos de um ficheiro .zip (sem extrair para o disco)
     * para bloquear executáveis escondidos (.exe, .apk, .bat).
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
            false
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
     * Normaliza o nome do ficheiro para envio seguro na URL do Filebin.
     */
    fun sanitizeUploadFilename(rawFilename: String): String {
        val base = rawFilename
            .trim()
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .replace(Regex("[\\r\\n\\t]+"), "_")
            .replace(Regex("\\s+"), "_")
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .trim('_')
        return base.ifBlank { "ficheiro_${System.currentTimeMillis()}" }.take(100)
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
     * Analisa o JSON devolvido pelo Filebin.net ("A Manobra"), validando a integridade
     * e montando o link definitivo a partir de 'bin.id' e 'file.filename'.
     */
    fun parseAndValidateFilebinResponse(
        responseBody: String,
        expectedFileSize: Long,
    ): Result<String> {
        if (responseBody.isBlank()) {
            return Result.failure(IllegalStateException("Resposta vazia do servidor Konexão."))
        }
        return runCatching {
            val json = try {
                JSONObject(responseBody)
            } catch (_: Exception) {
                throw IllegalStateException("Resposta inválida do servidor Konexão.")
            }
            val binObj = json.optJSONObject("bin")
                ?: throw IllegalStateException("Campo 'bin' ausente na resposta do servidor Konexão.")
            val fileObj = json.optJSONObject("file")
                ?: throw IllegalStateException("Campo 'file' ausente na resposta do servidor Konexão.")

            val serverBinId = binObj.optString("id").trim()
            val serverFilename = fileObj.optString("filename").trim()
            if (serverBinId.isBlank() || serverFilename.isBlank()) {
                throw IllegalStateException("Metadados inválidos na resposta do servidor Konexão.")
            }

            // Validação de integridade: garantir que o ficheiro aceite não tem tamanho 0
            val serverBytes = fileObj.optLong("bytes", -1L)
            if (serverBytes == 0L) {
                throw IllegalStateException("O servidor Konexão rejeitou ou gravou o ficheiro com 0 bytes.")
            }
            if (serverBytes > 0L && expectedFileSize > 0L && serverBytes != expectedFileSize) {
                throw IllegalStateException(
                    "Divergência de integridade no servidor Konexão: enviado $expectedFileSize bytes, recebido $serverBytes bytes.",
                )
            }

            val encodedBin = encodePathSegment(serverBinId)
            val encodedFile = encodePathSegment(serverFilename)
            "$FILEBIN_BASE_URL/$encodedBin/$encodedFile"
        }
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
     * Envia um ficheiro para Filebin.net com assinatura padrão.
     */
    fun uploadToFilebin(
        file: File,
        mimeType: String?,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit,
    ) {
        uploadToFilebin(
            file = file,
            mimeType = mimeType,
            onProgress = {},
            onSuccess = onSuccess,
            onError = onError,
        )
    }

    /**
     * Envia um ficheiro para Filebin.net em chunks de 8KB reportando progresso e executando
     * a extração assíncrona da URL final via JSON ('bin.id' + 'file.filename').
     */
    fun uploadToFilebin(
        file: File,
        mimeType: String?,
        onProgress: (Float) -> Unit,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit,
    ) {
        if (!file.exists() || !file.isFile) {
            postToMain { onError("Ficheiro não encontrado para envio.") }
            return
        }
        val expectedSize = file.length()
        if (expectedSize <= 0L) {
            postToMain { onError("O ficheiro está vazio (0 bytes) e não pode ser enviado.") }
            return
        }
        if (isDangerousFile(file.name, mimeType) || containsDangerousZipContent(file, file.name)) {
            postToMain { onError("Por segurança, ficheiros .exe, .apk e .bat (mesmo dentro de .zip) são bloqueados.") }
            return
        }

        val resolvedMime = mimeType?.trim()?.takeIf { it.isNotBlank() } ?: "application/octet-stream"
        val mediaType = resolvedMime.toMediaTypeOrNull() ?: "application/octet-stream".toMediaTypeOrNull()
        val safeFilename = sanitizeUploadFilename(file.name)
        val postUrl = "$FILEBIN_BASE_URL/konexao_${System.currentTimeMillis()}/${encodePathSegment(safeFilename)}"

        uploadExecutor.execute {
            try {
                val requestBody = ChunkedProgressRequestBody(
                    file = file,
                    contentTypeMedia = mediaType,
                    chunkSize = CHUNK_SIZE_BYTES,
                    onProgress = { progress ->
                        postToMain { onProgress(progress) }
                    },
                )

                val request = Request.Builder()
                    .url(postUrl)
                    .header("Accept", "application/json")
                    .header("User-Agent", "Mozilla/5.0")
                    .post(requestBody)
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    val bodyString = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        val msg = "Falha ao carregar para o servidor Konexão (HTTP ${response.code})."
                        postToMain { onError(msg) }
                        return@execute
                    }

                    // A "MANOBRA": NÃO usar postUrl como link final.
                    // Extrair bin.id e file.filename do JSON devolvido pelo servidor.
                    val parsed = parseAndValidateFilebinResponse(bodyString, expectedSize)
                    parsed.onSuccess { finalUrl ->
                        postToMain {
                            onProgress(1f)
                            onSuccess(finalUrl)
                        }
                    }.onFailure { err ->
                        postToMain { onError(err.message ?: "Erro ao validar resposta do servidor Konexão.") }
                    }
                }
            } catch (e: Exception) {
                val safeMsg = (e.message ?: "falha de ligação")
                    .replace(Regex("https?://[^\\s]+", RegexOption.IGNORE_CASE), "servidor Konexão")
                    .replace(Regex("filebin(\\.net)?", RegexOption.IGNORE_CASE), "servidor Konexão")
                postToMain {
                    onError("Erro de rede no servidor Konexão: $safeMsg")
                }
            }
        }
    }
}
