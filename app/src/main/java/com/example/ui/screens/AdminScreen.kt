package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.BuildConfig
import com.example.data.AdminAuditAction
import com.example.data.AdminAuditLogEntity
import com.example.data.AdminConfigEntity
import com.example.data.AdminMacroStats
import com.example.data.AdminMemberEntity
import com.example.data.AdminStatsPeriod
import com.example.data.AppSettingsInfo
import com.example.data.AppVersionInfo
import com.example.data.BiVerificationStatus
import com.example.data.DeviceAnalyticsSummary
import com.example.data.FeedType
import com.example.data.FeedbackReportEntity
import com.example.data.GeneratedAgentPost
import com.example.data.PaymentReceiptEntity
import com.example.data.PendingVerificationItem
import com.example.data.ProductEntity
import com.example.data.ProductRepository
import com.example.data.ReceiptAiRisk
import com.example.data.ReceiptStatus
import com.example.data.SearchDemandEntity
import com.example.data.SeedAgentConfigEntity
import com.example.data.SellerPlanType
import com.example.data.SellerProfileEntity
import com.example.data.SellerTier
import com.example.data.SocialFeedPostEntity
import com.example.data.SuperAdminDeviceStats
import com.example.i18n.AppI18n
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.tr
import com.example.i18n.trDynamic
import com.example.i18n.trFormat
import com.example.ui.components.AdminAccountsTab
import com.example.ui.components.AdminAuditLogTab
import com.example.ui.components.AdminDevicesAnalyticsTab
import com.example.ui.components.AdminFeedbackReportsTab
import com.example.ui.components.AdminInsightsAndBroadcastTab
import com.example.ui.components.AdminModerationItem
import com.example.ui.components.AdminPublicationTypeFilter
import com.example.ui.components.AdminReceiptsDashboard
import com.example.ui.components.AdminStatisticsTab
import com.example.ui.components.AdminTeamTab
import com.example.ui.components.SeedAgentsAdminTab
import com.example.ui.components.adminUnifiedPublicationsModerationItems
import com.example.util.FormatUtils
import com.example.util.InAppApkUpdater
import com.example.util.PublishAttachmentCodec
import java.text.SimpleDateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(
    isAuthenticated: Boolean,
    currentAdmin: AdminMemberEntity?,
    adminConfig: AdminConfigEntity?,
    adminMembers: List<AdminMemberEntity>,
    auditLogs: List<AdminAuditLogEntity> = emptyList(),
    sellerProfile: SellerProfileEntity?,
    receipts: List<PaymentReceiptEntity>,
    products: List<ProductEntity>,
    socialPosts: List<SocialFeedPostEntity> = emptyList(),
    feedbackReports: List<FeedbackReportEntity> = emptyList(),
    searchDemands: List<SearchDemandEntity> = emptyList(),
    totalStorageBytes: Long,
    repository: ProductRepository,
    onRecordAuditLog: (actionType: String, targetLabel: String, details: String) -> Unit = { _, _, _ -> },
    onSearchAccounts: suspend (String) -> Result<List<SellerProfileEntity>> = { q -> runCatching { repository.searchPublicSellers(q) } },
    onRefreshSearchDemands: suspend () -> Result<List<SearchDemandEntity>> = { repository.refreshSearchDemandsFromCloud() },
    onSendGlobalBroadcast: suspend (String, String, String) -> Result<Unit> = { t, m, c -> repository.sendGlobalBroadcastNotification(t, m, c) },
    onBack: () -> Unit,
    onSetupAdmin: (email: String, password: String, onResult: (Result<Unit>) -> Unit) -> Unit,
    onLoginAdmin: (email: String, password: String, onResult: (Boolean) -> Unit) -> Unit,
    onLogoutAdmin: () -> Unit,
    onApproveReceipt: (PaymentReceiptEntity, Long?) -> Unit,
    onRejectReceipt: (PaymentReceiptEntity, String) -> Unit,
    onApproveBi: (deviceId: String, onResult: (Result<Unit>) -> Unit) -> Unit = { _, cb -> cb(Result.success(Unit)) },
    onRejectBi: (deviceId: String, reason: String, onResult: (Result<Unit>) -> Unit) -> Unit = { _, _, cb -> cb(Result.success(Unit)) },
    pendingVerifications: List<PendingVerificationItem> = emptyList(),
    isLoadingPendingVerifications: Boolean = false,
    pendingVerificationsError: String? = null,
    onRefreshPendingVerifications: () -> Unit = {},
    onDeleteProduct: (ProductEntity) -> Unit,
    onDeleteSocialPost: (SocialFeedPostEntity) -> Unit = {},
    onResolveFeedbackReport: (String) -> Unit = {},
    onOpenProduct: (String) -> Unit = {},
    onOpenSocialPost: (String) -> Unit = {},
    onUpdatePaymentInfo: (iban: String, expressPhone: String, beneficiary: String, onSaved: () -> Unit) -> Unit,
    onSaveAdminMember: (
        email: String,
        displayName: String,
        password: String?,
        role: String,
        canReviewPayments: Boolean,
        canReviewBi: Boolean,
        canModerateProducts: Boolean,
        canManagePaymentInfo: Boolean,
        canManageAdmins: Boolean,
        isActive: Boolean,
        onResult: (Result<Unit>) -> Unit,
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _, cb -> cb(Result.success(Unit)) },
    onRemoveAdminMember: (email: String, onResult: (Result<Unit>) -> Unit) -> Unit = { _, cb -> cb(Result.success(Unit)) },
    cloudCheckStatus: String? = null,
    onTestSupabase: () -> Unit = {},
    isCloudConfigured: Boolean = false,
    seedAgents: List<SeedAgentConfigEntity> = emptyList(),
    onUpdateSeedAgent: (SeedAgentConfigEntity) -> Unit = {},
    onTriggerSeedAgentPost: (String, String, String, (Result<GeneratedAgentPost>) -> Unit) -> Unit = { _, _, _, _ -> },
    aiModelTestResults: List<com.example.data.AiModelTestResult> = emptyList(),
    isTestingAiModels: Boolean = false,
    onRunAiModelsTest: () -> Unit = {},
    onPublishDueSlots: ((Result<Int>) -> Unit) -> Unit = {},
    deviceStats: SuperAdminDeviceStats? = null,
    isLoadingDeviceStats: Boolean = false,
    deviceStatsError: String? = null,
    onRefreshDeviceStats: () -> Unit = {},
    macroStats: AdminMacroStats? = null,
    selectedMacroStatsPeriod: AdminStatsPeriod = AdminStatsPeriod.MONTH,
    isLoadingMacroStats: Boolean = false,
    macroStatsError: String? = null,
    onSelectMacroStatsPeriod: (AdminStatsPeriod) -> Unit = {},
    onRefreshMacroStats: () -> Unit = {},
    deviceAnalytics: DeviceAnalyticsSummary? = null,
    isLoadingDeviceAnalytics: Boolean = false,
    deviceAnalyticsError: String? = null,
    onRefreshDeviceAnalytics: () -> Unit = {},
    appSettings: AppSettingsInfo = AppSettingsInfo(),
    latestAppVersion: AppVersionInfo? = null,
    isUpdatingForceUpdate: Boolean = false,
    onSetForceUpdate: (Boolean, String, Int, (Result<AppSettingsInfo>) -> Unit) -> Unit = { _, _, _, cb -> cb(Result.success(AppSettingsInfo())) },
    onSetInAppUpdateEnabled: (Boolean, (Result<AppSettingsInfo>) -> Unit) -> Unit = { _, cb -> cb(Result.success(AppSettingsInfo())) },
    onRefreshUpdateInfo: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val currentLanguage = LocalAppLanguage.current
    BackHandler {
        onLogoutAdmin()
        onBack()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (isAuthenticated) {
                            currentAdmin?.let { AppI18n.roleLabelDisplay(it.role, currentLanguage) }
                                ?: tr("Painel Administrativo")
                        } else {
                            tr("Acesso de Administração")
                        },
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            onLogoutAdmin()
                            onBack()
                        },
                        modifier = Modifier.testTag("admin_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = tr("Voltar"),
                        )
                    }
                },
                actions = {
                    if (isAuthenticated) {
                        IconButton(
                            onClick = onLogoutAdmin,
                            modifier = Modifier.testTag("admin_logout_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Logout,
                                contentDescription = tr("Sair do Admin"),
                            )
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
            if (!isAuthenticated) {
                AdminLoginPane(
                    hasAdminAccount = (adminConfig?.hasAdminPassword == true) || !adminConfig?.passwordHash.isNullOrBlank(),
                    onSetupAdmin = onSetupAdmin,
                    onLoginAdmin = onLoginAdmin,
                    modifier = Modifier
                        .widthIn(max = 460.dp)
                        .fillMaxSize(),
                )
            } else {
                AdminDashboardPane(
                    currentAdmin = currentAdmin,
                    adminConfig = adminConfig,
                    adminMembers = adminMembers,
                    auditLogs = auditLogs,
                    sellerProfile = sellerProfile,
                    receipts = receipts,
                    products = products,
                    socialPosts = socialPosts,
                    feedbackReports = feedbackReports,
                    searchDemands = searchDemands,
                    totalStorageBytes = totalStorageBytes,
                    repository = repository,
                    onRecordAuditLog = onRecordAuditLog,
                    onSearchAccounts = onSearchAccounts,
                    onRefreshSearchDemands = onRefreshSearchDemands,
                    onSendGlobalBroadcast = onSendGlobalBroadcast,
                    onApproveReceipt = onApproveReceipt,
                    onRejectReceipt = onRejectReceipt,
                    onApproveBi = onApproveBi,
                    onRejectBi = onRejectBi,
                    pendingVerifications = pendingVerifications,
                    isLoadingPendingVerifications = isLoadingPendingVerifications,
                    pendingVerificationsError = pendingVerificationsError,
                    onRefreshPendingVerifications = onRefreshPendingVerifications,
                    onDeleteProduct = onDeleteProduct,
                    onDeleteSocialPost = onDeleteSocialPost,
                    onResolveFeedbackReport = onResolveFeedbackReport,
                    onOpenProduct = onOpenProduct,
                    onOpenSocialPost = onOpenSocialPost,
                    onUpdatePaymentInfo = onUpdatePaymentInfo,
                    onSaveAdminMember = onSaveAdminMember,
                    onRemoveAdminMember = onRemoveAdminMember,
                    cloudCheckStatus = cloudCheckStatus,
                    onTestSupabase = onTestSupabase,
                    isCloudConfigured = isCloudConfigured,
                    seedAgents = seedAgents,
                    onUpdateSeedAgent = onUpdateSeedAgent,
                    onTriggerSeedAgentPost = onTriggerSeedAgentPost,
                    aiModelTestResults = aiModelTestResults,
                    isTestingAiModels = isTestingAiModels,
                    onRunAiModelsTest = onRunAiModelsTest,
                    onPublishDueSlots = onPublishDueSlots,
                    deviceStats = deviceStats,
                    isLoadingDeviceStats = isLoadingDeviceStats,
                    deviceStatsError = deviceStatsError,
                    onRefreshDeviceStats = onRefreshDeviceStats,
                    macroStats = macroStats,
                    selectedMacroStatsPeriod = selectedMacroStatsPeriod,
                    isLoadingMacroStats = isLoadingMacroStats,
                    macroStatsError = macroStatsError,
                    onSelectMacroStatsPeriod = onSelectMacroStatsPeriod,
                    onRefreshMacroStats = onRefreshMacroStats,
                    deviceAnalytics = deviceAnalytics,
                    isLoadingDeviceAnalytics = isLoadingDeviceAnalytics,
                    deviceAnalyticsError = deviceAnalyticsError,
                    onRefreshDeviceAnalytics = onRefreshDeviceAnalytics,
                    appSettings = appSettings,
                    latestAppVersion = latestAppVersion,
                    isUpdatingForceUpdate = isUpdatingForceUpdate,
                    onSetForceUpdate = onSetForceUpdate,
                    onSetInAppUpdateEnabled = onSetInAppUpdateEnabled,
                    onRefreshUpdateInfo = onRefreshUpdateInfo,
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxSize(),
                )
            }
        }
    }
}

@Composable
private fun AdminLoginPane(
    hasAdminAccount: Boolean,
    onSetupAdmin: (email: String, password: String, onResult: (Result<Unit>) -> Unit) -> Unit,
    onLoginAdmin: (email: String, password: String, onResult: (Boolean) -> Unit) -> Unit,
    modifier: Modifier = Modifier,
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(68.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.AdminPanelSettings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(34.dp),
                )
            }
        }

        Text(
            text = if (hasAdminAccount) tr("Login de Administração") else tr("Ativar Administrador Principal"),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
        )

        Text(
            text = if (hasAdminAccount) {
                tr("Entre com o seu e-mail e senha autorizados pela administração da Konexão.")
            } else {
                tr("Primeiro acesso: defina o e-mail e a senha do Administrador Principal para proteger este painel e gerir cargos.")
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OutlinedTextField(
            value = email,
            onValueChange = {
                email = it
                errorMsg = null
            },
            label = { Text(tr("E-mail de Administrador")) },
            placeholder = { Text(tr("ex: seuemail@dominio.com")) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_email_input"),
        )

        OutlinedTextField(
            value = password,
            onValueChange = {
                password = it
                errorMsg = null
            },
            label = { Text(tr("Senha")) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { showPassword = !showPassword }) {
                    Icon(
                        imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = if (showPassword) tr("Ocultar senha") else tr("Mostrar senha"),
                    )
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_password_input"),
        )

        if (errorMsg != null) {
            Text(
                text = trDynamic(errorMsg ?: ""),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Button(
            onClick = {
                if (!hasAdminAccount) {
                    onSetupAdmin(email, password) { res ->
                        res.onFailure { err ->
                            errorMsg = AppI18n.translateDynamic(err.message ?: AppI18n.get("Dados inválidos."))
                        }
                    }
                } else {
                    onLoginAdmin(email, password) { ok ->
                        if (!ok) {
                            errorMsg = AppI18n.get("E-mail ou senha incorretos.")
                        }
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("admin_login_button"),
        ) {
            Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(if (hasAdminAccount) tr("Entrar no Painel") else tr("Guardar e Entrar"))
        }
    }
}

private enum class AdminTabKey { SUMMARY, STATISTICS, DEVICES, PAYMENTS, BI_PRODUCTS, ACCOUNTS, REPORTS, INSIGHTS, TEAM, AUDIT, AI_AGENTS }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminDashboardPane(
    currentAdmin: AdminMemberEntity?,
    adminConfig: AdminConfigEntity?,
    adminMembers: List<AdminMemberEntity>,
    auditLogs: List<AdminAuditLogEntity> = emptyList(),
    sellerProfile: SellerProfileEntity?,
    receipts: List<PaymentReceiptEntity>,
    products: List<ProductEntity>,
    socialPosts: List<SocialFeedPostEntity> = emptyList(),
    feedbackReports: List<FeedbackReportEntity> = emptyList(),
    searchDemands: List<SearchDemandEntity> = emptyList(),
    totalStorageBytes: Long,
    repository: ProductRepository,
    onRecordAuditLog: (actionType: String, targetLabel: String, details: String) -> Unit = { _, _, _ -> },
    onSearchAccounts: suspend (String) -> Result<List<SellerProfileEntity>> = { q -> runCatching { repository.searchPublicSellers(q) } },
    onRefreshSearchDemands: suspend () -> Result<List<SearchDemandEntity>> = { repository.refreshSearchDemandsFromCloud() },
    onSendGlobalBroadcast: suspend (String, String, String) -> Result<Unit> = { t, m, c -> repository.sendGlobalBroadcastNotification(t, m, c) },
    onApproveReceipt: (PaymentReceiptEntity, Long?) -> Unit,
    onRejectReceipt: (PaymentReceiptEntity, String) -> Unit,
    onApproveBi: (deviceId: String, onResult: (Result<Unit>) -> Unit) -> Unit,
    onRejectBi: (deviceId: String, reason: String, onResult: (Result<Unit>) -> Unit) -> Unit,
    pendingVerifications: List<PendingVerificationItem> = emptyList(),
    isLoadingPendingVerifications: Boolean = false,
    pendingVerificationsError: String? = null,
    onRefreshPendingVerifications: () -> Unit = {},
    onDeleteProduct: (ProductEntity) -> Unit,
    onDeleteSocialPost: (SocialFeedPostEntity) -> Unit = {},
    onResolveFeedbackReport: (String) -> Unit = {},
    onOpenProduct: (String) -> Unit = {},
    onOpenSocialPost: (String) -> Unit = {},
    onUpdatePaymentInfo: (iban: String, expressPhone: String, beneficiary: String, onSaved: () -> Unit) -> Unit,
    onSaveAdminMember: (
        email: String,
        displayName: String,
        password: String?,
        role: String,
        canReviewPayments: Boolean,
        canReviewBi: Boolean,
        canModerateProducts: Boolean,
        canManagePaymentInfo: Boolean,
        canManageAdmins: Boolean,
        isActive: Boolean,
        onResult: (Result<Unit>) -> Unit,
    ) -> Unit,
    onRemoveAdminMember: (email: String, onResult: (Result<Unit>) -> Unit) -> Unit,
    cloudCheckStatus: String?,
    onTestSupabase: () -> Unit,
    isCloudConfigured: Boolean = false,
    seedAgents: List<SeedAgentConfigEntity> = emptyList(),
    onUpdateSeedAgent: (SeedAgentConfigEntity) -> Unit = {},
    onTriggerSeedAgentPost: (String, String, String, (Result<GeneratedAgentPost>) -> Unit) -> Unit = { _, _, _, _ -> },
    aiModelTestResults: List<com.example.data.AiModelTestResult> = emptyList(),
    isTestingAiModels: Boolean = false,
    onRunAiModelsTest: () -> Unit = {},
    onPublishDueSlots: ((Result<Int>) -> Unit) -> Unit = {},
    deviceStats: SuperAdminDeviceStats? = null,
    isLoadingDeviceStats: Boolean = false,
    deviceStatsError: String? = null,
    onRefreshDeviceStats: () -> Unit = {},
    macroStats: AdminMacroStats? = null,
    selectedMacroStatsPeriod: AdminStatsPeriod = AdminStatsPeriod.MONTH,
    isLoadingMacroStats: Boolean = false,
    macroStatsError: String? = null,
    onSelectMacroStatsPeriod: (AdminStatsPeriod) -> Unit = {},
    onRefreshMacroStats: () -> Unit = {},
    deviceAnalytics: DeviceAnalyticsSummary? = null,
    isLoadingDeviceAnalytics: Boolean = false,
    deviceAnalyticsError: String? = null,
    onRefreshDeviceAnalytics: () -> Unit = {},
    appSettings: AppSettingsInfo = AppSettingsInfo(),
    latestAppVersion: AppVersionInfo? = null,
    isUpdatingForceUpdate: Boolean = false,
    onSetForceUpdate: (Boolean, String, Int, (Result<AppSettingsInfo>) -> Unit) -> Unit = { _, _, _, cb -> cb(Result.success(AppSettingsInfo())) },
    onSetInAppUpdateEnabled: (Boolean, (Result<AppSettingsInfo>) -> Unit) -> Unit = { _, cb -> cb(Result.success(AppSettingsInfo())) },
    onRefreshUpdateInfo: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val currentLanguage = LocalAppLanguage.current
    val canReviewPayments = currentAdmin?.canReviewPayments ?: true
    val canReviewBi = currentAdmin?.canReviewBi ?: true
    val canModerateProducts = currentAdmin?.canModerateProducts ?: true
    val canManagePaymentInfo = currentAdmin?.canManagePaymentInfo ?: true
    val canManageAdmins = currentAdmin?.canManageAdmins ?: true
    val isSuperAdmin = currentAdmin?.isPrimary == true || canManageAdmins

    LaunchedEffect(currentAdmin?.email, isSuperAdmin, isCloudConfigured) {
        if (isCloudConfigured) {
            onRefreshUpdateInfo()
        }
        if (isSuperAdmin && isCloudConfigured && deviceStats == null && !isLoadingDeviceStats) {
            onRefreshDeviceStats()
        }
    }

    val visibleTabs = remember(canReviewPayments, canReviewBi, canModerateProducts, canManageAdmins, isSuperAdmin) {
        buildList {
            add(AdminTabKey.SUMMARY)
            add(AdminTabKey.STATISTICS)
            add(AdminTabKey.DEVICES)
            if (canReviewPayments) add(AdminTabKey.PAYMENTS)
            if (canReviewBi || canModerateProducts) add(AdminTabKey.BI_PRODUCTS)
            if (canReviewBi || canModerateProducts || canManageAdmins) add(AdminTabKey.ACCOUNTS)
            if (canModerateProducts || canManageAdmins) add(AdminTabKey.REPORTS)
            add(AdminTabKey.INSIGHTS)
            if (canManageAdmins) add(AdminTabKey.TEAM)
            if (canManageAdmins || isSuperAdmin) add(AdminTabKey.AUDIT)
            add(AdminTabKey.AI_AGENTS)
        }
    }
    var selectedTabIdx by remember(visibleTabs) { mutableIntStateOf(0) }
    val activeTab = visibleTabs.getOrElse(selectedTabIdx) { AdminTabKey.SUMMARY }

    LaunchedEffect(activeTab) {
        if (activeTab == AdminTabKey.STATISTICS && macroStats == null && !isLoadingMacroStats) {
            onRefreshMacroStats()
        }
        if (activeTab == AdminTabKey.DEVICES && deviceAnalytics == null && !isLoadingDeviceAnalytics) {
            onRefreshDeviceAnalytics()
        }
        if (activeTab == AdminTabKey.BI_PRODUCTS && canReviewBi) {
            onRefreshPendingVerifications()
        }
    }

    val pendingReceiptsCount = receipts.count { it.status == ReceiptStatus.PENDING }
    val approvedReceiptsCount = receipts.count { it.status == ReceiptStatus.APPROVED }
    val rejectedReceiptsCount = receipts.count { it.status == ReceiptStatus.REJECTED }
    val pendingBiCount = pendingVerifications.size
    val openReportsCount = feedbackReports.count { it.status.equals("OPEN", ignoreCase = true) }

    var selectedReceiptFilter by remember { mutableStateOf(ReceiptStatus.PENDING) }
    var previewImageFilename by remember { mutableStateOf<String?>(null) }
    var receiptToReject by remember { mutableStateOf<PaymentReceiptEntity?>(null) }
    var receiptToConfirmAmount by remember { mutableStateOf<PaymentReceiptEntity?>(null) }
    var biItemToReject by remember { mutableStateOf<PendingVerificationItem?>(null) }
    var selectedDossierDoc by remember {
        mutableStateOf<Triple<String, String, com.example.data.ExtractedVerificationDocument?>?>(null)
    }
    var busyBiDeviceId by remember { mutableStateOf<String?>(null) }
    var modSearchQuery by remember { mutableStateOf("") }
    var modTypeFilter by remember { mutableStateOf(AdminPublicationTypeFilter.ALL) }
    var itemPendingModDelete by remember { mutableStateOf<AdminModerationItem?>(null) }

    val allModerationItems = remember(products, socialPosts) {
        buildList {
            products.forEach { add(AdminModerationItem.Offer(it)) }
            socialPosts.forEach { add(AdminModerationItem.Social(it)) }
        }.sortedByDescending { it.createdAt }
    }
    val filteredModerationItems = remember(allModerationItems, modSearchQuery, modTypeFilter) {
        val q = modSearchQuery.trim().lowercase()
        allModerationItems
            .filter { item ->
                when (modTypeFilter) {
                    AdminPublicationTypeFilter.ALL -> true
                    AdminPublicationTypeFilter.OFFER -> item is AdminModerationItem.Offer
                    AdminPublicationTypeFilter.POST -> item is AdminModerationItem.Social && item.post.feedType != FeedType.MUNDO
                    AdminPublicationTypeFilter.NEWS -> item is AdminModerationItem.Social && item.post.feedType == FeedType.MUNDO
                }
            }
            .filter { item ->
                q.isBlank() ||
                    item.title.lowercase().contains(q) ||
                    item.authorName.lowercase().contains(q) ||
                    item.preview.lowercase().contains(q)
            }
    }

    Column(modifier = modifier) {
        PrimaryScrollableTabRow(
            selectedTabIndex = selectedTabIdx.coerceIn(0, (visibleTabs.size - 1).coerceAtLeast(0)),
            edgePadding = 12.dp,
        ) {
            visibleTabs.forEachIndexed { idx, tab ->
                val label = when (tab) {
                    AdminTabKey.SUMMARY -> tr("Resumo")
                    AdminTabKey.STATISTICS -> tr("Estatísticas")
                    AdminTabKey.DEVICES -> tr("Dispositivos")
                    AdminTabKey.PAYMENTS -> if (pendingReceiptsCount > 0) trFormat("Recibos (%d)", pendingReceiptsCount) else tr("Recibos")
                    AdminTabKey.BI_PRODUCTS -> if (pendingBiCount > 0) trFormat("BI (%d) & Itens", pendingBiCount) else tr("BI & Itens")
                    AdminTabKey.ACCOUNTS -> tr("Contas")
                    AdminTabKey.REPORTS -> if (openReportsCount > 0) trFormat("Denúncias (%d)", openReportsCount) else tr("Denúncias")
                    AdminTabKey.INSIGHTS -> tr("Procuras & Avisos")
                    AdminTabKey.TEAM -> trFormat("Equipa (%d)", adminMembers.size)
                    AdminTabKey.AUDIT -> tr("Auditoria")
                    AdminTabKey.AI_AGENTS -> tr("Agentes IA")
                }
                Tab(
                    selected = selectedTabIdx == idx,
                    onClick = { selectedTabIdx = idx },
                    modifier = when (tab) {
                        AdminTabKey.STATISTICS -> Modifier.testTag("admin_tab_statistics")
                        AdminTabKey.DEVICES -> Modifier.testTag("admin_tab_devices")
                        AdminTabKey.ACCOUNTS -> Modifier.testTag("admin_tab_accounts")
                        AdminTabKey.REPORTS -> Modifier.testTag("admin_tab_reports")
                        AdminTabKey.INSIGHTS -> Modifier.testTag("admin_tab_insights")
                        AdminTabKey.AUDIT -> Modifier.testTag("admin_tab_audit")
                        else -> Modifier
                    },
                    text = {
                        Text(
                            text = label,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                )
            }
        }

        when (activeTab) {
            AdminTabKey.SUMMARY -> {
                // Tab 0: Overview, Diagnostics & Payment Coordinates Config
                var iban by remember(adminConfig?.paymentIban) {
                    mutableStateOf(adminConfig?.paymentIban ?: "AO06 0000 0000 0000 0000 0000 0")
                }
                var express by remember(adminConfig?.paymentExpressPhone) {
                    mutableStateOf(adminConfig?.paymentExpressPhone ?: "923 000 000")
                }
                var beneficiary by remember(adminConfig?.paymentBeneficiary) {
                    mutableStateOf(adminConfig?.paymentBeneficiary ?: "Konexão Administração")
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (currentAdmin != null) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = trFormat(
                                        "Sessão ativa: %s (%s)",
                                        currentAdmin.email,
                                        AppI18n.roleLabelDisplay(currentAdmin.role, currentLanguage),
                                    ),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Text(
                                    text = trFormat("Acesso: %s", currentAdmin.permissionsSummary()),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AdminMetricCard(
                            title = tr("Pendentes"),
                            value = "$pendingReceiptsCount",
                            subtitle = tr("Comprovativos"),
                            modifier = Modifier.weight(1f),
                        )
                        AdminMetricCard(
                            title = tr("BIs em Análise"),
                            value = "$pendingBiCount",
                            subtitle = tr("Identidades"),
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AdminMetricCard(
                            title = tr("Publicações"),
                            value = "${allModerationItems.size}",
                            subtitle = tr("Feed unificado"),
                            modifier = Modifier.weight(1f),
                        )
                        AdminMetricCard(
                            title = tr("Denúncias"),
                            value = "$openReportsCount",
                            subtitle = tr("Denúncias abertas"),
                            modifier = Modifier.weight(1f),
                        )
                    }

                    AdminMetricCard(
                        title = tr("Armazenamento"),
                        value = FormatUtils.formatBytes(totalStorageBytes),
                        subtitle = tr("Mídia local"),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    AdminReceiptsDashboard(receipts = receipts)

                    if (isSuperAdmin) {
                        SuperAdminInstalledDevicesCard(
                            stats = deviceStats,
                            isLoading = isLoadingDeviceStats,
                            errorMessage = deviceStatsError,
                            isCloudConfigured = isCloudConfigured,
                            onRefresh = onRefreshDeviceStats,
                        )
                    }

                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(
                            containerColor = if (isCloudConfigured) {
                                Color(0xFF2E7D32).copy(alpha = 0.10f)
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                            },
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = if (isCloudConfigured) {
                                    tr("☁️ Supabase Nuvem Conectado • Vitrine, Comprovativos, Carteira DT, Equipa, BI e Notificações (SQL/REST).")
                                } else {
                                    tr("📱 Modo Local • Configure SUPABASE_URL e SUPABASE_ANON_KEY no painel Secrets do AI Studio.")
                                },
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isCloudConfigured) Color(0xFF1B5E20) else MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            OutlinedButton(
                                onClick = onTestSupabase,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("admin_test_supabase_button"),
                            ) {
                                Icon(Icons.Outlined.CloudDone, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(tr("Verificar Resposta do Supabase"))
                            }
                            if (!cloudCheckStatus.isNullOrBlank()) {
                                Text(
                                    text = cloudCheckStatus,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }

                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large)
                            .testTag("admin_forced_update_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.SystemUpdate,
                                    contentDescription = tr("Atualização Obrigatória"),
                                    tint = if (appSettings.forceUpdate) Color(0xFF16A34A) else MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = tr("Atualização Obrigatória do App"),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                            var minVersionInput by remember(appSettings.minVersionCode) {
                                mutableStateOf(if (appSettings.minVersionCode > 0) appSettings.minVersionCode.toString() else "")
                            }
                            Text(
                                text = when {
                                    appSettings.forceUpdate && appSettings.minVersionCode > 0 -> trFormat(
                                        "Estado atual: ATIVA • Mínimo exigido: %s (%s).",
                                        FormatUtils.formatDisplayVersion(appSettings.minVersionCode),
                                        appSettings.downloadUrl,
                                    )
                                    appSettings.forceUpdate -> trFormat(
                                        "Estado atual: ATIVA • Todos os utilizadores recebem o aviso obrigatório em tempo real (%s).",
                                        appSettings.downloadUrl,
                                    )
                                    else -> tr("Estado atual: Desativada • Ao ativar, o app grava force_update = true em app_settings com link https://bit.ly/KonexaoOficial.")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (appSettings.forceUpdate) Color(0xFF16A34A) else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            val serverCode = latestAppVersion?.versionCode ?: 0
                            val hasDirectApk = InAppApkUpdater.isTrustedApkUrl(latestAppVersion?.apkUrl)
                            val serverLabel = if (serverCode > 0) {
                                trFormat("%s (build %d)", FormatUtils.formatDisplayVersion(serverCode), serverCode)
                            } else {
                                tr("Não registada")
                            }
                            val effectiveRequired = if (appSettings.minVersionCode > 0) appSettings.minVersionCode else serverCode
                            val deviceAlreadyUpdated = appSettings.forceUpdate &&
                                effectiveRequired > 0 &&
                                BuildConfig.VERSION_CODE >= effectiveRequired
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = if (deviceAlreadyUpdated) {
                                    Color(0xFFFEF3C7)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f)
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = trFormat(
                                            "Última no servidor: %s • Este aparelho: %s (build %d)",
                                            serverLabel,
                                            FormatUtils.formatDisplayVersion(BuildConfig.VERSION_CODE),
                                            BuildConfig.VERSION_CODE,
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (deviceAlreadyUpdated) Color(0xFF92400E) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = if (hasDirectApk) {
                                            tr("APK direto (GitHub): OK")
                                        } else {
                                            tr("APK direto (GitHub): Ausente (usa bit.ly)")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (hasDirectApk) Color(0xFF16A34A) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (deviceAlreadyUpdated) {
                                        Text(
                                            text = trFormat(
                                                "Nota: o aviso não aparece neste aparelho porque já está na build %d (exigida: %d).",
                                                BuildConfig.VERSION_CODE,
                                                effectiveRequired,
                                            ),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = Color(0xFF92400E),
                                        )
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = minVersionInput,
                                onValueChange = { raw -> minVersionInput = raw.filter { it.isDigit() }.take(6) },
                                label = { Text(tr("Versão mínima (opcional — build)")) },
                                placeholder = {
                                    val autoCode = latestAppVersion?.versionCode ?: 0
                                    Text(
                                        if (autoCode > 0) {
                                            trFormat("Automático: %s (build %d)", FormatUtils.formatDisplayVersion(autoCode), autoCode)
                                        } else {
                                            tr("Ex: 54 (ou deixe vazio)")
                                        },
                                    )
                                },
                                supportingText = {
                                    Text(tr("Deixe em branco para usar automaticamente a última versão publicada."))
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_min_version_input"),
                            )
                            Button(
                                onClick = {
                                    val parsedMin = if (minVersionInput.isBlank()) {
                                        0
                                    } else {
                                        minVersionInput.toIntOrNull()?.takeIf { it > 0 } ?: -1
                                    }
                                    if (parsedMin < 0) {
                                        Toast.makeText(
                                            context,
                                            AppI18n.get("Informe um número de build válido ou deixe em branco."),
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                        return@Button
                                    }
                                    onSetForceUpdate(true, "https://bit.ly/KonexaoOficial", parsedMin) { res ->
                                        res.onSuccess { updated ->
                                            val detail = if (updated.minVersionCode > 0) {
                                                "force_update = true • min_version_code = ${updated.minVersionCode}"
                                            } else {
                                                "force_update = true"
                                            }
                                            onRecordAuditLog(
                                                AdminAuditAction.TOGGLE_FORCE_UPDATE,
                                                "app_settings",
                                                detail,
                                            )
                                            Toast.makeText(
                                                context,
                                                AppI18n.get("Atualização obrigatória ativada no Supabase!"),
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                        }.onFailure { err ->
                                            Toast.makeText(
                                                context,
                                                err.message?.let { AppI18n.translateDynamic(it) }
                                                    ?: AppI18n.get("Erro ao atualizar app_settings."),
                                                Toast.LENGTH_LONG,
                                            ).show()
                                        }
                                    }
                                },
                                enabled = !isUpdatingForceUpdate && isCloudConfigured,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF16A34A),
                                    contentColor = Color.White,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("admin_force_update_button"),
                            ) {
                                if (isUpdatingForceUpdate) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                } else {
                                    Icon(Icons.Outlined.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                Text(tr("Forçar Atualização"))
                            }
                            if (appSettings.forceUpdate) {
                                OutlinedButton(
                                    onClick = {
                                        onSetForceUpdate(false, appSettings.downloadUrl, 0) { res ->
                                            res.onSuccess {
                                                onRecordAuditLog(
                                                    AdminAuditAction.TOGGLE_FORCE_UPDATE,
                                                    "app_settings",
                                                    "force_update = false",
                                                )
                                                Toast.makeText(
                                                    context,
                                                    AppI18n.get("Atualização obrigatória desativada."),
                                                    Toast.LENGTH_SHORT,
                                                ).show()
                                            }.onFailure { err ->
                                                Toast.makeText(
                                                    context,
                                                    err.message?.let { AppI18n.translateDynamic(it) }
                                                        ?: AppI18n.get("Erro ao desativar bloqueio."),
                                                    Toast.LENGTH_LONG,
                                                ).show()
                                            }
                                        }
                                    },
                                    enabled = !isUpdatingForceUpdate && isCloudConfigured,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("admin_disable_force_update_button"),
                                ) {
                                    Text(tr("Desativar Atualização Obrigatória"))
                                }
                            }
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 4.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = tr("Download interno (GitHub Releases)"),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = if (appSettings.inAppUpdateEnabled) {
                                            tr("Ativo: utilizadores atualizam dentro do app via GitHub. O link bit.ly fica para primeira instalação e fallback.")
                                        } else {
                                            tr("Desativado (modo Play Store): o botão Atualizar abre apenas o link externo.")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = appSettings.inAppUpdateEnabled,
                                    enabled = !isUpdatingForceUpdate && isCloudConfigured,
                                    onCheckedChange = { enabled ->
                                        onSetInAppUpdateEnabled(enabled) { res ->
                                            res.onSuccess {
                                                onRecordAuditLog(
                                                    AdminAuditAction.TOGGLE_FORCE_UPDATE,
                                                    "app_settings",
                                                    "in_app_update_enabled = $enabled",
                                                )
                                                Toast.makeText(
                                                    context,
                                                    if (enabled) {
                                                        AppI18n.get("Download interno ativado!")
                                                    } else {
                                                        AppI18n.get("Download interno desativado (modo externo / Play Store).")
                                                    },
                                                    Toast.LENGTH_SHORT,
                                                ).show()
                                            }.onFailure { err ->
                                                Toast.makeText(
                                                    context,
                                                    err.message?.let { AppI18n.translateDynamic(it) }
                                                        ?: AppI18n.get("Erro ao atualizar opção."),
                                                    Toast.LENGTH_LONG,
                                                ).show()
                                            }
                                        }
                                    },
                                    modifier = Modifier.testTag("admin_in_app_update_switch"),
                                )
                            }
                        }
                    }

                    if (canManagePaymentInfo) {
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
                                Text(
                                    text = tr("Coordenadas Bancárias de Recebimento"),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                )
                                Text(
                                    text = tr("Estes dados aparecem no carregamento da carteira e adesão ao Plano Vendedor (50 / 150 / 450 DT)."),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                OutlinedTextField(
                                    value = express,
                                    onValueChange = { express = it },
                                    label = { Text(tr("Multicaixa Express / Unitel Money / Afrimoney")) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                OutlinedTextField(
                                    value = iban,
                                    onValueChange = { iban = it },
                                    label = { Text(tr("IBAN para Transferência")) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                OutlinedTextField(
                                    value = beneficiary,
                                    onValueChange = { beneficiary = it },
                                    label = { Text(tr("Nome do Titular da Conta")) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Button(
                                    onClick = {
                                        onUpdatePaymentInfo(iban, express, beneficiary) {
                                            onRecordAuditLog(
                                                AdminAuditAction.UPDATE_PAYMENT_INFO,
                                                beneficiary.trim().ifBlank { "Konexão" },
                                                "Express: ${express.trim()} • IBAN: ${iban.trim().take(12)}...",
                                            )
                                            Toast.makeText(context, AppI18n.get("Coordenadas atualizadas!"), Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("admin_save_payment_info"),
                                ) {
                                    Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(tr("Guardar Dados de Recebimento"))
                                }
                            }
                        }
                    }
                }
            }

            AdminTabKey.STATISTICS -> {
                AdminStatisticsTab(
                    stats = macroStats,
                    selectedPeriod = selectedMacroStatsPeriod,
                    isLoading = isLoadingMacroStats,
                    errorMessage = macroStatsError,
                    onSelectPeriod = onSelectMacroStatsPeriod,
                    onRefresh = onRefreshMacroStats,
                )
            }

            AdminTabKey.DEVICES -> {
                AdminDevicesAnalyticsTab(
                    summary = deviceAnalytics,
                    isLoading = isLoadingDeviceAnalytics,
                    errorMessage = deviceAnalyticsError,
                    onRefresh = onRefreshDeviceAnalytics,
                )
            }

            AdminTabKey.PAYMENTS -> {
                // Tab: Receipts Verification Queue with Status Filters & Image-First + AI Dossier Below
                val filteredReceipts = remember(receipts, selectedReceiptFilter) {
                    receipts.filter { it.status == selectedReceiptFilter }
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = selectedReceiptFilter == ReceiptStatus.PENDING,
                            onClick = { selectedReceiptFilter = ReceiptStatus.PENDING },
                            label = { Text(trFormat("Pendentes (%d)", pendingReceiptsCount)) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("admin_filter_pending"),
                        )
                        FilterChip(
                            selected = selectedReceiptFilter == ReceiptStatus.APPROVED,
                            onClick = { selectedReceiptFilter = ReceiptStatus.APPROVED },
                            label = { Text(trFormat("Confirmados (%d)", approvedReceiptsCount)) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("admin_filter_approved"),
                        )
                        FilterChip(
                            selected = selectedReceiptFilter == ReceiptStatus.REJECTED,
                            onClick = { selectedReceiptFilter = ReceiptStatus.REJECTED },
                            label = { Text(trFormat("Rejeitados (%d)", rejectedReceiptsCount)) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("admin_filter_rejected"),
                        )
                    }

                    if (filteredReceipts.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Payments,
                                    contentDescription = null,
                                    modifier = Modifier.size(44.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                val emptyLabel = when (selectedReceiptFilter) {
                                    ReceiptStatus.APPROVED -> tr("Nenhum comprovativo confirmado ainda.")
                                    ReceiptStatus.REJECTED -> tr("Nenhum comprovativo rejeitado.")
                                    else -> tr("Nenhum comprovativo pendente.")
                                }
                                Text(
                                    text = emptyLabel,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(filteredReceipts, key = { it.id }) { receipt ->
                                val imageFile = remember(receipt.receiptImagePath) {
                                    repository.resolveMediaFile(receipt.receiptImagePath)?.takeIf { it.exists() }
                                }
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
                                                    text = receipt.sellerName,
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                )
                                                Text(
                                                    text = trFormat("Tel: %s • %s", receipt.sellerPhone, receipt.deviceId),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            val (badgeLabel, badgeColor) = when (receipt.status) {
                                                ReceiptStatus.APPROVED -> tr("Confirmado") to Color(0xFF2E7D32)
                                                ReceiptStatus.REJECTED -> tr("Rejeitado") to MaterialTheme.colorScheme.error
                                                else -> tr("Pendente") to Color(0xFFD98218)
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = badgeColor.copy(alpha = 0.14f),
                                            ) {
                                                Text(
                                                    text = badgeLabel,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = badgeColor,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                )
                                            }
                                        }

                                        val receiptTitle = when (receipt.planType) {
                                            SellerPlanType.WALLET_TOPUP -> if (receipt.amountKz > 0L) {
                                                trFormat("Carregamento de Carteira — %s", FormatUtils.formatDt(receipt.amountKz))
                                            } else {
                                                tr("Carregamento de Carteira — Valor a confirmar")
                                            }
                                            SellerPlanType.MONTHLY -> trFormat("Plano Mensal (30 dias) — %s", FormatUtils.formatDt(receipt.amountKz))
                                            SellerPlanType.DAILY -> trFormat("Plano Diário (24 horas) — %s", FormatUtils.formatDt(receipt.amountKz))
                                            else -> trFormat("Plano Semanal (7 dias) — %s", FormatUtils.formatDt(receipt.amountKz))
                                        }
                                        Text(
                                            text = receiptTitle,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.primary,
                                        )

                                        // 1. Imagem do Comprovativo PRIMEIRO (em cima)
                                        if (imageFile != null) {
                                            AsyncImage(
                                                model = ImageRequest.Builder(context).data(imageFile).build(),
                                                contentDescription = trFormat("Comprovativo %s", receipt.transactionRef),
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(190.dp)
                                                    .clip(MaterialTheme.shapes.medium)
                                                    .clickable { previewImageFilename = receipt.receiptImagePath },
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(96.dp)
                                                    .clip(MaterialTheme.shapes.medium)
                                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = tr("Pré-visualização do comprovativo indisponível localmente"),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }

                                        // 2. Dossiê Automático da IA LOGO POR BAIXO da imagem
                                        val (riskLabel, riskColor) = when (receipt.aiRiskLevel) {
                                            ReceiptAiRisk.LOW -> tr("IA: Risco Baixo") to Color(0xFF2E7D32)
                                            ReceiptAiRisk.MEDIUM -> tr("IA: Atenção") to Color(0xFFD98218)
                                            ReceiptAiRisk.HIGH -> tr("IA: Alto Risco") to MaterialTheme.colorScheme.error
                                            else -> tr("IA Pendente") to MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                        Surface(
                                            shape = MaterialTheme.shapes.medium,
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("admin_ai_dossier_${receipt.id}"),
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(5.dp),
                                            ) {
                                                Text(
                                                    text = tr("Dossiê Automático da IA"),
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Surface(
                                                        shape = RoundedCornerShape(999.dp),
                                                        color = riskColor.copy(alpha = 0.14f),
                                                    ) {
                                                        Text(
                                                            text = riskLabel,
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                            color = riskColor,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                        )
                                                    }
                                                    Text(
                                                        text = if (receipt.destinationMatches) tr("✓ Destino confere") else tr("⚠ Conferir destino"),
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                        color = if (receipt.destinationMatches) Color(0xFF2E7D32) else Color(0xFFD98218),
                                                    )
                                                }
                                                Text(
                                                    text = trFormat("Titular Pagador: %s", receipt.payerName.ifBlank { tr("Não lido") }),
                                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                                )
                                                Text(
                                                    text = trFormat(
                                                        "Valor Lido: %s",
                                                        if (receipt.amountKz > 0L) FormatUtils.formatDt(receipt.amountKz) else tr("A confirmar manualmente"),
                                                    ),
                                                    style = MaterialTheme.typography.bodySmall,
                                                )
                                                Text(
                                                    text = trFormat("Data/Hora: %s", receipt.txDateTime.ifBlank { FormatUtils.formatDate(receipt.createdAt) }),
                                                    style = MaterialTheme.typography.bodySmall,
                                                )
                                                Text(
                                                    text = trFormat("Canal/Banco: %s • Op.: %s", receipt.bankChannel.ifBlank { tr("Não identificado") }, receipt.transactionRef),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                                if (receipt.aiDossierSummary.isNotBlank()) {
                                                    Text(
                                                        text = "🤖 ${trDynamic(receipt.aiDossierSummary)}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                    )
                                                }
                                                if (receipt.status == ReceiptStatus.REJECTED && receipt.rejectionReason.isNotBlank()) {
                                                    Text(
                                                        text = trFormat("Motivo da rejeição: %s", trDynamic(receipt.rejectionReason)),
                                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                                        color = MaterialTheme.colorScheme.error,
                                                    )
                                                }
                                            }
                                        }

                                        if (receipt.status == ReceiptStatus.PENDING) {
                                            val needsManualAmount = receipt.planType == SellerPlanType.WALLET_TOPUP && receipt.amountKz <= 0L
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                OutlinedButton(
                                                    onClick = { receiptToReject = receipt },
                                                    colors = ButtonDefaults.outlinedButtonColors(
                                                        contentColor = MaterialTheme.colorScheme.error,
                                                    ),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("admin_reject_receipt_${receipt.id}"),
                                                ) {
                                                    Icon(Icons.Outlined.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(tr("Rejeitar"))
                                                }
                                                Button(
                                                    onClick = {
                                                        if (needsManualAmount) {
                                                            receiptToConfirmAmount = receipt
                                                        } else {
                                                            onApproveReceipt(receipt, null)
                                                            onRecordAuditLog(
                                                                AdminAuditAction.APPROVE_RECEIPT,
                                                                receipt.sellerName.ifBlank { receipt.id },
                                                                "${FormatUtils.formatDt(receipt.amountKz)} • ${receipt.planType}",
                                                            )
                                                            val msg = if (receipt.planType == SellerPlanType.WALLET_TOPUP) {
                                                                AppI18n.format("Saldo de %s creditado na carteira!", FormatUtils.formatDt(receipt.amountKz))
                                                            } else {
                                                                AppI18n.get("Plano ativado e vendedor notificado!")
                                                            }
                                                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                                        }
                                                    },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("admin_approve_receipt_${receipt.id}"),
                                                ) {
                                                    Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        when {
                                                            needsManualAmount -> tr("Confirmar DT")
                                                            receipt.planType == SellerPlanType.WALLET_TOPUP -> trFormat("Aprovar (%s)", FormatUtils.formatDt(receipt.amountKz))
                                                            else -> tr("Aprovar")
                                                        },
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AdminTabKey.BI_PRODUCTS -> {
                // Tab: BI Verification + Catalog Moderation
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    if (canReviewBi) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = trFormat("Verificações Pendentes (%d)", pendingVerifications.size),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                )
                                IconButton(
                                    onClick = onRefreshPendingVerifications,
                                    enabled = !isLoadingPendingVerifications,
                                    modifier = Modifier.testTag("admin_refresh_pending_bi"),
                                ) {
                                    if (isLoadingPendingVerifications) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Outlined.Refresh, contentDescription = tr("Atualizar pendentes"))
                                    }
                                }
                            }
                        }

                        if (!pendingVerificationsError.isNullOrBlank()) {
                            item {
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = trDynamic(pendingVerificationsError),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(12.dp),
                                    )
                                }
                            }
                        }

                        if (isLoadingPendingVerifications && pendingVerifications.isEmpty()) {
                            item {
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                        Text(tr("A carregar documentos pendentes de todos os dispositivos..."), style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        } else if (pendingVerifications.isEmpty()) {
                            item {
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = tr("Nenhum pedido de verificação pendente no momento."),
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(14.dp),
                                    )
                                }
                            }
                        } else {
                            items(pendingVerifications, key = { it.deviceId }) { item ->
                                val isBusy = busyBiDeviceId == item.deviceId
                                val targetLabel = when (item.targetVerificationTier.uppercase()) {
                                    SellerTier.COMPANY -> tr("Empresa")
                                    SellerTier.STORE -> tr("Loja")
                                    else -> tr("Verificado")
                                }
                                val submittedDate = remember(item.submittedAt, currentLanguage) {
                                    if (item.submittedAt > 0L) {
                                        SimpleDateFormat("dd/MM/yyyy HH:mm", AppLanguage.localeFor(currentLanguage)).format(Date(item.submittedAt))
                                    } else {
                                        AppI18n.get("Recente", currentLanguage)
                                    }
                                }
                                val (recLabel, recColor) = when (item.aiRecommendation.uppercase()) {
                                    "APPROVE" -> tr("IA Recomenda: Aprovar") to Color(0xFF16A34A)
                                    "REJECT" -> tr("IA Recomenda: Rejeitar") to Color(0xFFDC2626)
                                    else -> tr("IA: Revisão Manual") to Color(0xFFD97706)
                                }
                                val confidencePct = (item.aiConfidence * 100).toInt().coerceIn(0, 100)

                                Card(
                                    shape = MaterialTheme.shapes.large,
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large)
                                        .testTag("admin_pending_bi_card_${item.deviceId}"),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Icon(Icons.Outlined.Badge, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${item.name} • $targetLabel",
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                )
                                                val docMeta = buildString {
                                                    if (item.biNumber.isNotBlank()) append("BI: ${item.biNumber}")
                                                    if (item.companyNif.isNotBlank()) {
                                                        if (isNotEmpty()) append(" • ")
                                                        append("NIF: ${item.companyNif}")
                                                    }
                                                    if (item.contact.isNotBlank()) {
                                                        if (isNotEmpty()) append(" • ")
                                                        append(item.contact)
                                                    }
                                                }
                                                Text(
                                                    text = docMeta.ifBlank { item.deviceId },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                                Text(
                                                    text = trFormat("Enviado em %s • Toque numa foto para ampliar", submittedDate),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }

                                        // Selo de recomendação da IA + confiança
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = recColor.copy(alpha = 0.14f),
                                            ) {
                                                Text(
                                                    text = "$recLabel (${confidencePct}%)",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = recColor,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                )
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                            ) {
                                                Text(
                                                    text = trFormat("Destino: %s", targetLabel),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                )
                                            }
                                        }

                                        val aiNarrative = item.aiReason.ifBlank { item.aiVerificationSummary }
                                        if (aiNarrative.isNotBlank()) {
                                            Surface(
                                                shape = MaterialTheme.shapes.small,
                                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Text(
                                                    text = trDynamic(aiNarrative),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(10.dp),
                                                )
                                            }
                                        }

                                        // Documentos assinados (BI Frente | BI Verso | Selfie + documentos extras)
                                        val primaryThumbs = listOf(
                                            tr("BI Frente") to item.signedBiFront,
                                            tr("BI Verso") to item.signedBiBack,
                                            tr("Selfie") to item.signedSelfie,
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            primaryThumbs.forEach { (label, signedUrl) ->
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                                ) {
                                                    if (signedUrl.isNotBlank()) {
                                                        AsyncImage(
                                                            model = ImageRequest.Builder(context).data(signedUrl).crossfade(true).build(),
                                                            contentDescription = label,
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .height(104.dp)
                                                                .clip(MaterialTheme.shapes.small)
                                                                .clickable { previewImageFilename = signedUrl },
                                                        )
                                                    } else {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .height(104.dp)
                                                                .clip(MaterialTheme.shapes.small)
                                                                .background(MaterialTheme.colorScheme.surfaceVariant),
                                                            contentAlignment = Alignment.Center,
                                                        ) {
                                                            Text(tr("Sem foto"), style = MaterialTheme.typography.labelSmall)
                                                        }
                                                    }
                                                    Text(
                                                        text = label,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    )
                                                }
                                            }
                                        }

                                        val extraDocs = item.signedDocuments.filter {
                                            it.role != "bi_front" && it.role != "bi_back" && it.role != "selfie"
                                        }
                                        val allDossierEntries = buildList {
                                            if (item.signedBiFront.isNotBlank()) add("bi_front" to item.signedBiFront)
                                            if (item.signedBiBack.isNotBlank()) add("bi_back" to item.signedBiBack)
                                            if (item.signedSelfie.isNotBlank()) add("selfie" to item.signedSelfie)
                                            extraDocs.forEach { add(it.role to it.signedUrl) }
                                        }
                                        if (allDossierEntries.isNotEmpty()) {
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(
                                                    text = "${tr("Documentos do Dossiê")} (${allDossierEntries.size})",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                                Text(
                                                    text = tr("Toque num documento para ver os dados extraídos e a foto"),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                                allDossierEntries.forEach { (roleKey, docUrl) ->
                                                    val label = tr(com.example.data.documentRoleLabel(roleKey))
                                                    val meta = item.extractedDocuments.firstOrNull {
                                                        it.role.equals(roleKey, ignoreCase = true)
                                                    }
                                                    Surface(
                                                        shape = MaterialTheme.shapes.small,
                                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clip(MaterialTheme.shapes.small)
                                                            .clickable {
                                                                selectedDossierDoc = Triple(label, docUrl, meta)
                                                            }
                                                            .minimumInteractiveComponentSize()
                                                            .testTag("admin_dossier_doc_${item.deviceId}_$roleKey"),
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Outlined.Badge,
                                                                contentDescription = null,
                                                                tint = MaterialTheme.colorScheme.primary,
                                                                modifier = Modifier.size(18.dp),
                                                            )
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Text(
                                                                    text = label,
                                                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                                    color = MaterialTheme.colorScheme.onSurface,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis,
                                                                )
                                                                val sub = buildString {
                                                                    if (!meta?.documentNumber.isNullOrBlank()) append(meta?.documentNumber)
                                                                    if (!meta?.expiryDate.isNullOrBlank()) {
                                                                        if (isNotEmpty()) append(" • ")
                                                                        append("${tr("Prazo de validade")}: ${meta?.expiryDate}")
                                                                    }
                                                                }
                                                                if (sub.isNotBlank()) {
                                                                    Text(
                                                                        text = sub,
                                                                        style = MaterialTheme.typography.labelSmall,
                                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                        maxLines = 1,
                                                                        overflow = TextOverflow.Ellipsis,
                                                                    )
                                                                }
                                                            }
                                                            if (meta?.isExpired == true) {
                                                                Surface(
                                                                    shape = RoundedCornerShape(999.dp),
                                                                    color = MaterialTheme.colorScheme.errorContainer,
                                                                ) {
                                                                    Text(
                                                                        text = tr("VENCIDO"),
                                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                                        color = MaterialTheme.colorScheme.error,
                                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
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
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            OutlinedButton(
                                                enabled = !isBusy,
                                                onClick = { biItemToReject = item },
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("admin_reject_bi_button_${item.deviceId}"),
                                            ) {
                                                Text(tr("Rejeitar"))
                                            }
                                            Button(
                                                enabled = !isBusy,
                                                onClick = {
                                                    busyBiDeviceId = item.deviceId
                                                    onApproveBi(item.deviceId) { res ->
                                                        busyBiDeviceId = null
                                                        res.onSuccess {
                                                            onRecordAuditLog(
                                                                AdminAuditAction.APPROVE_BI,
                                                                item.name,
                                                                "Nível: $targetLabel",
                                                            )
                                                            Toast.makeText(
                                                                context,
                                                                AppI18n.format("Conta %s aprovada como %s! Ficheiros mantidos para auditoria.", item.name, targetLabel),
                                                                Toast.LENGTH_SHORT,
                                                            ).show()
                                                        }.onFailure { err ->
                                                            Toast.makeText(
                                                                context,
                                                                err.message?.let { AppI18n.translateDynamic(it) } ?: AppI18n.get("Erro ao aprovar verificação."),
                                                                Toast.LENGTH_LONG,
                                                            ).show()
                                                        }
                                                    }
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("admin_approve_bi_button_${item.deviceId}"),
                                            ) {
                                                if (isBusy) {
                                                    CircularProgressIndicator(
                                                        modifier = Modifier.size(16.dp),
                                                        strokeWidth = 2.dp,
                                                        color = MaterialTheme.colorScheme.onPrimary,
                                                    )
                                                } else {
                                                    Text(tr("Aprovar ✓"))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (canModerateProducts) {
                        adminUnifiedPublicationsModerationItems(
                            items = filteredModerationItems,
                            totalCount = allModerationItems.size,
                            searchQuery = modSearchQuery,
                            onSearchQueryChange = { modSearchQuery = it },
                            typeFilter = modTypeFilter,
                            onTypeFilterChange = { modTypeFilter = it },
                            currentLanguage = currentLanguage,
                            onOpenProduct = onOpenProduct,
                            onOpenSocialPost = onOpenSocialPost,
                            onRequestDelete = { itemPendingModDelete = it },
                        )
                    }
                }
            }

            AdminTabKey.ACCOUNTS -> {
                AdminAccountsTab(
                    products = products,
                    socialPosts = socialPosts,
                    canReviewBi = canReviewBi,
                    isCloudConfigured = isCloudConfigured,
                    onSearchAccounts = onSearchAccounts,
                    onRejectBi = onRejectBi,
                    onRecordAudit = onRecordAuditLog,
                )
            }

            AdminTabKey.REPORTS -> {
                AdminFeedbackReportsTab(
                    reports = feedbackReports,
                    products = products,
                    socialPosts = socialPosts,
                    canModerateContent = canModerateProducts,
                    onResolveReport = { reportId ->
                        onResolveFeedbackReport(reportId)
                        onRecordAuditLog(AdminAuditAction.RESOLVE_REPORT, reportId, "Denúncia marcada como resolvida.")
                    },
                    onDeleteProduct = { product ->
                        onDeleteProduct(product)
                        onRecordAuditLog(AdminAuditAction.DELETE_OFFER, product.title.ifBlank { product.id }, product.sellerName)
                    },
                    onDeleteSocialPost = { post ->
                        onDeleteSocialPost(post)
                        onRecordAuditLog(AdminAuditAction.DELETE_POST, post.title.ifBlank { post.id }, post.authorName)
                    },
                    onOpenProduct = onOpenProduct,
                    onOpenSocialPost = onOpenSocialPost,
                )
            }

            AdminTabKey.INSIGHTS -> {
                AdminInsightsAndBroadcastTab(
                    demands = searchDemands,
                    isCloudConfigured = isCloudConfigured,
                    canSendBroadcast = canManageAdmins || isSuperAdmin,
                    onRefreshDemands = onRefreshSearchDemands,
                    onSendBroadcast = onSendGlobalBroadcast,
                    onRecordAudit = onRecordAuditLog,
                )
            }

            AdminTabKey.TEAM -> {
                AdminTeamTab(
                    members = adminMembers,
                    onSaveMember = { email, displayName, password, role, canRevPay, canRevBi, canModProd, canManPay, canManAdm, isActive, cb ->
                        onSaveAdminMember(email, displayName, password, role, canRevPay, canRevBi, canModProd, canManPay, canManAdm, isActive) { res ->
                            res.onSuccess {
                                onRecordAuditLog(
                                    AdminAuditAction.SAVE_ADMIN_MEMBER,
                                    email,
                                    "$displayName • $role • ${if (isActive) "Ativo" else "Inativo"}",
                                )
                            }
                            cb(res)
                        }
                    },
                    onRemoveMember = { email, cb ->
                        onRemoveAdminMember(email) { res ->
                            res.onSuccess {
                                onRecordAuditLog(AdminAuditAction.REMOVE_ADMIN_MEMBER, email, "Acesso administrativo revogado")
                            }
                            cb(res)
                        }
                    },
                )
            }

            AdminTabKey.AUDIT -> {
                AdminAuditLogTab(logs = auditLogs)
            }

            AdminTabKey.AI_AGENTS -> {
                SeedAgentsAdminTab(
                    agents = seedAgents,
                    onUpdateAgent = onUpdateSeedAgent,
                    onTriggerAgentPost = onTriggerSeedAgentPost,
                    aiModelTestResults = aiModelTestResults,
                    isTestingAiModels = isTestingAiModels,
                    onRunAiModelsTest = onRunAiModelsTest,
                    onPublishDueSlots = onPublishDueSlots,
                )
            }
        }
    }

    itemPendingModDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { itemPendingModDelete = null },
            title = { Text(tr("Eliminar esta publicação?")) },
            text = {
                Text(
                    target.title.ifBlank { trDynamic(PublishAttachmentCodec.friendlyPreviewText(target.preview)).take(80) },
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        when (target) {
                            is AdminModerationItem.Offer -> {
                                onDeleteProduct(target.product)
                                onRecordAuditLog(
                                    AdminAuditAction.DELETE_OFFER,
                                    target.product.title.ifBlank { target.product.id },
                                    target.product.sellerName,
                                )
                            }
                            is AdminModerationItem.Social -> {
                                onDeleteSocialPost(target.post)
                                onRecordAuditLog(
                                    AdminAuditAction.DELETE_POST,
                                    target.post.title.ifBlank { target.post.id },
                                    target.post.authorName,
                                )
                            }
                        }
                        itemPendingModDelete = null
                        Toast.makeText(context, AppI18n.get("Publicação removida pelo admin."), Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("admin_mod_confirm_delete"),
                ) {
                    Text(tr("Remover"))
                }
            },
            dismissButton = {
                TextButton(onClick = { itemPendingModDelete = null }) {
                    Text(tr("Cancelar"))
                }
            },
        )
    }

    // Fullscreen Receipt / BI / Signed URL Image Preview Dialog
    previewImageFilename?.let { pathOrUrl ->
        val isRemoteUrl = pathOrUrl.startsWith("https://") || pathOrUrl.startsWith("http://")
        val file = remember(pathOrUrl, isRemoteUrl) {
            if (isRemoteUrl) null else repository.resolveMediaFile(pathOrUrl)
        }
        val imageData: Any? = if (isRemoteUrl) pathOrUrl else file?.takeIf { it.exists() }
        AlertDialog(
            onDismissRequest = { previewImageFilename = null },
            confirmButton = {
                TextButton(onClick = { previewImageFilename = null }) {
                    Text(tr("Fechar"))
                }
            },
            text = {
                if (imageData != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(imageData).crossfade(true).build(),
                        contentDescription = tr("Documento ampliado"),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(380.dp),
                    )
                } else {
                    Text(tr("Imagem indisponível."), style = MaterialTheme.typography.bodySmall)
                }
            },
        )
    }

    // Reject Receipt Dialog
    receiptToReject?.let { receipt ->
        val defaultRejectReason = tr("Valor não confirmado na conta bancária")
        var reason by remember(receipt.id) { mutableStateOf(defaultRejectReason) }
        AlertDialog(
            onDismissRequest = { receiptToReject = null },
            title = { Text(tr("Rejeitar Comprovativo")) },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text(tr("Motivo para o vendedor")) },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRejectReceipt(receipt, reason)
                        onRecordAuditLog(
                            AdminAuditAction.REJECT_RECEIPT,
                            receipt.sellerName.ifBlank { receipt.id },
                            reason,
                        )
                        receiptToReject = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Text(tr("Rejeitar"))
                }
            },
            dismissButton = {
                TextButton(onClick = { receiptToReject = null }) {
                    Text(tr("Cancelar"))
                }
            },
        )
    }

    // Confirm Manual DT Amount Dialog (fallback when AI didn't extract amount)
    receiptToConfirmAmount?.let { receipt ->
        var amountInput by remember(receipt.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { receiptToConfirmAmount = null },
            title = { Text(tr("Confirmar Valor em DT")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = trFormat(
                            "Introduza o valor exato em DT lido na imagem do comprovativo de %s (mínimo %d DT):",
                            receipt.sellerName,
                            ProductRepository.MIN_TOPUP_DT,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { raw -> amountInput = raw.filter { it.isDigit() }.take(8) },
                        label = { Text(tr("Valor em DT (1 DT = 1 Kz)")) },
                        placeholder = { Text(tr("Ex: 1000")) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = amountInput.toLongOrNull() ?: 0L
                        if (parsed < ProductRepository.MIN_TOPUP_DT) {
                            Toast.makeText(
                                context,
                                AppI18n.format("O valor mínimo de carregamento é %d DT.", ProductRepository.MIN_TOPUP_DT),
                                Toast.LENGTH_SHORT,
                            ).show()
                            return@Button
                        }
                        onApproveReceipt(receipt, parsed)
                        onRecordAuditLog(
                            AdminAuditAction.APPROVE_RECEIPT,
                            receipt.sellerName.ifBlank { receipt.id },
                            "${FormatUtils.formatDt(parsed)} • ${receipt.planType}",
                        )
                        receiptToConfirmAmount = null
                        Toast.makeText(
                            context,
                            AppI18n.format("Saldo de %s creditado!", FormatUtils.formatDt(parsed)),
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                ) {
                    Text(tr("Creditar DT"))
                }
            },
            dismissButton = {
                TextButton(onClick = { receiptToConfirmAmount = null }) {
                    Text(tr("Cancelar"))
                }
            },
        )
    }

    selectedDossierDoc?.let { (docLabel, signedUrl, extracted) ->
        AlertDialog(
            onDismissRequest = { selectedDossierDoc = null },
            title = {
                Text(
                    text = docLabel,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (signedUrl.isNotBlank()) {
                        AsyncImage(
                            model = ImageRequest.Builder(context).data(signedUrl).crossfade(true).build(),
                            contentDescription = docLabel,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(MaterialTheme.shapes.medium)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .clickable {
                                    previewImageFilename = signedUrl
                                },
                        )
                    }
                    Text(
                        text = tr("Dados extraídos pela IA"),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    if (extracted == null) {
                        Text(
                            text = tr("Sem dados extraídos pela IA para este documento."),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        if (extracted.isExpired) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = tr("VENCIDO"),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                        val rows = listOfNotNull(
                            extracted.docType.takeIf { it.isNotBlank() }?.let { tr("Tipo de documento") to it },
                            extracted.documentNumber.takeIf { it.isNotBlank() }?.let { tr("Número") to it },
                            extracted.holderOrCompanyName.takeIf { it.isNotBlank() }?.let { tr("Entidade / Nome") to it },
                            extracted.issueDate.takeIf { it.isNotBlank() }?.let { tr("Data de emissão") to it },
                            extracted.expiryDate.takeIf { it.isNotBlank() }?.let { tr("Prazo de validade") to it },
                            extracted.summary.takeIf { it.isNotBlank() }?.let { tr("Resumo") to it },
                        )
                        if (rows.isEmpty()) {
                            Text(
                                text = tr("Sem dados extraídos pela IA para este documento."),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            rows.forEach { (k, v) ->
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = k,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = v,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedDossierDoc = null }) {
                    Text(tr("Fechar"))
                }
            },
        )
    }

    // Reject BI Dialog (por item remoto de qualquer dispositivo)
    biItemToReject?.let { targetItem ->
        val fallbackBiReason = tr("Foto do BI desfocada ou selfie não coincide")
        var reason by remember(targetItem.deviceId) {
            mutableStateOf(
                targetItem.aiReason.takeIf { targetItem.aiRecommendation == "REJECT" && it.isNotBlank() }
                    ?: fallbackBiReason,
            )
        }
        AlertDialog(
            onDismissRequest = { biItemToReject = null },
            title = { Text(trFormat("Recusar Verificação (%s)", targetItem.name)) },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text(tr("Motivo para o utilizador")) },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val targetId = targetItem.deviceId
                        val targetName = targetItem.name
                        biItemToReject = null
                        busyBiDeviceId = targetId
                        onRejectBi(targetId, reason) { res ->
                            busyBiDeviceId = null
                            res.onSuccess {
                                onRecordAuditLog(AdminAuditAction.REJECT_BI, targetName, reason)
                                Toast.makeText(context, AppI18n.get("Verificação recusada."), Toast.LENGTH_SHORT).show()
                            }.onFailure { err ->
                                Toast.makeText(
                                    context,
                                    err.message?.let { AppI18n.translateDynamic(it) } ?: AppI18n.get("Erro ao recusar verificação."),
                                    Toast.LENGTH_LONG,
                                ).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Text(tr("Rejeitar"))
                }
            },
            dismissButton = {
                TextButton(onClick = { biItemToReject = null }) {
                    Text(tr("Cancelar"))
                }
            },
        )
    }
}

@Composable
private fun AdminMetricCard(
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SuperAdminInstalledDevicesCard(
    stats: SuperAdminDeviceStats?,
    isLoading: Boolean,
    errorMessage: String?,
    isCloudConfigured: Boolean,
    onRefresh: () -> Unit,
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large)
            .testTag("admin_device_stats_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.PhoneAndroid,
                                contentDescription = tr("Dispositivos Instalados"),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Column {
                        Text(
                            text = tr("Dispositivos Instalados (Super Admin)"),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                        Text(
                            text = tr("Inclui aparelhos que instalaram com ou sem registo de conta."),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(
                    onClick = onRefresh,
                    enabled = !isLoading && isCloudConfigured,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("admin_refresh_device_stats_button"),
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = tr("Atualizar contagem de dispositivos"),
                        )
                    }
                }
            }

            if (!isCloudConfigured) {
                Text(
                    text = tr("Modo local ativo. Ligue o Supabase para contabilizar todos os dispositivos instalados."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else if (!errorMessage.isNullOrBlank() && stats == null) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            } else if (stats == null) {
                Text(
                    text = if (isLoading) tr("A consultar dispositivos no servidor...") else tr("Toque em atualizar para ver os dispositivos instalados."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DeviceKpiBox(
                        label = tr("Dispositivos"),
                        value = "${stats.totalDevices}",
                        subtitle = trFormat("%d instal.", stats.totalInstallations),
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                    DeviceKpiBox(
                        label = tr("Registados"),
                        value = "${stats.registeredDevices}",
                        subtitle = tr("Com conta"),
                        accent = Color(0xFF16A34A),
                        modifier = Modifier.weight(1f),
                    )
                    DeviceKpiBox(
                        label = tr("Sem Registo"),
                        value = "${stats.unregisteredDevices}",
                        subtitle = tr("Visitantes"),
                        accent = Color(0xFFD98218),
                        modifier = Modifier.weight(1f),
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DeviceKpiBox(
                        label = tr("Ativos 24h"),
                        value = "${stats.activeLast24h}",
                        subtitle = tr("Último dia"),
                        accent = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f),
                    )
                    DeviceKpiBox(
                        label = tr("Ativos 7d"),
                        value = "${stats.activeLast7d}",
                        subtitle = tr("Última semana"),
                        accent = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f),
                    )
                    DeviceKpiBox(
                        label = tr("Novos 24h"),
                        value = "${stats.newToday}",
                        subtitle = tr("Novas instal."),
                        accent = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.weight(1f),
                    )
                }

                if (stats.byProvince.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = tr("Dispositivos por Província"),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            stats.byProvince.forEach { item ->
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                ) {
                                    Text(
                                        text = "${item.label}: ${item.count}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                if (stats.byVersion.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = tr("Versões Instaladas"),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            stats.byVersion.forEach { item ->
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                ) {
                                    Text(
                                        text = "v${item.label}: ${item.count}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeviceKpiBox(
    label: String,
    value: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = accent.copy(alpha = 0.09f),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
