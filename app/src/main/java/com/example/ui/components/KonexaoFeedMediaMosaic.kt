package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.ProductRepository
import com.example.i18n.tr
import com.example.i18n.trFormat
import com.example.util.PublishFileAttachment

/**
 * Mosaico de fotos uniforme (inspirado na estrutura clássica):
 * - 1 foto: largura total
 * - 2 fotos: 2 colunas iguais lado a lado
 * - 3 fotos: 1 foto grande à esquerda (~74%) + 2 empilhadas à direita (~26%)
 * - 4+ fotos: 1 foto grande à esquerda (~75%) + 3 empilhadas à direita (~25%)
 */
@Composable
fun KonexaoPhotoMosaic(
    filenames: List<String>,
    repository: ProductRepository,
    contentDescription: String,
    isVideo: Boolean = false,
    thumbnailPath: String = "",
    onImageClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    mainOverlayContent: (@Composable BoxScope.() -> Unit)? = null,
) {
    if (filenames.isEmpty()) return

    val mosaicModifier = modifier
        .fillMaxWidth()
        .padding(horizontal = 6.dp)
        .clip(RoundedCornerShape(12.dp))

    when (filenames.size) {
        1 -> {
            Box(modifier = mosaicModifier.height(if (isVideo) 225.dp else 220.dp)) {
                MainMediaSlot(
                    filename = filenames[0],
                    repository = repository,
                    contentDescription = contentDescription,
                    isVideo = isVideo,
                    thumbnailPath = thumbnailPath,
                    onClick = { onImageClick(0) },
                    modifier = Modifier.fillMaxSize(),
                    mainOverlayContent = mainOverlayContent,
                )
            }
        }

        2 -> {
            Row(
                modifier = mosaicModifier.height(220.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                MainMediaSlot(
                    filename = filenames[0],
                    repository = repository,
                    contentDescription = contentDescription,
                    isVideo = isVideo,
                    thumbnailPath = thumbnailPath,
                    onClick = { onImageClick(0) },
                    modifier = Modifier
                        .weight(0.82f)
                        .fillMaxHeight(),
                    mainOverlayContent = mainOverlayContent,
                )
                MosaicTile(
                    filename = filenames[1],
                    repository = repository,
                    contentDescription = contentDescription,
                    onClick = { onImageClick(1) },
                    modifier = Modifier
                        .weight(0.18f)
                        .fillMaxHeight(),
                )
            }
        }

        3 -> {
            Row(
                modifier = mosaicModifier.height(225.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                MainMediaSlot(
                    filename = filenames[0],
                    repository = repository,
                    contentDescription = contentDescription,
                    isVideo = isVideo,
                    thumbnailPath = thumbnailPath,
                    onClick = { onImageClick(0) },
                    modifier = Modifier
                        .weight(0.82f)
                        .fillMaxHeight(),
                    mainOverlayContent = mainOverlayContent,
                )
                Column(
                    modifier = Modifier
                        .weight(0.18f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    MosaicTile(
                        filename = filenames[1],
                        repository = repository,
                        contentDescription = contentDescription,
                        onClick = { onImageClick(1) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    )
                    MosaicTile(
                        filename = filenames[2],
                        repository = repository,
                        contentDescription = contentDescription,
                        onClick = { onImageClick(2) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    )
                }
            }
        }

        else -> {
            val extraCount = filenames.size - 4
            Row(
                modifier = mosaicModifier.height(235.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                MainMediaSlot(
                    filename = filenames[0],
                    repository = repository,
                    contentDescription = contentDescription,
                    isVideo = isVideo,
                    thumbnailPath = thumbnailPath,
                    onClick = { onImageClick(0) },
                    modifier = Modifier
                        .weight(0.82f)
                        .fillMaxHeight(),
                    mainOverlayContent = mainOverlayContent,
                )
                Column(
                    modifier = Modifier
                        .weight(0.18f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    MosaicTile(
                        filename = filenames[1],
                        repository = repository,
                        contentDescription = contentDescription,
                        onClick = { onImageClick(1) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    )
                    MosaicTile(
                        filename = filenames[2],
                        repository = repository,
                        contentDescription = contentDescription,
                        onClick = { onImageClick(2) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clickable { onImageClick(3) },
                    ) {
                        MosaicTile(
                            filename = filenames[3],
                            repository = repository,
                            contentDescription = contentDescription,
                            onClick = { onImageClick(3) },
                            modifier = Modifier.fillMaxSize(),
                        )
                        if (extraCount > 0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.5f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "+$extraCount",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

internal fun resolveImageModel(
    filename: String,
    repository: ProductRepository,
    remoteFallbackPathPrefix: String = "",
): Any? {
    val clean = filename.trim()
    if (clean.isBlank()) return null
    if (clean.startsWith("http://") || clean.startsWith("https://")) return clean
    val localFile = repository.resolveMediaFile(clean)?.takeIf { it.exists() && it.length() > 0L }
    if (localFile != null) return localFile
    if (remoteFallbackPathPrefix.isNotBlank()) {
        val base = runCatching { com.example.BuildConfig.SUPABASE_URL.trim().trimEnd('/') }.getOrDefault("")
        if (base.startsWith("https://")) {
            val encodedName = java.net.URLEncoder.encode(clean, "UTF-8").replace("+", "%20")
            return "$base/storage/v1/object/public/product-media/${remoteFallbackPathPrefix.trim('/')}/$encodedName"
        }
    }
    return null
}

@Composable
private fun MainMediaSlot(
    filename: String,
    repository: ProductRepository,
    contentDescription: String,
    isVideo: Boolean,
    thumbnailPath: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    remoteFallbackPathPrefix: String = "",
    mainOverlayContent: (@Composable BoxScope.() -> Unit)? = null,
) {
    Box(modifier = modifier) {
        if (isVideo) {
            SmartMediaView(
                mediaUrlOrFilename = filename,
                repository = repository,
                thumbnailPath = thumbnailPath,
                mimeType = "video/mp4",
                displayFileName = contentDescription.ifBlank { tr("Vídeo Konexão") },
                fillContainerHeight = true,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            MosaicTile(
                filename = filename,
                repository = repository,
                contentDescription = contentDescription,
                remoteFallbackPathPrefix = remoteFallbackPathPrefix,
                onClick = onClick,
                modifier = Modifier.fillMaxSize(),
            )
        }
        mainOverlayContent?.invoke(this)
    }
}

@Composable
private fun MosaicTile(
    filename: String,
    repository: ProductRepository,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    remoteFallbackPathPrefix: String = "",
) {
    val context = LocalContext.current
    val modelData = remember(filename, remoteFallbackPathPrefix) {
        resolveImageModel(filename, repository, remoteFallbackPathPrefix)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick),
    ) {
        if (modelData != null) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(modelData)
                    .crossfade(false)
                    .build(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

private sealed interface FeedMosaicItem {
    data class Photo(val filename: String, val photoIndex: Int) : FeedMosaicItem
    data class LegacyVideo(val filename: String, val thumbnailPath: String) : FeedMosaicItem
    data class Attachment(
        val attachment: PublishFileAttachment,
        val mediaType: SmartMediaType,
    ) : FeedMosaicItem
}

/**
 * Mosaico unificado de fotos + vídeos + anexos:
 * - Se existir qualquer vídeo (local ou anexo externo), o primeiro vídeo assume sempre
 *   o espaço principal à esquerda (82%).
 * - Todos os restantes ficheiros (2.º/3.º vídeo, fotos, áudios, documentos) ficam
 *   empilhados na coluna lateral à direita (18%), estritamente limitados à altura principal.
 * - Se não houver fotos nem vídeos, apresenta os áudios/documentos em cartão normal.
 */
@Composable
internal fun KonexaoUnifiedMediaMosaic(
    filenames: List<String>,
    attachments: List<PublishFileAttachment>,
    repository: ProductRepository,
    contentDescription: String,
    accentColor: Color,
    isProductVideo: Boolean = false,
    productThumbnailPath: String = "",
    remoteFallbackPathPrefix: String = "",
    onImageClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    mainOverlayContent: (@Composable BoxScope.() -> Unit)? = null,
) {
    val orderedItems = remember(filenames, attachments, isProductVideo, productThumbnailPath) {
        val raw = mutableListOf<FeedMosaicItem>()
        if (isProductVideo && filenames.isNotEmpty()) {
            raw.add(FeedMosaicItem.LegacyVideo(filenames.first(), productThumbnailPath))
            filenames.drop(1).forEachIndexed { offset, fn ->
                raw.add(FeedMosaicItem.Photo(fn, offset + 1))
            }
        } else {
            filenames.forEachIndexed { idx, fn ->
                raw.add(FeedMosaicItem.Photo(fn, idx))
            }
        }
        attachments.forEach { att ->
            raw.add(
                FeedMosaicItem.Attachment(
                    attachment = att,
                    mediaType = detectSmartMediaType(att.fileName, att.mimeType),
                ),
            )
        }
        val firstVideoIdx = raw.indexOfFirst {
            it is FeedMosaicItem.LegacyVideo ||
                (it is FeedMosaicItem.Attachment && it.mediaType == SmartMediaType.VIDEO)
        }
        if (firstVideoIdx > 0) {
            val promoted = raw.removeAt(firstVideoIdx)
            raw.add(0, promoted)
        }
        raw
    }

    if (orderedItems.isEmpty()) return

    var previewAttachment by remember { mutableStateOf<PublishFileAttachment?>(null) }
    var showOverflowDialog by remember { mutableStateOf(false) }

    if (previewAttachment != null) {
        val att = previewAttachment!!
        Dialog(
            onDismissRequest = { previewAttachment = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = att.fileName.ifBlank { tr("Ficheiro") },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { previewAttachment = null }) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = tr("Fechar pré-visualização"),
                            )
                        }
                    }
                    PublishAttachmentFeedCard(
                        attachment = att,
                        accentColor = accentColor,
                        repository = repository,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }

    if (showOverflowDialog) {
        val overflowItems = orderedItems.drop(3)
        Dialog(
            onDismissRequest = { showOverflowDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(480.dp)
                    .padding(horizontal = 16.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = trFormat("Mais ficheiros (%d)", overflowItems.size),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                        IconButton(onClick = { showOverflowDialog = false }) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = tr("Fechar lista de ficheiros"),
                            )
                        }
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        overflowItems.forEach { item ->
                            when (item) {
                                is FeedMosaicItem.Photo -> {
                                    MosaicTile(
                                        filename = item.filename,
                                        repository = repository,
                                        contentDescription = contentDescription,
                                        remoteFallbackPathPrefix = remoteFallbackPathPrefix,
                                        onClick = {
                                            showOverflowDialog = false
                                            onImageClick(item.photoIndex)
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(180.dp),
                                    )
                                }
                                is FeedMosaicItem.LegacyVideo -> {
                                    SmartMediaView(
                                        mediaUrlOrFilename = item.filename,
                                        repository = repository,
                                        thumbnailPath = item.thumbnailPath,
                                        mimeType = "video/mp4",
                                        displayFileName = contentDescription.ifBlank { tr("Vídeo Konexão") },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                is FeedMosaicItem.Attachment -> {
                                    PublishAttachmentFeedCard(
                                        attachment = item.attachment,
                                        accentColor = accentColor,
                                        repository = repository,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val first = orderedItems.first()
    val hasVisualMain = first is FeedMosaicItem.Photo ||
        first is FeedMosaicItem.LegacyVideo ||
        (first is FeedMosaicItem.Attachment && first.mediaType == SmartMediaType.VIDEO)

    if (!hasVisualMain) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            orderedItems.forEach { item ->
                if (item is FeedMosaicItem.Attachment) {
                    PublishAttachmentFeedCard(
                        attachment = item.attachment,
                        accentColor = accentColor,
                        repository = repository,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        return
    }

    val mosaicModifier = modifier
        .fillMaxWidth()
        .padding(horizontal = 6.dp)
        .clip(RoundedCornerShape(12.dp))

    val handleLateralClick: (FeedMosaicItem) -> Unit = { item ->
        when (item) {
            is FeedMosaicItem.Photo -> onImageClick(item.photoIndex)
            is FeedMosaicItem.Attachment -> previewAttachment = item.attachment
            is FeedMosaicItem.LegacyVideo -> Unit
        }
    }

    val isMainVideo = first is FeedMosaicItem.LegacyVideo ||
        (first is FeedMosaicItem.Attachment && first.mediaType == SmartMediaType.VIDEO)

    val containerHeight = when (orderedItems.size) {
        1 -> if (isMainVideo) 225.dp else 220.dp
        2 -> if (isMainVideo) 225.dp else 220.dp
        3 -> 225.dp
        else -> 235.dp
    }

    val renderMainSlot: @Composable (Modifier) -> Unit = { slotMod ->
        when (first) {
            is FeedMosaicItem.Photo -> {
                MainMediaSlot(
                    filename = first.filename,
                    repository = repository,
                    contentDescription = contentDescription,
                    isVideo = false,
                    thumbnailPath = "",
                    remoteFallbackPathPrefix = remoteFallbackPathPrefix,
                    onClick = { onImageClick(first.photoIndex) },
                    modifier = slotMod,
                    mainOverlayContent = mainOverlayContent,
                )
            }
            is FeedMosaicItem.LegacyVideo -> {
                MainMediaSlot(
                    filename = first.filename,
                    repository = repository,
                    contentDescription = contentDescription,
                    isVideo = true,
                    thumbnailPath = first.thumbnailPath,
                    remoteFallbackPathPrefix = remoteFallbackPathPrefix,
                    onClick = {},
                    modifier = slotMod,
                    mainOverlayContent = mainOverlayContent,
                )
            }
            is FeedMosaicItem.Attachment -> {
                Box(modifier = slotMod) {
                    SmartMediaView(
                        mediaUrlOrFilename = first.attachment.url,
                        repository = repository,
                        thumbnailPath = first.attachment.thumbnailUrl,
                        mimeType = first.attachment.mimeType,
                        displayFileName = first.attachment.fileName,
                        fillContainerHeight = true,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("publish_attachment_card"),
                    )
                    mainOverlayContent?.invoke(this)
                }
            }
        }
    }

    if (orderedItems.size == 1) {
        Box(modifier = mosaicModifier.height(containerHeight)) {
            renderMainSlot(Modifier.fillMaxSize())
        }
    } else {
        val sideItems = orderedItems.drop(1).take(3)
        val extraCount = (orderedItems.size - 4).coerceAtLeast(0)
        Row(
            modifier = mosaicModifier.height(containerHeight),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            renderMainSlot(
                Modifier
                    .weight(0.82f)
                    .fillMaxHeight(),
            )
            Column(
                modifier = Modifier
                    .weight(0.18f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                sideItems.forEachIndexed { idx, item ->
                    val showMoreBadge = idx == sideItems.lastIndex && extraCount > 0
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    ) {
                        LateralMosaicTile(
                            item = item,
                            repository = repository,
                            contentDescription = contentDescription,
                            remoteFallbackPathPrefix = remoteFallbackPathPrefix,
                            onClick = {
                                if (showMoreBadge) showOverflowDialog = true else handleLateralClick(item)
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                        if (showMoreBadge) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.Black.copy(alpha = 0.55f))
                                    .clickable { showOverflowDialog = true },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "+$extraCount",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LateralMosaicTile(
    item: FeedMosaicItem,
    repository: ProductRepository,
    contentDescription: String,
    remoteFallbackPathPrefix: String = "",
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (item) {
        is FeedMosaicItem.Photo -> {
            MosaicTile(
                filename = item.filename,
                repository = repository,
                contentDescription = contentDescription,
                remoteFallbackPathPrefix = remoteFallbackPathPrefix,
                onClick = onClick,
                modifier = modifier,
            )
        }
        is FeedMosaicItem.LegacyVideo -> {
            LateralThumbnailBox(
                thumbPath = item.thumbnailPath,
                repository = repository,
                isVideo = true,
                label = tr("Vídeo"),
                remoteFallbackPathPrefix = remoteFallbackPathPrefix,
                onClick = onClick,
                modifier = modifier,
            )
        }
        is FeedMosaicItem.Attachment -> {
            when (item.mediaType) {
                SmartMediaType.VIDEO -> {
                    LateralThumbnailBox(
                        thumbPath = item.attachment.thumbnailUrl,
                        repository = repository,
                        isVideo = true,
                        label = tr("Vídeo"),
                        remoteFallbackPathPrefix = remoteFallbackPathPrefix,
                        onClick = onClick,
                        modifier = modifier,
                    )
                }
                SmartMediaType.PHOTO -> {
                    val photoData = item.attachment.thumbnailUrl.ifBlank { item.attachment.url }
                    MosaicTile(
                        filename = photoData,
                        repository = repository,
                        contentDescription = item.attachment.fileName.ifBlank { contentDescription },
                        remoteFallbackPathPrefix = remoteFallbackPathPrefix,
                        onClick = onClick,
                        modifier = modifier,
                    )
                }
                SmartMediaType.AUDIO -> {
                    LateralIconBox(
                        icon = Icons.Outlined.AudioFile,
                        label = tr("Áudio"),
                        onClick = onClick,
                        modifier = modifier,
                    )
                }
                else -> {
                    LateralIconBox(
                        icon = Icons.Outlined.Description,
                        label = tr("Doc"),
                        onClick = onClick,
                        modifier = modifier,
                    )
                }
            }
        }
    }
}

@Composable
private fun LateralThumbnailBox(
    thumbPath: String,
    repository: ProductRepository,
    isVideo: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    remoteFallbackPathPrefix: String = "",
) {
    val context = LocalContext.current
    val modelData = remember(thumbPath, remoteFallbackPathPrefix) {
        if (thumbPath.isBlank()) null else resolveImageModel(thumbPath, repository, remoteFallbackPathPrefix)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF1A1C24))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (modelData != null) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(modelData)
                    .crossfade(false)
                    .build(),
                contentDescription = label,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.25f)),
            )
        }
        if (isVideo) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.65f),
                modifier = Modifier.size(28.dp),
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Icon(
                        imageVector = Icons.Outlined.PlayArrow,
                        contentDescription = label,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun LateralIconBox(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(2.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
