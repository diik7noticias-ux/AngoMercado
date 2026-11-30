package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AngolaGeography
import com.example.data.ConnectionStatus
import com.example.data.EmotionalCategory
import com.example.data.FeedType
import com.example.data.ProductCommentEntity
import com.example.data.ProductEntity
import com.example.data.ProductRepository
import com.example.data.SellerProfileEntity
import com.example.data.SocialFeedCommentEntity
import com.example.data.SocialFeedPostEntity
import com.example.data.SponsorScope
import com.example.ui.GuestCommenterMemory
import com.example.ui.components.AuthorProfileBottomSheet
import com.example.ui.components.AuthorProfileSheetData
import com.example.ui.components.KonexaoFeedSkeletonList
import com.example.ui.components.ProductSocialCard
import com.example.ui.components.ThreadedCommentsBottomSheet
import com.example.ui.components.UnifiedSocialCard
import com.example.ui.components.inferAuthorAccountTier
import kotlinx.coroutines.flow.Flow

sealed interface UnifiedFeedItem {
    val stableKey: String
    val createdAt: Long

    data class MarketItem(val product: ProductEntity) : UnifiedFeedItem {
        override val stableKey: String get() = "market_${product.id}"
        override val createdAt: Long get() = product.createdAt
    }

    data class SocialItem(val post: SocialFeedPostEntity) : UnifiedFeedItem {
        override val stableKey: String get() = "social_${post.id}"
        override val createdAt: Long get() = post.createdAt
    }
}

private object HomeCategoryFilter {
    const val ALL = "Todas"
    const val BUSINESS = "Negócios"
    const val NEWS = "Notícias"
    const val MOTIVATIONS = "Motivações"
    const val RELATIONSHIPS = "Relacionamentos"

    val options = listOf(ALL, BUSINESS, NEWS, MOTIVATIONS, RELATIONSHIPS)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    products: List<ProductEntity>,
    comunidadePosts: List<SocialFeedPostEntity>,
    mundoPosts: List<SocialFeedPostEntity>,
    repository: ProductRepository,
    sellerProfile: SellerProfileEntity?,
    selectedProvince: String,
    selectedMunicipality: String,
    searchQuery: String,
    viewerProvince: String,
    viewerMunicipality: String,
    isSearchBarOpen: Boolean,
    onCollapseSearchKeepText: () -> Unit,
    onProvinceSelected: (String) -> Unit,
    onClearAllFilters: () -> Unit,
    isInitialLoading: Boolean,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onProductClick: (String) -> Unit,
    onRecordProductView: (String) -> Unit,
    onToggleProductLike: (ProductEntity) -> Unit,
    onToggleProductFire: (ProductEntity) -> Unit,
    onRenewProduct: (ProductEntity) -> Unit,
    onObserveProductComments: (String) -> Flow<List<ProductCommentEntity>>,
    onSyncProductComments: (String) -> Unit,
    onAddProductComment: (
        productId: String,
        authorName: String,
        authorLocation: String,
        text: String,
        parentCommentId: String?,
        guestProvince: String?,
        guestMunicipality: String?,
        onResult: (Result<Unit>) -> Unit,
    ) -> Unit,
    onOpenMarketChat: (ProductEntity) -> Unit,
    onConnectSeller: (ProductEntity, (Boolean) -> Unit) -> Unit,
    onToggleSaveProduct: (ProductEntity) -> Unit,
    onReportProduct: (ProductEntity) -> Unit,
    onRecordSocialView: (String) -> Unit,
    onToggleSocialLike: (SocialFeedPostEntity) -> Unit,
    onToggleSocialDislike: (SocialFeedPostEntity) -> Unit,
    onObserveSocialComments: (String) -> Flow<List<SocialFeedCommentEntity>>,
    onAddSocialComment: (SocialFeedPostEntity, String, String, String, String?, (Result<Unit>) -> Unit) -> Unit,
    onOpenSocialChat: (SocialFeedPostEntity) -> Unit,
    onConnectSocialAuthor: (SocialFeedPostEntity, (Boolean) -> Unit) -> Unit,
    onUnfollowAgent: (SocialFeedPostEntity) -> Unit,
    onToggleSaveSocial: (SocialFeedPostEntity) -> Unit,
    onReportSocial: (SocialFeedPostEntity) -> Unit,
    onAcceptConnection: (String) -> Unit,
    onCancelConnectionRequest: (String) -> Unit,
    onGoToPublish: () -> Unit,
    guestCommenter: GuestCommenterMemory,
    deviceProvince: String?,
    onDeviceProvinceResolved: (String) -> Unit,
    onRequestDeviceProvincePermission: () -> Unit,
    savedTargetIds: Set<String>,
    connectedPeerNames: Set<String>,
    connectionStatusByPeer: Map<String, String>,
    modifier: Modifier = Modifier,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    var selectedCategory by remember { mutableStateOf(HomeCategoryFilter.ALL) }

    var activeCommentProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var activeContactProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var activeAuthorProduct by remember { mutableStateOf<ProductEntity?>(null) }

    var activeCommentPost by remember { mutableStateOf<SocialFeedPostEntity?>(null) }
    var activeAuthorPost by remember { mutableStateOf<SocialFeedPostEntity?>(null) }

    val provinceOptions = remember { listOf("Todas") + AngolaGeography.provinces }
    val allSocialPosts = remember(comunidadePosts, mundoPosts) {
        (comunidadePosts + mundoPosts).distinctBy { it.id }
    }

    val effectiveViewerProvince = remember(selectedProvince, viewerProvince, sellerProfile?.originProvince) {
        selectedProvince.takeIf { it.isNotBlank() && it != "Todas" }
            ?: sellerProfile?.originProvince?.takeIf { it.isNotBlank() }
            ?: viewerProvince.ifBlank { "Luanda" }
    }

    val unifiedItems = remember(
        products,
        allSocialPosts,
        selectedProvince,
        selectedMunicipality,
        selectedCategory,
        searchQuery,
        effectiveViewerProvince,
        viewerMunicipality,
        connectedPeerNames,
    ) {
        val now = System.currentTimeMillis()
        val queryNeedle = searchQuery.trim().lowercase()

        fun matchesMarketProvince(product: ProductEntity, province: String): Boolean {
            val originLoc = "${product.originMunicipality}, ${product.originProvince}".trim(',', ' ')
            val targetLoc = "${product.targetMunicipality}, ${product.targetProvince}".trim(',', ' ')
            return AngolaGeography.matchesProvince(originLoc, province) ||
                AngolaGeography.matchesProvince(targetLoc, province) ||
                AngolaGeography.matchesProvince(product.location, province)
        }

        fun matchesSocialProvince(post: SocialFeedPostEntity, province: String): Boolean =
            AngolaGeography.matchesProvince(post.authorLocation, province)

        fun isViewerLocationMatch(item: UnifiedFeedItem): Boolean = when (item) {
            is UnifiedFeedItem.MarketItem -> matchesMarketProvince(item.product, effectiveViewerProvince)
            is UnifiedFeedItem.SocialItem -> matchesSocialProvince(item.post, effectiveViewerProvince)
        }

        fun isSponsorActiveAndEligible(item: UnifiedFeedItem): Boolean = when (item) {
            is UnifiedFeedItem.MarketItem -> {
                val p = item.product
                if (!p.isSponsorActive(now)) false
                else if (p.sponsorScope == SponsorScope.NATIONAL) true
                else matchesMarketProvince(p, effectiveViewerProvince)
            }
            is UnifiedFeedItem.SocialItem -> {
                val s = item.post
                if (!s.isSponsorActive(now)) false
                else if (s.sponsorScope == SponsorScope.NATIONAL) true
                else matchesSocialProvince(s, effectiveViewerProvince)
            }
        }

        fun matchesSocialCategory(post: SocialFeedPostEntity, category: String): Boolean {
            val titleLower = post.title.lowercase()
            val descLower = post.description.lowercase()
            val badgeLower = post.authorBadge.lowercase()
            val emotionalLower = post.emotionalCategory.lowercase()

            return when (category) {
                HomeCategoryFilter.ALL -> true
                HomeCategoryFilter.BUSINESS -> {
                    post.isStoreAuthor() ||
                        badgeLower.contains("negócio") ||
                        badgeLower.contains("loja") ||
                        badgeLower.contains("empreend") ||
                        titleLower.contains("negócio") ||
                        titleLower.contains("venda")
                }
                HomeCategoryFilter.NEWS -> {
                    post.feedType == FeedType.MUNDO ||
                        emotionalLower == EmotionalCategory.ALERTA ||
                        badgeLower.contains("jornal") ||
                        badgeLower.contains("notí") ||
                        badgeLower.contains("energia") ||
                        badgeLower.contains("econom") ||
                        badgeLower.contains("desport") ||
                        badgeLower.contains("saúde") ||
                        badgeLower.contains("tecnolog")
                }
                HomeCategoryFilter.MOTIVATIONS -> {
                    emotionalLower == EmotionalCategory.DEBATE ||
                        emotionalLower == EmotionalCategory.HUMOR ||
                        badgeLower.contains("motiva") ||
                        badgeLower.contains("conselh") ||
                        badgeLower.contains("mentor") ||
                        titleLower.contains("motiva") ||
                        descLower.contains("acredita") ||
                        descLower.contains("supera")
                }
                HomeCategoryFilter.RELATIONSHIPS -> {
                    post.authorName.trim().lowercase() in connectedPeerNames ||
                        (post.feedType == FeedType.COMUNIDADE && !post.isStoreAuthor()) ||
                        badgeLower.contains("relacion") ||
                        badgeLower.contains("família") ||
                        titleLower.contains("relacion") ||
                        descLower.contains("amiz") ||
                        descLower.contains("família")
                }
                else -> true
            }
        }

        val marketItems = products
            .asSequence()
            .filter { !it.isExpired(now) }
            .filter { product ->
                when (selectedCategory) {
                    HomeCategoryFilter.ALL, HomeCategoryFilter.BUSINESS -> true
                    else -> false
                }
            }
            .filter { product ->
                val isNationalSponsor = product.isSponsorActive(now) && product.sponsorScope == SponsorScope.NATIONAL
                val matchesProv = selectedProvince == "Todas" ||
                    isNationalSponsor ||
                    matchesMarketProvince(product, selectedProvince)
                val matchesMun = selectedMunicipality == "Todos" || isNationalSponsor || run {
                    val munCtx = if (selectedProvince == "Todas") "" else selectedProvince
                    val originLoc = "${product.originMunicipality}, ${product.originProvince}".trim(',', ' ')
                    val targetLoc = "${product.targetMunicipality}, ${product.targetProvince}".trim(',', ' ')
                    AngolaGeography.matchesMunicipality(originLoc, selectedMunicipality, munCtx) ||
                        AngolaGeography.matchesMunicipality(targetLoc, selectedMunicipality, munCtx)
                }
                val matchesQuery = queryNeedle.isEmpty() ||
                    product.title.lowercase().contains(queryNeedle) ||
                    product.description.lowercase().contains(queryNeedle) ||
                    product.sellerName.lowercase().contains(queryNeedle) ||
                    product.category.lowercase().contains(queryNeedle) ||
                    product.originProvince.lowercase().contains(queryNeedle) ||
                    product.originMunicipality.lowercase().contains(queryNeedle)
                matchesProv && matchesMun && matchesQuery
            }
            .map { UnifiedFeedItem.MarketItem(it) }
            .toList()

        val socialItems = allSocialPosts
            .asSequence()
            .filter { !it.isExpired(now) }
            .filter { matchesSocialCategory(it, selectedCategory) }
            .filter { post ->
                val isNationalSponsor = post.isSponsorActive(now) && post.sponsorScope == SponsorScope.NATIONAL
                val matchesProv = selectedProvince == "Todas" ||
                    isNationalSponsor ||
                    matchesSocialProvince(post, selectedProvince) ||
                    (selectedCategory == HomeCategoryFilter.NEWS && post.feedType == FeedType.MUNDO)
                val matchesMun = selectedMunicipality == "Todos" ||
                    isNationalSponsor ||
                    AngolaGeography.matchesMunicipality(
                        post.authorLocation,
                        selectedMunicipality,
                        if (selectedProvince == "Todas") "" else selectedProvince,
                    )
                val matchesQuery = queryNeedle.isEmpty() ||
                    post.title.lowercase().contains(queryNeedle) ||
                    post.description.lowercase().contains(queryNeedle) ||
                    post.authorName.lowercase().contains(queryNeedle) ||
                    post.authorLocation.lowercase().contains(queryNeedle)
                matchesProv && matchesMun && matchesQuery
            }
            .map { UnifiedFeedItem.SocialItem(it) }
            .toList()

        (marketItems + socialItems).sortedWith { a, b ->
            val aSponsor = isSponsorActiveAndEligible(a)
            val bSponsor = isSponsorActiveAndEligible(b)
            if (aSponsor != bSponsor) return@sortedWith if (aSponsor) -1 else 1

            val aLocal = isViewerLocationMatch(a)
            val bLocal = isViewerLocationMatch(b)
            if (aLocal != bLocal) return@sortedWith if (aLocal) -1 else 1

            val aAuthorKey = when (a) {
                is UnifiedFeedItem.MarketItem -> a.product.sellerName.trim().lowercase()
                is UnifiedFeedItem.SocialItem -> a.post.authorName.trim().lowercase()
            }
            val bAuthorKey = when (b) {
                is UnifiedFeedItem.MarketItem -> b.product.sellerName.trim().lowercase()
                is UnifiedFeedItem.SocialItem -> b.post.authorName.trim().lowercase()
            }
            val aConnected = aAuthorKey in connectedPeerNames
            val bConnected = bAuthorKey in connectedPeerNames
            if (aConnected != bConnected) return@sortedWith if (aConnected) -1 else 1

            val aReactions = when (a) {
                is UnifiedFeedItem.MarketItem -> a.product.likesCount + a.product.firesCount
                is UnifiedFeedItem.SocialItem -> a.post.likesCount
            }
            val bReactions = when (b) {
                is UnifiedFeedItem.MarketItem -> b.product.likesCount + b.product.firesCount
                is UnifiedFeedItem.SocialItem -> b.post.likesCount
            }
            if (aReactions != bReactions) return@sortedWith bReactions.compareTo(aReactions)

            b.createdAt.compareTo(a.createdAt)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Barra horizontal de Províncias
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(provinceOptions) { province ->
                val selected = selectedProvince == province
                FilterChip(
                    selected = selected,
                    onClick = { onProvinceSelected(province) },
                    leadingIcon = if (province != "Todas") {
                        {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    } else null,
                    label = {
                        Text(
                            text = if (province == "Todas") "Todas" else province,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                    modifier = Modifier.testTag("home_province_chip_$province"),
                )
            }
        }

        // Barra horizontal de Categorias Unificadas
        LazyRow(
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(HomeCategoryFilter.options) { category ->
                val selected = selectedCategory == category
                FilterChip(
                    selected = selected,
                    onClick = { selectedCategory = category },
                    label = {
                        Text(
                            text = category,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                    modifier = Modifier.testTag("home_category_chip_$category"),
                )
            }
        }

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(isSearchBarOpen) {
                    if (isSearchBarOpen) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            keyboardController?.hide()
                            onCollapseSearchKeepText()
                        }
                    }
                }
                .testTag("home_pull_refresh"),
        ) {
            if ((isInitialLoading || isRefreshing) && unifiedItems.isEmpty() && products.isEmpty() && allSocialPosts.isEmpty()) {
                KonexaoFeedSkeletonList(
                    showMediaPlaceholder = true,
                    testTag = "home_shimmer_skeleton",
                    modifier = Modifier.fillMaxSize(),
                )
            } else if (unifiedItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.widthIn(max = 380.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(68.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(34.dp),
                                )
                            }
                        }
                        Text(
                            text = "Sem publicações para estes filtros",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = if (searchQuery.isNotBlank()) {
                                "Não encontrámos resultados para \"$searchQuery\". Experimente limpar os filtros ou publicar agora."
                            } else {
                                "Experimente mudar a província ou categoria, ou seja o primeiro a partilhar na Konexão!"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (selectedProvince != "Todas" || selectedCategory != HomeCategoryFilter.ALL || searchQuery.isNotBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        selectedCategory = HomeCategoryFilter.ALL
                                        onClearAllFilters()
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Text("Limpar filtros")
                                }
                            }
                            Button(
                                onClick = onGoToPublish,
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(Icons.Outlined.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Publicar")
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("home_unified_feed"),
                ) {
                    items(unifiedItems, key = { it.stableKey }) { item ->
                        when (item) {
                            is UnifiedFeedItem.MarketItem -> {
                                val product = item.product
                                val isOwner = remember(sellerProfile, product.sellerContact, product.sellerName) {
                                    sellerProfile != null && (
                                        (sellerProfile.contact.isNotBlank() && sellerProfile.contact == product.sellerContact) ||
                                            (sellerProfile.name.isNotBlank() && sellerProfile.name.equals(product.sellerName, ignoreCase = true))
                                        )
                                }
                                ProductSocialCard(
                                    product = product,
                                    repository = repository,
                                    isOwner = isOwner,
                                    isSaved = product.id in savedTargetIds,
                                    onClick = {
                                        onRecordProductView(product.id)
                                        onProductClick(product.id)
                                    },
                                    onAuthorClick = {
                                        onRecordProductView(product.id)
                                        activeAuthorProduct = product
                                    },
                                    onToggleLike = { onToggleProductLike(product) },
                                    onToggleFire = { onToggleProductFire(product) },
                                    onOpenComments = {
                                        onRecordProductView(product.id)
                                        activeCommentProduct = product
                                    },
                                    onOpenContact = {
                                        onRecordProductView(product.id)
                                        activeContactProduct = product
                                    },
                                    onRenewProduct = { onRenewProduct(product) },
                                    onToggleSave = { onToggleSaveProduct(product) },
                                    onReportProduct = { onReportProduct(product) },
                                )
                            }

                            is UnifiedFeedItem.SocialItem -> {
                                val post = item.post
                                val isOwner = !post.isSeed && sellerProfile != null && (
                                    (post.authorId.isNotBlank() && post.authorId == sellerProfile.deviceId) ||
                                        (sellerProfile.name.isNotBlank() && sellerProfile.name.equals(post.authorName, ignoreCase = true))
                                    )
                                UnifiedSocialCard(
                                    post = post,
                                    repository = repository,
                                    isSaved = post.id in savedTargetIds,
                                    isOwner = isOwner,
                                    onAuthorClick = {
                                        onRecordSocialView(post.id)
                                        activeAuthorPost = post
                                    },
                                    onToggleLike = { onToggleSocialLike(post) },
                                    onToggleDislike = { onToggleSocialDislike(post) },
                                    onOpenComments = {
                                        onRecordSocialView(post.id)
                                        activeCommentPost = post
                                    },
                                    onToggleSave = { onToggleSaveSocial(post) },
                                    onReportPost = { onReportSocial(post) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal de comentários de Produto
    activeCommentProduct?.let { selectedProd ->
        val product = products.firstOrNull { it.id == selectedProd.id } ?: selectedProd
        LaunchedEffect(product.id) {
            onSyncProductComments(product.id)
        }
        val commentsFlow = remember(product.id) { onObserveProductComments(product.id) }
        val comments by commentsFlow.collectAsStateWithLifecycle(initialValue = emptyList())

        ThreadedCommentsBottomSheet(
            product = product,
            comments = comments,
            sellerProfile = sellerProfile,
            guestCommenter = guestCommenter,
            deviceProvince = deviceProvince,
            onDeviceProvinceResolved = onDeviceProvinceResolved,
            onRequestDeviceProvincePermission = onRequestDeviceProvincePermission,
            onDismiss = { activeCommentProduct = null },
            onAddComment = { authorName, authorLocation, text, parentCommentId, guestProv, guestMun, onResult ->
                onAddProductComment(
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

    // Diálogo Contactar (Ligar / WhatsApp / Conversar)
    activeContactProduct?.let { product ->
        HomeContactOwnerDialog(
            product = product,
            onStartInternalChat = {
                activeContactProduct = null
                onOpenMarketChat(product)
            },
            onDismiss = { activeContactProduct = null },
        )
    }

    // Perfil do Autor (Produto)
    activeAuthorProduct?.let { product ->
        val authorPosts = remember(products, product.sellerName) {
            products.filter { it.sellerName.equals(product.sellerName, ignoreCase = true) }
        }
        val totalViews = remember(authorPosts) { authorPosts.sumOf { it.viewsCount } }
        val totalReactions = remember(authorPosts) { authorPosts.sumOf { it.likesCount + it.firesCount } }
        val peerKey = product.sellerName.trim().lowercase()
        val connStatus = connectionStatusByPeer[peerKey]
            ?: if (peerKey in connectedPeerNames) ConnectionStatus.ACCEPTED else null
        val isConnected = connStatus == ConnectionStatus.ACCEPTED
        val isSelf = sellerProfile != null && (
            (sellerProfile.contact.isNotBlank() && sellerProfile.contact == product.sellerContact) ||
                (sellerProfile.name.isNotBlank() && sellerProfile.name.equals(product.sellerName, ignoreCase = true))
            )
        val initialTier = inferAuthorAccountTier(
            badge = if (product.sellerVerified) "Verificado" else "Básico",
            isVerified = product.sellerVerified,
            remoteProfile = if (isSelf) sellerProfile else null,
        )
        AuthorProfileBottomSheet(
            author = AuthorProfileSheetData(
                name = product.sellerName.ifBlank { "Vendedor Konexão" },
                location = "${product.originMunicipality}, ${product.originProvince}",
                badge = if (product.isStoreAuthor()) "Loja Oficial" else "Membro",
                avatarPath = product.sellerAvatarPath,
                accountTier = initialTier,
                isVerified = product.sellerVerified,
                companyNif = if (isSelf) sellerProfile?.companyNif.orEmpty() else "",
                bio = if (isSelf) sellerProfile?.bio.orEmpty() else "",
                sourceArea = "Negócios",
                lookupContact = product.sellerContact,
                postsCount = authorPosts.size.coerceAtLeast(1),
                totalViews = totalViews,
                totalReactions = totalReactions,
                connectionsCount = if (isSelf) {
                    maxOf(product.authorConnectionsCount, sellerProfile?.connectionsCount ?: 0)
                } else {
                    product.authorConnectionsCount
                },
                isConnected = isConnected,
                connectionStatus = connStatus,
                isSelf = isSelf,
                onConnect = { onDone -> onConnectSeller(product, onDone) },
                onAcceptIncoming = { onAcceptConnection(product.sellerName) },
                onCancelRequest = { onCancelConnectionRequest(product.sellerName) },
                onStartChat = { onOpenMarketChat(product) },
            ),
            repository = repository,
            onDismiss = { activeAuthorProduct = null },
        )
    }

    // Modal de comentários de Post Social
    activeCommentPost?.let { selected ->
        val currentPost = allSocialPosts.firstOrNull { it.id == selected.id } ?: selected
        val comments by onObserveSocialComments(currentPost.id).collectAsStateWithLifecycle(initialValue = emptyList())
        SocialPostCommentsSheet(
            post = currentPost,
            comments = comments,
            sellerProfile = sellerProfile,
            guestCommenter = guestCommenter,
            deviceProvince = deviceProvince,
            onDeviceProvinceResolved = onDeviceProvinceResolved,
            onRequestDeviceProvincePermission = onRequestDeviceProvincePermission,
            onDismiss = { activeCommentPost = null },
            onSendComment = { authorName, authorLocation, text, parentCommentId, onResult ->
                onAddSocialComment(
                    currentPost,
                    authorName,
                    authorLocation,
                    text,
                    parentCommentId,
                    onResult,
                )
            },
        )
    }

    // Perfil do Autor (Post Social)
    activeAuthorPost?.let { post ->
        val authorPosts = remember(allSocialPosts, post.authorName) {
            allSocialPosts.filter { it.authorName.equals(post.authorName, ignoreCase = true) }
        }
        val totalViews = remember(authorPosts) { authorPosts.sumOf { it.viewsCount } }
        val totalReactions = remember(authorPosts) { authorPosts.sumOf { it.likesCount + it.dislikesCount } }
        val peerKey = post.authorName.trim().lowercase()
        val isConnected = peerKey in connectedPeerNames
        val connStatus = connectionStatusByPeer[peerKey]
            ?: if (isConnected) ConnectionStatus.ACCEPTED else null
        val isSelf = !post.isSeed && sellerProfile != null && (
            (post.authorId.isNotBlank() && post.authorId == sellerProfile.deviceId) ||
                (sellerProfile.name.isNotBlank() && sellerProfile.name.equals(post.authorName, ignoreCase = true))
            )
        val isVerifiedBadge = post.authorBadge.contains("Verificad", ignoreCase = true)
        val initialTier = inferAuthorAccountTier(
            badge = post.authorBadge,
            isVerified = isVerifiedBadge,
            isSeed = post.isSeed,
            remoteProfile = if (isSelf) sellerProfile else null,
        )
        AuthorProfileBottomSheet(
            author = AuthorProfileSheetData(
                name = post.authorName,
                location = post.authorLocation,
                badge = if (post.isSeed && post.authorBadge.isNotBlank()) post.authorBadge else if (post.isStoreAuthor()) "Loja Oficial" else "Membro",
                avatarPath = post.authorAvatar,
                accountTier = initialTier,
                isVerified = isVerifiedBadge,
                companyNif = if (isSelf) sellerProfile?.companyNif.orEmpty() else "",
                bio = if (isSelf) sellerProfile?.bio.orEmpty() else "",
                sourceArea = if (post.feedType == FeedType.MUNDO) "Notícias" else "Comunidade",
                lookupDeviceId = post.authorId,
                postsCount = authorPosts.size.coerceAtLeast(1),
                totalViews = totalViews,
                totalReactions = totalReactions,
                connectionsCount = if (isSelf) {
                    maxOf(post.authorConnectionsCount, sellerProfile?.connectionsCount ?: 0)
                } else {
                    post.authorConnectionsCount
                },
                isConnected = isConnected,
                connectionStatus = connStatus,
                isSeed = post.isSeed,
                isSelf = isSelf,
                onConnect = { onDone -> onConnectSocialAuthor(post, onDone) },
                onAcceptIncoming = { onAcceptConnection(post.authorName) },
                onCancelRequest = { onCancelConnectionRequest(post.authorName) },
                onUnfollowAgent = { onUnfollowAgent(post) },
                onStartChat = { onOpenSocialChat(post) },
            ),
            repository = repository,
            onDismiss = { activeAuthorPost = null },
        )
    }
}

@Composable
private fun HomeContactOwnerDialog(
    product: ProductEntity,
    onStartInternalChat: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val whatsappContact = product.sellerContact.trim()
    val callContact = product.alternativeContact.trim().ifBlank { whatsappContact }
    val waDigitsRaw = whatsappContact.filter { it.isDigit() }
    val waInternational = if (waDigitsRaw.startsWith("244")) {
        waDigitsRaw
    } else if (waDigitsRaw.length == 9) {
        "244$waDigitsRaw"
    } else {
        waDigitsRaw
    }
    val callDigits = callContact.filter { it.isDigit() || it == '+' }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(50.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Phone,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
        },
        title = {
            Text(
                text = "Contactar Anunciante",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = product.sellerName.ifBlank { "Anunciante Konexão" },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    text = "Local: ${product.originMunicipality}, ${product.originProvince} (Angola)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (whatsappContact.isNotBlank()) {
                    Text(
                        text = "WhatsApp: $whatsappContact",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFF1B8E3E),
                    )
                }
                if (product.alternativeContact.isNotBlank()) {
                    Text(
                        text = "Chamadas: ${product.alternativeContact}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onStartInternalChat,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("contact_dialog_chat_button"),
                ) {
                    Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Conversar na Konexão")
                }
                if (waInternational.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            val waUrl = "https://wa.me/$waInternational?text=${Uri.encode("Olá! Vi \"${product.title}\" na Konexão e gostaria de mais informações.")}"
                            val waIntent = Intent(Intent.ACTION_VIEW, Uri.parse(waUrl))
                            runCatching {
                                context.startActivity(waIntent)
                            }.onFailure {
                                Toast.makeText(context, "WhatsApp não instalado no aparelho.", Toast.LENGTH_SHORT).show()
                            }
                            onDismiss()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("contact_dialog_whatsapp_button"),
                    ) {
                        Text("Abrir WhatsApp")
                    }
                }
                if (callDigits.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$callDigits"))
                            context.startActivity(dialIntent)
                            onDismiss()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("contact_dialog_call_button"),
                    ) {
                        Icon(Icons.Outlined.Phone, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Ligar Agora")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Fechar")
            }
        },
    )
}
