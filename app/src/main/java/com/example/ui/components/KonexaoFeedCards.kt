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
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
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
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PersonRemove
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.text.font.FontWeight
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
import com.example.data.ConnectionStatus
import com.example.data.EmotionalCategory
import com.example.data.FeedType
import com.example.data.ProductEntity
import com.example.data.ProductMediaType
import com.example.data.ProductRepository
import com.example.data.ReactionEmojis
import com.example.data.SellerProfileEntity
import com.example.data.SocialFeedPostEntity
import com.example.util.ChatFileHelper
import com.example.util.FormatUtils
import com.example.util.PublishAttachmentCodec
import com.example.util.PublishFileAttachment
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
    val sourceArea: String = "",
    val lookupDeviceId: String = "",
    val lookupContact: String = "",
    val postsCount: Int,
    val totalViews: Int,
    val totalReactions: Int = 0,
    val connectionsCount: Int = 0,
    val isConnected: Boolean = false,
    val connectionStatus: String? = if (isConnected) ConnectionStatus.ACCEPTED else null,
    val isSeed: Boolean = false,
    val isSelf: Boolean = false,
    val onConnect: ((Boolean) -> Unit) -> Unit,
    val onAcceptIncoming: (() -> Unit)? = null,
    val onCancelRequest: (() -> Unit)? = null,
    val onUnfollowAgent: () -> Unit = {},
    val onStartChat: () -> Unit,
)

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
    val context = LocalContext.current

    if (isVideo && filenames.isNotEmpty()) {
        val previewFile = when {
            thumbnailPath.isNotBlank() -> repository.resolveMediaFile(thumbnailPath)
            else -> repository.resolveMediaFile(filenames.first())
        }
        Box(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp)
                .height(180.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.onBackground)
                .clickable { onImageClick(0) },
            contentAlignment = Alignment.Center,
        ) {
            val isHttp = filenames.first().startsWith("http://") || filenames.first().startsWith("https://")
            val previewData = if (isHttp) filenames.first() else previewFile
            if (previewData != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context).data(previewData).crossfade(true).build(),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.65f),
                modifier = Modifier.size(54.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.PlayCircle,
                        contentDescription = "Reproduzir vídeo",
                        tint = Color.White,
                        modifier = Modifier.size(36.dp),
                    )
                }
            }
            mainOverlayContent?.invoke(this)
        }
        return
    }

    if (filenames.isEmpty()) return

    val mosaicModifier = modifier
        .fillMaxWidth()
        .padding(horizontal = 6.dp)
        .clip(RoundedCornerShape(12.dp))

    when (filenames.size) {
        1 -> {
            Box(modifier = mosaicModifier.height(185.dp)) {
                MosaicTile(
                    filename = filenames[0],
                    repository = repository,
                    contentDescription = contentDescription,
                    onClick = { onImageClick(0) },
                    modifier = Modifier.fillMaxSize(),
                )
                mainOverlayContent?.invoke(this)
            }
        }

        2 -> {
            Row(
                modifier = mosaicModifier.height(175.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1.15f)
                        .fillMaxHeight(),
                ) {
                    MosaicTile(
                        filename = filenames[0],
                        repository = repository,
                        contentDescription = contentDescription,
                        onClick = { onImageClick(0) },
                        modifier = Modifier.fillMaxSize(),
                    )
                    mainOverlayContent?.invoke(this)
                }
                MosaicTile(
                    filename = filenames[1],
                    repository = repository,
                    contentDescription = contentDescription,
                    onClick = { onImageClick(1) },
                    modifier = Modifier
                        .weight(0.85f)
                        .fillMaxHeight(),
                )
            }
        }

        3 -> {
            Row(
                modifier = mosaicModifier.height(185.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(0.74f)
                        .fillMaxHeight(),
                ) {
                    MosaicTile(
                        filename = filenames[0],
                        repository = repository,
                        contentDescription = contentDescription,
                        onClick = { onImageClick(0) },
                        modifier = Modifier.fillMaxSize(),
                    )
                    mainOverlayContent?.invoke(this)
                }
                Column(
                    modifier = Modifier
                        .weight(0.26f)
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
                modifier = mosaicModifier.height(190.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(0.75f)
                        .fillMaxHeight(),
                ) {
                    MosaicTile(
                        filename = filenames[0],
                        repository = repository,
                        contentDescription = contentDescription,
                        onClick = { onImageClick(0) },
                        modifier = Modifier.fillMaxSize(),
                    )
                    mainOverlayContent?.invoke(this)
                }
                Column(
                    modifier = Modifier
                        .weight(0.25f)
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

@Composable
private fun MosaicTile(
    filename: String,
    repository: ProductRepository,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isHttp = filename.startsWith("http://") || filename.startsWith("https://")
    val file = remember(filename, isHttp) {
        if (isHttp) null else repository.resolveMediaFile(filename)?.takeIf { it.exists() }
    }
    val modelData = if (isHttp) filename else file

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick),
    ) {
        if (modelData != null) {
            AsyncImage(
                model = ImageRequest.Builder(context).data(modelData).crossfade(true).build(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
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
    isSaved: Boolean = false,
    onClick: () -> Unit,
    onAuthorClick: () -> Unit = onClick,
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
) {
    val context = LocalContext.current
    val filenames = product.mediaFilenames()
    val isSponsored = product.isSponsorActive()
    val isExpired = product.isExpired()
    val remainingHours = product.remainingHours()
    val warmGoldBorder = Color(0xFFE0B47E)
    val sponsorAmber = Color(0xFFD97706)

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSponsored) 3.dp else 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isSponsored) 1.6.dp else 1.2.dp,
                color = if (isSponsored) warmGoldBorder else warmGoldBorder.copy(alpha = 0.55f),
                shape = RoundedCornerShape(14.dp),
            )
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("product_card_${product.id}"),
    ) {
        Column {
            // 1. Cabeçalho (Avatar à esquerda | Nome + Tipo em cima | Localização + ⚡ + Conexões em baixo)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val initial = product.sellerName.firstOrNull()?.uppercaseChar()?.toString() ?: "V"
                val avatarFile = remember(product.sellerAvatarPath) {
                    repository.resolveMediaFile(product.sellerAvatarPath)?.takeIf { it.exists() }
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                        .clickable(onClick = onAuthorClick),
                ) {
                    if (avatarFile != null) {
                        AsyncImage(
                            model = ImageRequest.Builder(context).data(avatarFile).crossfade(true).build(),
                            contentDescription = "Perfil de ${product.sellerName}",
                            contentScale = ContentScale.Crop,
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
                                text = product.sellerName.ifBlank { "Vendedor Konexão" },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (product.sellerVerified) {
                                Icon(
                                    imageVector = Icons.Filled.Verified,
                                    contentDescription = "Vendedor Verificado",
                                    tint = Color(0xFF1E88E5),
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }

                        val isStore = product.isStoreAuthor()
                        val tierLabel = if (isStore) "Loja Oficial" else "Membro"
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
                        "1 conexão"
                    } else {
                        "${product.authorConnectionsCount} conexões"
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
                                    contentDescription = "Patrocinado",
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
                                contentDescription = "Conexões do anunciante",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(11.dp),
                            )
                            Text(
                                text = when {
                                    isOwner && isExpired -> "Expirado • $connLabel"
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
                ) {
                    fullScreenIndex = null
                }
            }

            // 2. Mosaico de Fotos / Vídeo com overlays na margem da imagem principal
            val dayMinuteBucket = System.currentTimeMillis() / 60_000L
            val formattedTime = remember(product.createdAt, dayMinuteBucket) {
                FormatUtils.formatPublicationDateTime(product.createdAt)
            }
            val formattedPrice = remember(product.priceKwanza, product.priceOnRequest) {
                FormatUtils.formatPrice(product.priceKwanza, product.priceOnRequest)
            }
            if (filenames.isNotEmpty()) {
                KonexaoPhotoMosaic(
                    filenames = filenames,
                    repository = repository,
                    contentDescription = product.title,
                    isVideo = product.mediaTypeEnum() == ProductMediaType.VIDEO,
                    thumbnailPath = product.thumbnailPath,
                    onImageClick = { idx -> fullScreenIndex = idx },
                    mainOverlayContent = {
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
                                    contentDescription = "Hora da publicação",
                                    tint = Color.White,
                                    modifier = Modifier.size(11.dp),
                                )
                                Text(
                                    text = formattedTime,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 10.sp,
                                    ),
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
                                    ),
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
                                            text = "Negociável",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 10.sp,
                                            ),
                                            color = Color(0xFFD1FAE5),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                        }
                    },
                )
            }

            // 3. Título, fallback sem imagem e Descrição (tocar no título ou no texto expande a descrição)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (filenames.isEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = formattedPrice,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = warmGoldBorder,
                        )
                        if (product.isNegotiable) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFF1F4E3D),
                            ) {
                                Text(
                                    text = "Negociável",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color(0xFFD1FAE5),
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
                                style = MaterialTheme.typography.labelSmall,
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
                            text = "Procura",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }

                ExpandableTextWithCopyTranslate(
                    title = product.title,
                    text = product.description,
                    titleStyle = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                    ),
                    linkColor = warmGoldBorder,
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
                        Text("Renovar anúncio por mais 48 horas")
                    }
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                thickness = 1.dp,
            )

            // 4. Rodapé do Mercado: [👁] à esquerda | [Comentar/Comentários] [Contactar] no centro | [Reagir/Reações + total] [⋮] à direita
            var showMoreMenu by remember { mutableStateOf(false) }
            var lastMoreMenuDismissMs by remember { mutableStateOf(0L) }
            BackHandler(enabled = showMoreMenu) {
                showMoreMenu = false
                lastMoreMenuDismissMs = SystemClock.uptimeMillis()
            }
            val reactionCounts = remember(product.reactionsJson, product.likesCount, product.firesCount) {
                product.effectiveReactionCounts()
            }
            val totalReactions = remember(reactionCounts) { reactionCounts.values.sum() }
            val userReactionEmoji = remember(product.userReactionEmoji, product.userLiked, product.userFired) {
                product.effectiveUserReaction()
            }
            val commentButtonLabel = if (product.commentsCount > 0) {
                "Comentários (${product.commentsCount})"
            } else {
                "Comentar"
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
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
                        contentDescription = "Alcances desta publicação",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "${product.viewsCount}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                        ),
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
                            text = "Contactar",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp,
                            ),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }

                // Direita: Botão único Reagir/Reações + total | ⋮
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(0.dp),
                ) {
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
                                .width(30.dp)
                                .height(48.dp)
                                .clip(CircleShape)
                                .clickable {
                                    val now = SystemClock.uptimeMillis()
                                    if (showMoreMenu) {
                                        showMoreMenu = false
                                        lastMoreMenuDismissMs = now
                                    } else if (now - lastMoreMenuDismissMs > 250L) {
                                        showMoreMenu = true
                                    }
                                }
                                .testTag("more_options_${product.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = "Mais opções",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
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
                            DropdownMenuItem(
                                text = {
                                    Text("Ver anúncio completo")
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Visibility,
                                        contentDescription = null,
                                    )
                                },
                                onClick = {
                                    showMoreMenu = false
                                    onClick()
                                },
                                modifier = Modifier.testTag("details_product_${product.id}"),
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(if (isSaved) "Remover dos guardados" else "Guardar nos favoritos")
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
                                text = {
                                    Text(
                                        text = "Denunciar",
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
) {
    val context = LocalContext.current
    val filenames = post.mediaFilenames()
    val isMundo = post.feedType == FeedType.MUNDO
    val isSponsored = post.isSponsorActive()
    val warmGoldBorder = Color(0xFFE0B47E)
    val sponsorAmber = Color(0xFFD97706)

    val categoryColor = when (post.emotionalCategory.lowercase()) {
        EmotionalCategory.HUMOR -> Color(0xFFD97706)
        EmotionalCategory.ALERTA -> Color(0xFFDC2626)
        EmotionalCategory.DEBATE -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.secondary
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSponsored) 3.dp else 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isSponsored) 1.6.dp else 1.2.dp,
                color = when {
                    isSponsored -> warmGoldBorder
                    isMundo -> MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                    else -> warmGoldBorder.copy(alpha = 0.5f)
                },
                shape = RoundedCornerShape(14.dp),
            )
            .clip(RoundedCornerShape(14.dp))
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
            // 1. Cabeçalho (Avatar à esquerda | Nome + Tipo em cima | Localização + ⚡ + Conexões em baixo)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val avatarFile = remember(post.authorAvatar) {
                    repository.resolveMediaFile(post.authorAvatar)?.takeIf { it.exists() }
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                        .clickable(onClick = onAuthorClick),
                ) {
                    if (avatarFile != null) {
                        AsyncImage(
                            model = ImageRequest.Builder(context).data(avatarFile).crossfade(true).build(),
                            contentDescription = "Perfil de ${post.authorName}",
                            contentScale = ContentScale.Crop,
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

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    val isCompany = post.authorBadge.contains("Empresa", ignoreCase = true)
                    val isStore = !isCompany && (post.isStoreAuthor() || post.authorBadge.contains("Loja", ignoreCase = true))
                    val isVerified = !isCompany && !isStore && (post.authorBadge.contains("Verificado", ignoreCase = true) || post.isSeed)
                    val isVerifiedOrCompany = isCompany || isStore || isVerified

                    val tierLabel = when {
                        post.authorBadge.isNotBlank() -> post.authorBadge
                        isCompany -> "Empresa"
                        isStore -> "Loja Oficial"
                        isVerified -> "Verificado"
                        else -> "Básico"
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
                                    contentDescription = "Verificado",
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
                                            contentDescription = "A enviar...",
                                            tint = Color(0xFFD97706),
                                            modifier = Modifier.size(11.dp),
                                        )
                                        Text(
                                            text = "A enviar...",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp,
                                            ),
                                            color = Color(0xFFD97706),
                                        )
                                    }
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
                                    contentDescription = "Patrocinado",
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
                                contentDescription = "Conexões do autor",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(11.dp),
                            )
                            Text(
                                text = if (post.authorConnectionsCount == 1) "1 conexão" else "${post.authorConnectionsCount} conexões",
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
                ) {
                    fullScreenIndex = null
                }
            }

            val postDayMinuteBucket = System.currentTimeMillis() / 60_000L
            val postFormattedTime = remember(post.createdAt, postDayMinuteBucket) {
                FormatUtils.formatPublicationDateTime(post.createdAt)
            }
            val postCategoryBadge = remember(isMundo, post.emotionalCategory) {
                when {
                    !isMundo && post.emotionalCategory.isNotBlank() -> EmotionalCategory.labelOf(post.emotionalCategory)
                    isMundo -> "Giro Global"
                    else -> ""
                }
            }

            // 2. Mosaico de Fotos com hora & categoria na margem da imagem principal
            if (filenames.isNotEmpty()) {
                KonexaoPhotoMosaic(
                    filenames = filenames,
                    repository = repository,
                    contentDescription = post.title,
                    onImageClick = { idx -> fullScreenIndex = idx },
                    mainOverlayContent = {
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
                                    contentDescription = "Hora da publicação",
                                    tint = Color.White,
                                    modifier = Modifier.size(11.dp),
                                )
                                Text(
                                    text = postFormattedTime,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 10.sp,
                                    ),
                                    color = Color.White,
                                )
                            }
                        }

                        if (postCategoryBadge.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.Black.copy(alpha = 0.65f),
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(8.dp),
                            ) {
                                Text(
                                    text = postCategoryBadge,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                    ),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                    },
                )
            }

            // 3. Título & Descrição expansível (tocar no título ou no texto expande a descrição)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                if (filenames.isEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (postCategoryBadge.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = categoryColor.copy(alpha = 0.15f),
                            ) {
                                Text(
                                    text = postCategoryBadge,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = categoryColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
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

                if (post.title.isNotBlank() || post.description.isNotBlank()) {
                    ExpandableTextWithCopyTranslate(
                        title = post.title,
                        text = post.description,
                        titleStyle = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                        ),
                        linkColor = MaterialTheme.colorScheme.primary,
                        onOpenDetails = onOpenDetails,
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            // 4. Rodapé Comunidade/Mundo: [👁] à esquerda | [Comentar/Comentários] | [Reagir/Reações + total] [⋮] à direita
            var showMoreMenu by remember { mutableStateOf(false) }
            var lastMoreMenuDismissMs by remember { mutableStateOf(0L) }
            BackHandler(enabled = showMoreMenu) {
                showMoreMenu = false
                lastMoreMenuDismissMs = SystemClock.uptimeMillis()
            }
            val reactionCounts = remember(post.reactionsJson, post.likesCount, post.dislikesCount) {
                post.effectiveReactionCounts()
            }
            val totalReactions = remember(reactionCounts) { reactionCounts.values.sum() }
            val userReactionEmoji = remember(post.userReactionEmoji, post.userLiked, post.userDisliked) {
                post.effectiveUserReaction()
            }
            val commentButtonLabel = if (post.commentsCount > 0) {
                "Comentários (${post.commentsCount})"
            } else {
                "Comentar"
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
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
                        contentDescription = "Alcances desta publicação",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "${post.viewsCount}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                        ),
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

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(0.dp),
                ) {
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
                                .width(30.dp)
                                .height(48.dp)
                                .clip(CircleShape)
                                .clickable {
                                    val now = SystemClock.uptimeMillis()
                                    if (showMoreMenu) {
                                        showMoreMenu = false
                                        lastMoreMenuDismissMs = now
                                    } else if (now - lastMoreMenuDismissMs > 250L) {
                                        showMoreMenu = true
                                    }
                                }
                                .testTag("social_more_${post.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = "Mais opções",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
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
                            if (onOpenDetails != null) {
                                DropdownMenuItem(
                                    text = {
                                        Text("Ver publicação completa")
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Visibility,
                                            contentDescription = null,
                                        )
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        onOpenDetails()
                                    },
                                    modifier = Modifier.testTag("social_details_${post.id}"),
                                )
                            }
                            DropdownMenuItem(
                                text = {
                                    Text(if (isSaved) "Remover dos guardados" else "Guardar nos favoritos")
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
                                text = {
                                    Text(
                                        text = "Denunciar",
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
    val buttonLabel = if (hasReacted) "Reações" else "Reagir"
    val density = LocalDensity.current
    val popupYOffset = with(density) { (-56).dp.roundToPx() }

    Box(contentAlignment = Alignment.Center) {
        Surface(
            onClick = {
                val now = SystemClock.uptimeMillis()
                if (showEmojiPicker) {
                    showEmojiPicker = false
                    lastDismissMs = now
                } else if (now - lastDismissMs > 250L) {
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
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
    val effectiveNif = remoteSeller?.companyNif?.takeIf { it.isNotBlank() } ?: author.companyNif

    val avatarFile = remember(effectiveAvatarPath) {
        repository.resolveMediaFile(effectiveAvatarPath)?.takeIf { it.exists() }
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
        AuthorAccountTier.BASIC -> MaterialTheme.colorScheme.outlineVariant
    }

    val tierPillText = when {
        author.badge.isNotBlank() && author.badge != "Básico" -> author.badge
        effectiveTier == AuthorAccountTier.COMPANY_VERIFIED -> "Empresa Verificada"
        effectiveTier == AuthorAccountTier.COMPANY -> "Conta Empresa"
        effectiveTier == AuthorAccountTier.VERIFIED -> "Conta Verificada"
        effectiveTier == AuthorAccountTier.EDITORIAL_AI -> author.badge.ifBlank { "Conta Verificada" }
        else -> "Membro Konexão"
    }

    val tierPillBg = when (effectiveTier) {
        AuthorAccountTier.COMPANY_VERIFIED,
        AuthorAccountTier.COMPANY,
        -> companyGold.copy(alpha = 0.14f)
        AuthorAccountTier.VERIFIED -> verifiedBlue.copy(alpha = 0.14f)
        AuthorAccountTier.EDITORIAL_AI -> MaterialTheme.colorScheme.secondaryContainer
        AuthorAccountTier.BASIC -> MaterialTheme.colorScheme.surfaceVariant
    }

    val tierPillContentColor = when (effectiveTier) {
        AuthorAccountTier.COMPANY_VERIFIED,
        AuthorAccountTier.COMPANY,
        -> companyGold
        AuthorAccountTier.VERIFIED -> Color(0xFF1565C0)
        AuthorAccountTier.EDITORIAL_AI -> MaterialTheme.colorScheme.onSecondaryContainer
        AuthorAccountTier.BASIC -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 1. Cabeçalho do Visitado (Avatar com anel do nível + Selo)
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .border(
                        width = if (effectiveTier == AuthorAccountTier.BASIC) 1.5.dp else 2.5.dp,
                        color = ringColor,
                        shape = CircleShape,
                    ),
            ) {
                if (avatarFile != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(avatarFile).crossfade(true).build(),
                        contentDescription = author.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = author.name.firstOrNull()?.uppercaseChar()?.toString() ?: "K",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = author.name,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        textAlign = TextAlign.Center,
                    )
                    if (effectiveVerified) {
                        Icon(
                            imageVector = Icons.Filled.Verified,
                            contentDescription = "Verificado",
                            tint = verifiedBlue,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = tierPillBg,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Icon(
                                imageVector = when (effectiveTier) {
                                    AuthorAccountTier.COMPANY,
                                    AuthorAccountTier.COMPANY_VERIFIED,
                                    -> Icons.Outlined.Business
                                    AuthorAccountTier.VERIFIED -> Icons.Outlined.VerifiedUser
                                    else -> Icons.Outlined.Person
                                },
                                contentDescription = null,
                                tint = tierPillContentColor,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = tierPillText,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = tierPillContentColor,
                            )
                        }
                    }

                    if (author.sourceArea.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        ) {
                            Text(
                                text = author.sourceArea,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = author.location.ifBlank { "Angola" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // 2. Cartão de Informação Organizado por Tipo de Conta (Básico / Verificado / Empresa)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = when (effectiveTier) {
                    AuthorAccountTier.COMPANY_VERIFIED,
                    AuthorAccountTier.COMPANY,
                    -> companyGold.copy(alpha = 0.08f)
                    AuthorAccountTier.VERIFIED -> verifiedBlue.copy(alpha = 0.08f)
                    AuthorAccountTier.EDITORIAL_AI -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                    AuthorAccountTier.BASIC -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        color = ringColor.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(14.dp),
                    )
                    .testTag("author_sheet_tier_info"),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    when (effectiveTier) {
                        AuthorAccountTier.COMPANY_VERIFIED,
                        AuthorAccountTier.COMPANY,
                        -> {
                            Text(
                                text = if (effectiveTier == AuthorAccountTier.COMPANY_VERIFIED) {
                                    "Perfil Comercial Verificado"
                                } else {
                                    "Perfil Comercial (Empresa)"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = companyGold,
                            )
                            Text(
                                text = if (effectiveNif.isNotBlank()) {
                                    "NIF da Empresa: $effectiveNif"
                                } else if (effectiveTier == AuthorAccountTier.COMPANY_VERIFIED) {
                                    "Identidade comercial e NIF validados pela equipa Konexão."
                                } else {
                                    "Conta empresarial registada no ecossistema Konexão."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }

                        AuthorAccountTier.VERIFIED -> {
                            Text(
                                text = "Identidade Verificada",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF1565C0),
                            )
                            Text(
                                text = "Utilizador confirmado com Bilhete de Identidade e selfie.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }

                        AuthorAccountTier.VERIFIED,
                        AuthorAccountTier.EDITORIAL_AI -> {
                            Text(
                                text = "Identidade Verificada",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF1565C0),
                            )
                            Text(
                                text = if (effectiveBio.isNotBlank()) effectiveBio else "Perfil com identidade e credenciais verificadas na Konexão.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }

                        AuthorAccountTier.BASIC -> {
                            Text(
                                text = "Membro Konexão",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Perfil pessoal na Konexão. Conecte-se para conversar.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    if (effectiveBio.isNotBlank()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        Text(
                            text = effectiveBio,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            // 3. Métricas de Atividade (Publicações, Conexões, Alcances, Reações)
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
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        )
                        Text(
                            text = "Publicações",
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
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        )
                        Text(
                            text = "Conexões",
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
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        )
                        Text(
                            text = "Alcances",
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
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        )
                        Text(
                            text = "Reações",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }

            // 4. Secção de Conexão & Chat (Comercial: chat aberto; Pessoa: Pedido -> Aceite -> Enviar mensagem)
            val isCommercialAuthor = effectiveTier == AuthorAccountTier.COMPANY ||
                effectiveTier == AuthorAccountTier.COMPANY_VERIFIED
            when {
                author.isSelf -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Este é o teu perfil público visto por outros utilizadores.",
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
                                text = "Conectado em Konexões",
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
                                text = if (isCommercialAuthor) "Enviar mensagem à Empresa" else "Enviar mensagem",
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    } else {
                        // Agentes não possuem chat privado: apenas interações normais (conectar, comentários, reações)
                        OutlinedButton(
                            onClick = {
                                author.onUnfollowAgent()
                                currentConnectionStatus = null
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("author_sheet_unfollow_agent_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PersonRemove,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Desconectar")
                        }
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
                            Text("Enviar mensagem à Empresa", fontWeight = FontWeight.Bold)
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("author_sheet_pending_hint"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = if (author.isSeed) {
                                    "Pedido de conexão enviado para ${author.name}. A aguardar confirmação."
                                } else {
                                    "Pedido enviado! Assim que ${author.name} aceitar, receberás uma notificação."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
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
                        Text("Conexão enviada", fontWeight = FontWeight.Bold)
                    }

                    if (author.onCancelRequest != null) {
                        TextButton(
                            onClick = {
                                author.onCancelRequest.invoke()
                                currentConnectionStatus = null
                            },
                            modifier = Modifier.testTag("author_sheet_cancel_request_button"),
                        ) {
                            Text("Cancelar pedido")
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
                            Text("Enviar mensagem à Empresa", fontWeight = FontWeight.Bold)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "${author.name} enviou-te um pedido de conexão.",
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
                        Text("Aceitar Conexão", fontWeight = FontWeight.Bold)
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
                            Text("Enviar mensagem à Empresa", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("author_sheet_chat_locked_hint"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PersonAdd,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = if (author.isSeed) {
                                        "Conecte-se para acompanhar as novidades e publicações deste perfil."
                                    } else {
                                        "Envie um pedido de conexão. Só depois de ser aceite poderá enviar mensagens."
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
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
                            Text("Conectar à Empresa", fontWeight = FontWeight.Bold)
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
                                text = "Conectar",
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
                val isHttp = filename.startsWith("http://") || filename.startsWith("https://")
                val file = remember(filename, isHttp) {
                    if (isHttp) null else repository.resolveMediaFile(filename)?.takeIf { it.exists() }
                }
                val modelData = if (isHttp) filename else file

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    if (modelData != null) {
                        AsyncImage(
                            model = ImageRequest.Builder(context).data(modelData).crossfade(true).build(),
                            contentDescription = "Imagem em tela cheia",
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
                        .size(44.dp)
                        .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                        .testTag("fullscreen_image_close"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Fechar",
                        tint = Color.White,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PublicationOptionsDialog(
    title: String,
    text: String,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    var translated by remember { mutableStateOf<String?>(null) }
    var isSpeaking by remember { mutableStateOf(false) }
    var ttsReady by remember { mutableStateOf(false) }
    var ttsInitFailed by remember { mutableStateOf(false) }
    var pendingSpeak by remember { mutableStateOf(false) }

    fun currentSpeechText(): String {
        val spokenBody = (translated ?: text).trim()
        return listOf(title.trim(), spokenBody)
            .filter { it.isNotBlank() }
            .joinToString(". ")
            .replace("📌 Fonte:", "Fonte:")
    }

    val ttsInstance = remember(context) {
        var engineRef: TextToSpeech? = null
        val engine = TextToSpeech(context.applicationContext) { status ->
            mainHandler.post {
                if (status == TextToSpeech.SUCCESS) {
                    val engineObj = engineRef ?: return@post
                    val locales = listOf(
                        Locale("pt", "AO"),
                        Locale("pt", "PT"),
                        Locale("pt", "BR"),
                        Locale.getDefault(),
                    )
                    for (loc in locales) {
                        val res = engineObj.setLanguage(loc)
                        if (res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED) {
                            break
                        }
                    }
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
            Toast.makeText(context, "Leitor de áudio não disponível neste aparelho.", Toast.LENGTH_SHORT).show()
            return
        }
        if (!ttsReady) {
            pendingSpeak = true
            Toast.makeText(context, "A iniciar leitor de áudio...", Toast.LENGTH_SHORT).show()
            return
        }
        val fullSpeech = currentSpeechText()
        if (fullSpeech.isBlank()) return

        val utteranceId = "konexao_tts_${SystemClock.uptimeMillis()}"
        val res = ttsInstance.speak(fullSpeech, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        if (res == TextToSpeech.ERROR) {
            isSpeaking = false
            Toast.makeText(context, "Não foi possível reproduzir o áudio neste aparelho.", Toast.LENGTH_SHORT).show()
        } else {
            isSpeaking = true
        }
    }

    AlertDialog(
        onDismissRequest = {
            stopAudio()
            onDismiss()
        },
        title = { Text("Opções da Publicação") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (title.isNotBlank()) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                if (text.isNotBlank()) {
                    Text(
                        text = translated ?: text,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                if (translated != null) {
                    Text(
                        text = "Tradução para o idioma do sistema (Konexão)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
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
                        Text(if (isSpeaking) "Parar áudio" else "Ouvir áudio")
                    }
                    TextButton(
                        onClick = {
                            translated = if (translated == null) {
                                "Tradução [PT/Sistema]: $text"
                            } else {
                                null
                            }
                        },
                        modifier = Modifier.testTag("post_options_translate"),
                    ) {
                        Text(if (translated == null) "Traduzir" else "Original")
                    }
                    TextButton(
                        onClick = {
                            val toCopy = listOf(title.trim(), text.trim())
                                .filter { it.isNotBlank() }
                                .joinToString("\n\n")
                            clipboardManager.setText(AnnotatedString(toCopy))
                            Toast.makeText(context, "Texto copiado para a área de transferência!", Toast.LENGTH_SHORT).show()
                            stopAudio()
                            onDismiss()
                        },
                        modifier = Modifier.testTag("post_options_copy"),
                    ) {
                        Text("Copiar")
                    }
                    TextButton(
                        onClick = {
                            stopAudio()
                            onDismiss()
                        },
                        modifier = Modifier.testTag("post_options_close"),
                    ) {
                        Text("Fechar")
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
    val uriHandler = LocalUriHandler.current
    val annotated = remember(text, linkColor) {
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
                                    Toast.makeText(context, "Não foi possível abrir o link.", Toast.LENGTH_SHORT).show()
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
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    var isDownloading by remember(attachment.url) { mutableStateOf(false) }

    val kindUpper = attachment.kind.uppercase()
    val isPdf = attachment.fileName.endsWith(".pdf", ignoreCase = true) ||
        attachment.mimeType.contains("pdf", ignoreCase = true)
    val iconVector = when {
        kindUpper == "VIDEO" -> Icons.Outlined.VideoLibrary
        kindUpper == "AUDIO" -> Icons.Outlined.AudioFile
        isPdf -> Icons.Outlined.PictureAsPdf
        kindUpper == "DOCUMENT" -> Icons.Outlined.Description
        else -> Icons.AutoMirrored.Outlined.InsertDriveFile
    }
    val kindLabel = if (isPdf) "PDF" else PublishAttachmentCodec.kindDisplayLabel(kindUpper)

    fun triggerDownload() {
        if (isDownloading) return
        ChatFileHelper.downloadAndOpenFile(
            context = context,
            url = attachment.url,
            filename = attachment.fileName,
            mimeType = attachment.mimeType,
        ) { downloading, feedback ->
            isDownloading = downloading
            if (!feedback.isNullOrBlank()) {
                Toast.makeText(context, feedback, Toast.LENGTH_SHORT).show()
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { triggerDownload() }
            .testTag("publish_attachment_card"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = iconVector,
                    contentDescription = kindLabel,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = attachment.fileName,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "$kindLabel • ${attachment.sizeLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable {
                            runCatching { uriHandler.openUri(attachment.url) }.onFailure {
                                Toast.makeText(context, "Não foi possível abrir o link.", Toast.LENGTH_SHORT).show()
                            }
                        }
                        .padding(vertical = 2.dp)
                        .testTag("publish_attachment_link"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Link,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = attachment.url,
                        style = MaterialTheme.typography.labelSmall.copy(
                            textDecoration = TextDecoration.Underline,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(
                onClick = { triggerDownload() },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("publish_attachment_download"),
            ) {
                if (isDownloading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = accentColor,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Download,
                        contentDescription = "Baixar ${attachment.fileName}",
                        tint = accentColor,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun ExpandableTextWithCopyTranslate(
    text: String,
    modifier: Modifier = Modifier,
    linkColor: Color = MaterialTheme.colorScheme.primary,
    title: String = "",
    titleStyle: TextStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 17.sp),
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
            parsed.attachments.joinToString("\n\n") { "${it.fileName} (${it.sizeLabel})\n${it.url}" }
        }
    }

    if (showDialog) {
        PublicationOptionsDialog(
            title = displayTitle,
            text = dialogBody,
            onDismiss = { showDialog = false },
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)),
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
                                } else {
                                    onOpenDetails?.invoke()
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
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        linkColor = linkColor,
                        maxLines = if (isExpanded) Int.MAX_VALUE else 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (cleanText.length > 70 || cleanText.lines().size > 2) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (isExpanded) "Ver menos ▲" else "Ver mais ▼",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = linkColor,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { isExpanded = !isExpanded }
                                    .padding(top = 2.dp, end = 6.dp),
                            )
                            if (isExpanded && onOpenDetails != null) {
                                Text(
                                    text = "Ver detalhes →",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable(onClick = onOpenDetails)
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                )
                            }
                        }
                    } else if (isExpanded && onOpenDetails != null) {
                        Text(
                            text = "Ver detalhes →",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(onClick = onOpenDetails)
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }

        if (parsed.attachments.isNotEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                parsed.attachments.forEach { attachment ->
                    PublishAttachmentFeedCard(
                        attachment = attachment,
                        accentColor = linkColor,
                    )
                }
            }
        }
    }
}
