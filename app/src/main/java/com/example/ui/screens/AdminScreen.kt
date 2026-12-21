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
import com.example.data.AdminConfigEntity
import com.example.data.AdminMacroStats
import com.example.data.AdminMemberEntity
import com.example.data.AdminStatsPeriod
import com.example.data.AppSettingsInfo
import com.example.data.BiVerificationStatus
import com.example.data.DeviceAnalyticsSummary
import com.example.data.GeneratedAgentPost
import com.example.data.PaymentReceiptEntity
import com.example.data.PendingVerificationItem
import com.example.data.ProductEntity
import com.example.data.ProductRepository
import com.example.data.ReceiptAiRisk
import com.example.data.ReceiptStatus
import com.example.data.SeedAgentConfigEntity
import com.example.data.SellerPlanType
import com.example.data.SellerProfileEntity
import com.example.data.SellerTier
import com.example.data.SuperAdminDeviceStats
import com.example.ui.components.AdminDevicesAnalyticsTab
import com.example.ui.components.AdminReceiptsDashboard
import com.example.ui.components.AdminStatisticsTab
import com.example.ui.components.AdminTeamTab
import com.example.ui.components.SeedAgentsAdminTab
import com.example.util.FormatUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(
    isAuthenticated: Boolean,
    currentAdmin: AdminMemberEntity?,
    adminConfig: AdminConfigEntity?,
    adminMembers: List<AdminMemberEntity>,
    sellerProfile: SellerProfileEntity?,
    receipts: List<PaymentReceiptEntity>,
    products: List<ProductEntity>,
    totalStorageBytes: Long,
    repository: ProductRepository,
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
    isUpdatingForceUpdate: Boolean = false,
    onSetForceUpdate: (Boolean, String, (Result<AppSettingsInfo>) -> Unit) -> Unit = { _, _, cb -> cb(Result.success(AppSettingsInfo())) },
    modifier: Modifier = Modifier,
) {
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
                            currentAdmin?.roleLabel() ?: "Painel Administrativo"
                        } else {
                            "Acesso de Administração"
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
                            contentDescription = "Voltar",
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
                                contentDescription = "Sair do Admin",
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
                    sellerProfile = sellerProfile,
                    receipts = receipts,
                    products = products,
                    totalStorageBytes = totalStorageBytes,
                    repository = repository,
                    onApproveReceipt = onApproveReceipt,
                    onRejectReceipt = onRejectReceipt,
                    onApproveBi = onApproveBi,
                    onRejectBi = onRejectBi,
                    pendingVerifications = pendingVerifications,
                    isLoadingPendingVerifications = isLoadingPendingVerifications,
                    pendingVerificationsError = pendingVerificationsError,
                    onRefreshPendingVerifications = onRefreshPendingVerifications,
                    onDeleteProduct = onDeleteProduct,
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
                    isUpdatingForceUpdate = isUpdatingForceUpdate,
                    onSetForceUpdate = onSetForceUpdate,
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
            text = if (hasAdminAccount) "Login de Administração" else "Ativar Administrador Principal",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
        )

        Text(
            text = if (hasAdminAccount) {
                "Entre com o seu e-mail e senha autorizados pela administração da Konexão."
            } else {
                "Primeiro acesso: defina o e-mail e a senha do Administrador Principal para proteger este painel e gerir cargos."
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
            label = { Text("E-mail de Administrador") },
            placeholder = { Text("ex: seuemail@dominio.com") },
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
            label = { Text("Senha") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { showPassword = !showPassword }) {
                    Icon(
                        imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = if (showPassword) "Ocultar senha" else "Mostrar senha",
                    )
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_password_input"),
        )

        if (errorMsg != null) {
            Text(
                text = errorMsg ?: "",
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
                            errorMsg = err.message ?: "Dados inválidos."
                        }
                    }
                } else {
                    onLoginAdmin(email, password) { ok ->
                        if (!ok) {
                            errorMsg = "E-mail ou senha incorretos."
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
            Text(if (hasAdminAccount) "Entrar no Painel" else "Guardar e Entrar")
        }
    }
}

private enum class AdminTabKey { SUMMARY, STATISTICS, DEVICES, PAYMENTS, BI_PRODUCTS, TEAM, AI_AGENTS }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminDashboardPane(
    currentAdmin: AdminMemberEntity?,
    adminConfig: AdminConfigEntity?,
    adminMembers: List<AdminMemberEntity>,
    sellerProfile: SellerProfileEntity?,
    receipts: List<PaymentReceiptEntity>,
    products: List<ProductEntity>,
    totalStorageBytes: Long,
    repository: ProductRepository,
    onApproveReceipt: (PaymentReceiptEntity, Long?) -> Unit,
    onRejectReceipt: (PaymentReceiptEntity, String) -> Unit,
    onApproveBi: (deviceId: String, onResult: (Result<Unit>) -> Unit) -> Unit,
    onRejectBi: (deviceId: String, reason: String, onResult: (Result<Unit>) -> Unit) -> Unit,
    pendingVerifications: List<PendingVerificationItem> = emptyList(),
    isLoadingPendingVerifications: Boolean = false,
    pendingVerificationsError: String? = null,
    onRefreshPendingVerifications: () -> Unit = {},
    onDeleteProduct: (ProductEntity) -> Unit,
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
    isUpdatingForceUpdate: Boolean = false,
    onSetForceUpdate: (Boolean, String, (Result<AppSettingsInfo>) -> Unit) -> Unit = { _, _, cb -> cb(Result.success(AppSettingsInfo())) },
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val canReviewPayments = currentAdmin?.canReviewPayments ?: true
    val canReviewBi = currentAdmin?.canReviewBi ?: true
    val canModerateProducts = currentAdmin?.canModerateProducts ?: true
    val canManagePaymentInfo = currentAdmin?.canManagePaymentInfo ?: true
    val canManageAdmins = currentAdmin?.canManageAdmins ?: true
    val isSuperAdmin = currentAdmin?.isPrimary == true || canManageAdmins

    LaunchedEffect(currentAdmin?.email, isSuperAdmin, isCloudConfigured) {
        if (isSuperAdmin && isCloudConfigured && deviceStats == null && !isLoadingDeviceStats) {
            onRefreshDeviceStats()
        }
    }

    val visibleTabs = remember(canReviewPayments, canReviewBi, canModerateProducts, canManageAdmins) {
        buildList {
            add(AdminTabKey.SUMMARY)
            add(AdminTabKey.STATISTICS)
            add(AdminTabKey.DEVICES)
            if (canReviewPayments) add(AdminTabKey.PAYMENTS)
            if (canReviewBi || canModerateProducts) add(AdminTabKey.BI_PRODUCTS)
            if (canManageAdmins) add(AdminTabKey.TEAM)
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

    var selectedReceiptFilter by remember { mutableStateOf(ReceiptStatus.PENDING) }
    var previewImageFilename by remember { mutableStateOf<String?>(null) }
    var receiptToReject by remember { mutableStateOf<PaymentReceiptEntity?>(null) }
    var receiptToConfirmAmount by remember { mutableStateOf<PaymentReceiptEntity?>(null) }
    var biItemToReject by remember { mutableStateOf<PendingVerificationItem?>(null) }
    var busyBiDeviceId by remember { mutableStateOf<String?>(null) }

    Column(modifier = modifier) {
        PrimaryScrollableTabRow(
            selectedTabIndex = selectedTabIdx.coerceIn(0, (visibleTabs.size - 1).coerceAtLeast(0)),
            edgePadding = 12.dp,
        ) {
            visibleTabs.forEachIndexed { idx, tab ->
                val label = when (tab) {
                    AdminTabKey.SUMMARY -> "Resumo"
                    AdminTabKey.STATISTICS -> "Estatísticas"
                    AdminTabKey.DEVICES -> "Dispositivos"
                    AdminTabKey.PAYMENTS -> if (pendingReceiptsCount > 0) "Recibos ($pendingReceiptsCount)" else "Recibos"
                    AdminTabKey.BI_PRODUCTS -> if (pendingBiCount > 0) "BI ($pendingBiCount) & Itens" else "BI & Itens"
                    AdminTabKey.TEAM -> "Equipa (${adminMembers.size})"
                    AdminTabKey.AI_AGENTS -> "Agentes IA"
                }
                Tab(
                    selected = selectedTabIdx == idx,
                    onClick = { selectedTabIdx = idx },
                    modifier = when (tab) {
                        AdminTabKey.STATISTICS -> Modifier.testTag("admin_tab_statistics")
                        AdminTabKey.DEVICES -> Modifier.testTag("admin_tab_devices")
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
                                    text = "Sessão ativa: ${currentAdmin.email} (${currentAdmin.roleLabel()})",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Text(
                                    text = "Acesso: ${currentAdmin.permissionsSummary()}",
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
                            title = "Pendentes",
                            value = "$pendingReceiptsCount",
                            subtitle = "Comprovativos",
                            modifier = Modifier.weight(1f),
                        )
                        AdminMetricCard(
                            title = "BIs em Análise",
                            value = "$pendingBiCount",
                            subtitle = "Identidades",
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AdminMetricCard(
                            title = "Produtos",
                            value = "${products.size}",
                            subtitle = "Na vitrine",
                            modifier = Modifier.weight(1f),
                        )
                        AdminMetricCard(
                            title = "Armazenamento",
                            value = FormatUtils.formatBytes(totalStorageBytes),
                            subtitle = "Mídia local",
                            modifier = Modifier.weight(1f),
                        )
                    }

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
                                    "☁️ Supabase Nuvem Conectado • Vitrine, Comprovativos, Carteira DT, Equipa, BI e Notificações (SQL/REST)."
                                } else {
                                    "📱 Modo Local • Configure SUPABASE_URL e SUPABASE_ANON_KEY no painel Secrets do AI Studio."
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
                                Text("Verificar Resposta do Supabase")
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
                                    contentDescription = "Atualização Obrigatória",
                                    tint = if (appSettings.forceUpdate) Color(0xFF16A34A) else MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = "Atualização Obrigatória do App",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                            Text(
                                text = if (appSettings.forceUpdate) {
                                    "Estado atual: ATIVA • Todos os utilizadores recebem o aviso obrigatório em tempo real (${appSettings.downloadUrl})."
                                } else {
                                    "Estado atual: Desativada • Ao ativar, o app grava force_update = true em app_settings com link https://bit.ly/KonexaoOficial."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (appSettings.forceUpdate) Color(0xFF16A34A) else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Button(
                                onClick = {
                                    onSetForceUpdate(true, "https://bit.ly/KonexaoOficial") { res ->
                                        res.onSuccess {
                                            Toast.makeText(
                                                context,
                                                "Atualização obrigatória ativada no Supabase!",
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                        }.onFailure { err ->
                                            Toast.makeText(
                                                context,
                                                err.message ?: "Erro ao atualizar app_settings.",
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
                                Text("Forçar Atualização")
                            }
                            if (appSettings.forceUpdate) {
                                OutlinedButton(
                                    onClick = {
                                        onSetForceUpdate(false, appSettings.downloadUrl) { res ->
                                            res.onSuccess {
                                                Toast.makeText(
                                                    context,
                                                    "Atualização obrigatória desativada.",
                                                    Toast.LENGTH_SHORT,
                                                ).show()
                                            }.onFailure { err ->
                                                Toast.makeText(
                                                    context,
                                                    err.message ?: "Erro ao desativar bloqueio.",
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
                                    Text("Desativar Atualização Obrigatória")
                                }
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
                                    text = "Coordenadas Bancárias de Recebimento",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                )
                                Text(
                                    text = "Estes dados aparecem no carregamento da carteira e adesão ao Plano Vendedor (50 / 150 / 450 DT).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                OutlinedTextField(
                                    value = express,
                                    onValueChange = { express = it },
                                    label = { Text("Multicaixa Express / Unitel Money / Afrimoney") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                OutlinedTextField(
                                    value = iban,
                                    onValueChange = { iban = it },
                                    label = { Text("IBAN para Transferência") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                OutlinedTextField(
                                    value = beneficiary,
                                    onValueChange = { beneficiary = it },
                                    label = { Text("Nome do Titular da Conta") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Button(
                                    onClick = {
                                        onUpdatePaymentInfo(iban, express, beneficiary) {
                                            Toast.makeText(context, "Coordenadas atualizadas!", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("admin_save_payment_info"),
                                ) {
                                    Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Guardar Dados de Recebimento")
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
                            label = { Text("Pendentes ($pendingReceiptsCount)") },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("admin_filter_pending"),
                        )
                        FilterChip(
                            selected = selectedReceiptFilter == ReceiptStatus.APPROVED,
                            onClick = { selectedReceiptFilter = ReceiptStatus.APPROVED },
                            label = { Text("Confirmados ($approvedReceiptsCount)") },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("admin_filter_approved"),
                        )
                        FilterChip(
                            selected = selectedReceiptFilter == ReceiptStatus.REJECTED,
                            onClick = { selectedReceiptFilter = ReceiptStatus.REJECTED },
                            label = { Text("Rejeitados ($rejectedReceiptsCount)") },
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
                                    ReceiptStatus.APPROVED -> "Nenhum comprovativo confirmado ainda."
                                    ReceiptStatus.REJECTED -> "Nenhum comprovativo rejeitado."
                                    else -> "Nenhum comprovativo pendente."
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
                                                    text = "Tel: ${receipt.sellerPhone} • ${receipt.deviceId}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            val (badgeLabel, badgeColor) = when (receipt.status) {
                                                ReceiptStatus.APPROVED -> "Confirmado" to Color(0xFF2E7D32)
                                                ReceiptStatus.REJECTED -> "Rejeitado" to MaterialTheme.colorScheme.error
                                                else -> "Pendente" to Color(0xFFD98218)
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
                                                "Carregamento de Carteira — ${FormatUtils.formatDt(receipt.amountKz)}"
                                            } else {
                                                "Carregamento de Carteira — Valor a confirmar"
                                            }
                                            SellerPlanType.MONTHLY -> "Plano Mensal (30 dias) — ${FormatUtils.formatDt(receipt.amountKz)}"
                                            SellerPlanType.DAILY -> "Plano Diário (24 horas) — ${FormatUtils.formatDt(receipt.amountKz)}"
                                            else -> "Plano Semanal (7 dias) — ${FormatUtils.formatDt(receipt.amountKz)}"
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
                                                contentDescription = "Comprovativo ${receipt.transactionRef}",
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
                                                    text = "Pré-visualização do comprovativo indisponível localmente",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }

                                        // 2. Dossiê Automático da IA LOGO POR BAIXO da imagem
                                        val (riskLabel, riskColor) = when (receipt.aiRiskLevel) {
                                            ReceiptAiRisk.LOW -> "IA: Risco Baixo" to Color(0xFF2E7D32)
                                            ReceiptAiRisk.MEDIUM -> "IA: Atenção" to Color(0xFFD98218)
                                            ReceiptAiRisk.HIGH -> "IA: Alto Risco" to MaterialTheme.colorScheme.error
                                            else -> "IA Pendente" to MaterialTheme.colorScheme.onSurfaceVariant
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
                                                    text = "Dossiê Automático da IA",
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
                                                        text = if (receipt.destinationMatches) "✓ Destino confere" else "⚠ Conferir destino",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                        color = if (receipt.destinationMatches) Color(0xFF2E7D32) else Color(0xFFD98218),
                                                    )
                                                }
                                                Text(
                                                    text = "Titular Pagador: ${receipt.payerName.ifBlank { "Não lido" }}",
                                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                                )
                                                Text(
                                                    text = "Valor Lido: ${if (receipt.amountKz > 0L) FormatUtils.formatDt(receipt.amountKz) else "A confirmar manualmente"}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                )
                                                Text(
                                                    text = "Data/Hora: ${receipt.txDateTime.ifBlank { FormatUtils.formatDate(receipt.createdAt) }}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                )
                                                Text(
                                                    text = "Canal/Banco: ${receipt.bankChannel.ifBlank { "Não identificado" }} • Op.: ${receipt.transactionRef}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                                if (receipt.aiDossierSummary.isNotBlank()) {
                                                    Text(
                                                        text = "🤖 ${receipt.aiDossierSummary}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                    )
                                                }
                                                if (receipt.status == ReceiptStatus.REJECTED && receipt.rejectionReason.isNotBlank()) {
                                                    Text(
                                                        text = "Motivo da rejeição: ${receipt.rejectionReason}",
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
                                                    Text("Rejeitar")
                                                }
                                                Button(
                                                    onClick = {
                                                        if (needsManualAmount) {
                                                            receiptToConfirmAmount = receipt
                                                        } else {
                                                            onApproveReceipt(receipt, null)
                                                            val msg = if (receipt.planType == SellerPlanType.WALLET_TOPUP) {
                                                                "Saldo de ${FormatUtils.formatDt(receipt.amountKz)} creditado na carteira!"
                                                            } else {
                                                                "Plano ativado e vendedor notificado!"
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
                                                            needsManualAmount -> "Confirmar DT"
                                                            receipt.planType == SellerPlanType.WALLET_TOPUP -> "Aprovar (${FormatUtils.formatDt(receipt.amountKz)})"
                                                            else -> "Aprovar"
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
                                    text = "Verificações Pendentes (${pendingVerifications.size})",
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
                                        Icon(Icons.Outlined.Refresh, contentDescription = "Atualizar pendentes")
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
                                        text = pendingVerificationsError,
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
                                        Text("A carregar documentos pendentes de todos os dispositivos...", style = MaterialTheme.typography.bodyMedium)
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
                                        text = "Nenhum pedido de verificação pendente no momento.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(14.dp),
                                    )
                                }
                            }
                        } else {
                            items(pendingVerifications, key = { it.deviceId }) { item ->
                                val isBusy = busyBiDeviceId == item.deviceId
                                val targetLabel = when (item.targetVerificationTier.uppercase()) {
                                    SellerTier.COMPANY -> "Empresa"
                                    SellerTier.STORE -> "Loja"
                                    else -> "Verificado"
                                }
                                val submittedDate = remember(item.submittedAt) {
                                    if (item.submittedAt > 0L) {
                                        SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("pt", "AO")).format(Date(item.submittedAt))
                                    } else {
                                        "Recente"
                                    }
                                }
                                val (recLabel, recColor) = when (item.aiRecommendation.uppercase()) {
                                    "APPROVE" -> "IA Recomenda: Aprovar" to Color(0xFF16A34A)
                                    "REJECT" -> "IA Recomenda: Rejeitar" to Color(0xFFDC2626)
                                    else -> "IA: Revisão Manual" to Color(0xFFD97706)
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
                                                    text = "Enviado em $submittedDate • Toque numa foto para ampliar",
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
                                                    text = "Destino: $targetLabel",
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
                                                    text = aiNarrative,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(10.dp),
                                                )
                                            }
                                        }

                                        // Documentos assinados (BI Frente | BI Verso | Selfie + documentos extras)
                                        val primaryThumbs = listOf(
                                            "BI Frente" to item.signedBiFront,
                                            "BI Verso" to item.signedBiBack,
                                            "Selfie" to item.signedSelfie,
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
                                                            Text("Sem foto", style = MaterialTheme.typography.labelSmall)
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
                                        if (extraDocs.isNotEmpty()) {
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(
                                                    text = "Documentos adicionais (${extraDocs.size})",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .horizontalScroll(rememberScrollState()),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                ) {
                                                    extraDocs.forEach { doc ->
                                                        Column(
                                                            horizontalAlignment = Alignment.CenterHorizontally,
                                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                                            modifier = Modifier.width(96.dp),
                                                        ) {
                                                            AsyncImage(
                                                                model = ImageRequest.Builder(context).data(doc.signedUrl).crossfade(true).build(),
                                                                contentDescription = doc.role,
                                                                contentScale = ContentScale.Crop,
                                                                modifier = Modifier
                                                                    .size(96.dp)
                                                                    .clip(MaterialTheme.shapes.small)
                                                                    .clickable { previewImageFilename = doc.signedUrl },
                                                            )
                                                            Text(
                                                                text = doc.role.uppercase(),
                                                                style = MaterialTheme.typography.labelSmall,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                            )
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
                                                Text("Rejeitar")
                                            }
                                            Button(
                                                enabled = !isBusy,
                                                onClick = {
                                                    busyBiDeviceId = item.deviceId
                                                    onApproveBi(item.deviceId) { res ->
                                                        busyBiDeviceId = null
                                                        res.onSuccess {
                                                            Toast.makeText(
                                                                context,
                                                                "Conta ${item.name} aprovada como $targetLabel! Ficheiros mantidos para auditoria.",
                                                                Toast.LENGTH_SHORT,
                                                            ).show()
                                                        }.onFailure { err ->
                                                            Toast.makeText(
                                                                context,
                                                                err.message ?: "Erro ao aprovar verificação.",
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
                                                    Text("Aprovar ✓")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (canModerateProducts) {
                        item {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Moderação de Produtos (${products.size})",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                        }

                        items(products, key = { it.id }) { prod ->
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = prod.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        )
                                        Text(
                                            text = "${prod.sellerName} • ${FormatUtils.formatPrice(prod.priceKwanza, prod.priceOnRequest, prod.isNegotiable)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            onDeleteProduct(prod)
                                            Toast.makeText(context, "Produto removido pelo admin.", Toast.LENGTH_SHORT).show()
                                        },
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Remover anúncio",
                                            tint = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AdminTabKey.TEAM -> {
                AdminTeamTab(
                    members = adminMembers,
                    onSaveMember = onSaveAdminMember,
                    onRemoveMember = onRemoveAdminMember,
                )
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
                    Text("Fechar")
                }
            },
            text = {
                if (imageData != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(imageData).crossfade(true).build(),
                        contentDescription = "Documento ampliado",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(380.dp),
                    )
                } else {
                    Text("Imagem indisponível.", style = MaterialTheme.typography.bodySmall)
                }
            },
        )
    }

    // Reject Receipt Dialog
    receiptToReject?.let { receipt ->
        var reason by remember { mutableStateOf("Valor não confirmado na conta bancária") }
        AlertDialog(
            onDismissRequest = { receiptToReject = null },
            title = { Text("Rejeitar Comprovativo") },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Motivo para o vendedor") },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRejectReceipt(receipt, reason)
                        receiptToReject = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Text("Rejeitar")
                }
            },
            dismissButton = {
                TextButton(onClick = { receiptToReject = null }) {
                    Text("Cancelar")
                }
            },
        )
    }

    // Confirm Manual DT Amount Dialog (fallback when AI didn't extract amount)
    receiptToConfirmAmount?.let { receipt ->
        var amountInput by remember(receipt.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { receiptToConfirmAmount = null },
            title = { Text("Confirmar Valor em DT") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Introduza o valor exato em DT lido na imagem do comprovativo de ${receipt.sellerName} (mínimo ${ProductRepository.MIN_TOPUP_DT} DT):",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { raw -> amountInput = raw.filter { it.isDigit() }.take(8) },
                        label = { Text("Valor em DT (1 DT = 1 Kz)") },
                        placeholder = { Text("Ex: 1000") },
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
                                "O valor mínimo de carregamento é ${ProductRepository.MIN_TOPUP_DT} DT.",
                                Toast.LENGTH_SHORT,
                            ).show()
                            return@Button
                        }
                        onApproveReceipt(receipt, parsed)
                        receiptToConfirmAmount = null
                        Toast.makeText(
                            context,
                            "Saldo de ${FormatUtils.formatDt(parsed)} creditado!",
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                ) {
                    Text("Creditar DT")
                }
            },
            dismissButton = {
                TextButton(onClick = { receiptToConfirmAmount = null }) {
                    Text("Cancelar")
                }
            },
        )
    }

    // Reject BI Dialog (por item remoto de qualquer dispositivo)
    biItemToReject?.let { targetItem ->
        var reason by remember(targetItem.deviceId) {
            mutableStateOf(
                targetItem.aiReason.takeIf { targetItem.aiRecommendation == "REJECT" && it.isNotBlank() }
                    ?: "Foto do BI desfocada ou selfie não coincide",
            )
        }
        AlertDialog(
            onDismissRequest = { biItemToReject = null },
            title = { Text("Recusar Verificação (${targetItem.name})") },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Motivo para o utilizador") },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val targetId = targetItem.deviceId
                        biItemToReject = null
                        busyBiDeviceId = targetId
                        onRejectBi(targetId, reason) { res ->
                            busyBiDeviceId = null
                            res.onSuccess {
                                Toast.makeText(context, "Verificação recusada.", Toast.LENGTH_SHORT).show()
                            }.onFailure { err ->
                                Toast.makeText(context, err.message ?: "Erro ao recusar verificação.", Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Text("Rejeitar")
                }
            },
            dismissButton = {
                TextButton(onClick = { biItemToReject = null }) {
                    Text("Cancelar")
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
                                contentDescription = "Dispositivos Instalados",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Dispositivos Instalados (Super Admin)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                        Text(
                            text = "Inclui aparelhos que instalaram com ou sem registo de conta.",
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
                            contentDescription = "Atualizar contagem de dispositivos",
                        )
                    }
                }
            }

            if (!isCloudConfigured) {
                Text(
                    text = "Modo local ativo. Ligue o Supabase para contabilizar todos os dispositivos instalados.",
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
                    text = if (isLoading) "A consultar dispositivos no servidor..." else "Toque em atualizar para ver os dispositivos instalados.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DeviceKpiBox(
                        label = "Dispositivos",
                        value = "${stats.totalDevices}",
                        subtitle = "${stats.totalInstallations} instal.",
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                    DeviceKpiBox(
                        label = "Registados",
                        value = "${stats.registeredDevices}",
                        subtitle = "Com conta",
                        accent = Color(0xFF16A34A),
                        modifier = Modifier.weight(1f),
                    )
                    DeviceKpiBox(
                        label = "Sem Registo",
                        value = "${stats.unregisteredDevices}",
                        subtitle = "Visitantes",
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
                        label = "Ativos 24h",
                        value = "${stats.activeLast24h}",
                        subtitle = "Último dia",
                        accent = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f),
                    )
                    DeviceKpiBox(
                        label = "Ativos 7d",
                        value = "${stats.activeLast7d}",
                        subtitle = "Última semana",
                        accent = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f),
                    )
                    DeviceKpiBox(
                        label = "Novos 24h",
                        value = "${stats.newToday}",
                        subtitle = "Novas instal.",
                        accent = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.weight(1f),
                    )
                }

                if (stats.byProvince.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Dispositivos por Província",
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
                            text = "Versões Instaladas",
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
