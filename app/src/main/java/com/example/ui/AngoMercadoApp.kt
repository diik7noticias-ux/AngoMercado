package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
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
import android.Manifest
import com.example.data.AngolaGeography
import com.example.data.ConnectionStatus
import com.example.data.FeedType
import com.example.data.FeedbackKind
import com.example.data.SavedTargetType
import com.example.ui.components.KonexaoBottomBar
import com.example.ui.components.KonexaoDrawerContent
import com.example.ui.components.KonexaoFullscreenSearchOverlay
import com.example.ui.components.KonexaoTopBar
import com.example.ui.components.NotificationsSheet
import com.example.ui.components.SellerAuthDialog
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.ComunidadeScreen
import com.example.ui.screens.ConversasScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MenuScreen
import com.example.ui.screens.MundoScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.screens.PublishScreen
import com.example.ui.screens.SellerPlanScreen
import com.example.ui.screens.VitrineScreen
import com.example.util.DeviceLocationResolver
import kotlinx.coroutines.launch

object AppRoutes {
    const val ROUTE_HOME = "home"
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
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

@Composable
fun AngoMercadoApp(
    viewModel: AngoMercadoViewModel = viewModel(),
    mercadoViewModel: MercadoViewModel = viewModel(),
    comunidadeViewModel: ComunidadeViewModel = viewModel(),
    carteiraViewModel: CarteiraViewModel = viewModel(),
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val topSnackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val vitrineState by mercadoViewModel.vitrineState.collectAsStateWithLifecycle()
    val allProducts by viewModel.repository.allProducts.collectAsStateWithLifecycle(initialValue = emptyList())
    val recentSearches by mercadoViewModel.recentSearchesState.collectAsStateWithLifecycle()
    val searchDraft by mercadoViewModel.searchDraft.collectAsStateWithLifecycle()
    val isSearchBarOpen by viewModel.isSearchBarOpen.collectAsStateWithLifecycle()
    val publishForm by mercadoViewModel.publishForm.collectAsStateWithLifecycle()
    val sellerProfile by viewModel.sellerProfileState.collectAsStateWithLifecycle()
    val guestCommenter by viewModel.guestCommenterState.collectAsStateWithLifecycle()
    val todayPublishCount by mercadoViewModel.todayPublishCountState.collectAsStateWithLifecycle()
    val notifications by viewModel.notificationsState.collectAsStateWithLifecycle()
    val unreadNotificationsCount by viewModel.unreadNotificationsCount.collectAsStateWithLifecycle()
    val allReceipts by carteiraViewModel.allReceiptsState.collectAsStateWithLifecycle()
    val adminConfig by viewModel.adminConfigState.collectAsStateWithLifecycle()
    val adminMembers by viewModel.adminMembersState.collectAsStateWithLifecycle()
    val topSearchDemands by mercadoViewModel.topSearchDemandsState.collectAsStateWithLifecycle()
    val walletTransactions by carteiraViewModel.walletTransactionsState.collectAsStateWithLifecycle()
    val isAdminAuthenticated by viewModel.isAdminAuthenticated.collectAsStateWithLifecycle()
    val currentAdminMember by viewModel.currentAdminMember.collectAsStateWithLifecycle()
    val cloudCheckStatus by viewModel.cloudCheckStatus.collectAsStateWithLifecycle()
    val comunidadePosts by comunidadeViewModel.comunidadePostsState.collectAsStateWithLifecycle()
    val mundoPosts by comunidadeViewModel.mundoPostsState.collectAsStateWithLifecycle()
    val conversations by comunidadeViewModel.conversationsState.collectAsStateWithLifecycle()
    val seedAgents by comunidadeViewModel.seedAgentsState.collectAsStateWithLifecycle()
    val connections by comunidadeViewModel.connectionsState.collectAsStateWithLifecycle()
    val savedPosts by comunidadeViewModel.savedPostsState.collectAsStateWithLifecycle()
    val feedbackReports by comunidadeViewModel.feedbackReportsState.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeModeState.collectAsStateWithLifecycle()
    val wellbeingDailyLimit by viewModel.wellbeingDailyLimit.collectAsStateWithLifecycle()
    val wellbeingPauseMinutes by viewModel.wellbeingPauseMinutes.collectAsStateWithLifecycle()
    val biometricTxRequired by viewModel.biometricTxRequiredState.collectAsStateWithLifecycle()
    val socialSearchQuery by comunidadeViewModel.socialSearchQuery.collectAsStateWithLifecycle()
    val chatSearchQuery by comunidadeViewModel.chatSearchQuery.collectAsStateWithLifecycle()
    val selectedProvince by mercadoViewModel.selectedProvinceState.collectAsStateWithLifecycle()
    val selectedMunicipality by mercadoViewModel.selectedMunicipalityState.collectAsStateWithLifecycle()
    val communityMunicipality by comunidadeViewModel.communityMunicipalityState.collectAsStateWithLifecycle()
    val detectedDeviceProvince by comunidadeViewModel.detectedDeviceProvinceState.collectAsStateWithLifecycle()
    val isInitialFeedsLoading by comunidadeViewModel.isInitialFeedsLoadingState.collectAsStateWithLifecycle()
    val isRefreshingFeeds by comunidadeViewModel.isRefreshingFeedsState.collectAsStateWithLifecycle()
    val communityProvince = remember(sellerProfile, detectedDeviceProvince, guestCommenter.province) {
        sellerProfile?.originProvince?.takeIf { it.isNotBlank() }
            ?: detectedDeviceProvince
            ?: guestCommenter.province.takeIf { it.isNotBlank() }
            ?: "Luanda"
    }
    val appContext = LocalContext.current
    var askedLocationPermission by remember { mutableStateOf(false) }
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            scope.launch {
                val resolved = DeviceLocationResolver.resolveAngolaProvince(appContext)
                if (resolved != null) {
                    comunidadeViewModel.setDetectedDeviceProvince(resolved)
                }
            }
        }
    }
    val requestDeviceProvincePermission: () -> Unit = {
        if (DeviceLocationResolver.hasLocationPermission(appContext)) {
            scope.launch {
                val resolved = DeviceLocationResolver.resolveAngolaProvince(appContext)
                if (resolved != null) {
                    comunidadeViewModel.setDetectedDeviceProvince(resolved)
                }
            }
        } else if (!askedLocationPermission) {
            askedLocationPermission = true
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }
    LaunchedEffect(Unit) {
        if (DeviceLocationResolver.hasLocationPermission(appContext)) {
            val resolved = DeviceLocationResolver.resolveAngolaProvince(appContext)
            if (resolved != null) {
                comunidadeViewModel.setDetectedDeviceProvince(resolved)
            }
        }
    }
    LaunchedEffect(communityProvince) {
        val validMuns = AngolaGeography.getMunicipalities(communityProvince)
        if (communityMunicipality != "Todos" && communityMunicipality !in validMuns) {
            comunidadeViewModel.onCommunityMunicipalityChanged("Todos")
        }
    }
    val unreadChatsCount = remember(conversations) { conversations.sumOf { it.unreadCount } }
    val savedTargetIds = remember(savedPosts) { savedPosts.map { it.targetId }.toSet() }
    val connectedPeerNames = remember(connections) {
        connections
            .filter { it.status == ConnectionStatus.ACCEPTED }
            .map { it.peerName.trim().lowercase() }
            .toSet()
    }
    val connectionStatusByPeer = remember(connections) {
        connections.associate { it.peerName.trim().lowercase() to it.status }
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
    var showAuthDialog by remember { mutableStateOf(false) }
    var pendingReportTarget by remember { mutableStateOf<Triple<String, String, String>?>(null) } // targetId, title, author

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val currentRoute = currentDestination?.route
    LaunchedEffect(currentRoute, sellerProfile == null) {
        if ((currentRoute == AppRoutes.ROUTE_HOME || currentRoute == AppRoutes.ROUTE_COMUNIDADE) && sellerProfile == null) {
            requestDeviceProvincePermission()
        }
    }
    LaunchedEffect(currentRoute) {
        when (currentRoute) {
            AppRoutes.ROUTE_HOME, AppRoutes.ROUTE_VITRINE -> lastFeedContext = "MERCADO"
            AppRoutes.ROUTE_COMUNIDADE -> lastFeedContext = FeedType.COMUNIDADE
            AppRoutes.ROUTE_MUNDO -> lastFeedContext = FeedType.MUNDO
        }
    }
    val isDetailRoute = currentRoute == AppRoutes.ROUTE_DETAIL_PATTERN
    val isActiveChatThread = currentRoute == AppRoutes.ROUTE_CONVERSAS && selectedConversationId != null
    val showTopKonexaoChrome = currentRoute in setOf(
        AppRoutes.ROUTE_HOME,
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
                route = AppRoutes.ROUTE_HOME,
                label = "Início",
                selectedIcon = Icons.Filled.Home,
                unselectedIcon = Icons.Outlined.Home,
                testTag = "rail_home",
            ),
            TopLevelDestination(
                route = AppRoutes.ROUTE_PLAN,
                label = "Carteira",
                selectedIcon = Icons.Filled.AccountBalanceWallet,
                unselectedIcon = Icons.Outlined.AccountBalanceWallet,
                testTag = "rail_wallet",
            ),
            TopLevelDestination(
                route = AppRoutes.ROUTE_CONVERSAS,
                label = "Conversas",
                selectedIcon = Icons.Filled.ChatBubble,
                unselectedIcon = Icons.Outlined.ChatBubbleOutline,
                testTag = "rail_conversas",
            ),
            TopLevelDestination(
                route = AppRoutes.ROUTE_PUBLISH,
                label = "Publicar",
                selectedIcon = Icons.Filled.AddCircle,
                unselectedIcon = Icons.Outlined.AddCircleOutline,
                testTag = "rail_publish",
            ),
        )
    }

    LaunchedEffect(viewModel) {
        viewModel.reactionFeedback.collect { message ->
            if (message.contains("Sem internet", ignoreCase = true)) {
                topSnackbarHostState.showSnackbar(message)
            } else {
                snackbarHostState.showSnackbar(message)
            }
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

    val isLoggedIn = sellerProfile != null

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = !hideNavChrome && !isSearchBarOpen && isLoggedIn,
        drawerContent = {
            KonexaoDrawerContent(
                sellerProfile = sellerProfile,
                repository = viewModel.repository,
                onSelectMenuSection = { section ->
                    requestedMenuSection = section
                    navController.navigate(AppRoutes.ROUTE_MENU)
                },
                onOpenAdmin = { navController.navigate(AppRoutes.ROUTE_ADMIN) },
                onOpenAuth = { showAuthDialog = true },
                onLogout = { viewModel.logoutSeller() },
                onCloseDrawer = { scope.launch { drawerState.close() } },
            )
        },
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useRail && showTopKonexaoChrome) {
                        KonexaoBottomBar(
                            currentRoute = currentRoute,
                            isLoggedIn = isLoggedIn,
                            unreadChatsCount = unreadChatsCount,
                            onOpenWallet = { navController.navigate(AppRoutes.ROUTE_PLAN) },
                            onOpenMenuDrawer = { scope.launch { drawerState.open() } },
                            onOpenHome = { navigateTopLevel(AppRoutes.ROUTE_HOME) },
                            onOpenConversas = { navigateTopLevel(AppRoutes.ROUTE_CONVERSAS) },
                            onPublishClick = {
                                val dest = if (sellerProfile?.isPersonAccount() == true) {
                                    FeedType.COMUNIDADE
                                } else {
                                    "MERCADO"
                                }
                                mercadoViewModel.onPublishDestinationChanged(dest)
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
                        val visibleRailDestinations = if (isLoggedIn) {
                            topDestinations
                        } else {
                            topDestinations.filter {
                                it.route == AppRoutes.ROUTE_HOME || it.route == AppRoutes.ROUTE_PUBLISH
                            }
                        }
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxHeight()
                                .windowInsetsPadding(WindowInsets.statusBars),
                        ) {
                            visibleRailDestinations.forEach { dest ->
                                val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        if (dest.route == AppRoutes.ROUTE_PUBLISH) {
                                            val publishDest = if (sellerProfile?.isPersonAccount() == true) {
                                                FeedType.COMUNIDADE
                                            } else {
                                                "MERCADO"
                                            }
                                            mercadoViewModel.onPublishDestinationChanged(publishDest)
                                            navigateTopLevel(AppRoutes.ROUTE_PUBLISH)
                                        } else if (dest.route == AppRoutes.ROUTE_PLAN) {
                                            navController.navigate(AppRoutes.ROUTE_PLAN)
                                        } else {
                                            navigateTopLevel(dest.route)
                                        }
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
                                                    contentDescription = dest.label,
                                                )
                                            }
                                        } else {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label,
                                            )
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = dest.label,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    },
                                    modifier = Modifier.testTag(dest.testTag),
                                )
                            }
                            if (isLoggedIn) {
                                NavigationRailItem(
                                    selected = drawerState.isOpen || currentRoute == AppRoutes.ROUTE_MENU,
                                    onClick = { scope.launch { drawerState.open() } },
                                    icon = {
                                        Icon(
                                            imageVector = if (drawerState.isOpen) Icons.Filled.Menu else Icons.Outlined.Menu,
                                            contentDescription = "Menu",
                                        )
                                    },
                                    label = { Text("Menu", maxLines = 1, softWrap = false) },
                                    modifier = Modifier.testTag("rail_menu_button"),
                                )
                            }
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
                            val hasActiveFilter = vitrineState.searchQuery.isNotBlank() ||
                                selectedProvince != "Todas" ||
                                selectedMunicipality != "Todos"
                            KonexaoTopBar(
                                sellerProfile = sellerProfile,
                                repository = viewModel.repository,
                                isSearchOpen = isSearchBarOpen,
                                hasActiveFilter = hasActiveFilter,
                                unreadNotificationsCount = unreadNotificationsCount,
                                onAdminEasterEggTriggered = { navController.navigate(AppRoutes.ROUTE_ADMIN) },
                                onProfileClick = {
                                    requestedMenuSection = "PROFILE"
                                    navController.navigate(AppRoutes.ROUTE_MENU)
                                },
                                onLoginClick = { showAuthDialog = true },
                                onToggleSearchOpen = { viewModel.setSearchBarOpen(!isSearchBarOpen) },
                                onOpenNotifications = { showNotificationsSheet = true },
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        ) {
                            NavHost(
                                navController = navController,
                                startDestination = AppRoutes.ROUTE_HOME,
                            ) {
                            composable(AppRoutes.ROUTE_HOME) {
                                HomeScreen(
                                    products = allProducts,
                                    comunidadePosts = comunidadePosts,
                                    mundoPosts = mundoPosts,
                                    repository = viewModel.repository,
                                    sellerProfile = sellerProfile,
                                    selectedProvince = selectedProvince,
                                    selectedMunicipality = selectedMunicipality,
                                    searchQuery = vitrineState.searchQuery,
                                    viewerProvince = if (selectedProvince != "Todas") selectedProvince else communityProvince,
                                    viewerMunicipality = if (selectedMunicipality != "Todos") {
                                        selectedMunicipality
                                    } else {
                                        sellerProfile?.originMunicipality?.takeIf { it.isNotBlank() }
                                            ?: guestCommenter.municipality
                                    },
                                    isSearchBarOpen = isSearchBarOpen,
                                    onCollapseSearchKeepText = viewModel::collapseSearchBarKeepText,
                                    onProvinceSelected = mercadoViewModel::onProvinceSelected,
                                    onClearAllFilters = {
                                        mercadoViewModel.clearSearch()
                                        mercadoViewModel.onProvinceSelected("Todas")
                                    },
                                    isInitialLoading = isInitialFeedsLoading && vitrineState.isInitialLoading,
                                    isRefreshing = isRefreshingFeeds || vitrineState.isRefreshing,
                                    onRefresh = {
                                        comunidadeViewModel.refreshFeeds()
                                        mercadoViewModel.refreshVitrine { count ->
                                            scope.launch {
                                                snackbarHostState.showSnackbar(
                                                    "Feed atualizado ($count anúncio${if (count == 1) "" else "s"} ativos)",
                                                )
                                            }
                                        }
                                    },
                                    onProductClick = { productId ->
                                        navController.navigate("${AppRoutes.ROUTE_DETAIL}/$productId?openComments=false")
                                    },
                                    onRecordProductView = mercadoViewModel::recordProductView,
                                    onToggleProductLike = mercadoViewModel::toggleLike,
                                    onToggleProductFire = mercadoViewModel::toggleFire,
                                    onReactProduct = mercadoViewModel::reactToProduct,
                                    onRenewProduct = mercadoViewModel::renewProduct,
                                    onObserveProductComments = mercadoViewModel::observeComments,
                                    onSyncProductComments = mercadoViewModel::syncCommentsForProduct,
                                    onAddProductComment = { prodId, name, loc, text, parentId, gProv, gMun, onResult ->
                                        mercadoViewModel.addComment(prodId, name, loc, text, parentId, gProv, gMun, onResult)
                                    },
                                    onOpenMarketChat = { product ->
                                        comunidadeViewModel.openMarketTextChat(product) { conv ->
                                            selectedConversationId = conv.id
                                            navigateTopLevel(AppRoutes.ROUTE_CONVERSAS)
                                        }
                                    },
                                    onConnectSeller = { prod, onDone ->
                                        comunidadeViewModel.connectWithPeer(
                                            peerName = prod.sellerName,
                                            peerPhone = prod.sellerContact,
                                            peerLocation = "${prod.originMunicipality}, ${prod.originProvince}",
                                            peerBadge = if (prod.sellerVerified) "Verificado" else "Mercado",
                                            onResult = onDone,
                                        )
                                    },
                                    onToggleSaveProduct = { prod ->
                                        comunidadeViewModel.toggleSaveItem(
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
                                    onRecordSocialView = comunidadeViewModel::recordSocialPostView,
                                    onToggleSocialLike = comunidadeViewModel::toggleSocialPostLike,
                                    onToggleSocialDislike = comunidadeViewModel::toggleSocialPostDislike,
                                    onReactSocial = comunidadeViewModel::reactToSocialPost,
                                    onObserveSocialComments = comunidadeViewModel::observeSocialComments,
                                    onAddSocialComment = comunidadeViewModel::addSocialComment,
                                    onOpenSocialChat = { post ->
                                        comunidadeViewModel.openCommunityTextChat(post) { conv ->
                                            selectedConversationId = conv.id
                                            navigateTopLevel(AppRoutes.ROUTE_CONVERSAS)
                                        }
                                    },
                                    onConnectSocialAuthor = { post, onDone ->
                                        comunidadeViewModel.connectWithPeer(
                                            peerName = post.authorName,
                                            peerLocation = post.authorLocation,
                                            peerBadge = post.authorBadge,
                                            targetDeviceId = if (!post.isSeed) post.authorId else "",
                                            isAgentFollow = post.isSeed,
                                            onResult = onDone,
                                        )
                                    },
                                    onUnfollowAgent = { post ->
                                        comunidadeViewModel.unfollowAgent(post.authorName)
                                    },
                                    onToggleSaveSocial = { post ->
                                        comunidadeViewModel.toggleSaveItem(
                                            targetId = post.id,
                                            targetType = if (post.feedType == FeedType.MUNDO) SavedTargetType.MUNDO else SavedTargetType.COMUNIDADE,
                                            title = post.title,
                                            subtitle = post.description.take(90),
                                            authorName = post.authorName,
                                        )
                                    },
                                    onReportSocial = { post ->
                                        pendingReportTarget = Triple(post.id, post.title, post.authorName)
                                    },
                                    onAcceptConnection = comunidadeViewModel::acceptConnectionByPeerName,
                                    onCancelConnectionRequest = comunidadeViewModel::cancelConnectionRequestByPeerName,
                                    onGoToPublish = {
                                        val dest = if (sellerProfile?.isPersonAccount() == true) {
                                            FeedType.COMUNIDADE
                                        } else {
                                            "MERCADO"
                                        }
                                        mercadoViewModel.onPublishDestinationChanged(dest)
                                        navigateTopLevel(AppRoutes.ROUTE_PUBLISH)
                                    },
                                    guestCommenter = guestCommenter,
                                    deviceProvince = detectedDeviceProvince,
                                    onDeviceProvinceResolved = comunidadeViewModel::setDetectedDeviceProvince,
                                    onRequestDeviceProvincePermission = requestDeviceProvincePermission,
                                    savedTargetIds = savedTargetIds,
                                    connectedPeerNames = connectedPeerNames,
                                    connectionStatusByPeer = connectionStatusByPeer,
                                )
                            }

                        composable(AppRoutes.ROUTE_VITRINE) {
                            VitrineScreen(
                                uiState = vitrineState,
                                repository = viewModel.repository,
                                isSearchBarOpen = isSearchBarOpen,
                                onCollapseSearchKeepText = viewModel::collapseSearchBarKeepText,
                                onClearSearch = {
                                    mercadoViewModel.clearSearch()
                                    viewModel.setSearchBarOpen(false)
                                },
                                onProvinceSelected = mercadoViewModel::onProvinceSelected,
                                onOpenTextChat = { product ->
                                    comunidadeViewModel.openMarketTextChat(product) { conv ->
                                        selectedConversationId = conv.id
                                        navigateTopLevel(AppRoutes.ROUTE_CONVERSAS)
                                    }
                                },
                                onProductClick = { productId ->
                                    navController.navigate("${AppRoutes.ROUTE_DETAIL}/$productId?openComments=false")
                                },
                                onToggleLike = mercadoViewModel::toggleLike,
                                onToggleFire = mercadoViewModel::toggleFire,
                                onRenewProduct = mercadoViewModel::renewProduct,
                                onAddComment = { prodId, name, loc, text, parentId, gProv, gMun, onResult ->
                                    mercadoViewModel.addComment(prodId, name, loc, text, parentId, gProv, gMun, onResult)
                                },
                                onObserveComments = mercadoViewModel::observeComments,
                                sellerProfile = sellerProfile,
                                guestCommenter = guestCommenter,
                                deviceProvince = detectedDeviceProvince,
                                onDeviceProvinceResolved = comunidadeViewModel::setDetectedDeviceProvince,
                                onRequestDeviceProvincePermission = requestDeviceProvincePermission,
                                onRefresh = {
                                    mercadoViewModel.refreshVitrine { count ->
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                "Vitrine atualizada ($count produto${if (count == 1) "" else "s"} ativos)",
                                            )
                                        }
                                    }
                                },
                                onSyncComments = mercadoViewModel::syncCommentsForProduct,
                                onRecordView = mercadoViewModel::recordProductView,
                                onGoToPublish = {
                                    mercadoViewModel.onPublishDestinationChanged("MERCADO")
                                    navigateTopLevel(AppRoutes.ROUTE_PUBLISH)
                                },
                                savedTargetIds = savedTargetIds,
                                connectedPeerNames = connectedPeerNames,
                                connectionStatusByPeer = connectionStatusByPeer,
                                onConnectSeller = { prod, onDone ->
                                    comunidadeViewModel.connectWithPeer(
                                        peerName = prod.sellerName,
                                        peerPhone = prod.sellerContact,
                                        peerLocation = "${prod.originMunicipality}, ${prod.originProvince}",
                                        peerBadge = if (prod.sellerVerified) "Verificado" else "Mercado",
                                        onResult = onDone,
                                    )
                                },
                                onAcceptConnection = comunidadeViewModel::acceptConnectionByPeerName,
                                onCancelConnectionRequest = comunidadeViewModel::cancelConnectionRequestByPeerName,
                                onToggleSaveProduct = { prod ->
                                    comunidadeViewModel.toggleSaveItem(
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
                                onRefresh = comunidadeViewModel::refreshFeeds,
                                onRecordPostView = comunidadeViewModel::recordSocialPostView,
                                onToggleLike = comunidadeViewModel::toggleSocialPostLike,
                                onToggleDislike = comunidadeViewModel::toggleSocialPostDislike,
                                onObserveComments = comunidadeViewModel::observeSocialComments,
                                onAddComment = comunidadeViewModel::addSocialComment,
                                onStartTextChat = { post ->
                                    comunidadeViewModel.openCommunityTextChat(post) { conv ->
                                        selectedConversationId = conv.id
                                        navigateTopLevel(AppRoutes.ROUTE_CONVERSAS)
                                    }
                                },
                                onGoToPublishComunidade = {
                                    mercadoViewModel.onPublishDestinationChanged(FeedType.COMUNIDADE)
                                    navigateTopLevel(AppRoutes.ROUTE_PUBLISH)
                                },
                                searchQuery = socialSearchQuery,
                                selectedProvince = communityProvince,
                                selectedMunicipality = communityMunicipality,
                                onSelectMunicipality = comunidadeViewModel::onCommunityMunicipalityChanged,
                                guestCommenter = guestCommenter,
                                deviceProvince = detectedDeviceProvince,
                                onDeviceProvinceResolved = comunidadeViewModel::setDetectedDeviceProvince,
                                onRequestDeviceProvincePermission = requestDeviceProvincePermission,
                                isLoading = isInitialFeedsLoading,
                                isRefreshing = isRefreshingFeeds,
                                savedTargetIds = savedTargetIds,
                                connectedPeerNames = connectedPeerNames,
                                connectionStatusByPeer = connectionStatusByPeer,
                                onToggleSavePost = { post ->
                                    comunidadeViewModel.toggleSaveItem(
                                        targetId = post.id,
                                        targetType = SavedTargetType.COMUNIDADE,
                                        title = post.title,
                                        subtitle = post.description.take(90),
                                        authorName = post.authorName,
                                    )
                                },
                                onConnectAuthor = { post, onDone ->
                                    comunidadeViewModel.connectWithPeer(
                                        peerName = post.authorName,
                                        peerLocation = post.authorLocation,
                                        peerBadge = post.authorBadge,
                                        targetDeviceId = if (!post.isSeed) post.authorId else "",
                                        isAgentFollow = post.isSeed,
                                        onResult = onDone,
                                    )
                                },
                                onAcceptConnection = comunidadeViewModel::acceptConnectionByPeerName,
                                onCancelConnectionRequest = comunidadeViewModel::cancelConnectionRequestByPeerName,
                                onUnfollowAgent = { post ->
                                    comunidadeViewModel.unfollowAgent(post.authorName)
                                },
                                onReportPost = { post ->
                                    pendingReportTarget = Triple(post.id, post.title, post.authorName)
                                },
                            )
                        }

                        composable(AppRoutes.ROUTE_PUBLISH) {
                            PublishScreen(
                                form = publishForm,
                                onTitleChanged = mercadoViewModel::onPublishTitleChanged,
                                onDescriptionChanged = mercadoViewModel::onPublishDescriptionChanged,
                                onPriceChanged = mercadoViewModel::onPublishPriceChanged,
                                onIsNegotiableChanged = mercadoViewModel::onIsNegotiableChanged,
                                onAlternativeContactChanged = mercadoViewModel::onAlternativeContactChanged,
                                onCategoryChanged = mercadoViewModel::onPublishCategoryChanged,
                                onIsFeaturedChanged = mercadoViewModel::onIsFeaturedChanged,
                                onSponsorDaysChanged = mercadoViewModel::onSponsorDaysChanged,
                                onUseDefaultSponsorLocationChanged = mercadoViewModel::onUseDefaultSponsorLocationChanged,
                                onSponsorTargetProvinceChanged = mercadoViewModel::onSponsorTargetProvinceChanged,
                                onSponsorTargetMunicipalityChanged = mercadoViewModel::onSponsorTargetMunicipalityChanged,
                                onMediaTypeChanged = mercadoViewModel::onMediaTypeChanged,
                                onPhotosPicked = mercadoViewModel::onPhotosPicked,
                                onVideoPicked = mercadoViewModel::onVideoPicked,
                                onAddCapturedPhoto = mercadoViewModel::addCapturedPhoto,
                                onSetCapturedVideo = mercadoViewModel::setCapturedVideo,
                                onCreateTempCameraImageUri = mercadoViewModel::createTempCameraImageUri,
                                onCreateTempCameraVideoUri = mercadoViewModel::createTempCameraVideoUri,
                                onRemoveMediaAt = mercadoViewModel::removeSelectedMediaAt,
                                onPublishDestinationChanged = mercadoViewModel::onPublishDestinationChanged,
                                onMarketPostModeChanged = mercadoViewModel::onMarketPostModeChanged,
                                onSocialCategoryChanged = mercadoViewModel::onSocialCategoryChanged,
                                onPublishSocialClick = {
                                    comunidadeViewModel.publishSocialPost(
                                        publishDestination = publishForm.publishDestination,
                                        socialCategory = publishForm.socialCategory,
                                        rawTitle = publishForm.title,
                                        rawDescription = publishForm.description,
                                        selectedUris = publishForm.selectedUris,
                                        onStateChange = mercadoViewModel::setPublishProgress,
                                        onSuccess = { created ->
                                            mercadoViewModel.resetAfterSocialPublish()
                                            navigateTopLevel(AppRoutes.ROUTE_HOME)
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Publicado em ${created.feedType}!")
                                            }
                                        },
                                    )
                                },
                                onPublishClick = {
                                    mercadoViewModel.publishProduct { created ->
                                        navigateTopLevel(AppRoutes.ROUTE_HOME)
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
                                onRefresh = comunidadeViewModel::refreshFeeds,
                                onRecordPostView = comunidadeViewModel::recordSocialPostView,
                                onToggleLike = comunidadeViewModel::toggleSocialPostLike,
                                onToggleDislike = comunidadeViewModel::toggleSocialPostDislike,
                                onObserveComments = comunidadeViewModel::observeSocialComments,
                                onAddComment = comunidadeViewModel::addSocialComment,
                                onStartTextChat = { post ->
                                    comunidadeViewModel.openCommunityTextChat(post) { conv ->
                                        selectedConversationId = conv.id
                                        navigateTopLevel(AppRoutes.ROUTE_CONVERSAS)
                                    }
                                },
                                onGoToPublishMundo = {
                                    mercadoViewModel.onPublishDestinationChanged(FeedType.MUNDO)
                                    navigateTopLevel(AppRoutes.ROUTE_PUBLISH)
                                },
                                searchQuery = socialSearchQuery,
                                selectedProvince = selectedProvince,
                                guestCommenter = guestCommenter,
                                deviceProvince = detectedDeviceProvince,
                                onDeviceProvinceResolved = comunidadeViewModel::setDetectedDeviceProvince,
                                onRequestDeviceProvincePermission = requestDeviceProvincePermission,
                                isLoading = isInitialFeedsLoading,
                                isRefreshing = isRefreshingFeeds,
                                savedTargetIds = savedTargetIds,
                                connectedPeerNames = connectedPeerNames,
                                connectionStatusByPeer = connectionStatusByPeer,
                                onToggleSavePost = { post ->
                                    comunidadeViewModel.toggleSaveItem(
                                        targetId = post.id,
                                        targetType = SavedTargetType.MUNDO,
                                        title = post.title,
                                        subtitle = post.description.take(90),
                                        authorName = post.authorName,
                                    )
                                },
                                onConnectAuthor = { post, onDone ->
                                    comunidadeViewModel.connectWithPeer(
                                        peerName = post.authorName,
                                        peerLocation = post.authorLocation,
                                        peerBadge = post.authorBadge,
                                        targetDeviceId = if (!post.isSeed) post.authorId else "",
                                        isAgentFollow = post.isSeed,
                                        onResult = onDone,
                                    )
                                },
                                onAcceptConnection = comunidadeViewModel::acceptConnectionByPeerName,
                                onCancelConnectionRequest = comunidadeViewModel::cancelConnectionRequestByPeerName,
                                onUnfollowAgent = { post ->
                                    comunidadeViewModel.unfollowAgent(post.authorName)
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
                                onObserveMessages = comunidadeViewModel::observeChatMessages,
                                onMarkRead = comunidadeViewModel::markConversationRead,
                                onToggleFavorite = comunidadeViewModel::toggleChatFavorite,
                                onSendMessage = comunidadeViewModel::sendChatTextMessage,
                                onEditMessage = comunidadeViewModel::editChatTextMessage,
                                onDeleteMessage = comunidadeViewModel::deleteChatTextMessage,
                                onDeleteConversation = { convId ->
                                    if (selectedConversationId == convId) {
                                        selectedConversationId = null
                                    }
                                    comunidadeViewModel.deleteChatConversation(convId)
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
                                onSubmitWalletTopUp = carteiraViewModel::submitWalletTopUp,
                                onFindRecipientByAccount = carteiraViewModel::findRecipientByAccount,
                                onTransferDt = carteiraViewModel::transferDtToAccount,
                                onPurchasePlanWithWallet = carteiraViewModel::purchasePlanWithWallet,
                                onSponsorProductWithWallet = carteiraViewModel::sponsorProductWithWallet,
                                onBoostItemWithWallet = carteiraViewModel::boostItemWithWallet,
                                onOpenVerifyAccount = { navController.navigate(AppRoutes.ROUTE_PLAN) },
                                onRenewProduct = mercadoViewModel::renewProduct,
                                onProductClick = { productId ->
                                    navController.navigate("${AppRoutes.ROUTE_DETAIL}/$productId?openComments=false")
                                },
                                onPublishDemandClick = { term ->
                                    mercadoViewModel.prefillPublishTitle(term)
                                    mercadoViewModel.onPublishDestinationChanged("MERCADO")
                                    navigateTopLevel(AppRoutes.ROUTE_PUBLISH)
                                },
                                onSyncReceipts = carteiraViewModel::syncSellerReceiptsNow,
                                onGetReferralStats = carteiraViewModel::getReferralStats,
                                requestedSection = requestedMenuSection,
                                onConsumedRequestedSection = { requestedMenuSection = null },
                                onNavigateBack = { navController.popBackStack() },
                                comunidadePosts = comunidadePosts,
                                mundoPosts = mundoPosts,
                                allMarketProducts = allProducts,
                                connections = connections,
                                savedPosts = savedPosts,
                                feedbackReports = feedbackReports,
                                themeMode = themeMode,
                                wellbeingDailyLimit = wellbeingDailyLimit,
                                wellbeingPauseMinutes = wellbeingPauseMinutes,
                                biometricTxRequired = biometricTxRequired,
                                onToggleBiometricTx = viewModel::setBiometricTxRequired,
                                onSelectThemeMode = viewModel::setThemeMode,
                                onSaveWellbeing = viewModel::updateWellbeingSettings,
                                onAddConnection = { name, phone, loc ->
                                    comunidadeViewModel.connectWithPeer(peerName = name, peerPhone = phone, peerLocation = loc)
                                },
                                onUpdateConnectionStatus = comunidadeViewModel::updateConnectionStatus,
                                onRemoveConnection = comunidadeViewModel::removeConnection,
                                onStartDirectChat = { conn ->
                                    comunidadeViewModel.openDirectTextChatWithConnection(conn) { conv ->
                                        selectedConversationId = conv.id
                                        navigateTopLevel(AppRoutes.ROUTE_CONVERSAS)
                                    }
                                },
                                onRemoveSavedPost = { item ->
                                    comunidadeViewModel.toggleSaveItem(
                                        targetId = item.targetId,
                                        targetType = item.targetType,
                                        title = item.title,
                                        subtitle = item.subtitle,
                                        authorName = item.authorName,
                                    )
                                },
                                onSubmitFeedbackOrReport = { kind, reason, details, onDone ->
                                    comunidadeViewModel.submitSuggestionOrReport(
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
                            val product by mercadoViewModel.observeProduct(productId)
                                .collectAsStateWithLifecycle(initialValue = null)

                            ProductDetailScreen(
                                product = product,
                                repository = viewModel.repository,
                                onBack = { navController.popBackStack() },
                                onToggleFeatured = mercadoViewModel::toggleFeaturedProduct,
                                onToggleLike = mercadoViewModel::toggleLike,
                                onToggleFire = mercadoViewModel::toggleFire,
                                onRenewProduct = mercadoViewModel::renewProduct,
                                onAddComment = { prodId, name, loc, text, parentId, gProv, gMun, onResult ->
                                    mercadoViewModel.addComment(prodId, name, loc, text, parentId, gProv, gMun, onResult)
                                },
                                onObserveComments = mercadoViewModel::observeComments,
                                sellerProfile = sellerProfile,
                                guestCommenter = guestCommenter,
                                deviceProvince = detectedDeviceProvince,
                                onDeviceProvinceResolved = comunidadeViewModel::setDetectedDeviceProvince,
                                onRequestDeviceProvincePermission = requestDeviceProvincePermission,
                                openCommentsInitially = openComments,
                                onSyncComments = mercadoViewModel::syncCommentsForProduct,
                                onRecordView = mercadoViewModel::recordProductView,
                                connectedPeerNames = connectedPeerNames,
                                connectionStatusByPeer = connectionStatusByPeer,
                                onConnectSeller = { prod, onDone ->
                                    comunidadeViewModel.connectWithPeer(
                                        peerName = prod.sellerName,
                                        peerPhone = prod.sellerContact,
                                        peerLocation = "${prod.originMunicipality}, ${prod.originProvince}",
                                        peerBadge = if (prod.sellerVerified) "Verificado" else "Mercado",
                                        onResult = onDone,
                                    )
                                },
                                onAcceptConnection = comunidadeViewModel::acceptConnectionByPeerName,
                                onCancelConnectionRequest = comunidadeViewModel::cancelConnectionRequestByPeerName,
                                onOpenTextChat = { targetProduct ->
                                    comunidadeViewModel.openMarketTextChat(targetProduct) { conv ->
                                        selectedConversationId = conv.id
                                        navigateTopLevel(AppRoutes.ROUTE_CONVERSAS)
                                    }
                                },
                                onDeleteProduct = { target ->
                                    mercadoViewModel.deleteProduct(target) {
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
                                onSubmitBi = carteiraViewModel::submitBiVerification,
                                onUpdateBasicAvatar = viewModel::updateBasicAvatar,
                                onUpdateSellerBio = viewModel::updateSellerBio,
                                onSubmitWalletTopUp = carteiraViewModel::submitWalletTopUp,
                                onTransferDt = carteiraViewModel::transferDtToAccount,
                                onFindRecipientByAccount = carteiraViewModel::findRecipientByAccount,
                                onGetReferralStats = carteiraViewModel::getReferralStats,
                                onLogoutSeller = { viewModel.logoutSeller() },
                                biometricTxRequired = biometricTxRequired,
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
                                    carteiraViewModel.approvePaymentReceipt(receipt, confirmedAmt)
                                },
                                onRejectReceipt = carteiraViewModel::rejectPaymentReceipt,
                                onApproveBi = viewModel::approveBiVerification,
                                onRejectBi = viewModel::rejectBiVerification,
                                onDeleteProduct = { target ->
                                    mercadoViewModel.deleteProduct(target)
                                },
                                onUpdatePaymentInfo = viewModel::updateAdminPaymentInfo,
                                onSaveAdminMember = viewModel::saveAdminMember,
                                onRemoveAdminMember = viewModel::removeAdminMember,
                                cloudCheckStatus = cloudCheckStatus,
                                onTestSupabase = viewModel::testSupabaseConnection,
                                isCloudConfigured = viewModel.isCloudConfigured,
                                seedAgents = seedAgents,
                                onUpdateSeedAgent = comunidadeViewModel::updateSeedAgentConfig,
                                onTriggerSeedAgentPost = comunidadeViewModel::triggerSeedAgentPost,
                            )
                        }
                        }
                        KonexaoFullscreenSearchOverlay(
                            visible = isSearchBarOpen,
                            searchQuery = searchDraft,
                            onSearchQueryChange = mercadoViewModel::onSearchDraftChanged,
                            onSubmitSearch = { mercadoViewModel.submitSearch(null) },
                            onClearSearch = { mercadoViewModel.clearSearch() },
                            selectedProvince = selectedProvince,
                            onProvinceSelected = mercadoViewModel::onProvinceSelected,
                            selectedMunicipality = selectedMunicipality,
                            onMunicipalitySelected = mercadoViewModel::onMunicipalitySelected,
                            recentSearches = recentSearches,
                            products = allProducts,
                            socialPosts = (comunidadePosts + mundoPosts).distinctBy { it.id },
                            repository = viewModel.repository,
                            onProductClick = { pid ->
                                navController.navigate("${AppRoutes.ROUTE_DETAIL}/$pid?openComments=false")
                            },
                            onSocialPostClick = { _ ->
                                viewModel.setSearchBarOpen(false)
                                navigateTopLevel(AppRoutes.ROUTE_HOME)
                            },
                            onClose = { viewModel.setSearchBarOpen(false) },
                        )
                    }
                }
            }
        }

        if (showAuthDialog) {
            SellerAuthDialog(
                onDismissRequest = { showAuthDialog = false },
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
                onLoginSeller = { profile ->
                    showAuthDialog = false
                    viewModel.loginSeller(profile)
                },
            )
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
                        mercadoViewModel.prefillPublishTitle(suggested)
                        navigateTopLevel(AppRoutes.ROUTE_PUBLISH)
                    } else if (!pid.isNullOrBlank()) {
                        when {
                            pid == "MENU:CONNECTIONS" -> {
                                requestedMenuSection = "CONNECTIONS"
                                navController.navigate(AppRoutes.ROUTE_MENU)
                            }
                            pid.startsWith("SOCIAL:") -> navigateTopLevel(AppRoutes.ROUTE_HOME)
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
                            comunidadeViewModel.submitSuggestionOrReport(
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

        SnackbarHost(
            hostState = topSnackbarHostState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("top_offline_snackbar"),
        ) { data ->
            Snackbar(
                containerColor = Color(0xFF1E293B),
                contentColor = Color.White,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.padding(bottom = 8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CloudOff,
                        contentDescription = null,
                        tint = Color(0xFFFBBF24),
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = data.visuals.message,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    )
                }
            }
            }
        }
    }
}
