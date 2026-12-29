package com.example.ui

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AngolaGeography
import com.example.data.AppContainer
import com.example.i18n.AppI18n
import com.example.data.ConnectionStatus
import com.example.data.EmotionalCategory
import com.example.data.LocalMediaStorage
import com.example.data.ProductCategories
import com.example.data.ProductCommentEntity
import com.example.data.ProductEntity
import com.example.data.ProductMediaType
import com.example.data.ProductPostMode
import com.example.data.PublishProductRequest
import com.example.data.RealtimeTable
import com.example.data.SearchDemandEntity
import com.example.data.SecurePrefsManager
import com.example.util.InputSanitizer
import com.example.util.PublishAttachmentCodec
import com.example.util.PublishFileAttachment
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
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
    val originMunicipality: String = "Ingombota",
    val targetProvince: String = "Luanda",
    val targetMunicipality: String = "Ingombota",
    val sameTargetLocation: Boolean = true,
    val isFeatured: Boolean = false,
    val sponsorDays: Int = 1,
    val useDefaultSponsorLocation: Boolean = true,
    val sponsorTargetProvince: String = "Luanda",
    val sponsorTargetMunicipality: String = "Ingombota",
    val saveSellerProfileMemory: Boolean = true,
    val useMemoryProfile: Boolean = true,
    val hasMemoryProfile: Boolean = false,
    val memoryProfileSummary: String = "",
    val publishDestination: String = "MERCADO",
    val marketPostMode: String = ProductPostMode.SELL,
    val socialCategory: String = EmotionalCategory.DEBATE,
    val mediaType: ProductMediaType = ProductMediaType.PHOTOS,
    val selectedUris: List<Uri> = emptyList(),
    val filebinAttachments: List<PublishFileAttachment> = emptyList(),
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

class MercadoViewModel(application: Application) : AndroidViewModel(application) {

    private val container = AppContainer.getInstance(application)
    val repository = container.productRepository
    private val socialChatRepository = container.socialChatRepository
    private val mediaStorage = container.mediaStorage
    private val securePrefs = container.securePrefs

    private val _searchDraft = MutableStateFlow("")
    val searchDraft: StateFlow<String> = _searchDraft.asStateFlow()
    private val submittedSearchQuery = MutableStateFlow("")
    private val selectedCategory = MutableStateFlow("Todos")
    val selectedProvinceState: StateFlow<String> = container.selectedProvince.asStateFlow()
    val selectedMunicipalityState: StateFlow<String> = container.selectedMunicipality.asStateFlow()
    private val selectedPostMode = MutableStateFlow("ALL")
    private val isRefreshing = MutableStateFlow(false)
    private val isInitialVitrineLoading = MutableStateFlow(true)
    private val isInitialVitrineCloudSyncing = MutableStateFlow(true)
    val isInitialVitrineCloudSyncingState: StateFlow<Boolean> = isInitialVitrineCloudSyncing.asStateFlow()

    private val _recentSearches = MutableStateFlow(
        runCatching {
            ProductEntity.decodeStringListJson(securePrefs.getString(SecurePrefsManager.KEY_RECENT_SEARCHES_JSON, "[]"))
        }.getOrDefault(emptyList()),
    )
    val recentSearchesState: StateFlow<List<String>> = _recentSearches.asStateFlow()

    private val _publishForm = MutableStateFlow(PublishFormState())
    val publishForm: StateFlow<PublishFormState> = _publishForm.asStateFlow()

    val todayPublishCountState: StateFlow<Int> = repository.observeTodayPublishCount().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0,
    )

    val topSearchDemandsState: StateFlow<List<SearchDemandEntity>> = repository.topSearchDemands.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    fun observeTopDemandsByProvince(province: String): Flow<List<SearchDemandEntity>> =
        repository.observeTopDemandsByProvince(province)

    private val guestProvinceFlow = combine(
        container.guestProvince,
        container.guestMunicipality,
    ) { prov, mun -> prov to mun }

    val vitrineState: StateFlow<VitrineUiState> = combine(
        combine(
            repository.allProducts,
            submittedSearchQuery,
            selectedCategory,
            container.selectedProvince,
            container.selectedMunicipality,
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
        container.storageBytes,
        combine(isRefreshing, isInitialVitrineLoading) { refreshing, initialLoading ->
            refreshing to initialLoading
        },
        combine(repository.sellerProfile, socialChatRepository.connections) { profile, conns ->
            profile to conns
        },
        guestProvinceFlow,
    ) { filterData, bytes, loadingPair, profileAndConns, guestLoc ->
        val (refreshing, initialLoading) = loadingPair
        val (profile, conns) = profileAndConns
        val (guestProv, guestMun) = guestLoc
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
            val originFullLoc = listOf(item.originMunicipality, item.originProvince)
                .filter { it.isNotBlank() }
                .joinToString(", ")
                .ifBlank { item.location }
            val targetFullLoc = listOf(item.targetMunicipality, item.targetProvince)
                .filter { it.isNotBlank() }
                .joinToString(", ")
                .ifBlank { item.location }
            val matchesProvince = province == "Todas" ||
                AngolaGeography.matchesProvince(originFullLoc, province) ||
                AngolaGeography.matchesProvince(targetFullLoc, province)
            val munContextProvince = if (province == "Todas") "" else province
            val matchesMunicipality = municipality == "Todos" ||
                AngolaGeography.matchesMunicipality(originFullLoc, municipality, munContextProvince) ||
                AngolaGeography.matchesMunicipality(targetFullLoc, municipality, munContextProvince)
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
            profile?.originProvince?.takeIf { it.isNotBlank() } ?: guestProv
        }
        val viewerMunicipality = when {
            municipality != "Todos" -> municipality
            province != "Todas" && profile?.originProvince.equals(province, ignoreCase = true) ->
                profile?.originMunicipality.orEmpty()
            province == "Todas" -> profile?.originMunicipality?.takeIf { it.isNotBlank() } ?: guestMun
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
    }.catch { err ->
        Log.w("MercadoVM", "Erro no vitrineState flow: ${err.message}")
        emit(VitrineUiState(isInitialLoading = false))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = VitrineUiState(),
    )

    init {
        observeSellerProfile()
        viewModelScope.launch {
            try {
                if (runCatching { repository.getAllProductsSnapshot() }.getOrDefault(emptyList()).isNotEmpty()) {
                    isInitialVitrineLoading.value = false
                }
                if (repository.isCloudConfigured) {
                    try {
                        repository.syncVitrineFromCloud(container.currentActorIds())
                        socialChatRepository.notifyForNewConnectedPublications()
                    } catch (err: Throwable) {
                        Log.w("MercadoVM", "Falha ao sincronizar vitrine da nuvem (modo offline): ${err.message}")
                    } finally {
                        isInitialVitrineLoading.value = false
                        isInitialVitrineCloudSyncing.value = false
                    }
                    container.refreshStorageBytes()
                } else {
                    isInitialVitrineLoading.value = false
                    isInitialVitrineCloudSyncing.value = false
                }
            } catch (t: Throwable) {
                Log.w("MercadoVM", "Erro na inicialização da vitrine: ${t.message}")
                isInitialVitrineLoading.value = false
                isInitialVitrineCloudSyncing.value = false
            }
        }
        viewModelScope.launch {
            try {
                var lastProductSyncAt = 0L
                var lastNotifSyncAt = 0L
                container.realtimeManager.events.collect { event ->
                    if (!repository.isCloudConfigured) return@collect
                    val now = System.currentTimeMillis()
                    when (event.table) {
                        RealtimeTable.PRODUCTS -> {
                            val recordId = event.recordId
                            val isDelete = event.eventType.equals("DELETE", ignoreCase = true)
                            if (recordId.isNotBlank() && !isDelete) {
                                runCatching {
                                    repository.syncSingleProductFromCloud(recordId, container.currentActorIds())
                                    socialChatRepository.notifyForNewConnectedPublications()
                                }
                            } else if (now - lastProductSyncAt >= 5_000L) {
                                lastProductSyncAt = now
                                runCatching {
                                    repository.syncVitrineFromCloud(container.currentActorIds(), fullSync = false)
                                    socialChatRepository.notifyForNewConnectedPublications()
                                }
                            }
                        }
                        RealtimeTable.PRODUCT_COMMENTS -> {
                            if (event.productId.isNotBlank()) {
                                runCatching { repository.syncCommentsFromCloud(event.productId, container.currentActorIds()) }
                            }
                        }
                        RealtimeTable.APP_NOTIFICATIONS -> {
                            if (now - lastNotifSyncAt >= 800L) {
                                lastNotifSyncAt = now
                                runCatching { repository.syncSellerReceiptsAndWalletFromCloud() }
                            }
                        }
                        else -> Unit
                    }
                }
            } catch (t: Throwable) {
                Log.w("MercadoVM", "Erro no listener Realtime da vitrine: ${t.message}")
            }
        }
        viewModelScope.launch {
            while (isActive) {
                val delayMs = if (container.realtimeManager.isConnected.value) 120_000L else 45_000L
                delay(delayMs)
                if (repository.isCloudConfigured) {
                    runCatching {
                        repository.syncVitrineFromCloud(container.currentActorIds(), fullSync = false)
                        socialChatRepository.notifyForNewConnectedPublications()
                    }
                }
            }
        }
    }

    private suspend fun resolveViewerProvince(overrideProvince: String? = null): String {
        val override = overrideProvince?.trim()?.takeIf { it.isNotBlank() }
        if (override != null) return override
        val selected = container.selectedProvince.value.takeIf { it != "Todas" && it.isNotBlank() }
        if (selected != null) return selected
        val profileProv = repository.getSellerProfile()?.originProvince?.takeIf { it.isNotBlank() }
        if (profileProv != null) return profileProv
        val guestProv = container.guestProvince.value.takeIf { it.isNotBlank() }
        return guestProv ?: "Luanda"
    }

    private suspend fun resolveViewerMunicipality(): String {
        val selectedMun = container.selectedMunicipality.value.takeIf { it != "Todos" && it.isNotBlank() }
        if (selectedMun != null) return selectedMun
        val profileMun = repository.getSellerProfile()?.originMunicipality?.takeIf { it.isNotBlank() }
        if (profileMun != null) return profileMun
        return container.guestMunicipality.value.takeIf { it.isNotBlank() }.orEmpty()
    }

    private fun observeSellerProfile() {
        viewModelScope.launch {
            repository.sellerProfile
                .catch { err ->
                    Log.w("MercadoVM", "Erro ao observar perfil no formulário: ${err.message}")
                    emit(null)
                }
                .collect { profile ->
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

    suspend fun ensureProductLoaded(productId: String): ProductEntity? =
        repository.ensureProductLoaded(productId)

    fun observeComments(productId: String): Flow<List<ProductCommentEntity>> =
        repository.observeComments(productId)

    fun syncCommentsForProduct(productId: String) {
        if (!repository.isCloudConfigured || productId.isBlank()) return
        viewModelScope.launch {
            repository.syncCommentsFromCloud(productId, container.currentActorIds())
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
                if (profile == null && authorName.isNotBlank() && !authorName.equals("Anónimo", ignoreCase = true)) {
                    val cleanGuestName = InputSanitizer.sanitizeText(authorName, InputSanitizer.MAX_AUTHOR_NAME)
                    val prov = InputSanitizer.sanitizeText(guestProvince ?: container.guestProvince.value, 50)
                    val mun = InputSanitizer.sanitizeText(guestMunicipality ?: container.guestMunicipality.value, 60)
                    container.saveGuestIdentity(cleanGuestName, prov, mun)
                }

                val targetProduct = repository.getAllProductsSnapshot().firstOrNull { it.id == productId }
                val isSeller = profile != null && targetProduct != null &&
                    (profile.name.equals(targetProduct.sellerName, ignoreCase = true) ||
                        (profile.contact.isNotBlank() && profile.contact == targetProduct.sellerContact))

                val actorId = container.currentActorId()
                repository.addComment(
                    productId = productId,
                    authorName = authorName,
                    authorLocation = authorLocation,
                    text = text,
                    parentCommentId = parentCommentId,
                    isSellerReply = isSeller,
                    authorActorId = actorId,
                    actorIds = container.currentActorIds(),
                )
                repository.recordProductView(productId, actorId, effectiveRegion)
            }
            onResult(res.map { })
        }
    }

    fun toggleLike(product: ProductEntity) {
        viewModelScope.launch {
            val actorId = container.currentActorId()
            val region = resolveViewerProvince()
            repository.recordProductView(product.id, actorId, region)
            repository.toggleLike(product, actorId).onFailure { err ->
                container.emitFeedback(
                    err.message?.let { AppI18n.translateDynamic(it) }
                        ?: AppI18n.get("Só pode reagir uma vez a este anúncio."),
                )
            }
        }
    }

    fun toggleFire(product: ProductEntity) {
        viewModelScope.launch {
            val actorId = container.currentActorId()
            val region = resolveViewerProvince()
            repository.recordProductView(product.id, actorId, region)
            repository.toggleFire(product, actorId).onFailure { err ->
                container.emitFeedback(
                    err.message?.let { AppI18n.translateDynamic(it) }
                        ?: AppI18n.get("Só pode reagir uma vez a este anúncio."),
                )
            }
        }
    }

    fun reactToProduct(product: ProductEntity, emoji: String) {
        viewModelScope.launch {
            val actorId = container.currentActorId()
            val region = resolveViewerProvince()
            repository.recordProductView(product.id, actorId, region)
            repository.reactWithEmoji(product, emoji, actorId)
        }
    }

    fun recordProductView(productId: String) {
        if (productId.isBlank()) return
        viewModelScope.launch {
            repository.recordProductView(
                productId = productId,
                actorId = container.currentActorId(),
                region = resolveViewerProvince(),
                municipality = resolveViewerMunicipality(),
            )
        }
    }

    fun renewProduct(product: ProductEntity, onRenewed: () -> Unit = {}) {
        viewModelScope.launch {
            repository.renewProduct(product.id)
            onRenewed()
        }
    }

    val countdownClockMs: StateFlow<Long> = container.countdownClockMs

    fun refreshVitrine(onCompleted: (Int) -> Unit = {}) {
        if (isRefreshing.value) return
        viewModelScope.launch {
            isRefreshing.value = true
            try {
                container.sweepExpiredPublications()
                if (repository.isCloudConfigured) {
                    repository.syncVitrineFromCloud(container.currentActorIds(), fullSync = true)
                }
                socialChatRepository.notifyForNewConnectedPublications()
                container.refreshStorageBytes()
                val snapshot = repository.getAllProductsSnapshot()
                delay(300)
                onCompleted(snapshot.size)
            } finally {
                isRefreshing.value = false
            }
        }
    }

    fun onSearchDraftChanged(query: String) {
        val clamped = InputSanitizer.clampInput(query, InputSanitizer.MAX_SEARCH_QUERY)
        _searchDraft.value = clamped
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

        if (raw.length >= 2) {
            val updatedRecent = (listOf(raw) + _recentSearches.value.filterNot { it.equals(raw, ignoreCase = true) })
                .take(6)
            _recentSearches.value = updatedRecent
            securePrefs.putString(
                SecurePrefsManager.KEY_RECENT_SEARCHES_JSON,
                ProductEntity.encodeStringListJson(updatedRecent),
            )
        }

        viewModelScope.launch {
            val allProducts = repository.getAllProductsSnapshot().filterNot { it.isExpired() }
            val allSocialPosts = (socialChatRepository.comunidadePosts.first() + socialChatRepository.mundoPosts.first())
                .filterNot { it.isExpired() }
            val needle = raw.lowercase()
            val cat = selectedCategory.value
            val prov = container.selectedProvince.value
            val mun = container.selectedMunicipality.value

            val productMatches = allProducts.count { item ->
                val matchesCategory = cat == "Todos" || item.category == cat
                val matchesProvince = prov == "Todas" ||
                    item.originProvince.equals(prov, ignoreCase = true) ||
                    item.targetProvince.equals(prov, ignoreCase = true)
                val matchesMunicipality = mun == "Todos" ||
                    item.originMunicipality.equals(mun, ignoreCase = true) ||
                    item.targetMunicipality.equals(mun, ignoreCase = true)
                val matchesQuery = item.title.lowercase().contains(needle) ||
                    item.description.lowercase().contains(needle) ||
                    item.location.lowercase().contains(needle) ||
                    item.sellerName.lowercase().contains(needle) ||
                    item.originMunicipality.lowercase().contains(needle) ||
                    item.originProvince.lowercase().contains(needle) ||
                    item.category.lowercase().contains(needle)
                matchesCategory && matchesProvince && matchesMunicipality && matchesQuery
            }

            val postMatches = allSocialPosts.count { post ->
                val matchesProvince = prov == "Todas" ||
                    post.authorLocation.contains(prov, ignoreCase = true)
                val matchesMunicipality = mun == "Todos" ||
                    post.authorLocation.contains(mun, ignoreCase = true)
                val matchesQuery = post.title.lowercase().contains(needle) ||
                    post.description.lowercase().contains(needle) ||
                    post.authorName.lowercase().contains(needle) ||
                    post.authorLocation.lowercase().contains(needle) ||
                    post.emotionalCategory.lowercase().contains(needle)
                matchesProvince && matchesMunicipality && matchesQuery
            }

            if (productMatches + postMatches == 0 && needle.length >= 3) {
                repository.recordMissedSearchDemand(raw, prov, mun)
            }
        }
    }

    fun clearSearch() {
        _searchDraft.value = ""
        submittedSearchQuery.value = ""
    }

    fun clearAllFiltersAndSearch() {
        _searchDraft.value = ""
        submittedSearchQuery.value = ""
        selectedCategory.value = "Todos"
        selectedPostMode.value = "ALL"
        container.selectedProvince.value = "Todas"
        container.selectedMunicipality.value = "Todos"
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
        container.selectedProvince.value = province
        container.selectedMunicipality.value = "Todos"
    }

    fun onMunicipalitySelected(municipality: String) {
        container.selectedMunicipality.value = municipality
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
            if (current.mediaType == newType) {
                current
            } else {
                val switchingVideo = current.mediaType == ProductMediaType.VIDEO || newType == ProductMediaType.VIDEO
                current.copy(
                    mediaType = newType,
                    selectedUris = if (switchingVideo) emptyList() else current.selectedUris,
                    errorMessage = null,
                )
            }
        }
    }

    fun onPhotosPicked(uris: List<Uri>): Int {
        if (uris.isEmpty()) return 0
        var droppedCount = 0
        _publishForm.update { current ->
            val maxPhotoSlots = (LocalMediaStorage.MAX_PUBLICATION_FILES - current.filebinAttachments.size).coerceAtLeast(0)
            val combined = (current.selectedUris + uris).distinct()
            val capped = combined.take(maxPhotoSlots)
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
            if (current.filebinAttachments.size >= LocalMediaStorage.MAX_PUBLICATION_FILES) {
                current.copy(errorMessage = AppI18n.get("Limite máximo de 4 ficheiros por publicação atingido."))
            } else {
                current.copy(
                    mediaType = ProductMediaType.VIDEO,
                    selectedUris = listOf(uri),
                    errorMessage = null,
                )
            }
        }
    }

    fun addCapturedPhoto(uri: Uri) {
        _publishForm.update { current ->
            val maxPhotoSlots = (LocalMediaStorage.MAX_PUBLICATION_FILES - current.filebinAttachments.size).coerceAtLeast(0)
            val updated = (current.selectedUris + uri).distinct().take(maxPhotoSlots)
            current.copy(
                mediaType = ProductMediaType.PHOTOS,
                selectedUris = updated,
                errorMessage = if (current.selectedUris.size + current.filebinAttachments.size >= LocalMediaStorage.MAX_PUBLICATION_FILES) {
                    AppI18n.get("Limite máximo de 4 ficheiros por publicação atingido.")
                } else {
                    null
                },
            )
        }
    }

    fun setCapturedVideo(uri: Uri) {
        _publishForm.update { current ->
            if (current.filebinAttachments.size >= LocalMediaStorage.MAX_PUBLICATION_FILES) {
                current.copy(errorMessage = AppI18n.get("Limite máximo de 4 ficheiros por publicação atingido."))
            } else {
                current.copy(
                    mediaType = ProductMediaType.VIDEO,
                    selectedUris = listOf(uri),
                    errorMessage = null,
                )
            }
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

    fun onAddPublishFilebinAttachment(item: PublishFileAttachment) {
        _publishForm.update { current ->
            val existingWithoutUrl = current.filebinAttachments.filterNot { it.url == item.url }
            val maxFilebinSlots = (LocalMediaStorage.MAX_PUBLICATION_FILES - current.selectedUris.size).coerceAtLeast(0)
            if (existingWithoutUrl.size >= maxFilebinSlots) {
                current.copy(errorMessage = AppI18n.get("Limite máximo de 4 ficheiros por publicação atingido."))
            } else {
                val updated = existingWithoutUrl + item
                current.copy(filebinAttachments = updated, errorMessage = null)
            }
        }
    }

    fun onRemovePublishFilebinAttachment(item: PublishFileAttachment) {
        _publishForm.update { current ->
            val updated = current.filebinAttachments.filterNot { it == item }
            current.copy(filebinAttachments = updated, errorMessage = null)
        }
    }

    fun setPublishProgress(isPublishing: Boolean, errorMessage: String?) {
        _publishForm.update {
            it.copy(isPublishing = isPublishing, errorMessage = errorMessage)
        }
    }

    fun resetAfterSocialPublish() {
        _publishForm.update {
            it.copy(
                title = "",
                description = "",
                selectedUris = emptyList(),
                filebinAttachments = emptyList(),
                isPublishing = false,
                errorMessage = null,
            )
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
                it.copy(
                    errorMessage = AppI18n.get(
                        if (isWanted) "Escreva o que está à procura." else "Escreva o título do produto.",
                    ),
                )
            }
            return
        }
        if (InputSanitizer.containsDangerousMarkup(rawTitle)) {
            _publishForm.update { it.copy(errorMessage = AppI18n.get("O título contém caracteres ou código não permitido.")) }
            return
        }
        val title = InputSanitizer.sanitizeText(rawTitle, InputSanitizer.MAX_PRODUCT_TITLE)

        val rawDescription = form.description.trim()
        if (rawDescription.isEmpty() && form.filebinAttachments.isEmpty()) {
            _publishForm.update {
                it.copy(errorMessage = AppI18n.get("Escreva a descrição detalhada ou anexe um ficheiro."))
            }
            return
        }
        if (InputSanitizer.containsDangerousMarkup(rawDescription)) {
            _publishForm.update {
                it.copy(errorMessage = AppI18n.get("A descrição contém caracteres ou código não permitido."))
            }
            return
        }
        val cleanUserDesc = if (rawDescription.isNotEmpty()) {
            InputSanitizer.sanitizeText(rawDescription, 900)
        } else {
            ""
        }
        val description = PublishAttachmentCodec.composeDescription(
            userText = cleanUserDesc,
            attachments = form.filebinAttachments,
        )

        val price = form.priceInput.toLongOrNull() ?: 0L
        if (!isWanted && price <= 0L) {
            _publishForm.update {
                it.copy(errorMessage = AppI18n.get("Informe o preço em Kwanzas (Kz)."))
            }
            return
        }

        val totalFilesCount = form.selectedUris.size + form.filebinAttachments.size
        if (!isWanted && totalFilesCount == 0) {
            val msg = AppI18n.get(
                when {
                    form.mediaType == ProductMediaType.PHOTOS -> "Adicione pelo menos 1 foto ou ficheiro (máximo 4)."
                    form.mediaType == ProductMediaType.VIDEO -> "Selecione ou grave 1 vídeo ou anexe um ficheiro."
                    else -> "Anexe pelo menos 1 ficheiro ou foto para publicar o produto."
                },
            )
            _publishForm.update { it.copy(errorMessage = msg) }
            return
        }
        if (totalFilesCount > LocalMediaStorage.MAX_PUBLICATION_FILES) {
            _publishForm.update {
                it.copy(errorMessage = AppI18n.get("Pode adicionar no máximo 4 ficheiros por publicação."))
            }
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
                container.refreshStorageBytes()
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
                        errorMessage = e.message?.let { msg -> AppI18n.translateDynamic(msg) }
                            ?: AppI18n.get("Erro ao guardar o produto no telefone."),
                    )
                }
            }
        }
    }

    fun editProduct(
        product: ProductEntity,
        newTitle: String,
        newCleanDescription: String,
        newPriceKwanza: Long,
        newPriceOnRequest: Boolean,
        newIsNegotiable: Boolean,
        onResult: (Result<Unit>) -> Unit = {},
    ) {
        viewModelScope.launch {
            val res = repository.editProduct(
                product = product,
                newTitle = newTitle,
                newCleanDescription = newCleanDescription,
                newPriceKwanza = newPriceKwanza,
                newPriceOnRequest = newPriceOnRequest,
                newIsNegotiable = newIsNegotiable,
            )
            onResult(res)
        }
    }

    fun deleteProduct(product: ProductEntity, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteProduct(product)
            container.refreshStorageBytes()
            onDeleted()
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
            val originFullLoc = listOf(product.originMunicipality, product.originProvince)
                .filter { it.isNotBlank() }
                .joinToString(", ")
                .ifBlank { product.location }
            val targetFullLoc = listOf(product.targetMunicipality, product.targetProvince)
                .filter { it.isNotBlank() }
                .joinToString(", ")
                .ifBlank { product.location }
            val sameProv = cleanProv.isNotBlank() && (
                AngolaGeography.matchesProvince(originFullLoc, cleanProv) ||
                    AngolaGeography.matchesProvince(targetFullLoc, cleanProv)
                )
            val sameMun = sameProv && cleanMun.isNotBlank() && (
                AngolaGeography.matchesMunicipality(originFullLoc, cleanMun, cleanProv) ||
                    AngolaGeography.matchesMunicipality(targetFullLoc, cleanMun, cleanProv)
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
