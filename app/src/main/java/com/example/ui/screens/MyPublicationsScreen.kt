package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LockPerson
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.PopupProperties
import android.os.SystemClock
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.EmotionalCategory
import com.example.data.FeedType
import com.example.data.ProductEntity
import com.example.data.ProductMediaType
import com.example.data.ProductRepository
import com.example.data.SellerProfileEntity
import com.example.data.SocialFeedPostEntity
import com.example.i18n.AppI18n
import com.example.i18n.LocalAppLanguage
import com.example.i18n.tr
import com.example.i18n.trFormat
import com.example.ui.components.PostStatisticsBottomSheet
import com.example.util.FormatUtils
import com.example.util.PublishAttachmentCodec
import com.example.util.ShareHelper

private enum class MyPublicationStatusFilter {
    ALL,
    ACTIVE,
    SPONSORED,
    EXPIRED,
}

private enum class ManageMediaKind {
    NONE,
    IMAGE,
    VIDEO,
    AUDIO,
    DOCUMENT,
}

private data class ManagePublicationItem(
    val id: String,
    val stableKey: String,
    val title: String,
    val previewDescription: String,
    val badgeOrPrice: String,
    val isPriceHighlight: Boolean,
    val createdAt: Long,
    val isExpired: Boolean,
    val isSponsored: Boolean,
    val statusText: String,
    val mediaKind: ManageMediaKind,
    val previewMediaPath: String,
    val viewsCount: Int,
    val commentsCount: Int,
    val reactionsCount: Int,
    val fallbackRegionStats: Map<String, Int>,
    val product: ProductEntity? = null,
    val socialPost: SocialFeedPostEntity? = null,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyPublicationsScreen(
    sellerProfile: SellerProfileEntity?,
    allProducts: List<ProductEntity>,
    comunidadePosts: List<SocialFeedPostEntity>,
    mundoPosts: List<SocialFeedPostEntity>,
    repository: ProductRepository,
    onBack: () -> Unit,
    onOpenLogin: () -> Unit,
    onProductClick: (String) -> Unit,
    onSocialPostClick: (SocialFeedPostEntity) -> Unit,
    onEditProduct: (ProductEntity) -> Unit,
    onDeleteProduct: (ProductEntity) -> Unit,
    onSponsorProduct: (ProductEntity) -> Unit,
    onRenewProduct: (ProductEntity) -> Unit,
    onEditSocial: (SocialFeedPostEntity) -> Unit,
    onDeleteSocial: (SocialFeedPostEntity) -> Unit,
    onSponsorSocial: (SocialFeedPostEntity) -> Unit,
    onRenewSocial: (SocialFeedPostEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedFilter by rememberSaveable { mutableStateOf(MyPublicationStatusFilter.ALL) }
    val currentLanguage = LocalAppLanguage.current
    val now = remember(allProducts, comunidadePosts, mundoPosts) { System.currentTimeMillis() }

    val allOwnItems = remember(allProducts, comunidadePosts, mundoPosts, sellerProfile, now, currentLanguage) {
        val prof = sellerProfile ?: return@remember emptyList()

        val ownProducts = allProducts
            .filter { item ->
                (prof.contact.isNotBlank() && item.sellerContact == prof.contact) ||
                    (prof.deviceId.isNotBlank() && item.sellerContact == prof.deviceId) ||
                    (prof.name.isNotBlank() && item.sellerName.equals(prof.name, ignoreCase = true))
            }
            .map { product ->
                val parsed = PublishAttachmentCodec.extract(product.description)
                val cleanTitle = PublishAttachmentCodec.cleanTitleIfAutoAttachment(product.title, parsed)
                    .ifBlank { product.title }
                val cleanDesc = PublishAttachmentCodec.friendlyPreviewText(product.description)
                val filenames = product.mediaFilenames()
                val firstAttachment = parsed.attachments.firstOrNull()
                val isVideoProduct = product.mediaTypeEnum() == ProductMediaType.VIDEO ||
                    firstAttachment?.kind.equals("VIDEO", ignoreCase = true)
                val isAudio = firstAttachment?.kind.equals("AUDIO", ignoreCase = true)
                val isDoc = firstAttachment != null && !isVideoProduct && !isAudio

                val previewPath = when {
                    product.thumbnailPath.isNotBlank() -> product.thumbnailPath
                    !firstAttachment?.thumbnailUrl.isNullOrBlank() -> firstAttachment!!.thumbnailUrl
                    filenames.isNotEmpty() && !isVideoProduct -> filenames.first()
                    else -> ""
                }
                val mediaKind = when {
                    isVideoProduct -> ManageMediaKind.VIDEO
                    isAudio -> ManageMediaKind.AUDIO
                    isDoc -> ManageMediaKind.DOCUMENT
                    previewPath.isNotBlank() -> ManageMediaKind.IMAGE
                    else -> ManageMediaKind.NONE
                }

                val expired = product.isExpired(now)
                val sponsored = !expired && product.isSponsorActive(now)
                val statusText = when {
                    expired -> AppI18n.get("Expirada")
                    sponsored -> AppI18n.format("Patrocinada • %s", product.remainingSponsorFormatted(now))
                    else -> AppI18n.format("Ativa • %s", product.remainingFormatted(now))
                }
                val regionFallback = product.regionReachMap().ifEmpty {
                    mapOf(product.originProvince.ifBlank { "Luanda" } to product.viewsCount)
                }

                ManagePublicationItem(
                    id = product.id,
                    stableKey = "manage_product_${product.id}",
                    title = cleanTitle,
                    previewDescription = cleanDesc,
                    badgeOrPrice = FormatUtils.formatPrice(product.priceKwanza, product.priceOnRequest),
                    isPriceHighlight = true,
                    createdAt = product.createdAt,
                    isExpired = expired,
                    isSponsored = sponsored,
                    statusText = statusText,
                    mediaKind = mediaKind,
                    previewMediaPath = previewPath,
                    viewsCount = product.viewsCount,
                    commentsCount = product.commentsCount,
                    reactionsCount = product.effectiveReactionCounts().values.sum(),
                    fallbackRegionStats = regionFallback,
                    product = product,
                )
            }

        val ownSocialPosts = (comunidadePosts + mundoPosts)
            .distinctBy { it.id }
            .filter { post ->
                !post.isSeed && (
                    (prof.deviceId.isNotBlank() && post.authorId == prof.deviceId) ||
                        (prof.contact.isNotBlank() && post.authorId == prof.contact) ||
                        (prof.name.isNotBlank() && post.authorName.equals(prof.name, ignoreCase = true))
                    )
            }
            .map { post ->
                val parsed = PublishAttachmentCodec.extract(post.description)
                val cleanTitle = PublishAttachmentCodec.cleanTitleIfAutoAttachment(post.title, parsed)
                    .ifBlank {
                        when {
                            post.title.isNotBlank() -> post.title
                            post.feedType == FeedType.MUNDO -> AppI18n.get("Notícia")
                            else -> AppI18n.get("Publicação")
                        }
                    }
                val cleanDesc = PublishAttachmentCodec.friendlyPreviewText(post.description)
                val filenames = post.mediaFilenames()
                val firstAttachment = parsed.attachments.firstOrNull()
                val isVideo = firstAttachment?.kind.equals("VIDEO", ignoreCase = true)
                val isAudio = firstAttachment?.kind.equals("AUDIO", ignoreCase = true)
                val isDoc = firstAttachment != null && !isVideo && !isAudio

                val previewPath = when {
                    !firstAttachment?.thumbnailUrl.isNullOrBlank() -> firstAttachment!!.thumbnailUrl
                    filenames.isNotEmpty() -> filenames.first()
                    else -> ""
                }
                val mediaKind = when {
                    isVideo -> ManageMediaKind.VIDEO
                    isAudio -> ManageMediaKind.AUDIO
                    isDoc -> ManageMediaKind.DOCUMENT
                    previewPath.isNotBlank() -> ManageMediaKind.IMAGE
                    else -> ManageMediaKind.NONE
                }

                val expired = post.isExpired(now)
                val sponsored = !expired && post.isSponsorActive(now)
                val statusText = when {
                    expired -> AppI18n.get("Expirada")
                    sponsored -> AppI18n.format("Patrocinada • %s", post.remainingSponsorFormatted(now))
                    else -> AppI18n.format("Ativa • %s", post.remainingFormatted(now))
                }
                val catLabel = when {
                    post.feedType == FeedType.MUNDO -> AppI18n.get("Notícia")
                    post.emotionalCategory.isNotBlank() -> AppI18n.categoryDisplay(EmotionalCategory.labelOf(post.emotionalCategory))
                    else -> AppI18n.get("Publicação")
                }
                val prov = post.authorLocation.substringAfterLast(',').trim().ifBlank { "Angola" }

                ManagePublicationItem(
                    id = post.id,
                    stableKey = "manage_social_${post.id}",
                    title = cleanTitle,
                    previewDescription = cleanDesc,
                    badgeOrPrice = catLabel,
                    isPriceHighlight = false,
                    createdAt = post.createdAt,
                    isExpired = expired,
                    isSponsored = sponsored,
                    statusText = statusText,
                    mediaKind = mediaKind,
                    previewMediaPath = previewPath,
                    viewsCount = post.viewsCount,
                    commentsCount = post.commentsCount,
                    reactionsCount = post.effectiveReactionCounts().values.sum(),
                    fallbackRegionStats = mapOf(prov to post.viewsCount),
                    socialPost = post,
                )
            }

        (ownProducts + ownSocialPosts).sortedByDescending { it.createdAt }
    }

    val activeCount = remember(allOwnItems) { allOwnItems.count { !it.isExpired } }
    val sponsoredCount = remember(allOwnItems) { allOwnItems.count { it.isSponsored } }
    val expiredCount = remember(allOwnItems) { allOwnItems.count { it.isExpired } }

    val displayedItems = remember(allOwnItems, selectedFilter) {
        when (selectedFilter) {
            MyPublicationStatusFilter.ALL -> allOwnItems
            MyPublicationStatusFilter.ACTIVE -> allOwnItems.filter { !it.isExpired }
            MyPublicationStatusFilter.SPONSORED -> allOwnItems.filter { it.isSponsored }
            MyPublicationStatusFilter.EXPIRED -> allOwnItems.filter { it.isExpired }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = tr("Minhas Publicações"),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                        if (sellerProfile != null) {
                            Text(
                                text = if (allOwnItems.size == 1) {
                                    trFormat("%d publicação", allOwnItems.size)
                                } else {
                                    trFormat("%d publicações", allOwnItems.size)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("my_publications_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = tr("Voltar"),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (sellerProfile == null) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 460.dp)
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LockPerson,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(56.dp),
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = tr("Entre na sua conta"),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = tr("Inicie sessão para editar, eliminar, patrocinar e ver as estatísticas das suas publicações."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Button(
                        onClick = onOpenLogin,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("my_publications_login_button"),
                    ) {
                        Text(tr("Entrar / Criar Conta"))
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxSize(),
                ) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        item {
                            FilterChip(
                                selected = selectedFilter == MyPublicationStatusFilter.ALL,
                                onClick = { selectedFilter = MyPublicationStatusFilter.ALL },
                                label = { Text(trFormat("Todas (%d)", allOwnItems.size)) },
                                modifier = Modifier.testTag("my_pub_filter_all"),
                            )
                        }
                        item {
                            FilterChip(
                                selected = selectedFilter == MyPublicationStatusFilter.ACTIVE,
                                onClick = { selectedFilter = MyPublicationStatusFilter.ACTIVE },
                                label = { Text(trFormat("Ativas (%d)", activeCount)) },
                                modifier = Modifier.testTag("my_pub_filter_active"),
                            )
                        }
                        item {
                            FilterChip(
                                selected = selectedFilter == MyPublicationStatusFilter.SPONSORED,
                                onClick = { selectedFilter = MyPublicationStatusFilter.SPONSORED },
                                label = { Text(trFormat("Patrocinadas (%d)", sponsoredCount)) },
                                modifier = Modifier.testTag("my_pub_filter_sponsored"),
                            )
                        }
                        item {
                            FilterChip(
                                selected = selectedFilter == MyPublicationStatusFilter.EXPIRED,
                                onClick = { selectedFilter = MyPublicationStatusFilter.EXPIRED },
                                label = { Text(trFormat("Expiradas (%d)", expiredCount)) },
                                modifier = Modifier.testTag("my_pub_filter_expired"),
                            )
                        }
                    }

                    if (displayedItems.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(28.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Campaign,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(56.dp),
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = if (allOwnItems.isEmpty()) {
                                    tr("Ainda sem publicações")
                                } else {
                                    tr("Sem publicações neste filtro")
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (allOwnItems.isEmpty()) {
                                    tr("As publicações criadas com a sua conta vão aparecer aqui para editar, patrocinar e acompanhar estatísticas.")
                                } else {
                                    tr("Altere o filtro acima para ver as suas restantes publicações.")
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("my_publications_list"),
                        ) {
                            items(displayedItems, key = { it.stableKey }) { item ->
                                MyPublicationManageCard(
                                    item = item,
                                    repository = repository,
                                    currentInviteCode = sellerProfile.accountNumber,
                                    onOpenDetails = {
                                        item.product?.let { onProductClick(it.id) }
                                            ?: item.socialPost?.let { onSocialPostClick(it) }
                                    },
                                    onEdit = {
                                        item.product?.let(onEditProduct)
                                            ?: item.socialPost?.let(onEditSocial)
                                    },
                                    onDelete = {
                                        item.product?.let(onDeleteProduct)
                                            ?: item.socialPost?.let(onDeleteSocial)
                                    },
                                    onSponsor = {
                                        item.product?.let(onSponsorProduct)
                                            ?: item.socialPost?.let(onSponsorSocial)
                                    },
                                    onRenew = {
                                        item.product?.let(onRenewProduct)
                                            ?: item.socialPost?.let(onRenewSocial)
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

@Composable
private fun MyPublicationManageCard(
    item: ManagePublicationItem,
    repository: ProductRepository,
    currentInviteCode: String,
    onOpenDetails: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onSponsor: () -> Unit,
    onRenew: () -> Unit,
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val currentLanguage = LocalAppLanguage.current

    var showMoreMenu by remember { mutableStateOf(false) }
    var lastMoreMenuDismissMs by remember { mutableLongStateOf(0L) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showStatsSheet by remember { mutableStateOf(false) }

    val sponsorAmber = Color(0xFFD97706)
    val activeGreen = Color(0xFF16A34A)
    val warmGoldBorder = Color(0xFFE0B47E)

    val formattedTime = remember(item.createdAt, currentLanguage) {
        FormatUtils.formatPublicationDateTime(item.createdAt)
    }

    BackHandler(enabled = showMoreMenu) {
        showMoreMenu = false
        lastMoreMenuDismissMs = SystemClock.uptimeMillis()
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(tr("Tens a certeza que queres eliminar?")) },
            text = { Text(trFormat("Esta ação remove \"%s\" e os ficheiros associados.", item.title)) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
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
        PostStatisticsBottomSheet(
            postId = item.id,
            title = item.title,
            viewsCount = item.viewsCount,
            commentsCount = item.commentsCount,
            reactionsCount = item.reactionsCount,
            repository = repository,
            regionStats = item.fallbackRegionStats,
            onDismiss = { showStatsSheet = false },
        )
    }

    val statusBg = when {
        item.isExpired -> MaterialTheme.colorScheme.error.copy(alpha = 0.16f)
        item.isSponsored -> sponsorAmber.copy(alpha = 0.18f)
        else -> activeGreen.copy(alpha = 0.16f)
    }
    val statusColor = when {
        item.isExpired -> MaterialTheme.colorScheme.error
        item.isSponsored -> Color(0xFFF59E0B)
        else -> Color(0xFF22C55E)
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (item.isSponsored) 1.5.dp else 1.dp,
            color = when {
                item.isExpired -> MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                item.isSponsored -> warmGoldBorder
                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
            },
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onOpenDetails)
            .testTag("manage_card_${item.id}"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 1. Linha superior: Estado da publicação + Data à esquerda | Preço / Categoria à direita
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = statusBg,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            if (item.isSponsored) {
                                Icon(
                                    imageVector = Icons.Filled.Bolt,
                                    contentDescription = null,
                                    tint = statusColor,
                                    modifier = Modifier.size(12.dp),
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Schedule,
                                    contentDescription = null,
                                    tint = statusColor,
                                    modifier = Modifier.size(12.dp),
                                )
                            }
                            Text(
                                text = item.statusText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                ),
                                color = statusColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Text(
                        text = formattedTime,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                if (item.isPriceHighlight) {
                    Text(
                        text = item.badgeOrPrice,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color(0xFFFBBF24),
                        maxLines = 1,
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        Text(
                            text = item.badgeOrPrice,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            maxLines = 1,
                        )
                    }
                }
            }

            // 2. Corpo compacto: Miniatura de mídia (se existir) + Título e resumo
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (item.mediaKind != ManageMediaKind.NONE) {
                    ManageMediaThumbnail(
                        mediaKind = item.mediaKind,
                        path = item.previewMediaPath,
                        title = item.title,
                        repository = repository,
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (item.previewDescription.isNotBlank()) {
                        Text(
                            text = item.previewDescription,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                thickness = 1.dp,
            )

            // 3. Margem inferior: Ação contextual à esquerda | Menu 3 pontos (⋮) na margem inferior direita
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (item.isExpired) {
                    OutlinedButton(
                        onClick = onRenew,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("manage_renew_${item.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = tr("Republicar 48h"),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        )
                    }
                } else if (!item.isSponsored) {
                    TextButton(
                        onClick = onSponsor,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("manage_quick_sponsor_${item.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = null,
                            tint = sponsorAmber,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = tr("Patrocinar"),
                            color = sponsorAmber,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = null,
                            tint = sponsorAmber,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = tr("Em destaque no feed"),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = sponsorAmber,
                        )
                    }
                }

                Box {
                    IconButton(
                        onClick = {
                            val nowClick = SystemClock.uptimeMillis()
                            if (showMoreMenu) {
                                showMoreMenu = false
                                lastMoreMenuDismissMs = nowClick
                            } else if (nowClick - lastMoreMenuDismissMs > 250L) {
                                showMoreMenu = true
                            }
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("manage_more_${item.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = tr("Opções da publicação"),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
                            text = { Text(tr("✏️ Editar")) },
                            leadingIcon = {
                                Icon(imageVector = Icons.Outlined.Edit, contentDescription = null)
                            },
                            onClick = {
                                showMoreMenu = false
                                onEdit()
                            },
                            modifier = Modifier.testTag("manage_edit_${item.id}"),
                        )
                        DropdownMenuItem(
                            text = { Text(tr("🗑️ Eliminar"), color = MaterialTheme.colorScheme.error) },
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
                            modifier = Modifier.testTag("manage_delete_${item.id}"),
                        )
                        DropdownMenuItem(
                            text = { Text(tr("⚡ Patrocinar")) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Bolt,
                                    contentDescription = null,
                                    tint = sponsorAmber,
                                )
                            },
                            onClick = {
                                showMoreMenu = false
                                onSponsor()
                            },
                            modifier = Modifier.testTag("manage_sponsor_${item.id}"),
                        )
                        DropdownMenuItem(
                            text = { Text(tr("🔗 Partilhar")) },
                            leadingIcon = {
                                Icon(imageVector = Icons.Outlined.Share, contentDescription = null)
                            },
                            onClick = {
                                showMoreMenu = false
                                val shareUrl = ShareHelper.buildPostShareUrl(
                                    inviteCode = currentInviteCode,
                                    postId = item.id,
                                    isProduct = item.product != null,
                                )
                                clipboardManager.setText(AnnotatedString(shareUrl))
                                Toast.makeText(context, AppI18n.get("Link copiado! A partilhar..."), Toast.LENGTH_SHORT).show()
                                ShareHelper.sharePostLink(context, item.title, shareUrl)
                            },
                            modifier = Modifier.testTag("manage_share_${item.id}"),
                        )
                        DropdownMenuItem(
                            text = { Text(tr("📊 Estatísticas")) },
                            leadingIcon = {
                                Icon(imageVector = Icons.Outlined.BarChart, contentDescription = null)
                            },
                            onClick = {
                                showMoreMenu = false
                                showStatsSheet = true
                            },
                            modifier = Modifier.testTag("manage_stats_${item.id}"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ManageMediaThumbnail(
    mediaKind: ManageMediaKind,
    path: String,
    title: String,
    repository: ProductRepository,
) {
    val context = LocalContext.current
    val isHttp = path.startsWith("http://") || path.startsWith("https://")
    val localFile = remember(path, isHttp) {
        if (path.isBlank() || isHttp) null else repository.resolveMediaFile(path)?.takeIf { it.exists() }
    }
    val modelData = if (isHttp) path else localFile

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(80.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        if (modelData != null && (mediaKind == ManageMediaKind.IMAGE || mediaKind == ManageMediaKind.VIDEO)) {
            AsyncImage(
                model = ImageRequest.Builder(context).data(modelData).crossfade(true).build(),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                modifier = Modifier.fillMaxSize(),
            )
            if (mediaKind == ManageMediaKind.VIDEO) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.65f),
                    modifier = Modifier.size(30.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Videocam,
                            contentDescription = tr("Vídeo"),
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        } else {
            val icon = when (mediaKind) {
                ManageMediaKind.VIDEO -> Icons.Outlined.Videocam
                ManageMediaKind.AUDIO -> Icons.Outlined.Mic
                else -> Icons.Outlined.Description
            }
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp),
            )
        }
    }
}
