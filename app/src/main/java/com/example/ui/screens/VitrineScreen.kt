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
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Storefront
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.ConnectionStatus
import com.example.data.ProductCommentEntity
import com.example.data.ProductEntity
import com.example.data.ProductRepository
import com.example.data.SellerProfileEntity
import com.example.ui.GuestCommenterMemory
import com.example.ui.VitrineUiState
import com.example.ui.components.AuthorProfileBottomSheet
import com.example.ui.components.AuthorProfileSheetData
import com.example.ui.components.KonexaoFeedSkeletonList
import com.example.ui.components.ProductSocialCard
import com.example.ui.components.ThreadedCommentsBottomSheet
import com.example.ui.components.inferAuthorAccountTier
import com.example.ui.components.isAuthorPresentOnline
import kotlinx.coroutines.flow.Flow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VitrineScreen(
    uiState: VitrineUiState,
    repository: ProductRepository,
    isSearchBarOpen: Boolean = false,
    onCollapseSearchKeepText: () -> Unit = {},
    onClearSearch: () -> Unit = {},
    onProvinceSelected: (String) -> Unit,
    onOpenTextChat: (ProductEntity) -> Unit = {},
    onProductClick: (String) -> Unit,
    onToggleLike: (ProductEntity) -> Unit,
    onToggleFire: (ProductEntity) -> Unit,
    onRenewProduct: (ProductEntity) -> Unit,
    onAddComment: (
        productId: String,
        authorName: String,
        authorLocation: String,
        text: String,
        parentCommentId: String?,
        guestProvince: String?,
        guestMunicipality: String?,
        onResult: (Result<Unit>) -> Unit,
    ) -> Unit,
    onObserveComments: (String) -> Flow<List<ProductCommentEntity>>,
    sellerProfile: SellerProfileEntity? = null,
    guestCommenter: GuestCommenterMemory = GuestCommenterMemory(),
    deviceProvince: String? = null,
    onDeviceProvinceResolved: (String) -> Unit = {},
    onRequestDeviceProvincePermission: () -> Unit = {},
    onRefresh: () -> Unit = {},
    onSyncComments: (String) -> Unit = {},
    onRecordView: (String) -> Unit = {},
    onGoToPublish: () -> Unit,
    savedTargetIds: Set<String> = emptySet(),
    connectedPeerNames: Set<String> = emptySet(),
    connectionStatusByPeer: Map<String, String> = emptyMap(),
    onlineAuthorKeys: Set<String> = emptySet(),
    isOnline: Boolean = true,
    onConnectSeller: (ProductEntity, (Boolean) -> Unit) -> Unit = { _, onDone -> onDone(false) },
    onAcceptConnection: (String) -> Unit = {},
    onCancelConnectionRequest: (String) -> Unit = {},
    onDisconnectAuthor: (String) -> Unit = {},
    onToggleSaveProduct: (ProductEntity) -> Unit = {},
    onEditProduct: (ProductEntity) -> Unit = {},
    onDeleteProduct: (ProductEntity) -> Unit = {},
    onSponsorProduct: (ProductEntity) -> Unit = {},
    onReportProduct: (ProductEntity) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val keyboardController = LocalSoftwareKeyboardController.current

    var onlyConnected by remember { mutableStateOf(false) }
    var activeCommentProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var activeContactProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var activeAuthorProduct by remember { mutableStateOf<ProductEntity?>(null) }

    val displayedProducts = remember(uiState.products, onlyConnected, connectedPeerNames) {
        if (onlyConnected) {
            uiState.products.filter { it.sellerName.trim().lowercase() in connectedPeerNames }
        } else {
            uiState.products
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        if (connectedPeerNames.isNotEmpty() || onlyConnected) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    FilterChip(
                        selected = !onlyConnected,
                        onClick = { onlyConnected = false },
                        label = { Text("🏪 Todos") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        modifier = Modifier.testTag("vitrine_filter_all"),
                    )
                }
                item {
                    FilterChip(
                        selected = onlyConnected,
                        onClick = { onlyConnected = !onlyConnected },
                        label = { Text("🤝 Só Conectados") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        modifier = Modifier.testTag("vitrine_filter_connected"),
                    )
                }
            }
        }
        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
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
                .testTag("vitrine_pull_refresh"),
        ) {
            if ((uiState.isInitialLoading || uiState.isRefreshing) && uiState.products.isEmpty()) {
                KonexaoFeedSkeletonList(
                    showMediaPlaceholder = true,
                    testTag = "vitrine_shimmer_skeleton",
                    modifier = Modifier.fillMaxSize(),
                )
            } else if (displayedProducts.isEmpty()) {
                EmptyVitrineState(
                    isFiltered = onlyConnected || uiState.totalCount > 0 || uiState.searchQuery.isNotBlank() || uiState.selectedProvince != "Todas",
                    submittedQuery = uiState.searchQuery,
                    onClearFilter = {
                        onlyConnected = false
                        onClearSearch()
                        onProvinceSelected("Todas")
                    },
                    onPublishClick = onGoToPublish,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 4.dp, end = 4.dp, top = 10.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(displayedProducts, key = { it.id }) { product ->
                        val isOwner = remember(sellerProfile, product.sellerContact, product.sellerName) {
                            sellerProfile != null && (
                                (sellerProfile.contact.isNotBlank() && sellerProfile.contact == product.sellerContact) ||
                                    (sellerProfile.name.isNotBlank() && sellerProfile.name.equals(product.sellerName, ignoreCase = true))
                                )
                        }
                        val isAuthorOnline = isAuthorPresentOnline(
                            onlineAuthorKeys = onlineAuthorKeys,
                            authorName = product.sellerName,
                            authorContact = product.sellerContact,
                            isSeed = false,
                            isSelf = isOwner,
                            isLocalDeviceOnline = isOnline,
                        )
                        ProductSocialCard(
                            product = product,
                            repository = repository,
                            isOwner = isOwner,
                            isSaved = savedTargetIds.contains(product.id),
                            isAuthorOnline = isAuthorOnline,
                            currentInviteCode = sellerProfile?.accountNumber.orEmpty(),
                            onClick = null,
                            onAuthorClick = {
                                onRecordView(product.id)
                                activeAuthorProduct = product
                            },
                            onToggleLike = { onToggleLike(product) },
                            onToggleFire = { onToggleFire(product) },
                            onOpenComments = {
                                onRecordView(product.id)
                                activeCommentProduct = product
                            },
                            onOpenContact = {
                                onRecordView(product.id)
                                activeContactProduct = product
                            },
                            onRenewProduct = { onRenewProduct(product) },
                            onToggleSave = { onToggleSaveProduct(product) },
                            onEditProduct = { onEditProduct(product) },
                            onDeleteProduct = { onDeleteProduct(product) },
                            onSponsorProduct = { onSponsorProduct(product) },
                            onReportProduct = { onReportProduct(product) },
                        )
                    }
                }
            }
        }
    }

    activeCommentProduct?.let { selectedProd ->
        val product = uiState.products.firstOrNull { it.id == selectedProd.id } ?: selectedProd
        LaunchedEffect(product.id) {
            onSyncComments(product.id)
        }
        val commentsFlow = remember(product.id) { onObserveComments(product.id) }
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

    activeContactProduct?.let { product ->
        ContactOwnerDialog(
            product = product,
            onDismiss = { activeContactProduct = null },
        )
    }

    activeAuthorProduct?.let { product ->
        val authorPosts = remember(uiState.products, product.sellerName) {
            uiState.products.filter { it.sellerName.equals(product.sellerName, ignoreCase = true) }
        }
        val totalViews = remember(authorPosts) { authorPosts.sumOf { it.viewsCount } }
        val totalReactions = remember(authorPosts) {
            authorPosts.sumOf { it.likesCount + it.firesCount }
        }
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
                badge = if (product.sellerVerified) "Vendedor Verificado" else "Básico",
                avatarPath = product.sellerAvatarPath,
                accountTier = initialTier,
                isVerified = product.sellerVerified,
                companyNif = if (isSelf) sellerProfile?.companyNif.orEmpty() else "",
                bio = if (isSelf) sellerProfile?.bio.orEmpty() else "",
                maritalStatus = if (isSelf) sellerProfile?.maritalStatus.orEmpty() else "",
                sourceArea = "Konexão",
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
            onDismiss = { activeAuthorProduct = null },
        )
    }
}

@Composable
private fun ContactOwnerDialog(
    product: ProductEntity,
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
                text = "Contactar Vendedor",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Vendedor: ${product.sellerName.ifBlank { "Proprietário do produto" }}",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "Local: ${product.originMunicipality}, ${product.originProvince} (Angola)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (whatsappContact.isBlank() && product.alternativeContact.isBlank()) {
                    Text(
                        text = "Este anúncio não tem número telefónico público. Utilize os comentários do anúncio ou visite o perfil tocando no nome/foto do anunciante.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Text(
                        text = "WhatsApp: ${whatsappContact.ifBlank { "Sem número informado" }}",
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFF1B8E3E),
                    )
                    if (product.alternativeContact.isNotBlank()) {
                        Text(
                            text = "Chamadas (alternativo): ${product.alternativeContact}",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (callDigits.isNotBlank()) {
                Button(
                    onClick = {
                        val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$callDigits"))
                        context.startActivity(dialIntent)
                        onDismiss()
                    },
                    modifier = Modifier.testTag("contact_dialog_call_button"),
                ) {
                    Text("Ligar Agora")
                }
            }
        },
        dismissButton = {
            if (waInternational.isNotBlank()) {
                OutlinedButton(
                    onClick = {
                        val waUrl = "https://wa.me/$waInternational?text=${Uri.encode("Olá! Vi o produto \"${product.title}\" na Konexão e gostaria de mais informações.")}"
                        val waIntent = Intent(Intent.ACTION_VIEW, Uri.parse(waUrl))
                        runCatching {
                            context.startActivity(waIntent)
                        }.onFailure {
                            Toast.makeText(context, "WhatsApp não instalado no aparelho.", Toast.LENGTH_SHORT).show()
                        }
                        onDismiss()
                    },
                    modifier = Modifier.testTag("contact_dialog_whatsapp_button"),
                ) {
                    Text("Abrir WhatsApp")
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text("Fechar")
                }
            }
        },
    )
}

@Composable
private fun EmptyVitrineState(
    isFiltered: Boolean,
    submittedQuery: String = "",
    onClearFilter: () -> Unit,
    onPublishClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 420.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(76.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Storefront,
                        contentDescription = null,
                        modifier = Modifier.size(38.dp),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }

            Text(
                text = if (isFiltered) {
                    "Nenhum produto encontrado"
                } else {
                    stringResource(R.string.empty_vitrine_title)
                },
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onBackground,
            )

            Text(
                text = when {
                    submittedQuery.trim().length >= 3 ->
                        "Ainda não há anúncios para \"$submittedQuery\". Já notificámos os vendedores dessa procura!"
                    isFiltered ->
                        "Tente limpar a pesquisa ou mudar a província na lupa."
                    else ->
                        stringResource(R.string.empty_vitrine_subtitle)
                },
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = if (isFiltered) onClearFilter else onPublishClick,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag(if (isFiltered) "empty_clear_filter_button" else "empty_publish_button"),
            ) {
                if (!isFiltered) {
                    Icon(
                        imageVector = Icons.Outlined.AddCircleOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = if (isFiltered) {
                        "Mostrar todos"
                    } else {
                        stringResource(R.string.empty_vitrine_cta)
                    },
                )
            }
        }
    }
}
