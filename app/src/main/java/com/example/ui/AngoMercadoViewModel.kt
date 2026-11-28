package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminConfigEntity
import com.example.data.AdminMemberEntity
import com.example.data.AiModelTestResult
import com.example.data.AngolaGeography
import com.example.data.AngoMercadoDatabase
import com.example.data.AppNotificationEntity
import com.example.data.ChatContextType
import com.example.data.ChatConversationEntity
import com.example.data.ChatMessageEntity
import com.example.data.ConnectionStatus
import com.example.data.DtTransferCloudResult
import com.example.data.EmotionalCategory
import com.example.data.FeedType
import com.example.data.FeedbackReportEntity
import com.example.data.GeminiReceiptAnalyzer
import com.example.data.GeneratedAgentPost
import com.example.data.LocalMediaStorage
import com.example.data.PaymentReceiptEntity
import com.example.data.ProductCategories
import com.example.data.ProductCommentEntity
import com.example.data.ProductEntity
import com.example.data.ProductMediaType
import com.example.data.ProductPostMode
import com.example.data.ProductRepository
import com.example.data.PublishEligibility
import com.example.data.PublishProductRequest
import com.example.data.ReferralStatsOutcome
import com.example.data.SavedPostEntity
import com.example.data.SearchDemandEntity
import com.example.data.SeedAgentConfigEntity
import com.example.data.SellerPlanType
import com.example.data.SellerProfileEntity
import com.example.data.SellerRecoverySqlOutcome
import com.example.data.SellerTier
import com.example.data.SocialAndChatRepository
import com.example.data.SocialFeedCommentEntity
import com.example.data.SocialFeedPostEntity
import com.example.data.SupabaseCloudClient
import com.example.data.ThemeModePreference
import com.example.data.UserConnectionEntity
import com.example.data.WalletTransactionEntity
import com.example.util.InputSanitizer
import com.example.util.LocalNotificationHelper
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

data class PublishFormState(
    val title: String = "",
    val description: String = "",
    val priceInput: String = "",
    val priceOnRequest: Boolean = false,
    val isNegotiable: Boolean = false,
    val category: String = ProductCategories.all.first(),
    val sellerName: String = "",
    val sellerContact: String = "",
    val alternativeContact: String = "",
    val sellerAvatarPath: String = "",
    val originProvince: String = "Luanda",
    val originMunicipality: String = "Luanda",
    val targetProvince: String = "Luanda",
    val targetMunicipality: String = "Luanda",
    val sameTargetLocation: Boolean = true,
    val isFeatured: Boolean = false,
    val sponsorDays: Int = 1,
    val useDefaultSponsorLocation: Boolean = true,
    val sponsorTargetProvince: String = "Luanda",
    val sponsorTargetMunicipality: String = "Luanda",
    val saveSellerProfileMemory: Boolean = true,
    val useMemoryProfile: Boolean = true,
    val hasMemoryProfile: Boolean = false,
    val memoryProfileSummary: String = "",
    val publishDestination: String = "MERCADO",
    val marketPostMode: String = ProductPostMode.SELL,
    val socialCategory: String = EmotionalCategory.DEBATE,
    val mediaType: ProductMediaType = ProductMediaType.PHOTOS,
    val selectedUris: List<Uri> = emptyList(),
    val isPublishing: Boolean = false,
    val errorMessage: String? = null,
)

data class VitrineUiState(
    val products: List<ProductEntity> = emptyList(),
    val totalCount: Int = 0,
    val searchQuery: String = "",
    val selectedCategory: String = "Todos",
    val selectedProvince: String = "Todas",
    val selectedMunicipality: String = "Todos",
    val selectedPostMode: String = "ALL",
    val totalStorageBytes: Long = 0L,
    val isRefreshing: Boolean = false,
    val isInitialLoading: Boolean = true,
)

data class GuestCommenterMemory(
    val name: String = "",
    val province: String = "Luanda",
    val municipality: String = "Luanda",
)

class AngoMercadoViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AngoMercadoDatabase.getInstance(application)
    private val mediaStorage = LocalMediaStorage(application)
    private val cloudClient = SupabaseCloudClient(mediaStorage)
    val repository = ProductRepository(
        database.productDao(),
        database.sellerProfileDao(),
        database.productCommentDao(),
        database.paymentReceiptDao(),
        database.appNotificationDao(),
        database.adminConfigDao(),
        database.adminMemberDao(),
        database.searchDemandDao(),
        database.walletTransactionDao(),
        database.userInteractionDao(),
        mediaStorage,
        cloudClient,
        aiReceiptAnalyzer = GeminiReceiptAnalyzer(),
        onReceiptStatusChanged = { updatedReceipt ->
            LocalNotificationHelper.notifyReceiptStatusChanged(getApplication(), updatedReceipt)
        },
    )

    val socialChatRepository = SocialAndChatRepository(
        database.socialFeedPostDao(),
        database.socialFeedCommentDao(),
        database.chatDao(),
        database.seedAgentDao(),
        database.sellerProfileDao(),
        database.userConnectionDao(),
        database.savedPostDao(),
        database.feedbackReportDao(),
        cloudClient,
        productDao = database.productDao(),
        notificationDao = database.appNotificationDao(),
    )

    val isCloudConfigured: Boolean
        get() = repository.isCloudConfigured

    private val _searchDraft = MutableStateFlow("")
    val searchDraft: StateFlow<String> = _searchDraft.asStateFlow()
    private val submittedSearchQuery = MutableStateFlow("")
    private val _isSearchBarOpen = MutableStateFlow(false)
    val isSearchBarOpen: StateFlow<Boolean> = _isSearchBarOpen.asStateFlow()
    private val selectedCategory = MutableStateFlow("Todos")
    private val selectedProvince = MutableStateFlow("Luanda")
    val selectedProvinceState: StateFlow<String> = selectedProvince.asStateFlow()
    private val selectedMunicipality = MutableStateFlow("Todos")
    val selectedMunicipalityState: StateFlow<String> = selectedMunicipality.asStateFlow()
    private val selectedPostMode = MutableStateFlow("ALL")
    private val storageBytes = MutableStateFlow(0L)
    private val isRefreshing = MutableStateFlow(false)
    private val isInitialVitrineLoading = MutableStateFlow(true)
    private val isInitialFeedsLoading = MutableStateFlow(true)
    val isInitialFeedsLoadingState: StateFlow<Boolean> = isInitialFeedsLoading.asStateFlow()
    private val _isRefreshingFeeds = MutableStateFlow(false)
    val isRefreshingFeedsState: StateFlow<Boolean> = _isRefreshingFeeds.asStateFlow()

    private val _reactionFeedback = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val reactionFeedback: SharedFlow<String> = _reactionFeedback.asSharedFlow()

    private val guestPrefs = application.getSharedPreferences("angomercado_guest_prefs", Context.MODE_PRIVATE)
    private val installationActorId: String = run {
        val existing = guestPrefs.getString("installation_actor_id", "")?.trim().orEmpty()
        if (existing.isNotBlank()) {
            existing
        } else {
            val generated = "USR-" + java.util.UUID.randomUUID().toString().replace("-", "").take(12).uppercase()
            guestPrefs.edit().putString("installation_actor_id", generated).apply()
            generated
        }
    }

    private suspend fun currentActorId(): String =
        repository.getSellerProfile()?.deviceId?.takeIf { it.isNotBlank() } ?: installationActorId

    private suspend fun currentActorIds(): List<String> =
        listOfNotNull(
            installationActorId,
            repository.getSellerProfile()?.deviceId?.takeIf { it.isNotBlank() },
        ).distinct()

    private suspend fun resolveViewerProvince(overrideProvince: String? = null): String {
        val override = overrideProvince?.trim()?.takeIf { it.isNotBlank() }
        if (override != null) return override
        val selected = selectedProvince.value.takeIf { it != "Todas" && it.isNotBlank() }
        if (selected != null) return selected
        val profileProv = repository.getSellerProfile()?.originProvince?.takeIf { it.isNotBlank() }
        if (profileProv != null) return profileProv
        val guestProv = _guestCommenter.value.province.takeIf { it.isNotBlank() }
        return guestProv ?: "Luanda"
    }

    private val _recentSearches = MutableStateFlow(
        ProductEntity.decodeStringListJson(guestPrefs.getString("recent_searches_json", "[]") ?: "[]"),
    )
    val recentSearchesState: StateFlow<List<String>> = _recentSearches.asStateFlow()

    private val _guestCommenter = MutableStateFlow(
        GuestCommenterMemory(
            name = guestPrefs.getString("guest_name", "") ?: "",
            province = guestPrefs.getString("guest_province", "Luanda") ?: "Luanda",
            municipality = guestPrefs.getString("guest_municipality", "Luanda") ?: "Luanda",
        ),
    )
    val guestCommenterState: StateFlow<GuestCommenterMemory> = _guestCommenter.asStateFlow()

    private val _publishForm = MutableStateFlow(PublishFormState())
    val publishForm: StateFlow<PublishFormState> = _publishForm.asStateFlow()

    private val _isAdminAuthenticated = MutableStateFlow(false)
    val isAdminAuthenticated: StateFlow<Boolean> = _isAdminAuthenticated.asStateFlow()

    private val _currentAdminMember = MutableStateFlow<AdminMemberEntity?>(null)
    val currentAdminMember: StateFlow<AdminMemberEntity?> = _currentAdminMember.asStateFlow()

    private val _cloudCheckStatus = MutableStateFlow<String?>(null)
    val cloudCheckStatus: StateFlow<String?> = _cloudCheckStatus.asStateFlow()

    val sellerProfileState: StateFlow<SellerProfileEntity?> = repository.sellerProfile.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null,
    )

    val todayPublishCountState: StateFlow<Int> = repository.observeTodayPublishCount().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0,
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

    val allReceiptsState: StateFlow<List<PaymentReceiptEntity>> = repository.allReceipts.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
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

    val topSearchDemandsState: StateFlow<List<SearchDemandEntity>> = repository.topSearchDemands.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val walletTransactionsState: StateFlow<List<WalletTransactionEntity>> = repository.walletTransactions.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val comunidadePostsState: StateFlow<List<SocialFeedPostEntity>> = socialChatRepository.comunidadePosts.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val mundoPostsState: StateFlow<List<SocialFeedPostEntity>> = socialChatRepository.mundoPosts.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val conversationsState: StateFlow<List<ChatConversationEntity>> = socialChatRepository.conversations.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val seedAgentsState: StateFlow<List<SeedAgentConfigEntity>> = socialChatRepository.seedAgents.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val connectionsState: StateFlow<List<UserConnectionEntity>> = socialChatRepository.connections.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val savedPostsState: StateFlow<List<SavedPostEntity>> = socialChatRepository.savedPosts.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val feedbackReportsState: StateFlow<List<FeedbackReportEntity>> = socialChatRepository.feedbackReports.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    private val _themeModeState = MutableStateFlow(
        guestPrefs.getString("theme_mode", ThemeModePreference.SYSTEM) ?: ThemeModePreference.SYSTEM,
    )
    val themeModeState: StateFlow<String> = _themeModeState.asStateFlow()

    private val _wellbeingDailyLimit = MutableStateFlow(
        guestPrefs.getInt("wellbeing_daily_limit", 60),
    )
    val wellbeingDailyLimit: StateFlow<Int> = _wellbeingDailyLimit.asStateFlow()

    private val _wellbeingPauseMinutes = MutableStateFlow(
        guestPrefs.getInt("wellbeing_pause_minutes", 20),
    )
    val wellbeingPauseMinutes: StateFlow<Int> = _wellbeingPauseMinutes.asStateFlow()

    private val _socialSearchQuery = MutableStateFlow("")
    val socialSearchQuery: StateFlow<String> = _socialSearchQuery.asStateFlow()

    private val _chatSearchQuery = MutableStateFlow("")
    val chatSearchQuery: StateFlow<String> = _chatSearchQuery.asStateFlow()

    val vitrineState: StateFlow<VitrineUiState> = combine(
        combine(
            repository.allProducts,
            submittedSearchQuery,
            selectedCategory,
            selectedProvince,
            selectedMunicipality,
            selectedPostMode,
        ) { arr ->
            @Suppress("UNCHECKED_CAST")
            val products = arr[0] as List<ProductEntity>
            val query = arr[1] as String
            val category = arr[2] as String
            val province = arr[3] as String
            val municipality = arr[4] as String
            val postMode = arr[5] as String
            VitrineFilterInput(products, query, category, province, municipality, postMode)
        },
        storageBytes,
        combine(isRefreshing, isInitialVitrineLoading) { refreshing, initialLoading ->
            refreshing to initialLoading
        },
        combine(sellerProfileState, connectionsState) { profile, conns ->
            profile to conns
        },
        guestCommenterState,
    ) { filterData, bytes, loadingPair, profileAndConns, guest ->
        val (refreshing, initialLoading) = loadingPair
        val (profile, conns) = profileAndConns
        val connectedNames = conns
            .filter { it.status == ConnectionStatus.ACCEPTED }
            .map { it.peerName.trim().lowercase() }
            .toSet()
        val products = filterData.products
        val query = filterData.query
        val category = filterData.category
        val province = filterData.province
        val municipality = filterData.municipality
        val postMode = filterData.postMode
        val trimmed = query.trim().lowercase()
        val filtered = products.filter { item ->
            val matchesPostMode = postMode == "ALL" || item.postMode == postMode
            val matchesCategory = category == "Todos" || item.category == category
            val matchesProvince = province == "Todas" ||
                item.originProvince.equals(province, ignoreCase = true) ||
                item.targetProvince.equals(province, ignoreCase = true)
            val matchesMunicipality = municipality == "Todos" ||
                item.originMunicipality.equals(municipality, ignoreCase = true) ||
                item.targetMunicipality.equals(municipality, ignoreCase = true)
            val matchesQuery = trimmed.isEmpty() ||
                item.title.lowercase().contains(trimmed) ||
                item.description.lowercase().contains(trimmed) ||
                item.location.lowercase().contains(trimmed) ||
                item.sellerName.lowercase().contains(trimmed) ||
                item.originMunicipality.lowercase().contains(trimmed) ||
                item.originProvince.lowercase().contains(trimmed) ||
                item.category.lowercase().contains(trimmed)
            matchesPostMode && matchesCategory && matchesProvince && matchesMunicipality && matchesQuery
        }
        val viewerProvince = if (province != "Todas") {
            province
        } else {
            profile?.originProvince?.takeIf { it.isNotBlank() } ?: guest.province
        }
        val viewerMunicipality = when {
            municipality != "Todos" -> municipality
            province != "Todas" && profile?.originProvince.equals(province, ignoreCase = true) ->
                profile?.originMunicipality.orEmpty()
            province == "Todas" -> profile?.originMunicipality?.takeIf { it.isNotBlank() } ?: guest.municipality
            else -> ""
        }
        val ranked = VitrineRankingHelper.rankProducts(
            products = filtered,
            viewerProvince = viewerProvince,
            viewerMunicipality = viewerMunicipality,
            connectedNames = connectedNames,
        )
        VitrineUiState(
            products = ranked,
            totalCount = products.size,
            searchQuery = query,
            selectedCategory = category,
            selectedProvince = province,
            selectedMunicipality = municipality,
            selectedPostMode = postMode,
            totalStorageBytes = bytes,
            isRefreshing = refreshing,
            isInitialLoading = initialLoading,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = VitrineUiState(),
    )

    private val _aiModelTestResults = MutableStateFlow<List<AiModelTestResult>>(emptyList())
    val aiModelTestResults: StateFlow<List<AiModelTestResult>> = _aiModelTestResults.asStateFlow()
    private val _isTestingAiModels = MutableStateFlow(false)
    val isTestingAiModels: StateFlow<Boolean> = _isTestingAiModels.asStateFlow()

    fun runAiModelsTest() {
        if (_isTestingAiModels.value) return
        _isTestingAiModels.value = true
        viewModelScope.launch {
            try {
                val results = socialChatRepository.testAllAiModels()
                _aiModelTestResults.value = results
            } catch (e: Exception) {
                _aiModelTestResults.value = listOf(
                    AiModelTestResult("error", "Erro ao executar testes", false, 0L, e.message ?: "Erro desconhecido"),
                )
            } finally {
                _isTestingAiModels.value = false
            }
        }
    }

    init {
        LocalNotificationHelper.ensureChannel(application)
        refreshStorageBytes()
        observeSellerProfile()
        viewModelScope.launch {
            repository.pruneExpiredNotifications()
            repository.ensurePrimaryAdminSeeded()
            socialChatRepository.ensureSeedDataInitialized()
            isInitialFeedsLoading.value = false
            if (repository.getAllProductsSnapshot().isNotEmpty()) {
                isInitialVitrineLoading.value = false
            }
            if (repository.isCloudConfigured) {
                val vitrineJob = async {
                    try {
                        repository.syncVitrineFromCloud(currentActorIds())
                    } finally {
                        isInitialVitrineLoading.value = false
                    }
                }
                val feedsJob = async {
                    try {
                        socialChatRepository.syncFeedsFromCloud()
                    } finally {
                        isInitialFeedsLoading.value = false
                    }
                }
                awaitAll(vitrineJob, feedsJob)
                socialChatRepository.notifyForNewConnectedPublications()
                refreshStorageBytes()
            } else {
                socialChatRepository.notifyForNewConnectedPublications()
                isInitialVitrineLoading.value = false
            }
        }
        viewModelScope.launch {
            while (isActive) {
                delay(12_000L)
                if (repository.isCloudConfigured && repository.getSellerProfile() != null) {
                    repository.syncSellerReceiptsAndWalletFromCloud()
                }
            }
        }
    }

    fun syncSellerReceiptsNow() {
        if (!repository.isCloudConfigured) return
        viewModelScope.launch {
            repository.syncSellerReceiptsAndWalletFromCloud()
        }
    }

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

                refreshStorageBytes()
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
            refreshStorageBytes()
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
            refreshStorageBytes()
            onDone()
        }
    }

    fun logoutSeller(onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.logoutSeller()
            refreshStorageBytes()
            onDone()
        }
    }

    suspend fun getReferralStats(): ReferralStatsOutcome =
        repository.getReferralStats()

    fun updateBasicAvatar(avatarUri: Uri, onResult: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            val res = runCatching {
                repository.updateBasicAvatar(avatarUri)
                refreshStorageBytes()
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

    private fun observeSellerProfile() {
        viewModelScope.launch {
            repository.sellerProfile.collect { profile ->
                if (profile != null) {
                    val summary = "${profile.name} • ${profile.originMunicipality}, ${profile.originProvince}"
                    _publishForm.update { current ->
                        if (current.useMemoryProfile) {
                            current.copy(
                                hasMemoryProfile = true,
                                memoryProfileSummary = summary,
                                sellerName = profile.name,
                                sellerContact = profile.contact,
                                sellerAvatarPath = profile.avatarPath,
                                originProvince = profile.originProvince,
                                originMunicipality = profile.originMunicipality,
                                targetProvince = profile.targetProvince,
                                targetMunicipality = profile.targetMunicipality,
                                sponsorTargetProvince = if (current.useDefaultSponsorLocation) {
                                    profile.targetProvince.ifBlank { profile.originProvince }
                                } else {
                                    current.sponsorTargetProvince
                                },
                                sponsorTargetMunicipality = if (current.useDefaultSponsorLocation) {
                                    profile.targetMunicipality.ifBlank { profile.originMunicipality }
                                } else {
                                    current.sponsorTargetMunicipality
                                },
                                sameTargetLocation = profile.originProvince == profile.targetProvince &&
                                    profile.originMunicipality == profile.targetMunicipality,
                            )
                        } else {
                            current.copy(
                                hasMemoryProfile = true,
                                memoryProfileSummary = summary,
                                sellerAvatarPath = profile.avatarPath,
                            )
                        }
                    }
                } else {
                    _publishForm.update {
                        it.copy(hasMemoryProfile = false, memoryProfileSummary = "")
                    }
                }
            }
        }
    }

    fun observeProduct(productId: String): Flow<ProductEntity?> =
        repository.observeProduct(productId)

    fun observeComments(productId: String): Flow<List<ProductCommentEntity>> =
        repository.observeComments(productId)

    fun syncCommentsForProduct(productId: String) {
        if (!repository.isCloudConfigured || productId.isBlank()) return
        viewModelScope.launch {
            repository.syncCommentsFromCloud(productId, currentActorIds())
        }
    }

    fun addComment(
        productId: String,
        authorName: String,
        authorLocation: String,
        text: String,
        parentCommentId: String? = null,
        guestProvince: String? = null,
        guestMunicipality: String? = null,
        onResult: (Result<Unit>) -> Unit = {},
    ) {
        viewModelScope.launch {
            val res = runCatching {
                val profile = repository.getSellerProfile()
                val effectiveRegion = resolveViewerProvince(guestProvince)
                // Save guest identity locally for future convenience when not a registered seller
                if (profile == null && authorName.isNotBlank()) {
                    val cleanGuestName = InputSanitizer.sanitizeText(authorName, InputSanitizer.MAX_AUTHOR_NAME)
                    val prov = InputSanitizer.sanitizeText(guestProvince ?: _guestCommenter.value.province, 50)
                    val mun = InputSanitizer.sanitizeText(guestMunicipality ?: _guestCommenter.value.municipality, 60)
                    guestPrefs.edit()
                        .putString("guest_name", cleanGuestName)
                        .putString("guest_province", prov)
                        .putString("guest_municipality", mun)
                        .apply()
                    _guestCommenter.value = GuestCommenterMemory(cleanGuestName, prov, mun)
                }

                val targetProduct = repository.getAllProductsSnapshot().firstOrNull { it.id == productId }
                val isSeller = profile != null && targetProduct != null &&
                    (profile.name.equals(targetProduct.sellerName, ignoreCase = true) ||
                        (profile.contact.isNotBlank() && profile.contact == targetProduct.sellerContact))

                val actorId = currentActorId()
                repository.addComment(
                    productId = productId,
                    authorName = authorName,
                    authorLocation = authorLocation,
                    text = text,
                    parentCommentId = parentCommentId,
                    isSellerReply = isSeller,
                    authorActorId = actorId,
                    actorIds = currentActorIds(),
                )
                repository.recordProductView(productId, actorId, effectiveRegion)
            }
            onResult(res.map { })
        }
    }

    fun toggleLike(product: ProductEntity) {
        viewModelScope.launch {
            val actorId = currentActorId()
            val region = resolveViewerProvince()
            repository.recordProductView(product.id, actorId, region)
            repository.toggleLike(product, actorId).onFailure { err ->
                _reactionFeedback.tryEmit(err.message ?: "Só pode reagir uma vez a este anúncio.")
            }
        }
    }

    fun toggleFire(product: ProductEntity) {
        viewModelScope.launch {
            val actorId = currentActorId()
            val region = resolveViewerProvince()
            repository.recordProductView(product.id, actorId, region)
            repository.toggleFire(product, actorId).onFailure { err ->
                _reactionFeedback.tryEmit(err.message ?: "Só pode reagir uma vez a este anúncio.")
            }
        }
    }

    fun recordProductView(productId: String) {
        if (productId.isBlank()) return
        viewModelScope.launch {
            repository.recordProductView(productId, currentActorId(), resolveViewerProvince())
        }
    }

    fun renewProduct(product: ProductEntity, onRenewed: () -> Unit = {}) {
        viewModelScope.launch {
            repository.renewProduct(product.id)
            onRenewed()
        }
    }

    fun refreshVitrine(onCompleted: (Int) -> Unit = {}) {
        if (isRefreshing.value) return
        viewModelScope.launch {
            isRefreshing.value = true
            try {
                if (repository.isCloudConfigured) {
                    repository.syncVitrineFromCloud(currentActorIds())
                }
                socialChatRepository.notifyForNewConnectedPublications()
                storageBytes.value = repository.getTotalStorageBytes()
                val snapshot = repository.getAllProductsSnapshot()
                kotlinx.coroutines.delay(300)
                onCompleted(snapshot.size)
            } finally {
                isRefreshing.value = false
            }
        }
    }

    fun onSearchDraftChanged(query: String) {
        val clamped = InputSanitizer.clampInput(query, InputSanitizer.MAX_SEARCH_QUERY)
        _searchDraft.value = clamped
        submittedSearchQuery.value = InputSanitizer.sanitizeText(clamped, InputSanitizer.MAX_SEARCH_QUERY)
    }

    fun setSearchBarOpen(open: Boolean) {
        _isSearchBarOpen.value = open
    }

    fun collapseSearchBarKeepText() {
        _isSearchBarOpen.value = false
    }

    fun submitSearch(termOverride: String? = null) {
        val raw = InputSanitizer.sanitizeText(termOverride ?: _searchDraft.value, InputSanitizer.MAX_SEARCH_QUERY)
        if (termOverride != null) {
            _searchDraft.value = raw
        }
        if (raw.isEmpty()) {
            submittedSearchQuery.value = ""
            return
        }
        submittedSearchQuery.value = raw

        // Save word only when the user explicitly clicks the Search button
        if (raw.length >= 2) {
            val updatedRecent = (listOf(raw) + _recentSearches.value.filterNot { it.equals(raw, ignoreCase = true) })
                .take(6)
            _recentSearches.value = updatedRecent
            guestPrefs.edit()
                .putString("recent_searches_json", ProductEntity.encodeStringListJson(updatedRecent))
                .apply()
        }

        // Check if matching products exist; if none, notify sellers of unmet customer demand
        viewModelScope.launch {
            val all = repository.getAllProductsSnapshot()
            val needle = raw.lowercase()
            val cat = selectedCategory.value
            val prov = selectedProvince.value
            val matchCount = all.count { item ->
                val matchesCategory = cat == "Todos" || item.category == cat
                val matchesProvince = prov == "Todas" ||
                    item.originProvince.equals(prov, ignoreCase = true) ||
                    item.targetProvince.equals(prov, ignoreCase = true)
                val matchesQuery = item.title.lowercase().contains(needle) ||
                    item.description.lowercase().contains(needle) ||
                    item.location.lowercase().contains(needle) ||
                    item.sellerName.lowercase().contains(needle) ||
                    item.originMunicipality.lowercase().contains(needle) ||
                    item.originProvince.lowercase().contains(needle) ||
                    item.category.lowercase().contains(needle)
                matchesCategory && matchesProvince && matchesQuery
            }
            if (matchCount == 0 && needle.length >= 3) {
                repository.recordMissedSearchDemand(raw, prov)
            }
        }
    }

    fun clearSearch() {
        _searchDraft.value = ""
        submittedSearchQuery.value = ""
        _isSearchBarOpen.value = false
    }

    fun prefillPublishTitle(title: String) {
        _publishForm.update {
            it.copy(
                title = InputSanitizer.sanitizeText(title, InputSanitizer.MAX_PRODUCT_TITLE),
                errorMessage = null,
            )
        }
    }

    fun onCategorySelected(category: String) {
        selectedCategory.value = category
    }

    fun onProvinceSelected(province: String) {
        selectedProvince.value = province
        selectedMunicipality.value = "Todos"
    }

    fun onMunicipalitySelected(municipality: String) {
        selectedMunicipality.value = municipality
    }

    fun onPostModeSelected(mode: String) {
        selectedPostMode.value = mode
    }

    fun onPublishDestinationChanged(destination: String) {
        _publishForm.update { it.copy(publishDestination = destination, errorMessage = null) }
    }

    fun onMarketPostModeChanged(mode: String) {
        _publishForm.update { it.copy(marketPostMode = mode, errorMessage = null) }
    }

    fun onSocialCategoryChanged(category: String) {
        _publishForm.update { it.copy(socialCategory = category, errorMessage = null) }
    }

    fun onPublishTitleChanged(value: String) {
        _publishForm.update {
            it.copy(
                title = InputSanitizer.clampInput(value, InputSanitizer.MAX_PRODUCT_TITLE),
                errorMessage = null,
            )
        }
    }

    fun onPublishDescriptionChanged(value: String) {
        _publishForm.update {
            it.copy(description = InputSanitizer.clampInput(value, InputSanitizer.MAX_PRODUCT_DESCRIPTION))
        }
    }

    fun onPublishPriceChanged(value: String) {
        val digitsOnly = value.filter { it.isDigit() }.take(12)
        _publishForm.update { it.copy(priceInput = digitsOnly, errorMessage = null) }
    }

    fun onPriceOnRequestChanged(enabled: Boolean) {
        _publishForm.update { it.copy(priceOnRequest = enabled, errorMessage = null) }
    }

    fun onIsNegotiableChanged(enabled: Boolean) {
        _publishForm.update { it.copy(isNegotiable = enabled) }
    }

    fun onPublishCategoryChanged(category: String) {
        _publishForm.update { it.copy(category = category) }
    }

    fun onSellerNameChanged(name: String) {
        _publishForm.update {
            it.copy(sellerName = InputSanitizer.clampInput(name, InputSanitizer.MAX_SELLER_NAME))
        }
    }

    fun onPublishContactChanged(value: String) {
        _publishForm.update { it.copy(sellerContact = InputSanitizer.sanitizePhone(value)) }
    }

    fun onAlternativeContactChanged(value: String) {
        _publishForm.update { it.copy(alternativeContact = InputSanitizer.sanitizePhone(value)) }
    }

    fun onOriginProvinceChanged(province: String) {
        val defaultMun = AngolaGeography.getMunicipalities(province).firstOrNull() ?: province
        _publishForm.update { current ->
            current.copy(
                originProvince = province,
                originMunicipality = defaultMun,
                targetProvince = if (current.sameTargetLocation) province else current.targetProvince,
                targetMunicipality = if (current.sameTargetLocation) defaultMun else current.targetMunicipality,
            )
        }
    }

    fun onOriginMunicipalityChanged(municipality: String) {
        _publishForm.update { current ->
            current.copy(
                originMunicipality = municipality,
                targetMunicipality = if (current.sameTargetLocation) municipality else current.targetMunicipality,
            )
        }
    }

    fun onTargetProvinceChanged(province: String) {
        val defaultMun = AngolaGeography.getMunicipalities(province).firstOrNull() ?: province
        _publishForm.update { it.copy(targetProvince = province, targetMunicipality = defaultMun) }
    }

    fun onTargetMunicipalityChanged(municipality: String) {
        _publishForm.update { it.copy(targetMunicipality = municipality) }
    }

    fun onSameTargetLocationChanged(same: Boolean) {
        _publishForm.update { current ->
            if (same) {
                current.copy(
                    sameTargetLocation = true,
                    targetProvince = current.originProvince,
                    targetMunicipality = current.originMunicipality,
                )
            } else {
                current.copy(sameTargetLocation = false)
            }
        }
    }

    fun onIsFeaturedChanged(featured: Boolean) {
        _publishForm.update { it.copy(isFeatured = featured) }
    }

    fun onSponsorDaysChanged(days: Int) {
        _publishForm.update { it.copy(sponsorDays = days.coerceAtLeast(1)) }
    }

    fun onUseDefaultSponsorLocationChanged(useDefault: Boolean) {
        _publishForm.update { current ->
            if (useDefault) {
                current.copy(
                    useDefaultSponsorLocation = true,
                    sponsorTargetProvince = current.targetProvince.ifBlank { current.originProvince },
                    sponsorTargetMunicipality = current.targetMunicipality.ifBlank { current.originMunicipality },
                )
            } else {
                current.copy(useDefaultSponsorLocation = false)
            }
        }
    }

    fun onSponsorTargetProvinceChanged(province: String) {
        val defaultMun = AngolaGeography.getMunicipalities(province).firstOrNull() ?: province
        _publishForm.update {
            it.copy(
                useDefaultSponsorLocation = false,
                sponsorTargetProvince = province,
                sponsorTargetMunicipality = defaultMun,
            )
        }
    }

    fun onSponsorTargetMunicipalityChanged(municipality: String) {
        _publishForm.update {
            it.copy(
                useDefaultSponsorLocation = false,
                sponsorTargetMunicipality = InputSanitizer.clampInput(municipality, 60),
            )
        }
    }

    fun onSaveSellerProfileMemoryChanged(save: Boolean) {
        _publishForm.update { it.copy(saveSellerProfileMemory = save) }
    }

    fun onUseMemoryProfileToggled(use: Boolean) {
        _publishForm.update { it.copy(useMemoryProfile = use) }
        if (use) {
            viewModelScope.launch {
                val profile = repository.getSellerProfile()
                if (profile != null) {
                    _publishForm.update { current ->
                        current.copy(
                            sellerName = profile.name,
                            sellerContact = profile.contact,
                            sellerAvatarPath = profile.avatarPath,
                            originProvince = profile.originProvince,
                            originMunicipality = profile.originMunicipality,
                            targetProvince = profile.targetProvince,
                            targetMunicipality = profile.targetMunicipality,
                            sameTargetLocation = profile.originProvince == profile.targetProvince &&
                                profile.originMunicipality == profile.targetMunicipality,
                        )
                    }
                }
            }
        }
    }

    fun onMediaTypeChanged(newType: ProductMediaType) {
        _publishForm.update { current ->
            if (current.mediaType == newType) current
            else current.copy(mediaType = newType, selectedUris = emptyList(), errorMessage = null)
        }
    }

    fun onPhotosPicked(uris: List<Uri>): Int {
        if (uris.isEmpty()) return 0
        var droppedCount = 0
        _publishForm.update { current ->
            val combined = (current.selectedUris + uris).distinct()
            val capped = combined.take(4)
            droppedCount = (combined.size - capped.size).coerceAtLeast(0)
            current.copy(
                mediaType = ProductMediaType.PHOTOS,
                selectedUris = capped,
                errorMessage = null,
            )
        }
        return droppedCount
    }

    fun onVideoPicked(uri: Uri?) {
        if (uri == null) return
        _publishForm.update { current ->
            current.copy(
                mediaType = ProductMediaType.VIDEO,
                selectedUris = listOf(uri),
                errorMessage = null,
            )
        }
    }

    fun addCapturedPhoto(uri: Uri) {
        _publishForm.update { current ->
            val updated = (current.selectedUris + uri).take(4)
            current.copy(
                mediaType = ProductMediaType.PHOTOS,
                selectedUris = updated,
                errorMessage = null,
            )
        }
    }

    fun setCapturedVideo(uri: Uri) {
        _publishForm.update { current ->
            current.copy(
                mediaType = ProductMediaType.VIDEO,
                selectedUris = listOf(uri),
                errorMessage = null,
            )
        }
    }

    fun createTempCameraImageUri(): Pair<File, Uri> =
        mediaStorage.createTempCameraImageUri()

    fun createTempCameraVideoUri(): Pair<File, Uri> =
        mediaStorage.createTempCameraVideoUri()

    fun removeSelectedMediaAt(index: Int) {
        _publishForm.update { current ->
            val updated = current.selectedUris.filterIndexed { i, _ -> i != index }
            current.copy(selectedUris = updated, errorMessage = null)
        }
    }

    fun toggleFeaturedProduct(product: ProductEntity) {
        viewModelScope.launch {
            val newFeatured = !product.isFeatured
            repository.toggleProductFeatured(product.id, newFeatured)
        }
    }

    fun publishProduct(onSuccess: (ProductEntity) -> Unit) {
        val form = _publishForm.value
        if (form.isPublishing) return

        val isWanted = form.marketPostMode == ProductPostMode.WANTED
        val rawTitle = form.title.trim()
        if (rawTitle.isEmpty()) {
            _publishForm.update {
                it.copy(errorMessage = if (isWanted) "Escreva o que está à procura." else "Escreva o título do produto.")
            }
            return
        }
        if (InputSanitizer.containsDangerousMarkup(rawTitle)) {
            _publishForm.update { it.copy(errorMessage = "O título contém caracteres ou código não permitido.") }
            return
        }
        val title = InputSanitizer.sanitizeText(rawTitle, InputSanitizer.MAX_PRODUCT_TITLE)

        val rawDescription = form.description.trim()
        if (rawDescription.isEmpty()) {
            _publishForm.update { it.copy(errorMessage = "Escreva a descrição detalhada.") }
            return
        }
        if (InputSanitizer.containsDangerousMarkup(rawDescription)) {
            _publishForm.update { it.copy(errorMessage = "A descrição contém caracteres ou código não permitido.") }
            return
        }
        val description = InputSanitizer.sanitizeText(rawDescription, InputSanitizer.MAX_PRODUCT_DESCRIPTION)

        val price = form.priceInput.toLongOrNull() ?: 0L
        if (!isWanted && price <= 0L) {
            _publishForm.update {
                it.copy(errorMessage = "Informe o preço em Kwanzas (Kz).")
            }
            return
        }

        if (!isWanted && form.selectedUris.isEmpty()) {
            val msg = if (form.mediaType == ProductMediaType.PHOTOS) {
                "Adicione pelo menos 1 foto (máximo 4 fotos)."
            } else {
                "Selecione ou grave 1 vídeo (máx. 30 segundos) para publicar o produto."
            }
            _publishForm.update { it.copy(errorMessage = msg) }
            return
        }

        viewModelScope.launch {
            _publishForm.update { it.copy(isPublishing = true, errorMessage = null) }
            try {
                val existingProfile = repository.getSellerProfile()
                val sellerName = InputSanitizer.sanitizeText(
                    existingProfile?.name?.takeIf { it.isNotBlank() } ?: form.sellerName,
                    InputSanitizer.MAX_SELLER_NAME,
                )
                val sellerContact = InputSanitizer.sanitizePhone(
                    existingProfile?.contact?.takeIf { it.isNotBlank() } ?: form.sellerContact,
                )
                val originProvince = (existingProfile?.originProvince?.takeIf { it.isNotBlank() } ?: form.originProvince).trim()
                val originMun = (existingProfile?.originMunicipality?.takeIf { it.isNotBlank() } ?: form.originMunicipality).trim()
                val defaultTargetProv = (existingProfile?.targetProvince?.takeIf { it.isNotBlank() } ?: originProvince).trim()
                val defaultTargetMun = (existingProfile?.targetMunicipality?.takeIf { it.isNotBlank() } ?: originMun).trim()
                val effectiveTargetProvince = if (form.isFeatured && !form.useDefaultSponsorLocation) {
                    form.sponsorTargetProvince.trim().ifBlank { defaultTargetProv }
                } else {
                    defaultTargetProv
                }
                val effectiveTargetMun = if (form.isFeatured && !form.useDefaultSponsorLocation) {
                    form.sponsorTargetMunicipality.trim().ifBlank { defaultTargetMun }
                } else {
                    defaultTargetMun
                }

                val locationText = listOfNotNull(
                    originMun.takeIf { it.isNotBlank() },
                    originProvince.takeIf { it.isNotBlank() },
                ).joinToString(", ")

                val effectiveAvatarPath = existingProfile?.avatarPath?.takeIf { it.isNotBlank() }
                    ?: form.sellerAvatarPath

                val created = repository.publishProduct(
                    PublishProductRequest(
                        title = title,
                        description = description,
                        priceKwanza = price,
                        priceOnRequest = isWanted && price <= 0L,
                        isNegotiable = form.isNegotiable,
                        category = form.category,
                        location = locationText,
                        sellerName = sellerName,
                        sellerContact = sellerContact,
                        alternativeContact = InputSanitizer.sanitizePhone(form.alternativeContact),
                        sellerAvatarPath = effectiveAvatarPath,
                        sellerVerified = existingProfile?.isVerifiedSeller() == true,
                        originProvince = originProvince,
                        originMunicipality = originMun,
                        targetProvince = effectiveTargetProvince,
                        targetMunicipality = effectiveTargetMun,
                        isFeatured = form.isFeatured,
                        sponsorDays = if (form.isFeatured) form.sponsorDays else 0,
                        mediaType = form.mediaType,
                        mediaUris = form.selectedUris,
                        postMode = form.marketPostMode,
                    ),
                )
                refreshStorageBytes()
                _publishForm.update { current ->
                    PublishFormState(
                        hasMemoryProfile = current.hasMemoryProfile,
                        memoryProfileSummary = current.memoryProfileSummary,
                        useMemoryProfile = current.useMemoryProfile,
                        sellerName = sellerName,
                        sellerContact = sellerContact,
                        sellerAvatarPath = effectiveAvatarPath,
                        originProvince = originProvince,
                        originMunicipality = originMun,
                        targetProvince = defaultTargetProv,
                        targetMunicipality = defaultTargetMun,
                        sponsorTargetProvince = defaultTargetProv,
                        sponsorTargetMunicipality = defaultTargetMun,
                        useDefaultSponsorLocation = true,
                        sameTargetLocation = current.sameTargetLocation,
                        saveSellerProfileMemory = current.saveSellerProfileMemory,
                    )
                }
                onSuccess(created)
            } catch (e: Exception) {
                _publishForm.update {
                    it.copy(
                        isPublishing = false,
                        errorMessage = e.message ?: "Erro ao guardar o produto no telefone.",
                    )
                }
            }
        }
    }

    fun publishSocialPost(onSuccess: (SocialFeedPostEntity) -> Unit) {
        val form = _publishForm.value
        if (form.isPublishing) return
        val targetFeed = if (form.publishDestination == FeedType.MUNDO) FeedType.MUNDO else FeedType.COMUNIDADE
        val rawTitle = form.title.trim()
        val rawDesc = form.description.trim()

        if (rawTitle.isEmpty()) {
            _publishForm.update { it.copy(errorMessage = "Escreva um título para a publicação.") }
            return
        }
        if (rawDesc.isEmpty()) {
            _publishForm.update { it.copy(errorMessage = "Escreva a sua mensagem ou reflexão antes de publicar.") }
            return
        }
        if (InputSanitizer.containsDangerousMarkup(rawTitle) || InputSanitizer.containsDangerousMarkup(rawDesc)) {
            _publishForm.update { it.copy(errorMessage = "O texto contém caracteres ou código não permitido.") }
            return
        }

        viewModelScope.launch {
            _publishForm.update { it.copy(isPublishing = true, errorMessage = null) }
            runCatching {
                val savedPhotos = if (form.selectedUris.isNotEmpty()) {
                    mediaStorage.savePhotos(
                        productId = "soc_${System.currentTimeMillis()}",
                        uris = form.selectedUris.take(4),
                    ).filenames
                } else {
                    emptyList()
                }
                socialChatRepository.publishSocialPost(
                    feedType = targetFeed,
                    emotionalCategory = form.socialCategory,
                    title = rawTitle,
                    description = rawDesc,
                    mediaFilenames = savedPhotos,
                )
            }.onSuccess { post ->
                refreshStorageBytes()
                _publishForm.update {
                    it.copy(
                        title = "",
                        description = "",
                        selectedUris = emptyList(),
                        isPublishing = false,
                        errorMessage = null,
                    )
                }
                onSuccess(post)
            }.onFailure { err ->
                _publishForm.update {
                    it.copy(
                        isPublishing = false,
                        errorMessage = err.message ?: "Não foi possível concluir a publicação.",
                    )
                }
            }
        }
    }

    fun recordSocialPostView(postId: String) {
        viewModelScope.launch {
            socialChatRepository.incrementPostViews(postId)
        }
    }

    fun deleteProduct(product: ProductEntity, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteProduct(product)
            refreshStorageBytes()
            onDeleted()
        }
    }

    private fun refreshStorageBytes() {
        viewModelScope.launch {
            storageBytes.value = repository.getTotalStorageBytes()
        }
    }

    // --- Seller Plan, BI Verification, Notifications & Admin ---

    fun submitBiVerification(
        biNumber: String,
        frontUri: Uri,
        backUri: Uri,
        selfieUri: Uri,
        onResult: (Result<Unit>) -> Unit,
    ) {
        viewModelScope.launch {
            val res = runCatching {
                repository.submitBiVerification(biNumber, frontUri, backUri, selfieUri)
                refreshStorageBytes()
            }
            onResult(res)
        }
    }

    fun submitPaymentReceipt(
        planType: String,
        receiptUri: Uri,
        onResult: (Result<PaymentReceiptEntity>) -> Unit,
    ) {
        viewModelScope.launch {
            val res = runCatching {
                val created = repository.submitPaymentReceipt(planType, receiptUri)
                refreshStorageBytes()
                created
            }
            onResult(res)
        }
    }

    fun submitWalletTopUp(
        receiptUri: Uri,
        onResult: (Result<PaymentReceiptEntity>) -> Unit,
    ) {
        viewModelScope.launch {
            val res = runCatching {
                val created = repository.submitPaymentReceipt(
                    planType = SellerPlanType.WALLET_TOPUP,
                    receiptUri = receiptUri,
                )
                refreshStorageBytes()
                created
            }
            onResult(res)
        }
    }

    fun findRecipientByAccount(accountQuery: String, onResult: (Result<SellerProfileEntity?>) -> Unit) {
        viewModelScope.launch {
            val res = repository.findRecipientByAccount(accountQuery)
            onResult(res)
        }
    }

    fun transferDtToAccount(
        recipientAccount: String,
        amountDt: Long,
        note: String = "",
        onResult: (Result<DtTransferCloudResult>) -> Unit,
    ) {
        viewModelScope.launch {
            val res = runCatching {
                repository.transferDtToAccount(recipientAccount, amountDt, note)
            }
            onResult(res)
        }
    }

    fun purchasePlanWithWallet(planType: String, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val res = runCatching {
                repository.purchasePlanWithWallet(planType)
                Unit
            }
            onResult(res)
        }
    }

    fun sponsorProductWithWallet(
        productId: String,
        durationHours: Int = 24,
        onResult: (Result<Unit>) -> Unit,
    ) {
        viewModelScope.launch {
            val res = runCatching {
                repository.sponsorProductWithWallet(productId, durationHours)
                Unit
            }
            onResult(res)
        }
    }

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
                refreshStorageBytes()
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

    fun approvePaymentReceipt(receipt: PaymentReceiptEntity, confirmedAmountDtOverride: Long? = null) {
        viewModelScope.launch {
            repository.approvePaymentReceipt(receipt, confirmedAmountDtOverride)
        }
    }

    fun rejectPaymentReceipt(receipt: PaymentReceiptEntity, reason: String) {
        viewModelScope.launch {
            repository.rejectPaymentReceipt(receipt, reason)
        }
    }

    fun approveBiVerification() {
        viewModelScope.launch {
            repository.approveBiVerification()
            refreshStorageBytes()
        }
    }

    fun rejectBiVerification(reason: String) {
        viewModelScope.launch {
            repository.rejectBiVerification(reason)
            refreshStorageBytes()
        }
    }

    fun updateAdminPaymentInfo(iban: String, expressPhone: String, beneficiary: String, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            repository.updateAdminPaymentInfo(iban, expressPhone, beneficiary)
            onSaved()
        }
    }

    // --- Comunidade, Mundo, Strictly Text-Only Conversas & Seed Agents ---

    fun observeSocialComments(postId: String): Flow<List<SocialFeedCommentEntity>> =
        socialChatRepository.observeCommentsForPost(postId)

    fun observeChatMessages(conversationId: String): Flow<List<ChatMessageEntity>> =
        socialChatRepository.observeMessages(conversationId)

    fun refreshFeeds() {
        if (_isRefreshingFeeds.value) return
        viewModelScope.launch {
            _isRefreshingFeeds.value = true
            try {
                socialChatRepository.ensureSeedDataInitialized()
                if (repository.isCloudConfigured) {
                    socialChatRepository.syncFeedsFromCloud()
                }
                socialChatRepository.notifyForNewConnectedPublications()
            } finally {
                _isRefreshingFeeds.value = false
            }
        }
    }

    fun toggleSocialPostLike(post: SocialFeedPostEntity) {
        viewModelScope.launch {
            socialChatRepository.toggleLikePost(post)
        }
    }

    fun toggleSocialPostDislike(post: SocialFeedPostEntity) {
        viewModelScope.launch {
            socialChatRepository.toggleDislikePost(post)
        }
    }

    fun addSocialComment(
        post: SocialFeedPostEntity,
        authorName: String,
        authorLocation: String,
        text: String,
        onResult: (Result<Unit>) -> Unit = {},
    ) {
        viewModelScope.launch {
            val res = runCatching {
                socialChatRepository.addSocialComment(post, authorName, authorLocation, text)
            }
            onResult(res)
        }
    }

    fun openMarketTextChat(
        product: ProductEntity,
        onOpened: (ChatConversationEntity) -> Unit,
    ) {
        viewModelScope.launch {
            val conv = socialChatRepository.openOrCreateTextConversation(
                contextType = ChatContextType.MARKET,
                contextTitle = product.title,
                peerId = product.sellerContact.ifBlank { product.sellerName },
                peerName = product.sellerName.ifBlank { "Anunciante" },
                peerPhone = product.sellerContact,
                initialSystemHint = if (product.isWantedRequest()) {
                    "Procura: ${product.title}"
                } else {
                    "Negociação: ${product.title}"
                },
            )
            onOpened(conv)
        }
    }

    fun openCommunityTextChat(
        post: SocialFeedPostEntity,
        onOpened: (ChatConversationEntity) -> Unit,
    ) {
        viewModelScope.launch {
            val conv = socialChatRepository.openOrCreateTextConversation(
                contextType = ChatContextType.COMMUNITY,
                contextTitle = post.title.ifBlank { post.feedType },
                peerId = post.authorId.ifBlank { post.authorName },
                peerName = post.authorName,
                initialSystemHint = "Tema: ${post.title}",
            )
            onOpened(conv)
        }
    }

    fun markConversationRead(conversationId: String) {
        viewModelScope.launch {
            socialChatRepository.markConversationRead(conversationId)
        }
    }

    fun toggleChatFavorite(conv: ChatConversationEntity) {
        viewModelScope.launch {
            socialChatRepository.toggleConversationFavorite(conv)
        }
    }

    fun sendChatTextMessage(
        conversation: ChatConversationEntity,
        rawText: String,
        replyTo: ChatMessageEntity? = null,
        onResult: (Result<Unit>) -> Unit = {},
    ) {
        viewModelScope.launch {
            val res = runCatching {
                val profile = repository.getSellerProfile()
                val senderId = currentActorId()
                val senderName = profile?.name?.ifBlank { "Eu" } ?: "Eu"
                socialChatRepository.sendTextMessage(
                    conversation = conversation,
                    rawText = rawText,
                    senderId = senderId,
                    senderName = senderName,
                    replyTo = replyTo,
                )
                Unit
            }
            onResult(res)
        }
    }

    fun editChatTextMessage(
        message: ChatMessageEntity,
        newText: String,
        onResult: (Result<Unit>) -> Unit = {},
    ) {
        viewModelScope.launch {
            val res = runCatching {
                socialChatRepository.editTextMessage(message, newText)
            }
            onResult(res)
        }
    }

    fun deleteChatTextMessage(message: ChatMessageEntity) {
        viewModelScope.launch {
            socialChatRepository.deleteTextMessage(message)
        }
    }

    fun deleteChatConversation(conversationId: String) {
        viewModelScope.launch {
            socialChatRepository.deleteConversation(conversationId)
        }
    }

    fun updateSeedAgentConfig(agent: SeedAgentConfigEntity) {
        viewModelScope.launch {
            socialChatRepository.updateSeedAgentConfig(agent)
        }
    }

    fun triggerSeedAgentPost(
        agentId: String,
        topic: String,
        category: String,
        onResult: (Result<GeneratedAgentPost>) -> Unit = {},
    ) {
        viewModelScope.launch {
            val res = runCatching {
                socialChatRepository.triggerSeedAgentPost(agentId, topic, category)
            }
            onResult(res)
        }
    }

    // --- TEMA, BEM-ESTAR, PESQUISAS CONTEXTUAIS, KONEXÕES, GUARDADOS & SUGESTÕES/DENÚNCIAS ---

    fun setThemeMode(mode: String) {
        _themeModeState.value = mode
        guestPrefs.edit().putString("theme_mode", mode).apply()
    }

    fun updateWellbeingSettings(dailyLimitMinutes: Int, pauseIntervalMinutes: Int) {
        val safeLimit = dailyLimitMinutes.coerceIn(15, 240)
        val safePause = pauseIntervalMinutes.coerceIn(5, 90)
        _wellbeingDailyLimit.value = safeLimit
        _wellbeingPauseMinutes.value = safePause
        guestPrefs.edit()
            .putInt("wellbeing_daily_limit", safeLimit)
            .putInt("wellbeing_pause_minutes", safePause)
            .apply()
        viewModelScope.launch {
            _reactionFeedback.emit("Definições de bem-estar guardadas ($safeLimit min/dia).")
        }
    }

    fun onSocialSearchChanged(query: String) {
        _socialSearchQuery.value = query
    }

    fun onChatSearchChanged(query: String) {
        _chatSearchQuery.value = query
    }

    fun connectWithPeer(
        peerName: String,
        peerPhone: String = "",
        peerLocation: String = "Angola",
        peerBadge: String = "",
        isAgentFollow: Boolean = false,
        onResult: (Boolean) -> Unit = {},
    ) {
        viewModelScope.launch {
            runCatching {
                socialChatRepository.requestOrAcceptConnection(
                    peerName = peerName,
                    peerPhone = peerPhone,
                    peerLocation = peerLocation,
                    peerBadge = peerBadge,
                    status = ConnectionStatus.ACCEPTED,
                    isAgentFollow = isAgentFollow,
                )
            }.onSuccess {
                val msg = if (isAgentFollow) {
                    "A seguir ${it.peerName}! Vai receber notificações das próximas publicações."
                } else {
                    "Conectado com ${it.peerName} em Konexões!"
                }
                _reactionFeedback.emit(msg)
                onResult(true)
            }.onFailure { err ->
                _reactionFeedback.emit(err.message ?: "Não foi possível concluir a conexão.")
                onResult(false)
            }
        }
    }

    fun unfollowAgent(agentName: String) {
        viewModelScope.launch {
            socialChatRepository.unfollowAgentByName(agentName)
            _reactionFeedback.emit("Deixou de seguir $agentName.")
        }
    }

    fun updateConnectionStatus(conn: UserConnectionEntity, newStatus: String) {
        viewModelScope.launch {
            socialChatRepository.updateConnectionStatus(conn, newStatus)
        }
    }

    fun removeConnection(id: String) {
        viewModelScope.launch {
            socialChatRepository.removeConnection(id)
        }
    }

    fun openDirectTextChatWithConnection(
        conn: UserConnectionEntity,
        onOpened: (ChatConversationEntity) -> Unit,
    ) {
        viewModelScope.launch {
            val conv = socialChatRepository.openOrCreateTextConversation(
                contextType = ChatContextType.DIRECT,
                contextTitle = "Konexão Direta",
                peerId = conn.id,
                peerName = conn.peerName,
                peerPhone = conn.peerPhone,
                initialSystemHint = "Conversa direta • ${conn.peerLocation}",
            )
            onOpened(conv)
        }
    }

    fun toggleSaveItem(
        targetId: String,
        targetType: String,
        title: String,
        subtitle: String = "",
        authorName: String = "",
    ) {
        viewModelScope.launch {
            val saved = socialChatRepository.toggleSaveItem(
                targetId = targetId,
                targetType = targetType,
                title = title,
                subtitle = subtitle,
                authorName = authorName,
            )
            _reactionFeedback.emit(if (saved) "Guardado nos favoritos!" else "Removido dos guardados.")
        }
    }

    fun submitSuggestionOrReport(
        kind: String,
        reason: String,
        details: String = "",
        targetId: String = "",
        targetAuthor: String = "",
        onResult: (Result<FeedbackReportEntity>) -> Unit = {},
    ) {
        viewModelScope.launch {
            val res = runCatching {
                socialChatRepository.submitSuggestionOrReport(
                    kind = kind,
                    reason = reason,
                    details = details,
                    targetId = targetId,
                    targetAuthor = targetAuthor,
                )
            }
            onResult(res)
        }
    }

    fun resolveFeedbackReport(id: String) {
        viewModelScope.launch {
            socialChatRepository.resolveFeedbackReport(id)
        }
    }
}

private data class VitrineFilterInput(
    val products: List<ProductEntity>,
    val query: String,
    val category: String,
    val province: String,
    val municipality: String,
    val postMode: String,
)

object SocialRankingHelper {
    private const val CONNECTION_ORGANIC_BOOST_MS = 3_600_000L // +1h de afinidade orgânica sem afetar patrocínios/planos

    /**
     * Ranks Comunidade posts by municipality proximity first, then verified/editorial prominence, then engagement, connection affinity & recency.
     */
    fun rankCommunityPosts(
        posts: List<SocialFeedPostEntity>,
        viewerMunicipality: String,
        viewerProvince: String,
        connectedNames: Set<String> = emptySet(),
    ): List<SocialFeedPostEntity> {
        val cleanMun = viewerMunicipality.trim()
        val cleanProv = viewerProvince.trim()

        fun sponsorTier(post: SocialFeedPostEntity): Int =
            if (post.isFeatured && (post.sponsoredUntil == 0L || post.sponsoredUntil > System.currentTimeMillis())) 0 else 1

        fun geoTier(post: SocialFeedPostEntity): Int {
            val sameMun = cleanMun.isNotBlank() && !cleanMun.equals("Todas", ignoreCase = true) &&
                !cleanMun.equals("Todos", ignoreCase = true) &&
                post.authorLocation.contains(cleanMun, ignoreCase = true)
            val sameProv = cleanProv.isNotBlank() && !cleanProv.equals("Todas", ignoreCase = true) &&
                post.authorLocation.contains(cleanProv, ignoreCase = true)
            return when {
                sameMun -> 0
                sameProv -> 1
                else -> 2
            }
        }

        fun trustWeight(post: SocialFeedPostEntity): Int = when {
            post.authorBadge.contains("Empresa", ignoreCase = true) -> 3
            post.authorBadge.contains("Verificad", ignoreCase = true) -> 2
            post.isSeed -> 1
            else -> 0
        }

        return posts.sortedWith(
            compareBy<SocialFeedPostEntity> { sponsorTier(it) }
                .thenBy { geoTier(it) }
                .thenByDescending { trustWeight(it) }
                .thenByDescending { post ->
                    val connBonus = if (post.authorName.trim().lowercase() in connectedNames) CONNECTION_ORGANIC_BOOST_MS else 0L
                    post.createdAt + connBonus + ((post.likesCount * 2L + post.commentsCount * 3L) * 600_000L)
                },
        )
    }

    /**
     * Ranks Mundo posts globally by recency boosted smoothly by likes/comments, connection affinity, and verified authorship.
     */
    fun rankMundoPosts(
        posts: List<SocialFeedPostEntity>,
        connectedNames: Set<String> = emptySet(),
    ): List<SocialFeedPostEntity> =
        posts.sortedWith(
            compareBy<SocialFeedPostEntity> { if (it.isFeatured && (it.sponsoredUntil == 0L || it.sponsoredUntil > System.currentTimeMillis())) 0 else 1 }
                .thenByDescending {
                    val trustBonus = if (it.authorBadge.contains("Verificad", ignoreCase = true) || it.isSeed) 1_800_000L else 0L
                    val connBonus = if (it.authorName.trim().lowercase() in connectedNames) CONNECTION_ORGANIC_BOOST_MS else 0L
                    val engagementBoost = (it.likesCount * 2L + it.commentsCount * 3L) * 600_000L
                    it.createdAt + trustBonus + connBonus + engagementBoost
                },
        )
}

object VitrineRankingHelper {
    private const val CONNECTION_ORGANIC_BOOST_MS = 7_200_000L // +2h dentro do mesmo escalão (nunca supera Patrocinados)

    /**
     * Ranks vitrine products by active sponsorship + geographic proximity:
     * 0 = Sponsored active in the same municipality & province
     * 1 = Sponsored active in the same province (other municipalities or delivers there)
     * 2 = Sponsored active from other provinces (national sponsored boost)
     * 3 = Regular plan product in the same municipality & province
     * 4 = Regular plan product in the same province
     * 5 = Regular plan product from other provinces
     * Within the same tier: Verified sellers first, then newest posts (with smooth connection affinity).
     */
    fun rankProducts(
        products: List<ProductEntity>,
        viewerProvince: String,
        viewerMunicipality: String,
        now: Long = System.currentTimeMillis(),
        connectedNames: Set<String> = emptySet(),
    ): List<ProductEntity> {
        val cleanProv = viewerProvince.trim()
        val cleanMun = viewerMunicipality.trim()

        fun tierOf(product: ProductEntity): Int {
            val sponsored = product.isSponsorActive(now)
            val sameProv = cleanProv.isNotBlank() && (
                product.originProvince.equals(cleanProv, ignoreCase = true) ||
                    product.targetProvince.equals(cleanProv, ignoreCase = true)
                )
            val sameMun = sameProv && cleanMun.isNotBlank() && (
                product.originMunicipality.equals(cleanMun, ignoreCase = true) ||
                    product.targetMunicipality.equals(cleanMun, ignoreCase = true)
                )
            return when {
                sponsored && sameMun -> 0
                sponsored && sameProv -> 1
                sponsored -> 2
                sameMun -> 3
                sameProv -> 4
                else -> 5
            }
        }

        return products.sortedWith(
            compareBy<ProductEntity> { tierOf(it) }
                .thenByDescending { if (it.sellerVerified) 1 else 0 }
                .thenByDescending { prod ->
                    val connBonus = if (prod.sellerName.trim().lowercase() in connectedNames) CONNECTION_ORGANIC_BOOST_MS else 0L
                    prod.createdAt + connBonus
                },
        )
    }
}
