package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.data.ConnectionStatus
import com.example.data.FeedType
import com.example.data.FeedbackKind
import com.example.data.SavedTargetType
import com.example.ui.components.KonexaoBottomBar
import com.example.ui.components.KonexaoTopChrome
import com.example.ui.components.NotificationsSheet
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.ComunidadeScreen
import com.example.ui.screens.ConversasScreen
import com.example.ui.screens.MenuScreen
import com.example.ui.screens.MundoScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.screens.PublishScreen
import com.example.ui.screens.SellerPlanScreen
import com.example.ui.screens.VitrineScreen
import kotlinx.coroutines.launch

object AppRoutes {
    const val ROUTE_VITRINE = "vitrine"
    const val ROUTE_COMUNIDADE = "comunidade"
    const val ROUTE_PUBLISH = "publish"
    const val ROUTE_MUNDO = "mundo"
    const val ROUTE_CONVERSAS = "conversas"
    const val ROUTE_MENU = "menu"
    const val ROUTE_DETAIL = "detail"
    const val ROUTE_DETAIL_PATTERN = "detail/{productId}?openComments={openComments}"
    const val ROUTE_PLAN = "seller_plan"
    const val ROUTE_ADMIN = "admin"
}

private data class TopLevelDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

@Composable
fun AngoMercadoApp(
    viewModel: AngoMercadoViewModel = viewModel(),
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val vitrineState by viewModel.vitrineState.collectAsStateWithLifecycle()
    val searchDraft by viewModel.searchDraft.collectAsStateWithLifecycle()
    val recentSearches by viewModel.recentSearchesState.collectAsStateWithLifecycle()
    val isSearchBarOpen by viewModel.isSearchBarOpen.collectAsStateWithLifecycle()
    val publishForm by viewModel.publishForm.collectAsStateWithLifecycle()
    val sellerProfile by viewModel.sellerProfileState.collectAsStateWithLifecycle()
    val guestCommenter by viewModel.guestCommenterState.collectAsStateWithLifecycle()
    val todayPublishCount by viewModel.todayPublishCountState.collectAsStateWithLifecycle()
    val notifications by viewModel.notificationsState.collectAsStateWithLifecycle()
    val unreadNotificationsCount by viewModel.unreadNotificationsCount.collectAsStateWithLifecycle()
    val allReceipts by viewModel.allReceiptsState.collectAsStateWithLifecycle()
    val adminConfig by viewModel.adminConfigState.collectAsStateWithLifecycle()
    val adminMembers by viewModel.adminMembersState.collectAsStateWithLifecycle()
    val topSearchDemands by viewModel.topSearchDemandsState.collectAsStateWithLifecycle()
    val walletTransactions by viewModel.walletTransactionsState.collectAsStateWithLifecycle()
    val isAdminAuthenticated by viewModel.isAdminAuthenticated.collectAsStateWithLifecycle()
    val currentAdminMember by viewModel.currentAdminMember.collectAsStateWithLifecycle()
    val cloudCheckStatus by viewModel.cloudCheckStatus.collectAsStateWithLifecycle()
    val comunidadePosts by viewModel.comunidadePostsState.collectAsStateWithLifecycle()
    val mundoPosts by viewModel.mundoPostsState.collectAsStateWithLifecycle()
    val conversations by viewModel.conversationsState.collectAsStateWithLifecycle()
    val seedAgents by viewModel.seedAgentsState.collectAsStateWithLifecycle()
    val connections by viewModel.connectionsState.collectAsStateWithLifecycle()
    val savedPosts by viewModel.savedPostsState.collectAsStateWithLifecycle()
    val feedbackReports by viewModel.feedbackReportsState.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeModeState.collectAsStateWithLifecycle()
    val wellbeingDailyLimit by viewModel.wellbeingDailyLimit.collectAsStateWithLifecycle()
    val wellbeingPauseMinutes by viewModel.wellbeingPauseMinutes.collectAsStateWithLifecycle()
    val socialSearchQuery by viewModel.socialSearchQuery.collectAsStateWithLifecycle()
    val chatSearchQuery by viewModel.chatSearchQuery.collectAsStateWithLifecycle()
    val selectedProvince by viewModel.selectedProvinceState.collectAsStateWithLifecycle()
    val selectedMunicipality by viewModel.selectedMunicipalityState.collectAsStateWithLifecycle()
    val isInitialFeedsLoading by viewModel.isInitialFeedsLoadingState.collectAsStateWithLifecycle()
    val isRefreshingFeeds by viewModel.isRefreshingFeedsState.collectAsStateWithLifecycle()
    val unreadChatsCount = remember(conversations) { conversations.sumOf { it.unreadCount } }
    val savedTargetIds = remember(savedPosts) { savedPosts.map { it.targetId }.toSet() }
    val connectedPeerNames = remember(connections) {
        connections
            .filter { it.status == ConnectionStatus.ACCEPTED }
            .map { it.peerName.trim().lowercase() }
            .toSet()
    }
    val myMarketAdsCount = remember(vitrineState.products, sellerProfile) {
        val prof = sellerProfile
        if (prof == null) 0
        else vitrineState.products.count { item ->
            (prof.contact.isNotBlank() && item.sellerContact == prof.contact) ||
                item.sellerName.equals(prof.name, ignoreCase = true)
        }
    }

    var requestedMenuSection by remember { mutableStateOf<String?>(null) }
    var lastFeedContext by remember { mutableStateOf("MERCADO") }
    var selectedConversationId by remember { mutableStateOf<String?>(null) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var pendingReportTarget by remember { mutableStateOf<Triple<String, String, String>?>(null) } // targetId, title, author

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val currentRoute = currentDestination?.route
    LaunchedEffect(currentRoute) {
        when (currentRoute) {
            AppRoutes.ROUTE_VITRINE -> lastFeedContext = "MERCADO"
            AppRoutes.ROUTE_COMUNIDADE -> lastFeedContext = FeedType.COMUNIDADE
            AppRoutes.ROUTE_MUNDO -> lastFeedContext = FeedType.MUNDO
        }
    }
    val isDetailRoute = currentRoute == AppRoutes.ROUTE_DETAIL_PATTERN
    val isActiveChatThread = currentRoute == AppRoutes.ROUTE_CONVERSAS && selectedConversationId != null
    val showTopKonexaoChrome = currentRoute in setOf(
        AppRoutes.ROUTE_VITRINE,
        AppRoutes.ROUTE_COMUNIDADE,
        AppRoutes.ROUTE_MUNDO,
    ) || (currentRoute == AppRoutes.ROUTE_CONVERSAS && !isActiveChatThread)
    val hideNavChrome = currentRoute in setOf(
        AppRoutes.ROUTE_DETAIL_PATTERN,
        AppRoutes.ROUTE_PLAN,
        AppRoutes.ROUTE_ADMIN,
        AppRoutes.ROUTE_MENU,
    ) || isActiveChatThread

    val topDestinations = remember {
        listOf(
            TopLevelDestination(
                route = AppRoutes.ROUTE_VITRINE,
                labelRes = R.string.nav_mercado,
                selectedIcon = Icons.Filled.Storefront,
                unselectedIcon = Icons.Outlined.Storefront,
                testTag = "nav_mercado",
            ),
            TopLevelDestination(
                route = AppRoutes.ROUTE_COMUNIDADE,
                labelRes = R.string.nav_comunidade,
                selectedIcon = Icons.Filled.Groups,
                unselectedIcon = Icons.Outlined.Groups,
                testTag = "nav_comunidade",
            ),
            TopLevelDestination(
                route = AppRoutes.ROUTE_PUBLISH,
                labelRes = R.string.nav_publish,
                selectedIcon = Icons.Filled.AddCircle,
                unselectedIcon = Icons.Outlined.AddCircleOutline,
                testTag = "nav_publish",
            ),
            TopLevelDestination(
                route = AppRoutes.ROUTE_MUNDO,
                labelRes = R.string.nav_mundo,
                selectedIcon = Icons.Filled.Public,
                unselectedIcon = Icons.Outlined.Public,
                testTag = "nav_mundo",
            ),
            TopLevelDestination(
                route = AppRoutes.ROUTE_CONVERSAS,
                labelRes = R.string.nav_conversas,
                selectedIcon = Icons.Filled.Sms,
                unselectedIcon = Icons.Outlined.Sms,
                testTag = "nav_conversas",
            ),
        )
    }

    LaunchedEffect(viewModel) {
        viewModel.reactionFeedback.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    fun navigateTopLevel(route: String) {
        if (route != AppRoutes.ROUTE_CONVERSAS) {
            selectedConversationId = null
        }
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            floatingActionButtonPosition = FabPosition.End,
            floatingActionButton = {
                if (!useRail && showTopKonexaoChrome && sellerProfile == null) {
                    ExtendedFloatingActionButton(
                        onClick = {
                            val dest = when (currentRoute) {
                                AppRoutes.ROUTE_COMUNIDADE -> FeedType.COMUNIDADE
                                AppRoutes.ROUTE_MUNDO -> FeedType.MUNDO
                                else -> "MERCADO"
                            }
                            viewModel.onPublishDestinationChanged(dest)
                            navigateTopLevel(AppRoutes.ROUTE_PUBLISH)
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Publicar",
                            )
                        },
                        text = {
                            Text(
                                text = "Publicar",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            )
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .navigationBarsPadding()
                            .testTag("guest_publish_fab"),
                    )
                }
            },
            bottomBar = {
                if (!useRail && showTopKonexaoChrome && sellerProfile != null) {
                    val prof = sellerProfile
                    val myComunidadeCount = remember(comunidadePosts, prof) {
                        if (prof == null) 0
                        else comunidadePosts.count { post ->
                            !post.isSeed && (
                                (prof.deviceId.isNotBlank() && post.authorId == prof.deviceId) ||
                                    post.authorName.equals(prof.name, ignoreCase = true)
                                )
                        }
                    }
                    val myMundoCount = remember(mundoPosts, prof) {
                        if (prof == null) 0
                        else mundoPosts.count { post ->
                            !post.isSeed && (
                                (prof.deviceId.isNotBlank() && post.authorId == prof.deviceId) ||
                                    post.authorName.equals(prof.name, ignoreCase = true)
                                )
                        }
                    }
                    val contextualPubCount = when (currentRoute) {
                        AppRoutes.ROUTE_MUNDO -> myMundoCount
                        AppRoutes.ROUTE_COMUNIDADE -> myComunidadeCount
                        AppRoutes.ROUTE_VITRINE -> myMarketAdsCount
                        else -> 0
                    }
                    val showContextCounts = currentRoute == AppRoutes.ROUTE_VITRINE ||
                        currentRoute == AppRoutes.ROUTE_COMUNIDADE ||
                        currentRoute == AppRoutes.ROUTE_MUNDO
                    KonexaoBottomBar(
                        currentRoute = currentRoute,
                        sellerProfile = sellerProfile,
                        repository = viewModel.repository,
                        publicationsBadgeCount = contextualPubCount,
                        notificationsBadgeCount = if (showContextCounts) unreadNotificationsCount else 0,
                        showContextCounts = showContextCounts,
                        onOpenPublications = {
                            requestedMenuSection = when (currentRoute) {
                                AppRoutes.ROUTE_MUNDO -> "MY_POSTS_MUNDO"
                                AppRoutes.ROUTE_COMUNIDADE -> "MY_POSTS_COMUNIDADE"
                                else -> "MY_ADS"
                            }
                            navController.navigate(AppRoutes.ROUTE_MENU)
                        },
                        onOpenNotifications = { showNotificationsSheet = true },
                        onOpenMenu = { navController.navigate(AppRoutes.ROUTE_MENU) },
                        onOpenWallet = {
                            requestedMenuSection = "WALLET"
                            navController.navigate(AppRoutes.ROUTE_MENU)
                        },
                        onPublishClick = {
                            val dest = when (currentRoute) {
                                AppRoutes.ROUTE_COMUNIDADE -> FeedType.COMUNIDADE
                                AppRoutes.ROUTE_MUNDO -> FeedType.MUNDO
                                else -> "MERCADO"
                            }
                            viewModel.onPublishDestinationChanged(dest)
                            navigateTopLevel(AppRoutes.ROUTE_PUBLISH)
                        },
                    )
                }
            },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail && !hideNavChrome) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.statusBars),
                    ) {
                        topDestinations.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (dest.route == AppRoutes.ROUTE_PUBLISH) {
                                        val publishDest = when (currentRoute) {
                                            AppRoutes.ROUTE_COMUNIDADE -> FeedType.COMUNIDADE
                                            AppRoutes.ROUTE_MUNDO -> FeedType.MUNDO
                                            else -> "MERCADO"
                                        }
                                        viewModel.onPublishDestinationChanged(publishDest)
                                    }
                                    navigateTopLevel(dest.route)
                                },
                                icon = {
                                    if (dest.route == AppRoutes.ROUTE_CONVERSAS && unreadChatsCount > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge { Text(if (unreadChatsCount > 9) "9+" else "$unreadChatsCount") }
                                            },
                                        ) {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = stringResource(dest.labelRes),
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes),
                                        )
                                    }
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                },
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                        NavigationRailItem(
                            selected = currentRoute == AppRoutes.ROUTE_MENU,
                            onClick = { navController.navigate(AppRoutes.ROUTE_MENU) },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == AppRoutes.ROUTE_MENU) Icons.Filled.Menu else Icons.Outlined.Menu,
                                    contentDescription = "Menu",
                                )
                            },
                            label = { Text("Menu", maxLines = 1, softWrap = false) },
                            modifier = Modifier.testTag("rail_menu_button"),
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .then(
                            if (isDetailRoute) Modifier
                            else Modifier.windowInsetsPadding(WindowInsets.statusBars),
                        ),
                ) {
                    if (showTopKonexaoChrome) {
                        val activeSearchValue = when (currentRoute) {
                            AppRoutes.ROUTE_COMUNIDADE, AppRoutes.ROUTE_MUNDO -> socialSearchQuery
                            AppRoutes.ROUTE_CONVERSAS -> chatSearchQuery
                            else -> searchDraft
                        }
                        KonexaoTopChrome(
                            currentRoute = currentRoute,
                            isSearchOpen = isSearchBarOpen,
                            onToggleSearchOpen = { viewModel.setSearchBarOpen(!isSearchBarOpen) },
                            searchQuery = activeSearchValue,
                            onSearchQueryChange = { q ->
                                when (currentRoute) {
                                    AppRoutes.ROUTE_COMUNIDADE, AppRoutes.ROUTE_MUNDO -> viewModel.onSocialSearchChanged(q)
                                    AppRoutes.ROUTE_CONVERSAS -> viewModel.onChatSearchChanged(q)
                                    else -> viewModel.onSearchDraftChanged(q)
                                }
                            },
                            onSubmitSearch = {
                                if (currentRoute == AppRoutes.ROUTE_VITRINE) {
                                    viewModel.submitSearch(null)
                                }
                            },
                            onClearSearch = {
                                when (currentRoute) {
                                    AppRoutes.ROUTE_COMUNIDADE, AppRoutes.ROUTE_MUNDO -> viewModel.onSocialSearchChanged("")
                                    AppRoutes.ROUTE_CONVERSAS -> viewModel.onChatSearchChanged("")
                                    else -> viewModel.clearSearch()
                                }
                            },
                            selectedProvince = selectedProvince,
                            onProvinceSelected = viewModel::onProvinceSelected,
                            selectedMunicipality = selectedMunicipality,
                            onMunicipalitySelected = viewModel::onMunicipalitySelected,
                            onSelectRoute = { route -> navigateTopLevel(route) },
                            unreadChatsCount = unreadChatsCount,
                            isLoggedIn = sellerProfile != null,
                        )
                        if (!isSearchBarOpen) {
                            val contextText = when (currentRoute) {
                                AppRoutes.ROUTE_VITRINE -> "🏪 Neste momento estás a navegar pelo Mercado"
                                AppRoutes.ROUTE_COMUNIDADE -> {
                                    val mun = sellerProfile?.originMunicipality?.takeIf { it.isNotBlank() } ?: "o teu município"
                                    "👥 Neste momento estás na tua Comunidade ($mun)"
                                }
                                AppRoutes.ROUTE_MUNDO -> "🌍 Neste momento estás a navegar pelo Mundo"
                                else -> ""
                            }
                            if (contextText.isNotBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = contextText,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = AppRoutes.ROUTE_VITRINE,
                        ) {
                        composable(AppRoutes.ROUTE_VITRINE) {
                            VitrineScreen(
                                uiState = vitrineState,
                                repository = viewModel.repository,
                                isSearchBarOpen = isSearchBarOpen,
                                onCollapseSearchKeepText = viewModel::collapseSearchBarKeepText,
                                onClearSearch = viewModel::clearSearch,
                                onProvinceSelected = viewModel::onProvinceSelected,
                                onOpenTextChat = { product ->
                                    viewModel.openMarketTextChat(product) { conv ->
                                        selectedConversationId = conv.id
                                        navigateTopLevel(AppRoutes.ROUTE_CONVERSAS)
                                    }
                                },
                                onProductClick = { productId ->
                                    navController.navigate("${AppRoutes.ROUTE_DETAIL}/$productId?openComments=false")
                                },
                                onToggleLike = viewModel::toggleLike,
                                onToggleFire = viewModel::toggleFire,
                                onRenewProduct = viewModel::renewProduct,
                                onAddComment = { prodId, name, loc, text, parentId, gProv, gMun, onResult ->
                                    viewModel.addComment(prodId, name, loc, text, parentId, gProv, gMun, onResult)
                                },
                                onObserveComments = viewModel::observeComments,
                                sellerProfile = sellerProfile,
                                guestCommenter = guestCommenter,
                                onRefresh = {
                                    viewModel.refreshVitrine { count ->
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                "Vitrine atualizada ($count produto${if (count == 1) "" else "s"} ativos)",
                                            )
                                        }
                                    }
                                },
                                onSyncComments = viewModel::syncCommentsForProduct,
                                onRecordView = viewModel::recordProductView,
                                onGoToPublish = {
                                    viewModel.onPublishDestinationChanged("MERCADO")
                                    navigateTopLevel(AppRoutes.ROUTE_PUBLISH)
                                },
                                savedTargetIds = savedTargetIds,
                                connectedPeerNames = connectedPeerNames,
                                onConnectSeller = { prod, onDone ->
                                    viewModel.connectWithPeer(
                                        peerName = prod.sellerName,
                                        peerPhone = prod.sellerContact,
                                        peerLocation = "${prod.originMunicipality}, ${prod.originProvince}",
                                        peerBadge = if (prod.sellerVerified) "Verificado" else "Mercado",
                                        onResult = onDone,
                                    )
                                },
                                onToggleSaveProduct = { prod ->
                                    viewModel.toggleSaveItem(
                                        targetId = prod.id,
                                        targetType = SavedTargetType.MERCADO,
                                        title = prod.title,
                                        subtitle = if (prod.priceKwanza > 0) "${prod.priceKwanza} Kz • ${prod.originProvince}" else prod.originProvince,
                                        authorName = prod.sellerName,
                                    )
                                },
                                onReportProduct = { prod ->
                                    pendingReportTarget = Triple(prod.id, prod.title, prod.sellerName)
                                },
                            )
                        }

                        composable(AppRoutes.ROUTE_COMUNIDADE) {
                            ComunidadeScreen(
                                posts = comunidadePosts,
                                repository = viewModel.repository,
                                sellerProfile = sellerProfile,
                                isSearchBarOpen = isSearchBarOpen,
                                onCollapseSearchKeepText = viewModel::collapseSearchBarKeepText,
                                onRefresh = viewModel::refreshFeeds,
                                onRecordPostView = viewModel::recordSocialPostView,
                                onToggleLike = viewModel::toggleSocialPostLike,
                                onToggleDislike = viewModel::toggleSocialPostDislike,
                                onObserveComments = viewModel::observeSocialComments,
                                onAddComment = viewModel::addSocialComment,
                                onStartTextChat = { post ->
                                    viewModel.openCommunityTextChat(post) { conv ->
                                        selectedConversationId = conv.id
                                        navigateTopLevel(AppRoutes.ROUTE_CONVERSAS)
                                    }
                                },
                                onGoToPublishComunidade = {
                                    viewModel.onPublishDestinationChanged(FeedType.COMUNIDADE)
                                    navigateTopLevel(AppRoutes.ROUTE_PUBLISH)
                                },
                                searchQuery = socialSearchQuery,
                                selectedProvince = selectedProvince,
                                selectedMunicipality = selectedMunicipality,
                                isLoading = isInitialFeedsLoading,
                                isRefreshing = isRefreshingFeeds,
                                savedTargetIds = savedTargetIds,
                                connectedPeerNames = connectedPeerNames,
                                onToggleSavePost = { post ->
                                    viewModel.toggleSaveItem(
                                        targetId = post.id,
                                        targetType = SavedTargetType.COMUNIDADE,
                                        title = post.title,
                                        subtitle = post.description.take(90),
                                        authorName = post.authorName,
                                    )
                                },
                                onConnectAuthor = { post, onDone ->
                                    viewModel.connectWithPeer(
                                        peerName = post.authorName,
                                        peerLocation = post.authorLocation,
                                        peerBadge = post.authorBadge,
                                        isAgentFollow = post.isSeed,
                                        onResult = onDone,
                                    )
                                },
                                onUnfollowAgent = { post ->
                                    viewModel.unfollowAgent(post.authorName)
                                },
                                onReportPost = { post ->
                                    pendingReportTarget = Triple(post.id, post.title, post.authorName)
                                },
                            )
                        }

                        composable(AppRoutes.ROUTE_PUBLISH) {
                            PublishScreen(
                                form = publishForm,
                                onTitleChanged = viewModel::onPublishTitleChanged,
                                onDescriptionChanged = viewModel::onPublishDescriptionChanged,
                                onPriceChanged = viewModel::onPublishPriceChanged,
                                onIsNegotiableChanged = viewModel::onIsNegotiableChanged,
                                onAlternativeContactChanged = viewModel::onAlternativeContactChanged,
                                onCategoryChanged = viewModel::onPublishCategoryChanged,
                                onIsFeaturedChanged = viewModel::onIsFeaturedChanged,
                                onSponsorDaysChanged = viewModel::onSponsorDaysChanged,
                                onUseDefaultSponsorLocationChanged = viewModel::onUseDefaultSponsorLocationChanged,
                                onSponsorTargetProvinceChanged = viewModel::onSponsorTargetProvinceChanged,
                                onSponsorTargetMunicipalityChanged = viewModel::onSponsorTargetMunicipalityChanged,
                                onMediaTypeChanged = viewModel::onMediaTypeChanged,
                                onPhotosPicked = viewModel::onPhotosPicked,
                                onVideoPicked = viewModel::onVideoPicked,
                                onAddCapturedPhoto = viewModel::addCapturedPhoto,
                                onSetCapturedVideo = viewModel::setCapturedVideo,
                                onCreateTempCameraImageUri = viewModel::createTempCameraImageUri,
                                onCreateTempCameraVideoUri = viewModel::createTempCameraVideoUri,
                                onRemoveMediaAt = viewModel::removeSelectedMediaAt,
                                onPublishDestinationChanged = viewModel::onPublishDestinationChanged,
                                onMarketPostModeChanged = viewModel::onMarketPostModeChanged,
                                onSocialCategoryChanged = viewModel::onSocialCategoryChanged,
                                onPublishSocialClick = {
                                    viewModel.publishSocialPost { created ->
                                        val destRoute = if (created.feedType == FeedType.MUNDO) {
                                            AppRoutes.ROUTE_MUNDO
                                        } else {
                                            AppRoutes.ROUTE_COMUNIDADE
                                        }
                                        navigateTopLevel(destRoute)
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Publicado em ${created.feedType}!")
                                        }
                                    }
                                },
                                onPublishClick = {
                                    viewModel.publishProduct { created ->
                                        navigateTopLevel(AppRoutes.ROUTE_VITRINE)
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                "\"${created.title}\" publicado na Konexão!",
                                            )
                                        }
                                    }
                                },
                                sellerProfile = sellerProfile,
                                todayPublishCount = todayPublishCount,
                                onOpenSellerPlan = { navController.navigate(AppRoutes.ROUTE_PLAN) },
                                onOpenWalletTopUp = {
                                    requestedMenuSection = "WALLET"
                                    navController.navigate(AppRoutes.ROUTE_MENU)
                                },
                                onRegisterSeller = { tier, name, contact, prov, mun, securityPin, avatarUri, biNum, biFront, biBack, selfie, inviteCode, companyNif, onDone ->
                                    viewModel.registerSellerProfile(
                                        tier = tier,
                                        name = name,
                                        contact = contact,
                                        province = prov,
                                        municipality = mun,
                                        securityPin = securityPin,
                                        avatarUri = avatarUri,
                                        biNumber = biNum,
                                        biFrontUri = biFront,
                                        biBackUri = biBack,
                                        selfieUri = selfie,
                                        inviteCode = inviteCode,
                                        companyNif = companyNif,
                                    ) { res ->
                                        onDone(res.map { })
                                    }
                                },
                                onVerifySellerRecovery = viewModel::verifySellerRecovery,
                                onSetSellerPin = viewModel::setSellerPin,
                                onLoginSeller = viewModel::loginSeller,
                                onBack = { navController.popBackStack() },
                            )
                        }

                        composable(AppRoutes.ROUTE_MUNDO) {
                            MundoScreen(
                                posts = mundoPosts,
                                repository = viewModel.repository,
                                sellerProfile = sellerProfile,
                                isSearchBarOpen = isSearchBarOpen,
                                onCollapseSearchKeepText = viewModel::collapseSearchBarKeepText,
                                onRefresh = viewModel::refreshFeeds,
                                onRecordPostView = viewModel::recordSocialPostView,
                                onToggleLike = viewModel::toggleSocialPostLike,
                                onToggleDislike = viewModel::toggleSocialPostDislike,
                                onObserveComments = viewModel::observeSocialComments,
                                onAddComment = viewModel::addSocialComment,
                                onStartTextChat = { post ->
                                    viewModel.openCommunityTextChat(post) { conv ->
                                        selectedConversationId = conv.id
                                        navigateTopLevel(AppRoutes.ROUTE_CONVERSAS)
                                    }
                                },
                                onGoToPublishMundo = {
                                    viewModel.onPublishDestinationChanged(FeedType.MUNDO)
                                    navigateTopLevel(AppRoutes.ROUTE_PUBLISH)
                                },
                                searchQuery = socialSearchQuery,
                                selectedProvince = selectedProvince,
                                isLoading = isInitialFeedsLoading,
                                isRefreshing = isRefreshingFeeds,
                                savedTargetIds = savedTargetIds,
                                connectedPeerNames = connectedPeerNames,
                                onToggleSavePost = { post ->
                                    viewModel.toggleSaveItem(
                                        targetId = post.id,
                                        targetType = SavedTargetType.MUNDO,
                                        title = post.title,
                                        subtitle = post.description.take(90),
                                        authorName = post.authorName,
                                    )
                                },
                                onConnectAuthor = { post, onDone ->
                                    viewModel.connectWithPeer(
                                        peerName = post.authorName,
                                        peerLocation = post.authorLocation,
                                        peerBadge = post.authorBadge,
                                        isAgentFollow = post.isSeed,
                                        onResult = onDone,
                                    )
                                },
                                onUnfollowAgent = { post ->
                                    viewModel.unfollowAgent(post.authorName)
                                },
                                onReportPost = { post ->
                                    pendingReportTarget = Triple(post.id, post.title, post.authorName)
                                },
                            )
                        }

                        composable(AppRoutes.ROUTE_CONVERSAS) {
                            ConversasScreen(
                                conversations = conversations,
                                selectedConversationId = selectedConversationId,
                                sellerProfile = sellerProfile,
                                onSelectConversation = { id -> selectedConversationId = id },
                                onObserveMessages = viewModel::observeChatMessages,
                                onMarkRead = viewModel::markConversationRead,
                                onToggleFavorite = viewModel::toggleChatFavorite,
                                onSendMessage = viewModel::sendChatTextMessage,
                                onEditMessage = viewModel::editChatTextMessage,
                                onDeleteMessage = viewModel::deleteChatTextMessage,
                                onDeleteConversation = { convId ->
                                    if (selectedConversationId == convId) {
                                        selectedConversationId = null
                                    }
                                    viewModel.deleteChatConversation(convId)
                                },
                                onOpenMenu = { navController.navigate(AppRoutes.ROUTE_MENU) },
                                searchQuery = chatSearchQuery,
                            )
                        }

                        composable(AppRoutes.ROUTE_MENU) {
                            val myProducts = remember(vitrineState.products, sellerProfile) {
                                val prof = sellerProfile
                                if (prof == null) {
                                    emptyList()
                                } else {
                                    vitrineState.products.filter { item ->
                                        (prof.contact.isNotBlank() && item.sellerContact == prof.contact) ||
                                            item.sellerName.equals(prof.name, ignoreCase = true)
                                    }
                                }
                            }
                            MenuScreen(
                                sellerProfile = sellerProfile,
                                myProducts = myProducts,
                                topSearchDemands = topSearchDemands,
                                receipts = allReceipts,
                                walletTransactions = walletTransactions,
                                adminConfig = adminConfig,
                                repository = viewModel.repository,
                                onCreateTempCameraImageUri = viewModel::createTempCameraImageUri,
                                onRegisterSeller = { tier, name, contact, prov, mun, securityPin, avatarUri, biNum, biFront, biBack, selfie, inviteCode, companyNif, onDone ->
                                    viewModel.registerSellerProfile(
                                        tier = tier,
                                        name = name,
                                        contact = contact,
                                        province = prov,
                                        municipality = mun,
                                        securityPin = securityPin,
                                        avatarUri = avatarUri,
                                        biNumber = biNum,
                                        biFrontUri = biFront,
                                        biBackUri = biBack,
                                        selfieUri = selfie,
                                        inviteCode = inviteCode,
                                        companyNif = companyNif,
                                    ) { res ->
                                        onDone(res.map { })
                                    }
                                },
                                onVerifySellerRecovery = viewModel::verifySellerRecovery,
                                onSetSellerPin = viewModel::setSellerPin,
                                onLoginSeller = { profile -> viewModel.loginSeller(profile) },
                                onLogoutSeller = { viewModel.logoutSeller() },
                                onUpdateSensitiveProfile = viewModel::updateSensitiveProfile,
                                onSubmitWalletTopUp = viewModel::submitWalletTopUp,
                                onFindRecipientByAccount = viewModel::findRecipientByAccount,
                                onTransferDt = viewModel::transferDtToAccount,
                                onPurchasePlanWithWallet = viewModel::purchasePlanWithWallet,
                                onSponsorProductWithWallet = viewModel::sponsorProductWithWallet,
                                onOpenVerifyAccount = { navController.navigate(AppRoutes.ROUTE_PLAN) },
                                onRenewProduct = viewModel::renewProduct,
                                onProductClick = { productId ->
                                    navController.navigate("${AppRoutes.ROUTE_DETAIL}/$productId?openComments=false")
                                },
                                onPublishDemandClick = { term ->
                                    viewModel.prefillPublishTitle(term)
                                    viewModel.onPublishDestinationChanged("MERCADO")
                                    navigateTopLevel(AppRoutes.ROUTE_PUBLISH)
                                },
                                onSyncReceipts = viewModel::syncSellerReceiptsNow,
                                onGetReferralStats = viewModel::getReferralStats,
                                requestedSection = requestedMenuSection,
                                onConsumedRequestedSection = { requestedMenuSection = null },
                                onNavigateBack = { navController.popBackStack() },
                                comunidadePosts = comunidadePosts,
                                mundoPosts = mundoPosts,
                                allMarketProducts = vitrineState.products,
                                connections = connections,
                                savedPosts = savedPosts,
                                feedbackReports = feedbackReports,
                                themeMode = themeMode,
                                wellbeingDailyLimit = wellbeingDailyLimit,
                                wellbeingPauseMinutes = wellbeingPauseMinutes,
                                onSelectThemeMode = viewModel::setThemeMode,
                                onSaveWellbeing = viewModel::updateWellbeingSettings,
                                onAddConnection = { name, phone, loc ->
                                    viewModel.connectWithPeer(peerName = name, peerPhone = phone, peerLocation = loc)
                                },
                                onUpdateConnectionStatus = viewModel::updateConnectionStatus,
                                onRemoveConnection = viewModel::removeConnection,
                                onStartDirectChat = { conn ->
                                    viewModel.openDirectTextChatWithConnection(conn) { conv ->
                                        selectedConversationId = conv.id
                                        navigateTopLevel(AppRoutes.ROUTE_CONVERSAS)
                                    }
                                },
                                onRemoveSavedPost = { item ->
                                    viewModel.toggleSaveItem(
                                        targetId = item.targetId,
                                        targetType = item.targetType,
                                        title = item.title,
                                        subtitle = item.subtitle,
                                        authorName = item.authorName,
                                    )
                                },
                                onSubmitFeedbackOrReport = { kind, reason, details, onDone ->
                                    viewModel.submitSuggestionOrReport(
                                        kind = kind,
                                        reason = reason,
                                        details = details,
                                    ) { res ->
                                        onDone(res.map { })
                                    }
                                },
                                onOpenAdmin = { navController.navigate(AppRoutes.ROUTE_ADMIN) },
                                initialFeedContext = lastFeedContext,
                                onUpdateBasicAvatar = viewModel::updateBasicAvatar,
                            )
                        }

                        composable(
                            route = AppRoutes.ROUTE_DETAIL_PATTERN,
                            arguments = listOf(
                                navArgument("productId") { type = NavType.StringType },
                                navArgument("openComments") {
                                    type = NavType.BoolType
                                    defaultValue = false
                                },
                            ),
                        ) { backStackEntry ->
                            val productId = backStackEntry.arguments?.getString("productId") ?: ""
                            val openComments = backStackEntry.arguments?.getBoolean("openComments") ?: false
                            val product by viewModel.observeProduct(productId)
                                .collectAsStateWithLifecycle(initialValue = null)

                            ProductDetailScreen(
                                product = product,
                                repository = viewModel.repository,
                                onBack = { navController.popBackStack() },
                                onToggleFeatured = viewModel::toggleFeaturedProduct,
                                onToggleLike = viewModel::toggleLike,
                                onToggleFire = viewModel::toggleFire,
                                onRenewProduct = viewModel::renewProduct,
                                onAddComment = { prodId, name, loc, text, parentId, gProv, gMun, onResult ->
                                    viewModel.addComment(prodId, name, loc, text, parentId, gProv, gMun, onResult)
                                },
                                onObserveComments = viewModel::observeComments,
                                sellerProfile = sellerProfile,
                                guestCommenter = guestCommenter,
                                openCommentsInitially = openComments,
                                onSyncComments = viewModel::syncCommentsForProduct,
                                onRecordView = viewModel::recordProductView,
                                connectedPeerNames = connectedPeerNames,
                                onConnectSeller = { prod, onDone ->
                                    viewModel.connectWithPeer(
                                        peerName = prod.sellerName,
                                        peerPhone = prod.sellerContact,
                                        peerLocation = "${prod.originMunicipality}, ${prod.originProvince}",
                                        peerBadge = if (prod.sellerVerified) "Verificado" else "Mercado",
                                        onResult = onDone,
                                    )
                                },
                                onOpenTextChat = { targetProduct ->
                                    viewModel.openMarketTextChat(targetProduct) { conv ->
                                        selectedConversationId = conv.id
                                        navigateTopLevel(AppRoutes.ROUTE_CONVERSAS)
                                    }
                                },
                                onDeleteProduct = { target ->
                                    viewModel.deleteProduct(target) {
                                        navController.popBackStack()
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Produto apagado do telefone.")
                                        }
                                    }
                                },
                            )
                        }

                        composable(AppRoutes.ROUTE_PLAN) {
                            SellerPlanScreen(
                                sellerProfile = sellerProfile,
                                todayPublishCount = todayPublishCount,
                                repository = viewModel.repository,
                                adminConfig = adminConfig,
                                receipts = allReceipts,
                                onCreateTempCameraImageUri = viewModel::createTempCameraImageUri,
                                onBack = { navController.popBackStack() },
                                showBackButton = true,
                                onSubmitBi = viewModel::submitBiVerification,
                                onUpdateBasicAvatar = viewModel::updateBasicAvatar,
                                onUpdateSellerBio = viewModel::updateSellerBio,
                                onSubmitWalletTopUp = viewModel::submitWalletTopUp,
                                onTransferDt = viewModel::transferDtToAccount,
                                onFindRecipientByAccount = viewModel::findRecipientByAccount,
                                onGetReferralStats = viewModel::getReferralStats,
                                onLogoutSeller = { viewModel.logoutSeller() },
                            )
                        }

                        composable(AppRoutes.ROUTE_ADMIN) {
                            AdminScreen(
                                isAuthenticated = isAdminAuthenticated,
                                currentAdmin = currentAdminMember,
                                adminConfig = adminConfig,
                                adminMembers = adminMembers,
                                sellerProfile = sellerProfile,
                                receipts = allReceipts,
                                products = vitrineState.products,
                                totalStorageBytes = vitrineState.totalStorageBytes,
                                repository = viewModel.repository,
                                onBack = { navController.popBackStack() },
                                onSetupAdmin = viewModel::setupAdminAccount,
                                onLoginAdmin = viewModel::loginAdmin,
                                onLogoutAdmin = viewModel::logoutAdmin,
                                onApproveReceipt = { receipt, confirmedAmt ->
                                    viewModel.approvePaymentReceipt(receipt, confirmedAmt)
                                },
                                onRejectReceipt = viewModel::rejectPaymentReceipt,
                                onApproveBi = viewModel::approveBiVerification,
                                onRejectBi = viewModel::rejectBiVerification,
                                onDeleteProduct = { target ->
                                    viewModel.deleteProduct(target)
                                },
                                onUpdatePaymentInfo = viewModel::updateAdminPaymentInfo,
                                onSaveAdminMember = viewModel::saveAdminMember,
                                onRemoveAdminMember = viewModel::removeAdminMember,
                                cloudCheckStatus = cloudCheckStatus,
                                onTestSupabase = viewModel::testSupabaseConnection,
                                isCloudConfigured = viewModel.isCloudConfigured,
                                seedAgents = seedAgents,
                                onUpdateSeedAgent = viewModel::updateSeedAgentConfig,
                                onTriggerSeedAgentPost = viewModel::triggerSeedAgentPost,
                            )
                        }
                    }
                    }
                }
            }
        }

        if (showNotificationsSheet) {
            NotificationsSheet(
                notifications = notifications,
                onMarkRead = viewModel::markNotificationRead,
                onMarkAllRead = viewModel::markAllNotificationsRead,
                onClearRead = viewModel::clearReadNotifications,
                onNotificationClick = { notif ->
                    showNotificationsSheet = false
                    val suggested = notif.suggestedTitle
                    val pid = notif.targetProductId
                    if (!suggested.isNullOrBlank()) {
                        viewModel.prefillPublishTitle(suggested)
                        navigateTopLevel(AppRoutes.ROUTE_PUBLISH)
                    } else if (!pid.isNullOrBlank()) {
                        when {
                            pid.startsWith("SOCIAL:MUNDO:") -> navigateTopLevel(AppRoutes.ROUTE_MUNDO)
                            pid.startsWith("SOCIAL:COMUNIDADE:") -> navigateTopLevel(AppRoutes.ROUTE_COMUNIDADE)
                            else -> navController.navigate("${AppRoutes.ROUTE_DETAIL}/$pid?openComments=${notif.openComments}")
                        }
                    }
                },
                onDismiss = { showNotificationsSheet = false },
            )
        }

        pendingReportTarget?.let { (targetId, targetTitle, targetAuthor) ->
            var selectedReason by remember(targetId) { mutableStateOf("Conteúdo impróprio") }
            var reportDetails by remember(targetId) { mutableStateOf("") }
            val reasons = listOf("Conteúdo impróprio", "Burla ou fraude", "Spam / Repetitivo", "Informação falsa")

            AlertDialog(
                onDismissRequest = { pendingReportTarget = null },
                title = {
                    Text(
                        text = "Denunciar Publicação",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Alvo: \"$targetTitle\" (${targetAuthor.ifBlank { "Utilizador" }})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        reasons.forEach { reason ->
                            FilterChip(
                                selected = selectedReason == reason,
                                onClick = { selectedReason = reason },
                                label = { Text(reason) },
                            )
                        }
                        OutlinedTextField(
                            value = reportDetails,
                            onValueChange = { reportDetails = it },
                            label = { Text("Detalhes (opcional)") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.submitSuggestionOrReport(
                                kind = FeedbackKind.REPORT,
                                reason = selectedReason,
                                details = reportDetails.trim(),
                                targetId = targetId,
                                targetAuthor = targetAuthor,
                            ) {
                                pendingReportTarget = null
                                scope.launch {
                                    snackbarHostState.showSnackbar("Denúncia enviada à moderação Konexão.")
                                }
                            }
                        },
                    ) {
                        Text("Enviar Denúncia")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingReportTarget = null }) {
                        Text("Cancelar")
                    }
                },
            )
        }
    }
}
