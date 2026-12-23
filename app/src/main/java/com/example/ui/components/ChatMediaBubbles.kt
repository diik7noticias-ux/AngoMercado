package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.LocalAppLanguage
import com.example.i18n.tr
import com.example.util.ChatAttachment
import com.example.util.ChatAttachmentCodec

/**
 * Barra de gravação de áudio AAC com Timer ao vivo, Cancelar, Pausar/Retomar e Confirmar.
 */
@Composable
fun RecordingBar(
    elapsedSeconds: Int,
    isPaused: Boolean,
    onCancel: () -> Unit,
    onTogglePause: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pulseTransition = rememberInfiniteTransition(label = "recording_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_alpha",
    )

    Surface(
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
        shape = RoundedCornerShape(24.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("recording_bar"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconButton(
                onClick = onCancel,
                colors = IconButtonDefaults.iconButtonColors(
                    contentColor = MaterialTheme.colorScheme.error,
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("recording_cancel_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = tr("Cancelar gravação"),
                )
            }

            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .alpha(if (isPaused) 0.4f else pulseAlpha)
                        .clip(CircleShape)
                        .background(
                            if (isPaused) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.error
                            },
                        ),
                )
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = ChatAttachmentCodec.formatDuration(elapsedSeconds),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("recording_timer_text"),
                    )
                    Text(
                        text = if (isPaused) tr("Gravação em pausa") else tr("A gravar áudio AAC..."),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            IconButton(
                onClick = onTogglePause,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("recording_pause_button"),
            ) {
                Icon(
                    imageVector = if (isPaused) Icons.Outlined.PlayArrow else Icons.Outlined.Pause,
                    contentDescription = if (isPaused) tr("Retomar gravação") else tr("Pausar gravação"),
                )
            }

            FilledIconButton(
                onClick = onConfirm,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("recording_confirm_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = tr("Confirmar e enviar áudio"),
                )
            }
        }
    }
}

/**
 * Player inline de mensagens de áudio AAC na bolha do chat.
 */
@Composable
fun ChatAudioMessageBubble(
    messageId: String,
    audio: ChatAttachment.Audio,
    isMine: Boolean,
    isActiveMessage: Boolean,
    isPlaying: Boolean,
    isBuffering: Boolean,
    currentPositionMs: Int,
    durationMs: Int,
    onTogglePlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentLanguage = LocalAppLanguage.current
    val totalMs = when {
        isActiveMessage && durationMs > 0 -> durationMs
        audio.durationSec > 0 -> audio.durationSec * 1000
        else -> 1000
    }
    val progress = if (isActiveMessage && totalMs > 0) {
        (currentPositionMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val contentTint = if (isMine) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        FilledIconButton(
            onClick = onTogglePlay,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("chat_audio_play_$messageId"),
        ) {
            if (isActiveMessage && isBuffering) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            } else {
                Icon(
                    imageVector = if (isActiveMessage && isPlaying) {
                        Icons.Outlined.Pause
                    } else {
                        Icons.Outlined.PlayArrow
                    },
                    contentDescription = if (isActiveMessage && isPlaying) {
                        tr("Pausar áudio")
                    } else {
                        tr("Reproduzir áudio")
                    },
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(999.dp)),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val displayElapsed = if (isActiveMessage) currentPositionMs / 1000 else 0
                val displayTotal = (totalMs / 1000).coerceAtLeast(audio.durationSec)
                val sizeLabel = androidx.compose.runtime.remember(audio.sizeBytes, currentLanguage) {
                    ChatAttachmentCodec.formatFileSize(audio.sizeBytes)
                }
                Text(
                    text = "${ChatAttachmentCodec.formatDuration(displayElapsed)} / ${ChatAttachmentCodec.formatDuration(displayTotal)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = contentTint,
                )
                Text(
                    text = "AAC • $sizeLabel",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = contentTint.copy(alpha = 0.8f),
                )
            }
        }
    }
}

/**
 * Cartão inline de ficheiro anexo no chat com botão de download (DownloadManager + FileProvider).
 */
@Composable
fun ChatFileMessageBubble(
    messageId: String,
    fileItem: ChatAttachment.FileItem,
    isMine: Boolean,
    isDownloading: Boolean,
    onDownloadAndOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentLanguage = LocalAppLanguage.current
    val contentTint = if (isMine) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val ext = fileItem.fileName.substringAfterLast('.', "").uppercase()
    val fileIcon = when {
        fileItem.mimeType.contains("pdf", ignoreCase = true) || ext == "PDF" -> Icons.Outlined.PictureAsPdf
        fileItem.mimeType.startsWith("image/", ignoreCase = true) -> Icons.Outlined.Image
        ext in setOf("DOC", "DOCX", "TXT", "RTF", "XLS", "XLSX", "CSV") -> Icons.Outlined.Description
        else -> Icons.AutoMirrored.Outlined.InsertDriveFile
    }

    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = fileIcon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = fileItem.fileName,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = contentTint,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val sizeLabel = androidx.compose.runtime.remember(fileItem.sizeBytes, currentLanguage) {
                    ChatAttachmentCodec.formatFileSize(fileItem.sizeBytes)
                }
                Text(
                    text = buildString {
                        if (ext.isNotBlank()) append("$ext • ")
                        append(sizeLabel)
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = contentTint.copy(alpha = 0.78f),
                )
            }

            FilledIconButton(
                onClick = onDownloadAndOpen,
                enabled = !isDownloading,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("chat_file_download_$messageId"),
            ) {
                if (isDownloading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Download,
                        contentDescription = tr("Descarregar e abrir ficheiro"),
                    )
                }
            }
        }
    }
}
