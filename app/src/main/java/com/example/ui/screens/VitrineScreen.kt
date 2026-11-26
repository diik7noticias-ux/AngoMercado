package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.AngolaGeography
import com.example.data.AppNotificationEntity
import com.example.data.ProductCategories
import com.example.data.ProductCommentEntity
import com.example.data.ProductEntity
import com.example.data.ProductMediaType
import com.example.data.ProductRepository
import com.example.data.SellerPlanType
import com.example.data.SellerProfileEntity
import com.example.ui.GuestCommenterMemory
import com.example.ui.VitrineUiState
import com.example.ui.components.NotificationsSheet
import com.example.ui.components.SellerAuthDialog
import com.example.ui.components.ThreadedCommentsBottomSheet
import com.example.util.FormatUtils
import java.io.File
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VitrineScreen(
    uiState: VitrineUiState,
    repository: ProductRepository,
    searchDraft: String = "",
    recentSearches: List<String> = emptyList(),
    onSearchDraftChanged: (String) -> Unit = {},
    onSubmitSearch: (String?) -> Unit = {},
    isSearchBarOpen: Boolean = false,
    onToggleSearch: () -> Unit = {},
    onCollapseSearchKeepText: () -> Unit = {},
    onClearSearch: () -> Unit = {},
    onCategorySelected: (String) -> Unit,
    onProvinceSelected: (String) -> Unit,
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
    todayPublishCount: Int = 0,
    notifications: List<AppNotificationEntity> = emptyList(),
    unreadNotificationsCount: Int = 0,
    onMarkNotificationRead: (String) -> Unit = {},
    onMarkAllNotificationsRead: () -> Unit = {},
    onNotificationClick: (AppNotificationEntity) -> Unit = {},
    onOpenSellerPlan: () -> Unit = {},
    onOpenAdmin: () -> Unit = {},
    onRefresh: () -> Unit = {},
    isCloudConfigured: Boolean = false,
    onSyncComments: (String) -> Unit = {},
    onRecordView: (String) -> Unit = {},
    onGoToPublish: () -> Unit,
    onCreateTempCameraImageUri: (() -> Pair<File, Uri>)? = null,
    onRegisterSeller: ((
        tier: String,
        name: String,
        contact: String,
        province: String,
        municipality: String,
        securityPin: String,
        avatarUri: Uri?,
        biNumber: String,
        biFrontUri: Uri?,
        biBackUri: Uri?,
        selfieUri: Uri?,
        onDone: (Result<Unit>) -> Unit,
    ) -> Unit)? = null,
    onVerifySellerRecovery: (suspend (String, String, String) -> Result<com.example.data.SellerRecoverySqlOutcome>)? = null,
    onLoginSeller: ((SellerProfileEntity) -> Unit)? = null,
    onDemoLogin: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val searchFocusRequester = remember { FocusRequester() }
    val categories = listOf("Todos") + ProductCategories.all
    val provinces = listOf("Todas") + AngolaGeography.provinces

    var activeCommentProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var activeContactProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var showNotificationsSheet by remember { mutableStateOf(false) }

    // Hidden 10-tap admin trigger on the "AngoMercado" title
    var brandTapCount by remember { mutableIntStateOf(0) }
    var lastBrandTapTime by remember { mutableLongStateOf(0L) }

    LaunchedEffect(isSearchBarOpen) {
        if (isSearchBarOpen) {
            searchFocusRequester.requestFocus()
            keyboardController?.show()
        } else {
            keyboardController?.hide()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Branded Header Banner
        var showSellerAuthModal by remember { mutableStateOf(false) }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.secondary,
                        ),
                    ),
                )
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            // Left: App Brand & Tagline
            Column(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .widthIn(max = 150.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        val now = System.currentTimeMillis()
                        if (now - lastBrandTapTime > 2500L) {
                            brandTapCount = 1
                        } else {
                            brandTapCount++
                        }
                        lastBrandTapTime = now
                        if (brandTapCount >= 10) {
                            brandTapCount = 0
                            onOpenAdmin()
                        }
                    }
                    .testTag("vitrine_brand_title"),
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimary,
                    maxLines = 1,
                )
                Text(
                    text = stringResource(R.string.app_tagline),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // EXACT CENTER: Profile Avatar (when logged in) OR Key Icon (when guest)
            val profileAvatarFile = remember(sellerProfile?.avatarPath) {
                sellerProfile?.avatarPath?.let { repository.resolveMediaFile(it) }?.takeIf { it.exists() }
            }
            val profileInitial = sellerProfile?.name?.firstOrNull()?.uppercaseChar()?.toString() ?: "🔑"

            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .minimumInteractiveComponentSize()
                    .clickable {
                        if (sellerProfile != null) {
                            onOpenSellerPlan()
                        } else {
                            showSellerAuthModal = true
                        }
                    }
                    .testTag("vitrine_top_profile_avatar"),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (sellerProfile != null) MaterialTheme.colorScheme.primaryContainer else Color(0xFFFFF3E0),
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .border(
                            width = 2.dp,
                            color = if (sellerProfile != null) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f) else Color(0xFFFFB74D),
                            shape = CircleShape,
                        ),
                    tonalElevation = 4.dp,
                ) {
                    if (sellerProfile != null && profileAvatarFile != null) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(profileAvatarFile)
                                .crossfade(true)
                                .build(),
                            contentDescription = "Abrir perfil de ${sellerProfile.name}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else if (sellerProfile != null) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = profileInitial,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    } else {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Key,
                                contentDescription = "Chave de Acesso / Entrar",
                                tint = Color(0xFFE65100),
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
                if (sellerProfile?.isVerifiedSeller() == true) {
                    Icon(
                        imageVector = Icons.Filled.Verified,
                        contentDescription = "Vendedor Verificado",
                        tint = Color(0xFF42A5F5),
                        modifier = Modifier
                            .size(16.dp)
                            .align(Alignment.BottomEnd)
                            .offset(x = 2.dp, y = 2.dp)
                            .background(Color.White, CircleShape),
                    )
                }
            }

            // Right: Notifications & Search
            Row(
                modifier = Modifier.align(Alignment.CenterEnd),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // Notification Bell 🔔
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable { showNotificationsSheet = true }
                        .testTag("vitrine_notifications_button"),
                ) {
                    Box(
                        modifier = Modifier.padding(10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadNotificationsCount > 0) {
                                    Badge(
                                        containerColor = Color(0xFFE53935),
                                        contentColor = Color.White,
                                    ) {
                                        Text(
                                            text = if (unreadNotificationsCount > 9) "9+" else "$unreadNotificationsCount",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        )
                                    }
                                }
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Notifications,
                                contentDescription = "Notificações",
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                    }
                }

                // Search Button 🔍
                Surface(
                    shape = CircleShape,
                    color = if (isSearchBarOpen || uiState.searchQuery.isNotEmpty()) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f)
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable(onClick = onToggleSearch)
                        .testTag("vitrine_search_button"),
                ) {
                    Box(
                        modifier = Modifier.padding(10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = "Pesquisar produtos",
                            modifier = Modifier.size(20.dp),
                            tint = if (isSearchBarOpen || uiState.searchQuery.isNotEmpty()) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.onPrimary
                            },
                        )
                    }
                }
            }
        }

        if (showSellerAuthModal) {
            SellerAuthDialog(
                onDismissRequest = { showSellerAuthModal = false },
                onCreateTempCameraImageUri = onCreateTempCameraImageUri ?: {
                    val file = File(context.cacheDir, "temp_cam_${System.currentTimeMillis()}.jpg")
                    Pair(file, Uri.fromFile(file))
                },
                onRegisterSeller = onRegisterSeller ?: { _, _, _, _, _, _, _, _, _, _, _, done -> done(Result.success(Unit)) },
                onVerifySellerRecovery = onVerifySellerRecovery,
                onLoginSeller = { profile ->
                    showSellerAuthModal = false
                    onLoginSeller?.invoke(profile)
                },
                onDemoLogin = onDemoLogin?.let { demo ->
                    {
                        showSellerAuthModal = false
                        demo()
                    }
                },
            )
        }

        // Manual Search (collapsible via top bar magnifying glass) & Filter Controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
        ) {
            AnimatedVisibility(
                visible = isSearchBarOpen,
                enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                exit = shrinkVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut(),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = searchDraft,
                            onValueChange = onSearchDraftChanged,
                            placeholder = { Text("O que procura? (ex: iPhone, Gerador...)") },
                            trailingIcon = {
                                if (searchDraft.isNotEmpty() || uiState.searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = {
                                            keyboardController?.hide()
                                            onClearSearch()
                                        },
                                        modifier = Modifier.testTag("clear_search_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = "Limpar pesquisa",
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    keyboardController?.hide()
                                    onSubmitSearch(null)
                                },
                            ),
                            shape = MaterialTheme.shapes.medium,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(searchFocusRequester)
                                .testTag("vitrine_search_input"),
                        )

                        FilledTonalIconButton(
                            onClick = {
                                keyboardController?.hide()
                                onSubmitSearch(null)
                            },
                            modifier = Modifier
                                .size(52.dp)
                                .testTag("submit_search_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = "Acionar pesquisa",
                            )
                        }
                    }

                    if (recentSearches.isNotEmpty()) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            items(recentSearches) { term ->
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable {
                                            keyboardController?.hide()
                                            onSubmitSearch(term)
                                        },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Search,
                                            contentDescription = null,
                                            modifier = Modifier.size(13.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = term,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (!isSearchBarOpen && uiState.searchQuery.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilterChip(
                        selected = true,
                        onClick = onToggleSearch,
                        label = { Text("Pesquisa: \"${uiState.searchQuery}\"") },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Limpar filtro de pesquisa",
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable(onClick = onClearSearch),
                            )
                        },
                        modifier = Modifier.testTag("active_search_chip"),
                    )
                }
            }

            // Category Filter
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(categories) { category ->
                    val selected = uiState.selectedCategory == category
                    FilterChip(
                        selected = selected,
                        onClick = { onCategorySelected(category) },
                        label = { Text(category) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        modifier = Modifier.testTag("category_chip_$category"),
                    )
                }
            }

            // Province Filter
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(provinces) { province ->
                    val selected = uiState.selectedProvince == province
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
                        label = { Text(if (province == "Todas") "Todas as Províncias" else province) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ),
                        modifier = Modifier.testTag("province_chip_$province"),
                    )
                }
            }
        }

        // Content Area: Modern Social Marketplace Feed with Pull-to-Refresh
        // Tapping the center feed collapses the search bar while keeping the typed words intact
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
            if (uiState.products.isEmpty()) {
                EmptyVitrineState(
                    isFiltered = uiState.totalCount > 0 || uiState.searchQuery.isNotBlank(),
                    submittedQuery = uiState.searchQuery,
                    onClearFilter = {
                        onClearSearch()
                        onCategorySelected("Todos")
                        onProvinceSelected("Todas")
                    },
                    onPublishClick = onGoToPublish,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                BoxWithConstraints(
                    modifier = Modifier.fillMaxSize(),
                ) {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(uiState.products, key = { it.id }) { product ->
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
                                onClick = {
                                    onRecordView(product.id)
                                    onProductClick(product.id)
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
                            )
                        }
                    }
                }
            }
        }
    }

    // ModalBottomSheet for Threaded Comments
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

    // Contact Dialog (Ligar e WhatsApp)
    activeContactProduct?.let { product ->
        ContactOwnerDialog(
            product = product,
            onDismiss = { activeContactProduct = null },
        )
    }

    // Notifications Sheet 🔔
    if (showNotificationsSheet) {
        NotificationsSheet(
            notifications = notifications,
            onMarkRead = onMarkNotificationRead,
            onMarkAllRead = onMarkAllNotificationsRead,
            onNotificationClick = { notif ->
                showNotificationsSheet = false
                onNotificationClick(notif)
            },
            onDismiss = { showNotificationsSheet = false },
        )
    }
}

/**
 * Cartão do Produto na Vitrine:
 * 1. Cabeçalho: Avatar + Nome do vendedor (com selo ✓) e Localização por baixo à esquerda;
 *    À direita: Selo "🔥 Patrocinado" (se ativo), alcance ("👁 X alcances") e horas restantes apenas para o proprietário.
 * 2. Mídia central: Fotos lado a lado ou vídeo.
 * 3. Informações: Preço em Kz, Negociável, Categoria, Título e Descrição expansível.
 * 4. Margem inferior: Comentários, Contactar e Reações (❤️ e 🔥).
 */
@Composable
private fun ProductSocialCard(
    product: ProductEntity,
    repository: ProductRepository,
    isOwner: Boolean = false,
    onClick: () -> Unit,
    onToggleLike: () -> Unit,
    onToggleFire: () -> Unit,
    onOpenComments: () -> Unit,
    onOpenContact: () -> Unit,
    onRenewProduct: () -> Unit,
) {
    val context = LocalContext.current
    val filenames = product.mediaFilenames()
    val isSponsored = product.isSponsorActive()
    val isExpired = product.isExpired()
    val remainingHours = product.remainingHours()
    val sponsorAmber = Color(0xFFD97706)

    var isDescriptionExpanded by remember { mutableStateOf(false) }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSponsored) 3.dp else 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isSponsored) 1.5.dp else 1.dp,
                color = if (isSponsored) sponsorAmber.copy(alpha = 0.72f) else MaterialTheme.colorScheme.outlineVariant,
                shape = MaterialTheme.shapes.large,
            )
            .clip(MaterialTheme.shapes.large)
            .testTag("product_card_${product.id}"),
    ) {
        Column {
            // 1. MARGEM SUPERIOR (Cabeçalho do Autor + Localização à esquerda | Patrocinado + Alcances à direita)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onClick)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // Lado Esquerdo: Avatar + Nome do Autor + Localização por baixo
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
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
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                    ) {
                        if (avatarFile != null) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(avatarFile)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = "Foto de perfil de ${product.sellerName}",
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

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = product.sellerName.ifBlank { "Vendedor AngoMercado" },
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
                        val locationStr = "${product.originMunicipality}, ${product.originProvince}"
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = locationStr,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Lado Direito: Patrocinado (se ativo) + Alcances + Tempo restante (apenas dono)
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    if (isSponsored) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = sponsorAmber,
                        ) {
                            Text(
                                text = "🔥 Patrocinado",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                ),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Visibility,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = "${product.viewsCount} alcances",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }

                    if (isOwner) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = if (isExpired) {
                                MaterialTheme.colorScheme.errorContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                        ) {
                            Text(
                                text = if (isExpired) "Expirado" else "⏳ ${remainingHours}h restantes",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = if (isExpired) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }

            // 2. MARGEM CENTRAL: FILA DE IMAGENS (LazyRow) OU VÍDEO
            if (product.mediaTypeEnum() == ProductMediaType.VIDEO && filenames.isNotEmpty()) {
                val previewFile = when {
                    product.thumbnailPath.isNotBlank() -> repository.resolveMediaFile(product.thumbnailPath)
                    else -> repository.resolveMediaFile(filenames.first())
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .background(MaterialTheme.colorScheme.onBackground)
                        .clickable(onClick = onClick),
                    contentAlignment = Alignment.Center,
                ) {
                    if (previewFile != null && previewFile.exists()) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(previewFile)
                                .crossfade(true)
                                .build(),
                            contentDescription = product.title,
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
                }
            } else if (filenames.isNotEmpty()) {
                // Fila de fotos lado a lado
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                ) {
                    items(filenames) { filename ->
                        val file = repository.resolveMediaFile(filename)
                        Box(
                            modifier = Modifier
                                .width(if (filenames.size == 1) 320.dp else 220.dp)
                                .height(200.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .clickable(onClick = onClick),
                        ) {
                            if (file != null && file.exists()) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(file)
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = product.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                }
            }

            // 3. INFORMAÇÕES DO PRODUTO (Preço, Negociável, Categoria, Título, Descrição expansível)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = FormatUtils.formatPrice(product.priceKwanza, product.priceOnRequest),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    if (product.isNegotiable) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                        ) {
                            Text(
                                text = "Negociável",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    ) {
                        Text(
                            text = product.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }

                // Nome do Produto mais destacado
                Text(
                    text = product.title,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, fontSize = 19.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.clickable(onClick = onClick),
                )

                // Descrição com 2 linhas e clique para expandir
                if (product.description.isNotBlank()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow))
                            .clickable { isDescriptionExpanded = !isDescriptionExpanded }
                            .padding(vertical = 2.dp),
                    ) {
                        Text(
                            text = product.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = if (isDescriptionExpanded) Int.MAX_VALUE else 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (isDescriptionExpanded) "Ver menos ▲" else "Ver mais ▼",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }

                // Se expirado, botão para renovar (visível ao proprietário)
                if (isExpired && isOwner) {
                    OutlinedButton(
                        onClick = onRenewProduct,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Renovar anúncio por mais 48 horas")
                    }
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                thickness = 1.dp,
            )

            // 4. MARGEM INFERIOR (Ações Interativas)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // Esquerda: Comentários (💬 X)
                TextButton(
                    onClick = onOpenComments,
                    modifier = Modifier.testTag("open_comments_button_${product.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = "Comentários",
                        modifier = Modifier.size(19.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (product.commentsCount > 0) "${product.commentsCount}" else "Comentar",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                // Centro: Contactar (📞 Contactar)
                Button(
                    onClick = onOpenContact,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("contact_button_${product.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Phone,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Contactar",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }

                // Direita: Dois Ícones de Reações (❤️ Curtir e 🔥 Recomendo)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    // Reação 1: Coração (❤️)
                    IconButton(
                        onClick = onToggleLike,
                        modifier = Modifier.testTag("like_button_${product.id}"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = if (product.userLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = "Curtir",
                                tint = if (product.userLiked) Color(0xFFE53935) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                            if (product.likesCount > 0) {
                                Text(
                                    text = "${product.likesCount}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (product.userLiked) Color(0xFFE53935) else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    // Reação 2: Fogo / Destaque / Recomendo (🔥)
                    IconButton(
                        onClick = onToggleFire,
                        modifier = Modifier.testTag("fire_button_${product.id}"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = if (product.userFired) Icons.Filled.LocalFireDepartment else Icons.Outlined.LocalFireDepartment,
                                contentDescription = "Recomendar",
                                tint = if (product.userFired) Color(0xFFD98218) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp),
                            )
                            if (product.firesCount > 0) {
                                Text(
                                    text = "${product.firesCount}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (product.userFired) Color(0xFFD98218) else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// CommentsBottomSheet replaced by reusable ThreadedCommentsBottomSheet component

/**
 * Diálogo de Contacto do Vendedor (Ligar e WhatsApp)
 */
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
                        val waUrl = "https://wa.me/$waInternational?text=${Uri.encode("Olá! Vi o produto \"${product.title}\" no AngoMercado e gostaria de mais informações.")}"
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
                        "Tente limpar a pesquisa ou selecionar outra província ou categoria."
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
