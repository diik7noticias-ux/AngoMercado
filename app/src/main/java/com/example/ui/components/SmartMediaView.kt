package com.example.ui.components

import android.media.MediaPlayer
import android.net.Uri
import android.widget.MediaController
import android.widget.Toast
import android.widget.VideoView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.ProductRepository
import com.example.util.ChatFileHelper
import com.example.util.FilebinUploadHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

enum class SmartMediaType {
    VIDEO, AUDIO, DOCUMENT, PHOTO, UNKNOWN
}

fun detectSmartMediaType(filename: String, mimeType: String? = null): SmartMediaType {
    val cleanName = filename.trim().substringBefore('?').substringBefore('#').lowercase()
    val mime = mimeType?.trim()?.lowercase().orEmpty()
    return when {
        mime.startsWith("video/") ||
            cleanName.endsWith(".mp4") ||
            cleanName.endsWith(".mkv") ||
            cleanName.endsWith(".mov") ||
            cleanName.endsWith(".avi") ||
            cleanName.endsWith(".webm") -> SmartMediaType.VIDEO

        mime.startsWith("audio/") ||
            cleanName.endsWith(".mp3") ||
            cleanName.endsWith(".wav") ||
            cleanName.endsWith(".aac") ||
            cleanName.endsWith(".m4a") ||
            cleanName.endsWith(".ogg") -> SmartMediaType.AUDIO

        mime.startsWith("application/pdf") ||
            mime.contains("wordprocessingml") ||
            mime.contains("msword") ||
            mime.contains("spreadsheet") ||
            mime.contains("zip") ||
            cleanName.endsWith(".pdf") ||
            cleanName.endsWith(".doc") ||
            cleanName.endsWith(".docx") ||
            cleanName.endsWith(".xls") ||
            cleanName.endsWith(".xlsx") ||
            cleanName.endsWith(".ppt") ||
            cleanName.endsWith(".pptx") ||
            cleanName.endsWith(".zip") ||
            cleanName.endsWith(".txt") -> SmartMediaType.DOCUMENT

        mime.startsWith("image/") ||
            cleanName.endsWith(".jpg") ||
            cleanName.endsWith(".jpeg") ||
            cleanName.endsWith(".png") ||
            cleanName.endsWith(".webp") ||
            cleanName.endsWith(".gif") -> SmartMediaType.PHOTO

        else -> SmartMediaType.UNKNOWN
    }
}

private fun resolveEffectiveMimeType(fileName: String, providedMime: String?): String {
    val cleanProvided = providedMime?.trim().orEmpty()
    if (cleanProvided.isNotBlank() && cleanProvided != "application/octet-stream") {
        return cleanProvided
    }
    val lower = fileName.trim().substringBefore('?').lowercase()
    return when {
        lower.endsWith(".pdf") -> "application/pdf"
        lower.endsWith(".docx") -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        lower.endsWith(".doc") -> "application/msword"
        lower.endsWith(".xlsx") -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        lower.endsWith(".xls") -> "application/vnd.ms-excel"
        lower.endsWith(".zip") -> "application/zip"
        lower.endsWith(".txt") -> "text/plain"
        lower.endsWith(".mp4") -> "video/mp4"
        lower.endsWith(".mkv") -> "video/x-matroska"
        lower.endsWith(".mov") -> "video/quicktime"
        lower.endsWith(".mp3") -> "audio/mpeg"
        lower.endsWith(".m4a") -> "audio/mp4"
        lower.endsWith(".wav") -> "audio/wav"
        lower.endsWith(".ogg") -> "audio/ogg"
        else -> "*/*"
    }
}

/**
 * Componente SmartMediaView para lidar com Vídeo, Áudio e Documentos de forma segura e elegante.
 * - Nunca exibe referências a servidores externos; usa apenas mensagens genéricas Konexão.
 * - Bloqueia executáveis (.exe, .apk, .bat) e inspeciona arquivos .zip antes de disponibilizar.
 * - Imagens e capas de vídeo usam contentScale = ContentScale.Crop e alignment = Alignment.TopCenter.
 */
@Composable
fun SmartMediaView(
    mediaUrlOrFilename: String,
    repository: ProductRepository? = null,
    thumbnailPath: String = "",
    mimeType: String? = null,
    displayFileName: String = "",
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val trimmed = mediaUrlOrFilename.trim()
    val mediaDir = remember(repository, context) {
        repository?.mediaStorage?.mediaDir
            ?: File(context.filesDir, "product_media").apply { mkdirs() }
    }
    val effectiveName = remember(trimmed, displayFileName) {
        displayFileName.trim().ifBlank {
            trimmed.substringBefore('?').substringAfterLast('/').ifBlank { "ficheiro_konexao" }
        }
    }
    val mediaType = remember(effectiveName, trimmed, mimeType) {
        val fromName = detectSmartMediaType(effectiveName, mimeType)
        if (fromName != SmartMediaType.UNKNOWN) fromName else detectSmartMediaType(trimmed, mimeType)
    }

    val isHttp = trimmed.startsWith("http://") || trimmed.startsWith("https://")
    val localFile = remember(trimmed, isHttp, mediaDir, repository) {
        if (isHttp) {
            val safeDiskName = trimmed.substringBefore('?').substringAfterLast('/')
                .replace(Regex("[^A-Za-z0-9._-]"), "_")
                .ifBlank { "media_${trimmed.hashCode().toUInt()}" }
            File(mediaDir, safeDiskName)
        } else {
            repository?.resolveMediaFile(trimmed) ?: File(mediaDir, trimmed)
        }
    }

    var isDownloaded by remember(localFile?.absolutePath) {
        mutableStateOf(localFile != null && localFile.exists() && localFile.length() > 0L)
    }
    var isDownloading by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableFloatStateOf(0f) }

    var showVideoPlayerDialog by remember { mutableStateOf(false) }
    var isPlayingAudio by remember { mutableStateOf(false) }
    var activeAudioPlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(localFile?.absolutePath) {
        onDispose {
            runCatching {
                activeAudioPlayer?.stop()
                activeAudioPlayer?.release()
            }
            activeAudioPlayer = null
            isPlayingAudio = false
        }
    }

    if (FilebinUploadHelper.isDangerousFile(trimmed, mimeType) ||
        FilebinUploadHelper.isDangerousFile(effectiveName, mimeType)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = modifier.fillMaxWidth().padding(4.dp),
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Outlined.Description, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Text(
                    text = "Ficheiro bloqueado por razões de segurança (extensão não permitida).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        }
        return
    }

    fun startSecureDownload() {
        if (isDownloading || isDownloaded) return
        if (!isHttp) {
            isDownloaded = localFile != null && localFile.exists() && localFile.length() > 0L
            return
        }

        isDownloading = true
        downloadProgress = 0.05f
        Toast.makeText(context, "A descarregar...", Toast.LENGTH_SHORT).show()

        coroutineScope.launch(Dispatchers.IO) {
            var tempPartFile: File? = null
            try {
                val client = OkHttpClient.Builder().build()
                val request = Request.Builder().url(trimmed).get().build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) throw IllegalStateException("Erro ao descarregar (${response.code})")
                    val body = response.body ?: throw IllegalStateException("Resposta vazia do servidor")
                    val total = body.contentLength().coerceAtLeast(1L)
                    val target = localFile ?: File(mediaDir, "downloaded_${System.currentTimeMillis()}")
                    target.parentFile?.mkdirs()
                    tempPartFile = File(target.parentFile, "${target.name}.part")

                    FileOutputStream(tempPartFile).use { output ->
                        val input = body.byteStream()
                        val buffer = ByteArray(8192)
                        var bytesRead: Int
                        var downloaded = 0L
                        while (input.read(buffer).also { bytesRead = it } != -1) {
                            output.write(buffer, 0, bytesRead)
                            downloaded += bytesRead
                            downloadProgress = (downloaded.toFloat() / total.toFloat()).coerceIn(0.05f, 0.99f)
                        }
                        output.flush()
                    }

                    val checkPart = tempPartFile!!
                    if (!checkPart.exists() || checkPart.length() <= 0L) {
                        throw IllegalStateException("Ficheiro descarregado vazio.")
                    }
                    if (FilebinUploadHelper.isDangerousFile(effectiveName, mimeType) ||
                        FilebinUploadHelper.isHtmlInterstitialFile(checkPart, effectiveName) ||
                        FilebinUploadHelper.containsDangerousZipContent(checkPart, effectiveName)
                    ) {
                        checkPart.delete()
                        throw IllegalStateException("Ficheiro bloqueado por conter conteúdo executável ou inválido.")
                    }

                    if (target.exists()) target.delete()
                    if (!checkPart.renameTo(target)) {
                        checkPart.copyTo(target, overwrite = true)
                        checkPart.delete()
                    }

                    withContext(Dispatchers.Main) {
                        isDownloading = false
                        isDownloaded = true
                        downloadProgress = 1f
                        Toast.makeText(context, "Guardado localmente com sucesso!", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                tempPartFile?.delete()
                withContext(Dispatchers.Main) {
                    isDownloading = false
                    downloadProgress = 0f
                    Toast.makeText(context, "Falha ao descarregar: ${e.message ?: "verifique a ligação"}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun toggleAudioPlayback() {
        val target = localFile
        if (target == null || !target.exists()) {
            isDownloaded = false
            return
        }
        val currentPlayer = activeAudioPlayer
        if (currentPlayer != null && isPlayingAudio) {
            runCatching { currentPlayer.pause() }
            isPlayingAudio = false
            return
        }
        if (currentPlayer != null) {
            runCatching {
                currentPlayer.start()
                isPlayingAudio = true
            }.onFailure {
                runCatching { currentPlayer.release() }
                activeAudioPlayer = null
                isPlayingAudio = false
            }
            return
        }
        runCatching {
            val mp = MediaPlayer().apply {
                setDataSource(target.absolutePath)
                setOnCompletionListener {
                    isPlayingAudio = false
                }
                prepare()
                start()
            }
            activeAudioPlayer = mp
            isPlayingAudio = true
        }.onFailure {
            isPlayingAudio = false
            val resolvedMime = resolveEffectiveMimeType(effectiveName, mimeType)
            ChatFileHelper.openFileWithFileProvider(context, target, resolvedMime) { _, msg ->
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        }
    }

    if (showVideoPlayerDialog && localFile != null && localFile.exists()) {
        Dialog(
            onDismissRequest = { showVideoPlayerDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                shape = RoundedCornerShape(16.dp),
                color = Color.Black,
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = effectiveName,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = { showVideoPlayerDialog = false },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Fechar vídeo",
                                tint = Color.White,
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(300.dp)
                            .background(Color.Black),
                        contentAlignment = Alignment.Center,
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                VideoView(ctx).apply {
                                    val controller = MediaController(ctx)
                                    controller.setAnchorView(this)
                                    setMediaController(controller)
                                    setVideoURI(Uri.fromFile(localFile))
                                    setOnPreparedListener { mp ->
                                        mp.isLooping = false
                                        start()
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        OutlinedButton(
                            onClick = {
                                val resolvedMime = resolveEffectiveMimeType(effectiveName, mimeType)
                                ChatFileHelper.openFileWithFileProvider(context, localFile, resolvedMime) { _, msg ->
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                }
                            },
                        ) {
                            Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Abrir noutra app", color = Color.White)
                        }
                    }
                }
            }
        }
    }

    when (mediaType) {
        SmartMediaType.VIDEO -> {
            Card(
                shape = RoundedCornerShape(12.dp),
                modifier = modifier
                    .fillMaxWidth()
                    .height(220.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black),
                    contentAlignment = Alignment.Center,
                ) {
                    val isThumbHttp = thumbnailPath.startsWith("http://") || thumbnailPath.startsWith("https://")
                    val previewModel: Any? = remember(localFile, thumbnailPath, isThumbHttp, mediaDir, repository) {
                        when {
                            thumbnailPath.isNotBlank() && isThumbHttp -> thumbnailPath
                            thumbnailPath.isNotBlank() -> {
                                repository?.resolveMediaFile(thumbnailPath)?.takeIf { it.exists() }
                                    ?: File(mediaDir, thumbnailPath).takeIf { it.exists() }
                                    ?: localFile?.takeIf { it.exists() }
                            }
                            localFile != null && localFile.exists() -> localFile
                            else -> null
                        }
                    }
                    if (previewModel != null) {
                        AsyncImage(
                            model = ImageRequest.Builder(context).data(previewModel).crossfade(true).build(),
                            contentDescription = "Capa do vídeo $effectiveName",
                            contentScale = ContentScale.Crop,
                            alignment = Alignment.TopCenter,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.42f)),
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(16.dp),
                    ) {
                        if (isDownloading) {
                            CircularProgressIndicator(
                                progress = { downloadProgress },
                                color = Color.White,
                                modifier = Modifier.size(48.dp),
                            )
                            Text(
                                text = "A descarregar... ${(downloadProgress * 100).toInt()}%",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                        } else if (!isDownloaded) {
                            Button(
                                onClick = { startSecureDownload() },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("smart_media_download_video"),
                            ) {
                                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("⬇️ Baixar Vídeo")
                            }
                        } else {
                            Button(
                                onClick = { showVideoPlayerDialog = true },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("smart_media_play_video"),
                            ) {
                                Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("▶️ Reproduzir")
                            }
                        }
                    }
                }
            }
        }

        SmartMediaType.AUDIO -> {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Mic,
                                contentDescription = "Áudio",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = effectiveName,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = when {
                                isDownloading -> "A descarregar... ${(downloadProgress * 100).toInt()}%"
                                isPlayingAudio -> "A reproduzir áudio..."
                                isDownloaded -> "Áudio guardado localmente"
                                else -> "Nota de voz / Áudio Konexão"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    if (isDownloading) {
                        CircularProgressIndicator(modifier = Modifier.size(32.dp), strokeWidth = 3.dp)
                    } else if (!isDownloaded) {
                        Button(
                            onClick = { startSecureDownload() },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("smart_media_download_audio"),
                        ) {
                            Text("⬇️ Baixar Áudio", maxLines = 1)
                        }
                    } else {
                        Button(
                            onClick = { toggleAudioPlayback() },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("smart_media_play_audio"),
                        ) {
                            Icon(
                                imageVector = if (isPlayingAudio) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isPlayingAudio) "⏸️ Pausar" else "▶️ Reproduzir", maxLines = 1)
                        }
                    }
                }
            }
        }

        SmartMediaType.DOCUMENT -> {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Description,
                                contentDescription = "Documento",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = effectiveName,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = when {
                                isDownloading -> "A descarregar... ${(downloadProgress * 100).toInt()}%"
                                isDownloaded -> "Ficheiro pronto para abrir"
                                else -> "Documento seguro"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    if (isDownloading) {
                        CircularProgressIndicator(modifier = Modifier.size(32.dp), strokeWidth = 3.dp)
                    } else if (!isDownloaded) {
                        Button(
                            onClick = { startSecureDownload() },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("smart_media_download_doc"),
                        ) {
                            Text("⬇️ Baixar Ficheiro", maxLines = 1)
                        }
                    } else {
                        Button(
                            onClick = {
                                val target = localFile
                                if (target != null && target.exists()) {
                                    val resolvedMime = resolveEffectiveMimeType(effectiveName, mimeType)
                                    ChatFileHelper.openFileWithFileProvider(context, target, resolvedMime) { _, msg ->
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                } else {
                                    isDownloaded = false
                                }
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("smart_media_open_doc"),
                        ) {
                            Text("📂 Abrir Ficheiro", maxLines = 1)
                        }
                    }
                }
            }
        }

        else -> {
            val modelData = if (isHttp) trimmed else localFile
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                if (modelData != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(modelData).crossfade(true).build(),
                        contentDescription = "Mídia Konexão",
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.TopCenter,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}
