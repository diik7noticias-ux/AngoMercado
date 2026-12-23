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
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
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
import androidx.compose.ui.graphics.Brush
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
import com.example.i18n.AppI18n
import com.example.i18n.tr
import com.example.i18n.trFormat
import com.example.util.ChatFileHelper
import com.example.util.FilebinUploadHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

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
 * - Reutiliza o mesmo mecanismo de download com CookieJar + retries do Chat.
 * - Extrai e armazena localmente a capa dos vídeos para exibição no fundo do cartão principal.
 * - Bloqueia executáveis e inspeciona arquivos .zip antes de disponibilizar.
 */
@Composable
fun SmartMediaView(
    mediaUrlOrFilename: String,
    repository: ProductRepository? = null,
    thumbnailPath: String = "",
    mimeType: String? = null,
    displayFileName: String = "",
    fillContainerHeight: Boolean = false,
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
        mutableStateOf(
            localFile != null &&
                localFile.exists() &&
                localFile.length() > 0L &&
                !FilebinUploadHelper.isHtmlInterstitialFile(localFile, effectiveName),
        )
    }
    var isDownloading by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableFloatStateOf(0f) }

    var showVideoPlayerDialog by remember { mutableStateOf(false) }
    var isPlayingAudio by remember { mutableStateOf(false) }
    var isPlayingInlineVideo by remember { mutableStateOf(false) }
    var activeAudioPlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    // Resolução de capa do vídeo (cache local ou download seguro com CookieJar + extração via MediaMetadataRetriever)
    var resolvedVideoCoverFile by remember(thumbnailPath, localFile?.absolutePath) {
        mutableStateOf<File?>(null)
    }

    androidx.compose.runtime.LaunchedEffect(mediaType, thumbnailPath, isDownloaded, localFile?.absolutePath) {
        if (mediaType != SmartMediaType.VIDEO) return@LaunchedEffect
        val cleanThumb = thumbnailPath.trim()
        val isThumbHttp = cleanThumb.startsWith("http://") || cleanThumb.startsWith("https://")
        val foundCover = withContext(Dispatchers.IO) {
            when {
                cleanThumb.isNotBlank() && !isThumbHttp -> {
                    repository?.resolveMediaFile(cleanThumb)?.takeIf { it.exists() && it.length() > 0L }
                        ?: File(mediaDir, cleanThumb).takeIf { it.exists() && it.length() > 0L }
                }
                cleanThumb.isNotBlank() && isThumbHttp -> {
                    val coverCacheFile = File(mediaDir, "vid_cover_${cleanThumb.hashCode().toUInt()}.jpg")
                    if (coverCacheFile.exists() &&
                        coverCacheFile.length() > 0L &&
                        !FilebinUploadHelper.isHtmlInterstitialFile(coverCacheFile, "cover.jpg")
                    ) {
                        coverCacheFile
                    } else {
                        runCatching { coverCacheFile.delete() }
                        val res = FilebinUploadHelper.downloadFileWithRetry(
                            url = cleanThumb,
                            destFile = coverCacheFile,
                            expectedFileName = "cover.jpg",
                            expectedMimeType = "image/jpeg",
                        )
                        res.getOrNull()?.takeIf { it.exists() && it.length() > 0L }
                    }
                }
                else -> null
            } ?: run {
                val targetVideo = localFile
                if (isDownloaded && targetVideo != null && targetVideo.exists() && targetVideo.length() > 0L) {
                    val cachedExtracted = File(mediaDir, "vid_frame_${targetVideo.name.hashCode().toUInt()}.jpg")
                    if (cachedExtracted.exists() && cachedExtracted.length() > 0L) {
                        cachedExtracted
                    } else {
                        ChatFileHelper.extractVideoThumbnailToMediaDir(context, targetVideo)?.let { extracted ->
                            runCatching {
                                extracted.copyTo(cachedExtracted, overwrite = true)
                                extracted.delete()
                            }
                            cachedExtracted.takeIf { it.exists() && it.length() > 0L } ?: extracted
                        }
                    }
                } else {
                    null
                }
            }
        }
        if (foundCover != null) {
            resolvedVideoCoverFile = foundCover
        }
    }

    androidx.compose.runtime.LaunchedEffect(mediaType, trimmed, isHttp, isDownloaded, localFile?.absolutePath) {
        val isPhotoOrUnknown = mediaType != SmartMediaType.VIDEO &&
            mediaType != SmartMediaType.AUDIO &&
            mediaType != SmartMediaType.DOCUMENT
        if (!isPhotoOrUnknown || !isHttp || isDownloaded || !FilebinUploadHelper.isTempShDownloadUrl(trimmed)) {
            return@LaunchedEffect
        }
        val target = localFile ?: return@LaunchedEffect
        val success = withContext(Dispatchers.IO) {
            FilebinUploadHelper.downloadFileWithRetry(
                url = trimmed,
                destFile = target,
                expectedFileName = effectiveName,
                expectedMimeType = mimeType,
            ).isSuccess
        }
        if (success && target.exists() && target.length() > 0L) {
            isDownloaded = true
        }
    }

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
                    text = tr("Ficheiro bloqueado por razões de segurança (extensão não permitida)."),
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
        Toast.makeText(context, AppI18n.get("A descarregar..."), Toast.LENGTH_SHORT).show()

        coroutineScope.launch(Dispatchers.IO) {
            val target = localFile ?: File(mediaDir, "downloaded_${System.currentTimeMillis()}")
            val result = FilebinUploadHelper.downloadFileWithRetry(
                url = trimmed,
                destFile = target,
                expectedFileName = effectiveName,
                expectedMimeType = mimeType,
                onProgress = { prog -> downloadProgress = prog },
            )
            withContext(Dispatchers.Main) {
                result.onSuccess {
                    isDownloading = false
                    isDownloaded = true
                    downloadProgress = 1f
                    Toast.makeText(context, AppI18n.get("Guardado localmente com sucesso!"), Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    isDownloading = false
                    downloadProgress = 0f
                    Toast.makeText(
                        context,
                        AppI18n.format(
                            "Falha ao descarregar: %s",
                            err.message?.let { AppI18n.translateDynamic(it) } ?: AppI18n.get("verifique a ligação"),
                        ),
                        Toast.LENGTH_SHORT,
                    ).show()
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

    when (mediaType) {
        SmartMediaType.VIDEO -> {
            Card(
                shape = RoundedCornerShape(12.dp),
                modifier = modifier.then(
                    if (fillContainerHeight) {
                        Modifier.fillMaxSize()
                    } else {
                        Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                    },
                ),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFF1A2236), Color(0xFF0B0F1A)),
                            ),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    val fallbackLocalCover = resolvedVideoCoverFile
                    if (isPlayingInlineVideo && localFile != null && localFile.exists()) {
                        AndroidView(
                            factory = { ctx ->
                                VideoView(ctx).apply {
                                    val controller = MediaController(ctx)
                                    controller.setAnchorView(this)
                                    setMediaController(controller)
                                    setVideoURI(Uri.fromFile(localFile))
                                    setOnPreparedListener { mp ->
                                        mp.isLooping = true
                                        start()
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                        IconButton(
                            onClick = { isPlayingInlineVideo = false },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .minimumInteractiveComponentSize()
                                .size(36.dp)
                                .background(Color.Black.copy(alpha = 0.6f), CircleShape),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = tr("Fechar vídeo"),
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    } else {
                        if (fallbackLocalCover != null && fallbackLocalCover.exists()) {
                            AsyncImage(
                                model = ImageRequest.Builder(context).data(fallbackLocalCover).crossfade(true).build(),
                                contentDescription = trFormat("Capa do vídeo %s", effectiveName),
                                contentScale = ContentScale.Crop,
                                alignment = Alignment.Center,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.PlayArrow,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.08f),
                                modifier = Modifier.size(120.dp),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = if (fallbackLocalCover != null) 0.14f else 0.12f)),
                        )

                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(10.dp),
                        ) {
                            if (isDownloading) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color.Black.copy(alpha = 0.72f),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    ) {
                                        CircularProgressIndicator(
                                            progress = { downloadProgress },
                                            color = Color.White,
                                            strokeWidth = 2.5.dp,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Text(
                                            text = "${(downloadProgress * 100).toInt()}%",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                        )
                                    }
                                }
                            } else if (!isDownloaded) {
                                Button(
                                    onClick = { startSecureDownload() },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("smart_media_download_video"),
                                ) {
                                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(tr("Baixar Vídeo"), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                }
                            } else {
                                Button(
                                    onClick = { isPlayingInlineVideo = true },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("smart_media_play_video"),
                                ) {
                                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(tr("Reproduzir"), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                }
                            }
                        }
                    }
                }
            }
        }

        SmartMediaType.AUDIO -> {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                modifier = modifier.then(
                    if (fillContainerHeight) {
                        Modifier.fillMaxSize()
                    } else {
                        Modifier
                            .fillMaxWidth()
                            .height(148.dp)
                    },
                ),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f),
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f),
                                ),
                            ),
                        ),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(bottom = 18.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier.size(62.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isPlayingAudio) Icons.Rounded.GraphicEq else Icons.Rounded.MusicNote,
                                    contentDescription = tr("Áudio"),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(32.dp),
                                )
                            }
                        }
                        if (isDownloading || isPlayingAudio) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            ) {
                                Text(
                                    text = if (isDownloading) {
                                        "${(downloadProgress * 100).toInt()}%"
                                    } else {
                                        tr("A reproduzir")
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp),
                    ) {
                        if (isDownloading) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                            ) {
                                CircularProgressIndicator(
                                    progress = { downloadProgress },
                                    modifier = Modifier
                                        .padding(6.dp)
                                        .size(22.dp),
                                    strokeWidth = 2.5.dp,
                                )
                            }
                        } else if (!isDownloaded) {
                            Button(
                                onClick = { startSecureDownload() },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("smart_media_download_audio"),
                            ) {
                                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(tr("Baixar Áudio"), maxLines = 1, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                            }
                        } else {
                            Button(
                                onClick = { toggleAudioPlayback() },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("smart_media_play_audio"),
                            ) {
                                Icon(
                                    imageVector = if (isPlayingAudio) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    if (isPlayingAudio) tr("Pausar") else tr("Reproduzir"),
                                    maxLines = 1,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                        }
                    }
                }
            }
        }

        SmartMediaType.DOCUMENT -> {
            val docExtension = remember(effectiveName) {
                effectiveName.substringAfterLast('.', "").trim().uppercase().take(5)
                    .takeIf { it.isNotEmpty() && it.all(Char::isLetterOrDigit) }
                    ?: "DOC"
            }
            val docAccent = when (docExtension) {
                "PDF" -> Color(0xFFDC2626)
                "DOC", "DOCX", "TXT", "RTF" -> Color(0xFF2563EB)
                "XLS", "XLSX", "CSV" -> Color(0xFF16A34A)
                "PPT", "PPTX" -> Color(0xFFEA580C)
                "ZIP", "RAR", "7Z" -> Color(0xFFB45309)
                else -> MaterialTheme.colorScheme.secondary
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                modifier = modifier.then(
                    if (fillContainerHeight) {
                        Modifier.fillMaxSize()
                    } else {
                        Modifier
                            .fillMaxWidth()
                            .height(148.dp)
                    },
                ),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    docAccent.copy(alpha = 0.14f),
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f),
                                ),
                            ),
                        ),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(bottom = 18.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = docAccent.copy(alpha = 0.14f),
                            border = BorderStroke(1.5.dp, docAccent.copy(alpha = 0.35f)),
                            modifier = Modifier.size(62.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Description,
                                    contentDescription = trFormat("Documento %s", docExtension),
                                    tint = docAccent,
                                    modifier = Modifier.size(32.dp),
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = docAccent.copy(alpha = 0.18f),
                        ) {
                            Text(
                                text = if (isDownloading) {
                                    "${(downloadProgress * 100).toInt()}%"
                                } else {
                                    docExtension
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = docAccent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp),
                    ) {
                        if (isDownloading) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                            ) {
                                CircularProgressIndicator(
                                    progress = { downloadProgress },
                                    modifier = Modifier
                                        .padding(6.dp)
                                        .size(22.dp),
                                    strokeWidth = 2.5.dp,
                                )
                            }
                        } else if (!isDownloaded) {
                            Button(
                                onClick = { startSecureDownload() },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("smart_media_download_doc"),
                            ) {
                                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(tr("Baixar Ficheiro"), maxLines = 1, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                            }
                        } else {
                            Button(
                                onClick = {
                                    val target = localFile
                                    if (target != null && target.exists()) {
                                        val resolvedMime = resolveEffectiveMimeType(effectiveName, mimeType)
                                        ChatFileHelper.openFileWithFileProvider(context, target, resolvedMime) { _, msg ->
                                            Toast.makeText(context, AppI18n.translateDynamic(msg ?: ""), Toast.LENGTH_SHORT).show()
                                        }
                                    } else {
                                        isDownloaded = false
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("smart_media_open_doc"),
                            ) {
                                Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(tr("Abrir Ficheiro"), maxLines = 1, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                }
            }
        }

        else -> {
            val modelData = when {
                !isHttp -> localFile
                FilebinUploadHelper.isTempShDownloadUrl(trimmed) -> if (isDownloaded) localFile else null
                else -> trimmed
            }
            Box(
                modifier = modifier
                    .then(
                        if (fillContainerHeight) {
                            Modifier.fillMaxSize()
                        } else {
                            Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                        },
                    )
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                if (modelData != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(modelData).crossfade(true).build(),
                        contentDescription = tr("Mídia Konexão"),
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.TopCenter,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}
