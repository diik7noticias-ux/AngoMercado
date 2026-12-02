package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.core.content.ContextCompat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AddCard
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.AdminConfigEntity
import com.example.data.AngolaGeography
import com.example.data.DtTransferCloudResult
import com.example.data.PaymentReceiptEntity
import com.example.data.ProductEntity
import com.example.data.ProductRepository
import com.example.data.ReceiptAiRisk
import com.example.data.ReceiptStatus
import com.example.data.FeedbackKind
import com.example.data.FeedbackReportEntity
import com.example.data.ReferralStatsOutcome
import com.example.data.SavedPostEntity
import com.example.data.SearchDemandEntity
import com.example.data.SellerPlanType
import com.example.data.SellerProfileEntity
import com.example.data.SocialFeedPostEntity
import com.example.data.SponsorScope
import com.example.data.ThemeModePreference
import com.example.data.UserConnectionEntity
import com.example.data.WalletTransactionEntity
import com.example.data.WalletTxType
import com.example.ui.components.MenuBiometricSettingsSection
import com.example.ui.components.MenuConnectionsSection
import com.example.ui.components.MenuFeedbackReportSection
import com.example.ui.components.MenuPrivacyPolicySection
import com.example.ui.components.MenuSavedAndStatsSection
import com.example.ui.components.MenuSettingsSection
import com.example.ui.components.SellerAuthDialog
import com.example.util.BiometricAuthHelper
import com.example.util.FormatUtils
import com.example.util.LocalNotificationHelper
import com.example.util.ShareHelper
import java.io.File

private enum class MenuSection {
    HUB,
    PROFILE,
    WALLET,
    WALLET_TOPUP,
    MY_ADS,
    MOST_SEARCHED,
    CONNECTIONS,
    SAVED_STATS,
    FEEDBACK,
    SETTINGS,
    BIOMETRIC_SETTINGS,
    PRIVACY,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MenuScreen(
    sellerProfile: SellerProfileEntity?,
    myProducts: List<ProductEntity>,
    topSearchDemands: List<SearchDemandEntity>,
    receipts: List<PaymentReceiptEntity>,
    walletTransactions: List<WalletTransactionEntity>,
    adminConfig: AdminConfigEntity?,
    repository: ProductRepository,
    onCreateTempCameraImageUri: () -> Pair<File, Uri>,
    onRegisterSeller: (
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
        inviteCode: String,
        companyNif: String,
        onDone: (Result<SellerProfileEntity>) -> Unit,
    ) -> Unit,
    onVerifySellerRecovery: (suspend (String, String, String) -> Result<com.example.data.SellerRecoverySqlOutcome>)?,
    onSetSellerPin: (String, String, (Result<SellerProfileEntity>) -> Unit) -> Unit,
    onLoginSeller: (SellerProfileEntity) -> Unit,
    onCompleteAccountRecovery: (suspend (String, String, String, String) -> Result<SellerProfileEntity>)? = null,
    onLogoutSeller: () -> Unit,
    onUpdateSensitiveProfile: (
        name: String,
        contact: String,
        originProvince: String,
        originMunicipality: String,
        targetProvince: String,
        targetMunicipality: String,
        onResult: (Result<SellerProfileEntity>) -> Unit,
    ) -> Unit,
    onSubmitWalletTopUp: (
        receiptUri: Uri,
        onResult: (Result<PaymentReceiptEntity>) -> Unit,
    ) -> Unit,
    onFindRecipientByAccount: (String, (Result<SellerProfileEntity?>) -> Unit) -> Unit,
    onTransferDt: (
        recipientAccount: String,
        amountDt: Long,
        note: String,
        onResult: (Result<DtTransferCloudResult>) -> Unit,
    ) -> Unit,
    onPurchasePlanWithWallet: (planType: String, onResult: (Result<Unit>) -> Unit) -> Unit,
    onSponsorProductWithWallet: (productId: String, durationHours: Int, onResult: (Result<Unit>) -> Unit) -> Unit,
    onBoostItemWithWallet: (targetId: String, isProduct: Boolean, scope: String, days: Int, onResult: (Result<Unit>) -> Unit) -> Unit = { _, _, _, _, _ -> },
    onOpenVerifyAccount: () -> Unit,
    onRenewProduct: (ProductEntity) -> Unit,
    onProductClick: (String) -> Unit,
    onPublishDemandClick: (String) -> Unit,
    onSyncReceipts: () -> Unit = {},
    onGetReferralStats: (suspend () -> ReferralStatsOutcome)? = null,
    requestedSection: String? = null,
    onConsumedRequestedSection: () -> Unit = {},
    onNavigateBack: (() -> Unit)? = null,
    comunidadePosts: List<SocialFeedPostEntity> = emptyList(),
    mundoPosts: List<SocialFeedPostEntity> = emptyList(),
    allMarketProducts: List<ProductEntity> = emptyList(),
    connections: List<UserConnectionEntity> = emptyList(),
    savedPosts: List<SavedPostEntity> = emptyList(),
    feedbackReports: List<FeedbackReportEntity> = emptyList(),
    themeMode: String = ThemeModePreference.SYSTEM,
    wellbeingDailyLimit: Int = 60,
    wellbeingPauseMinutes: Int = 20,
    biometricTxRequired: Boolean = false,
    onToggleBiometricTx: (Boolean) -> Unit = {},
    onSelectThemeMode: (String) -> Unit = {},
    onSaveWellbeing: (Int, Int) -> Unit = { _, _ -> },
    onAddConnection: (String, String, String) -> Unit = { _, _, _ -> },
    onUpdateConnectionStatus: (UserConnectionEntity, String) -> Unit = { _, _ -> },
    onRemoveConnection: (String) -> Unit = {},
    onStartDirectChat: (UserConnectionEntity) -> Unit = {},
    onRemoveSavedPost: (SavedPostEntity) -> Unit = {},
    onSubmitFeedbackOrReport: (kind: String, reason: String, details: String, onDone: (Result<Unit>) -> Unit) -> Unit = { _, _, _, cb -> cb(Result.success(Unit)) },
    onOpenAdmin: () -> Unit = {},
    initialFeedContext: String = "MERCADO",
    initialSectionKey: String? = null,
    onUpdateBasicAvatar: ((Uri, (Result<Unit>) -> Unit) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val myComunidadePosts = remember(comunidadePosts, sellerProfile) {
        val prof = sellerProfile ?: return@remember emptyList()
        comunidadePosts.filter { post ->
            !post.isSeed && (
                (prof.deviceId.isNotBlank() && post.authorId == prof.deviceId) ||
                    post.authorName.equals(prof.name, ignoreCase = true)
                )
        }
    }
    val myMundoPosts = remember(mundoPosts, sellerProfile) {
        val prof = sellerProfile ?: return@remember emptyList()
        mundoPosts.filter { post ->
            !post.isSeed && (
                (prof.deviceId.isNotBlank() && post.authorId == prof.deviceId) ||
                    post.authorName.equals(prof.name, ignoreCase = true)
                )
        }
    }
    var currentSection by remember(initialSectionKey) {
        mutableStateOf(
            when (initialSectionKey) {
                "MY_ADS" -> MenuSection.MY_ADS
                "PROFILE" -> MenuSection.PROFILE
                "WALLET" -> MenuSection.WALLET
                "CONNECTIONS" -> MenuSection.CONNECTIONS
                "SETTINGS" -> MenuSection.SETTINGS
                else -> MenuSection.HUB
            },
        )
    }
    val sectionBackStack = remember { mutableStateListOf<MenuSection>() }

    val navigateToSectionFromHub: (MenuSection) -> Unit = { target ->
        sectionBackStack.clear()
        sectionBackStack.add(MenuSection.HUB)
        currentSection = target
    }

    val navigateSubSection: (MenuSection) -> Unit = { target ->
        sectionBackStack.add(currentSection)
        currentSection = target
    }

    val handleBack: () -> Unit = {
        if (sectionBackStack.isNotEmpty()) {
            val prev = sectionBackStack.removeAt(sectionBackStack.size - 1)
            currentSection = prev
        } else {
            onNavigateBack?.invoke()
        }
    }

    var requestedAdsTab by remember(initialFeedContext) { mutableStateOf(initialFeedContext) }
    var feedbackInitialKind by remember { mutableStateOf(FeedbackKind.SUGGESTION) }
    var showAuthDialog by remember { mutableStateOf(false) }
    var showAvatarViewer by remember { mutableStateOf(false) }
    var activeCameraPair by remember { mutableStateOf<Pair<File, Uri>?>(null) }

    val takeAvatarPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        val pair = activeCameraPair
        if (success && pair != null) {
            onUpdateBasicAvatar?.invoke(pair.second) { res ->
                res.onSuccess {
                    Toast.makeText(context, "Foto de perfil atualizada!", Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    Toast.makeText(context, err.message ?: "Erro ao atualizar foto.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val avatarCameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            val pair = onCreateTempCameraImageUri()
            activeCameraPair = pair
            takeAvatarPhotoLauncher.launch(pair.second)
        } else {
            Toast.makeText(context, "Permissão de câmara necessária.", Toast.LENGTH_SHORT).show()
        }
    }

    val pickAvatarLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            onUpdateBasicAvatar?.invoke(uri) { res ->
                res.onSuccess {
                    Toast.makeText(context, "Foto de perfil atualizada!", Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    Toast.makeText(context, err.message ?: "Erro ao atualizar foto.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun launchAvatarCamera() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            val pair = onCreateTempCameraImageUri()
            activeCameraPair = pair
            takeAvatarPhotoLauncher.launch(pair.second)
        } else {
            avatarCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(requestedSection) {
        if (requestedSection != null) {
            val target = when (requestedSection) {
                "HUB" -> MenuSection.HUB
                "PROFILE" -> {
                    if (sellerProfile == null) {
                        showAuthDialog = true
                        null
                    } else {
                        MenuSection.PROFILE
                    }
                }
                "WALLET" -> MenuSection.WALLET
                "WALLET_TOPUP" -> MenuSection.WALLET_TOPUP
                "MY_ADS" -> {
                    requestedAdsTab = if (sellerProfile?.isStoreAccount() == true) "MERCADO" else "COMUNIDADE"
                    MenuSection.MY_ADS
                }
                "MY_POSTS_MUNDO" -> {
                    requestedAdsTab = "MUNDO"
                    MenuSection.MY_ADS
                }
                "MY_POSTS_COMUNIDADE" -> {
                    requestedAdsTab = "COMUNIDADE"
                    MenuSection.MY_ADS
                }
                "MOST_SEARCHED", "B2B" -> MenuSection.MOST_SEARCHED
                "SAVED", "SAVED_STATS" -> MenuSection.SAVED_STATS
                "CONNECTIONS" -> MenuSection.CONNECTIONS
                "SETTINGS" -> MenuSection.SETTINGS
                "FEEDBACK" -> {
                    feedbackInitialKind = FeedbackKind.SUGGESTION
                    MenuSection.FEEDBACK
                }
                "REPORT" -> {
                    feedbackInitialKind = FeedbackKind.REPORT
                    MenuSection.FEEDBACK
                }
                else -> null
            }
            if (target != null) {
                sectionBackStack.clear()
                currentSection = target
            }
            onConsumedRequestedSection()
        }
    }

    LaunchedEffect(currentSection) {
        if (currentSection == MenuSection.WALLET || currentSection == MenuSection.WALLET_TOPUP) {
            onSyncReceipts()
        }
    }

    BackHandler(enabled = true) {
        handleBack()
    }

    val topBarTitle = when (currentSection) {
        MenuSection.HUB -> "Menu Konexão"
        MenuSection.PROFILE -> "Perfil (Regra 30 dias)"
        MenuSection.WALLET -> "A Carteira"
        MenuSection.WALLET_TOPUP -> "Carregar a Carteira"
        MenuSection.MY_ADS -> when (requestedAdsTab) {
            "COMUNIDADE" -> "Publicações • Comunidade"
            "MUNDO" -> "Publicações • Mundo"
            else -> "Publicações • Mercado"
        }
        MenuSection.MOST_SEARCHED -> "Mais Procurados"
        MenuSection.CONNECTIONS -> "Konexões"
        MenuSection.SAVED_STATS -> "Guardados & Estatísticas"
        MenuSection.FEEDBACK -> "Sugestões & Denúncias"
        MenuSection.SETTINGS -> "Configurações"
        MenuSection.BIOMETRIC_SETTINGS -> "Segurança & Biometria"
        MenuSection.PRIVACY -> "Política de Privacidade"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(topBarTitle, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(
                        onClick = handleBack,
                        modifier = Modifier.testTag("menu_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Voltar",
                        )
                    }
                },
                actions = {
                    if (currentSection == MenuSection.PROFILE) {
                        IconButton(
                            onClick = { navigateSubSection(MenuSection.HUB) },
                            modifier = Modifier.testTag("menu_profile_hub_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = "Abrir Menu Geral e Definições",
                            )
                        }
                    } else if (sellerProfile != null && currentSection == MenuSection.HUB) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .clickable { navigateToSectionFromHub(MenuSection.WALLET) },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AccountBalanceWallet,
                                    contentDescription = "Saldo da Carteira",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = if (biometricTxRequired) "•••• DT" else FormatUtils.formatKwanzas(sellerProfile.walletBalanceKz),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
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
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                when (currentSection) {
                    MenuSection.HUB -> {
                        MenuHubContent(
                            sellerProfile = sellerProfile,
                            biometricTxRequired = biometricTxRequired,
                            myProductsCount = myProducts.size,
                            myComunidadeCount = myComunidadePosts.size,
                            myMundoCount = myMundoPosts.size,
                            initialFeedContext = initialFeedContext,
                            topDemandsCount = topSearchDemands.size,
                            connectionsCount = connections.size,
                            savedCount = savedPosts.size,
                            repository = repository,
                            onOpenAuth = { showAuthDialog = true },
                            onOpenProfile = {
                                if (sellerProfile == null) showAuthDialog = true
                                else navigateToSectionFromHub(MenuSection.PROFILE)
                            },
                            onOpenWallet = {
                                if (sellerProfile == null) showAuthDialog = true
                                else navigateToSectionFromHub(MenuSection.WALLET)
                            },
                            onOpenMyAds = {
                                if (sellerProfile == null) showAuthDialog = true
                                else {
                                    requestedAdsTab = initialFeedContext
                                    navigateToSectionFromHub(MenuSection.MY_ADS)
                                }
                            },
                            onOpenAvatarViewer = {
                                if (sellerProfile != null) {
                                    showAvatarViewer = true
                                }
                            },
                            onOpenMostSearched = { navigateToSectionFromHub(MenuSection.MOST_SEARCHED) },
                            onOpenConnections = { navigateToSectionFromHub(MenuSection.CONNECTIONS) },
                            onOpenSavedStats = { navigateToSectionFromHub(MenuSection.SAVED_STATS) },
                            onOpenSuggestions = {
                                feedbackInitialKind = FeedbackKind.SUGGESTION
                                navigateToSectionFromHub(MenuSection.FEEDBACK)
                            },
                            onOpenReports = {
                                feedbackInitialKind = FeedbackKind.REPORT
                                navigateToSectionFromHub(MenuSection.FEEDBACK)
                            },
                            onOpenSettings = { navigateToSectionFromHub(MenuSection.SETTINGS) },
                            onOpenAdmin = onOpenAdmin,
                            onLogout = {
                                onLogoutSeller()
                                Toast.makeText(context, "Sessão terminada.", Toast.LENGTH_SHORT).show()
                            },
                        )
                    }

                    MenuSection.PROFILE -> {
                        if (sellerProfile != null) {
                            MenuProfileSection(
                                profile = sellerProfile,
                                repository = repository,
                                canEditAvatar = onUpdateBasicAvatar != null,
                                onOpenAvatarViewer = { showAvatarViewer = true },
                                onUpdateSensitiveProfile = onUpdateSensitiveProfile,
                            )
                        }
                    }

                    MenuSection.WALLET -> {
                        if (sellerProfile != null) {
                            MenuWalletSection(
                                profile = sellerProfile,
                                myProducts = myProducts,
                                mySocialPosts = myComunidadePosts + myMundoPosts,
                                receipts = receipts,
                                walletTransactions = walletTransactions,
                                biometricTxRequired = biometricTxRequired,
                                onOpenTopUp = { navigateSubSection(MenuSection.WALLET_TOPUP) },
                                onOpenVerifyAccount = onOpenVerifyAccount,
                                onFindRecipientByAccount = onFindRecipientByAccount,
                                onTransferDt = onTransferDt,
                                onPurchasePlanWithWallet = onPurchasePlanWithWallet,
                                onBoostItemWithWallet = onBoostItemWithWallet,
                                onGetReferralStats = onGetReferralStats,
                            )
                        }
                    }

                    MenuSection.WALLET_TOPUP -> {
                        if (sellerProfile != null) {
                            MenuWalletTopUpSection(
                                profile = sellerProfile,
                                adminConfig = adminConfig,
                                receipts = receipts,
                                onOpenVerifyAccount = onOpenVerifyAccount,
                                onSubmitWalletTopUp = { uri, cb ->
                                    onSubmitWalletTopUp(uri) { res ->
                                        cb(res)
                                        if (res.isSuccess) {
                                            handleBack()
                                        }
                                    }
                                },
                            )
                        }
                    }

                    MenuSection.MY_ADS -> {
                        MenuMyAdsSection(
                            myProducts = myProducts,
                            comunidadePosts = myComunidadePosts,
                            mundoPosts = myMundoPosts,
                            initialTab = requestedAdsTab,
                            walletBalanceKz = sellerProfile?.walletBalanceKz ?: 0L,
                            isStoreAccount = sellerProfile?.isStoreAccount() == true,
                            onProductClick = onProductClick,
                            onRenewProduct = onRenewProduct,
                            onBoostItemWithWallet = onBoostItemWithWallet,
                            onGoToWalletTopUp = {
                                navigateSubSection(
                                    if (sellerProfile?.isStoreAccount() == true) {
                                        MenuSection.WALLET_TOPUP
                                    } else {
                                        MenuSection.WALLET
                                    }
                                )
                            },
                        )
                    }

                    MenuSection.MOST_SEARCHED -> {
                        MenuMostSearchedSection(
                            demands = topSearchDemands,
                            sellerProvince = sellerProfile?.originProvince,
                            isStoreAccount = sellerProfile?.isStoreAccount() == true,
                            onPublishDemandClick = onPublishDemandClick,
                        )
                    }

                    MenuSection.CONNECTIONS -> {
                        MenuConnectionsSection(
                            connections = connections,
                            maxHumanConnections = sellerProfile?.maxHumanConnectionsLimit() ?: 50,
                            onAddConnection = onAddConnection,
                            onUpdateStatus = onUpdateConnectionStatus,
                            onRemoveConnection = onRemoveConnection,
                            onStartChat = onStartDirectChat,
                        )
                    }

                    MenuSection.SAVED_STATS -> {
                        MenuSavedAndStatsSection(
                            savedPosts = savedPosts,
                            marketProducts = allMarketProducts.ifEmpty { myProducts },
                            comunidadePosts = comunidadePosts,
                            mundoPosts = mundoPosts,
                            onRemoveSaved = onRemoveSavedPost,
                            onOpenProduct = onProductClick,
                        )
                    }

                    MenuSection.FEEDBACK -> {
                        MenuFeedbackReportSection(
                            initialKind = feedbackInitialKind,
                            items = feedbackReports,
                            onSubmit = onSubmitFeedbackOrReport,
                        )
                    }

                    MenuSection.SETTINGS -> {
                        MenuSettingsSection(
                            themeMode = themeMode,
                            wellbeingDailyLimit = wellbeingDailyLimit,
                            wellbeingPauseMinutes = wellbeingPauseMinutes,
                            biometricTxRequired = biometricTxRequired,
                            onToggleBiometricTx = onToggleBiometricTx,
                            onOpenBiometricSettings = { navigateSubSection(MenuSection.BIOMETRIC_SETTINGS) },
                            onSelectThemeMode = onSelectThemeMode,
                            onSaveWellbeing = onSaveWellbeing,
                            onOpenProfileSecurity = onOpenVerifyAccount,
                            onOpenPrivacyPolicy = { navigateSubSection(MenuSection.PRIVACY) },
                        )
                    }

                    MenuSection.BIOMETRIC_SETTINGS -> {
                        MenuBiometricSettingsSection(
                            biometricTxRequired = biometricTxRequired,
                            onToggleBiometricTx = onToggleBiometricTx,
                        )
                    }

                    MenuSection.PRIVACY -> {
                        MenuPrivacyPolicySection()
                    }
                }

                Spacer(modifier = Modifier.height(84.dp))
            }
        }
    }

    if (showAuthDialog) {
        SellerAuthDialog(
            onDismissRequest = { showAuthDialog = false },
            onCreateTempCameraImageUri = onCreateTempCameraImageUri,
            onRegisterSeller = onRegisterSeller,
            onVerifySellerRecovery = onVerifySellerRecovery,
            onSetSellerPin = onSetSellerPin,
            onLoginSeller = { profile ->
                showAuthDialog = false
                onLoginSeller(profile)
            },
            onCompleteAccountRecovery = onCompleteAccountRecovery,
        )
    }

    if (showAvatarViewer && sellerProfile != null) {
        val viewerAvatarFile = remember(sellerProfile.avatarPath) {
            sellerProfile.avatarPath.let { repository.resolveMediaFile(it) }?.takeIf { it.exists() }
        }
        com.example.ui.components.AvatarViewerAndPickerDialog(
            displayName = sellerProfile.name,
            avatarFile = viewerAvatarFile,
            canEdit = onUpdateBasicAvatar != null,
            onPickGallery = {
                pickAvatarLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            },
            onTakeCameraPhoto = { launchAvatarCamera() },
            onDismiss = { showAvatarViewer = false },
        )
    }
}

@Composable
private fun MenuHubContent(
    sellerProfile: SellerProfileEntity?,
    biometricTxRequired: Boolean = false,
    myProductsCount: Int,
    myComunidadeCount: Int = 0,
    myMundoCount: Int = 0,
    initialFeedContext: String = "MERCADO",
    topDemandsCount: Int,
    connectionsCount: Int,
    savedCount: Int,
    repository: ProductRepository,
    onOpenAuth: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenWallet: () -> Unit,
    onOpenMyAds: () -> Unit,
    onOpenAvatarViewer: () -> Unit = {},
    onOpenMostSearched: () -> Unit,
    onOpenConnections: () -> Unit,
    onOpenSavedStats: () -> Unit,
    onOpenSuggestions: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAdmin: () -> Unit,
    onLogout: () -> Unit,
) {
    val context = LocalContext.current
    var adminTapCount by remember { mutableIntStateOf(0) }
    var lastAdminTapAt by remember { mutableStateOf(0L) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable {
                val now = System.currentTimeMillis()
                val nextCount = if (now - lastAdminTapAt > 2500L) 1 else adminTapCount + 1
                lastAdminTapAt = now
                if (nextCount >= 10) {
                    adminTapCount = 0
                    onOpenAdmin()
                } else {
                    adminTapCount = nextCount
                    if (nextCount >= 7) {
                        Toast.makeText(
                            context,
                            "Faltam ${10 - nextCount} toque(s) para Administração",
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                }
            }
            .testTag("menu_brand_secret_admin_header"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "K",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }
                Column {
                    Text(
                        text = "Konexão",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    )
                    Text(
                        text = "Mercado, Comunidade & Mundo",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Text(
                    text = "Angola",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
    }

    if (sellerProfile == null) {
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Key, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Visitante Konexão",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = "Entre para aceder ao Perfil, Carteira DT, Planos e Meus Anúncios.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                        )
                    }
                }
                Button(
                    onClick = onOpenAuth,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("menu_guest_login_button"),
                ) {
                    Text("Entrar / Criar Conta / Recuperar")
                }
            }
        }
    } else {
        val avatarFile = remember(sellerProfile.avatarPath) {
            sellerProfile.avatarPath.let { repository.resolveMediaFile(it) }?.takeIf { it.exists() }
        }
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), CircleShape)
                        .clickable { onOpenAvatarViewer() }
                        .testTag("menu_hub_avatar_button"),
                ) {
                    if (avatarFile != null) {
                        AsyncImage(
                            model = ImageRequest.Builder(context).data(avatarFile).build(),
                            contentDescription = "Ver ou alterar foto de ${sellerProfile.name}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = sellerProfile.name.firstOrNull()?.uppercaseChar()?.toString() ?: "K",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = sellerProfile.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (sellerProfile.isVerifiedSeller()) {
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = "Verificado",
                                tint = Color(0xFF1E88E5),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    val acctStr = sellerProfile.accountNumber.takeIf { it.isNotBlank() }?.let { "Conta: $it • " } ?: ""
                    val nifStr = sellerProfile.companyNif.takeIf { it.isNotBlank() }?.let { " • NIF: $it" } ?: ""
                    Text(
                        text = "${sellerProfile.tierLabel()}$nifStr",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "$acctStr${sellerProfile.contact} • ${sellerProfile.originMunicipality}, ${sellerProfile.originProvince}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    Text(
        text = "Negócio & Carteira",
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.primary,
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        MenuHubGridCard(
            icon = Icons.Outlined.Person,
            title = "Perfil",
            subtitle = if (sellerProfile == null) {
                "Regra 30 dias"
            } else if (sellerProfile.canEditSensitiveInfo()) {
                "Edição livre agora"
            } else {
                "Faltam ${sellerProfile.daysUntilNextSensitiveEdit()}d"
            },
            accentColor = MaterialTheme.colorScheme.primary,
            onClick = onOpenProfile,
            testTag = "menu_option_profile",
            modifier = Modifier.weight(1f),
        )
        MenuHubGridCard(
            icon = Icons.Outlined.AccountBalanceWallet,
            title = "Carteira DT",
            subtitle = when {
                sellerProfile == null -> "Planos & Saldo"
                biometricTxRequired -> "Saldo protegido 🔒"
                else -> FormatUtils.formatDt(sellerProfile.walletBalanceKz)
            },
            accentColor = Color(0xFF10B981),
            onClick = onOpenWallet,
            testTag = "menu_option_wallet",
            modifier = Modifier.weight(1f),
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val publicationsSubtitle = when (initialFeedContext) {
            "COMUNIDADE" -> "Comunidade: $myComunidadeCount pub."
            "MUNDO" -> "Mundo: $myMundoCount pub."
            else -> "Mercado: $myProductsCount anúncio(s)"
        }
        MenuHubGridCard(
            icon = Icons.Outlined.Storefront,
            title = "Publicações",
            subtitle = publicationsSubtitle,
            accentColor = MaterialTheme.colorScheme.secondary,
            onClick = onOpenMyAds,
            testTag = "menu_option_my_ads",
            modifier = Modifier.weight(1f),
        )
        if (sellerProfile?.isStoreAccount() == true) {
            MenuHubGridCard(
                icon = Icons.AutoMirrored.Outlined.TrendingUp,
                title = "Painel B2B",
                subtitle = "$topDemandsCount procura(s)",
                accentColor = Color(0xFF0284C7),
                onClick = onOpenMostSearched,
                testTag = "menu_option_most_searched",
                modifier = Modifier.weight(1f),
            )
        } else {
            Spacer(modifier = Modifier.weight(1f))
        }
    }

    Text(
        text = "Rede & Conteúdo",
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.primary,
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        MenuHubGridCard(
            icon = Icons.Outlined.PeopleOutline,
            title = "Konexões",
            subtitle = "$connectionsCount contacto(s)",
            accentColor = MaterialTheme.colorScheme.primary,
            onClick = onOpenConnections,
            testTag = "menu_option_connections",
            modifier = Modifier.weight(1f),
        )
        MenuHubGridCard(
            icon = Icons.Outlined.BarChart,
            title = "Guardados",
            subtitle = "$savedCount item(ns) e métricas",
            accentColor = MaterialTheme.colorScheme.secondary,
            onClick = onOpenSavedStats,
            testTag = "menu_option_saved_stats",
            modifier = Modifier.weight(1f),
        )
    }

    Text(
        text = "Sistema & Apoio",
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.primary,
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        MenuHubGridCard(
            icon = Icons.Outlined.Lightbulb,
            title = "Sugestões",
            subtitle = "Ideias e melhorias",
            accentColor = Color(0xFFD97706),
            onClick = onOpenSuggestions,
            testTag = "menu_option_suggestions",
            modifier = Modifier.weight(1f),
        )
        MenuHubGridCard(
            icon = Icons.Outlined.Flag,
            title = "Denúncias",
            subtitle = "Reportar burlas/spam",
            accentColor = MaterialTheme.colorScheme.error,
            onClick = onOpenReports,
            testTag = "menu_option_reports",
            modifier = Modifier.weight(1f),
        )
    }

    MenuHubOptionCard(
        icon = Icons.Outlined.Settings,
        title = "Configurações",
        subtitle = "Tema Claro/Escuro, Bem-estar, PIN e Privacidade",
        accentColor = MaterialTheme.colorScheme.primary,
        onClick = onOpenSettings,
        testTag = "menu_option_settings",
    )

    if (sellerProfile != null) {
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedButton(
            onClick = onLogout,
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("menu_logout_button"),
        ) {
            Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Terminar Sessão nesta Conta")
        }
    }
}

@Composable
private fun MenuHubGridCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = accentColor.copy(alpha = 0.14f),
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun MenuHubOptionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color,
    onClick: () -> Unit,
    testTag: String,
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large)
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = accentColor.copy(alpha = 0.14f),
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MenuProfileSection(
    profile: SellerProfileEntity,
    repository: ProductRepository,
    canEditAvatar: Boolean,
    onOpenAvatarViewer: () -> Unit,
    onUpdateSensitiveProfile: (
        name: String,
        contact: String,
        originProvince: String,
        originMunicipality: String,
        targetProvince: String,
        targetMunicipality: String,
        onResult: (Result<SellerProfileEntity>) -> Unit,
    ) -> Unit,
) {
    val context = LocalContext.current
    val canEdit = profile.canEditSensitiveInfo()
    val daysRemaining = profile.daysUntilNextSensitiveEdit()
    val avatarFile = remember(profile.avatarPath) {
        profile.avatarPath.let { repository.resolveMediaFile(it) }?.takeIf { it.exists() }
    }

    var name by remember(profile.name) { mutableStateOf(profile.name) }
    var contact by remember(profile.contact) { mutableStateOf(profile.contact) }
    var originProv by remember(profile.originProvince) { mutableStateOf(profile.originProvince) }
    var originMun by remember(profile.originMunicipality) { mutableStateOf(profile.originMunicipality) }
    var targetProv by remember(profile.targetProvince) { mutableStateOf(profile.targetProvince) }
    var targetMun by remember(profile.targetMunicipality) { mutableStateOf(profile.targetMunicipality) }

    var originProvExpanded by remember { mutableStateOf(false) }
    var originMunExpanded by remember { mutableStateOf(false) }
    var targetProvExpanded by remember { mutableStateOf(false) }
    var targetMunExpanded by remember { mutableStateOf(false) }
    var showConfirmDialog by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), CircleShape)
                    .clickable { onOpenAvatarViewer() }
                    .testTag("menu_profile_avatar_button"),
            ) {
                if (avatarFile != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(avatarFile).crossfade(true).build(),
                        contentDescription = "Ver foto de perfil",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = profile.name.firstOrNull()?.uppercaseChar()?.toString() ?: "K",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Foto de Perfil",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    text = if (canEditAvatar) "Toque na foto para ampliar ou alterar a qualquer momento." else "Toque para ampliar a foto de perfil.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(
                    onClick = onOpenAvatarViewer,
                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 2.dp),
                    modifier = Modifier.testTag("menu_profile_change_photo_button"),
                ) {
                    Text(if (canEditAvatar) "Ver ou Trocar Foto ›" else "Ver Foto ›")
                }
            }
        }
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = if (canEdit) Color(0xFF2E7D32).copy(alpha = 0.12f) else MaterialTheme.colorScheme.errorContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = if (canEdit) Icons.Outlined.CheckCircle else Icons.Outlined.Lock,
                contentDescription = null,
                tint = if (canEdit) Color(0xFF2E7D32) else MaterialTheme.colorScheme.error,
            )
            Text(
                text = if (canEdit) {
                    "Edição liberada! Após guardar as alterações, nome, número e localização ficam bloqueados por 30 dias."
                } else {
                    "Estes dados só podem ser alterados de 30 em 30 dias. Faltam $daysRemaining dia(s) para a próxima alteração."
                },
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = if (canEdit) Color(0xFF1B5E20) else MaterialTheme.colorScheme.onErrorContainer,
            )
        }
    }

    OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        enabled = canEdit && !isSaving,
        label = { Text("Nome próprio ou da Loja") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("menu_profile_name_input"),
    )

    OutlinedTextField(
        value = contact,
        onValueChange = { contact = it },
        enabled = canEdit && !isSaving,
        label = { Text("Número / WhatsApp") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("menu_profile_contact_input"),
    )

    Text(
        text = "Localização de Origem",
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ExposedDropdownMenuBox(
            expanded = originProvExpanded && canEdit,
            onExpandedChange = { if (canEdit) originProvExpanded = it },
            modifier = Modifier.weight(1f),
        ) {
            OutlinedTextField(
                value = originProv,
                onValueChange = {},
                readOnly = true,
                enabled = canEdit && !isSaving,
                label = { Text("Província") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = originProvExpanded && canEdit) },
                modifier = Modifier
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth(),
            )
            ExposedDropdownMenu(
                expanded = originProvExpanded && canEdit,
                onDismissRequest = { originProvExpanded = false },
            ) {
                AngolaGeography.provinces.forEach { p ->
                    DropdownMenuItem(
                        text = { Text(p) },
                        onClick = {
                            originProv = p
                            originMun = AngolaGeography.getMunicipalities(p).firstOrNull() ?: p
                            originProvExpanded = false
                        },
                    )
                }
            }
        }

        ExposedDropdownMenuBox(
            expanded = originMunExpanded && canEdit,
            onExpandedChange = { if (canEdit) originMunExpanded = it },
            modifier = Modifier.weight(1f),
        ) {
            OutlinedTextField(
                value = originMun,
                onValueChange = { originMun = it },
                enabled = canEdit && !isSaving,
                label = { Text("Município") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = originMunExpanded && canEdit) },
                modifier = Modifier
                    .menuAnchor(MenuAnchorType.PrimaryEditable)
                    .fillMaxWidth(),
            )
            ExposedDropdownMenu(
                expanded = originMunExpanded && canEdit,
                onDismissRequest = { originMunExpanded = false },
            ) {
                AngolaGeography.getMunicipalities(originProv).forEach { m ->
                    DropdownMenuItem(
                        text = { Text(m) },
                        onClick = {
                            originMun = m
                            originMunExpanded = false
                        },
                    )
                }
            }
        }
    }

    Text(
        text = "Localização de Entrega / Destino",
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ExposedDropdownMenuBox(
            expanded = targetProvExpanded && canEdit,
            onExpandedChange = { if (canEdit) targetProvExpanded = it },
            modifier = Modifier.weight(1f),
        ) {
            OutlinedTextField(
                value = targetProv,
                onValueChange = {},
                readOnly = true,
                enabled = canEdit && !isSaving,
                label = { Text("Província") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = targetProvExpanded && canEdit) },
                modifier = Modifier
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth(),
            )
            ExposedDropdownMenu(
                expanded = targetProvExpanded && canEdit,
                onDismissRequest = { targetProvExpanded = false },
            ) {
                AngolaGeography.provinces.forEach { p ->
                    DropdownMenuItem(
                        text = { Text(p) },
                        onClick = {
                            targetProv = p
                            targetMun = AngolaGeography.getMunicipalities(p).firstOrNull() ?: p
                            targetProvExpanded = false
                        },
                    )
                }
            }
        }

        ExposedDropdownMenuBox(
            expanded = targetMunExpanded && canEdit,
            onExpandedChange = { if (canEdit) targetMunExpanded = it },
            modifier = Modifier.weight(1f),
        ) {
            OutlinedTextField(
                value = targetMun,
                onValueChange = { targetMun = it },
                enabled = canEdit && !isSaving,
                label = { Text("Município") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = targetMunExpanded && canEdit) },
                modifier = Modifier
                    .menuAnchor(MenuAnchorType.PrimaryEditable)
                    .fillMaxWidth(),
            )
            ExposedDropdownMenu(
                expanded = targetMunExpanded && canEdit,
                onDismissRequest = { targetMunExpanded = false },
            ) {
                AngolaGeography.getMunicipalities(targetProv).forEach { m ->
                    DropdownMenuItem(
                        text = { Text(m) },
                        onClick = {
                            targetMun = m
                            targetMunExpanded = false
                        },
                    )
                }
            }
        }
    }

    Button(
        onClick = { showConfirmDialog = true },
        enabled = canEdit && !isSaving,
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("menu_profile_save_button"),
    ) {
        Text(
            if (canEdit) "Guardar Alterações (Regra 30 dias)"
            else "Bloqueado • Aguarde $daysRemaining dia(s)",
        )
    }

    Text(
        text = "Dica: A foto de perfil pode ser visualizada e trocada livremente acima (sem esperar os 30 dias).",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = { Text("Confirmar Alteração?") },
            text = {
                Text("Após guardar, o nome, número e localização só poderão ser editados novamente após 30 dias.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDialog = false
                        isSaving = true
                        onUpdateSensitiveProfile(
                            name,
                            contact,
                            originProv,
                            originMun,
                            targetProv,
                            targetMun,
                        ) { res ->
                            isSaving = false
                            res.onSuccess {
                                Toast.makeText(
                                    context,
                                    "Dados atualizados! Próxima edição liberada daqui a 30 dias.",
                                    Toast.LENGTH_LONG,
                                ).show()
                            }.onFailure { err ->
                                Toast.makeText(context, err.message ?: "Erro ao atualizar perfil.", Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                ) {
                    Text("Confirmar e Guardar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) {
                    Text("Cancelar")
                }
            },
        )
    }
}

@Composable
private fun MenuWalletSection(
    profile: SellerProfileEntity,
    myProducts: List<ProductEntity>,
    mySocialPosts: List<SocialFeedPostEntity> = emptyList(),
    receipts: List<PaymentReceiptEntity>,
    walletTransactions: List<WalletTransactionEntity>,
    biometricTxRequired: Boolean = false,
    onOpenTopUp: () -> Unit,
    onOpenVerifyAccount: () -> Unit,
    onFindRecipientByAccount: (String, (Result<SellerProfileEntity?>) -> Unit) -> Unit,
    onTransferDt: (
        recipientAccount: String,
        amountDt: Long,
        note: String,
        onResult: (Result<DtTransferCloudResult>) -> Unit,
    ) -> Unit,
    onPurchasePlanWithWallet: (planType: String, onResult: (Result<Unit>) -> Unit) -> Unit,
    onBoostItemWithWallet: (targetId: String, isProduct: Boolean, scope: String, days: Int, onResult: (Result<Unit>) -> Unit) -> Unit,
    onGetReferralStats: (suspend () -> ReferralStatsOutcome)? = null,
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val isVerified = profile.isVerifiedSeller()
    val isStore = profile.isStoreAccount()
    val canTopUpAndTransfer = isVerified && isStore
    val displayAccount = profile.accountNumber.ifBlank { profile.deviceId }

    var isBalanceUnlocked by remember(biometricTxRequired) { mutableStateOf(!biometricTxRequired) }

    fun autenticarBiometria(
        title: String = "Autenticação Biométrica",
        subtitle: String = "Confirme a sua identidade para continuar",
        onSuccess: () -> Unit,
    ) {
        BiometricAuthHelper.autenticarBiometria(
            context = context,
            title = title,
            subtitle = subtitle,
            onSuccess = onSuccess,
            onError = { errMsg ->
                Toast.makeText(context, errMsg, Toast.LENGTH_LONG).show()
            },
        )
    }

    var recipientAccountInput by remember { mutableStateOf("") }
    var checkedRecipient by remember { mutableStateOf<SellerProfileEntity?>(null) }
    var recipientLookupMessage by remember { mutableStateOf<String?>(null) }
    var transferAmountInput by remember { mutableStateOf("") }
    var transferNoteInput by remember { mutableStateOf("") }
    var isLookingUpRecipient by remember { mutableStateOf(false) }
    var isTransferring by remember { mutableStateOf(false) }
    var boostTarget by remember { mutableStateOf<Triple<String, String, Boolean>?>(null) }
    var planPendingConfirmation by remember { mutableStateOf<String?>(null) }
    var isTransactionsExpanded by remember { mutableStateOf(false) }
    var referralStats by remember(profile.deviceId) {
        mutableStateOf(ReferralStatsOutcome(ok = false, referredBy = profile.referredBy))
    }

    LaunchedEffect(profile.deviceId, onGetReferralStats) {
        if (onGetReferralStats != null) {
            referralStats = onGetReferralStats()
        }
    }

    val myWalletReceipts = remember(receipts, profile.deviceId) {
        receipts.filter {
            it.planType == SellerPlanType.WALLET_TOPUP &&
                (it.deviceId.isBlank() || it.deviceId == profile.deviceId)
        }
    }
    val pendingTopUpCount = remember(myWalletReceipts) {
        myWalletReceipts.count { it.status == ReceiptStatus.PENDING }
    }

    if (pendingTopUpCount > 0) {
        WalletPendingAnalysisBanner(
            pendingCount = pendingTopUpCount,
            latestReceipt = myWalletReceipts.firstOrNull { it.status == ReceiptStatus.PENDING },
        )
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Saldo da Carteira (1 DT = 1 Kz)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
            )
            if (!biometricTxRequired || isBalanceUnlocked) {
                Text(
                    text = FormatUtils.formatDt(profile.walletBalanceKz),
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "••••• DT",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    OutlinedButton(
                        onClick = {
                            autenticarBiometria(
                                title = "Ver Saldo da Carteira",
                                subtitle = "Autentique-se para revelar o saldo em DT",
                            ) {
                                isBalanceUnlocked = true
                            }
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("wallet_unlock_balance_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Fingerprint,
                            contentDescription = "Desbloquear saldo com biometria",
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ver Saldo")
                    }
                }
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Nº de Conta / Registo Pessoal",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = displayAccount,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(displayAccount))
                            Toast.makeText(context, "Nº de conta copiado: $displayAccount", Toast.LENGTH_SHORT).show()
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("wallet_copy_account_button"),
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = "Copiar Nº de Conta", modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Copiar", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            if (canTopUpAndTransfer) {
                Text(
                    text = "Loja Oficial Verificada ✓ • Pode carregar ou transferir DT.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f),
                )
                Button(
                    onClick = onOpenTopUp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("menu_wallet_topup_button"),
                ) {
                    Icon(Icons.Outlined.AddCard, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Carregar a Carteira", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }
            } else if (!isStore) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Conta Pessoa (Membro): consulte o saldo, receba DT no Nº de Conta: $displayAccount, convide amigos (+100 DT) e impulsione publicações.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            } else {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Apenas Lojas/Empresas com BI verificado podem carregar a carteira diretamente com comprovativo ou transferir DT.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(10.dp),
                    )
                }
                Button(
                    onClick = onOpenVerifyAccount,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("wallet_verify_for_bonus_button"),
                ) {
                    Icon(Icons.Outlined.Badge, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Verificar BI (+300 DT Bónus)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Outlined.CardGiftcard, contentDescription = null, tint = Color(0xFF2E7D32))
                Text(
                    text = "Convidar Amigos (+100 DT)",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            }
            Text(
                text = "Partilhe o seu código pessoal com outros utilizadores. Quando um amigo criar uma nova conta com o seu código, ganha +${ProductRepository.REFERRAL_BONUS_DT} DT na carteira!",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = Color(0xFF2E7D32).copy(alpha = 0.10f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "Seu Código de Convite: $displayAccount",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF1B5E20),
                    )
                    Text(
                        text = "${referralStats.totalInvites} amigo(s) convidado(s) • Total ganho: +${FormatUtils.formatDt(referralStats.totalBonusDt)}",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = Color(0xFF2E7D32),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        clipboardManager.setText(AnnotatedString(displayAccount))
                        Toast.makeText(context, "Código de convite copiado!", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copiar Código")
                }

                Button(
                    onClick = {
                        ShareHelper.shareInviteCode(context, profile.name, displayAccount)
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Convidar")
                }
            }
        }
    }

    if (canTopUpAndTransfer) {
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "Transferir DT para Outra Conta",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = recipientAccountInput,
                        onValueChange = {
                            recipientAccountInput = it.uppercase().trim()
                            checkedRecipient = null
                            recipientLookupMessage = null
                        },
                        label = { Text("Nº Conta Destino") },
                        placeholder = { Text("Ex: AM-123456") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(
                        onClick = {
                            val acct = recipientAccountInput.trim()
                            if (acct.length < 4) {
                                Toast.makeText(context, "Informe o Nº de conta.", Toast.LENGTH_SHORT).show()
                                return@OutlinedButton
                            }
                            isLookingUpRecipient = true
                            onFindRecipientByAccount(acct) { res ->
                                isLookingUpRecipient = false
                                res.onSuccess { found ->
                                    checkedRecipient = found
                                    recipientLookupMessage = if (found != null) {
                                        "Destinatário: ${found.name}"
                                    } else {
                                        "Conta não encontrada."
                                    }
                                }.onFailure { err ->
                                    checkedRecipient = null
                                    recipientLookupMessage = err.message ?: "Erro ao verificar."
                                }
                            }
                        },
                        enabled = !isLookingUpRecipient && !isTransferring,
                    ) {
                        Text(if (isLookingUpRecipient) "..." else "Verificar")
                    }
                }

                if (!recipientLookupMessage.isNullOrBlank()) {
                    Text(
                        text = recipientLookupMessage ?: "",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = if (checkedRecipient != null) Color(0xFF2E7D32) else MaterialTheme.colorScheme.error,
                    )
                }

                OutlinedTextField(
                    value = transferAmountInput,
                    onValueChange = { raw -> transferAmountInput = raw.filter { it.isDigit() }.take(8) },
                    label = { Text("Valor em DT (mín. ${ProductRepository.MIN_TRANSFER_DT} DT)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )

                Button(
                    onClick = {
                        val amt = transferAmountInput.toLongOrNull() ?: 0L
                        val acct = recipientAccountInput.trim().uppercase()
                        if (acct.length < 4 || amt < ProductRepository.MIN_TRANSFER_DT) {
                            Toast.makeText(context, "Verifique o valor e conta.", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        isTransferring = true
                        onTransferDt(acct, amt, transferNoteInput.trim()) { res ->
                            isTransferring = false
                            res.onSuccess { result ->
                                recipientAccountInput = ""
                                transferAmountInput = ""
                                Toast.makeText(context, "Transferência concluída!", Toast.LENGTH_LONG).show()
                            }.onFailure { err ->
                                Toast.makeText(context, err.message ?: "Erro na transferência.", Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    enabled = !isTransferring && profile.walletBalanceKz >= ProductRepository.MIN_TRANSFER_DT,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (isTransferring) "A transferir..." else "Enviar DT")
                }
            }
        }
    }
}

@Composable
private fun WalletPendingAnalysisBanner(
    pendingCount: Int,
    latestReceipt: PaymentReceiptEntity?,
) {
    val amber = Color(0xFFD98218)
    Surface(
        shape = MaterialTheme.shapes.large,
        color = amber.copy(alpha = 0.12f),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, amber.copy(alpha = 0.4f), MaterialTheme.shapes.large),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CircularProgressIndicator(strokeWidth = 2.5.dp, color = amber, modifier = Modifier.size(22.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (pendingCount == 1) "Comprovativo Em análise" else "$pendingCount comprovativos Em análise",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = amber,
                )
                Text(
                    text = "O saldo será atualizado automaticamente após confirmação.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun MenuWalletTopUpSection(
    profile: SellerProfileEntity,
    adminConfig: AdminConfigEntity?,
    receipts: List<PaymentReceiptEntity> = emptyList(),
    onOpenVerifyAccount: () -> Unit,
    onSubmitWalletTopUp: (
        receiptUri: Uri,
        onResult: (Result<PaymentReceiptEntity>) -> Unit,
    ) -> Unit,
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    var receiptUri by remember { mutableStateOf<Uri?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    val pickReceiptLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri -> if (uri != null) receiptUri = uri }

    val expressVal = adminConfig?.paymentExpressPhone ?: "923 000 000"
    val ibanVal = adminConfig?.paymentIban ?: "AO06 0000 0000 0000 0000 0000 0"
    val beneficiaryVal = adminConfig?.paymentBeneficiary ?: "Konexão Administração"

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("1. Dados para transferência", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            Text("Número Express: $expressVal", style = MaterialTheme.typography.bodyMedium)
            Text("IBAN: $ibanVal", style = MaterialTheme.typography.bodyMedium)
            Text("Titular: $beneficiaryVal", style = MaterialTheme.typography.bodyMedium)
        }
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large)
            .clip(MaterialTheme.shapes.large)
            .clickable { pickReceiptLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
    ) {
        Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (receiptUri != null) {
                AsyncImage(model = ImageRequest.Builder(context).data(receiptUri).build(), contentDescription = null, modifier = Modifier.height(180.dp).fillMaxWidth())
            } else {
                Text("2. Toque aqui para selecionar o comprovativo")
            }
        }
    }

    Button(
        onClick = {
            val uri = receiptUri ?: return@Button
            isSubmitting = true
            onSubmitWalletTopUp(uri) { res ->
                isSubmitting = false
                res.onSuccess {
                    receiptUri = null
                    Toast.makeText(context, "Comprovativo enviado com sucesso!", Toast.LENGTH_LONG).show()
                }.onFailure { err ->
                    Toast.makeText(context, err.message ?: "Erro ao enviar.", Toast.LENGTH_LONG).show()
                }
            }
        },
        enabled = !isSubmitting && receiptUri != null,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(if (isSubmitting) "A enviar..." else "Enviar Comprovativo")
    }
}

@Composable
private fun MenuMyAdsSection(
    myProducts: List<ProductEntity>,
    comunidadePosts: List<SocialFeedPostEntity> = emptyList(),
    mundoPosts: List<SocialFeedPostEntity> = emptyList(),
    initialTab: String = "MERCADO",
    walletBalanceKz: Long,
    isStoreAccount: Boolean = true,
    onProductClick: (String) -> Unit,
    onRenewProduct: (ProductEntity) -> Unit,
    onBoostItemWithWallet: (targetId: String, isProduct: Boolean, scope: String, days: Int, onResult: (Result<Unit>) -> Unit) -> Unit,
    onGoToWalletTopUp: () -> Unit,
) {
    if (myProducts.isEmpty() && comunidadePosts.isEmpty()) {
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("Ainda não tem publicações ativas.")
            }
        }
        return
    }

    myProducts.forEach { prod ->
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth().clickable { onProductClick(prod.id) },
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(prod.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                Text(FormatUtils.formatPrice(prod.priceKwanza, prod.priceOnRequest))
            }
        }
    }
}

@Composable
private fun MenuMostSearchedSection(
    demands: List<SearchDemandEntity>,
    sellerProvince: String? = null,
    isStoreAccount: Boolean = true,
    onPublishDemandClick: (String) -> Unit,
) {
    demands.take(10).forEach { demand ->
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth().clickable { onPublishDemandClick(demand.displayTerm) },
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(demand.displayTerm, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                Text("${demand.searchesCount} procuras em ${demand.province}")
            }
        }
    }
}