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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material3.Snackbar
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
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
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import com.example.data.AngolaGeography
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
import com.example.util.DeviceLocationResolver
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
    mercadoViewModel: MercadoViewModel = viewModel(),
    comunidadeViewModel: ComunidadeViewModel = viewModel(),
    carteiraViewModel: CarteiraViewModel = viewModel(),
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val topSnackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val vitrineState by mercadoViewModel.vitrineState.collectAsStateWithLifecycle()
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
    var pendingReportTarget by remember { mutableStateOf<Triple<String, String, String>?>(null) } // targetId, title, author

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val currentRoute = currentDestination?.route
    LaunchedEffect(currentRoute, sellerProfile == null) {
        if (currentRoute == AppRoutes.ROUTE_COMUNIDADE && sellerProfile == null) {
            requestDeviceProvincePermission()
        }
    }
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
                            mercadoViewModel.onPublishDestinationChanged(dest)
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
                                        mercadoViewModel.onPublishDestinationChanged(publishDest)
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
                                    AppRoutes.ROUTE_COMUNIDADE, AppRoutes.ROUTE_MUNDO -> comunidadeViewModel.onSocialSearchChanged(q)
                                    AppRoutes.ROUTE_CONVERSAS -> comunidadeViewModel.onChatSearchChanged(q)
                                    else -> mercadoViewModel.onSearchDraftChanged(q)
                                }
                            },
                            onSubmitSearch = {
                                if (currentRoute == AppRoutes.ROUTE_VITRINE) {
                                    mercadoViewModel.submitSearch(null)
                                }
                            },
                            onClearSearch = {
                                when (currentRoute) {
                                    AppRoutes.ROUTE_COMUNIDADE, AppRoutes.ROUTE_MUNDO -> comunidadeViewModel.onSocialSearchChanged("")
                                    AppRoutes.ROUTE_CONVERSAS -> comunidadeViewModel.onChatSearchChanged("")
                                    else -> {
                                        mercadoViewModel.clearSearch()
                                        viewModel.setSearchBarOpen(false)
                                    }
                                }
                            },
                            selectedProvince = selectedProvince,
                            onProvinceSelected = mercadoViewModel::onProvinceSelected,
                            selectedMunicipality = selectedMunicipality,
                            onMunicipalitySelected = mercadoViewModel::onMunicipalitySelected,
                            communityProvince = communityProvince,
                            communityMunicipality = communityMunicipality,
                            onCommunityMunicipalitySelected = comunidadeViewModel::onCommunityMunicipalityChanged,
                            onSelectRoute = { route -> navigateTopLevel(route) },
                            unreadChatsCount = unreadChatsCount,
                            isLoggedIn = sellerProfile != null,
                        )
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
                                            val destRoute = if (created.feedType == FeedType.MUNDO) {
                                                AppRoutes.ROUTE_MUNDO
                                            } else {
                                                AppRoutes.ROUTE_COMUNIDADE
                                            }
                                            navigateTopLevel(destRoute)
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Publicado em ${created.feedType}!")
                                            }
                                        },
                                    )
                                },
                                onPublishClick = {
                                    mercadoViewModel.publishProduct { created ->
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
                                allMarketProducts = vitrineState.products,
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
                        mercadoViewModel.prefillPublishTitle(suggested)
                        navigateTopLevel(AppRoutes.ROUTE_PUBLISH)
                    } else if (!pid.isNullOrBlank()) {
                        when {
                            pid == "MENU:CONNECTIONS" -> {
                                requestedMenuSection = "CONNECTIONS"
                                navController.navigate(AppRoutes.ROUTE_MENU)
                            }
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
