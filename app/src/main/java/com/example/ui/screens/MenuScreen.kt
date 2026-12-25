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
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.outlined.Language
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.AdminConfigEntity
import com.example.data.AngolaGeography
import com.example.data.AppThemePalette
import com.example.data.BiVerificationStatus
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
import com.example.data.SellerProfileExtras
import com.example.data.SellerProfileExtrasStore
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
import com.example.ui.components.ProfileOverviewCard
import com.example.ui.components.SellerAuthDialog
import com.example.ui.components.UnifiedMyAdsSection
import com.example.ui.components.UnifiedWalletBody
import com.example.ui.components.WalletTopUpSection
import com.example.i18n.AppI18n
import com.example.i18n.AppLanguage
import com.example.i18n.tr
import com.example.i18n.trBadge
import com.example.i18n.trFormat
import com.example.ui.theme.iosTabular
import com.example.util.FormatUtils
import com.example.util.InputSanitizer
import java.io.File

private enum class MenuSection {
    HUB,
    PROFILE,
    PROFILE_FREE_EDIT,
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
    onCheckRecoveryCode: (suspend (String, String) -> Result<com.example.data.SellerRecoverySqlOutcome>)? = null,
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
    onRenewSocialPost: (SocialFeedPostEntity) -> Unit = {},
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
    appColorTheme: String = AppThemePalette.SOLAR,
    currentLanguage: String = AppLanguage.PT,
    wellbeingDailyLimit: Int = 60,
    wellbeingPauseMinutes: Int = 20,
    biometricTxRequired: Boolean = false,
    onToggleBiometricTx: (Boolean) -> Unit = {},
    onSelectThemeMode: (String) -> Unit = {},
    onOpenThemePicker: () -> Unit = {},
    onOpenLanguage: () -> Unit = {},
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
    onUpdateSellerBio: ((String, (Result<Unit>) -> Unit) -> Unit)? = null,
    onUpdateSellerMaritalStatus: ((String, (Result<Unit>) -> Unit) -> Unit)? = null,
    onSubmitBi: ((biNumber: String, frontUri: Uri, backUri: Uri, selfieUri: Uri, onResult: (Result<Unit>) -> Unit) -> Unit)? = null,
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
                "PROFILE_FREE_EDIT" -> MenuSection.PROFILE_FREE_EDIT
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
                    Toast.makeText(context, AppI18n.get("Foto de perfil atualizada!"), Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    Toast.makeText(
                        context,
                        err.message?.let { AppI18n.translateDynamic(it) } ?: AppI18n.get("Erro ao atualizar foto."),
                        Toast.LENGTH_SHORT,
                    ).show()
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
            Toast.makeText(context, AppI18n.get("Permissão de câmara necessária."), Toast.LENGTH_SHORT).show()
        }
    }

    val pickAvatarLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            onUpdateBasicAvatar?.invoke(uri) { res ->
                res.onSuccess {
                    Toast.makeText(context, AppI18n.get("Foto de perfil atualizada!"), Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    Toast.makeText(
                        context,
                        err.message?.let { AppI18n.translateDynamic(it) } ?: AppI18n.get("Erro ao atualizar foto."),
                        Toast.LENGTH_SHORT,
                    ).show()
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
                "PROFILE_FREE_EDIT" -> {
                    if (sellerProfile == null) {
                        showAuthDialog = true
                        null
                    } else {
                        MenuSection.PROFILE_FREE_EDIT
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

    val topBarTitle = tr(
        when (currentSection) {
            MenuSection.HUB -> "Menu Konexão"
            MenuSection.PROFILE -> "Meu Perfil"
            MenuSection.PROFILE_FREE_EDIT -> "Perfil • Edição Livre (30d)"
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
        },
    )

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
                            contentDescription = tr("Voltar"),
                        )
                    }
                },
                actions = {
                    if (currentSection == MenuSection.PROFILE) {
                        IconButton(
                            onClick = { navigateSubSection(MenuSection.PROFILE_FREE_EDIT) },
                            modifier = Modifier.testTag("menu_profile_free_edit_lock_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = tr("Edição Livre (Regra 30 dias)"),
                            )
                        }
                    } else if (currentSection == MenuSection.PROFILE_FREE_EDIT) {
                        IconButton(
                            onClick = { navigateSubSection(MenuSection.SETTINGS) },
                            modifier = Modifier.testTag("menu_profile_hub_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = tr("Abrir Configurações"),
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
                                    contentDescription = tr("Saldo da Carteira"),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = if (biometricTxRequired) "•••• DT" else FormatUtils.formatDt(sellerProfile.walletBalanceKz),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold).iosTabular(),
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
                            currentLanguage = currentLanguage,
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
                                else navigateToSectionFromHub(MenuSection.PROFILE_FREE_EDIT)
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
                            onOpenLanguage = onOpenLanguage,
                            onOpenSettings = { navigateToSectionFromHub(MenuSection.SETTINGS) },
                            onOpenAdmin = onOpenAdmin,
                            onLogout = {
                                onLogoutSeller()
                                Toast.makeText(context, AppI18n.get("Sessão terminada."), Toast.LENGTH_SHORT).show()
                            },
                        )
                    }

                    MenuSection.PROFILE -> {
                        if (sellerProfile != null) {
                            ProfileOverviewCard(
                                sellerProfile = sellerProfile,
                                repository = repository,
                                onCreateTempCameraImageUri = onCreateTempCameraImageUri,
                                onUpdateBasicAvatar = onUpdateBasicAvatar,
                                onUpdateSellerBio = onUpdateSellerBio,
                                onUpdateSellerMaritalStatus = onUpdateSellerMaritalStatus,
                                onSubmitBi = onSubmitBi,
                                onOpenVerifyAccount = onOpenVerifyAccount,
                            )
                            Card(
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.large)
                                    .clickable { navigateSubSection(MenuSection.PROFILE_FREE_EDIT) }
                                    .testTag("profile_free_edit_entry_card"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Lock,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = tr("Edição Livre do Perfil (Regra 30 dias)"),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        )
                                        Text(
                                            text = if (sellerProfile.canEditSensitiveInfo()) {
                                                tr("Alterar nome, número, localização e todos os dados.")
                                            } else {
                                                trFormat("Faltam %d dia(s) para alterar número e localização.", sellerProfile.daysUntilNextSensitiveEdit())
                                            },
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
                    }

                    MenuSection.PROFILE_FREE_EDIT -> {
                        if (sellerProfile != null) {
                            MenuProfileSection(
                                profile = sellerProfile,
                                repository = repository,
                                canEditAvatar = onUpdateBasicAvatar != null,
                                onOpenAvatarViewer = { showAvatarViewer = true },
                                onOpenVerifyAccount = onOpenVerifyAccount,
                                onUpdateSellerBio = onUpdateSellerBio,
                                onUpdateSellerMaritalStatus = onUpdateSellerMaritalStatus,
                                onUpdateSensitiveProfile = onUpdateSensitiveProfile,
                            )
                        }
                    }

                    MenuSection.WALLET -> {
                        if (sellerProfile != null) {
                            UnifiedWalletBody(
                                profile = sellerProfile,
                                adminConfig = adminConfig,
                                receipts = receipts,
                                walletTransactions = walletTransactions,
                                biometricTxRequired = biometricTxRequired,
                                onSyncReceipts = onSyncReceipts,
                                onOpenTopUp = { navigateSubSection(MenuSection.WALLET_TOPUP) },
                                onSubmitWalletTopUp = onSubmitWalletTopUp,
                                onFindRecipientByAccount = onFindRecipientByAccount,
                                onTransferDt = onTransferDt,
                                onGetReferralStats = onGetReferralStats,
                                onOpenVerifyAccount = onOpenVerifyAccount,
                            )
                        }
                    }

                    MenuSection.WALLET_TOPUP -> {
                        if (sellerProfile != null) {
                            WalletTopUpSection(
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
                        UnifiedMyAdsSection(
                            myProducts = myProducts,
                            comunidadePosts = myComunidadePosts,
                            mundoPosts = myMundoPosts,
                            initialTab = requestedAdsTab,
                            walletBalanceKz = sellerProfile?.walletBalanceKz ?: 0L,
                            isStoreAccount = sellerProfile?.isStoreAccount() == true,
                            isVerifiedAccount = sellerProfile?.isVerifiedSeller() == true,
                            onProductClick = onProductClick,
                            onRenewProduct = onRenewProduct,
                            onRenewSocialPost = onRenewSocialPost,
                            onBoostItemWithWallet = onBoostItemWithWallet,
                            onGoToWalletOrTopUp = {
                                val canTopUp = sellerProfile?.isStoreAccount() == true && sellerProfile.isVerifiedSeller()
                                navigateSubSection(
                                    if (canTopUp) MenuSection.WALLET_TOPUP else MenuSection.WALLET,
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
                            appColorTheme = appColorTheme,
                            currentLanguage = currentLanguage,
                            wellbeingDailyLimit = wellbeingDailyLimit,
                            wellbeingPauseMinutes = wellbeingPauseMinutes,
                            isLoggedIn = sellerProfile != null,
                            biometricTxRequired = biometricTxRequired,
                            onToggleBiometricTx = onToggleBiometricTx,
                            onOpenBiometricSettings = { navigateSubSection(MenuSection.BIOMETRIC_SETTINGS) },
                            onSelectThemeMode = onSelectThemeMode,
                            onOpenThemePicker = onOpenThemePicker,
                            onOpenLanguage = onOpenLanguage,
                            onSaveWellbeing = onSaveWellbeing,
                            onOpenProfileSecurity = onOpenVerifyAccount,
                            onOpenProfileFreeEdit = if (sellerProfile != null) {
                                { navigateSubSection(MenuSection.PROFILE_FREE_EDIT) }
                            } else {
                                null
                            },
                            onOpenAuth = { showAuthDialog = true },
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
            onCheckRecoveryCode = onCheckRecoveryCode,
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
    currentLanguage: String = AppLanguage.PT,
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
    onOpenLanguage: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onOpenAdmin: () -> Unit,
    onLogout: () -> Unit,
) {
    val context = LocalContext.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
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
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF1C2574),
                    modifier = Modifier.size(42.dp),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.konexao_logo_1796584253779),
                        contentDescription = tr("Logotipo konexão"),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Column {
                    Text(
                        text = "konexão",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    )
                    Text(
                        text = tr("Mercado, Comunidade & Mundo"),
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
                            text = tr("Visitante Konexão"),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = tr("Entre para aceder ao Perfil, Carteira DT, Planos e Meus Anúncios."),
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
                    Text(tr("Entrar / Criar Conta / Recuperar"))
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
                            contentDescription = trFormat("Ver ou alterar foto de %s", sellerProfile.name),
                            contentScale = ContentScale.Crop,
                            alignment = Alignment.TopCenter,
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
                                contentDescription = tr("Verificado"),
                                tint = Color(0xFF1E88E5),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    val acctStr = sellerProfile.accountNumber.takeIf { it.isNotBlank() }?.let { "${trFormat("Conta: %s", it)} • " } ?: ""
                    val nifStr = sellerProfile.companyNif.takeIf { it.isNotBlank() }?.let { " • NIF: $it" } ?: ""
                    Text(
                        text = "${trBadge(sellerProfile.tierLabel())}$nifStr",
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
        text = tr("Negócio & Carteira"),
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.primary,
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        MenuHubGridCard(
            icon = Icons.Outlined.Person,
            title = tr("Perfil"),
            subtitle = if (sellerProfile == null) {
                tr("Regra 30 dias")
            } else if (sellerProfile.canEditSensitiveInfo()) {
                tr("Edição livre agora")
            } else {
                trFormat("Faltam %dd", sellerProfile.daysUntilNextSensitiveEdit())
            },
            accentColor = MaterialTheme.colorScheme.primary,
            onClick = onOpenProfile,
            testTag = "menu_option_profile",
            modifier = Modifier.weight(1f),
        )
        MenuHubGridCard(
            icon = Icons.Outlined.AccountBalanceWallet,
            title = tr("Carteira DT"),
            subtitle = when {
                sellerProfile == null -> tr("Planos & Saldo")
                biometricTxRequired -> tr("Saldo protegido 🔒")
                else -> FormatUtils.formatDt(sellerProfile.walletBalanceKz)
            },
            accentColor = MaterialTheme.colorScheme.tertiary,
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
            "COMUNIDADE" -> trFormat("Comunidade: %d pub.", myComunidadeCount)
            "MUNDO" -> trFormat("Mundo: %d pub.", myMundoCount)
            else -> trFormat("Mercado: %d anúncio(s)", myProductsCount)
        }
        MenuHubGridCard(
            icon = Icons.Outlined.Storefront,
            title = tr("Publicações"),
            subtitle = publicationsSubtitle,
            accentColor = MaterialTheme.colorScheme.secondary,
            onClick = onOpenMyAds,
            testTag = "menu_option_my_ads",
            modifier = Modifier.weight(1f),
        )
        if (sellerProfile?.isStoreAccount() == true) {
            MenuHubGridCard(
                icon = Icons.AutoMirrored.Outlined.TrendingUp,
                title = tr("Painel B2B"),
                subtitle = trFormat("%d procura(s)", topDemandsCount),
                accentColor = MaterialTheme.colorScheme.primary,
                onClick = onOpenMostSearched,
                testTag = "menu_option_most_searched",
                modifier = Modifier.weight(1f),
            )
        } else {
            Spacer(modifier = Modifier.weight(1f))
        }
    }

    Text(
        text = tr("Rede & Conteúdo"),
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.primary,
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        MenuHubGridCard(
            icon = Icons.Outlined.PeopleOutline,
            title = tr("Konexões"),
            subtitle = trFormat("%d contacto(s)", connectionsCount),
            accentColor = MaterialTheme.colorScheme.primary,
            onClick = onOpenConnections,
            testTag = "menu_option_connections",
            modifier = Modifier.weight(1f),
        )
        MenuHubGridCard(
            icon = Icons.Outlined.BarChart,
            title = tr("Guardados"),
            subtitle = trFormat("%d item(ns) e métricas", savedCount),
            accentColor = MaterialTheme.colorScheme.secondary,
            onClick = onOpenSavedStats,
            testTag = "menu_option_saved_stats",
            modifier = Modifier.weight(1f),
        )
    }

    Text(
        text = tr("Sistema & Apoio"),
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.primary,
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        MenuHubGridCard(
            icon = Icons.Outlined.Lightbulb,
            title = tr("Sugestões"),
            subtitle = tr("Ideias e melhorias"),
            accentColor = MaterialTheme.colorScheme.secondary,
            onClick = onOpenSuggestions,
            testTag = "menu_option_suggestions",
            modifier = Modifier.weight(1f),
        )
        MenuHubGridCard(
            icon = Icons.Outlined.Flag,
            title = tr("Denúncias"),
            subtitle = tr("Reportar burlas/spam"),
            accentColor = MaterialTheme.colorScheme.error,
            onClick = onOpenReports,
            testTag = "menu_option_reports",
            modifier = Modifier.weight(1f),
        )
    }

    MenuHubOptionCard(
        icon = Icons.Outlined.Language,
        title = tr("Idioma"),
        subtitle = trFormat("Idioma atual: %s", AppLanguage.nativeLabel(currentLanguage)),
        accentColor = MaterialTheme.colorScheme.secondary,
        onClick = onOpenLanguage,
        testTag = "menu_option_language",
    )

    MenuHubOptionCard(
        icon = Icons.Outlined.Settings,
        title = tr("Configurações"),
        subtitle = tr("Tema Claro/Escuro, Bem-estar, PIN e Privacidade"),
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
            Text(tr("Terminar Sessão nesta Conta"))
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
    onOpenVerifyAccount: () -> Unit,
    onUpdateSellerBio: ((String, (Result<Unit>) -> Unit) -> Unit)? = null,
    onUpdateSellerMaritalStatus: ((String, (Result<Unit>) -> Unit) -> Unit)? = null,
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
    val initialExtras = remember(profile.deviceId, profile.contact, profile.maritalStatus) {
        SellerProfileExtrasStore.loadForSeller(context, profile)
    }

    var name by remember(profile.name) { mutableStateOf(profile.name) }
    var contact by remember(profile.contact) { mutableStateOf(profile.contact) }
    var bio by remember(profile.bio) { mutableStateOf(profile.bio) }
    val initialParsedBirth = remember(initialExtras.birthDate) {
        com.example.ui.components.parseFormattedBirthDate(initialExtras.birthDate)
    }
    var birthDay by remember(initialExtras.birthDate) { mutableStateOf(initialParsedBirth.first) }
    var birthMonthCode by remember(initialExtras.birthDate) { mutableStateOf(initialParsedBirth.second) }
    var birthYear by remember(initialExtras.birthDate) { mutableStateOf(initialParsedBirth.third) }
    var birthDate by remember(initialExtras.birthDate) { mutableStateOf(initialExtras.birthDate) }
    var gender by remember(initialExtras.gender) { mutableStateOf(initialExtras.gender) }
    var maritalStatus by remember(initialExtras.maritalStatus, profile.maritalStatus) {
        mutableStateOf(initialExtras.maritalStatus.ifBlank { profile.maritalStatus })
    }
    var country by remember(initialExtras.country) { mutableStateOf(initialExtras.country) }
    var neighborhood by remember(initialExtras.neighborhood) { mutableStateOf(initialExtras.neighborhood) }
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
                        contentDescription = tr("Ver foto de perfil"),
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.TopCenter,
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
                    text = tr("Foto de Perfil"),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    text = if (canEditAvatar) tr("Toque na foto para ampliar ou alterar a qualquer momento.") else tr("Toque para ampliar a foto de perfil."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(
                    onClick = onOpenAvatarViewer,
                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 2.dp),
                    modifier = Modifier.testTag("menu_profile_change_photo_button"),
                ) {
                    Text(if (canEditAvatar) tr("Ver ou Trocar Foto ›") else tr("Ver Foto ›"))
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
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Badge,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = tr("Verificação de Identidade (BI)"),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
            }
            when (profile.biStatus) {
                BiVerificationStatus.VERIFIED -> {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFFE3F2FD),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Filled.Verified, contentDescription = null, tint = Color(0xFF1E88E5), modifier = Modifier.size(16.dp))
                            Text(
                                text = tr("Conta Verificada ✓"),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF0D47A1),
                            )
                        }
                    }
                }
                BiVerificationStatus.PENDING -> {
                    Text(
                        text = tr("O seu pedido de verificação com BI está em análise."),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFE65100),
                    )
                }
                else -> {
                    Text(
                        text = tr("Verifique a sua conta com o Bilhete de Identidade e Selfie para ganhar mais confiança na comunidade."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = onOpenVerifyAccount,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("menu_profile_verify_account_button"),
                    ) {
                        Icon(Icons.Outlined.Badge, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(tr("Verificar Conta"))
                    }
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
                    tr("Edição liberada! Após guardar as alterações, nome, número e localização ficam bloqueados por 30 dias.")
                } else {
                    trFormat("Estes dados só podem ser alterados de 30 em 30 dias. Faltam %d dia(s) para a próxima alteração.", daysRemaining)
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
        label = { Text(tr("Nome próprio ou da Loja")) },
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
        label = { Text(tr("Número de Contacto")) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("menu_profile_contact_input"),
    )

    if (onUpdateSellerBio != null) {
        OutlinedTextField(
            value = bio,
            onValueChange = { if (it.length <= InputSanitizer.MAX_BIO) bio = it },
            enabled = canEdit && !isSaving,
            label = { Text(tr("Biografia")) },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("menu_profile_bio_input"),
        )
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large)
            .testTag("menu_profile_personal_details_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = tr("Dados Pessoais"),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            )
            Text(
                text = tr("Data de Nascimento"),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            )
            com.example.ui.components.BirthDateSelectorRow(
                day = birthDay,
                monthCode = birthMonthCode,
                year = birthYear,
                enabled = canEdit && !isSaving,
                showAgeBadge = true,
                testTagPrefix = "menu_profile_birth",
                onDateChanged = { d, m, y ->
                    birthDay = d
                    birthMonthCode = m
                    birthYear = y
                    birthDate = com.example.ui.components.formatBirthDateTriple(d, m, y)
                },
            )
            Text(
                text = tr("Género"),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Masculino", "Feminino").forEach { option ->
                    FilterChip(
                        selected = gender == option,
                        onClick = { if (canEdit && !isSaving) gender = option },
                        enabled = canEdit && !isSaving,
                        label = { Text(AppI18n.genderDisplay(option)) },
                    )
                }
            }
            Text(
                text = tr("Estado Civil"),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("Solteiro", "Casado", "Namorando", "Procurando")) { option ->
                    FilterChip(
                        selected = maritalStatus == option,
                        onClick = { if (canEdit && !isSaving) maritalStatus = option },
                        enabled = canEdit && !isSaving,
                        label = { Text(AppI18n.maritalStatusDisplay(option)) },
                    )
                }
            }
        }
    }

    Text(
        text = tr("Localização de Origem"),
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = country,
            onValueChange = { country = it },
            enabled = canEdit && !isSaving,
            label = { Text(tr("País")) },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = neighborhood,
            onValueChange = { neighborhood = it },
            enabled = canEdit && !isSaving,
            label = { Text(tr("Bairro")) },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
    }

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
                label = { Text(tr("Província")) },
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
                label = { Text(tr("Município")) },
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
        text = tr("Localização de Entrega / Destino"),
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
                label = { Text(tr("Província")) },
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
                label = { Text(tr("Município")) },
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
            if (canEdit) tr("Guardar Alterações (Regra 30 dias)")
            else trFormat("Bloqueado • Aguarde %d dia(s)", daysRemaining),
        )
    }

    Text(
        text = tr("Dica: A foto de perfil pode ser visualizada e trocada livremente acima (sem esperar os 30 dias)."),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = { Text(tr("Confirmar Alteração?")) },
            text = {
                Text(tr("Após guardar, o nome, número e localização só poderão ser editados novamente após 30 dias."))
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
                            res.onSuccess { updatedProfile ->
                                SellerProfileExtrasStore.saveForSeller(
                                    context = context,
                                    seller = updatedProfile,
                                    extras = initialExtras.copy(
                                        birthDate = birthDate.trim(),
                                        gender = gender.trim(),
                                        maritalStatus = maritalStatus.trim(),
                                        country = country.trim().ifBlank { "Angola" },
                                        neighborhood = neighborhood.trim(),
                                    ),
                                )
                                val trimmedBio = bio.trim()
                                if (onUpdateSellerBio != null && trimmedBio != profile.bio.trim()) {
                                    onUpdateSellerBio(trimmedBio) {}
                                }
                                val trimmedMarital = maritalStatus.trim()
                                if (onUpdateSellerMaritalStatus != null && trimmedMarital != profile.maritalStatus.trim()) {
                                    onUpdateSellerMaritalStatus(trimmedMarital) {}
                                }
                                Toast.makeText(
                                    context,
                                    AppI18n.get("Dados atualizados! Próxima edição liberada daqui a 30 dias."),
                                    Toast.LENGTH_LONG,
                                ).show()
                            }.onFailure { err ->
                                Toast.makeText(
                                    context,
                                    err.message?.let { AppI18n.translateDynamic(it) } ?: AppI18n.get("Erro ao atualizar perfil."),
                                    Toast.LENGTH_LONG,
                                ).show()
                            }
                        }
                    },
                ) {
                    Text(tr("Confirmar e Guardar"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) {
                    Text(tr("Cancelar"))
                }
            },
        )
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
                Text(trFormat("%d procuras em %s", demand.searchesCount, demand.province))
            }
        }
    }
}