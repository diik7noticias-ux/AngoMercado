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
        onDone: (Result<Unit>) -> Unit,
    ) -> Unit,
    onVerifySellerRecovery: (suspend (String, String, String) -> Result<com.example.data.SellerRecoverySqlOutcome>)?,
    onSetSellerPin: (String, String, (Result<SellerProfileEntity>) -> Unit) -> Unit,
    onLoginSeller: (SellerProfileEntity) -> Unit,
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
    var currentSection by remember { mutableStateOf(MenuSection.HUB) }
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
        when (requestedSection) {
            "PROFILE" -> {
                if (sellerProfile == null) showAuthDialog = true
                else currentSection = MenuSection.PROFILE
                onConsumedRequestedSection()
            }
            "WALLET" -> {
                currentSection = MenuSection.WALLET
                onConsumedRequestedSection()
            }
            "WALLET_TOPUP" -> {
                currentSection = MenuSection.WALLET_TOPUP
                onConsumedRequestedSection()
            }
            "MY_ADS" -> {
                requestedAdsTab = if (sellerProfile?.isStoreAccount() == true) "MERCADO" else "COMUNIDADE"
                currentSection = MenuSection.MY_ADS
                onConsumedRequestedSection()
            }
            "MY_POSTS_MUNDO" -> {
                requestedAdsTab = "MUNDO"
                currentSection = MenuSection.MY_ADS
                onConsumedRequestedSection()
            }
            "MY_POSTS_COMUNIDADE" -> {
                requestedAdsTab = "COMUNIDADE"
                currentSection = MenuSection.MY_ADS
                onConsumedRequestedSection()
            }
            "MOST_SEARCHED", "B2B" -> {
                currentSection = MenuSection.MOST_SEARCHED
                onConsumedRequestedSection()
            }
            "SAVED", "SAVED_STATS" -> {
                currentSection = MenuSection.SAVED_STATS
                onConsumedRequestedSection()
            }
            "CONNECTIONS" -> {
                currentSection = MenuSection.CONNECTIONS
                onConsumedRequestedSection()
            }
            "SETTINGS" -> {
                currentSection = MenuSection.SETTINGS
                onConsumedRequestedSection()
            }
            "FEEDBACK" -> {
                feedbackInitialKind = FeedbackKind.SUGGESTION
                currentSection = MenuSection.FEEDBACK
                onConsumedRequestedSection()
            }
            "REPORT" -> {
                feedbackInitialKind = FeedbackKind.REPORT
                currentSection = MenuSection.FEEDBACK
                onConsumedRequestedSection()
            }
        }
    }

    LaunchedEffect(currentSection) {
        if (currentSection == MenuSection.WALLET || currentSection == MenuSection.WALLET_TOPUP) {
            onSyncReceipts()
        }
    }

    BackHandler(enabled = currentSection != MenuSection.HUB || onNavigateBack != null) {
        when (currentSection) {
            MenuSection.WALLET_TOPUP -> currentSection = MenuSection.WALLET
            MenuSection.BIOMETRIC_SETTINGS, MenuSection.PRIVACY -> currentSection = MenuSection.SETTINGS
            MenuSection.HUB -> onNavigateBack?.invoke()
            else -> currentSection = MenuSection.HUB
        }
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
                    if (currentSection != MenuSection.HUB || onNavigateBack != null) {
                        IconButton(
                            onClick = {
                                when (currentSection) {
                                    MenuSection.WALLET_TOPUP -> currentSection = MenuSection.WALLET
                                    MenuSection.BIOMETRIC_SETTINGS, MenuSection.PRIVACY -> currentSection = MenuSection.SETTINGS
                                    MenuSection.HUB -> onNavigateBack?.invoke()
                                    else -> currentSection = MenuSection.HUB
                                }
                            },
                            modifier = Modifier.testTag("menu_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Voltar",
                            )
                        }
                    }
                },
                actions = {
                    if (sellerProfile != null && currentSection == MenuSection.HUB) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .clickable { currentSection = MenuSection.WALLET },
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
                                else currentSection = MenuSection.PROFILE
                            },
                            onOpenWallet = {
                                if (sellerProfile == null) showAuthDialog = true
                                else currentSection = MenuSection.WALLET
                            },
                            onOpenMyAds = {
                                if (sellerProfile == null) showAuthDialog = true
                                else {
                                    requestedAdsTab = initialFeedContext
                                    currentSection = MenuSection.MY_ADS
                                }
                            },
                            onOpenAvatarViewer = {
                                if (sellerProfile != null) {
                                    showAvatarViewer = true
                                }
                            },
                            onOpenMostSearched = { currentSection = MenuSection.MOST_SEARCHED },
                            onOpenConnections = { currentSection = MenuSection.CONNECTIONS },
                            onOpenSavedStats = { currentSection = MenuSection.SAVED_STATS },
                            onOpenSuggestions = {
                                feedbackInitialKind = FeedbackKind.SUGGESTION
                                currentSection = MenuSection.FEEDBACK
                            },
                            onOpenReports = {
                                feedbackInitialKind = FeedbackKind.REPORT
                                currentSection = MenuSection.FEEDBACK
                            },
                            onOpenSettings = { currentSection = MenuSection.SETTINGS },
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
                                onOpenTopUp = { currentSection = MenuSection.WALLET_TOPUP },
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
                                            currentSection = MenuSection.WALLET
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
                                currentSection = if (sellerProfile?.isStoreAccount() == true) {
                                    MenuSection.WALLET_TOPUP
                                } else {
                                    MenuSection.WALLET
                                }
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
                            onOpenBiometricSettings = { currentSection = MenuSection.BIOMETRIC_SETTINGS },
                            onSelectThemeMode = onSelectThemeMode,
                            onSaveWellbeing = onSaveWellbeing,
                            onOpenProfileSecurity = onOpenVerifyAccount,
                            onOpenPrivacyPolicy = { currentSection = MenuSection.PRIVACY },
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

                Spacer(modifier = Modifier.height(20.dp))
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

    // Cabeçalho da Marca Konexão (10 toques rápidos abrem a Administração secreta)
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
    var boostTarget by remember { mutableStateOf<Triple<String, String, Boolean>?>(null) } // id, title, isProduct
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

    // 1. Balance Hero Card + Personal Account Number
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

            // Personal Account Number Row (copyable)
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
                    text = "Loja Oficial Verificada ✓ • Recebeu +300 DT de boas-vindas e pode carregar ou transferir DT.",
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
                        text = "Conta Pessoa (Membro): pode consultar o saldo, copiar o Nº de Conta para receber DT, convidar amigos (+100 DT) e impulsionar publicações. Carregamentos por comprovativo e transferências P2P são exclusivos para Lojas ou Empresas verificadas.",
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

    // 1.25 Invite Friends & Earn +100 DT (Available for BOTH Basic and Verified sellers)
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
                text = "Partilhe o seu código pessoal com outros vendedores. Quando um amigo criar uma nova conta (Básica ou Verificada) com o seu código, você ganha +${ProductRepository.REFERRAL_BONUS_DT} DT na carteira!",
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
                    val inviterRef = referralStats.referredBy.ifBlank { profile.referredBy }
                    if (inviterRef.isNotBlank()) {
                        Text(
                            text = "Convidado por: $inviterRef",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        clipboardManager.setText(AnnotatedString(displayAccount))
                        Toast.makeText(context, "Código de convite copiado: $displayAccount", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("wallet_referral_copy_button"),
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copiar Código", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                Button(
                    onClick = {
                        ShareHelper.shareInviteCode(context, profile.name, displayAccount)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("wallet_referral_share_button"),
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Convidar", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }

    // 1.5 Transfer DT Between Accounts (Verified Store Senders only)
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
                Text(
                    text = "Envie DT para qualquer vendedor (básico ou verificado) usando o Nº de Conta pessoal.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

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
                        modifier = Modifier
                            .weight(1f)
                            .testTag("wallet_transfer_account_input"),
                    )
                    OutlinedButton(
                        onClick = {
                            val acct = recipientAccountInput.trim()
                            if (acct.length < 4) {
                                Toast.makeText(context, "Informe o Nº de conta completo.", Toast.LENGTH_SHORT).show()
                                return@OutlinedButton
                            }
                            isLookingUpRecipient = true
                            onFindRecipientByAccount(acct) { res ->
                                isLookingUpRecipient = false
                                res.onSuccess { found ->
                                    checkedRecipient = found
                                    recipientLookupMessage = if (found != null) {
                                        "Destinatário: ${found.name} (${if (found.isVerifiedSeller()) "Verificado ✓" else "Básico"})"
                                    } else {
                                        "Nenhuma conta encontrada com o nº $acct."
                                    }
                                }.onFailure { err ->
                                    checkedRecipient = null
                                    recipientLookupMessage = err.message ?: "Erro ao verificar conta."
                                }
                            }
                        },
                        enabled = !isLookingUpRecipient && !isTransferring,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("wallet_check_recipient_button"),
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
                    placeholder = { Text("Ex: 100") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wallet_transfer_amount_input"),
                )

                OutlinedTextField(
                    value = transferNoteInput,
                    onValueChange = { transferNoteInput = it.take(80) },
                    label = { Text("Motivo / Nota (opcional)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wallet_transfer_note_input"),
                )

                Button(
                    onClick = {
                        val amt = transferAmountInput.toLongOrNull() ?: 0L
                        val acct = recipientAccountInput.trim().uppercase()
                        if (acct.length < 4) {
                            Toast.makeText(context, "Informe o Nº de conta de destino.", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        if (amt < ProductRepository.MIN_TRANSFER_DT) {
                            Toast.makeText(context, "O valor mínimo para transferência é ${ProductRepository.MIN_TRANSFER_DT} DT.", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        val executeTransfer = {
                            isTransferring = true
                            onTransferDt(acct, amt, transferNoteInput.trim()) { res ->
                                isTransferring = false
                                res.onSuccess { result ->
                                    recipientAccountInput = ""
                                    checkedRecipient = null
                                    recipientLookupMessage = null
                                    transferAmountInput = ""
                                    transferNoteInput = ""
                                    Toast.makeText(
                                        context,
                                        "Enviou ${FormatUtils.formatDt(amt)} para ${result.recipientName.ifBlank { acct }}!",
                                        Toast.LENGTH_LONG,
                                    ).show()
                                }.onFailure { err ->
                                    Toast.makeText(context, err.message ?: "Erro ao transferir DT.", Toast.LENGTH_LONG).show()
                                }
                            }
                        }
                        if (biometricTxRequired) {
                            autenticarBiometria(
                                title = "Confirmar Transferência P2P",
                                subtitle = "Autorize o envio de ${FormatUtils.formatDt(amt)} para $acct",
                            ) {
                                isBalanceUnlocked = true
                                executeTransfer()
                            }
                        } else {
                            executeTransfer()
                        }
                    },
                    enabled = !isTransferring && profile.walletBalanceKz >= ProductRepository.MIN_TRANSFER_DT,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("wallet_send_transfer_button"),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isTransferring) "A transferir..." else "Enviar DT")
                }
            }
        }
    }

    // 2. Acquire Plan using Wallet Balance (with clear explanation + confirmation/top-up pop-up)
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
                Icon(Icons.Outlined.WorkspacePremium, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = "Planos de Publicação",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            }

            val planActiveNow = profile.isPlanActive()
            val remDaysNow = profile.remainingDays()
            val activePlanLabel = when {
                !planActiveNow -> "Plano expirado • Ative um plano abaixo para voltar a publicar"
                profile.planType == SellerPlanType.MONTHLY -> "Ativo: Plano Mensal (faltam $remDaysNow dia${if (remDaysNow == 1) "" else "s"})"
                profile.planType == SellerPlanType.WEEKLY -> "Ativo: Plano Semanal (faltam $remDaysNow dia${if (remDaysNow == 1) "" else "s"})"
                profile.planType == SellerPlanType.DAILY -> "Ativo: Plano Diário (faltam $remDaysNow dia${if (remDaysNow == 1) "" else "s"})"
                else -> "Ativo: Teste Grátis (faltam $remDaysNow dia${if (remDaysNow == 1) "" else "s"})"
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = if (planActiveNow) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = activePlanLabel,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (planActiveNow) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onErrorContainer
                    },
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }

            Text(
                text = "Como funciona: a Carteira guarda o seu saldo em DT; o Plano é a assinatura necessária para continuar a publicar produtos após os 7 dias de Teste Grátis (Básico: até 3/dia • Verificado: até 5/dia). Ao adquirir, os novos dias somam-se ao seu prazo atual.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = { planPendingConfirmation = SellerPlanType.DAILY },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("wallet_buy_daily_button"),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Plano Diário", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                        Text("50 DT • 24 horas", style = MaterialTheme.typography.labelSmall)
                    }
                }

                OutlinedButton(
                    onClick = { planPendingConfirmation = SellerPlanType.WEEKLY },
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("wallet_buy_weekly_button"),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Plano Semanal", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                        Text("150 DT • 7 dias", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            Button(
                onClick = { planPendingConfirmation = SellerPlanType.MONTHLY },
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("wallet_buy_monthly_button"),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Plano Mensal (30 dias)", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    Text("450 DT • Melhor valor (15 DT/dia)", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }

    // 3. Boost Publications using Wallet Balance (50 DT/dia Local, 100 DT/dia Angola)
    val nonSponsoredAds = remember(myProducts) {
        myProducts.filter { !it.isSponsorActive() && !it.isExpired() }
    }
    val nonSponsoredPosts = remember(mySocialPosts) {
        mySocialPosts.filter { !it.isSponsorActive() && !it.isExpired() }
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
                Icon(Icons.Outlined.Bolt, contentDescription = null, tint = Color(0xFFD98218))
                Text(
                    text = "Impulsionar Publicações (desde 50 DT/dia)",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            }
            Text(
                text = "Destaque anúncios ou publicações no topo do feed ⚡: 50 DT/dia (Minha Região) ou 100 DT/dia (Todo o Angola).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (nonSponsoredAds.isEmpty() && nonSponsoredPosts.isEmpty()) {
                Text(
                    text = if (myProducts.isEmpty() && mySocialPosts.isEmpty()) {
                        "Ainda não tem publicações ativas para impulsionar."
                    } else {
                        "Todas as suas publicações ativas já estão em destaque!"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                nonSponsoredAds.take(4).forEach { prod ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = prod.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = FormatUtils.formatPrice(prod.priceKwanza, prod.priceOnRequest),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Button(
                                onClick = { boostTarget = Triple(prod.id, prod.title, true) },
                                enabled = profile.walletBalanceKz >= ProductRepository.SPONSOR_PRICE_12H_DT,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("wallet_sponsor_button_${prod.id}"),
                            ) {
                                Text("⚡ Impulsionar", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
                nonSponsoredPosts.take(4).forEach { post ->
                    val postTitle = post.title.ifBlank { post.description.take(45) }
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = postTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "Publicação • ${post.authorLocation}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Button(
                                onClick = { boostTarget = Triple(post.id, postTitle, false) },
                                enabled = profile.walletBalanceKz >= ProductRepository.SPONSOR_PRICE_12H_DT,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("wallet_boost_post_${post.id}"),
                            ) {
                                Text("⚡ Impulsionar", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }

    // 4. Pending Top-Up Receipts & Transaction History
    if (myWalletReceipts.isNotEmpty()) {
        Text(
            text = "Pedidos de Carregamento",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        )
        myWalletReceipts.take(6).forEach { rec ->
            val statusColor = when (rec.status) {
                ReceiptStatus.APPROVED -> Color(0xFF2E7D32)
                ReceiptStatus.REJECTED -> MaterialTheme.colorScheme.error
                else -> Color(0xFFD98218)
            }
            val statusLabel = when (rec.status) {
                ReceiptStatus.APPROVED -> "Confirmado"
                ReceiptStatus.REJECTED -> "Rejeitado"
                else -> "Em análise"
            }
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        val amountText = if (rec.amountKz > 0L) FormatUtils.formatDt(rec.amountKz) else "Valor a confirmar no Admin"
                        Text(
                            text = "$amountText • Titular: ${rec.payerName.ifBlank { rec.sellerName }}",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        val aiBadge = when (rec.aiRiskLevel) {
                            ReceiptAiRisk.LOW -> "IA ✓"
                            ReceiptAiRisk.MEDIUM -> "IA Atenção"
                            ReceiptAiRisk.HIGH -> "IA Risco Alto"
                            else -> "Conferência Admin"
                        }
                        Text(
                            text = "Op. ${rec.transactionRef} • $aiBadge • ${FormatUtils.formatDate(rec.createdAt)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (rec.status == ReceiptStatus.REJECTED && rec.rejectionReason.isNotBlank()) {
                            Text(
                                text = "Motivo: ${rec.rejectionReason}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = statusColor.copy(alpha = 0.14f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            if (rec.status == ReceiptStatus.PENDING) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = statusColor,
                                    modifier = Modifier.size(12.dp),
                                )
                            }
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = statusColor,
                            )
                        }
                    }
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
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clickable { isTransactionsExpanded = !isTransactionsExpanded }
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag("wallet_movements_toggle"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Column {
                        Text(
                            text = "Movimentos da Carteira (${walletTransactions.size})",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                        Text(
                            text = if (isTransactionsExpanded) {
                                "Toque para recolher o histórico"
                            } else {
                                "Toque para ver todas as entradas e saídas"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Icon(
                    imageVector = if (isTransactionsExpanded) {
                        Icons.Outlined.KeyboardArrowUp
                    } else {
                        Icons.Outlined.KeyboardArrowDown
                    },
                    contentDescription = if (isTransactionsExpanded) "Recolher movimentos" else "Expandir movimentos",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            AnimatedVisibility(
                visible = isTransactionsExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    if (walletTransactions.isEmpty()) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Ainda não tem movimentos registados na sua carteira. Os carregamentos, compras de planos e patrocínios aparecerão aqui.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                    } else {
                        walletTransactions.forEach { tx ->
                            val isCredit = tx.type == WalletTxType.TOPUP ||
                                tx.type == WalletTxType.BONUS ||
                                tx.type == WalletTxType.REFERRAL_BONUS ||
                                tx.type == WalletTxType.TRANSFER_IN ||
                                tx.amountKz > 0L
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = tx.description,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            )
                                            if (tx.syncStatus == "PENDING" || tx.syncStatus == "PENDING_SYNC") {
                                                Surface(
                                                    shape = RoundedCornerShape(4.dp),
                                                    color = Color(0xFFD97706).copy(alpha = 0.2f),
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.Schedule,
                                                            contentDescription = "Processando...",
                                                            tint = Color(0xFFD97706),
                                                            modifier = Modifier.size(11.dp),
                                                        )
                                                        Text(
                                                            text = "Processando...",
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.Bold,
                                                            ),
                                                            color = Color(0xFFD97706),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        Text(
                                            text = FormatUtils.formatDate(tx.createdAt),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Text(
                                        text = (if (isCredit) "+" else "") + FormatUtils.formatDt(tx.amountKz),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isCredit) Color(0xFF2E7D32) else MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    planPendingConfirmation?.let { planType ->
        val planLabel = ProductRepository.planLabel(planType)
        val costDt = ProductRepository.planCostDt(planType)
        val hasEnough = profile.walletBalanceKz >= costDt
        val missingDt = (costDt - profile.walletBalanceKz).coerceAtLeast(0L)
        val remainingAfter = (profile.walletBalanceKz - costDt).coerceAtLeast(0L)

        AlertDialog(
            onDismissRequest = { planPendingConfirmation = null },
            title = {
                Text(
                    if (hasEnough) "Confirmar Aquisição do Plano" else "Saldo Insuficiente",
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (hasEnough) {
                        Text(
                            text = "Está prestes a ativar o $planLabel com o saldo da sua carteira.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "Será descontado: -${FormatUtils.formatDt(costDt)}",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.error,
                                )
                                Text(
                                    text = "Saldo atual: ${FormatUtils.formatDt(profile.walletBalanceKz)}",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                Text(
                                    text = "Saldo após confirmação: ${FormatUtils.formatDt(remainingAfter)}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color(0xFF2E7D32),
                                )
                            }
                        }
                        Text(
                            text = "Os dias do plano somam-se automaticamente ao seu prazo ativo e permitem continuar a publicar na vitrine.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Text(
                            text = "Não tem DT suficiente na sua carteira para adquirir o $planLabel.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "Valor do plano: ${FormatUtils.formatDt(costDt)}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                )
                                Text(
                                    text = "Seu saldo atual: ${FormatUtils.formatDt(profile.walletBalanceKz)}",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                Text(
                                    text = "Faltam: ${FormatUtils.formatDt(missingDt)}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                        if (!canTopUpAndTransfer) {
                            Text(
                                text = if (!isStore) {
                                    "Pode receber DT de uma Loja ou Empresa verificada ou convidar amigos (+100 DT)."
                                } else {
                                    "Para carregar diretamente com comprovativo, verifique primeiro o seu BI ou receba DT de uma conta verificada."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                if (hasEnough) {
                    Button(
                        onClick = {
                            planPendingConfirmation = null
                            onPurchasePlanWithWallet(planType) { res ->
                                res.onSuccess {
                                    Toast.makeText(context, "$planLabel ativado!", Toast.LENGTH_SHORT).show()
                                }.onFailure { err ->
                                    Toast.makeText(context, err.message ?: "Erro ao ativar plano.", Toast.LENGTH_LONG).show()
                                }
                            }
                        },
                        modifier = Modifier.testTag("wallet_confirm_plan_purchase_button"),
                    ) {
                        Text("Confirmar (-${FormatUtils.formatDt(costDt)})")
                    }
                } else if (canTopUpAndTransfer) {
                    Button(
                        onClick = {
                            planPendingConfirmation = null
                            onOpenTopUp()
                        },
                        modifier = Modifier.testTag("wallet_insufficient_topup_button"),
                    ) {
                        Text("Carregar Carteira")
                    }
                } else if (isStore) {
                    Button(
                        onClick = {
                            planPendingConfirmation = null
                            onOpenVerifyAccount()
                        },
                        modifier = Modifier.testTag("wallet_insufficient_topup_button"),
                    ) {
                        Text("Verificar Conta")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { planPendingConfirmation = null }) {
                    Text(if (hasEnough) "Cancelar" else "Fechar")
                }
            },
        )
    }

    boostTarget?.let { (targetId, targetTitle, isProduct) ->
        BoostItemDialog(
            itemTitle = targetTitle,
            walletBalanceDt = profile.walletBalanceKz,
            onDismiss = { boostTarget = null },
            onConfirmBoost = { scope, days ->
                onBoostItemWithWallet(targetId, isProduct, scope, days) { res ->
                    res.onSuccess {
                        Toast.makeText(context, "\"$targetTitle\" impulsionado por ${days}d! ⚡", Toast.LENGTH_LONG).show()
                    }.onFailure { err ->
                        Toast.makeText(context, err.message ?: "Erro ao impulsionar.", Toast.LENGTH_LONG).show()
                    }
                }
                boostTarget = null
            },
        )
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
            .border(1.dp, amber.copy(alpha = 0.4f), MaterialTheme.shapes.large)
            .testTag("wallet_pending_analysis_banner"),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CircularProgressIndicator(
                strokeWidth = 2.5.dp,
                color = amber,
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = if (pendingCount == 1) "Comprovativo Em análise" else "$pendingCount comprovativos Em análise",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = amber,
                    )
                }
                val detail = latestReceipt?.let { rec ->
                    val valTxt = if (rec.amountKz > 0L) FormatUtils.formatDt(rec.amountKz) else "valor a confirmar"
                    "Op. ${rec.transactionRef} ($valTxt) • Atualiza automaticamente após confirmação."
                } ?: "O saldo será atualizado automaticamente após confirmação."
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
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

    if (!profile.isStoreAccount() || !profile.isVerifiedSeller()) {
        val displayAccount = profile.accountNumber.ifBlank { profile.deviceId }
        val isStore = profile.isStoreAccount()
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                    )
                    Text(
                        text = if (!isStore) {
                            "Carregamento Exclusivo para Lojas"
                        } else {
                            "Carregamento Exclusivo a Verificados"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                }
                Text(
                    text = if (!isStore) {
                        "Contas do tipo Pessoa (Membro) não efetuam carregamentos por comprovativo. Pode receber DT de uma Loja ou Empresa verificada no seu Nº de Conta: $displayAccount"
                    } else {
                        "Apenas Lojas ou Empresas com BI verificado podem carregar a carteira via comprovativo bancário. Verifique a sua conta agora ou receba DT no seu Nº de Conta: $displayAccount"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
                OutlinedButton(
                    onClick = {
                        clipboardManager.setText(AnnotatedString(displayAccount))
                        Toast.makeText(context, "Nº de conta copiado: $displayAccount", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copiar Meu Nº de Conta ($displayAccount)")
                }
                if (isStore) {
                    Button(
                        onClick = onOpenVerifyAccount,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("topup_verify_account_button"),
                    ) {
                        Icon(Icons.Outlined.Badge, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Verificar BI Agora (+300 DT)")
                    }
                }
            }
        }
        return
    }

    var receiptUri by remember { mutableStateOf<Uri?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    var pendingNotificationSubmitUri by remember { mutableStateOf<Uri?>(null) }

    fun submitReceiptNow(uri: Uri) {
        isSubmitting = true
        onSubmitWalletTopUp(uri) { res ->
            isSubmitting = false
            res.onSuccess { rec ->
                receiptUri = null
                val amountInfo = if (rec.amountKz > 0L) " (${FormatUtils.formatDt(rec.amountKz)})" else ""
                Toast.makeText(
                    context,
                    "Comprovativo enviado$amountInfo! Em análise.",
                    Toast.LENGTH_LONG,
                ).show()
            }.onFailure { err ->
                Toast.makeText(context, err.message ?: "Erro ao enviar comprovativo.", Toast.LENGTH_LONG).show()
            }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ ->
        val queued = pendingNotificationSubmitUri
        pendingNotificationSubmitUri = null
        if (queued != null) {
            submitReceiptNow(queued)
        }
    }

    val pickReceiptLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri -> if (uri != null) receiptUri = uri }

    val expressVal = adminConfig?.paymentExpressPhone ?: "923 000 000"
    val ibanVal = adminConfig?.paymentIban ?: "AO06 0000 0000 0000 0000 0000 0"
    val beneficiaryVal = adminConfig?.paymentBeneficiary ?: "Konexão Administração"

    val myTopUpReceipts = remember(receipts, profile.deviceId) {
        receipts.filter {
            it.planType == SellerPlanType.WALLET_TOPUP &&
                (it.deviceId.isBlank() || it.deviceId == profile.deviceId)
        }
    }
    val pendingTopUps = remember(myTopUpReceipts) {
        myTopUpReceipts.filter { it.status == ReceiptStatus.PENDING }
    }

    if (pendingTopUps.isNotEmpty()) {
        WalletPendingAnalysisBanner(
            pendingCount = pendingTopUps.size,
            latestReceipt = pendingTopUps.firstOrNull(),
        )
    }

    // Step 1: Copyable Express Number, IBAN, and Titular
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "1. Dados para transferência",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
            ) {
                Text(
                    text = "Valor mínimo: ${ProductRepository.MIN_TOPUP_DT} DT  •  1 DT = 1 Kwanza",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }

            // Copyable Express
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Número Express",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = expressVal,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }
                OutlinedButton(
                    onClick = {
                        clipboardManager.setText(AnnotatedString(expressVal))
                        Toast.makeText(context, "Número Express copiado!", Toast.LENGTH_SHORT).show()
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("topup_copy_express_button"),
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = "Copiar Express", modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Copiar", style = MaterialTheme.typography.labelMedium)
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            // Copyable IBAN
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "IBAN",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = ibanVal,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }
                OutlinedButton(
                    onClick = {
                        clipboardManager.setText(AnnotatedString(ibanVal))
                        Toast.makeText(context, "IBAN copiado!", Toast.LENGTH_SHORT).show()
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("topup_copy_iban_button"),
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = "Copiar IBAN", modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Copiar", style = MaterialTheme.typography.labelMedium)
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            Column {
                Text(
                    text = "Titular",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = beneficiaryVal,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                )
            }
        }
    }

    // Step 2: Espaço para carregar o comprovativo
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large)
            .clip(MaterialTheme.shapes.large)
            .clickable {
                pickReceiptLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            }
            .testTag("topup_pick_receipt_button"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (receiptUri != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context).data(receiptUri).build(),
                    contentDescription = "Comprovativo selecionado",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(MaterialTheme.shapes.medium),
                )
                Text(
                    text = "Comprovativo carregado ✓ (toque para trocar)",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFF2E7D32),
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.UploadFile,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp),
                )
                Text(
                    text = "2. Carregar o Comprovativo",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "Toque aqui para selecionar a captura ou foto do comprovativo",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    // Step 3: Botão Enviar Comprovativo abaixo
    Button(
        onClick = {
            val uri = receiptUri
            if (uri == null) {
                Toast.makeText(context, "Carregue a imagem do comprovativo primeiro.", Toast.LENGTH_SHORT).show()
                return@Button
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !LocalNotificationHelper.hasNotificationPermission(context)
            ) {
                pendingNotificationSubmitUri = uri
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                submitReceiptNow(uri)
            }
        },
        enabled = !isSubmitting,
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("topup_submit_receipt_button"),
    ) {
        Icon(Icons.Outlined.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(if (isSubmitting) "A analisar e enviar..." else "Enviar o Comprovativo")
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
    val context = LocalContext.current
    var boostTarget by remember { mutableStateOf<Triple<String, String, Boolean>?>(null) } // id, title, isProduct
    val defaultTab = if (!isStoreAccount && initialTab == "MERCADO") "COMUNIDADE" else initialTab
    var selectedTab by remember(defaultTab) { mutableStateOf(defaultTab) }

    val availableTabs = if (isStoreAccount) {
        listOf(
            "MERCADO" to "Mercado (${myProducts.size})",
            "COMUNIDADE" to "Comunidade (${comunidadePosts.size})",
            "MUNDO" to "Mundo (${mundoPosts.size})",
        )
    } else {
        listOf(
            "COMUNIDADE" to "Minhas Publicações (${comunidadePosts.size})",
        )
    }

    if (availableTabs.size > 1) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            availableTabs.forEach { (tabKey, tabLabel) ->
                val active = selectedTab == tabKey
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { selectedTab = tabKey },
                ) {
                    Text(
                        text = tabLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }

    if (selectedTab != "MERCADO") {
        val targetPosts = if (selectedTab == "MUNDO") mundoPosts else comunidadePosts
        if (targetPosts.isEmpty()) {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (selectedTab == "MUNDO") "Sem publicações no Mundo" else "Sem publicações ainda",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = "Toque em + Publicar para partilhar conteúdo na Konexão.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            targetPosts.forEach { post ->
                val postSponsorActive = post.isSponsorActive()
                val postExpired = post.isExpired()
                val postTitle = post.title.ifBlank { post.description.take(45) }
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = postTitle,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (postSponsorActive) {
                                val remH = post.remainingSponsorHours()
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color(0xFFD98218).copy(alpha = 0.16f),
                                ) {
                                    Text(
                                        text = if (remH > 0) "⚡ Destaque (${remH}h)" else "⚡ Em Destaque",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFFB26309),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            } else if (postExpired) {
                                Text(
                                    text = "Expirado",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                        Text(
                            text = "${post.authorName} • ${post.authorLocation} • ❤️ ${post.likesCount} • 💬 ${post.commentsCount} • 👁 ${post.viewsCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = post.description,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!postExpired && !postSponsorActive) {
                            Button(
                                onClick = {
                                    if (walletBalanceKz < ProductRepository.SPONSOR_PRICE_12H_DT) {
                                        Toast.makeText(
                                            context,
                                            "Precisa de pelo menos ${ProductRepository.SPONSOR_PRICE_12H_DT} DT para impulsionar.",
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                        onGoToWalletTopUp()
                                    } else {
                                        boostTarget = Triple(post.id, postTitle, false)
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("boost_post_button_${post.id}"),
                            ) {
                                Text("⚡ Impulsionar (DT)")
                            }
                        }
                    }
                }
            }
        }
        boostTarget?.let { (targetId, targetTitle, isProduct) ->
            BoostItemDialog(
                itemTitle = targetTitle,
                walletBalanceDt = walletBalanceKz,
                onDismiss = { boostTarget = null },
                onConfirmBoost = { scope, days ->
                    onBoostItemWithWallet(targetId, isProduct, scope, days) { res ->
                        res.onSuccess {
                            Toast.makeText(context, "Publicação impulsionada por ${days}d! ⚡", Toast.LENGTH_SHORT).show()
                        }.onFailure { err ->
                            Toast.makeText(context, err.message ?: "Erro ao impulsionar.", Toast.LENGTH_LONG).show()
                        }
                    }
                    boostTarget = null
                },
            )
        }
        return
    }

    if (myProducts.isEmpty()) {
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "Ainda não tem anúncios publicados",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    text = "Toque em Publicar na barra inferior para colocar os seus produtos na vitrine.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        return
    }

    val totalLikesAll = remember(myProducts) { myProducts.sumOf { it.likesCount } }
    val totalFiresAll = remember(myProducts) { myProducts.sumOf { it.firesCount } }
    val totalReactionsAll = totalLikesAll + totalFiresAll
    val totalCommentsAll = remember(myProducts) { myProducts.sumOf { it.commentsCount } }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f), MaterialTheme.shapes.large)
            .testTag("my_ads_summary_stats_card"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "Resumo Geral (${myProducts.size} anúncio${if (myProducts.size == 1) "" else "s"})",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
                text = "Reações totais: $totalReactionsAll (❤️ $totalLikesAll Curtidas • 🔥 $totalFiresAll Recomendações) • 💬 $totalCommentsAll Comentários",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }

    myProducts.forEach { prod ->
        val expired = prod.isExpired()
        val sponsorActive = prod.isSponsorActive()
        val totalReactions = prod.likesCount + prod.firesCount
        val hasEngagement = totalReactions > 0 || prod.commentsCount > 0

        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = prod.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${FormatUtils.formatPrice(prod.priceKwanza, prod.priceOnRequest)} • ${if (expired) "Expirado" else "${prod.remainingHours()}h restantes"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (expired) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (sponsorActive) {
                        val remH = prod.remainingSponsorHours()
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xFFD98218).copy(alpha = 0.16f),
                        ) {
                            Text(
                                text = if (remH > 0) "Destaque 🔥 (${remH}h)" else "Em Destaque 🔥",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFFB26309),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                // Estatísticas enumeradas de Reações, Comentários e Tipos de Reação
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (hasEngagement) {
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            if (hasEngagement) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                            else MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(12.dp),
                        )
                        .testTag("my_ad_stats_${prod.id}"),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Estatísticas do Anúncio",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (hasEngagement) "Com interações" else "Sem interações ainda",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (hasEngagement) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.weight(1f),
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                                    Text(
                                        text = "1. Reações totais",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = "$totalReactions",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.weight(1f),
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                                    Text(
                                        text = "2. Comentários",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = "💬 ${prod.commentsCount}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }

                        Text(
                            text = "3. Por tipo de reação:",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    text = "❤️ Curtidas: ${prod.likesCount}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (prod.likesCount > 0) Color(0xFFD32F2F) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    text = "🔥 Recomendações: ${prod.firesCount}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (prod.firesCount > 0) Color(0xFFD98218) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                )
                            }
                        }

                        // 4. Alcances Totais
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Visibility,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "Alcances Totais:",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    text = "${prod.viewsCount} alcances",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }

                        // 5. Alcances por Região (Distribuição Geográfica)
                        val regionalStats = remember(prod.regionReachJson) { prod.topReachRegions() }
                        val maxRegionCount = remember(regionalStats) { regionalStats.firstOrNull()?.second ?: 1 }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "5. Alcances por Região:",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (regionalStats.isEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = "Sem dados regionais ainda (os alcances acumulam conforme pessoas de várias províncias interagem com o anúncio).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(8.dp),
                                    )
                                }
                            } else {
                                regionalStats.forEachIndexed { idx, (region, count) ->
                                    val isTopRegion = idx == 0
                                    val fraction = (count.toFloat() / maxRegionCount.toFloat()).coerceIn(0.05f, 1f)
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isTopRegion) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = if (isTopRegion) "🏆 $region (#1 Mais Alcance)" else region,
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (isTopRegion) FontWeight.Bold else FontWeight.Medium),
                                                    color = if (isTopRegion) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                                )
                                                Text(
                                                    text = "$count alcances",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = if (isTopRegion) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            LinearProgressIndicator(
                                                progress = { fraction },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(6.dp)
                                                    .clip(RoundedCornerShape(3.dp)),
                                                color = if (isTopRegion) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { onProductClick(prod.id) },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize(),
                    ) {
                        Text("Abrir")
                    }
                    if (expired) {
                        OutlinedButton(
                            onClick = { onRenewProduct(prod) },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize(),
                        ) {
                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Renovar 48h")
                        }
                    } else if (!sponsorActive) {
                        Button(
                            onClick = {
                                if (walletBalanceKz < ProductRepository.SPONSOR_PRICE_12H_DT) {
                                    Toast.makeText(
                                        context,
                                        "Precisa de pelo menos ${ProductRepository.SPONSOR_PRICE_12H_DT} DT na carteira para impulsionar.",
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                    onGoToWalletTopUp()
                                } else {
                                    boostTarget = Triple(prod.id, prod.title, true)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("boost_product_button_${prod.id}"),
                        ) {
                            Text("⚡ Impulsionar (DT)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }

    boostTarget?.let { (targetId, targetTitle, isProduct) ->
        BoostItemDialog(
            itemTitle = targetTitle,
            walletBalanceDt = walletBalanceKz,
            onDismiss = { boostTarget = null },
            onConfirmBoost = { scope, days ->
                onBoostItemWithWallet(targetId, isProduct, scope, days) { res ->
                    res.onSuccess {
                        Toast.makeText(context, "Impulsionado com sucesso por ${days}d! ⚡", Toast.LENGTH_SHORT).show()
                    }.onFailure { err ->
                        Toast.makeText(context, err.message ?: "Erro ao impulsionar.", Toast.LENGTH_LONG).show()
                    }
                }
                boostTarget = null
            },
        )
    }
}

@Composable
private fun BoostItemDialog(
    itemTitle: String,
    walletBalanceDt: Long,
    onDismiss: () -> Unit,
    onConfirmBoost: (scope: String, days: Int) -> Unit,
) {
    var selectedScope by remember { mutableStateOf(SponsorScope.LOCAL) }
    var selectedDays by remember { mutableIntStateOf(1) }

    val dailyRate = if (selectedScope == SponsorScope.NATIONAL) {
        ProductRepository.SPONSOR_PRICE_1D_DT
    } else {
        ProductRepository.SPONSOR_PRICE_12H_DT
    }
    val totalCost = dailyRate * selectedDays
    val canAfford = walletBalanceDt >= totalCost

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("⚡ Impulsionar Publicação") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Destaque \"$itemTitle\" no topo do feed da Konexão:",
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Text(
                    text = "1. Alcance do Impulso:",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                )
                listOf(
                    SponsorScope.LOCAL to "Apenas Minha Região (50 DT / dia)",
                    SponsorScope.NATIONAL to "Todo o Angola (100 DT / dia)",
                ).forEach { (scopeKey, label) ->
                    val selected = selectedScope == scopeKey
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                shape = MaterialTheme.shapes.medium,
                            )
                            .clip(MaterialTheme.shapes.medium)
                            .clickable { selectedScope = scopeKey }
                            .testTag("boost_scope_$scopeKey"),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }

                Text(
                    text = "2. Duração (dias):",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(1, 3, 7).forEach { days ->
                        val selected = selectedDays == days
                        FilterChip(
                            selected = selected,
                            onClick = { selectedDays = days },
                            label = { Text("${days}d (${FormatUtils.formatDt(dailyRate * days)})") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("boost_days_$days"),
                        )
                    }
                }

                if (!canAfford) {
                    Text(
                        text = "Saldo insuficiente (${FormatUtils.formatDt(walletBalanceDt)} disponível).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmBoost(selectedScope, selectedDays) },
                enabled = canAfford,
                modifier = Modifier.testTag("boost_confirm_button"),
            ) {
                Text("Impulsionar (${FormatUtils.formatDt(totalCost)})")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        },
    )
}

@Composable
private fun MenuMostSearchedSection(
    demands: List<SearchDemandEntity>,
    sellerProvince: String? = null,
    isStoreAccount: Boolean = true,
    onPublishDemandClick: (String) -> Unit,
) {
    if (!isStoreAccount) {
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "Painel B2B exclusivo para Lojas e Empresas",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    text = "Contas Loja ou Empresa têm acesso às tendências de procura na sua província para publicar o que os clientes procuram.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        return
    }

    val defaultProvince = sellerProvince?.takeIf { it.isNotBlank() } ?: "Todas"
    var selectedProvinceFilter by remember(defaultProvince) { mutableStateOf(defaultProvince) }

    val availableProvinces = remember(demands, defaultProvince) {
        buildList {
            if (defaultProvince != "Todas") add(defaultProvince)
            add("Todas")
            demands.map { it.province }
                .filter { it.isNotBlank() && it != "Todas" && it != defaultProvince }
                .distinct()
                .sorted()
                .forEach { add(it) }
        }
    }

    val filteredTop10 = remember(demands, selectedProvinceFilter) {
        demands
            .filter { demand ->
                selectedProvinceFilter == "Todas" ||
                    demand.province.equals(selectedProvinceFilter, ignoreCase = true) ||
                    demand.province == "Todas"
            }
            .sortedByDescending { it.searchesCount }
            .take(10)
    }

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        items(availableProvinces) { prov ->
            FilterChip(
                selected = selectedProvinceFilter == prov,
                onClick = { selectedProvinceFilter = prov },
                label = { Text(if (prov == "Todas") "Todas (Angola)" else prov) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
        }
    }

    if (filteredTop10.isEmpty()) {
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = if (selectedProvinceFilter == "Todas") {
                        "Ainda sem procuras registadas"
                    } else {
                        "Sem procuras registadas em $selectedProvinceFilter"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    text = "Quando os clientes pesquisarem produtos ou serviços que ainda não existem na região, o Top 10 aparece aqui!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        return
    }

    Text(
        text = "Top 10 procuras em ${if (selectedProvinceFilter == "Todas") "toda Angola" else selectedProvinceFilter}. Aproveite a oportunidade:",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    filteredTop10.forEach { demand ->
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large)
                .clip(MaterialTheme.shapes.large)
                .clickable { onPublishDemandClick(demand.displayTerm) },
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = demand.displayTerm,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${demand.searchesCount} procura${if (demand.searchesCount > 1) "s" else ""} • ${if (demand.province == "Todas") "Toda Angola" else demand.province}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Button(
                    onClick = { onPublishDemandClick(demand.displayTerm) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize(),
                ) {
                    Text("Criar Anúncio para esta Procura")
                }
            }
        }
    }
}
