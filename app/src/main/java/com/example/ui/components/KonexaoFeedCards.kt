package com.example.ui.components

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.AddReaction
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PersonRemove
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.LinkInteractionListener
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.BiVerificationStatus
import com.example.data.ConnectionStatus
import com.example.data.EmotionalCategory
import com.example.data.FeedType
import com.example.data.ProductEntity
import com.example.data.ProductMediaType
import com.example.data.ProductRepository
import com.example.data.ReactionEmojis
import com.example.data.SellerProfileEntity
import com.example.data.SocialFeedPostEntity
import com.example.data.SponsorScope
import com.example.i18n.AppI18n
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.tr
import com.example.i18n.trBadge
import com.example.i18n.trDynamic
import com.example.i18n.trFormat
import com.example.ui.theme.LocalKonexaoThemeGradient
import com.example.ui.theme.iosTabular
import com.example.util.FormatUtils
import com.example.util.PublishAttachmentCodec
import com.example.util.PublishFileAttachment
import com.example.util.ShareHelper
import kotlinx.coroutines.launch
import java.util.Locale

enum class AuthorAccountTier {
    BASIC,
    VERIFIED,
    COMPANY,
    COMPANY_VERIFIED,
    EDITORIAL_AI,
}

fun inferAuthorAccountTier(
    badge: String,
    isVerified: Boolean,
    isSeed: Boolean = false,
    remoteProfile: SellerProfileEntity? = null,
): AuthorAccountTier {
    if (isSeed) return AuthorAccountTier.VERIFIED
    if (remoteProfile != null) {
        return when {
            remoteProfile.isCompanyAccount() && remoteProfile.isVerifiedSeller() -> AuthorAccountTier.COMPANY_VERIFIED
            remoteProfile.isCompanyAccount() -> AuthorAccountTier.COMPANY
            remoteProfile.isVerifiedSeller() -> AuthorAccountTier.VERIFIED
            else -> AuthorAccountTier.BASIC
        }
    }
    val hasCompanyBadge = badge.contains("Empresa", ignoreCase = true) ||
        badge.contains("Loja", ignoreCase = true)
    val hasVerifiedBadge = isVerified || badge.contains("Verificad", ignoreCase = true)
    return when {
        hasCompanyBadge && hasVerifiedBadge -> AuthorAccountTier.COMPANY_VERIFIED
        hasCompanyBadge -> AuthorAccountTier.COMPANY
        hasVerifiedBadge -> AuthorAccountTier.VERIFIED
        else -> AuthorAccountTier.BASIC
    }
}

data class AuthorProfileSheetData(
    val name: String,
    val location: String,
    val badge: String,
    val avatarPath: String,
    val accountTier: AuthorAccountTier = AuthorAccountTier.BASIC,
    val isVerified: Boolean,
    val companyNif: String = "",
    val bio: String = "",
    val maritalStatus: String = "",
    val sourceArea: String = "",
    val lookupDeviceId: String = "",
    val lookupContact: String = "",
    val postsCount: Int,
    val totalViews: Int,
    val totalReactions: Int = 0,
    val connectionsCount: Int = 0,
    val isConnected: Boolean = false,
    val connectionStatus: String? = if (isConnected) ConnectionStatus.ACCEPTED else null,
    val isOnline: Boolean = false,
    val isSeed: Boolean = false,
    val isSelf: Boolean = false,
    val onConnect: ((Boolean) -> Unit) -> Unit,
    val onAcceptIncoming: (() -> Unit)? = null,
    val onCancelRequest: (() -> Unit)? = null,
    val onDisconnect: (() -> Unit)? = null,
    val onUnfollowAgent: () -> Unit = {},
    val onStartChat: () -> Unit,
)

fun isAuthorPresentOnline(
    onlineAuthorKeys: Set<String>,
    authorDeviceId: String = "",
    authorName: String = "",
    authorContact: String = "",
    isSeed: Boolean = false,
    isSelf: Boolean = false,
    isLocalDeviceOnline: Boolean = false,
): Boolean {
    if (isSeed) return false
    if (isSelf) return isLocalDeviceOnline
    if (onlineAuthorKeys.isEmpty()) return false
    val cleanId = authorDeviceId.trim().lowercase()
    if (cleanId.isNotBlank() && cleanId in onlineAuthorKeys) return true
    val cleanName = authorName.trim().lowercase()
    if (cleanName.isNotBlank() && "name:$cleanName" in onlineAuthorKeys) return true
    val phoneDigits = authorContact.filter { it.isDigit() }
    if (phoneDigits.length >= 9 && "phone:${phoneDigits.takeLast(9)}" in onlineAuthorKeys) return true
    return false
}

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

private fun resolveImageModel(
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
private fun KonexaoUnifiedMediaMosaic(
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

/**
 * Cartão do Mercado (base visual clássica + mosaico de fotos):
 * - Cabeçalho: Avatar + Nome (toque abre Perfil do Autor) | Categoria/Destaque | Localização + Alcances/Horas
 * - Mosaico de Fotos
 * - Preço em Kz + Negociável + Título + Descrição expansível
 * - Rodapé: 💬 | Contactar + Conversar | ❤️ 🔥 Guardar/Denunciar
 */
@Composable
fun ProductSocialCard(
    product: ProductEntity,
    repository: ProductRepository,
    isOwner: Boolean = false,
    showManagementMenu: Boolean = false,
    isSaved: Boolean = false,
    isAuthorOnline: Boolean = false,
    currentInviteCode: String = "",
    onClick: (() -> Unit)? = null,
    onAuthorClick: () -> Unit = {},
    onToggleLike: () -> Unit = {},
    onToggleFire: () -> Unit = {},
    onSelectReaction: (String) -> Unit = { emoji ->
        if (emoji == "🔥") onToggleFire() else onToggleLike()
    },
    onOpenComments: () -> Unit,
    onOpenContact: () -> Unit,
    onRenewProduct: () -> Unit,
    onToggleSave: () -> Unit = {},
    onReportProduct: () -> Unit = {},
    onEditProduct: (() -> Unit)? = null,
    onDeleteProduct: (() -> Unit)? = null,
    onSponsorProduct: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val currentLanguage = LocalAppLanguage.current
    val clipboardManager = LocalClipboardManager.current
    val filenames = product.mediaFilenames()
    val parsedDescription = remember(product.description) {
        PublishAttachmentCodec.extract(product.description)
    }
    val attachments = parsedDescription.attachments
    val hasAnyVideo = remember(product.mediaType, filenames, attachments) {
        (product.mediaTypeEnum() == ProductMediaType.VIDEO && filenames.isNotEmpty()) ||
            attachments.any { detectSmartMediaType(it.fileName, it.mimeType) == SmartMediaType.VIDEO }
    }
    val isSponsored = product.isSponsorActive()
    val isExpired = product.isExpired()
    val remainingHours = product.remainingHours()
    val warmGoldBorder = MaterialTheme.colorScheme.secondary
    val sponsorAmber = Color(0xFFC88A1E)
    val reactionCounts = remember(product.reactionsJson, product.likesCount, product.firesCount) {
        product.effectiveReactionCounts()
    }
    val totalReactions = remember(reactionCounts) { reactionCounts.values.sum() }
    val userReactionEmoji = remember(product.userReactionEmoji, product.userLiked, product.userFired) {
        product.effectiveUserReaction()
    }

    var showMoreMenu by remember { mutableStateOf(false) }
    var lastMoreMenuDismissMs by remember { mutableStateOf(0L) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showStatsSheet by remember { mutableStateOf(false) }

    BackHandler(enabled = showMoreMenu) {
        showMoreMenu = false
        lastMoreMenuDismissMs = SystemClock.uptimeMillis()
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(tr("Tens a certeza que queres eliminar?")) },
            text = { Text(trFormat("Esta ação remove o anúncio \"%s\" e os ficheiros associados.", product.title)) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteProduct?.invoke()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Text(tr("Eliminar"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(tr("Cancelar"))
                }
            },
        )
    }

    if (showStatsSheet) {
        val regionStats = remember(product.regionReachJson, product.originProvince, product.viewsCount) {
            product.regionReachMap().ifEmpty {
                mapOf(product.originProvince.ifBlank { "Luanda" } to product.viewsCount)
            }
        }
        PostStatisticsBottomSheet(
            postId = product.id,
            title = product.title,
            viewsCount = product.viewsCount,
            commentsCount = product.commentsCount,
            reactionsCount = totalReactions,
            repository = repository,
            regionStats = regionStats,
            onDismiss = { showStatsSheet = false },
        )
    }

    val isDark = isSystemInDarkTheme()
    val cardShape = RoundedCornerShape(14.dp)
    val themeGradientColors = LocalKonexaoThemeGradient.current
    val solarGradient = Brush.horizontalGradient(themeGradientColors)
    Card(
        shape = cardShape,
        colors = CardDefaults.cardColors(
            containerColor = if (isSponsored) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.18f)
            } else {
                MaterialTheme.colorScheme.surface
            },
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 1.dp,
                shape = cardShape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = 0.08f),
                spotColor = Color.Black.copy(alpha = 0.12f),
            )
            .border(
                width = if (isSponsored) 1.2.dp else 0.75.dp,
                color = if (isSponsored) themeGradientColors.first().copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                shape = cardShape,
            )
            .clip(cardShape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                },
            )
            .testTag("product_card_${product.id}"),
    ) {
        Column {
            if (isSponsored) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(solarGradient),
                )
            }
            // 1. Cabeçalho (Avatar à esquerda | Nome + Tipo + Localização + ⚡ + Conexões)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val initial = product.sellerName.firstOrNull()?.uppercaseChar()?.toString() ?: "V"
                val avatarFile = remember(product.sellerAvatarPath) {
                    repository.resolveMediaFile(product.sellerAvatarPath)?.takeIf { it.exists() }
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clickable(onClick = onAuthorClick),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                    ) {
                        if (avatarFile != null) {
                            AsyncImage(
                                model = ImageRequest.Builder(context).data(avatarFile).crossfade(false).build(),
                                contentDescription = trFormat("Perfil de %s", product.sellerName),
                                contentScale = ContentScale.Crop,
                                alignment = Alignment.TopCenter,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = initial,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                    }
                    if (isAuthorOnline) {
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .align(Alignment.BottomEnd)
                                .clip(CircleShape)
                                .background(Color(0xFF22C55E))
                                .border(1.8.dp, MaterialTheme.colorScheme.surface, CircleShape)
                                .testTag("product_author_online_dot_${product.id}"),
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    // Linha superior: Nome + Verificado à esquerda | Tipo de conta à direita
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(onClick = onAuthorClick),
                        ) {
                            Text(
                                text = product.sellerName.ifBlank { tr("Vendedor Konexão") },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (product.sellerVerified) {
                                Icon(
                                    imageVector = Icons.Filled.Verified,
                                    contentDescription = tr("Vendedor Verificado"),
                                    tint = Color(0xFF1E88E5),
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }

                        val isStore = product.isStoreAuthor()
                        val tierLabel = if (isStore) tr("Loja Oficial") else tr("Membro")
                        val tierBg = if (isStore) {
                            Color(0xFFD97706).copy(alpha = 0.16f)
                        } else {
                            Color(0xFF1E88E5).copy(alpha = 0.14f)
                        }
                        val tierColor = if (isStore) {
                            Color(0xFFB45309)
                        } else {
                            Color(0xFF1565C0)
                        }

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = tierBg,
                        ) {
                            Text(
                                text = tierLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                ),
                                color = tierColor,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }

                    // Linha inferior: Localização à esquerda | ⚡ Flash no meio (se patrocinado) | Conexões à direita
                    val connLabel = if (product.authorConnectionsCount == 1) {
                        tr("1 conexão")
                    } else {
                        trFormat("%d conexões", product.authorConnectionsCount)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier
                                .widthIn(max = 124.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(onClick = onAuthorClick),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(11.dp),
                            )
                            Text(
                                text = "${product.originMunicipality}, ${product.originProvince}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        if (isSponsored) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = sponsorAmber.copy(alpha = 0.16f),
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .testTag("product_sponsored_flash_${product.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Bolt,
                                    contentDescription = tr("Patrocinado"),
                                    tint = sponsorAmber,
                                    modifier = Modifier
                                        .padding(horizontal = 5.dp, vertical = 2.dp)
                                        .size(13.dp),
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.widthIn(max = 115.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Group,
                                contentDescription = tr("Conexões do anunciante"),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(11.dp),
                            )
                            Text(
                                text = when {
                                    isOwner && isExpired -> "${tr("Expirado")} • $connLabel"
                                    isOwner -> "⏳ ${remainingHours}h • $connLabel"
                                    else -> connLabel
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = if (isOwner && isExpired) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            var fullScreenIndex by remember { mutableStateOf<Int?>(null) }
            if (fullScreenIndex != null) {
                FullScreenImageViewer(
                    filenames = filenames,
                    initialIndex = fullScreenIndex!!,
                    repository = repository,
                    remoteFallbackPathPrefix = "products/${product.id}",
                ) {
                    fullScreenIndex = null
                }
            }

            // 2. Mosaico de Fotos / Vídeo / Cartão SmartMedia no lugar da imagem principal
            val dayMinuteBucket = System.currentTimeMillis() / 60_000L
            val formattedTime = remember(product.createdAt, dayMinuteBucket, currentLanguage) {
                FormatUtils.formatPublicationDateTime(product.createdAt, language = currentLanguage)
            }
            val formattedPrice = remember(product.priceKwanza, product.priceOnRequest, currentLanguage) {
                FormatUtils.formatPrice(product.priceKwanza, product.priceOnRequest, language = currentLanguage)
            }
            val mainMediaOverlay: @Composable BoxScope.() -> Unit = {
                // Hora da publicação na margem superior da imagem principal
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.62f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = tr("Hora da publicação"),
                            tint = Color.White,
                            modifier = Modifier.size(11.dp),
                        )
                        Text(
                            text = formattedTime,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.sp,
                            ).iosTabular(),
                            color = Color.White,
                        )
                    }
                }

                // Preço + Negociável na margem inferior da imagem principal
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.78f),
                                ),
                            ),
                        )
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = formattedPrice,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.sp,
                            ).iosTabular(),
                            color = Color(0xFFFBBF24),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (product.isNegotiable) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFF1F4E3D).copy(alpha = 0.92f),
                            ) {
                                Text(
                                    text = tr("Negociável"),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 10.sp,
                                    ),
                                    color = Color(0xFFD1FAE5),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        } else if (!product.priceOnRequest && product.priceKwanza > 0L) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFF1F212B).copy(alpha = 0.88f),
                            ) {
                                Text(
                                    text = tr("Não negociável"),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 10.sp,
                                    ),
                                    color = Color(0xFFF6F7FA),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (filenames.isNotEmpty() || attachments.isNotEmpty()) {
                KonexaoUnifiedMediaMosaic(
                    filenames = filenames,
                    attachments = attachments,
                    repository = repository,
                    contentDescription = product.title,
                    accentColor = warmGoldBorder,
                    isProductVideo = product.mediaTypeEnum() == ProductMediaType.VIDEO,
                    productThumbnailPath = product.thumbnailPath,
                    remoteFallbackPathPrefix = "products/${product.id}",
                    onImageClick = { idx -> fullScreenIndex = idx },
                    mainOverlayContent = mainMediaOverlay,
                )
            }

            // 3. Título, fallback sem imagem principal e Descrição (tocar no título ou no texto expande a descrição)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (filenames.isEmpty() && !hasAnyVideo) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = formattedPrice,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold).iosTabular(),
                            color = warmGoldBorder,
                        )
                        if (product.isNegotiable) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFF1F4E3D),
                            ) {
                                Text(
                                    text = tr("Negociável"),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color(0xFFD1FAE5),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        } else if (!product.priceOnRequest && product.priceKwanza > 0L) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                            ) {
                                Text(
                                    text = tr("Não negociável"),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Text(
                                text = formattedTime,
                                style = MaterialTheme.typography.labelSmall.iosTabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                if (product.isWantedRequest()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = tr("Procura"),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }

                ExpandableTextWithCopyTranslate(
                    title = product.title,
                    text = product.description,
                    repository = repository,
                    titleStyle = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                    ),
                    linkColor = warmGoldBorder,
                    showAttachmentsInline = false,
                    onOpenDetails = onClick,
                )

                if (isExpired && isOwner) {
                    OutlinedButton(
                        onClick = onRenewProduct,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tr("Renovar anúncio por mais 48 horas"))
                    }
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                thickness = 0.5.dp,
            )

            // 4. Rodapé do Mercado: [👁] à esquerda | [Comentar/Comentários] [Contactar] no centro | [Reagir/Reações + total] à direita
            val commentButtonLabel = if (product.commentsCount > 0) {
                trFormat("Comentários (%d)", product.commentsCount)
            } else {
                tr("Comentar")
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Canto esquerdo da margem inferior: Visualizações (👁) sempre visível
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .padding(end = 5.dp)
                        .testTag("product_views_${product.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Visibility,
                        contentDescription = tr("Alcances desta publicação"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "${product.viewsCount}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                        ).iosTabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }

                // Centro: Comentar/Comentários + Contactar centralizados na margem inferior
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                ) {
                    OutlinedButton(
                        onClick = onOpenComments,
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("open_comments_button_${product.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChatBubbleOutline,
                            contentDescription = commentButtonLabel,
                            modifier = Modifier.size(12.dp),
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = commentButtonLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.5.sp,
                            ),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Button(
                        onClick = onOpenContact,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFE8C4AE),
                            contentColor = Color(0xFF2B1B12),
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("contact_button_${product.id}"),
                    ) {
                        Icon(Icons.Outlined.Phone, contentDescription = null, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = tr("Contactar"),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp,
                            ),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }

                // Direita: Botão único Reagir/Reações + total + Menu 3 pontos na margem inferior
                KonexaoCardReactionTrigger(
                    itemId = product.id,
                    totalReactions = totalReactions,
                    userReactionEmoji = userReactionEmoji,
                    reactionCounts = reactionCounts,
                    onSelectEmoji = onSelectReaction,
                    testTagPrefix = "product",
                )

                Box {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable {
                                val now = SystemClock.uptimeMillis()
                                if (showMoreMenu) {
                                    showMoreMenu = false
                                    lastMoreMenuDismissMs = now
                                } else if (now - lastMoreMenuDismissMs > 80L) {
                                    showMoreMenu = true
                                }
                            }
                            .testTag("more_options_${product.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = tr("Mais opções"),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    DropdownMenu(
                        expanded = showMoreMenu,
                        onDismissRequest = {
                            showMoreMenu = false
                            lastMoreMenuDismissMs = SystemClock.uptimeMillis()
                        },
                        properties = PopupProperties(
                            focusable = true,
                            dismissOnBackPress = true,
                            dismissOnClickOutside = true,
                        ),
                    ) {
                        if (showManagementMenu && isOwner) {
                            if (onEditProduct != null) {
                                DropdownMenuItem(
                                    text = { Text("✏️ ${tr("Editar")}") },
                                    leadingIcon = {
                                        Icon(imageVector = Icons.Outlined.Edit, contentDescription = null)
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        onEditProduct()
                                    },
                                    modifier = Modifier.testTag("edit_product_${product.id}"),
                                )
                            }
                            if (onDeleteProduct != null) {
                                DropdownMenuItem(
                                    text = { Text("🗑️ ${tr("Eliminar")}", color = MaterialTheme.colorScheme.error) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                        )
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        showDeleteConfirm = true
                                    },
                                    modifier = Modifier.testTag("delete_product_${product.id}"),
                                )
                            }
                            if (onSponsorProduct != null) {
                                DropdownMenuItem(
                                    text = { Text("⚡ ${tr("Patrocinar")}") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.Bolt,
                                            contentDescription = null,
                                            tint = sponsorAmber,
                                        )
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        onSponsorProduct()
                                    },
                                    modifier = Modifier.testTag("sponsor_product_${product.id}"),
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("🔗 ${tr("Partilhar")}") },
                                leadingIcon = {
                                    Icon(imageVector = Icons.Outlined.Share, contentDescription = null)
                                },
                                onClick = {
                                    showMoreMenu = false
                                    val shareUrl = ShareHelper.buildPostShareUrl(currentInviteCode, product.id, isProduct = true)
                                    clipboardManager.setText(AnnotatedString(shareUrl))
                                    Toast.makeText(context, AppI18n.get("Link copiado! A partilhar...", currentLanguage), Toast.LENGTH_SHORT).show()
                                    ShareHelper.sharePostLink(context, product.title, shareUrl)
                                },
                                modifier = Modifier.testTag("share_product_${product.id}"),
                            )
                            DropdownMenuItem(
                                text = { Text("📊 ${tr("Estatísticas")}") },
                                leadingIcon = {
                                    Icon(imageVector = Icons.Outlined.BarChart, contentDescription = null)
                                },
                                onClick = {
                                    showMoreMenu = false
                                    showStatsSheet = true
                                },
                                modifier = Modifier.testTag("stats_product_${product.id}"),
                            )
                        } else {
                            DropdownMenuItem(
                                text = {
                                    Text(if (isSaved) tr("Remover dos guardados") else tr("Guardar"))
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                        contentDescription = null,
                                        tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    )
                                },
                                onClick = {
                                    showMoreMenu = false
                                    onToggleSave()
                                },
                                modifier = Modifier.testTag("save_product_${product.id}"),
                            )
                            DropdownMenuItem(
                                text = { Text("🔗 ${tr("Partilhar")}") },
                                leadingIcon = {
                                    Icon(imageVector = Icons.Outlined.Share, contentDescription = null)
                                },
                                onClick = {
                                    showMoreMenu = false
                                    val shareUrl = ShareHelper.buildPostShareUrl(currentInviteCode, product.id, isProduct = true)
                                    clipboardManager.setText(AnnotatedString(shareUrl))
                                    Toast.makeText(context, AppI18n.get("Link copiado! A partilhar...", currentLanguage), Toast.LENGTH_SHORT).show()
                                    ShareHelper.sharePostLink(context, product.title, shareUrl)
                                },
                                modifier = Modifier.testTag("share_product_${product.id}"),
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = tr("Denunciar"),
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Flag,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                },
                                onClick = {
                                    showMoreMenu = false
                                    onReportProduct()
                                },
                                modifier = Modifier.testTag("report_product_${product.id}"),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Cartão unificado para Comunidade e Mundo (mesma estrutura limpa do cartão do Mercado + mosaico de fotos).
 * O botão Conectar e o Chat (desbloqueado após conexão) ficam no Perfil do Autor ao tocar no cabeçalho do autor.
 */
@Composable
fun UnifiedSocialCard(
    post: SocialFeedPostEntity,
    repository: ProductRepository,
    isSaved: Boolean = false,
    isOwner: Boolean = false,
    isAuthorOnline: Boolean = false,
    showManagementMenu: Boolean = false,
    currentInviteCode: String = "",
    onAuthorClick: () -> Unit,
    onToggleLike: () -> Unit = {},
    onToggleDislike: () -> Unit = {},
    onSelectReaction: (String) -> Unit = { emoji ->
        if (emoji == "😢") onToggleDislike() else onToggleLike()
    },
    onOpenComments: () -> Unit,
    onToggleSave: () -> Unit,
    onReportPost: () -> Unit,
    onOpenDetails: (() -> Unit)? = null,
    onEditPost: (() -> Unit)? = null,
    onDeletePost: (() -> Unit)? = null,
    onSponsorPost: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val currentLanguage = LocalAppLanguage.current
    val clipboardManager = LocalClipboardManager.current
    val filenames = post.mediaFilenames()
    val parsedDescription = remember(post.description) {
        PublishAttachmentCodec.extract(post.description)
    }
    val attachments = parsedDescription.attachments
    val hasAnyVideo = remember(attachments) {
        attachments.any { detectSmartMediaType(it.fileName, it.mimeType) == SmartMediaType.VIDEO }
    }
    val isMundo = post.feedType == FeedType.MUNDO
    val isSponsored = post.isSponsorActive()
    val warmGoldBorder = MaterialTheme.colorScheme.secondary
    val sponsorAmber = Color(0xFFC88A1E)
    val reactionCounts = remember(post.reactionsJson, post.likesCount, post.dislikesCount) {
        post.effectiveReactionCounts()
    }
    val totalReactions = remember(reactionCounts) { reactionCounts.values.sum() }
    val userReactionEmoji = remember(post.userReactionEmoji, post.userLiked, post.userDisliked) {
        post.effectiveUserReaction()
    }

    var showMoreMenu by remember { mutableStateOf(false) }
    var lastMoreMenuDismissMs by remember { mutableStateOf(0L) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showStatsSheet by remember { mutableStateOf(false) }

    BackHandler(enabled = showMoreMenu) {
        showMoreMenu = false
        lastMoreMenuDismissMs = SystemClock.uptimeMillis()
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(tr("Tens a certeza que queres eliminar?")) },
            text = { Text(tr("Esta ação remove esta publicação e os ficheiros associados.")) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeletePost?.invoke()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Text(tr("Eliminar"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(tr("Cancelar"))
                }
            },
        )
    }

    if (showStatsSheet) {
        val parsedForStats = remember(post.description) { PublishAttachmentCodec.extract(post.description) }
        val statsTitle = remember(post.title, parsedForStats, post.authorName) {
            PublishAttachmentCodec.cleanTitleIfAutoAttachment(post.title, parsedForStats)
                .ifBlank { post.authorName }
        }
        val provinceStats = remember(post.authorLocation, post.viewsCount) {
            val prov = post.authorLocation.substringAfterLast(',').trim().ifBlank { "Angola" }
            mapOf(prov to post.viewsCount)
        }
        PostStatisticsBottomSheet(
            postId = post.id,
            title = statsTitle,
            viewsCount = post.viewsCount,
            commentsCount = post.commentsCount,
            reactionsCount = totalReactions,
            repository = repository,
            regionStats = provinceStats,
            onDismiss = { showStatsSheet = false },
        )
    }

    val categoryColor = when (post.emotionalCategory.lowercase()) {
        EmotionalCategory.HUMOR -> Color(0xFFD97706)
        EmotionalCategory.ALERTA -> Color(0xFFDC2626)
        EmotionalCategory.DEBATE -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.secondary
    }

    val isDark = isSystemInDarkTheme()
    val cardShape = RoundedCornerShape(14.dp)
    val themeGradientColors = LocalKonexaoThemeGradient.current
    val solarGradient = Brush.horizontalGradient(themeGradientColors)
    Card(
        shape = cardShape,
        colors = CardDefaults.cardColors(
            containerColor = if (isSponsored) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.18f)
            } else {
                MaterialTheme.colorScheme.surface
            },
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 1.dp,
                shape = cardShape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = 0.08f),
                spotColor = Color.Black.copy(alpha = 0.12f),
            )
            .border(
                width = if (isSponsored) 1.2.dp else 0.75.dp,
                color = if (isSponsored) themeGradientColors.first().copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                shape = cardShape,
            )
            .clip(cardShape)
            .then(
                if (onOpenDetails != null) {
                    Modifier.clickable(onClick = onOpenDetails)
                } else {
                    Modifier
                },
            )
            .testTag("social_post_card_${post.id}"),
    ) {
        Column {
            if (isSponsored) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(solarGradient),
                )
            }
            // 1. Cabeçalho (Avatar à esquerda | Nome + Tipo + Localização + ⚡ + Conexões)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val avatarFile = remember(post.authorAvatar) {
                    repository.resolveMediaFile(post.authorAvatar)?.takeIf { it.exists() }
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clickable(onClick = onAuthorClick),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                    ) {
                        if (avatarFile != null) {
                            AsyncImage(
                                model = ImageRequest.Builder(context).data(avatarFile).crossfade(false).build(),
                                contentDescription = trFormat("Perfil de %s", post.authorName),
                                contentScale = ContentScale.Crop,
                                alignment = Alignment.TopCenter,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = post.authorName.firstOrNull()?.uppercaseChar()?.toString() ?: "A",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                    }
                    if (isAuthorOnline) {
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .align(Alignment.BottomEnd)
                                .clip(CircleShape)
                                .background(Color(0xFF22C55E))
                                .border(1.8.dp, MaterialTheme.colorScheme.surface, CircleShape)
                                .testTag("social_author_online_dot_${post.id}"),
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    val isCompany = post.authorBadge.contains("Empresa", ignoreCase = true)
                    val isStore = !isCompany && (post.isStoreAuthor() || post.authorBadge.contains("Loja", ignoreCase = true))
                    val isVerified = !isCompany && !isStore && (post.authorBadge.contains("Verificado", ignoreCase = true) || post.isSeed)
                    val isVerifiedOrCompany = isCompany || isStore || isVerified

                    val tierLabel = when {
                        post.authorBadge.isNotBlank() -> trBadge(post.authorBadge)
                        isCompany -> tr("Empresa")
                        isStore -> tr("Loja Oficial")
                        isVerified -> tr("Verificado")
                        else -> tr("Básico")
                    }

                    // Linha superior: Nome + Verificado à esquerda | A enviar + Tipo de conta à direita
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(onClick = onAuthorClick),
                        ) {
                            Text(
                                text = post.authorName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (isVerifiedOrCompany) {
                                Icon(
                                    imageVector = Icons.Filled.Verified,
                                    contentDescription = tr("Verificado"),
                                    tint = when {
                                        isCompany -> Color(0xFFD97706)
                                        isStore -> Color(0xFF059669)
                                        else -> Color(0xFF1E88E5)
                                    },
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (post.syncStatus == "PENDING_UPLOAD") {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFFD97706).copy(alpha = 0.16f),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Schedule,
                                            contentDescription = tr("A enviar..."),
                                            tint = Color(0xFFD97706),
                                            modifier = Modifier.size(11.dp),
                                        )
                                        Text(
                                            text = tr("A enviar..."),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp,
                                            ),
                                            color = Color(0xFFD97706),
                                        )
                                    }
                                }
                            } else if (post.syncStatus == "FAILED") {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                                ) {
                                    Text(
                                        text = tr("Falhou"),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                        ),
                                        color = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = when {
                                    isCompany -> Color(0xFFF59E0B).copy(alpha = 0.18f)
                                    isStore -> Color(0xFF10B981).copy(alpha = 0.18f)
                                    isVerified -> Color(0xFF1E88E5).copy(alpha = 0.14f)
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                },
                            ) {
                                Text(
                                    text = tierLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                    ),
                                    color = when {
                                        isCompany -> Color(0xFFB45309)
                                        isStore -> Color(0xFF047857)
                                        isVerified -> Color(0xFF1565C0)
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }

                    // Linha inferior: Localização à esquerda | ⚡ Flash no meio (se patrocinado) | Conexões à direita
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier
                                .widthIn(max = 124.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(onClick = onAuthorClick),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(11.dp),
                            )
                            Text(
                                text = post.authorLocation.ifBlank { "Angola" },
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        if (isSponsored) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = sponsorAmber.copy(alpha = 0.16f),
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .testTag("social_sponsored_flash_${post.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Bolt,
                                    contentDescription = tr("Patrocinado"),
                                    tint = sponsorAmber,
                                    modifier = Modifier
                                        .padding(horizontal = 5.dp, vertical = 2.dp)
                                        .size(13.dp),
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.widthIn(max = 115.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Group,
                                contentDescription = tr("Conexões do autor"),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(11.dp),
                            )
                            Text(
                                text = if (post.authorConnectionsCount == 1) tr("1 conexão") else trFormat("%d conexões", post.authorConnectionsCount),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            var fullScreenIndex by remember { mutableStateOf<Int?>(null) }
            if (fullScreenIndex != null) {
                FullScreenImageViewer(
                    filenames = filenames,
                    initialIndex = fullScreenIndex!!,
                    repository = repository,
                    remoteFallbackPathPrefix = "social/${post.id}",
                ) {
                    fullScreenIndex = null
                }
            }

            val postDayMinuteBucket = System.currentTimeMillis() / 60_000L
            val postFormattedTime = remember(post.createdAt, postDayMinuteBucket, currentLanguage) {
                FormatUtils.formatPublicationDateTime(post.createdAt, language = currentLanguage)
            }
            val postMainOverlay: @Composable BoxScope.() -> Unit = {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.62f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = tr("Hora da publicação"),
                            tint = Color.White,
                            modifier = Modifier.size(11.dp),
                        )
                        Text(
                            text = postFormattedTime,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.sp,
                            ).iosTabular(),
                            color = Color.White,
                        )
                    }
                }
            }

            // 2. Mosaico unificado de Fotos / Vídeos / Anexos (vídeo sempre no espaço principal)
            if (filenames.isNotEmpty() || attachments.isNotEmpty()) {
                KonexaoUnifiedMediaMosaic(
                    filenames = filenames,
                    attachments = attachments,
                    repository = repository,
                    contentDescription = post.title,
                    accentColor = MaterialTheme.colorScheme.primary,
                    remoteFallbackPathPrefix = "social/${post.id}",
                    onImageClick = { idx -> fullScreenIndex = idx },
                    mainOverlayContent = postMainOverlay,
                )
            }

            // 3. Texto livre expansível (sem cabeçalho de título nos posts sociais)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                if (filenames.isEmpty() && !hasAnyVideo) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Text(
                                text = postFormattedTime,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }

                val fallbackLegacyText = remember(post.title, parsedDescription) {
                    PublishAttachmentCodec.cleanTitleIfAutoAttachment(post.title, parsedDescription)
                }
                val socialBodyText = when {
                    parsedDescription.cleanText.isNotBlank() -> post.description
                    fallbackLegacyText.isNotBlank() -> fallbackLegacyText
                    else -> post.description
                }

                if (parsedDescription.cleanText.isNotBlank() || fallbackLegacyText.isNotBlank()) {
                    ExpandableTextWithCopyTranslate(
                        title = "",
                        text = socialBodyText,
                        repository = repository,
                        linkColor = MaterialTheme.colorScheme.primary,
                        showAttachmentsInline = false,
                        onOpenDetails = onOpenDetails,
                    )
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                thickness = 0.5.dp,
            )

            // 4. Rodapé Comunidade/Mundo: [👁] à esquerda | [Comentar/Comentários] | [Reagir/Reações + total] à direita
            val commentButtonLabel = if (post.commentsCount > 0) {
                trFormat("Comentários (%d)", post.commentsCount)
            } else {
                tr("Comentar")
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .testTag("social_views_${post.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Visibility,
                        contentDescription = tr("Alcances desta publicação"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "${post.viewsCount}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                        ).iosTabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }

                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    OutlinedButton(
                        onClick = onOpenComments,
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("social_comments_${post.id}"),
                    ) {
                        Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = commentButtonLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 11.sp),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }

                KonexaoCardReactionTrigger(
                    itemId = post.id,
                    totalReactions = totalReactions,
                    userReactionEmoji = userReactionEmoji,
                    reactionCounts = reactionCounts,
                    onSelectEmoji = onSelectReaction,
                    testTagPrefix = "social",
                )

                Box {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable {
                                val now = SystemClock.uptimeMillis()
                                if (showMoreMenu) {
                                    showMoreMenu = false
                                    lastMoreMenuDismissMs = now
                                } else if (now - lastMoreMenuDismissMs > 80L) {
                                    showMoreMenu = true
                                }
                            }
                            .testTag("social_more_${post.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = tr("Mais opções"),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    DropdownMenu(
                        expanded = showMoreMenu,
                        onDismissRequest = {
                            showMoreMenu = false
                            lastMoreMenuDismissMs = SystemClock.uptimeMillis()
                        },
                        properties = PopupProperties(
                            focusable = true,
                            dismissOnBackPress = true,
                            dismissOnClickOutside = true,
                        ),
                    ) {
                        if (showManagementMenu && isOwner) {
                            if (onEditPost != null) {
                                DropdownMenuItem(
                                    text = { Text("✏️ ${tr("Editar")}") },
                                    leadingIcon = {
                                        Icon(imageVector = Icons.Outlined.Edit, contentDescription = null)
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        onEditPost()
                                    },
                                    modifier = Modifier.testTag("social_edit_${post.id}"),
                                )
                            }
                            if (onDeletePost != null) {
                                DropdownMenuItem(
                                    text = { Text("🗑️ ${tr("Eliminar")}", color = MaterialTheme.colorScheme.error) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                        )
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        showDeleteConfirm = true
                                    },
                                    modifier = Modifier.testTag("social_delete_${post.id}"),
                                )
                            }
                            if (!post.isSeed && onSponsorPost != null) {
                                DropdownMenuItem(
                                    text = { Text("⚡ ${tr("Patrocinar")}") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.Bolt,
                                            contentDescription = null,
                                            tint = sponsorAmber,
                                        )
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        onSponsorPost()
                                    },
                                    modifier = Modifier.testTag("social_sponsor_${post.id}"),
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("🔗 ${tr("Partilhar")}") },
                                leadingIcon = {
                                    Icon(imageVector = Icons.Outlined.Share, contentDescription = null)
                                },
                                onClick = {
                                    showMoreMenu = false
                                    val shareUrl = ShareHelper.buildPostShareUrl(currentInviteCode, post.id)
                                    clipboardManager.setText(AnnotatedString(shareUrl))
                                    Toast.makeText(context, AppI18n.get("Link copiado! A partilhar...", currentLanguage), Toast.LENGTH_SHORT).show()
                                    val parsedTitle = PublishAttachmentCodec.extract(post.description)
                                    val displayTitle = PublishAttachmentCodec.cleanTitleIfAutoAttachment(post.title, parsedTitle)
                                        .ifBlank { post.authorName }
                                    ShareHelper.sharePostLink(context, displayTitle, shareUrl)
                                },
                                modifier = Modifier.testTag("social_share_${post.id}"),
                            )
                            DropdownMenuItem(
                                text = { Text("📊 ${tr("Estatísticas")}") },
                                leadingIcon = {
                                    Icon(imageVector = Icons.Outlined.BarChart, contentDescription = null)
                                },
                                onClick = {
                                    showMoreMenu = false
                                    showStatsSheet = true
                                },
                                modifier = Modifier.testTag("social_stats_${post.id}"),
                            )
                        } else {
                            DropdownMenuItem(
                                text = {
                                    Text(if (isSaved) tr("Remover dos guardados") else tr("Guardar"))
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                        contentDescription = null,
                                        tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    )
                                },
                                onClick = {
                                    showMoreMenu = false
                                    onToggleSave()
                                },
                                modifier = Modifier.testTag("social_save_${post.id}"),
                            )
                            DropdownMenuItem(
                                text = { Text("🔗 ${tr("Partilhar")}") },
                                leadingIcon = {
                                    Icon(imageVector = Icons.Outlined.Share, contentDescription = null)
                                },
                                onClick = {
                                    showMoreMenu = false
                                    val shareUrl = ShareHelper.buildPostShareUrl(currentInviteCode, post.id)
                                    clipboardManager.setText(AnnotatedString(shareUrl))
                                    Toast.makeText(context, AppI18n.get("Link copiado! A partilhar...", currentLanguage), Toast.LENGTH_SHORT).show()
                                    val parsedTitle = PublishAttachmentCodec.extract(post.description)
                                    val displayTitle = PublishAttachmentCodec.cleanTitleIfAutoAttachment(post.title, parsedTitle)
                                        .ifBlank { post.authorName }
                                    ShareHelper.sharePostLink(context, displayTitle, shareUrl)
                                },
                                modifier = Modifier.testTag("social_share_${post.id}"),
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = tr("Denunciar"),
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Flag,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                },
                                onClick = {
                                    showMoreMenu = false
                                    onReportPost()
                                },
                                modifier = Modifier.testTag("social_report_${post.id}"),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KonexaoCardReactionTrigger(
    itemId: String,
    totalReactions: Int,
    userReactionEmoji: String,
    reactionCounts: Map<String, Int>,
    onSelectEmoji: (String) -> Unit,
    testTagPrefix: String,
) {
    var showEmojiPicker by remember { mutableStateOf(false) }
    var lastDismissMs by remember { mutableStateOf(0L) }
    val hasReacted = userReactionEmoji.isNotBlank()
    val buttonLabel = if (hasReacted) tr("Reações") else tr("Reagir")
    val density = LocalDensity.current
    val popupYOffset = with(density) { (-56).dp.roundToPx() }

    Box(contentAlignment = Alignment.Center) {
        Surface(
            onClick = {
                val now = SystemClock.uptimeMillis()
                if (showEmojiPicker) {
                    showEmojiPicker = false
                    lastDismissMs = now
                } else if (now - lastDismissMs > 80L) {
                    showEmojiPicker = true
                }
            },
            shape = RoundedCornerShape(999.dp),
            color = Color.Transparent,
            modifier = Modifier
                .height(48.dp)
                .testTag("${testTagPrefix}_react_button_$itemId"),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.padding(horizontal = 4.dp),
            ) {
                Box(
                    modifier = Modifier.size(18.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (hasReacted) {
                        Text(
                            text = userReactionEmoji,
                            fontSize = 13.sp,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.AddReaction,
                            contentDescription = buttonLabel,
                            tint = Color(0xFFD97706),
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
                Text(
                    text = buttonLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 10.5.sp,
                    ),
                    color = if (hasReacted) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    softWrap = false,
                )
                Text(
                    text = "$totalReactions",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                    ),
                    color = if (hasReacted) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                )
            }
        }

        if (showEmojiPicker) {
            Popup(
                alignment = Alignment.TopEnd,
                offset = IntOffset(0, popupYOffset),
                onDismissRequest = {
                    showEmojiPicker = false
                    lastDismissMs = SystemClock.uptimeMillis()
                },
                properties = PopupProperties(
                    focusable = true,
                    dismissOnBackPress = true,
                    dismissOnClickOutside = true,
                ),
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp,
                    shadowElevation = 10.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .testTag("${testTagPrefix}_reaction_popup_$itemId"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                    ) {
                        ReactionEmojis.all.forEach { emoji ->
                            val count = reactionCounts[emoji] ?: 0
                            val isSelected = userReactionEmoji == emoji
                            val scale = if (isSelected) 1.08f else 1f
                            Surface(
                                onClick = {
                                    showEmojiPicker = false
                                    onSelectEmoji(emoji)
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    Color.Transparent
                                },
                                modifier = Modifier
                                    .height(40.dp)
                                    .scale(scale)
                                    .testTag("${testTagPrefix}_emoji_${emoji}_$itemId"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier.padding(horizontal = 7.dp),
                                ) {
                                    Text(text = emoji, fontSize = 16.sp)
                                    Text(
                                        text = "$count",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                            fontSize = 11.sp,
                                        ),
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Perfil do Autor aberto a partir do cartão de publicação (Mercado, Comunidade, Mundo ou Detalhe).
 * Organizado por tipo de conta (Básico, Verificado, Empresa) e com Chat disponível apenas para conectados.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthorProfileBottomSheet(
    author: AuthorProfileSheetData,
    repository: ProductRepository,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showAvatarViewer by remember { mutableStateOf(false) }

    var remoteSeller by remember(author.name, author.lookupDeviceId, author.lookupContact) {
        mutableStateOf<SellerProfileEntity?>(null)
    }
    LaunchedEffect(author.name, author.lookupDeviceId, author.lookupContact, author.isSeed) {
        if (!author.isSeed && (author.lookupDeviceId.isNotBlank() || author.lookupContact.isNotBlank())) {
            remoteSeller = repository.fetchPublicAuthorProfile(
                deviceId = author.lookupDeviceId,
                contact = author.lookupContact,
            )
        }
    }

    var currentConnectionStatus by remember(author.name, author.connectionStatus, author.isConnected) {
        mutableStateOf(author.connectionStatus ?: if (author.isConnected) ConnectionStatus.ACCEPTED else null)
    }
    LaunchedEffect(author.connectionStatus, author.isConnected) {
        currentConnectionStatus = author.connectionStatus ?: if (author.isConnected) ConnectionStatus.ACCEPTED else null
    }

    val effectiveTier = remember(author, remoteSeller) {
        if (remoteSeller != null) {
            inferAuthorAccountTier(
                badge = author.badge,
                isVerified = author.isVerified,
                isSeed = author.isSeed,
                remoteProfile = remoteSeller,
            )
        } else {
            author.accountTier
        }
    }
    val effectiveVerified = author.isVerified ||
        remoteSeller?.isVerifiedSeller() == true ||
        effectiveTier == AuthorAccountTier.VERIFIED ||
        effectiveTier == AuthorAccountTier.COMPANY_VERIFIED
    val effectiveAvatarPath = remoteSeller?.avatarPath?.takeIf { it.isNotBlank() } ?: author.avatarPath
    val effectiveBio = remoteSeller?.bio?.takeIf { it.isNotBlank() } ?: author.bio
    val effectiveContact = remoteSeller?.contact?.takeIf { it.isNotBlank() } ?: author.lookupContact
    val effectiveLocation = remoteSeller?.let {
        listOf(it.originMunicipality, it.originProvince)
            .filter { p -> p.isNotBlank() }
            .joinToString(", ")
    }?.takeIf { it.isNotBlank() } ?: author.location
    val effectiveMaritalStatus = remoteSeller?.maritalStatus?.takeIf { it.isNotBlank() } ?: author.maritalStatus
    val effectiveNif = remoteSeller?.companyNif?.takeIf { it.isNotBlank() } ?: author.companyNif
    val isCommercialAuthor = effectiveTier == AuthorAccountTier.COMPANY ||
        effectiveTier == AuthorAccountTier.COMPANY_VERIFIED ||
        (remoteSeller?.isStoreAccount() == true)
    val isPersonalAccount = !author.isSeed && !isCommercialAuthor

    val avatarFile = remember(effectiveAvatarPath) {
        repository.resolveMediaFile(effectiveAvatarPath)?.takeIf { it.exists() }
    }

    if (showAvatarViewer && effectiveAvatarPath.isNotBlank()) {
        FullScreenImageViewer(
            filenames = listOf(effectiveAvatarPath),
            initialIndex = 0,
            repository = repository,
            remoteFallbackPathPrefix = "avatars",
            onDismiss = { showAvatarViewer = false },
        )
    }

    val verifiedBlue = Color(0xFF1E88E5)
    val companyGold = Color(0xFFD97706)
    val connectedGreen = Color(0xFF16A34A)

    val ringColor = when (effectiveTier) {
        AuthorAccountTier.COMPANY_VERIFIED,
        AuthorAccountTier.COMPANY,
        -> companyGold
        AuthorAccountTier.VERIFIED -> verifiedBlue
        AuthorAccountTier.EDITORIAL_AI -> MaterialTheme.colorScheme.secondary
        AuthorAccountTier.BASIC -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 1. Foto de perfil (com bolinha online na margem)
            Box(
                modifier = Modifier
                    .size(92.dp)
                    .clickable(enabled = avatarFile != null) {
                        if (avatarFile != null) showAvatarViewer = true
                    }
                    .testTag("author_sheet_avatar"),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .border(
                            width = 2.dp,
                            color = ringColor,
                            shape = CircleShape,
                        ),
                ) {
                    if (avatarFile != null) {
                        AsyncImage(
                            model = ImageRequest.Builder(context).data(avatarFile).crossfade(false).build(),
                            contentDescription = trFormat("Foto de perfil de %s", author.name),
                            contentScale = ContentScale.Crop,
                            alignment = Alignment.TopCenter,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = author.name.firstOrNull()?.uppercaseChar()?.toString() ?: "K",
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }
                if (author.isOnline) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .align(Alignment.BottomEnd)
                            .clip(CircleShape)
                            .background(Color(0xFF22C55E))
                            .border(2.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
                            .testTag("author_sheet_online_dot"),
                    )
                }
            }

            // 2. Nome (+ selo verificado)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = author.name,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    textAlign = TextAlign.Center,
                )
                if (effectiveVerified) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Filled.Verified,
                        contentDescription = tr("Conta Verificada"),
                        tint = verifiedBlue,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            // 3. Biografia
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("author_sheet_bio"),
            ) {
                Text(
                    text = effectiveBio.ifBlank { tr("Sem biografia definida.") },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (effectiveBio.isBlank()) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }

            // 4. Localização
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.testTag("author_sheet_location"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = effectiveLocation.ifBlank { "Angola" },
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                )
            }

            // 5. Contacto
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.testTag("author_sheet_contact"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Phone,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = effectiveContact.ifBlank { tr("Sem contacto") },
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                )
            }

            // 6. Estado Civil (apenas se for conta pessoal)
            if (isPersonalAccount) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.testTag("author_sheet_marital_status"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FavoriteBorder,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${tr("Estado civil:")} ${if (effectiveMaritalStatus.isBlank()) tr("Não informado") else tr(effectiveMaritalStatus)}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    )
                }
            }

            // 7. Conta Verificada
            when {
                effectiveVerified -> {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFFE3F2FD),
                        modifier = Modifier.testTag("author_sheet_verified_badge"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = null,
                                tint = verifiedBlue,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = if (isCommercialAuthor && effectiveNif.isNotBlank()) {
                                    trFormat("Conta Verificada ✓ • NIF %s", effectiveNif)
                                } else {
                                    tr("Conta Verificada ✓")
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF0D47A1),
                            )
                        }
                    }
                }

                remoteSeller?.biStatus == BiVerificationStatus.PENDING -> {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFFFFF3E0),
                        modifier = Modifier.testTag("author_sheet_verified_badge"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = Color(0xFFE65100),
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = tr("Verificação em análise"),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color(0xFFE65100),
                            )
                        }
                    }
                }

                else -> {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.testTag("author_sheet_verified_badge"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Badge,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = if (isCommercialAuthor && effectiveNif.isNotBlank()) {
                                    trFormat("Conta não verificada • NIF %s", effectiveNif)
                                } else {
                                    tr("Conta não verificada")
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // 8. Métricas de Atividade (Publicações, Conexões, Alcances, Reações)
            val effectiveConnectionsCount = maxOf(author.connectionsCount, remoteSeller?.connectionsCount ?: 0)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "${author.postsCount}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold).iosTabular(),
                        )
                        Text(
                            text = tr("Publicações"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "$effectiveConnectionsCount",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold).iosTabular(),
                        )
                        Text(
                            text = tr("Conexões"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "${author.totalViews}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold).iosTabular(),
                        )
                        Text(
                            text = tr("Alcances"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "${author.totalReactions}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold).iosTabular(),
                        )
                        Text(
                            text = tr("Reações"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }

            // 9. Acções: Conectar, Desconectar, Enviar Mensagem, Solicitação de Conexão Enviada
            when {
                author.isSelf -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = tr("Este é o teu perfil público visto por outros utilizadores."),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        )
                    }
                }

                currentConnectionStatus == ConnectionStatus.ACCEPTED -> {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = connectedGreen.copy(alpha = 0.14f),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = connectedGreen,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = tr("Conectado em Konexões"),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = connectedGreen,
                            )
                        }
                    }

                    if (!author.isSeed) {
                        Button(
                            onClick = {
                                onDismiss()
                                author.onStartChat()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("author_sheet_chat_button"),
                        ) {
                            Icon(Icons.Outlined.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isCommercialAuthor) tr("Enviar mensagem à Empresa") else tr("Enviar mensagem"),
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            if (author.isSeed) {
                                author.onUnfollowAgent()
                            } else {
                                author.onDisconnect?.invoke()
                            }
                            currentConnectionStatus = null
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("author_sheet_disconnect_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PersonRemove,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(tr("Desconectar"))
                    }
                }

                currentConnectionStatus == ConnectionStatus.PENDING_OUTGOING -> {
                    if (!author.isSeed && isCommercialAuthor) {
                        Button(
                            onClick = {
                                onDismiss()
                                author.onStartChat()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("author_sheet_commercial_chat_button"),
                        ) {
                            Icon(Icons.Outlined.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(tr("Enviar mensagem à Empresa"), fontWeight = FontWeight.Bold)
                        }
                    }

                    OutlinedButton(
                        onClick = {},
                        enabled = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("author_sheet_pending_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(tr("Solicitação de conexão enviada"), fontWeight = FontWeight.Bold)
                    }

                    if (author.onCancelRequest != null) {
                        TextButton(
                            onClick = {
                                author.onCancelRequest.invoke()
                                currentConnectionStatus = null
                            },
                            modifier = Modifier.testTag("author_sheet_cancel_request_button"),
                        ) {
                            Text(tr("Cancelar pedido"))
                        }
                    }
                }

                currentConnectionStatus == ConnectionStatus.PENDING_INCOMING -> {
                    if (!author.isSeed && isCommercialAuthor) {
                        Button(
                            onClick = {
                                onDismiss()
                                author.onStartChat()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("author_sheet_commercial_chat_button"),
                        ) {
                            Icon(Icons.Outlined.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(tr("Enviar mensagem à Empresa"), fontWeight = FontWeight.Bold)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = trFormat("%s enviou-te uma solicitação de conexão.", author.name),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        )
                    }
                    Button(
                        onClick = {
                            author.onAcceptIncoming?.invoke()
                            currentConnectionStatus = ConnectionStatus.ACCEPTED
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("author_sheet_accept_button"),
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(tr("Aceitar Conexão"), fontWeight = FontWeight.Bold)
                    }
                }

                else -> {
                    if (!author.isSeed && isCommercialAuthor) {
                        Button(
                            onClick = {
                                onDismiss()
                                author.onStartChat()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("author_sheet_commercial_chat_button"),
                        ) {
                            Icon(Icons.Outlined.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(tr("Enviar mensagem à Empresa"), fontWeight = FontWeight.Bold)
                        }
                    }

                    if (isCommercialAuthor && !author.isSeed) {
                        OutlinedButton(
                            onClick = {
                                author.onConnect { success ->
                                    if (success) {
                                        currentConnectionStatus = ConnectionStatus.PENDING_OUTGOING
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("author_sheet_connect_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PersonAdd,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(tr("Conectar"), fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Button(
                            onClick = {
                                author.onConnect { success ->
                                    if (success) {
                                        currentConnectionStatus = ConnectionStatus.PENDING_OUTGOING
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("author_sheet_connect_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PersonAdd,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = tr("Conectar"),
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FullScreenImageViewer(
    filenames: List<String>,
    initialIndex: Int = 0,
    repository: ProductRepository,
    remoteFallbackPathPrefix: String = "",
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val pagerState = rememberPagerState(pageCount = { filenames.size }, initialPage = initialIndex.coerceIn(0, (filenames.size - 1).coerceAtLeast(0)))

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                val filename = filenames[page]
                val modelData = remember(filename, remoteFallbackPathPrefix) {
                    resolveImageModel(filename, repository, remoteFallbackPathPrefix)
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    if (modelData != null) {
                        AsyncImage(
                            model = ImageRequest.Builder(context).data(modelData).crossfade(false).build(),
                            contentDescription = tr("Imagem em tela cheia"),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.6f),
                ) {
                    Text(
                        text = "${pagerState.currentPage + 1} / ${filenames.size}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                        .testTag("fullscreen_image_close"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = tr("Fechar"),
                        tint = Color.White,
                    )
                }
            }
        }
    }
}

private data class TranslationLanguageOption(
    val code: String,
    val label: String,
)

private fun detectPublicationLanguage(text: String): String {
    val sample = text.lowercase(Locale.ROOT)
    if (sample.isBlank()) return "pt"
    val words = Regex("[\\p{L}']+").findAll(sample).map { it.value }.toList()
    val wordSet = words.groupingBy { it }.eachCount()

    val ptWords = setOf(
        "não", "para", "com", "uma", "que", "está", "você", "mais", "como", "por", "dos", "das",
        "seu", "sua", "seus", "suas", "também", "quando", "sobre", "entre", "muito", "pelo", "pela",
        "isso", "este", "esta", "aqui", "onde", "todos", "pode", "fazer", "tem", "são", "foi",
    )
    val frWords = setOf(
        "les", "des", "une", "est", "dans", "pour", "pas", "vous", "être", "avec", "sur", "plus",
        "nous", "tout", "mais", "sont", "cette", "ces", "par", "qui", "que", "aux", "son", "ses",
        "peut", "faire", "comment", "très", "souvent", "sans", "donne", "aussi", "leur", "quand",
    )
    val enWords = setOf(
        "the", "and", "is", "are", "this", "that", "with", "from", "how", "could", "your", "have",
        "for", "not", "you", "will", "about", "what", "when", "they", "their", "more", "than", "into",
        "has", "was", "were", "can", "many", "yet", "would", "shift", "story", "facts", "plans",
    )

    var ptScore = ptWords.sumOf { wordSet[it] ?: 0 } * 2
    var frScore = frWords.sumOf { wordSet[it] ?: 0 } * 2
    var enScore = enWords.sumOf { wordSet[it] ?: 0 } * 2

    if (Regex("[ãõç]").containsMatchIn(sample)) ptScore += 4
    if (Regex("[èêàùœîôëï]").containsMatchIn(sample)) frScore += 4
    if (sample.contains("l'") || sample.contains("d'") || sample.contains("n'") || sample.contains("qu'")) frScore += 3
    if (sample.contains("ção") || sample.contains("ções") || sample.contains("inho")) ptScore += 4
    if (sample.contains("the ") || sample.contains("'s ")) enScore += 3

    return when {
        frScore > ptScore && frScore >= enScore && frScore > 0 -> "fr"
        enScore > ptScore && enScore > frScore -> "en"
        else -> "pt"
    }
}

private fun targetTranslationLanguages(detectedCode: String): List<TranslationLanguageOption> = when (detectedCode) {
    "fr" -> listOf(
        TranslationLanguageOption("pt", "Português"),
        TranslationLanguageOption("en", "Inglês"),
    )
    "en" -> listOf(
        TranslationLanguageOption("pt", "Português"),
        TranslationLanguageOption("fr", "Francês"),
    )
    else -> listOf(
        TranslationLanguageOption("fr", "Francês"),
        TranslationLanguageOption("en", "Inglês"),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PublicationOptionsDialog(
    title: String,
    text: String,
    repository: ProductRepository? = null,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val currentLanguage = LocalAppLanguage.current
    val clipboardManager = LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val detectedLangCode = remember(title, text) { detectPublicationLanguage("$title $text") }
    val detectedLangPtName = remember(detectedLangCode) {
        when (detectedLangCode) {
            "fr" -> "Francês"
            "en" -> "Inglês"
            else -> "Português"
        }
    }
    val detectedLangLabel = tr(detectedLangPtName)
    val targetOptions = remember(detectedLangCode) { targetTranslationLanguages(detectedLangCode) }
    var translatedTitle by remember { mutableStateOf<String?>(null) }
    var translatedText by remember { mutableStateOf<String?>(null) }
    var translatedLangPtName by remember { mutableStateOf<String?>(null) }
    var translatedLangCode by remember { mutableStateOf<String?>(null) }
    var showLanguagePicker by remember { mutableStateOf(false) }
    var isTranslating by remember { mutableStateOf(false) }
    var translationError by remember { mutableStateOf<String?>(null) }
    var isSpeaking by remember { mutableStateOf(false) }
    var ttsReady by remember { mutableStateOf(false) }
    var ttsInitFailed by remember { mutableStateOf(false) }
    var pendingSpeak by remember { mutableStateOf(false) }

    fun requestTranslation(option: TranslationLanguageOption) {
        val repo = repository
        if (repo == null) {
            translationError = AppI18n.get("Serviço de tradução indisponível neste ecrã.", currentLanguage)
            return
        }
        isTranslating = true
        showLanguagePicker = false
        translationError = null
        coroutineScope.launch {
            val res = repo.translatePublicationText(
                title = title,
                text = text,
                targetLanguage = option.label,
            )
            isTranslating = false
            res.onSuccess { (tTitle, tBody) ->
                translatedTitle = tTitle.takeIf { it.isNotBlank() }
                translatedText = tBody.ifBlank { text }
                translatedLangPtName = option.label
                translatedLangCode = option.code
                translationError = null
            }.onFailure { err ->
                val rawMsg = err.message.orEmpty()
                translationError = when {
                    rawMsg.contains("Failed to connect", ignoreCase = true) ||
                        rawMsg.contains("Unable to resolve host", ignoreCase = true) ||
                        rawMsg.contains("timeout", ignoreCase = true) ||
                        rawMsg.contains("supabase.co", ignoreCase = true) ->
                        AppI18n.get("Sem ligação ao servidor de tradução. Verifique a sua internet e tente novamente.", currentLanguage)
                    rawMsg.isNotBlank() -> AppI18n.translateDynamic(rawMsg, currentLanguage)
                    else -> AppI18n.get("Não foi possível traduzir agora.", currentLanguage)
                }
            }
        }
    }

    fun currentSpeechText(): String {
        val spokenTitle = (translatedTitle ?: title).trim()
        val spokenBody = (translatedText ?: text).trim()
        return listOf(spokenTitle, spokenBody)
            .filter { it.isNotBlank() }
            .joinToString(". ")
            .replace("📌 Fonte:", "${AppI18n.get("Fonte", currentLanguage)}:")
    }

    fun applyTtsLanguage(engine: TextToSpeech, langCode: String) {
        val locales = when (langCode) {
            "fr" -> listOf(Locale.FRENCH, Locale.FRANCE, AppLanguage.localeFor(currentLanguage), Locale.getDefault())
            "en" -> listOf(Locale.ENGLISH, Locale.US, Locale.UK, AppLanguage.localeFor(currentLanguage), Locale.getDefault())
            else -> listOf(Locale("pt", "AO"), Locale("pt", "PT"), Locale("pt", "BR"), Locale.getDefault())
        }
        for (loc in locales) {
            val res = engine.setLanguage(loc)
            if (res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED) {
                break
            }
        }
    }

    val ttsInstance = remember(context) {
        var engineRef: TextToSpeech? = null
        val engine = TextToSpeech(context.applicationContext) { status ->
            mainHandler.post {
                if (status == TextToSpeech.SUCCESS) {
                    val engineObj = engineRef ?: return@post
                    applyTtsLanguage(engineObj, translatedLangCode ?: detectedLangCode)
                    engineObj.setOnUtteranceProgressListener(
                        object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) {
                                mainHandler.post { isSpeaking = true }
                            }

                            override fun onDone(utteranceId: String?) {
                                mainHandler.post { isSpeaking = false }
                            }

                            @Deprecated("Deprecated in Java")
                            override fun onError(utteranceId: String?) {
                                mainHandler.post { isSpeaking = false }
                            }

                            override fun onError(utteranceId: String?, errorCode: Int) {
                                mainHandler.post { isSpeaking = false }
                            }
                        },
                    )
                    ttsReady = true
                    ttsInitFailed = false
                    if (pendingSpeak) {
                        pendingSpeak = false
                        val fullSpeech = currentSpeechText()
                        if (fullSpeech.isNotBlank()) {
                            val utteranceId = "konexao_tts_${SystemClock.uptimeMillis()}"
                            val res = engineObj.speak(fullSpeech, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
                            isSpeaking = res != TextToSpeech.ERROR
                        }
                    }
                } else {
                    ttsReady = false
                    ttsInitFailed = true
                    pendingSpeak = false
                }
            }
        }
        engineRef = engine
        engine
    }

    DisposableEffect(ttsInstance) {
        onDispose {
            runCatching {
                ttsInstance.stop()
                ttsInstance.shutdown()
            }
        }
    }

    fun stopAudio() {
        pendingSpeak = false
        runCatching { ttsInstance.stop() }
        isSpeaking = false
    }

    fun speakPublication() {
        if (ttsInitFailed) {
            Toast.makeText(context, AppI18n.get("Leitor de áudio não disponível neste aparelho.", currentLanguage), Toast.LENGTH_SHORT).show()
            return
        }
        if (!ttsReady) {
            pendingSpeak = true
            Toast.makeText(context, AppI18n.get("A iniciar leitor de áudio...", currentLanguage), Toast.LENGTH_SHORT).show()
            return
        }
        val fullSpeech = currentSpeechText()
        if (fullSpeech.isBlank()) return

        applyTtsLanguage(ttsInstance, translatedLangCode ?: detectedLangCode)
        val utteranceId = "konexao_tts_${SystemClock.uptimeMillis()}"
        val res = ttsInstance.speak(fullSpeech, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        if (res == TextToSpeech.ERROR) {
            isSpeaking = false
            Toast.makeText(context, AppI18n.get("Não foi possível reproduzir o áudio neste aparelho.", currentLanguage), Toast.LENGTH_SHORT).show()
        } else {
            isSpeaking = true
        }
    }

    AlertDialog(
        onDismissRequest = {
            stopAudio()
            onDismiss()
        },
        title = { Text(tr("Opções da Publicação")) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val activeTitle = translatedTitle ?: title
                val activeText = translatedText ?: text
                if (activeTitle.isNotBlank()) {
                    Text(
                        text = activeTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                if (activeText.isNotBlank()) {
                    Text(
                        text = activeText,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                if (translatedText != null) {
                    Text(
                        text = if (!translatedLangPtName.isNullOrBlank()) {
                            trFormat("Traduzido de %s para %s", detectedLangLabel, tr(translatedLangPtName!!))
                        } else {
                            tr("Traduzido automaticamente via Konexão IA")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (showLanguagePicker && !isTranslating) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = trFormat("Idioma detetado: %s. Traduzir para:", detectedLangLabel),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                targetOptions.forEach { opt ->
                                    OutlinedButton(
                                        onClick = { requestTranslation(opt) },
                                        shape = RoundedCornerShape(999.dp),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("post_options_translate_${opt.code}"),
                                    ) {
                                        Text(
                                            text = tr(opt.label),
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (!translationError.isNullOrBlank()) {
                    Text(
                        text = translationError!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    TextButton(
                        onClick = {
                            if (isSpeaking) stopAudio() else speakPublication()
                        },
                        modifier = Modifier.testTag("post_options_listen_audio"),
                    ) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Outlined.Stop else Icons.Outlined.VolumeUp,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isSpeaking) tr("Parar áudio") else tr("Ouvir áudio"))
                    }
                    TextButton(
                        enabled = !isTranslating,
                        onClick = {
                            if (translatedText != null) {
                                translatedTitle = null
                                translatedText = null
                                translatedLangPtName = null
                                translatedLangCode = null
                                showLanguagePicker = false
                                translationError = null
                            } else {
                                translationError = null
                                showLanguagePicker = !showLanguagePicker
                            }
                        },
                        modifier = Modifier.testTag("post_options_translate"),
                    ) {
                        if (isTranslating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr("A traduzir..."))
                        } else {
                            Text(if (translatedText == null) tr("Traduzir") else tr("Original"))
                        }
                    }
                    TextButton(
                        onClick = {
                            val toCopy = listOf(activeTitle.trim(), activeText.trim())
                                .filter { it.isNotBlank() }
                                .joinToString("\n\n")
                            clipboardManager.setText(AnnotatedString(toCopy))
                            Toast.makeText(context, AppI18n.get("Texto copiado para a área de transferência!", currentLanguage), Toast.LENGTH_SHORT).show()
                            stopAudio()
                            onDismiss()
                        },
                        modifier = Modifier.testTag("post_options_copy"),
                    ) {
                        Text(tr("Copiar"))
                    }
                    TextButton(
                        onClick = {
                            stopAudio()
                            onDismiss()
                        },
                        modifier = Modifier.testTag("post_options_close"),
                    ) {
                        Text(tr("Fechar"))
                    }
                }
            }
        },
        confirmButton = {},
    )
}

private val CLICKABLE_URL_REGEX = Regex("https?://[\\w\\-._~:/?#\\[\\]@!$&'()*+,;=%]+", RegexOption.IGNORE_CASE)

@Composable
fun LinkifiedText(
    text: String,
    style: TextStyle,
    color: Color,
    linkColor: Color = MaterialTheme.colorScheme.primary,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val currentLanguage = LocalAppLanguage.current
    val uriHandler = LocalUriHandler.current
    val annotated = remember(text, linkColor, currentLanguage) {
        buildAnnotatedString {
            append(text)
            CLICKABLE_URL_REGEX.findAll(text).forEach { match ->
                var end = match.range.last + 1
                while (end > match.range.first && text[end - 1] in setOf('.', ',', ';', ':', '!', '?', ')', ']')) {
                    end--
                }
                if (end > match.range.first) {
                    val cleanUrl = text.substring(match.range.first, end)
                    addLink(
                        url = LinkAnnotation.Url(
                            url = cleanUrl,
                            styles = TextLinkStyles(
                                style = SpanStyle(
                                    color = linkColor,
                                    textDecoration = TextDecoration.Underline,
                                    fontWeight = FontWeight.Medium,
                                ),
                            ),
                            linkInteractionListener = LinkInteractionListener { link ->
                                val target = (link as? LinkAnnotation.Url)?.url ?: cleanUrl
                                runCatching { uriHandler.openUri(target) }.onFailure {
                                    Toast.makeText(context, AppI18n.get("Não foi possível abrir o link.", currentLanguage), Toast.LENGTH_SHORT).show()
                                }
                            },
                        ),
                        start = match.range.first,
                        end = end,
                    )
                }
            }
        }
    }
    Text(
        text = annotated,
        style = style,
        color = color,
        maxLines = maxLines,
        overflow = overflow,
        modifier = modifier,
    )
}

@Composable
fun PublishAttachmentFeedCard(
    attachment: PublishFileAttachment,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    repository: ProductRepository? = null,
    modifier: Modifier = Modifier,
) {
    SmartMediaView(
        mediaUrlOrFilename = attachment.url,
        repository = repository,
        thumbnailPath = attachment.thumbnailUrl,
        mimeType = attachment.mimeType,
        displayFileName = attachment.fileName,
        modifier = modifier.testTag("publish_attachment_card"),
    )
}

@Composable
fun ExpandableTextWithCopyTranslate(
    text: String,
    modifier: Modifier = Modifier,
    linkColor: Color = MaterialTheme.colorScheme.primary,
    title: String = "",
    titleStyle: TextStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 17.sp),
    repository: ProductRepository? = null,
    showAttachmentsInline: Boolean = false,
    onOpenDetails: (() -> Unit)? = null,
) {
    var isExpanded by remember { mutableStateOf(false) }
    var showDialog by remember { mutableStateOf(false) }

    val parsed = remember(text) { PublishAttachmentCodec.extract(text) }
    val displayTitle = remember(title, parsed) {
        PublishAttachmentCodec.cleanTitleIfAutoAttachment(title, parsed)
    }
    val cleanText = parsed.cleanText
    val dialogBody = remember(parsed) {
        cleanText.ifBlank {
            parsed.attachments.joinToString("\n\n") { "${it.fileName} (${it.sizeLabel})" }
        }
    }

    if (showDialog) {
        PublicationOptionsDialog(
            title = displayTitle,
            text = dialogBody,
            repository = repository,
            onDismiss = { showDialog = false },
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(spring(stiffness = Spring.StiffnessHigh)),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (displayTitle.isNotBlank() || cleanText.isNotBlank()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(displayTitle, cleanText) {
                        detectTapGestures(
                            onTap = {
                                if (cleanText.isNotBlank()) {
                                    isExpanded = !isExpanded
                                }
                            },
                            onLongPress = { showDialog = true },
                        )
                    }
                    .padding(vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (displayTitle.isNotBlank()) {
                    Text(
                        text = displayTitle,
                        style = titleStyle,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                if (cleanText.isNotBlank()) {
                    LinkifiedText(
                        text = cleanText,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Medium,
                            fontStyle = FontStyle.Italic,
                            lineHeight = 22.sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f),
                        linkColor = linkColor,
                        maxLines = if (isExpanded) Int.MAX_VALUE else if (displayTitle.isBlank()) 3 else 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (cleanText.length > 70 || cleanText.lines().size > 2) {
                        Text(
                            text = if (isExpanded) tr("Ver menos ▲") else tr("Ver mais ▼"),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = linkColor,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { isExpanded = !isExpanded }
                                .padding(top = 2.dp, end = 6.dp),
                        )
                    }
                }
            }
        }

        if (showAttachmentsInline && parsed.attachments.isNotEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                parsed.attachments.forEach { attachment ->
                    PublishAttachmentFeedCard(
                        attachment = attachment,
                        accentColor = linkColor,
                        repository = repository,
                    )
                }
            }
        }
    }
}

data class BoostPublicationTarget(
    val id: String,
    val title: String,
    val isProduct: Boolean,
)

@Composable
fun KonexaoEditProductDialog(
    product: ProductEntity,
    onDismiss: () -> Unit,
    onSave: (
        newTitle: String,
        newCleanDescription: String,
        newPriceKwanza: Long,
        newPriceOnRequest: Boolean,
        newIsNegotiable: Boolean,
    ) -> Unit,
) {
    val parsed = remember(product.description) { PublishAttachmentCodec.extract(product.description) }
    var title by remember(product.id) { mutableStateOf(product.title) }
    var description by remember(product.id) { mutableStateOf(parsed.cleanText) }
    var priceText by remember(product.id) {
        mutableStateOf(if (product.priceOnRequest || product.priceKwanza <= 0L) "" else product.priceKwanza.toString())
    }
    var priceOnRequest by remember(product.id) { mutableStateOf(product.priceOnRequest) }
    var isNegotiable by remember(product.id) { mutableStateOf(product.isNegotiable) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Editar Publicação")) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(tr("Título")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth().testTag("edit_product_title_input"),
                )
                if (!priceOnRequest) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { input -> priceText = input.filter { it.isDigit() }.take(12) },
                        label = { Text(tr("Preço (Kz)")) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("edit_product_price_input"),
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().clickable { priceOnRequest = !priceOnRequest },
                ) {
                    Checkbox(checked = priceOnRequest, onCheckedChange = { priceOnRequest = it })
                    Text(tr("Preço sob consulta"))
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().clickable { isNegotiable = !isNegotiable },
                ) {
                    Checkbox(checked = isNegotiable, onCheckedChange = { isNegotiable = it })
                    Text(tr("Negociável"))
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(tr("Descrição")) },
                    minLines = 3,
                    maxLines = 6,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth().testTag("edit_product_desc_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedPrice = priceText.toLongOrNull() ?: 0L
                    onSave(title, description, parsedPrice, priceOnRequest, isNegotiable)
                },
                enabled = title.trim().isNotBlank(),
                modifier = Modifier.testTag("edit_product_save_button"),
            ) {
                Text(tr("Guardar"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Cancelar"))
            }
        },
    )
}

@Composable
fun KonexaoEditSocialPostDialog(
    post: SocialFeedPostEntity,
    onDismiss: () -> Unit,
    onSave: (newTitle: String, newCleanDescription: String) -> Unit,
) {
    val parsed = remember(post.description) { PublishAttachmentCodec.extract(post.description) }
    val legacyTitle = remember(post.title, parsed) {
        PublishAttachmentCodec.cleanTitleIfAutoAttachment(post.title, parsed).trim()
    }
    var description by remember(post.id) {
        mutableStateOf(
            when {
                legacyTitle.isNotBlank() && parsed.cleanText.isNotBlank() -> "$legacyTitle\n${parsed.cleanText}"
                parsed.cleanText.isNotBlank() -> parsed.cleanText
                else -> legacyTitle
            },
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Editar Publicação")) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(tr("Texto livre da publicação")) },
                    minLines = 4,
                    maxLines = 8,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth().testTag("edit_social_desc_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave("", description) },
                enabled = description.trim().isNotBlank() || parsed.attachments.isNotEmpty(),
                modifier = Modifier.testTag("edit_social_save_button"),
            ) {
                Text(tr("Guardar"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Cancelar"))
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KonexaoBoostSponsorDialog(
    target: BoostPublicationTarget,
    walletBalanceKz: Long,
    isStoreAccount: Boolean,
    isVerifiedAccount: Boolean,
    onDismiss: () -> Unit,
    onGoToWalletOrTopUp: () -> Unit,
    onBoostItemWithWallet: (
        targetId: String,
        isProduct: Boolean,
        scope: String,
        days: Int,
        onResult: (Result<Unit>) -> Unit,
    ) -> Unit,
) {
    val context = LocalContext.current
    val currentLanguage = LocalAppLanguage.current
    var selectedScope by remember(target.id) { mutableStateOf(SponsorScope.LOCAL) }
    var selectedDays by remember(target.id) { mutableIntStateOf(1) }
    var isBoosting by remember(target.id) { mutableStateOf(false) }

    val cost = ProductRepository.boostCostForScopeAndDays(selectedScope, selectedDays)
    val hasEnough = walletBalanceKz >= cost

    AlertDialog(
        onDismissRequest = { if (!isBoosting) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Outlined.LocalFireDepartment,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
            )
        },
        title = { Text(tr("Patrocinar Publicação")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = target.title.ifBlank { tr("Publicação Konexão") },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(tr("Alcance:"), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedScope == SponsorScope.LOCAL,
                        onClick = { selectedScope = SponsorScope.LOCAL },
                        label = { Text(tr("Local (desde 50 DT)")) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                    )
                    FilterChip(
                        selected = selectedScope == SponsorScope.NATIONAL,
                        onClick = { selectedScope = SponsorScope.NATIONAL },
                        label = { Text(tr("Todo Angola (desde 100 DT)")) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                    )
                }
                Text(tr("Duração:"), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1, 3, 7).forEach { days ->
                        val dCost = ProductRepository.boostCostForScopeAndDays(selectedScope, days)
                        FilterChip(
                            selected = selectedDays == days,
                            onClick = { selectedDays = days },
                            label = {
                                Text(
                                    if (days == 1) {
                                        trFormat("%d dia • %s", days, FormatUtils.formatDt(dCost))
                                    } else {
                                        trFormat("%d dias • %s", days, FormatUtils.formatDt(dCost))
                                    },
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            ),
                        )
                    }
                }
                HorizontalDivider()
                Text(
                    text = trFormat("Saldo atual: %s • Custo: %s", FormatUtils.formatDt(walletBalanceKz), FormatUtils.formatDt(cost)),
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = if (hasEnough) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                )
                if (!hasEnough) {
                    Text(
                        text = when {
                            !isStoreAccount -> tr("Saldo insuficiente. Receba DT no seu Nº de Conta ou convide amigos (+100 DT).")
                            !isVerifiedAccount -> tr("Saldo insuficiente. Verifique o BI da sua loja para receber +300 DT e carregar.")
                            else -> tr("Saldo insuficiente. Carregue a sua carteira para patrocinar.")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            if (hasEnough) {
                Button(
                    onClick = {
                        isBoosting = true
                        onBoostItemWithWallet(target.id, target.isProduct, selectedScope, selectedDays) { res ->
                            isBoosting = false
                            res.onSuccess {
                                onDismiss()
                                Toast.makeText(context, AppI18n.get("Publicação patrocinada!", currentLanguage), Toast.LENGTH_SHORT).show()
                            }.onFailure { err ->
                                val msg = err.message?.let { AppI18n.translateDynamic(it, currentLanguage) }
                                    ?: AppI18n.get("Erro ao patrocinar.", currentLanguage)
                                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    enabled = !isBoosting,
                ) {
                    Text(if (isBoosting) tr("A aplicar...") else trFormat("Confirmar (-%s)", FormatUtils.formatDt(cost)))
                }
            } else {
                Button(
                    onClick = {
                        onDismiss()
                        onGoToWalletOrTopUp()
                    },
                ) {
                    Text(
                        when {
                            !isStoreAccount -> tr("Abrir Carteira")
                            !isVerifiedAccount -> tr("Verificar BI / Carteira")
                            else -> tr("Carregar a Carteira")
                        },
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBoosting) {
                Text(tr("Cancelar"))
            }
        },
    )
}
