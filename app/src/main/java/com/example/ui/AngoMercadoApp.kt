package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import android.Manifest
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.BuildConfig
import com.example.R
import com.example.data.AngolaGeography
import com.example.data.ConnectionStatus
import com.example.data.FeedType
import com.example.data.FeedbackKind
import com.example.data.ProductEntity
import com.example.data.SavedTargetType
import com.example.data.SocialFeedPostEntity
import com.example.data.SupabaseCloudClient
import com.example.i18n.AppI18n
import com.example.i18n.LanguagePickerDialog
import com.example.i18n.tr
import com.example.i18n.trFormat
import com.example.ui.components.AuthorProfileBottomSheet
import com.example.ui.components.AuthorProfileSheetData
import com.example.ui.components.BoostPublicationTarget
import com.example.ui.components.KonexaoBoostSponsorDialog
import com.example.ui.components.KonexaoDrawerContent
import com.example.ui.components.KonexaoEditProductDialog
import com.example.ui.components.KonexaoEditSocialPostDialog
import com.example.ui.components.KonexaoFullscreenSearchOverlay
import com.example.ui.components.KonexaoGlobeSpeedDial
import com.example.ui.components.KonexaoApplyingThemeOverlay
import com.example.ui.components.KonexaoThemePickerDialog
import com.example.ui.components.KonexaoTopBar
import com.example.ui.components.SearchPersonResult
import com.example.ui.components.SellerAuthDialog
import com.example.ui.components.inferAuthorAccountTier
import com.example.ui.components.isAuthorPresentOnline
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.ConversasScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MenuScreen
import com.example.ui.screens.MyPublicationsScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.PermissionsOnboardingScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.screens.PublishScreen
import com.example.ui.screens.SellerPlanScreen
import com.example.ui.screens.SocialPostDetailScreen
import com.example.util.DeviceLocationResolver
import com.example.util.PublishAttachmentCodec
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

sealed class NotificationRouteTarget {
    data object Connections : NotificationRouteTarget()
    data class Conversation(val conversationId: String) : NotificationRouteTarget()
    data class SocialPost(val postId: String, val openComments: Boolean) : NotificationRouteTarget()
    data class MarketProduct(val productId: String, val openComments: Boolean) : NotificationRouteTarget()
    data class SuggestedPublish(val title: String) : NotificationRouteTarget()
}

object NotificationNavigationHelper {
    fun resolve(
        targetProductId: String?,
        openComments: Boolean,
        suggestedTitle: String? = null,
        productId: String? = null,
        feedPostId: String? = null,
    ): NotificationRouteTarget? {
        if (!suggestedTitle.isNullOrBlank()) {
            return NotificationRouteTarget.SuggestedPublish(suggestedTitle)
        }
        val cleanFeedPostId = feedPostId?.trim()?.takeIf { it.isNotBlank() }
        if (cleanFeedPostId != null) {
            return NotificationRouteTarget.SocialPost(cleanFeedPostId, openComments)
        }
        val cleanProductId = productId?.trim()?.takeIf { it.isNotBlank() }
        if (cleanProductId != null) {
            return NotificationRouteTarget.MarketProduct(cleanProductId, openComments)
        }
        val pid = targetProductId?.trim()?.takeIf { it.isNotBlank() } ?: return null
        return when {
            pid == "MENU:CONNECTIONS" -> NotificationRouteTarget.Connections
            pid == "MENU:CONVERSAS" -> NotificationRouteTarget.Conversation("")
            pid.startsWith("CONVERSATION:") -> {
                val convId = pid.removePrefix("CONVERSATION:").trim()
                if (convId.isNotBlank()) NotificationRouteTarget.Conversation(convId) else null
            }
            pid.startsWith("SOCIAL:") -> {
                val postId = pid.substringAfterLast(":").trim()
                if (postId.isNotBlank()) NotificationRouteTarget.SocialPost(postId, openComments) else null
            }
            else -> NotificationRouteTarget.MarketProduct(pid, openComments)
        }
    }
}

object AppRoutes {
    const val ROUTE_HOME = "home"
    const val ROUTE_PUBLISH = "publish"
    const val ROUTE_CONVERSAS = "conversas"
    const val ROUTE_NOTIFICATIONS = "notifications"
    const val ROUTE_MY_POSTS = "my_posts"
    const val ROUTE_MENU = "menu"
    const val ROUTE_DETAIL = "detail"
    const val ROUTE_DETAIL_PATTERN = "detail/{productId}?openComments={openComments}"
    const val ROUTE_SOCIAL_DETAIL = "social_detail"
    const val ROUTE_SOCIAL_DETAIL_PATTERN = "social_detail/{postId}?openComments={openComments}"
    const val ROUTE_PLAN = "seller_plan"
    const val ROUTE_ADMIN = "admin"
}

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
    val splashContext = LocalContext.current

    var isAppInitializing by remember { mutableStateOf(true) }
    var startupNetworkWarning by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        runCatching {
            val quality = com.example.util.NetworkUtils.checkNetworkQuality(splashContext)
            startupNetworkWarning = when {
                viewModel.isOfflineMode ->
                    AppI18n.get("Modo Offline: ligação à nuvem não configurada neste dispositivo.")
                quality == com.example.util.NetworkQuality.OFFLINE ->
                    AppI18n.get("Sem ligação à internet. A carregar em modo offline.")
                quality == com.example.util.NetworkQuality.SLOW ->
                    AppI18n.get("Ligação à internet lenta. O carregamento pode demorar.")
                else -> null
            }
        }
        kotlinx.coroutines.delay(if (startupNetworkWarning != null) 1800L else 1200L)
        isAppInitializing = false
    }



    val vitrineState by mercadoViewModel.vitrineState.collectAsStateWithLifecycle()
    val safeAllProductsFlow = remember(viewModel) {
        viewModel.repository.allProducts.catch { emit(emptyList()) }
    }
    val allProducts by safeAllProductsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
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
    val adminAuditLogs by viewModel.adminAuditLogsState.collectAsStateWithLifecycle()
    val adminSearchDemands by viewModel.adminSearchDemandsState.collectAsStateWithLifecycle()
    val topSearchDemands by mercadoViewModel.topSearchDemandsState.collectAsStateWithLifecycle()
    val walletTransactions by carteiraViewModel.walletTransactionsState.collectAsStateWithLifecycle()
    val isAdminAuthenticated by viewModel.isAdminAuthenticated.collectAsStateWithLifecycle()
    val currentAdminMember by viewModel.currentAdminMember.collectAsStateWithLifecycle()
    val cloudCheckStatus by viewModel.cloudCheckStatus.collectAsStateWithLifecycle()
    val superAdminDeviceStats by viewModel.superAdminDeviceStats.collectAsStateWithLifecycle()
    val isLoadingDeviceStats by viewModel.isLoadingDeviceStats.collectAsStateWithLifecycle()
    val deviceStatsError by viewModel.deviceStatsError.collectAsStateWithLifecycle()
    val adminMacroStats by viewModel.adminMacroStats.collectAsStateWithLifecycle()
    val selectedMacroStatsPeriod by viewModel.selectedMacroStatsPeriod.collectAsStateWithLifecycle()
    val isLoadingMacroStats by viewModel.isLoadingMacroStats.collectAsStateWithLifecycle()
    val macroStatsError by viewModel.macroStatsError.collectAsStateWithLifecycle()
    val deviceAnalyticsStats by viewModel.deviceAnalyticsStats.collectAsStateWithLifecycle()
    val isLoadingDeviceAnalytics by viewModel.isLoadingDeviceAnalytics.collectAsStateWithLifecycle()
    val deviceAnalyticsError by viewModel.deviceAnalyticsError.collectAsStateWithLifecycle()
    val pendingVerifications by viewModel.pendingVerifications.collectAsStateWithLifecycle()
    val isLoadingPendingVerifications by viewModel.isLoadingPendingVerifications.collectAsStateWithLifecycle()
    val pendingVerificationsError by viewModel.pendingVerificationsError.collectAsStateWithLifecycle()
    val appSettings by viewModel.appSettingsState.collectAsStateWithLifecycle()
    val isUpdatingForceUpdate by viewModel.isUpdatingForceUpdate.collectAsStateWithLifecycle()
    val inAppUpdateState by viewModel.inAppUpdateState.collectAsStateWithLifecycle()
    var showOptionalInAppUpdateDialog by remember { mutableStateOf(false) }
    val forceUpdateClickedForUpdatedAt by viewModel.forceUpdateClickedForUpdatedAt.collectAsStateWithLifecycle()
    val forceUpdateDismissedForUpdatedAt by viewModel.forceUpdateDismissedForUpdatedAt.collectAsStateWithLifecycle()
    val forceUpdateDismissedVersionCode by viewModel.forceUpdateDismissedVersionCode.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshAppVersionCheck()
                viewModel.refreshAppSettings()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val comunidadePosts by comunidadeViewModel.comunidadePostsState.collectAsStateWithLifecycle()
    val mundoPosts by comunidadeViewModel.mundoPostsState.collectAsStateWithLifecycle()
    val conversations by comunidadeViewModel.conversationsState.collectAsStateWithLifecycle()
    val seedAgents by comunidadeViewModel.seedAgentsState.collectAsStateWithLifecycle()
    val aiModelTestResults by comunidadeViewModel.aiModelTestResults.collectAsStateWithLifecycle()
    val isTestingAiModels by comunidadeViewModel.isTestingAiModels.collectAsStateWithLifecycle()
    val connections by comunidadeViewModel.connectionsState.collectAsStateWithLifecycle()
    val savedPosts by comunidadeViewModel.savedPostsState.collectAsStateWithLifecycle()
    val feedbackReports by comunidadeViewModel.feedbackReportsState.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeModeState.collectAsStateWithLifecycle()
    val appColorTheme by viewModel.appColorThemeState.collectAsStateWithLifecycle()
    val currentLanguage by viewModel.appLanguageState.collectAsStateWithLifecycle()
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
    val isInitialFeedsCloudSyncing by comunidadeViewModel.isInitialFeedsCloudSyncingState.collectAsStateWithLifecycle()
    val isInitialVitrineCloudSyncing by mercadoViewModel.isInitialVitrineCloudSyncingState.collectAsStateWithLifecycle()
    val isRefreshingFeeds by comunidadeViewModel.isRefreshingFeedsState.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnlineState.collectAsStateWithLifecycle()
    val onlineAuthorKeys by viewModel.onlineAuthorKeysState.collectAsStateWithLifecycle()
    val isBluetoothP2pActive by viewModel.isBluetoothP2pActiveState.collectAsStateWithLifecycle()
    val onboardingCompleted by viewModel.onboardingCompletedState.collectAsStateWithLifecycle()
    val latestAppVersion by viewModel.latestAppVersion.collectAsStateWithLifecycle()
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
        runCatching {
            if (DeviceLocationResolver.hasLocationPermission(appContext)) {
                val resolved = DeviceLocationResolver.resolveAngolaProvince(appContext)
                if (resolved != null) {
                    comunidadeViewModel.setDetectedDeviceProvince(resolved)
                }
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
        val rank = mapOf(
            ConnectionStatus.BLOCKED to 4,
            ConnectionStatus.ACCEPTED to 3,
            ConnectionStatus.PENDING_INCOMING to 2,
            ConnectionStatus.PENDING_OUTGOING to 1,
        )
        buildMap {
            connections.forEach { conn ->
                val key = conn.peerName.trim().lowercase()
                if (key.isNotBlank()) {
                    val cur = get(key)
                    if (cur == null || (rank[conn.status] ?: 0) > (rank[cur] ?: 0)) {
                        put(key, conn.status)
                    }
                }
            }
        }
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
    var isGlobeMenuExpanded by remember { mutableStateOf(false) }
    var showAuthDialog by remember { mutableStateOf(false) }
    var pendingReportTarget by remember { mutableStateOf<Triple<String, String, String>?>(null) } // targetId, title, author
    var pendingEditProduct by remember { mutableStateOf<ProductEntity?>(null) }
    var pendingEditSocialPost by remember { mutableStateOf<SocialFeedPostEntity?>(null) }
    var pendingBoostTarget by remember { mutableStateOf<BoostPublicationTarget?>(null) }
    var activeSearchPerson by remember { mutableStateOf<SearchPersonResult?>(null) }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val currentRoute = currentDestination?.route
    LaunchedEffect(currentRoute, sellerProfile == null, onboardingCompleted) {
        if (onboardingCompleted == true &&
            currentRoute == AppRoutes.ROUTE_HOME &&
            sellerProfile == null
        ) {
            requestDeviceProvincePermission()
        }
    }
    var homeFilterResetNonce by remember { mutableIntStateOf(0) }

    fun resetAllSearchAndFilters() {
        mercadoViewModel.clearAllFiltersAndSearch()
        viewModel.setSearchBarOpen(false)
        homeFilterResetNonce += 1
    }

    var previousRoute by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(currentRoute) {
        val wasDetailRoute = previousRoute == AppRoutes.ROUTE_DETAIL_PATTERN ||
            previousRoute == AppRoutes.ROUTE_SOCIAL_DETAIL_PATTERN
        previousRoute = currentRoute
        isGlobeMenuExpanded = false
        if (currentRoute == AppRoutes.ROUTE_HOME) {
            lastFeedContext = "MERCADO"
        }
        if (wasDetailRoute && currentRoute == AppRoutes.ROUTE_HOME) {
            resetAllSearchAndFilters()
        }
    }
    val isDetailRoute = currentRoute == AppRoutes.ROUTE_DETAIL_PATTERN ||
        currentRoute == AppRoutes.ROUTE_SOCIAL_DETAIL_PATTERN
    val isActiveChatThread = currentRoute == AppRoutes.ROUTE_CONVERSAS && selectedConversationId != null
    val showTopKonexaoChrome = currentRoute == AppRoutes.ROUTE_HOME
    val hideNavChrome = currentRoute in setOf(
        AppRoutes.ROUTE_DETAIL_PATTERN,
        AppRoutes.ROUTE_SOCIAL_DETAIL_PATTERN,
        AppRoutes.ROUTE_PLAN,
        AppRoutes.ROUTE_ADMIN,
        AppRoutes.ROUTE_MENU,
        AppRoutes.ROUTE_NOTIFICATIONS,
        AppRoutes.ROUTE_MY_POSTS,
    ) || isActiveChatThread
    val isOnboardingActive = onboardingCompleted != true
    var showThemePickerDialog by remember { mutableStateOf(false) }
    var showLanguagePickerDialog by remember { mutableStateOf(false) }
    var applyingThemeId by remember { mutableStateOf<String?>(null) }
    val isModalPopupOpen = showAuthDialog || isSearchBarOpen || pendingReportTarget != null ||
        pendingEditProduct != null || pendingEditSocialPost != null || pendingBoostTarget != null ||
        showThemePickerDialog || showLanguagePickerDialog || applyingThemeId != null
    val showGlobeFab = !isAppInitializing &&
        !isOnboardingActive &&
        !isModalPopupOpen &&
        currentRoute != AppRoutes.ROUTE_CONVERSAS

    LaunchedEffect(viewModel) {
        viewModel.reactionFeedback.collect { message ->
            if (message.contains("Sem internet", ignoreCase = true) ||
                message.contains("No internet", ignoreCase = true) ||
                message.contains("Sans internet", ignoreCase = true) ||
                message.contains("offline", ignoreCase = true)
            ) {
                topSnackbarHostState.showSnackbar(message)
            } else {
                snackbarHostState.showSnackbar(message)
            }
        }
    }

    LaunchedEffect(Unit) {
        SupabaseCloudClient.sslErrorEvents.collect { sslMessage ->
            topSnackbarHostState.showSnackbar(sslMessage)
        }
    }

    fun navigateTopLevel(route: String) {
        if (route != AppRoutes.ROUTE_CONVERSAS) {
            selectedConversationId = null
        }
        if (route == AppRoutes.ROUTE_HOME) {
            val popped = navController.popBackStack(AppRoutes.ROUTE_HOME, inclusive = false)
            if (popped) return
        }
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun goHomeFast() {
        selectedConversationId = null
        val popped = navController.popBackStack(AppRoutes.ROUTE_HOME, inclusive = false)
        if (!popped) {
            navigateTopLevel(AppRoutes.ROUTE_HOME)
        }
    }

    fun navigateFromNotification(
        targetProductId: String?,
        openComments: Boolean,
        suggestedTitle: String? = null,
        productId: String? = null,
        feedPostId: String? = null,
    ) {
        when (
            val resolved = NotificationNavigationHelper.resolve(
                targetProductId = targetProductId,
                openComments = openComments,
                suggestedTitle = suggestedTitle,
                productId = productId,
                feedPostId = feedPostId,
            )
        ) {
            is NotificationRouteTarget.SuggestedPublish -> {
                mercadoViewModel.prefillPublishTitle(resolved.title)
                navigateTopLevel(AppRoutes.ROUTE_PUBLISH)
            }
            is NotificationRouteTarget.Connections -> {
                requestedMenuSection = "CONNECTIONS"
                navController.navigate(AppRoutes.ROUTE_MENU)
            }
            is NotificationRouteTarget.Conversation -> {
                selectedConversationId = resolved.conversationId.ifBlank { null }
                navigateTopLevel(AppRoutes.ROUTE_CONVERSAS)
            }
            is NotificationRouteTarget.SocialPost -> {
                navController.navigate("${AppRoutes.ROUTE_SOCIAL_DETAIL}/${resolved.postId}?openComments=${resolved.openComments}")
            }
            is NotificationRouteTarget.MarketProduct -> {
                navController.navigate("${AppRoutes.ROUTE_DETAIL}/${resolved.productId}?openComments=${resolved.openComments}")
            }
            null -> Unit
        }
    }

    val pendingDeepLink by viewModel.pendingDeepLinkTarget.collectAsStateWithLifecycle()
    LaunchedEffect(pendingDeepLink, isAppInitializing) {
        val target = pendingDeepLink
        if (!isAppInitializing && target != null) {
            viewModel.consumePendingDeepLink()
            navigateFromNotification(target.first, target.second)
        }
    }

    LaunchedEffect(selectedConversationId, currentRoute) {
        val activeId = if (currentRoute == AppRoutes.ROUTE_CONVERSAS) selectedConversationId else null
        comunidadeViewModel.setActiveChatConversationId(activeId)
    }

    val isLoggedIn = sellerProfile != null
    LaunchedEffect(isLoggedIn) {
        if (!isLoggedIn && selectedConversationId != null) {
            selectedConversationId = null
        }
    }
    var homeBottomBarVisibleFraction by remember { mutableFloatStateOf(1f) }

    LaunchedEffect(currentRoute, isSearchBarOpen) {
        if (currentRoute == AppRoutes.ROUTE_HOME) {
            homeBottomBarVisibleFraction = 1f
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = !hideNavChrome && !isOnboardingActive && !isSearchBarOpen && isLoggedIn,
        drawerContent = {
            KonexaoDrawerContent(
                sellerProfile = sellerProfile,
                repository = viewModel.repository,
                onSelectMenuSection = { section ->
                    requestedMenuSection = section
                    navController.navigate(AppRoutes.ROUTE_MENU)
                },
                onOpenMyPosts = { navController.navigate(AppRoutes.ROUTE_MY_POSTS) },
                onOpenAdmin = { navController.navigate(AppRoutes.ROUTE_ADMIN) },
                onOpenAuth = { showAuthDialog = true },
                onLogout = { viewModel.logoutSeller() },
                onCloseDrawer = { scope.launch { drawerState.close() } },
            )
        },
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                topBar = {
                    if (showTopKonexaoChrome) {
                        val hasActiveFilter = vitrineState.searchQuery.isNotBlank() ||
                            searchDraft.isNotBlank() ||
                            selectedProvince != "Todas" ||
                            selectedMunicipality != "Todos"
                        KonexaoTopBar(
                            sellerProfile = sellerProfile,
                            repository = viewModel.repository,
                            isSearchOpen = isSearchBarOpen,
                            hasActiveFilter = hasActiveFilter,
                            unreadChatsCount = unreadChatsCount,
                            unreadNotificationsCount = unreadNotificationsCount,
                            isOnline = isOnline,
                            isBluetoothP2pActive = isBluetoothP2pActive,
                            currentLanguage = currentLanguage,
                            scrollBehavior = null,
                            onAdminEasterEggTriggered = { navController.navigate(AppRoutes.ROUTE_ADMIN) },
                            onProfileClick = {
                                requestedMenuSection = "PROFILE"
                                navController.navigate(AppRoutes.ROUTE_MENU)
                            },
                            onLoginClick = { showAuthDialog = true },
                            onLanguageClick = { showLanguagePickerDialog = true },
                            onConversasClick = { navigateTopLevel(AppRoutes.ROUTE_CONVERSAS) },
                            onNotificationsClick = { navController.navigate(AppRoutes.ROUTE_NOTIFICATIONS) },
                            onToggleSearchOpen = { viewModel.setSearchBarOpen(!isSearchBarOpen) },
                        )
                    }
                },
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                        NavHost(
                            navController = navController,
                            startDestination = AppRoutes.ROUTE_HOME,
                            enterTransition = { fadeIn(animationSpec = tween(110)) },
                            exitTransition = { fadeOut(animationSpec = tween(90)) },
                            popEnterTransition = { fadeIn(animationSpec = tween(110)) },
                            popExitTransition = { fadeOut(animationSpec = tween(90)) },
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
                                    hasActiveSearchDraft = searchDraft.isNotBlank(),
                                    filterResetNonce = homeFilterResetNonce,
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
                                    onClearAllFilters = { resetAllSearchAndFilters() },
                                    isInitialLoading = isInitialFeedsLoading || vitrineState.isInitialLoading,
                                    isInitialCloudSyncing = isInitialFeedsCloudSyncing || isInitialVitrineCloudSyncing,
                                    isRefreshing = isRefreshingFeeds || vitrineState.isRefreshing,
                                    onRefresh = {
                                        resetAllSearchAndFilters()
                                        viewModel.refreshAppVersionCheck()
                                        viewModel.refreshAppSettings()
                                        comunidadeViewModel.refreshFeeds()
                                        mercadoViewModel.refreshVitrine { count ->
                                            scope.launch {
                                                val msg = if (count == 1) {
                                                    AppI18n.format("Feed atualizado (%d anúncio ativo)", count)
                                                } else {
                                                    AppI18n.format("Feed atualizado (%d anúncios ativos)", count)
                                                }
                                                snackbarHostState.showSnackbar(msg)
                                            }
                                        }
                                    },
                                    onProductClick = { productId ->
                                        navController.navigate("${AppRoutes.ROUTE_DETAIL}/$productId?openComments=false")
                                    },
                                    onSocialPostClick = { post ->
                                        navController.navigate("${AppRoutes.ROUTE_SOCIAL_DETAIL}/${post.id}?openComments=false")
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
                                        comunidadeViewModel.openMarketTextChat(
                                            product = product,
                                            onAuthRequired = { showAuthDialog = true },
                                        ) { conv ->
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
                                    onEditProduct = { prod -> pendingEditProduct = prod },
                                    onDeleteProduct = { prod ->
                                        mercadoViewModel.deleteProduct(prod) {
                                            scope.launch {
                                                snackbarHostState.showSnackbar(AppI18n.get("Publicação eliminada."))
                                            }
                                        }
                                    },
                                    onSponsorProduct = { prod ->
                                        pendingBoostTarget = BoostPublicationTarget(
                                            id = prod.id,
                                            title = prod.title,
                                            isProduct = true,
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
                                        comunidadeViewModel.openCommunityTextChat(
                                            post = post,
                                            onAuthRequired = { showAuthDialog = true },
                                        ) { conv ->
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
                                            subtitle = PublishAttachmentCodec.friendlyPreviewText(post.description).take(90),
                                            authorName = post.authorName,
                                        )
                                    },
                                    onEditSocial = { post -> pendingEditSocialPost = post },
                                    onDeleteSocial = { post ->
                                        comunidadeViewModel.deleteSocialPost(post) {
                                            scope.launch {
                                                snackbarHostState.showSnackbar(AppI18n.get("Publicação eliminada."))
                                            }
                                        }
                                    },
                                    onSponsorSocial = { post ->
                                        pendingBoostTarget = BoostPublicationTarget(
                                            id = post.id,
                                            title = post.title,
                                            isProduct = false,
                                        )
                                    },
                                    onReportSocial = { post ->
                                        pendingReportTarget = Triple(post.id, post.title, post.authorName)
                                    },
                                    onAcceptConnection = comunidadeViewModel::acceptConnectionByPeerName,
                                    onCancelConnectionRequest = comunidadeViewModel::cancelConnectionRequestByPeerName,
                                    onDisconnectAuthor = comunidadeViewModel::disconnectByPeerName,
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
                                    onlineAuthorKeys = onlineAuthorKeys,
                                    isOnline = isOnline,
                                    isBluetoothP2pActive = isBluetoothP2pActive,
                                    latestAppVersion = latestAppVersion,
                                    appSettings = appSettings,
                                    forceUpdateDismissed = (
                                        forceUpdateDismissedForUpdatedAt == (if (appSettings.updatedAt > 0L) appSettings.updatedAt else -1L) &&
                                            forceUpdateDismissedVersionCode == BuildConfig.VERSION_CODE
                                        ),
                                    onUpdateClick = {
                                        val canUseInApp = appSettings.inAppUpdateEnabled &&
                                            com.example.util.InAppApkUpdater.isTrustedApkUrl(latestAppVersion?.apkUrl)
                                        if (canUseInApp) {
                                            showOptionalInAppUpdateDialog = true
                                        } else {
                                            val fallback = appSettings.downloadUrl
                                                .takeIf { it.startsWith("https://", ignoreCase = true) }
                                                ?: latestAppVersion?.downloadUrl
                                                ?: "https://bit.ly/KonexaoOficial"
                                            com.example.util.InAppApkUpdater.openFallbackBrowser(appContext, fallback)
                                        }
                                    },
                                    onEnsureTopBarVisible = {},
                                    onBottomBarVisibilityFractionChanged = { frac ->
                                        homeBottomBarVisibleFraction = frac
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
                                onAddFilebinAttachment = mercadoViewModel::onAddPublishFilebinAttachment,
                                onRemoveFilebinAttachment = mercadoViewModel::onRemovePublishFilebinAttachment,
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
                                        filebinAttachments = publishForm.filebinAttachments,
                                        onStateChange = mercadoViewModel::setPublishProgress,
                                        onSuccess = { created ->
                                            mercadoViewModel.resetAfterSocialPublish()
                                            navigateTopLevel(AppRoutes.ROUTE_HOME)
                                            scope.launch {
                                                val destName = AppI18n.get(created.feedType)
                                                snackbarHostState.showSnackbar(AppI18n.format("Publicado em %s!", destName))
                                            }
                                        },
                                    )
                                },
                                onPublishClick = {
                                    mercadoViewModel.publishProduct { created ->
                                        navigateTopLevel(AppRoutes.ROUTE_HOME)
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                AppI18n.format("\"%s\" publicado na Konexão!", created.title),
                                            )
                                        }
                                    }
                                },
                                sellerProfile = sellerProfile,
                                todayPublishCount = todayPublishCount,
                                onOpenSellerPlan = { navController.navigate(AppRoutes.ROUTE_PLAN) },
                                onOpenWalletTopUp = {
                                    val canTopUp = sellerProfile?.isStoreAccount() == true &&
                                        sellerProfile?.isVerifiedSeller() == true
                                    requestedMenuSection = if (canTopUp) "WALLET_TOPUP" else "WALLET"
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
                                        onDone(res)
                                    }
                                },
                                onVerifySellerRecovery = viewModel::verifySellerRecovery,
                                onSetSellerPin = viewModel::setSellerPin,
                                onLoginSeller = viewModel::loginSeller,
                                onCompleteAccountRecovery = viewModel::completeAccountRecovery,
                                onCheckRecoveryCode = viewModel::checkRecoveryCode,
                                onBack = { navController.popBackStack() },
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
                                onSendMessagesBatch = comunidadeViewModel::sendChatMessagesBatch,
                                onEditMessage = comunidadeViewModel::editChatTextMessage,
                                onDeleteMessage = comunidadeViewModel::deleteChatTextMessage,
                                onDeleteConversation = { convId ->
                                    if (selectedConversationId == convId) {
                                        selectedConversationId = null
                                    }
                                    comunidadeViewModel.deleteChatConversation(convId)
                                },
                                onRetryMessage = comunidadeViewModel::retryChatMessage,
                                isOnline = isOnline,
                                connections = connections,
                                onStartDirectChat = { conn ->
                                    comunidadeViewModel.openDirectTextChatWithConnection(
                                        conn = conn,
                                        onAuthRequired = { showAuthDialog = true },
                                    ) { conv ->
                                        selectedConversationId = conv.id
                                    }
                                },
                                onResolveMediaFile = viewModel.repository::resolveMediaFile,
                                onBack = { navController.popBackStack() },
                                searchQuery = chatSearchQuery,
                            )
                        }

                        composable(AppRoutes.ROUTE_NOTIFICATIONS) {
                            NotificationsScreen(
                                notifications = notifications,
                                onMarkRead = viewModel::markNotificationRead,
                                onMarkAllRead = viewModel::markAllNotificationsRead,
                                onClearRead = viewModel::clearReadNotifications,
                                onDeleteNotification = viewModel::deleteNotification,
                                onClearAll = viewModel::clearAllNotifications,
                                onNotificationClick = { notif ->
                                    navigateFromNotification(
                                        targetProductId = notif.targetProductId,
                                        openComments = notif.openComments,
                                        suggestedTitle = notif.suggestedTitle,
                                        productId = notif.productId,
                                        feedPostId = notif.feedPostId,
                                    )
                                },
                                onBack = { navController.popBackStack() },
                            )
                        }

                        composable(AppRoutes.ROUTE_MY_POSTS) {
                            MyPublicationsScreen(
                                sellerProfile = sellerProfile,
                                allProducts = allProducts,
                                comunidadePosts = comunidadePosts,
                                mundoPosts = mundoPosts,
                                repository = viewModel.repository,
                                onBack = { navController.popBackStack() },
                                onOpenLogin = { showAuthDialog = true },
                                onProductClick = { productId ->
                                    navController.navigate("${AppRoutes.ROUTE_DETAIL}/$productId?openComments=false")
                                },
                                onSocialPostClick = { post ->
                                    navController.navigate("${AppRoutes.ROUTE_SOCIAL_DETAIL}/${post.id}?openComments=false")
                                },
                                onEditProduct = { prod -> pendingEditProduct = prod },
                                onDeleteProduct = { prod ->
                                    mercadoViewModel.deleteProduct(prod) {
                                        scope.launch {
                                            snackbarHostState.showSnackbar(AppI18n.get("Publicação eliminada."))
                                        }
                                    }
                                },
                                onSponsorProduct = { prod ->
                                    pendingBoostTarget = BoostPublicationTarget(
                                        id = prod.id,
                                        title = prod.title,
                                        isProduct = true,
                                    )
                                },
                                onRenewProduct = { prod ->
                                    mercadoViewModel.renewProduct(prod)
                                    scope.launch {
                                        snackbarHostState.showSnackbar(AppI18n.get("Anúncio republicado por mais 48h!"))
                                    }
                                },
                                onEditSocial = { post -> pendingEditSocialPost = post },
                                onDeleteSocial = { post ->
                                    comunidadeViewModel.deleteSocialPost(post) {
                                        scope.launch {
                                            snackbarHostState.showSnackbar(AppI18n.get("Publicação eliminada."))
                                        }
                                    }
                                },
                                onSponsorSocial = { post ->
                                    pendingBoostTarget = BoostPublicationTarget(
                                        id = post.id,
                                        title = post.title,
                                        isProduct = false,
                                    )
                                },
                                onRenewSocial = { post ->
                                    comunidadeViewModel.renewSocialPost(post) {
                                        scope.launch {
                                            snackbarHostState.showSnackbar(AppI18n.get("Publicação republicada por mais 48h!"))
                                        }
                                    }
                                },
                            )
                        }

                        composable(AppRoutes.ROUTE_MENU) {
                            val myProducts = remember(allProducts, sellerProfile) {
                                val prof = sellerProfile
                                if (prof == null) {
                                    emptyList()
                                } else {
                                    allProducts.filter { item ->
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
                                        onDone(res)
                                    }
                                },
                                onVerifySellerRecovery = viewModel::verifySellerRecovery,
                                onSetSellerPin = viewModel::setSellerPin,
                                onCompleteAccountRecovery = viewModel::completeAccountRecovery,
                                onCheckRecoveryCode = viewModel::checkRecoveryCode,
                                onLoginSeller = { profile -> viewModel.loginSeller(profile) },
                                onLogoutSeller = { viewModel.logoutSeller() },
                                onUpdateSensitiveProfile = viewModel::updateSensitiveProfile,
                                onSubmitWalletTopUp = carteiraViewModel::submitWalletTopUp,
                                onFindRecipientByAccount = carteiraViewModel::findRecipientByAccount,
                                onTransferDt = carteiraViewModel::transferDtToAccount,
                                onPurchasePlanWithWallet = carteiraViewModel::purchasePlanWithWallet,
                                onSponsorProductWithWallet = carteiraViewModel::sponsorProductWithWallet,
                                onBoostItemWithWallet = carteiraViewModel::boostItemWithWallet,
                                onOpenVerifyAccount = {
                                    requestedMenuSection = "PROFILE"
                                    navController.navigate(AppRoutes.ROUTE_MENU)
                                },
                                onRenewProduct = mercadoViewModel::renewProduct,
                                onRenewSocialPost = { post -> comunidadeViewModel.renewSocialPost(post) },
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
                                appColorTheme = appColorTheme,
                                currentLanguage = currentLanguage,
                                wellbeingDailyLimit = wellbeingDailyLimit,
                                wellbeingPauseMinutes = wellbeingPauseMinutes,
                                biometricTxRequired = biometricTxRequired,
                                onToggleBiometricTx = viewModel::setBiometricTxRequired,
                                onSelectThemeMode = viewModel::setThemeMode,
                                onOpenThemePicker = { showThemePickerDialog = true },
                                onOpenLanguage = { showLanguagePickerDialog = true },
                                onSaveWellbeing = viewModel::updateWellbeingSettings,
                                onAddConnection = { name, phone, loc ->
                                    comunidadeViewModel.connectWithPeer(peerName = name, peerPhone = phone, peerLocation = loc)
                                },
                                onUpdateConnectionStatus = comunidadeViewModel::updateConnectionStatus,
                                onRemoveConnection = comunidadeViewModel::removeConnection,
                                onStartDirectChat = { conn ->
                                    comunidadeViewModel.openDirectTextChatWithConnection(
                                        conn = conn,
                                        onAuthRequired = { showAuthDialog = true },
                                    ) { conv ->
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
                                onUpdateSellerBio = { bio, onDone ->
                                    viewModel.updateSellerBio(bio = bio, onResult = onDone)
                                },
                                onUpdateSellerMaritalStatus = viewModel::updateSellerMaritalStatus,
                                onSubmitBi = carteiraViewModel::submitBiVerification,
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
                            var isLoadingProduct by remember(productId) { mutableStateOf(true) }
                            LaunchedEffect(productId) {
                                isLoadingProduct = true
                                try {
                                    mercadoViewModel.ensureProductLoaded(productId)
                                } finally {
                                    isLoadingProduct = false
                                }
                            }

                            ProductDetailScreen(
                                product = product,
                                isLoading = isLoadingProduct,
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
                                onlineAuthorKeys = onlineAuthorKeys,
                                isOnline = isOnline,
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
                                onDisconnectAuthor = comunidadeViewModel::disconnectByPeerName,
                                onOpenTextChat = { targetProduct ->
                                    comunidadeViewModel.openMarketTextChat(
                                        product = targetProduct,
                                        onAuthRequired = { showAuthDialog = true },
                                    ) { conv ->
                                        selectedConversationId = conv.id
                                        navigateTopLevel(AppRoutes.ROUTE_CONVERSAS)
                                    }
                                },
                                onDeleteProduct = { target ->
                                    mercadoViewModel.deleteProduct(target) {
                                        navController.popBackStack()
                                        scope.launch {
                                            snackbarHostState.showSnackbar(AppI18n.get("Produto apagado do telefone."))
                                        }
                                    }
                                },
                            )
                        }

                        composable(
                            route = AppRoutes.ROUTE_SOCIAL_DETAIL_PATTERN,
                            arguments = listOf(
                                navArgument("postId") { type = NavType.StringType },
                                navArgument("openComments") {
                                    type = NavType.BoolType
                                    defaultValue = false
                                },
                            ),
                        ) { backStackEntry ->
                            val postId = backStackEntry.arguments?.getString("postId") ?: ""
                            val openComments = backStackEntry.arguments?.getBoolean("openComments") ?: false
                            val post by comunidadeViewModel.observeSocialPost(postId)
                                .collectAsStateWithLifecycle(initialValue = null)
                            var isLoadingPost by remember(postId) { mutableStateOf(true) }
                            LaunchedEffect(postId) {
                                isLoadingPost = true
                                try {
                                    comunidadeViewModel.ensureSocialPostLoaded(postId)
                                } finally {
                                    isLoadingPost = false
                                }
                            }

                            SocialPostDetailScreen(
                                postId = postId,
                                post = post,
                                isLoading = isLoadingPost,
                                repository = viewModel.repository,
                                sellerProfile = sellerProfile,
                                guestCommenter = guestCommenter,
                                deviceProvince = detectedDeviceProvince,
                                onDeviceProvinceResolved = comunidadeViewModel::setDetectedDeviceProvince,
                                onRequestDeviceProvincePermission = requestDeviceProvincePermission,
                                openCommentsInitially = openComments,
                                onBack = { navController.popBackStack() },
                                onSyncComments = comunidadeViewModel::syncSocialCommentsForPost,
                                onRecordView = comunidadeViewModel::recordSocialPostView,
                                onToggleLike = comunidadeViewModel::toggleSocialPostLike,
                                onToggleDislike = comunidadeViewModel::toggleSocialPostDislike,
                                onReactEmoji = comunidadeViewModel::reactToSocialPost,
                                onObserveComments = comunidadeViewModel::observeSocialComments,
                                onAddComment = comunidadeViewModel::addSocialComment,
                                onOpenTextChat = { targetPost ->
                                    comunidadeViewModel.openCommunityTextChat(
                                        post = targetPost,
                                        onAuthRequired = { showAuthDialog = true },
                                    ) { conv ->
                                        selectedConversationId = conv.id
                                        navigateTopLevel(AppRoutes.ROUTE_CONVERSAS)
                                    }
                                },
                                savedTargetIds = savedTargetIds,
                                connectedPeerNames = connectedPeerNames,
                                connectionStatusByPeer = connectionStatusByPeer,
                                onlineAuthorKeys = onlineAuthorKeys,
                                isOnline = isOnline,
                                onConnectAuthor = { targetPost, onDone ->
                                    comunidadeViewModel.connectWithPeer(
                                        peerName = targetPost.authorName,
                                        peerLocation = targetPost.authorLocation,
                                        peerBadge = targetPost.authorBadge,
                                        targetDeviceId = if (!targetPost.isSeed) targetPost.authorId else "",
                                        isAgentFollow = targetPost.isSeed,
                                        onResult = onDone,
                                    )
                                },
                                onAcceptConnection = comunidadeViewModel::acceptConnectionByPeerName,
                                onCancelConnectionRequest = comunidadeViewModel::cancelConnectionRequestByPeerName,
                                onDisconnectAuthor = comunidadeViewModel::disconnectByPeerName,
                                onUnfollowAgent = { targetPost ->
                                    comunidadeViewModel.unfollowAgent(targetPost.authorName)
                                },
                                onToggleSavePost = { targetPost ->
                                    comunidadeViewModel.toggleSaveItem(
                                        targetId = targetPost.id,
                                        targetType = if (targetPost.feedType == FeedType.MUNDO) SavedTargetType.MUNDO else SavedTargetType.COMUNIDADE,
                                        title = targetPost.title,
                                        subtitle = PublishAttachmentCodec.friendlyPreviewText(targetPost.description).take(90),
                                        authorName = targetPost.authorName,
                                    )
                                },
                                onEditPost = { targetPost -> pendingEditSocialPost = targetPost },
                                onDeletePost = { targetPost ->
                                    comunidadeViewModel.deleteSocialPost(targetPost) {
                                        navController.popBackStack()
                                        scope.launch {
                                            snackbarHostState.showSnackbar(AppI18n.get("Publicação eliminada."))
                                        }
                                    }
                                },
                                onSponsorPost = { targetPost ->
                                    pendingBoostTarget = BoostPublicationTarget(
                                        id = targetPost.id,
                                        title = targetPost.title,
                                        isProduct = false,
                                    )
                                },
                                onReportPost = { targetPost ->
                                    pendingReportTarget = Triple(targetPost.id, targetPost.title, targetPost.authorName)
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
                                walletTransactions = walletTransactions,
                                onSyncReceipts = carteiraViewModel::syncSellerReceiptsNow,
                                onCreateTempCameraImageUri = viewModel::createTempCameraImageUri,
                                onBack = { navController.popBackStack() },
                                showBackButton = true,
                                onSubmitBi = carteiraViewModel::submitBiVerification,
                                onUpdateBasicAvatar = viewModel::updateBasicAvatar,
                                onUpdateSellerBio = { bio, onDone ->
                                    viewModel.updateSellerBio(bio = bio, onResult = onDone)
                                },
                                onSubmitWalletTopUp = carteiraViewModel::submitWalletTopUp,
                                onTransferDt = carteiraViewModel::transferDtToAccount,
                                onFindRecipientByAccount = carteiraViewModel::findRecipientByAccount,
                                onGetReferralStats = carteiraViewModel::getReferralStats,
                                onOpenVerifyAccount = {
                                    requestedMenuSection = "PROFILE"
                                    navController.navigate(AppRoutes.ROUTE_MENU)
                                },
                                biometricTxRequired = biometricTxRequired,
                            )
                        }

                        composable(AppRoutes.ROUTE_ADMIN) {
                            AdminScreen(
                                isAuthenticated = isAdminAuthenticated,
                                currentAdmin = currentAdminMember,
                                adminConfig = adminConfig,
                                adminMembers = adminMembers,
                                auditLogs = adminAuditLogs,
                                sellerProfile = sellerProfile,
                                receipts = allReceipts,
                                products = vitrineState.products,
                                socialPosts = (comunidadePosts + mundoPosts).distinctBy { it.id },
                                feedbackReports = feedbackReports,
                                searchDemands = adminSearchDemands,
                                totalStorageBytes = vitrineState.totalStorageBytes,
                                repository = viewModel.repository,
                                onRecordAuditLog = viewModel::recordAdminAuditLog,
                                onSearchAccounts = viewModel::searchAdminDirectoryAccounts,
                                onRefreshSearchDemands = viewModel::refreshAdminSearchDemands,
                                onSendGlobalBroadcast = viewModel::sendAdminGlobalBroadcast,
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
                                pendingVerifications = pendingVerifications,
                                isLoadingPendingVerifications = isLoadingPendingVerifications,
                                pendingVerificationsError = pendingVerificationsError,
                                onRefreshPendingVerifications = viewModel::refreshPendingVerifications,
                                onDeleteProduct = { target ->
                                    mercadoViewModel.deleteProduct(target)
                                },
                                onDeleteSocialPost = { post ->
                                    comunidadeViewModel.deleteSocialPost(post)
                                },
                                onResolveFeedbackReport = comunidadeViewModel::resolveFeedbackReport,
                                onOpenProduct = { productId ->
                                    navController.navigate("${AppRoutes.ROUTE_DETAIL}/$productId?openComments=false")
                                },
                                onOpenSocialPost = { postId ->
                                    navController.navigate("${AppRoutes.ROUTE_SOCIAL_DETAIL}/$postId?openComments=false")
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
                                aiModelTestResults = aiModelTestResults,
                                isTestingAiModels = isTestingAiModels,
                                onRunAiModelsTest = comunidadeViewModel::runAiModelsTest,
                                onPublishDueSlots = comunidadeViewModel::publishDueAgentSlots,
                                deviceStats = superAdminDeviceStats,
                                isLoadingDeviceStats = isLoadingDeviceStats,
                                deviceStatsError = deviceStatsError,
                                onRefreshDeviceStats = viewModel::refreshSuperAdminDeviceStats,
                                macroStats = adminMacroStats,
                                selectedMacroStatsPeriod = selectedMacroStatsPeriod,
                                isLoadingMacroStats = isLoadingMacroStats,
                                macroStatsError = macroStatsError,
                                onSelectMacroStatsPeriod = { period -> viewModel.refreshAdminMacroStats(period) },
                                onRefreshMacroStats = { viewModel.refreshAdminMacroStats() },
                                deviceAnalytics = deviceAnalyticsStats,
                                isLoadingDeviceAnalytics = isLoadingDeviceAnalytics,
                                deviceAnalyticsError = deviceAnalyticsError,
                                onRefreshDeviceAnalytics = viewModel::refreshDeviceAnalyticsStats,
                                appSettings = appSettings,
                                latestAppVersion = latestAppVersion,
                                isUpdatingForceUpdate = isUpdatingForceUpdate,
                                onSetForceUpdate = viewModel::setForceUpdate,
                                onSetInAppUpdateEnabled = viewModel::setInAppUpdateEnabled,
                                onRefreshUpdateInfo = {
                                    viewModel.refreshAppVersionCheck()
                                    viewModel.refreshAppSettings()
                                },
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
                            onPersonClick = { person ->
                                activeSearchPerson = person
                            },
                            onProductClick = { pid ->
                                resetAllSearchAndFilters()
                                navController.navigate("${AppRoutes.ROUTE_DETAIL}/$pid?openComments=false")
                            },
                            onSocialPostClick = { post ->
                                resetAllSearchAndFilters()
                                navController.navigate("${AppRoutes.ROUTE_SOCIAL_DETAIL}/${post.id}?openComments=false")
                            },
                            onClose = {
                                activeSearchPerson = null
                                viewModel.setSearchBarOpen(false)
                            },
                        )
                    }
                }

        if (showGlobeFab) {
            KonexaoGlobeSpeedDial(
                currentRoute = currentRoute,
                isLoggedIn = isLoggedIn,
                isCommercial = sellerProfile?.isStoreAccount() == true,
                isExpanded = isGlobeMenuExpanded,
                onExpandedChange = { isGlobeMenuExpanded = it },
                onGoHome = {
                    resetAllSearchAndFilters()
                    goHomeFast()
                },
                onRefreshHome = {
                    resetAllSearchAndFilters()
                    comunidadeViewModel.refreshFeeds()
                    mercadoViewModel.refreshVitrine { count ->
                        scope.launch {
                            val msg = if (count == 1) {
                                AppI18n.format("Página inicial atualizada (%d anúncio ativo)", count)
                            } else {
                                AppI18n.format("Página inicial atualizada (%d anúncios ativos)", count)
                            }
                            snackbarHostState.showSnackbar(msg)
                        }
                    }
                },
                onOpenWallet = { navController.navigate(AppRoutes.ROUTE_PLAN) },
                onOpenMyPosts = { navController.navigate(AppRoutes.ROUTE_MY_POSTS) },
                onOpenMenu = {
                    requestedMenuSection = null
                    navController.navigate(AppRoutes.ROUTE_MENU)
                },
                onOpenThemes = { showThemePickerDialog = true },
                onOpenLanguage = { showLanguagePickerDialog = true },
                onOpenLogin = { showAuthDialog = true },
                onOpenAdmin = { navController.navigate(AppRoutes.ROUTE_ADMIN) },
                onLogout = {
                    viewModel.logoutSeller {
                        if (currentRoute in setOf(AppRoutes.ROUTE_PLAN, AppRoutes.ROUTE_MY_POSTS, AppRoutes.ROUTE_CONVERSAS)) {
                            goHomeFast()
                        }
                        scope.launch {
                            snackbarHostState.showSnackbar(AppI18n.get("Sessão terminada."))
                        }
                    }
                },
                homeBottomBarVisibleFraction = homeBottomBarVisibleFraction,
            )
        }

        activeSearchPerson?.let { person ->
            val allSocialCombined = remember(comunidadePosts, mundoPosts) {
                (comunidadePosts + mundoPosts).distinctBy { it.id }
            }
            val personMarketPosts = remember(allProducts, person.name) {
                allProducts.filter { it.sellerName.equals(person.name, ignoreCase = true) }
            }
            val personSocialPosts = remember(allSocialCombined, person.name, person.deviceId) {
                allSocialCombined.filter { post ->
                    (person.deviceId.isNotBlank() && post.authorId == person.deviceId) ||
                        post.authorName.equals(person.name, ignoreCase = true)
                }
            }
            val totalViews = personMarketPosts.sumOf { it.viewsCount } + personSocialPosts.sumOf { it.viewsCount }
            val totalReactions = personMarketPosts.sumOf { it.likesCount + it.firesCount } +
                personSocialPosts.sumOf { it.likesCount + it.dislikesCount }
            val peerKey = person.name.trim().lowercase()
            val isConnected = peerKey in connectedPeerNames
            val connStatus = connectionStatusByPeer[peerKey]
                ?: if (isConnected) ConnectionStatus.ACCEPTED else null
            val currentProfile = sellerProfile
            val isSelf = !person.isSeed && currentProfile != null && (
                (person.deviceId.isNotBlank() && person.deviceId == currentProfile.deviceId) ||
                    (currentProfile.name.isNotBlank() && currentProfile.name.equals(person.name, ignoreCase = true))
                )
            val initialTier = inferAuthorAccountTier(
                badge = person.badge,
                isVerified = person.isVerified,
                isSeed = person.isSeed,
                remoteProfile = if (isSelf) currentProfile else null,
            )
            AuthorProfileBottomSheet(
                author = AuthorProfileSheetData(
                    name = person.name,
                    location = person.location,
                    badge = person.badge,
                    avatarPath = person.avatarPath,
                    accountTier = initialTier,
                    isVerified = person.isVerified,
                    companyNif = if (isSelf) sellerProfile?.companyNif.orEmpty() else person.companyNif,
                    bio = if (isSelf) sellerProfile?.bio.orEmpty() else person.bio,
                    maritalStatus = if (isSelf) sellerProfile?.maritalStatus.orEmpty() else person.maritalStatus,
                    sourceArea = if (person.isStore || person.isCompany) "Negócios" else "Konexão",
                    lookupDeviceId = person.deviceId,
                    lookupContact = if (isSelf) sellerProfile?.contact.orEmpty() else person.contact,
                    postsCount = personMarketPosts.size + personSocialPosts.size,
                    totalViews = totalViews,
                    totalReactions = totalReactions,
                    connectionsCount = if (isSelf) {
                        maxOf(person.connectionsCount, sellerProfile?.connectionsCount ?: 0)
                    } else {
                        person.connectionsCount
                    },
                    isConnected = isConnected,
                    connectionStatus = connStatus,
                    isOnline = isAuthorPresentOnline(
                        onlineAuthorKeys = onlineAuthorKeys,
                        authorDeviceId = person.deviceId,
                        authorName = person.name,
                        authorContact = person.contact,
                        isSeed = person.isSeed,
                        isSelf = isSelf,
                        isLocalDeviceOnline = isOnline,
                    ),
                    isSeed = person.isSeed,
                    isSelf = isSelf,
                    onConnect = { onDone ->
                        comunidadeViewModel.connectWithPeer(
                            peerName = person.name,
                            peerPhone = person.contact,
                            peerLocation = person.location,
                            peerBadge = person.badge,
                            targetDeviceId = if (!person.isSeed) person.deviceId else "",
                            isAgentFollow = person.isSeed,
                            onAuthRequired = {
                                activeSearchPerson = null
                                showAuthDialog = true
                            },
                            onResult = onDone,
                        )
                    },
                    onAcceptIncoming = { comunidadeViewModel.acceptConnectionByPeerName(person.name) },
                    onCancelRequest = { comunidadeViewModel.cancelConnectionRequestByPeerName(person.name) },
                    onDisconnect = { comunidadeViewModel.disconnectByPeerName(person.name) },
                    onUnfollowAgent = { comunidadeViewModel.unfollowAgent(person.name) },
                    onStartChat = {
                        activeSearchPerson = null
                        comunidadeViewModel.openDirectChatWithAuthor(
                            peerId = person.deviceId,
                            peerName = person.name,
                            peerPhone = person.contact,
                            peerAvatar = person.avatarPath,
                            peerBadge = person.badge,
                            isCommercial = person.isStore || person.isCompany,
                            isSeed = person.isSeed,
                            onAuthRequired = { showAuthDialog = true },
                        ) { conv ->
                            viewModel.setSearchBarOpen(false)
                            selectedConversationId = conv.id
                            navigateTopLevel(AppRoutes.ROUTE_CONVERSAS)
                        }
                    },
                ),
                repository = viewModel.repository,
                onDismiss = { activeSearchPerson = null },
            )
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
                        onDone(res)
                    }
                },
                onVerifySellerRecovery = viewModel::verifySellerRecovery,
                onSetSellerPin = viewModel::setSellerPin,
                onCompleteAccountRecovery = viewModel::completeAccountRecovery,
                onCheckRecoveryCode = viewModel::checkRecoveryCode,
                onLoginSeller = { profile ->
                    showAuthDialog = false
                    viewModel.loginSeller(profile)
                },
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
                        text = tr("Denunciar Publicação"),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = trFormat("Alvo: \"%s\" (%s)", targetTitle, targetAuthor.ifBlank { tr("Utilizador") }),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        reasons.forEach { reason ->
                            FilterChip(
                                selected = selectedReason == reason,
                                onClick = { selectedReason = reason },
                                label = { Text(tr(reason)) },
                            )
                        }
                        OutlinedTextField(
                            value = reportDetails,
                            onValueChange = { reportDetails = it },
                            label = { Text(tr("Detalhes (opcional)")) },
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
                                    snackbarHostState.showSnackbar(AppI18n.get("Denúncia enviada à moderação Konexão."))
                                }
                            }
                        },
                    ) {
                        Text(tr("Enviar Denúncia"))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingReportTarget = null }) {
                        Text(tr("Cancelar"))
                    }
                },
            )
        }

        pendingEditProduct?.let { targetProduct ->
            KonexaoEditProductDialog(
                product = targetProduct,
                onDismiss = { pendingEditProduct = null },
                onSave = { newTitle, newDesc, newPrice, newPriceOnRequest, newNegotiable ->
                    mercadoViewModel.editProduct(
                        product = targetProduct,
                        newTitle = newTitle,
                        newCleanDescription = newDesc,
                        newPriceKwanza = newPrice,
                        newPriceOnRequest = newPriceOnRequest,
                        newIsNegotiable = newNegotiable,
                    ) { res ->
                        pendingEditProduct = null
                        scope.launch {
                            res.onSuccess {
                                snackbarHostState.showSnackbar(AppI18n.get("Publicação atualizada!"))
                            }.onFailure { err ->
                                snackbarHostState.showSnackbar(
                                    err.message?.let { AppI18n.translateDynamic(it) } ?: AppI18n.get("Erro ao atualizar publicação."),
                                )
                            }
                        }
                    }
                },
            )
        }

        pendingEditSocialPost?.let { targetPost ->
            KonexaoEditSocialPostDialog(
                post = targetPost,
                onDismiss = { pendingEditSocialPost = null },
                onSave = { newTitle, newDesc ->
                    comunidadeViewModel.editSocialPost(
                        post = targetPost,
                        newTitle = newTitle,
                        newCleanDescription = newDesc,
                    ) { res ->
                        pendingEditSocialPost = null
                        scope.launch {
                            res.onSuccess {
                                snackbarHostState.showSnackbar(AppI18n.get("Publicação atualizada!"))
                            }.onFailure { err ->
                                snackbarHostState.showSnackbar(
                                    err.message?.let { AppI18n.translateDynamic(it) } ?: AppI18n.get("Erro ao atualizar publicação."),
                                )
                            }
                        }
                    }
                },
            )
        }

        pendingBoostTarget?.let { target ->
            KonexaoBoostSponsorDialog(
                target = target,
                walletBalanceKz = sellerProfile?.walletBalanceKz ?: 0L,
                isStoreAccount = sellerProfile?.isStoreAccount() == true,
                isVerifiedAccount = sellerProfile?.isVerifiedSeller() == true,
                onDismiss = { pendingBoostTarget = null },
                onGoToWalletOrTopUp = { navController.navigate(AppRoutes.ROUTE_PLAN) },
                onBoostItemWithWallet = carteiraViewModel::boostItemWithWallet,
            )
        }

        if (showThemePickerDialog) {
            KonexaoThemePickerDialog(
                currentThemeId = appColorTheme,
                currentThemeMode = themeMode,
                onDismiss = { showThemePickerDialog = false },
                onApplyTheme = { chosenThemeId, chosenMode ->
                    showThemePickerDialog = false
                    applyingThemeId = chosenThemeId
                    scope.launch {
                        kotlinx.coroutines.delay(380L)
                        viewModel.setAppColorTheme(chosenThemeId)
                        viewModel.setThemeMode(chosenMode)
                        kotlinx.coroutines.delay(580L)
                        applyingThemeId = null
                    }
                },
            )
        }

        if (showLanguagePickerDialog) {
            LanguagePickerDialog(
                currentLanguage = currentLanguage,
                onSelectLanguage = { lang ->
                    viewModel.setAppLanguage(lang)
                    showLanguagePickerDialog = false
                },
                onDismiss = { showLanguagePickerDialog = false },
            )
        }

        KonexaoApplyingThemeOverlay(
            visible = applyingThemeId != null,
            themeId = applyingThemeId,
        )

        SnackbarHost(
            hostState = topSnackbarHostState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("top_offline_snackbar"),
        ) { data ->
            Snackbar(
                containerColor = Color(0xFF1C1E26),
                contentColor = Color(0xFFF6F7FA),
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

        if (!isAppInitializing && onboardingCompleted == false) {
            PermissionsOnboardingScreen(
                onProximityPermissionsUpdated = viewModel::refreshNetworkMonitor,
                onCompleteOnboarding = viewModel::completeOnboarding,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("permissions_onboarding_screen"),
            )
        }

        if (isAppInitializing || onboardingCompleted == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.padding(24.dp),
                ) {
                    androidx.compose.material3.Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = Color(0xFF1C2574),
                        modifier = Modifier.size(116.dp),
                        shadowElevation = 10.dp,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.konexao_logo_1796584253779),
                            contentDescription = tr("Logotipo konexão"),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Text(
                        text = tr("Conectando Angola num só lugar"),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Medium,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    androidx.compose.material3.CircularProgressIndicator(
                        modifier = Modifier.size(36.dp),
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 3.dp,
                    )
                    if (startupNetworkWarning != null) {
                        androidx.compose.material3.Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth(0.85f),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CloudOff,
                                    contentDescription = tr("Offline"),
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                )
                                Text(
                                    text = startupNetworkWarning.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                            }
                        }
                    }
                }
            }
        }

        val effectiveUpdateCycleKey = if (appSettings.updatedAt > 0L) appSettings.updatedAt else -1L
        val latestRemoteVersionCode = latestAppVersion?.versionCode ?: 0
        val requiredMinVersionCode = if (appSettings.minVersionCode > 0) appSettings.minVersionCode else latestRemoteVersionCode
        val isForcedUpdateNeeded = appSettings.forceUpdate && if (requiredMinVersionCode > 0) {
            BuildConfig.VERSION_CODE < requiredMinVersionCode
        } else {
            true
        }
        val canDownloadInApp = appSettings.inAppUpdateEnabled &&
            com.example.util.InAppApkUpdater.isTrustedApkUrl(latestAppVersion?.apkUrl)
        val hasClickedCurrentUpdate = forceUpdateClickedForUpdatedAt == effectiveUpdateCycleKey
        val hasDismissedCurrentUpdate = forceUpdateDismissedForUpdatedAt == effectiveUpdateCycleKey &&
            forceUpdateDismissedVersionCode == BuildConfig.VERSION_CODE
        val showForcedDialog = !isAppInitializing && isForcedUpdateNeeded && !hasDismissedCurrentUpdate

        LaunchedEffect(latestRemoteVersionCode) {
            if (latestRemoteVersionCode > 0 && BuildConfig.VERSION_CODE >= latestRemoteVersionCode) {
                com.example.util.InAppApkUpdater.cleanupOldApks(appContext)
            }
        }

        if (showForcedDialog || showOptionalInAppUpdateDialog) {
            val isForcedMode = showForcedDialog
            val targetUpdateUrl = com.example.util.InAppApkUpdater.resolveSafeFallbackUrl(
                if (isForcedMode) appSettings.downloadUrl else latestAppVersion?.downloadUrl,
            )
            val targetVersionCode = if (isForcedMode && requiredMinVersionCode > 0) {
                requiredMinVersionCode
            } else {
                latestRemoteVersionCode
            }
            val currentDownloadState = inAppUpdateState
            val isDownloading = currentDownloadState is com.example.util.InAppUpdateState.Downloading
            AlertDialog(
                onDismissRequest = {
                    if (isForcedMode) {
                        if (hasClickedCurrentUpdate && !isDownloading) {
                            viewModel.dismissForceUpdatePopup(effectiveUpdateCycleKey)
                        }
                    } else if (!isDownloading) {
                        viewModel.resetInAppUpdateState()
                        showOptionalInAppUpdateDialog = false
                    }
                },
                properties = DialogProperties(
                    dismissOnBackPress = if (isForcedMode) (hasClickedCurrentUpdate && !isDownloading) else !isDownloading,
                    dismissOnClickOutside = !isForcedMode && !isDownloading,
                ),
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.SystemUpdate,
                        contentDescription = tr("Atualização obrigatória"),
                        tint = Color(0xFF16A34A),
                    )
                },
                title = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = if (isForcedMode) tr("Nova Atualização Obrigatória") else tr("Nova Versão Disponível"),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.weight(1f),
                        )
                        if ((!isForcedMode || hasClickedCurrentUpdate) && !isDownloading) {
                            IconButton(
                                onClick = {
                                    if (isForcedMode) {
                                        viewModel.dismissForceUpdatePopup(effectiveUpdateCycleKey)
                                    } else {
                                        viewModel.resetInAppUpdateState()
                                        showOptionalInAppUpdateDialog = false
                                    }
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("forced_update_close_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = tr("Fechar"),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (isForcedMode) {
                                tr("Existe uma atualização essencial da Konexão disponível. Atualize agora para continuar a utilizar o aplicativo.")
                            } else {
                                tr("Baixe a nova versão diretamente aqui com segurança.")
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        val installedLabel = com.example.util.FormatUtils.formatDisplayVersion(BuildConfig.VERSION_CODE)
                        val versionInfoText = if (targetVersionCode > BuildConfig.VERSION_CODE) {
                            trFormat(
                                "Versão instalada: %s • Nova: %s",
                                installedLabel,
                                com.example.util.FormatUtils.formatDisplayVersion(targetVersionCode),
                            )
                        } else {
                            trFormat("Versão instalada: %s", installedLabel)
                        }
                        Text(
                            text = versionInfoText,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("forced_update_installed_version"),
                        )
                        when (currentDownloadState) {
                            is com.example.util.InAppUpdateState.Downloading -> {
                                val pct = currentDownloadState.progressPercent
                                if (pct != null && pct in 0..100) {
                                    LinearProgressIndicator(
                                        progress = { pct / 100f },
                                        modifier = Modifier.fillMaxWidth(),
                                        color = Color(0xFF16A34A),
                                    )
                                    Text(
                                        text = trFormat("Baixando: %d%%", pct),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color(0xFF16A34A),
                                    )
                                } else {
                                    LinearProgressIndicator(
                                        modifier = Modifier.fillMaxWidth(),
                                        color = Color(0xFF16A34A),
                                    )
                                    Text(
                                        text = tr("Baixando atualização..."),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            is com.example.util.InAppUpdateState.ReadyToInstall -> {
                                Text(
                                    text = tr("Atualização pronta para instalar!"),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color(0xFF16A34A),
                                )
                            }
                            is com.example.util.InAppUpdateState.Error -> {
                                Text(
                                    text = currentDownloadState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                            com.example.util.InAppUpdateState.Idle -> Unit
                        }
                    }
                },
                confirmButton = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        when (currentDownloadState) {
                            is com.example.util.InAppUpdateState.Downloading -> {
                                Button(
                                    onClick = {},
                                    enabled = false,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("forced_update_dialog_button"),
                                ) {
                                    Text(tr("Baixando atualização..."))
                                }
                            }
                            is com.example.util.InAppUpdateState.ReadyToInstall -> {
                                Button(
                                    onClick = { viewModel.installDownloadedApk() },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF16A34A),
                                        contentColor = Color.White,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("forced_update_install_button"),
                                ) {
                                    Text(tr("Instalar Atualização"))
                                }
                            }
                            else -> {
                                Button(
                                    onClick = {
                                        if (isForcedMode) {
                                            viewModel.recordForceUpdateLinkClicked(effectiveUpdateCycleKey)
                                        }
                                        val latest = latestAppVersion
                                        if (canDownloadInApp && latest != null) {
                                            viewModel.startInAppUpdate(
                                                apkUrl = latest.apkUrl,
                                                expectedSha256 = latest.apkSha256,
                                                fallbackUrl = targetUpdateUrl,
                                                targetVersionCode = targetVersionCode,
                                            )
                                        } else {
                                            com.example.util.InAppApkUpdater.openFallbackBrowser(appContext, targetUpdateUrl)
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF16A34A),
                                        contentColor = Color.White,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("forced_update_dialog_button"),
                                ) {
                                    Text(if (canDownloadInApp) tr("Baixar e Atualizar") else tr("Atualizar Agora"))
                                }
                            }
                        }
                        if (canDownloadInApp && currentDownloadState !is com.example.util.InAppUpdateState.Downloading) {
                            OutlinedButton(
                                onClick = {
                                    if (isForcedMode) {
                                        viewModel.recordForceUpdateLinkClicked(effectiveUpdateCycleKey)
                                    }
                                    com.example.util.InAppApkUpdater.openFallbackBrowser(appContext, targetUpdateUrl)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("forced_update_browser_fallback_button"),
                            ) {
                                Text(tr("Abrir no navegador"))
                            }
                        }
                        if (isForcedMode && hasClickedCurrentUpdate && !isDownloading) {
                            OutlinedButton(
                                onClick = { viewModel.dismissForceUpdatePopup(effectiveUpdateCycleKey) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("forced_update_already_updated_button"),
                            ) {
                                Text(tr("Já atualizei"))
                            }
                        }
                    }
                },
                modifier = Modifier.testTag("forced_update_dialog"),
            )
        }
    }
    }
}

