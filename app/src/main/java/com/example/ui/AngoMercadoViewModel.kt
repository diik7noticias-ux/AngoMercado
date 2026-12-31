package com.example.ui

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccountType
import com.example.data.AdminAuditLogEntity
import com.example.data.AdminConfigEntity
import com.example.data.AdminMacroStats
import com.example.data.AdminMemberEntity
import com.example.data.AdminRoles
import com.example.data.AdminStatsPeriod
import com.example.data.AppContainer
import com.example.data.AppNotificationEntity
import com.example.data.AppSettingsInfo
import com.example.data.AppVersionInfo
import com.example.data.DeviceAnalyticsSummary
import com.example.data.PendingVerificationItem
import com.example.data.ProductRepository
import com.example.data.RealtimeTable
import com.example.data.SearchDemandEntity
import com.example.data.SecurePrefsManager
import com.example.data.BiVerificationStatus
import com.example.data.DocumentVerificationType
import com.example.data.SellerPlanType
import com.example.data.SellerProfileEntity
import com.example.data.SellerRecoverySqlOutcome
import com.example.data.SellerTier
import com.example.data.SuperAdminDeviceStats
import com.example.data.AppThemePalette
import com.example.data.ThemeModePreference
import com.example.i18n.AppI18n
import com.example.i18n.AppLanguage
import com.example.util.InAppApkUpdater
import com.example.util.InAppUpdateState
import com.example.util.InputSanitizer
import com.example.util.LocalNotificationHelper
import com.example.util.NetworkUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

data class GuestCommenterMemory(
    val name: String = "",
    val province: String = "Luanda",
    val municipality: String = "Luanda",
)

/**
 * Global application-level ViewModel holding ONLY global concerns:
 * Theme, Wellbeing preferences, Login Session, User Profile, Global Notifications,
 * Search bar visibility, Shared snackbar feedback, and Admin session/config.
 */
class AngoMercadoViewModel(application: Application) : AndroidViewModel(application) {

    private val container = AppContainer.getInstance(application)
    val repository: ProductRepository = container.productRepository
    private val mediaStorage = container.mediaStorage
    private val securePrefs = container.securePrefs

    val isCloudConfigured: Boolean
        get() = repository.isCloudConfigured

    val isOfflineMode: Boolean
        get() = container.isOfflineMode

    val cloudConfigurationWarning: String?
        get() = container.cloudConfigurationWarning

    val reactionFeedback: SharedFlow<String> = container.reactionFeedback

    private val _isSearchBarOpen = MutableStateFlow(false)
    val isSearchBarOpen: StateFlow<Boolean> = _isSearchBarOpen.asStateFlow()

    val guestCommenterState: StateFlow<GuestCommenterMemory> = combine(
        container.guestName,
        container.guestProvince,
        container.guestMunicipality,
    ) { name, prov, mun ->
        GuestCommenterMemory(name = name, province = prov, municipality = mun)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = GuestCommenterMemory(
            name = container.guestName.value,
            province = container.guestProvince.value,
            municipality = container.guestMunicipality.value,
        ),
    )

    val sellerProfileState: StateFlow<SellerProfileEntity?> = repository.sellerProfile
        .catch { err ->
            Log.w("AngoMercadoVM", "Erro ao observar perfil local: ${err.message}")
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null,
        )

    val notificationsState: StateFlow<List<AppNotificationEntity>> = repository.notifications
        .catch { err ->
            Log.w("AngoMercadoVM", "Erro ao observar notificações: ${err.message}")
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList(),
        )

    val unreadNotificationsCount: StateFlow<Int> = repository.unreadNotificationsCount
        .catch { emit(0) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = 0,
        )

    val adminConfigState: StateFlow<AdminConfigEntity?> = repository.adminConfig
        .catch { emit(null) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null,
        )

    val adminMembersState: StateFlow<List<AdminMemberEntity>> = repository.adminMembers
        .catch { emit(emptyList()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    val adminAuditLogsState: StateFlow<List<AdminAuditLogEntity>> = repository.adminAuditLogs
        .catch { emit(emptyList()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    val adminSearchDemandsState: StateFlow<List<SearchDemandEntity>> = repository.allSearchDemands
        .catch { emit(emptyList()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    private val _isAdminAuthenticated = MutableStateFlow(false)
    val isAdminAuthenticated: StateFlow<Boolean> = _isAdminAuthenticated.asStateFlow()

    private val _currentAdminMember = MutableStateFlow<AdminMemberEntity?>(null)
    val currentAdminMember: StateFlow<AdminMemberEntity?> = _currentAdminMember.asStateFlow()

    private val _cloudCheckStatus = MutableStateFlow<String?>(null)
    val cloudCheckStatus: StateFlow<String?> = _cloudCheckStatus.asStateFlow()

    private val _themeModeState = MutableStateFlow(
        securePrefs.getString(SecurePrefsManager.KEY_THEME_MODE, ThemeModePreference.SYSTEM),
    )
    val themeModeState: StateFlow<String> = _themeModeState.asStateFlow()

    private val _appColorThemeState = MutableStateFlow(
        securePrefs.getString(SecurePrefsManager.KEY_APP_COLOR_THEME, AppThemePalette.SOLAR),
    )
    val appColorThemeState: StateFlow<String> = _appColorThemeState.asStateFlow()

    private val _appLanguageState = MutableStateFlow(
        AppI18n.setLanguage(securePrefs.getAppLanguage()),
    )
    val appLanguageState: StateFlow<String> = _appLanguageState.asStateFlow()

    private val _wellbeingDailyLimit = MutableStateFlow(
        securePrefs.getInt(SecurePrefsManager.KEY_WELLBEING_DAILY_LIMIT, 60),
    )
    val wellbeingDailyLimit: StateFlow<Int> = _wellbeingDailyLimit.asStateFlow()

    private val _wellbeingPauseMinutes = MutableStateFlow(
        securePrefs.getInt(SecurePrefsManager.KEY_WELLBEING_PAUSE_MINUTES, 20),
    )
    val wellbeingPauseMinutes: StateFlow<Int> = _wellbeingPauseMinutes.asStateFlow()

    val biometricTxRequiredState: StateFlow<Boolean> = container.biometricTxRequired

    val pendingDeepLinkTarget: StateFlow<Pair<String, Boolean>?> = container.pendingDeepLinkTarget.asStateFlow()
    val isRealtimeConnected: StateFlow<Boolean> = container.realtimeManager.isConnected

    val isOnlineState: StateFlow<Boolean> = container.networkMonitor.isOnline
    val isBluetoothP2pActiveState: StateFlow<Boolean> = container.networkMonitor.isBluetoothP2pActive

    val onboardingCompletedState: StateFlow<Boolean?> = container.onboardingPreferences.onboardingCompleted
        .map<Boolean, Boolean?> { it }
        .catch { emit(true) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = null,
        )

    private val _latestAppVersion = MutableStateFlow<AppVersionInfo?>(null)
    val latestAppVersion: StateFlow<AppVersionInfo?> = _latestAppVersion.asStateFlow()

    private val _appSettingsState = MutableStateFlow(AppSettingsInfo())
    val appSettingsState: StateFlow<AppSettingsInfo> = _appSettingsState.asStateFlow()

    private val _isUpdatingForceUpdate = MutableStateFlow(false)
    val isUpdatingForceUpdate: StateFlow<Boolean> = _isUpdatingForceUpdate.asStateFlow()

    private val _inAppUpdateState = MutableStateFlow<InAppUpdateState>(InAppUpdateState.Idle)
    val inAppUpdateState: StateFlow<InAppUpdateState> = _inAppUpdateState.asStateFlow()

    private val _forceUpdateClickedForUpdatedAt = MutableStateFlow(
        container.securePrefs.getLong(com.example.data.SecurePrefsManager.KEY_FORCE_UPDATE_CLICKED_AT, 0L),
    )
    val forceUpdateClickedForUpdatedAt: StateFlow<Long> = _forceUpdateClickedForUpdatedAt.asStateFlow()

    private val _forceUpdateDismissedForUpdatedAt = MutableStateFlow(
        container.securePrefs.getLong(com.example.data.SecurePrefsManager.KEY_FORCE_UPDATE_DISMISSED_AT, 0L),
    )
    val forceUpdateDismissedForUpdatedAt: StateFlow<Long> = _forceUpdateDismissedForUpdatedAt.asStateFlow()

    private val _forceUpdateDismissedVersionCode = MutableStateFlow(
        container.securePrefs.getInt(com.example.data.SecurePrefsManager.KEY_FORCE_UPDATE_DISMISSED_VERSION, 0),
    )
    val forceUpdateDismissedVersionCode: StateFlow<Int> = _forceUpdateDismissedVersionCode.asStateFlow()

    private val _superAdminDeviceStats = MutableStateFlow<SuperAdminDeviceStats?>(null)
    val superAdminDeviceStats: StateFlow<SuperAdminDeviceStats?> = _superAdminDeviceStats.asStateFlow()

    private val _isLoadingDeviceStats = MutableStateFlow(false)
    val isLoadingDeviceStats: StateFlow<Boolean> = _isLoadingDeviceStats.asStateFlow()

    private val _deviceStatsError = MutableStateFlow<String?>(null)
    val deviceStatsError: StateFlow<String?> = _deviceStatsError.asStateFlow()

    private val _selectedMacroStatsPeriod = MutableStateFlow(AdminStatsPeriod.MONTH)
    val selectedMacroStatsPeriod: StateFlow<AdminStatsPeriod> = _selectedMacroStatsPeriod.asStateFlow()

    private val _adminMacroStats = MutableStateFlow<AdminMacroStats?>(null)
    val adminMacroStats: StateFlow<AdminMacroStats?> = _adminMacroStats.asStateFlow()

    private val _isLoadingMacroStats = MutableStateFlow(false)
    val isLoadingMacroStats: StateFlow<Boolean> = _isLoadingMacroStats.asStateFlow()

    private val _macroStatsError = MutableStateFlow<String?>(null)
    val macroStatsError: StateFlow<String?> = _macroStatsError.asStateFlow()

    private val _deviceAnalyticsStats = MutableStateFlow<DeviceAnalyticsSummary?>(null)
    val deviceAnalyticsStats: StateFlow<DeviceAnalyticsSummary?> = _deviceAnalyticsStats.asStateFlow()

    private val _isLoadingDeviceAnalytics = MutableStateFlow(false)
    val isLoadingDeviceAnalytics: StateFlow<Boolean> = _isLoadingDeviceAnalytics.asStateFlow()

    private val _deviceAnalyticsError = MutableStateFlow<String?>(null)
    val deviceAnalyticsError: StateFlow<String?> = _deviceAnalyticsError.asStateFlow()

    private val _pendingVerifications = MutableStateFlow<List<PendingVerificationItem>>(emptyList())
    val pendingVerifications: StateFlow<List<PendingVerificationItem>> = _pendingVerifications.asStateFlow()

    private val _isLoadingPendingVerifications = MutableStateFlow(false)
    val isLoadingPendingVerifications: StateFlow<Boolean> = _isLoadingPendingVerifications.asStateFlow()

    private val _pendingVerificationsError = MutableStateFlow<String?>(null)
    val pendingVerificationsError: StateFlow<String?> = _pendingVerificationsError.asStateFlow()

    private val _onlineAuthorKeys = MutableStateFlow<Set<String>>(emptySet())
    val onlineAuthorKeysState: StateFlow<Set<String>> = _onlineAuthorKeys.asStateFlow()

    init {
        runCatching { LocalNotificationHelper.ensureChannel(application) }
        refreshAppVersionCheck()
        refreshAppSettings()
        viewModelScope.launch {
            isOnlineState.collect { online ->
                if (online) {
                    refreshAppVersionCheck()
                    refreshAppSettings()
                    launch { runCatching { container.reportDeviceHeartbeat() } }
                    launch { refreshOnlineAuthorsNow() }
                } else {
                    _onlineAuthorKeys.value = emptySet()
                }
            }
        }
        viewModelScope.launch {
            while (isActive) {
                if (isOnlineState.value && repository.isCloudConfigured) {
                    val prof = sellerProfileState.value
                    if (prof != null && prof.deviceId.isNotBlank()) {
                        runCatching {
                            repository.trackDeviceAnalytics(
                                deviceId = prof.deviceId,
                                province = prof.originProvince.ifBlank { "Luanda" },
                                municipality = prof.originMunicipality.ifBlank { "Luanda" },
                                appVersion = com.example.BuildConfig.VERSION_NAME,
                            )
                        }
                    }
                    refreshOnlineAuthorsNow()
                    refreshAppVersionCheck()
                    refreshAppSettings()
                }
                delay(90_000L)
            }
        }
        viewModelScope.launch {
            try {
                container.refreshStorageBytes()
                runCatching { repository.pruneExpiredNotifications() }
                runCatching { repository.ensurePrimaryAdminSeeded() }
                repository.sellerProfile
                    .catch { err ->
                        Log.w("AngoMercadoVM", "Falha no stream de perfil: ${err.message}")
                        emit(null)
                    }
                    .collect { profile ->
                        runCatching { container.realtimeManager.setUserDeviceId(profile?.deviceId) }
                        if (profile != null) {
                            runCatching {
                                securePrefs.saveSellerSession(
                                    deviceId = profile.deviceId,
                                    accountNumber = profile.accountNumber,
                                    walletBalanceDt = profile.walletBalanceKz,
                                )
                            }
                            launch {
                                runCatching { repository.syncNotificationsFromCloud() }
                                runCatching { container.reportDeviceHeartbeat(profile) }
                            }
                        }
                    }
            } catch (t: Throwable) {
                Log.w("AngoMercadoVM", "Erro não fatal na inicialização global: ${t.message}")
            }
        }
        viewModelScope.launch {
            try {
                var lastNotifSyncAt = 0L
                container.realtimeManager.events.collect { event ->
                    if (!repository.isCloudConfigured) return@collect
                    when (event.table) {
                        RealtimeTable.APP_NOTIFICATIONS -> {
                            val record = event.notificationRecord
                            if (record != null) {
                                runCatching {
                                    repository.upsertRealtimeNotification(record, event.deviceId)
                                }
                            }
                            val now = System.currentTimeMillis()
                            if (now - lastNotifSyncAt >= 600L) {
                                lastNotifSyncAt = now
                                runCatching { repository.syncNotificationsFromCloud() }
                            }
                        }

                        RealtimeTable.APP_SETTINGS -> {
                            val settingsRecord = event.appSettingsRecord
                            if (settingsRecord != null) {
                                _appSettingsState.value = settingsRecord
                            } else {
                                refreshAppSettings()
                            }
                        }

                        else -> Unit
                    }
                }
            } catch (t: Throwable) {
                Log.w("AngoMercadoVM", "Erro no listener Realtime global: ${t.message}")
            }
        }
    }

    fun setSearchBarOpen(open: Boolean) {
        _isSearchBarOpen.value = open
    }

    fun collapseSearchBarKeepText() {
        _isSearchBarOpen.value = false
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            runCatching {
                container.onboardingPreferences.setOnboardingCompleted(true)
            }.onFailure { err ->
                Log.w("AngoMercadoVM", "Falha ao guardar onboarding_completed no DataStore: ${err.message}")
            }
            container.networkMonitor.refreshState()
        }
    }

    fun refreshNetworkMonitor() {
        container.networkMonitor.refreshState()
    }

    fun trackDeviceInstall(province: String = "Luanda", municipality: String = "Luanda") {
        viewModelScope.launch {
            runCatching {
                val deviceId = securePrefs.getSessionDeviceId()
                    .takeIf { it.isNotBlank() }
                    ?: securePrefs.getOrCreateInstallationActorId()
                repository.trackDeviceAnalytics(
                    deviceId = deviceId,
                    province = province,
                    municipality = municipality,
                    appVersion = com.example.BuildConfig.VERSION_NAME,
                )
            }.onFailure { err ->
                Log.w("AngoMercadoVM", "Falha em trackDeviceInstall: ${err.message}")
            }
        }
    }

    private suspend fun refreshOnlineAuthorsNow() {
        runCatching {
            val remoteKeys = repository.fetchOnlineAuthorKeys().toMutableSet()
            val current = sellerProfileState.value
            if (current != null && isOnlineState.value) {
                if (current.deviceId.isNotBlank()) remoteKeys.add(current.deviceId.trim().lowercase())
                if (current.name.isNotBlank()) remoteKeys.add("name:${current.name.trim().lowercase()}")
                val digits = current.contact.filter { it.isDigit() }
                if (digits.length >= 9) remoteKeys.add("phone:${digits.takeLast(9)}")
            }
            _onlineAuthorKeys.value = remoteKeys
        }
    }

    fun refreshAppVersionCheck() {
        viewModelScope.launch {
            runCatching {
                val info = repository.fetchLatestAppVersion()
                if (info != null) {
                    _latestAppVersion.value = info
                }
            }.onFailure { err ->
                Log.w("AngoMercadoVM", "Falha ao consultar versão mais recente: ${err.message}")
            }
        }
    }

    fun refreshAppSettings() {
        viewModelScope.launch {
            repository.fetchAppSettings()
                .onSuccess { settings ->
                    _appSettingsState.value = settings
                }
                .onFailure { err ->
                    Log.w("AngoMercadoVM", "Falha ao consultar app_settings: ${err.message}")
                }
        }
    }

    fun setForceUpdate(
        forceUpdate: Boolean,
        downloadUrl: String = "https://bit.ly/KonexaoOficial",
        minVersionCode: Int = 0,
        onResult: (Result<AppSettingsInfo>) -> Unit = {},
    ) {
        if (!_isAdminAuthenticated.value) {
            onResult(Result.failure(IllegalStateException(AppI18n.get("Sessão de administrador necessária."))))
            return
        }
        viewModelScope.launch {
            _isUpdatingForceUpdate.value = true
            val res = repository.setForceUpdate(
                forceUpdate = forceUpdate,
                downloadUrl = downloadUrl,
                minVersionCode = minVersionCode,
                fallbackInAppUpdateEnabled = _appSettingsState.value.inAppUpdateEnabled,
            )
            res.onSuccess { updated ->
                _appSettingsState.value = updated
            }
            _isUpdatingForceUpdate.value = false
            onResult(res)
        }
    }

    fun setInAppUpdateEnabled(
        enabled: Boolean,
        onResult: (Result<AppSettingsInfo>) -> Unit = {},
    ) {
        if (!_isAdminAuthenticated.value) {
            onResult(Result.failure(IllegalStateException(AppI18n.get("Sessão de administrador necessária."))))
            return
        }
        viewModelScope.launch {
            _isUpdatingForceUpdate.value = true
            val res = repository.setInAppUpdateEnabled(
                enabled = enabled,
                currentSettings = _appSettingsState.value,
            )
            res.onSuccess { updated ->
                _appSettingsState.value = updated
            }
            _isUpdatingForceUpdate.value = false
            onResult(res)
        }
    }

    fun startInAppUpdate(
        apkUrl: String,
        expectedSha256: String,
        fallbackUrl: String,
        targetVersionCode: Int,
    ) {
        if (_inAppUpdateState.value is InAppUpdateState.Downloading) return
        _inAppUpdateState.value = InAppUpdateState.Downloading(
            progressPercent = 0,
            downloadedBytes = 0L,
            totalBytes = -1L,
        )
        viewModelScope.launch {
            val result = InAppApkUpdater.downloadAndVerifyApk(
                context = getApplication(),
                apkUrl = apkUrl,
                expectedSha256 = expectedSha256,
                targetVersionCode = targetVersionCode,
                fallbackUrl = fallbackUrl,
                onProgress = { progress ->
                    _inAppUpdateState.value = progress
                },
            )
            _inAppUpdateState.value = result
            if (result is InAppUpdateState.ReadyToInstall) {
                InAppApkUpdater.launchApkInstaller(getApplication(), result.apkFile)
            }
        }
    }

    fun installDownloadedApk() {
        val current = _inAppUpdateState.value as? InAppUpdateState.ReadyToInstall ?: return
        InAppApkUpdater.launchApkInstaller(getApplication(), current.apkFile)
    }

    fun resetInAppUpdateState() {
        if (_inAppUpdateState.value !is InAppUpdateState.Downloading) {
            _inAppUpdateState.value = InAppUpdateState.Idle
        }
    }

    fun recordForceUpdateLinkClicked(updatedAt: Long) {
        val cycleKey = if (updatedAt > 0L) updatedAt else -1L
        _forceUpdateClickedForUpdatedAt.value = cycleKey
        container.securePrefs.putLong(com.example.data.SecurePrefsManager.KEY_FORCE_UPDATE_CLICKED_AT, cycleKey)
    }

    fun dismissForceUpdatePopup(updatedAt: Long) {
        val cycleKey = if (updatedAt > 0L) updatedAt else -1L
        val currentVersion = com.example.BuildConfig.VERSION_CODE
        _forceUpdateDismissedForUpdatedAt.value = cycleKey
        _forceUpdateDismissedVersionCode.value = currentVersion
        container.securePrefs.putLong(com.example.data.SecurePrefsManager.KEY_FORCE_UPDATE_DISMISSED_AT, cycleKey)
        container.securePrefs.putInt(com.example.data.SecurePrefsManager.KEY_FORCE_UPDATE_DISMISSED_VERSION, currentVersion)
    }

    fun handleDeepLinkIntent(
        targetProductId: String?,
        openComments: Boolean,
        notificationId: String? = null,
    ) {
        if (!notificationId.isNullOrBlank()) {
            viewModelScope.launch {
                runCatching { repository.markNotificationRead(notificationId) }
            }
        }
        val cleanTarget = targetProductId?.trim()?.takeIf { it.isNotBlank() } ?: return
        container.pendingDeepLinkTarget.value = cleanTarget to openComments
    }

    fun consumePendingDeepLink() {
        container.pendingDeepLinkTarget.value = null
    }

    fun createTempCameraImageUri(): Pair<File, Uri> =
        mediaStorage.createTempCameraImageUri()

    // --- Login Session & User Profile ---

    fun registerSellerProfile(
        tier: String,
        name: String,
        contact: String,
        province: String,
        municipality: String,
        securityPin: String,
        avatarUri: Uri? = null,
        biNumber: String = "",
        biFrontUri: Uri? = null,
        biBackUri: Uri? = null,
        selfieUri: Uri? = null,
        inviteCode: String = "",
        companyNif: String = "",
        onResult: (Result<SellerProfileEntity>) -> Unit = {},
    ) {
        viewModelScope.launch {
            val res = runCatching {
                val cleanName = InputSanitizer.requireSafeText(
                    raw = name,
                    fieldLabel = "nome",
                    maxLength = InputSanitizer.MAX_SELLER_NAME,
                )
                val cleanContact = InputSanitizer.sanitizePhone(contact)
                val cleanPin = securityPin.trim()
                require(cleanName.isNotEmpty()) { AppI18n.get("Informe o seu nome ou nome da loja.") }
                require(cleanContact.filter { it.isDigit() }.length >= 9) {
                    AppI18n.get("Informe um contacto ou WhatsApp válido com 9 dígitos.")
                }
                require(InputSanitizer.isValidSellerPin(cleanPin)) {
                    AppI18n.format(
                        "Defina um PIN de segurança entre %d e %d dígitos.",
                        InputSanitizer.MIN_SELLER_PIN,
                        InputSanitizer.MAX_SELLER_PIN,
                    )
                }

                val isVerifiedFlow = tier == SellerTier.VERIFIED
                val isStoreFlow = tier == SellerTier.COMPANY || tier == SellerTier.STORE
                val cleanBi = InputSanitizer.sanitizeBiNumber(biNumber)
                val cleanNif = if (isStoreFlow) companyNif.filter { it.isDigit() } else ""
                val resolvedAccountType = if (isStoreFlow) AccountType.STORE else AccountType.PERSON

                val resolvedTier = when {
                    isStoreFlow -> SellerTier.STORE
                    else -> SellerTier.BASIC
                }

                if (isVerifiedFlow) {
                    require(cleanBi.length >= 6) { AppI18n.get("Informe um número de BI válido.") }
                    require(biFrontUri != null) { AppI18n.get("Capture a foto da Frente do BI com a câmara.") }
                    require(biBackUri != null) { AppI18n.get("Capture a foto do Verso do BI com a câmara.") }
                    require(selfieUri != null) { AppI18n.get("Tire a Selfie em tempo real para comparar com o BI.") }
                }

                val savedAvatar = if (avatarUri != null) {
                    runCatching { repository.saveSellerAvatar(avatarUri) }.getOrDefault("")
                } else {
                    ""
                }

                val now = System.currentTimeMillis()
                val baseEntity = SellerProfileEntity(
                    accountType = resolvedAccountType,
                    sellerTier = resolvedTier,
                    companyNif = cleanNif,
                    biStatus = BiVerificationStatus.NONE,
                    name = cleanName,
                    contact = cleanContact,
                    originProvince = province,
                    originMunicipality = municipality,
                    targetProvince = province,
                    targetMunicipality = municipality,
                    avatarPath = savedAvatar,
                    planType = SellerPlanType.TRIAL,
                    planStartedAt = now,
                    planExpiresAt = now + (7L * 24 * 60 * 60 * 1000L),
                )
                repository.saveSellerProfile(baseEntity, rawPin = cleanPin, inviteCode = inviteCode)

                val finalProfile = if (isVerifiedFlow &&
                    biFrontUri != null &&
                    biBackUri != null &&
                    selfieUri != null
                ) {
                    repository.submitDocumentVerification(
                        verificationType = DocumentVerificationType.BI_PERSONAL,
                        biNumber = cleanBi,
                        companyNif = "",
                        expectedName = cleanName,
                        expectedBirthDate = "",
                        roleUris = linkedMapOf(
                            "bi_front" to biFrontUri,
                            "bi_back" to biBackUri,
                            "selfie" to selfieUri,
                        ),
                    )
                } else {
                    val tierMsgTitle = if (isStoreFlow) {
                        "Bem-vindo à Konexão (Loja)!"
                    } else {
                        "Bem-vindo à Konexão!"
                    }
                    val tierMsgBody = if (isStoreFlow) {
                        "A sua conta foi criada! Para concluir a verificação de Loja (BI + Selfie + NIF) ou Empresa (mín. 4 documentos), aceda a Verificar Conta no Perfil usando a câmara."
                    } else {
                        "A sua conta Básico foi criada! Publique na Comunidade, conecte-se com membros e verifique o BI no Perfil quando quiser."
                    }
                    repository.addNotification(
                        title = tierMsgTitle,
                        message = tierMsgBody,
                        category = "SYSTEM",
                    )
                    repository.getSellerProfile() ?: baseEntity
                }

                container.refreshStorageBytes()
                finalProfile
            }
            onResult(res)
        }
    }

    suspend fun verifySellerRecovery(
        contact: String,
        pin: String = "",
        accountNumber: String = "",
    ): Result<SellerRecoverySqlOutcome> {
        val res = repository.verifySellerRecovery(contact, pin, accountNumber)
        if (res.getOrNull()?.ok == true) {
            container.refreshStorageBytes()
        }
        return res
    }

    suspend fun checkRecoveryCode(
        contact: String,
        accessCode: String,
    ): Result<SellerRecoverySqlOutcome> = repository.checkRecoveryCode(contact, accessCode)

    suspend fun completeAccountRecovery(
        oldContact: String,
        accessCode: String,
        newContact: String,
        newPin: String,
    ): Result<SellerProfileEntity> {
        val res = repository.completeAccountRecovery(oldContact, accessCode, newContact, newPin)
        if (res.isSuccess) {
            container.refreshStorageBytes()
        }
        return res
    }

    fun setSellerPin(oldPin: String, newPin: String, onResult: (Result<SellerProfileEntity>) -> Unit) {
        viewModelScope.launch {
            val res = runCatching {
                repository.setSellerPin(oldPin, newPin)
            }
            onResult(res)
        }
    }

    fun loginSeller(profile: SellerProfileEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.loginWithExistingSeller(profile)
            securePrefs.saveSellerSession(
                deviceId = profile.deviceId,
                accountNumber = profile.accountNumber,
                walletBalanceDt = profile.walletBalanceKz,
            )
            container.refreshStorageBytes()
            onDone()
        }
    }

    fun logoutSeller(onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.logoutSeller()
            container.socialChatRepository.clearSessionData()
            securePrefs.clearSellerSession()
            container.refreshStorageBytes()
            onDone()
        }
    }

    fun updateBasicAvatar(avatarUri: Uri, onResult: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            val res = runCatching {
                repository.updateBasicAvatar(avatarUri)
                container.refreshStorageBytes()
            }
            onResult(res)
        }
    }

    fun updateSellerBio(
        bio: String,
        maritalStatus: String? = null,
        onResult: (Result<Unit>) -> Unit = {},
    ) {
        viewModelScope.launch {
            val res = runCatching {
                repository.updateSellerBio(bio, maritalStatus)
                Unit
            }
            onResult(res)
        }
    }

    fun updateSellerMaritalStatus(maritalStatus: String, onResult: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            val res = runCatching {
                repository.updateSellerMaritalStatus(maritalStatus)
                Unit
            }
            onResult(res)
        }
    }

    fun updateSensitiveProfile(
        name: String,
        contact: String,
        originProvince: String,
        originMunicipality: String,
        targetProvince: String,
        targetMunicipality: String,
        onResult: (Result<SellerProfileEntity>) -> Unit,
    ) {
        viewModelScope.launch {
            val res = runCatching {
                repository.updateSensitiveProfile(
                    name = name,
                    contact = contact,
                    originProvince = originProvince,
                    originMunicipality = originMunicipality,
                    targetProvince = targetProvince,
                    targetMunicipality = targetMunicipality,
                )
            }
            onResult(res)
        }
    }

    // --- Theme, Wellbeing & Biometric Security ---

    fun setThemeMode(mode: String) {
        _themeModeState.value = mode
        securePrefs.putString(SecurePrefsManager.KEY_THEME_MODE, mode)
    }

    fun setAppColorTheme(themeId: String) {
        val normalized = when (themeId.uppercase()) {
            AppThemePalette.AMEIXA -> AppThemePalette.AMEIXA
            AppThemePalette.OCEANO -> AppThemePalette.OCEANO
            AppThemePalette.NOITE -> AppThemePalette.NOITE
            else -> AppThemePalette.SOLAR
        }
        _appColorThemeState.value = normalized
        securePrefs.putString(SecurePrefsManager.KEY_APP_COLOR_THEME, normalized)
    }

    fun setAppLanguage(languageCode: String) {
        val normalized = AppI18n.setLanguage(languageCode)
        _appLanguageState.value = normalized
        securePrefs.setAppLanguage(normalized)
        runCatching { LocalNotificationHelper.ensureChannel(getApplication(), updateExisting = true) }
        viewModelScope.launch {
            container.emitFeedbackSuspend(
                AppI18n.format("Idioma alterado para %s", AppLanguage.nativeLabel(normalized)),
            )
        }
    }

    fun setBiometricTxRequired(required: Boolean) {
        container.setBiometricTxRequired(required)
        viewModelScope.launch {
            container.emitFeedbackSuspend(
                if (required) {
                    AppI18n.get("Biometria ativada para saldo e transferências P2P.")
                } else {
                    AppI18n.get("Biometria desativada para transações.")
                },
            )
        }
    }

    fun updateWellbeingSettings(dailyLimitMinutes: Int, pauseIntervalMinutes: Int) {
        val safeLimit = dailyLimitMinutes.coerceIn(15, 240)
        val safePause = pauseIntervalMinutes.coerceIn(5, 90)
        _wellbeingDailyLimit.value = safeLimit
        _wellbeingPauseMinutes.value = safePause
        securePrefs.putInt(SecurePrefsManager.KEY_WELLBEING_DAILY_LIMIT, safeLimit)
        securePrefs.putInt(SecurePrefsManager.KEY_WELLBEING_PAUSE_MINUTES, safePause)
        viewModelScope.launch {
            container.emitFeedbackSuspend(AppI18n.format("Definições de bem-estar guardadas (%d min/dia).", safeLimit))
        }
    }

    // --- Global Notifications ---

    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            repository.markNotificationRead(id)
        }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch {
            repository.markAllNotificationsRead()
        }
    }

    fun clearReadNotifications() {
        viewModelScope.launch {
            repository.clearReadNotifications()
        }
    }

    fun deleteNotification(id: String) {
        viewModelScope.launch {
            repository.deleteNotification(id)
        }
    }

    fun clearAllNotifications() {
        viewModelScope.launch {
            repository.clearAllNotifications()
        }
    }

    // --- Global Admin Session & Settings ---

    fun setupAdminAccount(email: String, password: String, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val res = runCatching {
                val member = repository.setupAdminAccount(email, password)
                _currentAdminMember.value = member
                _isAdminAuthenticated.value = true
                repository.syncAdminReceiptsFromCloud()
                refreshAdminMacroStats()
                if (member.isPrimary || member.canManageAdmins) {
                    refreshSuperAdminDeviceStats()
                }
                if (member.canReviewBi || member.isPrimary) {
                    refreshPendingVerifications()
                }
            }
            onResult(res)
        }
    }

    fun loginAdmin(email: String, password: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val member = repository.authenticateAdminMember(email, password)
            _currentAdminMember.value = member
            _isAdminAuthenticated.value = member != null
            if (member != null) {
                repository.syncAdminReceiptsFromCloud()
                container.refreshStorageBytes()
                refreshAdminMacroStats()
                if (member.isPrimary || member.canManageAdmins) {
                    refreshSuperAdminDeviceStats()
                }
                if (member.canReviewBi || member.isPrimary) {
                    refreshPendingVerifications()
                }
            }
            onResult(member != null)
        }
    }

    fun refreshPendingVerifications() {
        val admin = _currentAdminMember.value
        val canBi = admin == null || admin.canReviewBi || admin.isPrimary
        if (!_isAdminAuthenticated.value || !canBi) return
        viewModelScope.launch {
            _isLoadingPendingVerifications.value = true
            _pendingVerificationsError.value = null
            repository.fetchPendingVerifications()
                .onSuccess { items ->
                    _pendingVerifications.value = items
                }
                .onFailure { err ->
                    _pendingVerificationsError.value = err.message?.let { AppI18n.translateDynamic(it) }
                        ?: AppI18n.get("Não foi possível carregar pedidos pendentes.")
                }
            _isLoadingPendingVerifications.value = false
        }
    }

    fun refreshSuperAdminDeviceStats() {
        val admin = _currentAdminMember.value
        val isSuperAdmin = admin == null || admin.isPrimary || admin.canManageAdmins
        if (!_isAdminAuthenticated.value || !isSuperAdmin) return
        viewModelScope.launch {
            _isLoadingDeviceStats.value = true
            _deviceStatsError.value = null
            repository.fetchSuperAdminDeviceStats()
                .onSuccess { stats ->
                    _superAdminDeviceStats.value = stats
                }
                .onFailure { err ->
                    _deviceStatsError.value = err.message?.takeIf { it.isNotBlank() }
                        ?: AppI18n.get("Não foi possível carregar os dispositivos.")
                }
            _isLoadingDeviceStats.value = false
        }
    }

    fun refreshAdminMacroStats(period: AdminStatsPeriod = _selectedMacroStatsPeriod.value) {
        _selectedMacroStatsPeriod.value = period
        if (!_isAdminAuthenticated.value) return
        viewModelScope.launch {
            _isLoadingMacroStats.value = true
            _macroStatsError.value = null
            repository.fetchAdminMacroStats(period)
                .onSuccess { stats ->
                    _adminMacroStats.value = stats
                }
                .onFailure { err ->
                    _macroStatsError.value = err.message?.let { AppI18n.translateDynamic(it) }
                        ?: AppI18n.get("Não foi possível carregar as estatísticas.")
                }
            _isLoadingMacroStats.value = false
        }
    }

    fun refreshDeviceAnalyticsStats() {
        if (!_isAdminAuthenticated.value) return
        viewModelScope.launch {
            _isLoadingDeviceAnalytics.value = true
            _deviceAnalyticsError.value = null
            repository.fetchDeviceAnalyticsStats()
                .onSuccess { summary ->
                    _deviceAnalyticsStats.value = summary
                }
                .onFailure { err ->
                    _deviceAnalyticsError.value = err.message?.takeIf { it.isNotBlank() }
                        ?: AppI18n.get("Não foi possível carregar o Device Analytics.")
                }
            _isLoadingDeviceAnalytics.value = false
        }
    }

    fun logoutAdmin() {
        repository.clearAdminSession()
        _isAdminAuthenticated.value = false
        _currentAdminMember.value = null
        _superAdminDeviceStats.value = null
        _deviceStatsError.value = null
        _adminMacroStats.value = null
        _macroStatsError.value = null
        _pendingVerifications.value = emptyList()
        _pendingVerificationsError.value = null
    }

    fun testSupabaseConnection() {
        viewModelScope.launch {
            _cloudCheckStatus.value = AppI18n.get("A verificar ligação ao Supabase...")
            val res = repository.testSupabaseConnection()
            _cloudCheckStatus.value = res.getOrElse { err ->
                "❌ ${err.message?.takeIf { it.isNotBlank() } ?: AppI18n.get("Erro ao testar ligação ao Supabase.")}"
            }
        }
    }

    fun saveAdminMember(
        email: String,
        displayName: String,
        password: String?,
        role: String,
        canReviewPayments: Boolean,
        canReviewBi: Boolean,
        canModerateProducts: Boolean,
        canManagePaymentInfo: Boolean,
        canManageAdmins: Boolean,
        isActive: Boolean = true,
        onResult: (Result<Unit>) -> Unit,
    ) {
        viewModelScope.launch {
            val res = runCatching {
                repository.saveAdminMember(
                    email = email,
                    displayName = displayName,
                    password = password,
                    role = role,
                    canReviewPayments = canReviewPayments,
                    canReviewBi = canReviewBi,
                    canModerateProducts = canModerateProducts,
                    canManagePaymentInfo = canManagePaymentInfo,
                    canManageAdmins = canManageAdmins,
                    isActive = isActive,
                )
                Unit
            }
            onResult(res)
        }
    }

    fun removeAdminMember(email: String, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val res = runCatching {
                repository.removeAdminMember(email)
            }
            onResult(res)
        }
    }

    fun approveBiVerification(deviceId: String = "", onResult: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            val res = runCatching {
                repository.approveBiVerification(targetDeviceId = deviceId)
                refreshPendingVerifications()
                container.refreshStorageBytes()
            }
            onResult(res)
        }
    }

    fun rejectBiVerification(deviceId: String = "", reason: String, onResult: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            val res = runCatching {
                repository.rejectBiVerification(targetDeviceId = deviceId, reason = reason)
                refreshPendingVerifications()
                container.refreshStorageBytes()
            }
            onResult(res)
        }
    }

    fun updateAdminPaymentInfo(iban: String, expressPhone: String, beneficiary: String, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            repository.updateAdminPaymentInfo(iban, expressPhone, beneficiary)
            onSaved()
        }
    }

    fun recordAdminAuditLog(
        actionType: String,
        targetLabel: String,
        details: String,
    ) {
        val actor = _currentAdminMember.value
        val email = actor?.email?.takeIf { it.isNotBlank() } ?: "admin"
        val role = actor?.role?.takeIf { it.isNotBlank() } ?: AdminRoles.MODERATOR
        viewModelScope.launch {
            repository.recordAdminAuditLog(
                actorEmail = email,
                actorRole = role,
                actionType = actionType,
                targetLabel = targetLabel,
                details = details,
            )
        }
    }

    suspend fun searchAdminDirectoryAccounts(query: String): Result<List<SellerProfileEntity>> =
        runCatching {
            repository.searchPublicSellers(query.trim())
        }

    suspend fun refreshAdminSearchDemands(): Result<List<SearchDemandEntity>> =
        repository.refreshSearchDemandsFromCloud()

    suspend fun sendAdminGlobalBroadcast(
        title: String,
        message: String,
        category: String,
    ): Result<Unit> = repository.sendGlobalBroadcastNotification(title, message, category)
}
