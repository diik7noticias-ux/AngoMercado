package com.example.ui.components

import android.os.SystemClock
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.AddReaction
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.EmotionalCategory
import com.example.data.FeedType
import com.example.data.ProductEntity
import com.example.data.ProductMediaType
import com.example.data.ProductRepository
import com.example.data.ReactionEmojis
import com.example.data.SocialFeedPostEntity
import com.example.i18n.AppI18n
import com.example.i18n.LocalAppLanguage
import com.example.i18n.tr
import com.example.i18n.trBadge
import com.example.i18n.trFormat
import com.example.ui.theme.LocalKonexaoThemeGradient
import com.example.ui.theme.iosTabular
import com.example.util.FormatUtils
import com.example.util.PublishAttachmentCodec
import com.example.util.ShareHelper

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
