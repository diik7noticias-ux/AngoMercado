package com.example.ui

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccountType
import com.example.data.AiModelTestResult
import com.example.data.AppContainer
import com.example.i18n.AppI18n
import com.example.data.ChatAuthRequiredException
import com.example.data.ChatContextType
import com.example.data.ChatConversationEntity
import com.example.data.ChatIdentityHelper
import com.example.data.ChatMessageEntity
import com.example.data.ConnectedPublicationMatcher
import com.example.data.ConnectionStatus
import com.example.data.FeedType
import com.example.data.FeedbackReportEntity
import com.example.data.GeneratedAgentPost
import com.example.data.LocalMediaStorage
import com.example.data.ProductEntity
import com.example.data.RealtimeTable
import com.example.data.SavedPostEntity
import com.example.data.SeedAgentConfigEntity
import com.example.data.SocialFeedCommentEntity
import com.example.data.SocialFeedPostEntity
import com.example.data.UserConnectionEntity
import com.example.util.InputSanitizer
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class ComunidadeViewModel(application: Application) : AndroidViewModel(application) {

    private val container = AppContainer.getInstance(application)
    private val repository = container.productRepository
    private val socialChatRepository = container.socialChatRepository
    private val mediaStorage = container.mediaStorage

    private val isInitialFeedsLoading = MutableStateFlow(true)
    val isInitialFeedsLoadingState: StateFlow<Boolean> = isInitialFeedsLoading.asStateFlow()

    private val isInitialFeedsCloudSyncing = MutableStateFlow(true)
    val isInitialFeedsCloudSyncingState: StateFlow<Boolean> = isInitialFeedsCloudSyncing.asStateFlow()

    private val _isRefreshingFeeds = MutableStateFlow(false)
    val isRefreshingFeedsState: StateFlow<Boolean> = _isRefreshingFeeds.asStateFlow()

    private val _socialSearchQuery = MutableStateFlow("")
    val socialSearchQuery: StateFlow<String> = _socialSearchQuery.asStateFlow()

    private val _chatSearchQuery = MutableStateFlow("")
    val chatSearchQuery: StateFlow<String> = _chatSearchQuery.asStateFlow()

    private val _aiModelTestResults = MutableStateFlow<List<AiModelTestResult>>(emptyList())
    val aiModelTestResults: StateFlow<List<AiModelTestResult>> = _aiModelTestResults.asStateFlow()

    private val _isTestingAiModels = MutableStateFlow(false)
    val isTestingAiModels: StateFlow<Boolean> = _isTestingAiModels.asStateFlow()

    val communityMunicipalityState: StateFlow<String> = container.communityMunicipality.asStateFlow()
    val detectedDeviceProvinceState: StateFlow<String?> = container.detectedDeviceProvince.asStateFlow()

    val comunidadePostsState: StateFlow<List<SocialFeedPostEntity>> = socialChatRepository.comunidadePosts
        .catch { emit(emptyList()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    val mundoPostsState: StateFlow<List<SocialFeedPostEntity>> = socialChatRepository.mundoPosts
        .catch { emit(emptyList()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    val conversationsState: StateFlow<List<ChatConversationEntity>> = socialChatRepository.conversations
        .catch { emit(emptyList()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    val seedAgentsState: StateFlow<List<SeedAgentConfigEntity>> = socialChatRepository.seedAgents
        .catch { emit(emptyList()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    val connectionsState: StateFlow<List<UserConnectionEntity>> = socialChatRepository.connections
        .catch { emit(emptyList()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    val savedPostsState: StateFlow<List<SavedPostEntity>> = socialChatRepository.savedPosts
        .catch { emit(emptyList()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    val feedbackReportsState: StateFlow<List<FeedbackReportEntity>> = socialChatRepository.feedbackReports
        .catch { emit(emptyList()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    init {
        viewModelScope.launch {
            try {
                runCatching { socialChatRepository.ensureSeedDataInitialized() }
                    .onFailure { err ->
                        Log.w("ComunidadeVM", "Falha ao inicializar agentes locais: ${err.message}")
                    }
                isInitialFeedsLoading.value = false
                if (repository.isCloudConfigured) {
                    try {
                        socialChatRepository.syncFeedsFromCloud(limit = 40, includeRssFetch = false)
                        socialChatRepository.syncConversationsAndMessagesFromCloud(container.activeChatConversationId.value)
                    } catch (err: Throwable) {
                        Log.w("ComunidadeVM", "Falha ao sincronizar feeds da nuvem (modo offline): ${err.message}")
                    } finally {
                        isInitialFeedsLoading.value = false
                        isInitialFeedsCloudSyncing.value = false
                    }
                    // Busca RSS e slots diários em segundo plano após o arranque para não pesar a abertura inicial
                    viewModelScope.launch {
                        delay(8_000L)
                        runCatching {
                            socialChatRepository.syncFeedsFromCloud(limit = 40, includeRssFetch = true)
                        }
                    }
                } else {
                    isInitialFeedsCloudSyncing.value = false
                }
                runCatching { socialChatRepository.notifyForNewConnectedPublications() }
            } catch (t: Throwable) {
                Log.w("ComunidadeVM", "Erro na inicialização da comunidade: ${t.message}")
                isInitialFeedsLoading.value = false
                isInitialFeedsCloudSyncing.value = false
            }
        }
        viewModelScope.launch {
            try {
                var lastFeedSyncAt = 0L
                var lastConnSyncAt = 0L
                var lastChatSyncAt = 0L
                container.realtimeManager.events.collect { event ->
                    if (!repository.isCloudConfigured) return@collect
                    val now = System.currentTimeMillis()
                    when (event.table) {
                        RealtimeTable.FEED_POSTS -> {
                            val recordId = event.recordId
                            val isDelete = event.eventType.equals("DELETE", ignoreCase = true)
                            if (recordId.isNotBlank() && !isDelete) {
                                runCatching {
                                    socialChatRepository.syncSingleSocialPostFromCloud(recordId)
                                    socialChatRepository.notifyForNewConnectedPublications()
                                }
                            } else if (now - lastFeedSyncAt >= 5_000L) {
                                lastFeedSyncAt = now
                                runCatching {
                                    socialChatRepository.syncFeedsFromCloud(limit = 40, includeRssFetch = false)
                                }
                            }
                        }
                        RealtimeTable.FEED_COMMENTS -> {
                            if (event.postId.isNotBlank()) {
                                runCatching { socialChatRepository.syncSocialCommentsFromCloud(event.postId) }
                            }
                        }
                        RealtimeTable.USER_CONNECTIONS -> {
                            if (now - lastConnSyncAt >= 1_000L) {
                                lastConnSyncAt = now
                                runCatching {
                                    socialChatRepository.syncConnectionsFromCloud()
                                    socialChatRepository.notifyForNewConnectedPublications()
                                }
                            }
                        }
                        RealtimeTable.CONVERSATIONS, RealtimeTable.MESSAGES -> {
                            if (now - lastChatSyncAt >= 800L) {
                                lastChatSyncAt = now
                                runCatching {
                                    socialChatRepository.syncConversationsAndMessagesFromCloud(
                                        container.activeChatConversationId.value,
                                    )
                                }
                            }
                        }
                        else -> Unit
                    }
                }
            } catch (t: Throwable) {
                Log.w("ComunidadeVM", "Erro no listener Realtime social: ${t.message}")
            }
        }
        viewModelScope.launch {
            var tick = 0
            while (isActive) {
                val activeConvId = container.activeChatConversationId.value
                val realtimeConnected = container.realtimeManager.isConnected.value
                val delayMs = when {
                    !activeConvId.isNullOrBlank() && realtimeConnected -> 10_000L
                    !activeConvId.isNullOrBlank() -> 5_000L
                    realtimeConnected -> 120_000L
                    else -> 45_000L
                }
                delay(delayMs)
                if (repository.isCloudConfigured) {
                    val syncFeedsNow = activeConvId.isNullOrBlank() || (tick % 3 == 0)
                    runCatching {
                        if (syncFeedsNow) {
                            socialChatRepository.syncFeedsFromCloud(limit = 40, includeRssFetch = false)
                        }
                        socialChatRepository.syncConversationsAndMessagesFromCloud(
                            container.activeChatConversationId.value,
                        )
                    }
                    tick++
                }
            }
        }
    }

    fun observeSocialPost(postId: String): Flow<SocialFeedPostEntity?> =
        socialChatRepository.observePostById(postId)

    suspend fun ensureSocialPostLoaded(postId: String): SocialFeedPostEntity? =
        socialChatRepository.ensureSocialPostLoaded(postId)

    fun syncSocialCommentsForPost(postId: String) {
        if (!repository.isCloudConfigured || postId.isBlank()) return
        viewModelScope.launch {
            runCatching { socialChatRepository.syncSocialCommentsFromCloud(postId) }
        }
    }

    fun setActiveChatConversationId(conversationId: String?) {
        container.activeChatConversationId.value = conversationId
        if (!conversationId.isNullOrBlank()) {
            viewModelScope.launch {
                runCatching { socialChatRepository.enrichConversationPeer(conversationId) }
                if (repository.isCloudConfigured) {
                    runCatching { socialChatRepository.syncConversationsAndMessagesFromCloud(conversationId) }
                    runCatching { socialChatRepository.enrichConversationPeer(conversationId) }
                }
            }
        }
    }

    fun observeSocialComments(postId: String): Flow<List<SocialFeedCommentEntity>> =
        socialChatRepository.observeCommentsForPost(postId)

    fun observeChatMessages(conversationId: String): Flow<List<ChatMessageEntity>> =
        socialChatRepository.observeMessages(conversationId)

    val countdownClockMs: StateFlow<Long> = container.countdownClockMs

    fun refreshFeeds() {
        if (_isRefreshingFeeds.value) return
        viewModelScope.launch {
            _isRefreshingFeeds.value = true
            try {
                container.sweepExpiredPublications()
                socialChatRepository.ensureSeedDataInitialized()
                if (repository.isCloudConfigured) {
                    socialChatRepository.syncFeedsFromCloud(limit = 80, includeRssFetch = true)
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

    fun reactToSocialPost(post: SocialFeedPostEntity, emoji: String) {
        viewModelScope.launch {
            socialChatRepository.reactWithEmoji(post, emoji)
        }
    }

    fun addSocialComment(
        post: SocialFeedPostEntity,
        authorName: String,
        authorLocation: String,
        text: String,
        parentCommentId: String? = null,
        onResult: (Result<Unit>) -> Unit = {},
    ) {
        viewModelScope.launch {
            val res = runCatching {
                socialChatRepository.addSocialComment(post, authorName, authorLocation, text, parentCommentId)
            }
            onResult(res)
        }
    }

    fun recordSocialPostView(postId: String) {
        if (postId.isBlank()) return
        viewModelScope.launch {
            val profile = repository.getSellerProfile()
            val province = container.detectedDeviceProvince.value?.takeIf { it.isNotBlank() }
                ?: profile?.originProvince?.takeIf { it.isNotBlank() }
                ?: container.selectedProvince.value.takeIf { it != "Todas" && it.isNotBlank() }
                ?: container.guestProvince.value.takeIf { it.isNotBlank() }
                ?: "Luanda"
            val municipality = profile?.originMunicipality?.takeIf { it.isNotBlank() }
                ?: container.communityMunicipality.value.takeIf { it != "Todos" && it.isNotBlank() }
                ?: container.guestMunicipality.value.takeIf { it.isNotBlank() }
                ?: ""
            socialChatRepository.incrementPostViews(
                postId = postId,
                province = province,
                municipality = municipality,
            )
        }
    }

    fun publishSocialPost(
        publishDestination: String,
        socialCategory: String,
        rawTitle: String,
        rawDescription: String,
        selectedUris: List<Uri>,
        filebinAttachments: List<com.example.util.PublishFileAttachment> = emptyList(),
        onStateChange: (isPublishing: Boolean, errorMessage: String?) -> Unit,
        onSuccess: (SocialFeedPostEntity) -> Unit,
    ) {
        val targetFeed = if (publishDestination == FeedType.MUNDO) FeedType.MUNDO else FeedType.COMUNIDADE
        val cleanTitle = InputSanitizer.sanitizeText(rawTitle.trim(), InputSanitizer.MAX_PRODUCT_TITLE)
        val cleanDesc = rawDescription.trim()

        if (cleanDesc.isEmpty() && filebinAttachments.isEmpty()) {
            onStateChange(false, AppI18n.get("Escreva a sua mensagem ou anexe um ficheiro antes de publicar."))
            return
        }
        if (InputSanitizer.containsDangerousMarkup(cleanTitle) || InputSanitizer.containsDangerousMarkup(cleanDesc)) {
            onStateChange(false, AppI18n.get("O texto contém caracteres ou código não permitido."))
            return
        }
        val totalFilesCount = selectedUris.size + filebinAttachments.size
        if (totalFilesCount > LocalMediaStorage.MAX_PUBLICATION_FILES) {
            onStateChange(false, AppI18n.get("Pode adicionar no máximo 4 ficheiros por publicação (independentemente do tipo)."))
            return
        }
        val cappedAttachments = filebinAttachments.take(LocalMediaStorage.MAX_PUBLICATION_FILES)
        val cappedUris = selectedUris.take((LocalMediaStorage.MAX_PUBLICATION_FILES - cappedAttachments.size).coerceAtLeast(0))

        val composedDescription = com.example.util.PublishAttachmentCodec.composeDescription(
            userText = cleanDesc,
            attachments = cappedAttachments,
        )

        viewModelScope.launch {
            onStateChange(true, null)
            runCatching {
                val savedPhotos = if (cappedUris.isNotEmpty()) {
                    mediaStorage.savePhotos(
                        productId = "soc_${System.currentTimeMillis()}",
                        uris = cappedUris,
                    ).filenames
                } else {
                    emptyList()
                }
                socialChatRepository.publishSocialPost(
                    feedType = targetFeed,
                    emotionalCategory = socialCategory,
                    title = cleanTitle,
                    description = composedDescription,
                    mediaFilenames = savedPhotos,
                )
            }.onSuccess { post ->
                container.refreshStorageBytes()
                onStateChange(false, null)
                onSuccess(post)
            }.onFailure { err ->
                onStateChange(
                    false,
                    err.message?.let { AppI18n.translateDynamic(it) }
                        ?: AppI18n.get("Não foi possível concluir a publicação."),
                )
            }
        }
    }

    fun renewSocialPost(post: SocialFeedPostEntity, onRenewed: () -> Unit = {}) {
        viewModelScope.launch {
            socialChatRepository.renewSocialPost(post.id)
            onRenewed()
        }
    }

    fun editSocialPost(
        post: SocialFeedPostEntity,
        newTitle: String,
        newCleanDescription: String,
        onResult: (Result<Unit>) -> Unit = {},
    ) {
        viewModelScope.launch {
            val res = socialChatRepository.editSocialPost(post, newTitle, newCleanDescription)
            onResult(res)
        }
    }

    fun deleteSocialPost(post: SocialFeedPostEntity, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            socialChatRepository.deleteSocialPost(post)
            container.refreshStorageBytes()
            onDeleted()
        }
    }

    fun openMarketTextChat(
        product: ProductEntity,
        onAuthRequired: () -> Unit = {},
        onOpened: (ChatConversationEntity) -> Unit,
    ) {
        viewModelScope.launch {
            val isCommercial = product.isStoreAuthor()
            val badge = when {
                isCommercial && product.sellerVerified -> "Empresa"
                isCommercial -> "Loja Oficial"
                product.sellerVerified -> "Verificado"
                else -> "Básico"
            }
            runCatching {
                socialChatRepository.openOrCreateTextConversation(
                    contextType = if (isCommercial) ChatContextType.COMMERCIAL else ChatContextType.PERSONAL,
                    contextTitle = product.title,
                    peerId = "",
                    peerName = product.sellerName.ifBlank { AppI18n.get("Anunciante") },
                    peerPhone = product.sellerContact,
                    peerAvatar = product.sellerAvatarPath,
                    peerAccountType = if (isCommercial) AccountType.STORE else AccountType.PERSON,
                    peerBadge = badge,
                    initialSystemHint = if (product.isWantedRequest()) {
                        AppI18n.format("Procura: %s", product.title)
                    } else {
                        AppI18n.format("Negócio: %s", product.title)
                    },
                )
            }.onSuccess { conv ->
                onOpened(conv)
            }.onFailure { err ->
                if (err is ChatAuthRequiredException) {
                    container.emitFeedbackSuspend(
                        err.message?.let { AppI18n.translateDynamic(it) }
                            ?: AppI18n.get("Entre na sua conta para iniciar conversas."),
                    )
                    onAuthRequired()
                } else {
                    container.emitFeedbackSuspend(
                        err.message?.let { AppI18n.translateDynamic(it) }
                            ?: AppI18n.get("Não foi possível abrir a conversa."),
                    )
                }
            }
        }
    }

    fun openCommunityTextChat(
        post: SocialFeedPostEntity,
        onAuthRequired: () -> Unit = {},
        onOpened: (ChatConversationEntity) -> Unit,
    ) {
        viewModelScope.launch {
            if (post.isSeed) {
                container.emitFeedbackSuspend(AppI18n.get("Este perfil editorial não aceita mensagens privadas."))
                return@launch
            }
            val profile = repository.getSellerProfile()
            if (profile == null || profile.name.isBlank()) {
                container.emitFeedbackSuspend(AppI18n.get("Entre ou crie a sua conta para iniciar conversas na Konexão."))
                onAuthRequired()
                return@launch
            }
            val myDeviceId = profile.deviceId.trim()
            val matchedConn = connectionsState.value.firstOrNull { conn ->
                conn.status == ConnectionStatus.ACCEPTED &&
                    ChatIdentityHelper.isSameParticipant(
                        aId = ConnectedPublicationMatcher.extractPeerDeviceId(conn.id, myDeviceId).orEmpty(),
                        aPhone = conn.peerPhone,
                        aName = conn.peerName,
                        bId = post.authorId,
                        bPhone = "",
                        bName = post.authorName,
                    )
            }
            val isCommercial = ChatIdentityHelper.isCommercialAccount(post.accountType, post.authorBadge)
            if (!isCommercial && matchedConn == null) {
                container.emitFeedbackSuspend(
                    AppI18n.format("Conecte-se com %s para iniciar uma conversa privada.", post.authorName),
                )
                return@launch
            }
            runCatching {
                socialChatRepository.openOrCreateTextConversation(
                    contextType = if (isCommercial) ChatContextType.COMMERCIAL else ChatContextType.PERSONAL,
                    contextTitle = post.title.ifBlank { "" },
                    peerId = post.authorId,
                    peerName = post.authorName,
                    peerPhone = matchedConn?.peerPhone.orEmpty(),
                    peerAvatar = post.authorAvatar,
                    peerAccountType = if (isCommercial) AccountType.STORE else AccountType.PERSON,
                    peerBadge = post.authorBadge,
                    initialSystemHint = if (post.title.isNotBlank()) {
                        AppI18n.format("Tema: %s", post.title)
                    } else {
                        AppI18n.get("Conversa iniciada")
                    },
                )
            }.onSuccess { conv ->
                onOpened(conv)
            }.onFailure { err ->
                if (err is ChatAuthRequiredException) {
                    container.emitFeedbackSuspend(
                        err.message?.let { AppI18n.translateDynamic(it) }
                            ?: AppI18n.get("Entre na sua conta para iniciar conversas."),
                    )
                    onAuthRequired()
                } else {
                    container.emitFeedbackSuspend(
                        err.message?.let { AppI18n.translateDynamic(it) }
                            ?: AppI18n.get("Não foi possível abrir a conversa."),
                    )
                }
            }
        }
    }

    fun openDirectTextChatWithConnection(
        conn: UserConnectionEntity,
        onAuthRequired: () -> Unit = {},
        onOpened: (ChatConversationEntity) -> Unit,
    ) {
        if (conn.status != ConnectionStatus.ACCEPTED || conn.isEditorialAgentFollow()) {
            viewModelScope.launch {
                container.emitFeedbackSuspend(AppI18n.get("O chat só fica disponível após a conexão ser aceite."))
            }
            return
        }
        viewModelScope.launch {
            val myDeviceId = repository.getSellerProfile()?.deviceId.orEmpty()
            val realPeerId = ConnectedPublicationMatcher.extractPeerDeviceId(conn.id, myDeviceId).orEmpty()
            val isCommercial = ChatIdentityHelper.isCommercialAccount("", conn.peerBadge)
            runCatching {
                socialChatRepository.openOrCreateTextConversation(
                    contextType = if (isCommercial) ChatContextType.COMMERCIAL else ChatContextType.PERSONAL,
                    contextTitle = "",
                    peerId = realPeerId,
                    peerName = conn.peerName,
                    peerPhone = conn.peerPhone,
                    peerAccountType = if (isCommercial) AccountType.STORE else AccountType.PERSON,
                    peerBadge = conn.peerBadge,
                    initialSystemHint = if (conn.peerLocation.isNotBlank()) {
                        AppI18n.format("Conversa com %s • %s", conn.peerName, conn.peerLocation)
                    } else {
                        AppI18n.get("Conversa iniciada")
                    },
                )
            }.onSuccess { conv ->
                onOpened(conv)
            }.onFailure { err ->
                if (err is ChatAuthRequiredException) {
                    container.emitFeedbackSuspend(
                        err.message?.let { AppI18n.translateDynamic(it) }
                            ?: AppI18n.get("Entre na sua conta para iniciar conversas."),
                    )
                    onAuthRequired()
                } else {
                    container.emitFeedbackSuspend(
                        err.message?.let { AppI18n.translateDynamic(it) }
                            ?: AppI18n.get("Não foi possível abrir a conversa."),
                    )
                }
            }
        }
    }

    fun openDirectChatWithAuthor(
        peerId: String,
        peerName: String,
        peerPhone: String = "",
        peerAvatar: String = "",
        peerBadge: String = "",
        isCommercial: Boolean = false,
        isSeed: Boolean = false,
        onAuthRequired: () -> Unit = {},
        onOpened: (ChatConversationEntity) -> Unit,
    ) {
        viewModelScope.launch {
            if (isSeed) {
                container.emitFeedbackSuspend(AppI18n.get("Este perfil editorial não aceita mensagens privadas."))
                return@launch
            }
            val profile = repository.getSellerProfile()
            if (profile == null || profile.name.isBlank()) {
                container.emitFeedbackSuspend(AppI18n.get("Entre ou crie a sua conta para iniciar conversas na Konexão."))
                onAuthRequired()
                return@launch
            }
            val myDeviceId = profile.deviceId.trim()
            val matchedConn = connectionsState.value.firstOrNull { conn ->
                conn.status == ConnectionStatus.ACCEPTED &&
                    ChatIdentityHelper.isSameParticipant(
                        aId = ConnectedPublicationMatcher.extractPeerDeviceId(conn.id, myDeviceId).orEmpty(),
                        aPhone = conn.peerPhone,
                        aName = conn.peerName,
                        bId = peerId,
                        bPhone = peerPhone,
                        bName = peerName,
                    )
            }
            if (!isCommercial && matchedConn == null) {
                container.emitFeedbackSuspend(
                    AppI18n.format("Conecte-se com %s para iniciar uma conversa privada.", peerName),
                )
                return@launch
            }
            runCatching {
                socialChatRepository.openOrCreateTextConversation(
                    contextType = if (isCommercial) ChatContextType.COMMERCIAL else ChatContextType.PERSONAL,
                    contextTitle = "",
                    peerId = peerId,
                    peerName = peerName.ifBlank { AppI18n.get("Utilizador") },
                    peerPhone = peerPhone.ifBlank { matchedConn?.peerPhone.orEmpty() },
                    peerAvatar = peerAvatar,
                    peerAccountType = if (isCommercial) AccountType.STORE else AccountType.PERSON,
                    peerBadge = peerBadge,
                    initialSystemHint = AppI18n.get("Conversa iniciada"),
                )
            }.onSuccess { conv ->
                onOpened(conv)
            }.onFailure { err ->
                if (err is ChatAuthRequiredException) {
                    container.emitFeedbackSuspend(
                        err.message?.let { AppI18n.translateDynamic(it) }
                            ?: AppI18n.get("Entre na sua conta para iniciar conversas."),
                    )
                    onAuthRequired()
                } else {
                    container.emitFeedbackSuspend(
                        err.message?.let { AppI18n.translateDynamic(it) }
                            ?: AppI18n.get("Não foi possível abrir a conversa."),
                    )
                }
            }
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
        sendChatMessagesBatch(
            conversation = conversation,
            rawTexts = listOf(rawText),
            replyTo = replyTo,
            onResult = onResult,
        )
    }

    fun sendChatMessagesBatch(
        conversation: ChatConversationEntity,
        rawTexts: List<String>,
        replyTo: ChatMessageEntity? = null,
        onResult: (Result<Unit>) -> Unit = {},
    ) {
        viewModelScope.launch {
            val res = runCatching {
                val profile = repository.getSellerProfile()
                val senderId = container.currentActorId()
                val senderName = profile?.name?.ifBlank { "Eu" } ?: "Eu"
                socialChatRepository.sendMessagesBatch(
                    conversation = conversation,
                    rawTexts = rawTexts,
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

    fun retryChatMessage(
        message: ChatMessageEntity,
        onResult: (Result<Unit>) -> Unit = {},
    ) {
        viewModelScope.launch {
            val res = runCatching {
                socialChatRepository.retryChatMessage(message)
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

    fun onSocialSearchChanged(query: String) {
        _socialSearchQuery.value = query
    }

    fun onChatSearchChanged(query: String) {
        _chatSearchQuery.value = query
    }

    fun onCommunityMunicipalityChanged(municipality: String) {
        container.communityMunicipality.value = municipality.ifBlank { "Todos" }
    }

    fun setDetectedDeviceProvince(province: String?) {
        val clean = province?.trim()?.takeIf { it.isNotBlank() }
        if (clean != null && container.detectedDeviceProvince.value != clean) {
            container.detectedDeviceProvince.value = clean
        }
    }

    fun connectWithPeer(
        peerName: String,
        peerPhone: String = "",
        peerLocation: String = "Angola",
        peerBadge: String = "",
        targetDeviceId: String = "",
        isAgentFollow: Boolean = false,
        onAuthRequired: () -> Unit = {},
        onResult: (Boolean) -> Unit = {},
    ) {
        viewModelScope.launch {
            val targetStatus = if (isAgentFollow) ConnectionStatus.ACCEPTED else ConnectionStatus.PENDING_OUTGOING
            runCatching {
                socialChatRepository.requestOrAcceptConnection(
                    peerName = peerName,
                    peerPhone = peerPhone,
                    peerLocation = peerLocation,
                    peerBadge = peerBadge,
                    targetDeviceId = targetDeviceId,
                    status = targetStatus,
                    isAgentFollow = isAgentFollow,
                )
            }.onSuccess { created ->
                if (created.status == ConnectionStatus.ACCEPTED) {
                    container.emitFeedbackSuspend(AppI18n.format("Conectado com %s!", created.peerName))
                } else {
                    container.emitFeedbackSuspend(AppI18n.format("Pedido de conexão enviado para %s.", created.peerName))
                }
                onResult(true)
            }.onFailure { err ->
                if (err is ChatAuthRequiredException) {
                    container.emitFeedbackSuspend(
                        err.message?.let { AppI18n.translateDynamic(it) }
                            ?: AppI18n.get("Entre na sua conta para se conectar."),
                    )
                    onAuthRequired()
                } else {
                    container.emitFeedbackSuspend(
                        err.message?.let { AppI18n.translateDynamic(it) }
                            ?: AppI18n.get("Não foi possível enviar o pedido de conexão."),
                    )
                }
                onResult(false)
            }
        }
    }

    fun acceptConnectionByPeerName(peerName: String) {
        val match = connectionsState.value.firstOrNull {
            it.peerName.equals(peerName.trim(), ignoreCase = true) &&
                it.status == ConnectionStatus.PENDING_INCOMING
        } ?: return
        updateConnectionStatus(match, ConnectionStatus.ACCEPTED)
    }

    fun cancelConnectionRequestByPeerName(peerName: String) {
        val clean = peerName.trim()
        val matches = connectionsState.value.filter {
            it.peerName.equals(clean, ignoreCase = true) &&
                it.status == ConnectionStatus.PENDING_OUTGOING
        }
        if (matches.isEmpty()) return
        viewModelScope.launch {
            matches.forEach { socialChatRepository.removeConnection(it.id) }
            container.emitFeedbackSuspend(
                AppI18n.format("Pedido de conexão para %s cancelado.", matches.first().peerName),
            )
        }
    }

    fun unfollowAgent(agentName: String) {
        viewModelScope.launch {
            socialChatRepository.unfollowAgentByName(agentName)
            container.emitFeedbackSuspend(AppI18n.format("Deixou de seguir %s.", agentName))
        }
    }

    fun disconnectByPeerName(peerName: String) {
        val clean = peerName.trim()
        val matches = connectionsState.value.filter {
            it.peerName.equals(clean, ignoreCase = true) &&
                it.status == ConnectionStatus.ACCEPTED
        }
        if (matches.isEmpty()) return
        viewModelScope.launch {
            matches.forEach { socialChatRepository.removeConnection(it.id) }
            container.emitFeedbackSuspend(
                AppI18n.format("Desconectado de %s.", matches.first().peerName),
            )
        }
    }

    fun updateConnectionStatus(conn: UserConnectionEntity, newStatus: String) {
        viewModelScope.launch {
            runCatching {
                socialChatRepository.updateConnectionStatus(conn, newStatus)
            }.onSuccess {
                if (newStatus == ConnectionStatus.ACCEPTED) {
                    container.emitFeedbackSuspend(AppI18n.format("Conexão com %s aceite!", conn.peerName))
                }
            }.onFailure { err ->
                container.emitFeedbackSuspend(
                    err.message?.let { AppI18n.translateDynamic(it) }
                        ?: AppI18n.get("Não foi possível atualizar a conexão."),
                )
            }
        }
    }

    fun removeConnection(id: String) {
        viewModelScope.launch {
            socialChatRepository.removeConnection(id)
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
            container.emitFeedbackSuspend(
                AppI18n.get(if (saved) "Guardado nos favoritos!" else "Removido dos guardados."),
            )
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

    fun publishDueAgentSlots(onResult: (Result<Int>) -> Unit = {}) {
        viewModelScope.launch {
            val res = runCatching {
                socialChatRepository.publishDueAgentSlotsViaCloud().getOrThrow()
            }
            onResult(res)
        }
    }

    fun runAiModelsTest() {
        if (_isTestingAiModels.value) return
        _isTestingAiModels.value = true
        viewModelScope.launch {
            try {
                val results = socialChatRepository.testAllAiModels()
                _aiModelTestResults.value = results
            } catch (e: Exception) {
                _aiModelTestResults.value = listOf(
                    AiModelTestResult(
                        "error",
                        AppI18n.get("Erro ao executar testes"),
                        false,
                        0L,
                        e.message?.let { AppI18n.translateDynamic(it) } ?: AppI18n.get("Erro desconhecido"),
                    ),
                )
            } finally {
                _isTestingAiModels.value = false
            }
        }
    }
}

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
