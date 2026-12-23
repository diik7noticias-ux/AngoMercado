package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.ConnectionStatus
import com.example.data.ProductCommentEntity
import com.example.data.ProductEntity
import com.example.data.ProductMediaType
import com.example.data.ProductRepository
import com.example.data.SellerProfileEntity
import com.example.i18n.AppI18n
import com.example.i18n.tr
import com.example.i18n.trCategory
import com.example.i18n.trFormat
import com.example.ui.GuestCommenterMemory
import com.example.ui.components.AuthorProfileBottomSheet
import com.example.ui.components.AuthorProfileSheetData
import com.example.ui.components.LinkifiedText
import com.example.ui.components.PublishAttachmentFeedCard
import com.example.ui.components.ThreadedCommentsBottomSheet
import com.example.ui.components.inferAuthorAccountTier
import com.example.ui.components.isAuthorPresentOnline
import com.example.ui.theme.iosTabular
import com.example.util.FormatUtils
import com.example.util.PublishAttachmentCodec
import com.example.util.ShareHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProductDetailScreen(
    product: ProductEntity?,
    repository: ProductRepository,
    onBack: () -> Unit,
    onToggleFeatured: (ProductEntity) -> Unit,
    onDeleteProduct: (ProductEntity) -> Unit,
    onToggleLike: (ProductEntity) -> Unit = {},
    onToggleFire: (ProductEntity) -> Unit = {},
    onRenewProduct: (ProductEntity) -> Unit = {},
    onAddComment: (
        productId: String,
        authorName: String,
        authorLocation: String,
        text: String,
        parentCommentId: String?,
        guestProvince: String?,
        guestMunicipality: String?,
        onResult: (Result<Unit>) -> Unit,
    ) -> Unit = { _, _, _, _, _, _, _, onResult -> onResult(Result.success(Unit)) },
    onObserveComments: (String) -> Flow<List<ProductCommentEntity>> = { emptyFlow() },
    sellerProfile: SellerProfileEntity? = null,
    guestCommenter: GuestCommenterMemory = GuestCommenterMemory(),
    deviceProvince: String? = null,
    onDeviceProvinceResolved: (String) -> Unit = {},
    onRequestDeviceProvincePermission: () -> Unit = {},
    openCommentsInitially: Boolean = false,
    onSyncComments: (String) -> Unit = {},
    onRecordView: (String) -> Unit = {},
    connectedPeerNames: Set<String> = emptySet(),
    connectionStatusByPeer: Map<String, String> = emptyMap(),
    onlineAuthorKeys: Set<String> = emptySet(),
    isOnline: Boolean = true,
    onConnectSeller: (ProductEntity, (Boolean) -> Unit) -> Unit = { _, onDone -> onDone(false) },
    onAcceptConnection: (String) -> Unit = {},
    onCancelConnectionRequest: (String) -> Unit = {},
    onDisconnectAuthor: (String) -> Unit = {},
    onOpenTextChat: (ProductEntity) -> Unit = {},
    isLoading: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showCommentsSheet by remember(openCommentsInitially) { mutableStateOf(openCommentsInitially) }
    var showAuthorSheet by remember { mutableStateOf(false) }

    LaunchedEffect(product?.id) {
        product?.id?.let { id ->
            onSyncComments(id)
            onRecordView(id)
        }
    }

    val isOwner = product != null && sellerProfile != null && (
        (sellerProfile.contact.isNotBlank() && sellerProfile.contact == product.sellerContact) ||
            (sellerProfile.name.isNotBlank() && sellerProfile.name.equals(product.sellerName, ignoreCase = true))
        )

    BackHandler(onBack = onBack)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = product?.title ?: tr("Detalhes do Produto"),
                        maxLines = 1,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("detail_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = tr("Voltar"),
                        )
                    }
                },
                actions = {
                    if (product != null) {
                        IconButton(
                            onClick = { ShareHelper.shareProduct(context, product, repository) },
                            modifier = Modifier.testTag("detail_share_icon"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = tr("Partilhar produto"),
                            )
                        }
                        if (isOwner) {
                            IconButton(
                                onClick = { showDeleteDialog = true },
                                modifier = Modifier.testTag("detail_delete_icon"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = tr("Apagar produto"),
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier,
    ) { innerPadding ->
        if (product == null && isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator()
                    Text(
                        text = tr("A carregar publicação..."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            return@Scaffold
        }
        if (product == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = tr("Produto não encontrado."),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            return@Scaffold
        }

        val filenames = product.mediaFilenames()
        val mediaType = product.mediaTypeEnum()
        val isExpired = product.isExpired()
        val remainingHours = product.remainingHours()

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
            ) {
                // Media Gallery or Video Player
                if (mediaType == ProductMediaType.VIDEO && filenames.isNotEmpty()) {
                    val videoFile = repository.resolveMediaFile(filenames.first())
                    if (videoFile != null && videoFile.exists()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 10f)
                                .background(MaterialTheme.colorScheme.onBackground),
                        ) {
                            AndroidView(
                                factory = { ctx ->
                                    VideoView(ctx).apply {
                                        val controller = MediaController(ctx)
                                        controller.setAnchorView(this)
                                        setMediaController(controller)
                                        setVideoURI(Uri.fromFile(videoFile))
                                        setOnPreparedListener { mp ->
                                            mp.isLooping = true
                                            start()
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                } else if (filenames.isNotEmpty()) {
                    val pagerState = rememberPagerState(pageCount = { filenames.size })
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(4f / 3f)
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                    ) {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize(),
                        ) { page ->
                            val file = repository.resolveMediaFile(filenames[page])
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(file)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = trFormat("%s - foto %d", product.title, page + 1),
                                contentScale = ContentScale.Crop,
                                alignment = Alignment.TopCenter,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }

                        if (filenames.size > 1) {
                            Surface(
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(12.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    repeat(filenames.size) { idx ->
                                        val active = pagerState.currentPage == idx
                                        Box(
                                            modifier = Modifier
                                                .size(if (active) 8.dp else 6.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (active) {
                                                        MaterialTheme.colorScheme.surface
                                                    } else {
                                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.45f)
                                                    },
                                                ),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 48h Lifecycle & Renewal Banner (visible only to product owner)
                if (isOwner) {
                    Surface(
                        color = if (isExpired) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isExpired) tr("⚠️ Anúncio Expirado (48h)") else trFormat("⏱ Ativo por mais %d h", remainingHours),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isExpired) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                                Text(
                                    text = if (isExpired) {
                                        tr("Tem 24h na sua conta para republicar antes de ser eliminado")
                                    } else {
                                        tr("Duração de 48h na vitrine (+24h privados para republicar)")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isExpired) MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f),
                                )
                            }

                            Button(
                                onClick = { onRenewProduct(product) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isExpired) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary,
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("detail_renew_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isExpired) tr("Republicar") else tr("+48 Horas"),
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }
                    }
                }

                // Product Info Body
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text(
                                text = trCategory(product.category),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            )
                        }
                        if (product.isWantedRequest()) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                            ) {
                                Text(
                                    text = tr("O QUE PROCURAS"),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                )
                            }
                        }
                        if (product.isSponsorActive() && isOwner) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color(0xFFD97706),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = tr("PATROCINADO"),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                    )
                                }
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Visibility,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = trFormat("%d alcances", product.viewsCount),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium).iosTabular(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Text(
                                text = FormatUtils.formatPublicationDateTime(product.createdAt),
                                style = MaterialTheme.typography.labelSmall.iosTabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }

                    Text(
                        text = product.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )

                    // Price + Negotiable tag
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = FormatUtils.formatPrice(product.priceKwanza, product.priceOnRequest),
                            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold).iosTabular(),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        if (product.isNegotiable) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                            ) {
                                Text(
                                    text = tr("Preço Negociável"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }

                    // Social Interaction Row: Dual Reactions (❤️ Curtir & 🔥 Recomendo) + 💬 Comentários
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            // ❤️ Reaction
                            Row(
                                modifier = Modifier
                                    .clickable { onToggleLike(product) }
                                    .padding(8.dp)
                                    .testTag("detail_reaction_like"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = if (product.userLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                    contentDescription = tr("Curtir"),
                                    tint = if (product.userLiked) Color(0xFFE53935) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp),
                                )
                                Text(
                                    text = "${product.likesCount}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = if (product.userLiked) FontWeight.Bold else FontWeight.Normal,
                                    color = if (product.userLiked) Color(0xFFE53935) else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            // 🔥 Reaction
                            Row(
                                modifier = Modifier
                                    .clickable { onToggleFire(product) }
                                    .padding(8.dp)
                                    .testTag("detail_reaction_fire"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = if (product.userFired) Icons.Filled.LocalFireDepartment else Icons.Outlined.LocalFireDepartment,
                                    contentDescription = tr("Recomendar / Fogo"),
                                    tint = if (product.userFired) Color(0xFFFF6D00) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp),
                                )
                                Text(
                                    text = "${product.firesCount}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = if (product.userFired) FontWeight.Bold else FontWeight.Normal,
                                    color = if (product.userFired) Color(0xFFFF6D00) else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            // 💬 Comments trigger
                            Row(
                                modifier = Modifier
                                    .clickable { showCommentsSheet = true }
                                    .padding(8.dp)
                                    .testTag("detail_comments_button"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ChatBubbleOutline,
                                    contentDescription = tr("Comentários"),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp),
                                )
                                Text(
                                    text = "${product.commentsCount}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }

                    // Seller & Location Card (abre perfil do autor para conectar e conversar)
                    Surface(
                        onClick = { showAuthorSheet = true },
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
                            .testTag("detail_seller_profile_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (product.sellerName.isNotBlank()) {
                                val avatarFile = remember(product.sellerAvatarPath) {
                                    repository.resolveMediaFile(product.sellerAvatarPath)?.takeIf { it.exists() }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    if (avatarFile != null) {
                                        AsyncImage(
                                            model = ImageRequest.Builder(context)
                                                .data(avatarFile)
                                                .crossfade(true)
                                                .build(),
                                            contentDescription = trFormat("Foto de %s", product.sellerName),
                                            contentScale = ContentScale.Crop,
                                            alignment = Alignment.TopCenter,
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Outlined.AccountCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(
                                            text = if (product.isWantedRequest()) {
                                                trFormat("Procurado por: %s", product.sellerName)
                                            } else {
                                                trFormat("Anunciante: %s", product.sellerName)
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        if (product.sellerVerified) {
                                            Icon(
                                                imageVector = Icons.Filled.Verified,
                                                contentDescription = tr("Vendedor Verificado com BI"),
                                                tint = Color(0xFF1E88E5),
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.LocationOn,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = trFormat("Localização: %s, %s (Angola)", product.originMunicipality, product.originProvince),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            if (product.targetProvince.isNotBlank() &&
                                (product.targetProvince != product.originProvince || product.targetMunicipality != product.originMunicipality)
                            ) {
                                Text(
                                    text = trFormat("🚚 Disponível para envio/entrega em: %s, %s", product.targetMunicipality, product.targetProvince),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }

                            Text(
                                text = tr("Toque aqui para visitar o perfil do anunciante, conectar ou conversar"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }

                    // Description & Filebin Attachments Section
                    val parsedDescription = remember(product.description) {
                        PublishAttachmentCodec.extract(product.description)
                    }
                    if (parsedDescription.cleanText.isNotBlank() || parsedDescription.attachments.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (parsedDescription.cleanText.isBlank()) {
                                Text(
                                    text = tr("Anexos da Publicação"),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            if (parsedDescription.cleanText.isNotBlank()) {
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
                                ) {
                                    LinkifiedText(
                                        text = parsedDescription.cleanText,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        linkColor = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(14.dp),
                                    )
                                }
                            }
                            parsedDescription.attachments.forEach { attachment ->
                                PublishAttachmentFeedCard(
                                    attachment = attachment,
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    repository = repository,
                                )
                            }
                        }
                    }

                    // Local storage metadata pill
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Storage,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.tertiary,
                        )
                        Text(
                            text = trFormat("Ficheiros guardados no telemóvel (%s)", FormatUtils.formatBytes(product.totalMediaBytes)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Sponsorship status & share
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            val isSponsored = product.isSponsorActive() && isOwner
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (isSponsored) tr("🔥 Anúncio Patrocinado Ativo") else tr("Partilhar Anúncio"),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                                Text(
                                    text = if (isSponsored) {
                                        val remH = product.remainingSponsorHours()
                                        if (remH > 0) trFormat("Em destaque na vitrine (faltam %dh)", remH)
                                        else tr("Em destaque no topo da vitrine")
                                    } else if (isOwner) {
                                        tr("Para colocar no topo da vitrine, patrocine na Carteira (desde 50 DT).")
                                    } else {
                                        tr("Partilha esta publicação com amigos e contactos.")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                                )
                            }

                            Button(
                                onClick = { ShareHelper.shareProduct(context, product, repository, boostedMessage = isSponsored) },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("boost_share_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.RocketLaunch,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (isSponsored) tr("Partilhar Anúncio Patrocinado") else tr("Partilhar Produto"))
                            }
                        }
                    }

                    // Contact Actions: WhatsApp (registered number) & Call (alternative number if set)
                    val whatsappNumber = product.sellerContact.trim()
                    val callNumber = product.alternativeContact.trim().ifBlank { whatsappNumber }
                    if (whatsappNumber.isNotBlank()) {
                        val cleanDigits = whatsappNumber.filter { it.isDigit() }
                        val internationalPhone = if (cleanDigits.startsWith("244")) {
                            cleanDigits
                        } else if (cleanDigits.length == 9) {
                            "244$cleanDigits"
                        } else {
                            cleanDigits
                        }

                        Button(
                            onClick = {
                                val message = AppI18n.format("Olá %s! Vi o teu anúncio \"%s\" na Konexão.", product.sellerName, product.title)
                                val waIntent = Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://wa.me/$internationalPhone?text=${Uri.encode(message)}"),
                                )
                                context.startActivity(waIntent)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("detail_whatsapp_button"),
                        ) {
                            Text(
                                text = trFormat("Conversar no WhatsApp (%s)", whatsappNumber),
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    if (callNumber.isNotBlank()) {
                        val dialDigits = callNumber.filter { it.isDigit() || it == '+' }
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$dialDigits"))
                                context.startActivity(intent)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("detail_call_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Phone,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (product.alternativeContact.isNotBlank()) {
                                    trFormat("Ligar (%s)", callNumber)
                                } else {
                                    trFormat("Fazer Chamada de Voz (%s)", callNumber)
                                },
                            )
                        }
                    }

                    // Share Normal
                    OutlinedButton(
                        onClick = { ShareHelper.shareProduct(context, product, repository) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("detail_share_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(tr("Partilhar com Amigos"))
                    }

                    if (isOwner) {
                        OutlinedButton(
                            onClick = { showDeleteDialog = true },
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("detail_delete_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(tr("Apagar Anúncio"))
                        }
                    }
                }
            }
        }
    }

    // Threaded Comments Sheet (supports deep-link from notifications)
    if (showCommentsSheet && product != null) {
        val comments by onObserveComments(product.id).collectAsStateWithLifecycle(initialValue = emptyList())
        ThreadedCommentsBottomSheet(
            product = product,
            comments = comments,
            sellerProfile = sellerProfile,
            guestCommenter = guestCommenter,
            deviceProvince = deviceProvince,
            onDeviceProvinceResolved = onDeviceProvinceResolved,
            onRequestDeviceProvincePermission = onRequestDeviceProvincePermission,
            onDismiss = { showCommentsSheet = false },
            onAddComment = { authorName, authorLocation, text, parentCommentId, guestProv, guestMun, onResult ->
                onAddComment(
                    product.id,
                    authorName,
                    authorLocation,
                    text,
                    parentCommentId,
                    guestProv,
                    guestMun,
                    onResult,
                )
            },
        )
    }

    if (showAuthorSheet && product != null) {
        val peerKey = product.sellerName.trim().lowercase()
        val connStatus = connectionStatusByPeer[peerKey]
            ?: if (peerKey in connectedPeerNames) ConnectionStatus.ACCEPTED else null
        val isConnected = connStatus == ConnectionStatus.ACCEPTED
        val isSelf = sellerProfile != null && (
            (sellerProfile.contact.isNotBlank() && sellerProfile.contact == product.sellerContact) ||
                (sellerProfile.name.isNotBlank() && sellerProfile.name.equals(product.sellerName, ignoreCase = true))
            )
        val initialTier = inferAuthorAccountTier(
            badge = when {
                product.isStoreAuthor() && product.sellerVerified -> "Empresa Verificada"
                product.isStoreAuthor() -> "Loja Oficial"
                product.sellerVerified -> "Verificado"
                else -> "Básico"
            },
            isVerified = product.sellerVerified,
            remoteProfile = if (isSelf) sellerProfile else null,
        )
        AuthorProfileBottomSheet(
            author = AuthorProfileSheetData(
                name = product.sellerName.ifBlank { tr("Vendedor Konexão") },
                location = "${product.originMunicipality}, ${product.originProvince}",
                badge = if (product.sellerVerified) "Vendedor Verificado" else "Básico",
                avatarPath = product.sellerAvatarPath,
                accountTier = initialTier,
                isVerified = product.sellerVerified,
                companyNif = if (isSelf) sellerProfile?.companyNif.orEmpty() else "",
                bio = if (isSelf) sellerProfile?.bio.orEmpty() else "",
                maritalStatus = if (isSelf) sellerProfile?.maritalStatus.orEmpty() else "",
                sourceArea = "Konexão",
                lookupContact = product.sellerContact,
                postsCount = 1,
                totalViews = product.viewsCount,
                totalReactions = product.likesCount + product.firesCount,
                connectionsCount = if (isSelf) {
                    maxOf(product.authorConnectionsCount, sellerProfile?.connectionsCount ?: 0)
                } else {
                    product.authorConnectionsCount
                },
                isConnected = isConnected,
                connectionStatus = connStatus,
                isOnline = isAuthorPresentOnline(
                    onlineAuthorKeys = onlineAuthorKeys,
                    authorName = product.sellerName,
                    authorContact = product.sellerContact,
                    isSeed = false,
                    isSelf = isSelf,
                    isLocalDeviceOnline = isOnline,
                ),
                isSelf = isSelf,
                onConnect = { onDone -> onConnectSeller(product, onDone) },
                onAcceptIncoming = { onAcceptConnection(product.sellerName) },
                onCancelRequest = { onCancelConnectionRequest(product.sellerName) },
                onDisconnect = { onDisconnectAuthor(product.sellerName) },
                onStartChat = { onOpenTextChat(product) },
            ),
            repository = repository,
            onDismiss = { showAuthorSheet = false },
        )
    }

    if (showDeleteDialog && product != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(tr("Eliminar Anúncio?")) },
            text = { Text(tr("Tem a certeza que pretende eliminar este anúncio permanentemente?")) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteProduct(product)
                    },
                    modifier = Modifier.testTag("confirm_delete_button"),
                ) {
                    Text(
                        text = tr("Eliminar"),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteDialog = false },
                    modifier = Modifier.testTag("cancel_delete_button"),
                ) {
                    Text(tr("Cancelar"))
                }
            },
        )
    }
}
