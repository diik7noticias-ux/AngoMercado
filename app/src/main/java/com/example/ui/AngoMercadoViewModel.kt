package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminConfigEntity
import com.example.data.AdminMemberEntity
import com.example.data.AppContainer
import com.example.data.AppNotificationEntity
import com.example.data.ProductRepository
import com.example.data.SecurePrefsManager
import com.example.data.SellerPlanType
import com.example.data.SellerProfileEntity
import com.example.data.SellerRecoverySqlOutcome
import com.example.data.SellerTier
import com.example.data.ThemeModePreference
import com.example.util.InputSanitizer
import com.example.util.LocalNotificationHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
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

    val sellerProfileState: StateFlow<SellerProfileEntity?> = repository.sellerProfile.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null,
    )

    val notificationsState: StateFlow<List<AppNotificationEntity>> = repository.notifications.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val unreadNotificationsCount: StateFlow<Int> = repository.unreadNotificationsCount.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0,
    )

    val adminConfigState: StateFlow<AdminConfigEntity?> = repository.adminConfig.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null,
    )

    val adminMembersState: StateFlow<List<AdminMemberEntity>> = repository.adminMembers.stateIn(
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

    private val _wellbeingDailyLimit = MutableStateFlow(
        securePrefs.getInt(SecurePrefsManager.KEY_WELLBEING_DAILY_LIMIT, 60),
    )
    val wellbeingDailyLimit: StateFlow<Int> = _wellbeingDailyLimit.asStateFlow()

    private val _wellbeingPauseMinutes = MutableStateFlow(
        securePrefs.getInt(SecurePrefsManager.KEY_WELLBEING_PAUSE_MINUTES, 20),
    )
    val wellbeingPauseMinutes: StateFlow<Int> = _wellbeingPauseMinutes.asStateFlow()

    val biometricTxRequiredState: StateFlow<Boolean> = container.biometricTxRequired

    init {
        LocalNotificationHelper.ensureChannel(application)
        viewModelScope.launch {
            container.refreshStorageBytes()
            repository.pruneExpiredNotifications()
            repository.ensurePrimaryAdminSeeded()
            repository.sellerProfile.collect { profile ->
                if (profile != null) {
                    securePrefs.saveSellerSession(
                        deviceId = profile.deviceId,
                        accountNumber = profile.accountNumber,
                        walletBalanceDt = profile.walletBalanceKz,
                    )
                }
            }
        }
    }

    fun setSearchBarOpen(open: Boolean) {
        _isSearchBarOpen.value = open
    }

    fun collapseSearchBarKeepText() {
        _isSearchBarOpen.value = false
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
                require(cleanName.isNotEmpty()) { "Informe o seu nome ou nome da loja." }
                require(cleanContact.filter { it.isDigit() }.length >= 9) { "Informe um contacto ou WhatsApp válido com 9 dígitos." }
                require(InputSanitizer.isValidSellerPin(cleanPin)) {
                    "Defina um PIN de segurança entre ${InputSanitizer.MIN_SELLER_PIN} e ${InputSanitizer.MAX_SELLER_PIN} dígitos."
                }

                val isVerifiedFlow = tier == SellerTier.VERIFIED
                val isCompanyFlow = tier == SellerTier.COMPANY
                val cleanBi = InputSanitizer.sanitizeBiNumber(biNumber)
                val cleanNif = if (isCompanyFlow) InputSanitizer.sanitizeText(companyNif, 30) else ""
                val companySubmittedAnyBi = isCompanyFlow && (
                    cleanBi.isNotEmpty() || biFrontUri != null || biBackUri != null || selfieUri != null
                    )

                if (isVerifiedFlow || companySubmittedAnyBi) {
                    require(cleanBi.length >= 6) { "Informe um número de BI válido." }
                    require(biFrontUri != null) { "Adicione a foto da Frente do BI." }
                    require(biBackUri != null) { "Adicione a foto do Verso do BI." }
                    require(selfieUri != null) { "Tire a Selfie na hora para comparar com o BI." }
                }

                val savedAvatar = if (avatarUri != null) {
                    runCatching { repository.saveSellerAvatar(avatarUri) }.getOrDefault("")
                } else {
                    ""
                }

                val resolvedTier = when {
                    isCompanyFlow -> SellerTier.COMPANY
                    isVerifiedFlow -> SellerTier.VERIFIED
                    else -> SellerTier.BASIC
                }

                val now = System.currentTimeMillis()
                val baseEntity = SellerProfileEntity(
                    sellerTier = resolvedTier,
                    companyNif = cleanNif,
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

                val finalProfile = if ((isVerifiedFlow || companySubmittedAnyBi) &&
                    biFrontUri != null &&
                    biBackUri != null &&
                    selfieUri != null
                ) {
                    repository.submitBiVerification(cleanBi, biFrontUri, biBackUri, selfieUri)
                } else {
                    val tierMsgTitle = if (isCompanyFlow) {
                        "Bem-vindo, Conta Empresa!"
                    } else {
                        "Bem-vindo, Vendedor Básico!"
                    }
                    val tierMsgBody = if (isCompanyFlow) {
                        "O seu Teste Grátis de 7 dias começou agora. Verifique o seu BI em Plano/Carteira para desbloquear até 10 anúncios/dia e selo Empresa Verificada ✓."
                    } else {
                        "O seu Teste Grátis de 7 dias começou agora (até ${ProductRepository.BASIC_DAILY_LIMIT} publicações/dia). Pode verificar o seu BI quando quiser para subir para 5/dia e ganhar o selo ✓!"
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

    fun updateSellerBio(bio: String, onResult: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            val res = runCatching {
                repository.updateSellerBio(bio)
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

    fun setBiometricTxRequired(required: Boolean) {
        container.setBiometricTxRequired(required)
        viewModelScope.launch {
            container.emitFeedbackSuspend(
                if (required) {
                    "Biometria ativada para saldo e transferências P2P."
                } else {
                    "Biometria desativada para transações."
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
            container.emitFeedbackSuspend("Definições de bem-estar guardadas ($safeLimit min/dia).")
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

    // --- Global Admin Session & Settings ---

    fun setupAdminAccount(email: String, password: String, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val res = runCatching {
                val member = repository.setupAdminAccount(email, password)
                _currentAdminMember.value = member
                _isAdminAuthenticated.value = true
                repository.syncAdminReceiptsFromCloud()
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
            }
            onResult(member != null)
        }
    }

    fun logoutAdmin() {
        repository.clearAdminSession()
        _isAdminAuthenticated.value = false
        _currentAdminMember.value = null
    }

    fun testSupabaseConnection() {
        viewModelScope.launch {
            _cloudCheckStatus.value = "A verificar ligação ao Supabase..."
            val res = repository.testSupabaseConnection()
            _cloudCheckStatus.value = res.getOrElse { err ->
                "❌ ${err.message ?: "Erro ao testar ligação ao Supabase."}"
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

    fun approveBiVerification() {
        viewModelScope.launch {
            repository.approveBiVerification()
            container.refreshStorageBytes()
        }
    }

    fun rejectBiVerification(reason: String) {
        viewModelScope.launch {
            repository.rejectBiVerification(reason)
            container.refreshStorageBytes()
        }
    }

    fun updateAdminPaymentInfo(iban: String, expressPhone: String, beneficiary: String, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            repository.updateAdminPaymentInfo(iban, expressPhone, beneficiary)
            onSaved()
        }
    }
}
