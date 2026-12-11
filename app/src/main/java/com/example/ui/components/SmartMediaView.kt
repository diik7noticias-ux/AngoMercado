package com.example.ui.components

import android.widget.Toast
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
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.ProductRepository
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
    val lower = filename.trim().lowercase()
    val mime = mimeType?.trim()?.lowercase().orEmpty()
    return when {
        mime.startsWith("video/") || lower.endsWith(".mp4") || lower.endsWith(".mkv") || lower.endsWith(".mov") || lower.endsWith(".avi") -> SmartMediaType.VIDEO
        mime.startsWith("audio/") || lower.endsWith(".mp3") || lower.endsWith(".wav") || lower.endsWith(".aac") || lower.endsWith(".m4a") || lower.endsWith(".ogg") -> SmartMediaType.AUDIO
        mime.startsWith("application/pdf") || lower.endsWith(".pdf") || lower.endsWith(".doc") || lower.endsWith(".docx") || lower.endsWith(".xls") || lower.endsWith(".xlsx") || lower.endsWith(".zip") || lower.endsWith(".txt") -> SmartMediaType.DOCUMENT
        mime.startsWith("image/") || lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png") || lower.endsWith(".webp") || lower.endsWith(".gif") -> SmartMediaType.PHOTO
        else -> SmartMediaType.UNKNOWN
    }
}

/**
 * Componente SmartMediaView para lidar com Vídeo, Áudio e Documentos de forma segura e elegante.
 * - Oculta qualquer termo externo (Filebin), usando "A descarregar para o servidor Konexão..."
 * - Garante segurança bloqueando extensões perigosas (.exe, .apk, .bat) e inspecionando .zip.
 * - Usa contentScale = Crop e alignment = TopCenter em imagens e capas.
 */
@Composable
fun SmartMediaView(
    mediaUrlOrFilename: String,
    repository: ProductRepository,
    thumbnailPath: String = "",
    mimeType: String? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val trimmed = mediaUrlOrFilename.trim()
    val mediaType = detectSmartMediaType(trimmed, mimeType)

    val isHttp = trimmed.startsWith("http://") || trimmed.startsWith("https://")
    val localFile = remember(trimmed, isHttp) {
        if (isHttp) {
            val name = trimmed.substringAfterLast('/').ifBlank { "media_file" }
            File(repository.mediaStorage.mediaDir, name)
        } else {
            repository.resolveMediaFile(trimmed)
        }
    }

    var isDownloaded by remember(localFile?.absolutePath) {
        mutableStateOf(localFile != null && localFile.exists() && localFile.length() > 0L)
    }
    var isDownloading by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableFloatStateOf(0f) }

    if (FilebinUploadHelper.isDangerousFile(trimmed, mimeType)) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = modifier.fillMaxWidth().padding(8.dp),
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Outlined.Description, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Text(
                    text = "Ficheiro bloqueado por razões de segurança (extensão proibida).",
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
            isDownloaded = localFile != null && localFile.exists()
            return
        }

        isDownloading = true
        downloadProgress = 0.05f
        Toast.makeText(context, "A descarregar para o servidor Konexão...", Toast.LENGTH_SHORT).show()

        coroutineScope.launch(Dispatchers.IO) {
            try {
                val client = OkHttpClient.Builder().build()
                val request = Request.Builder().url(trimmed).get().build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) throw IllegalStateException("HTTP ${response.code}")
                    val body = response.body ?: throw IllegalStateException("Corpo vazio")
                    val total = body.contentLength().coerceAtLeast(1L)
                    val target = localFile ?: File(repository.mediaStorage.mediaDir, "downloaded_${System.currentTimeMillis()}")

                    FileOutputStream(target).use { output ->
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

                    if (FilebinUploadHelper.isHtmlInterstitialFile(target, target.name) ||
                        FilebinUploadHelper.containsDangerousZipContent(target, target.name)) {
                        target.delete()
                        throw IllegalStateException("Ficheiro inválido ou detetado conteúdo executável proibido.")
                    }

                    withContext(Dispatchers.Main) {
                        isDownloading = false
                        isDownloaded = true
                        downloadProgress = 1f
                        Toast.makeText(context, "Download concluído com sucesso!", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    isDownloading = false
                    downloadProgress = 0f
                    Toast.makeText(context, "Erro no download: ${e.message ?: "falha de rede"}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    when (mediaType) {
        SmartMediaType.VIDEO -> {
            Card(
                shape = RoundedCornerShape(12.dp),
                modifier = modifier.fillMaxWidth().height(220.dp),
            ) {
                Box(
                    modifier = Modifier.fillMaxSize().background(Color.Black),
                    contentAlignment = Alignment.Center,
                ) {
                    val previewModel = remember(localFile, thumbnailPath) {
                        when {
                            localFile != null && localFile.exists() -> localFile
                            thumbnailPath.isNotBlank() -> repository.resolveMediaFile(thumbnailPath) ?: trimmed
                            else -> trimmed
                        }
                    }
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(previewModel).crossfade(true).build(),
                        contentDescription = "Pré-visualização de Vídeo",
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.TopCenter,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.38f)),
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
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("smart_media_download_video"),
                            ) {
                                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("⬇️ Baixar Vídeo")
                            }
                        } else {
                            Button(
                                onClick = {
                                    Toast.makeText(context, "A reproduzir vídeo guardado localmente...", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.minimumInteractiveComponentSize().testTag("smart_media_play_video"),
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
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.AudioFile, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = trimmed.substringAfterLast('/').ifBlank { "Áudio partilhado" },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (isDownloaded) "Guardado localmente" else if (isDownloading) "A descarregar..." else "Áudio Konexão",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    if (isDownloading) {
                        CircularProgressIndicator(modifier = Modifier.size(32.dp), strokeWidth = 3.dp)
                    } else if (!isDownloaded) {
                        Button(
                            onClick = { startSecureDownload() },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("smart_media_download_audio"),
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("⬇️ Baixar Áudio")
                        }
                    } else {
                        Button(
                            onClick = {
                                Toast.makeText(context, "A reproduzir áudio...", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("smart_media_play_audio"),
                        ) {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("▶️ Reproduzir")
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
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Description, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = trimmed.substringAfterLast('/').ifBlank { "Documento / Ficheiro" },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (isDownloaded) "Ficheiro pronto" else if (isDownloading) "A descarregar..." else "Documento seguro",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    if (isDownloading) {
                        CircularProgressIndicator(modifier = Modifier.size(32.dp), strokeWidth = 3.dp)
                    } else if (!isDownloaded) {
                        Button(
                            onClick = { startSecureDownload() },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("smart_media_download_doc"),
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("⬇️ Baixar Ficheiro")
                        }
                    } else {
                        Button(
                            onClick = {
                                Toast.makeText(context, "A abrir ficheiro...", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("smart_media_open_doc"),
                        ) {
                            Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("📂 Abrir Ficheiro")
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
