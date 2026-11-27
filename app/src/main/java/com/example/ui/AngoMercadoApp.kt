package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.MenuScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.screens.PublishScreen
import com.example.ui.screens.SellerPlanScreen
import com.example.ui.screens.VitrineScreen
import kotlinx.coroutines.launch

object AppRoutes {
    const val ROUTE_VITRINE = "vitrine"
    const val ROUTE_PUBLISH = "publish"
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
    var requestedMenuSection by remember { mutableStateOf<String?>(null) }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val isDetailRoute = currentDestination?.route == AppRoutes.ROUTE_DETAIL_PATTERN
    val isOnVitrine = currentDestination?.hierarchy?.any { it.route == AppRoutes.ROUTE_VITRINE } == true
    val hideNavChrome = currentDestination?.route in setOf(
        AppRoutes.ROUTE_DETAIL_PATTERN,
        AppRoutes.ROUTE_PLAN,
        AppRoutes.ROUTE_ADMIN,
    )

    val isLoggedIn = sellerProfile != null

    val topDestinations = remember(isLoggedIn) {
        buildList {
            add(
                TopLevelDestination(
                    route = AppRoutes.ROUTE_VITRINE,
                    labelRes = R.string.nav_vitrine,
                    selectedIcon = Icons.Filled.Storefront,
                    unselectedIcon = Icons.Outlined.Storefront,
                    testTag = "nav_vitrine",
                ),
            )
            if (isLoggedIn) {
                add(
                    TopLevelDestination(
                        route = AppRoutes.ROUTE_MENU,
                        labelRes = R.string.nav_menu,
                        selectedIcon = Icons.Filled.Menu,
                        unselectedIcon = Icons.Outlined.Menu,
                        testTag = "nav_menu",
                    ),
                )
            }
            add(
                TopLevelDestination(
                    route = AppRoutes.ROUTE_PUBLISH,
                    labelRes = R.string.nav_publish,
                    selectedIcon = Icons.Filled.AddCircle,
                    unselectedIcon = Icons.Outlined.AddCircleOutline,
                    testTag = "nav_publish",
                ),
            )
        }
    }

    LaunchedEffect(isLoggedIn, currentDestination?.route) {
        if (!isLoggedIn && currentDestination?.route == AppRoutes.ROUTE_MENU) {
            navController.navigate(AppRoutes.ROUTE_VITRINE) {
                popUpTo(navController.graph.findStartDestination().id) {
                    inclusive = false
                }
                launchSingleTop = true
            }
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.reactionFeedback.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun onBottomRefreshClick() {
        if (!isOnVitrine) {
            navigateTopLevel(AppRoutes.ROUTE_VITRINE)
        }
        viewModel.refreshVitrine { count ->
            scope.launch {
                snackbarHostState.showSnackbar(
                    "Vitrine atualizada ($count produto${if (count == 1) "" else "s"} ativos)",
                )
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail && !hideNavChrome) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        topDestinations.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                        // Right-corner Refresh Action
                        NavigationBarItem(
                            selected = vitrineState.isRefreshing,
                            onClick = ::onBottomRefreshClick,
                            icon = {
                                Icon(
                                    imageVector = if (vitrineState.isRefreshing) Icons.Filled.Refresh else Icons.Outlined.Refresh,
                                    contentDescription = stringResource(R.string.nav_refresh),
                                )
                            },
                            label = { Text(stringResource(R.string.nav_refresh)) },
                            modifier = Modifier.testTag("nav_refresh"),
                        )
                    }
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
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                        NavigationRailItem(
                            selected = vitrineState.isRefreshing,
                            onClick = ::onBottomRefreshClick,
                            icon = {
                                Icon(
                                    imageVector = if (vitrineState.isRefreshing) Icons.Filled.Refresh else Icons.Outlined.Refresh,
                                    contentDescription = stringResource(R.string.nav_refresh),
                                )
                            },
                            label = { Text(stringResource(R.string.nav_refresh)) },
                            modifier = Modifier.testTag("nav_refresh"),
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .then(
                            if (isDetailRoute) Modifier
                            else Modifier.windowInsetsPadding(WindowInsets.statusBars),
                        ),
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = AppRoutes.ROUTE_VITRINE,
                    ) {
                        composable(AppRoutes.ROUTE_VITRINE) {
                            VitrineScreen(
                                uiState = vitrineState,
                                repository = viewModel.repository,
                                searchDraft = searchDraft,
                                recentSearches = recentSearches,
                                onSearchDraftChanged = viewModel::onSearchDraftChanged,
                                onSubmitSearch = viewModel::submitSearch,
                                isSearchBarOpen = isSearchBarOpen,
                                onToggleSearch = { viewModel.setSearchBarOpen(!isSearchBarOpen) },
                                onCollapseSearchKeepText = viewModel::collapseSearchBarKeepText,
                                onClearSearch = viewModel::clearSearch,
                                onCategorySelected = viewModel::onCategorySelected,
                                onProvinceSelected = viewModel::onProvinceSelected,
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
                                todayPublishCount = todayPublishCount,
                                notifications = notifications,
                                unreadNotificationsCount = unreadNotificationsCount,
                                onMarkNotificationRead = viewModel::markNotificationRead,
                                onMarkAllNotificationsRead = viewModel::markAllNotificationsRead,
                                onNotificationClick = { notif ->
                                    val suggested = notif.suggestedTitle
                                    val pid = notif.targetProductId
                                    if (!suggested.isNullOrBlank()) {
                                        viewModel.prefillPublishTitle(suggested)
                                        navigateTopLevel(AppRoutes.ROUTE_PUBLISH)
                                    } else if (!pid.isNullOrBlank()) {
                                        navController.navigate("${AppRoutes.ROUTE_DETAIL}/$pid?openComments=${notif.openComments}")
                                    }
                                },
                                onOpenSellerPlan = { navController.navigate(AppRoutes.ROUTE_PLAN) },
                                onOpenAdmin = { navController.navigate(AppRoutes.ROUTE_ADMIN) },
                                onRefresh = {
                                    viewModel.refreshVitrine { count ->
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                "Vitrine atualizada ($count produto${if (count == 1) "" else "s"} ativos)",
                                            )
                                        }
                                    }
                                },
                                isCloudConfigured = viewModel.isCloudConfigured,
                                onSyncComments = viewModel::syncCommentsForProduct,
                                onRecordView = viewModel::recordProductView,
                                onGoToPublish = { navigateTopLevel(AppRoutes.ROUTE_PUBLISH) },
                                onCreateTempCameraImageUri = viewModel::createTempCameraImageUri,
                                onRegisterSeller = { tier, name, contact, prov, mun, securityPin, avatarUri, biNum, biFront, biBack, selfie, inviteCode, onDone ->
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
                                    ) { res ->
                                        onDone(res.map { })
                                    }
                                },
                                onVerifySellerRecovery = viewModel::verifySellerRecovery,
                                onSetSellerPin = viewModel::setSellerPin,
                                onLoginSeller = viewModel::loginSeller,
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
                                onPublishClick = {
                                    viewModel.publishProduct { created ->
                                        navigateTopLevel(AppRoutes.ROUTE_VITRINE)
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                "\"${created.title}\" publicado no AngoMercado!",
                                            )
                                        }
                                    }
                                },
                                sellerProfile = sellerProfile,
                                todayPublishCount = todayPublishCount,
                                onOpenSellerPlan = { navController.navigate(AppRoutes.ROUTE_PLAN) },
                                onOpenWalletTopUp = {
                                    requestedMenuSection = "WALLET"
                                    navigateTopLevel(AppRoutes.ROUTE_MENU)
                                },
                                onRegisterSeller = { tier, name, contact, prov, mun, securityPin, avatarUri, biNum, biFront, biBack, selfie, inviteCode, onDone ->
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
                                    ) { res ->
                                        onDone(res.map { })
                                    }
                                },
                                onVerifySellerRecovery = viewModel::verifySellerRecovery,
                                onSetSellerPin = viewModel::setSellerPin,
                                onLoginSeller = viewModel::loginSeller,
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
                                onRegisterSeller = { tier, name, contact, prov, mun, securityPin, avatarUri, biNum, biFront, biBack, selfie, inviteCode, onDone ->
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
                                    navigateTopLevel(AppRoutes.ROUTE_PUBLISH)
                                },
                                onSyncReceipts = viewModel::syncSellerReceiptsNow,
                                onGetReferralStats = viewModel::getReferralStats,
                                requestedSection = requestedMenuSection,
                                onConsumedRequestedSection = { requestedMenuSection = null },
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
                                onCreateTempCameraImageUri = viewModel::createTempCameraImageUri,
                                onBack = { navController.popBackStack() },
                                showBackButton = true,
                                onSubmitBi = viewModel::submitBiVerification,
                                onUpdateBasicAvatar = viewModel::updateBasicAvatar,
                                onUpdateSellerBio = viewModel::updateSellerBio,
                                onOpenMenu = {
                                    navController.popBackStack()
                                    navigateTopLevel(AppRoutes.ROUTE_MENU)
                                },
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
                            )
                        }
                    }
                }
            }
        }
    }
}
