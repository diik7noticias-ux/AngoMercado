package com.example.data

import com.example.util.ChatAttachmentCodec
import com.example.util.InputSanitizer
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class SocialAndChatRepository(
    private val feedPostDao: SocialFeedPostDao,
    private val feedCommentDao: SocialFeedCommentDao,
    private val chatDao: ChatDao,
    private val seedAgentDao: SeedAgentDao,
    private val sellerProfileDao: SellerProfileDao,
    private val connectionDao: UserConnectionDao,
    private val savedPostDao: SavedPostDao,
    private val feedbackReportDao: FeedbackReportDao,
    private val cloudClient: SupabaseCloudClient? = null,
    private val seedAgentsService: SeedAgentsService = SeedAgentsService(cloudClient = cloudClient),
    private val productDao: ProductDao? = null,
    private val notificationDao: AppNotificationDao? = null,
    private val onConnectionAccepted: ((UserConnectionEntity, AppNotificationEntity) -> Unit)? = null,
    private val context: android.content.Context? = null,
    private val onOfflineAction: ((String) -> Unit)? = null,
    private val onNewNotification: ((AppNotificationEntity) -> Unit)? = null,
) {
    @Volatile
    private var lastEdgeDueSlotsSyncAt: Long = 0L

    @Volatile
    private var syncedAgentsRegistryOnce: Boolean = false

    private val notifStateStore: com.example.util.NotificationStateStore? =
        context?.let { com.example.util.NotificationStateStore(it) }
    val comunidadePosts: Flow<List<SocialFeedPostEntity>> = feedPostDao.observePostsByFeed(FeedType.COMUNIDADE)
    val mundoPosts: Flow<List<SocialFeedPostEntity>> = feedPostDao.observePostsByFeed(FeedType.MUNDO)
    val conversations: Flow<List<ChatConversationEntity>> = chatDao.observeConversations()
    val seedAgents: Flow<List<SeedAgentConfigEntity>> = seedAgentDao.observeAgents()
    val connections: Flow<List<UserConnectionEntity>> = connectionDao.observeAll()
    val savedPosts: Flow<List<SavedPostEntity>> = savedPostDao.observeAll()
    val feedbackReports: Flow<List<FeedbackReportEntity>> = feedbackReportDao.observeAll()

    suspend fun clearSessionData() {
        chatDao.clearAllMessages()
        chatDao.clearAllConversations()
        connectionDao.clearAll()
        savedPostDao.clearAll()
        feedbackReportDao.clearAll()
    }

    fun observePostById(postId: String): Flow<SocialFeedPostEntity?> =
        feedPostDao.observePostById(postId)

    suspend fun ensureSocialPostLoaded(postId: String): SocialFeedPostEntity? {
        if (postId.isBlank()) return null
        feedPostDao.getPostById(postId)?.let { return it }
        val cloud = cloudClient?.takeIf { it.isConfigured } ?: return null
        val remote = cloud.fetchSocialPostByIdCloud(postId).getOrNull() ?: return null
        feedPostDao.upsert(remote)
        return remote
    }

    fun observeCommentsForPost(postId: String): Flow<List<SocialFeedCommentEntity>> =
        feedCommentDao.observeCommentsForPost(postId)

    suspend fun syncSocialCommentsFromCloud(postId: String) {
        if (postId.isBlank()) return
        val cloud = cloudClient?.takeIf { it.isConfigured } ?: return
        cloud.fetchSocialFeedCommentsCloud(postId).onSuccess { remote ->
            if (remote.isNotEmpty()) {
                feedCommentDao.upsertAll(remote)
                val count = feedCommentDao.countForPost(postId)
                feedPostDao.updateCommentsCount(postId, count)
            }
        }
    }

    fun observeMessages(conversationId: String): Flow<List<ChatMessageEntity>> =
        chatDao.observeMessages(conversationId)

    suspend fun ensureSeedDataInitialized() {
        val defaults = seedAgentsService.defaultAgents()
        val existingAgents = seedAgentDao.getAllSnapshot().associateBy { it.id }
        val mergedAgents = defaults.map { def ->
            val current = existingAgents[def.id]
            if (current != null) {
                def.copy(
                    isActive = current.isActive,
                    autoPostEnabled = current.autoPostEnabled,
                    autoReplyEnabled = current.autoReplyEnabled,
                    confidenceThreshold = current.confidenceThreshold,
                    postsCount = maxOf(def.postsCount, current.postsCount),
                    repliesCount = maxOf(def.repliesCount, current.repliesCount),
                    updatedAt = current.updatedAt,
                )
            } else {
                def
            }
        }
        seedAgentDao.upsertAll(mergedAgents)

        val now = System.currentTimeMillis()
        // Limpa todas as publicações sociais e de agentes expiradas + desativa patrocínios vencidos
        feedPostDao.deactivateExpiredSponsors(now)
        feedPostDao.deleteExpiredSocialPosts(now)

        // Gerar 3 publicações diárias automáticas por agente (Manhã 08h, Tarde 13h, Noite 19h) válidas por 24h
        // Preserva likes, visualizações e contagem de comentários existentes na base local
        val dailyPosts = seedAgentsService.generateDailyAgentPosts(now)
        if (dailyPosts.isNotEmpty()) {
            val activeAgentsById = mergedAgents.associateBy { it.id }
            val merged = dailyPosts
                .filter { post ->
                    val cfg = activeAgentsById[post.authorId]
                    cfg == null || (cfg.isActive && cfg.autoPostEnabled)
                }
                .map { seed ->
                    val existing = feedPostDao.getPostById(seed.id)
                    if (existing != null) {
                        val preferExistingContent = existing.title.isNotBlank() &&
                            existing.description.length >= seed.description.length / 2 &&
                            existing.title.length <= InputSanitizer.MAX_PRODUCT_TITLE
                        seed.copy(
                            title = if (preferExistingContent) existing.title else seed.title,
                            description = if (preferExistingContent) existing.description else seed.description,
                            mediaPathsJson = if (existing.mediaPathsJson != "[]") existing.mediaPathsJson else seed.mediaPathsJson,
                            userLiked = existing.userLiked,
                            likesCount = maxOf(seed.likesCount, existing.likesCount),
                            userDisliked = existing.userDisliked,
                            dislikesCount = maxOf(seed.dislikesCount, existing.dislikesCount),
                            reactionsJson = existing.reactionsJson,
                            userReactionEmoji = existing.userReactionEmoji,
                            commentsCount = existing.commentsCount,
                            viewsCount = maxOf(seed.viewsCount, existing.viewsCount),
                            expiresAt = if (existing.expiresAt > 0L) existing.expiresAt else seed.expiresAt,
                        )
                    } else {
                        seed
                    }
                }
            if (merged.isNotEmpty()) {
                feedPostDao.upsertAll(merged)
            }
        }

        // Publicações de mercado dos agentes (João Baptista e Dr. Mateus Gaspar)
        if (productDao != null) {
            val marketAgentProducts = seedAgentsService.generateDailyMarketAgentProducts(now)
            marketAgentProducts.forEach { prod ->
                val existing = productDao.getProductById(prod.id)
                if (existing == null) {
                    productDao.insertProduct(prod)
                }
            }
        }
    }

    suspend fun syncFeedsFromCloud() {
        ensureSeedDataInitialized()
        val cloud = cloudClient?.takeIf { it.isConfigured } ?: return
        val now = System.currentTimeMillis()

        if (!syncedAgentsRegistryOnce) {
            syncedAgentsRegistryOnce = true
            coroutineScope {
                seedAgentsService.defaultAgents().map { agent ->
                    async { runCatching { cloud.upsertSeedAgentConfigCloud(agent) } }
                }.awaitAll()
            }
        }

        // 1. Buscar primeiro o feed remoto para resposta imediata
        val remoteIds = mutableSetOf<String>()
        cloud.fetchSocialFeedPostsCloud().onSuccess { remote ->
            remote.forEach { remoteIds.add(it.id) }
            if (remote.isNotEmpty()) {
                val merged = remote
                    .filterNot { it.isExpired(now) }
                    .map { r ->
                        val local = feedPostDao.getPostById(r.id)
                        if (local != null) {
                            val preferLocalSeedCopy = r.isSeed && local.isSeed &&
                                r.title.length > InputSanitizer.MAX_PRODUCT_TITLE
                            r.copy(
                                title = if (preferLocalSeedCopy) local.title else r.title.take(InputSanitizer.MAX_PRODUCT_TITLE),
                                description = if (preferLocalSeedCopy) local.description else r.description,
                                userLiked = local.userLiked,
                                likesCount = maxOf(r.likesCount, local.likesCount),
                                userDisliked = local.userDisliked,
                                dislikesCount = maxOf(r.dislikesCount, local.dislikesCount),
                                commentsCount = maxOf(r.commentsCount, local.commentsCount),
                                viewsCount = maxOf(r.viewsCount, local.viewsCount),
                                authorConnectionsCount = maxOf(r.authorConnectionsCount, local.authorConnectionsCount),
                                reactionsJson = local.reactionsJson,
                                userReactionEmoji = local.userReactionEmoji,
                                mediaPathsJson = if (r.mediaPathsJson == "[]" && local.mediaPathsJson != "[]") {
                                    local.mediaPathsJson
                                } else {
                                    r.mediaPathsJson
                                },
                                expiresAt = when {
                                    r.expiresAt > 0L -> r.expiresAt
                                    local.expiresAt > 0L -> local.expiresAt
                                    r.isSeed -> r.createdAt + SeedAgentsService.AGENT_POST_DURATION_MS
                                    else -> 0L
                                },
                            )
                        } else {
                            r
                        }
                    }
                if (merged.isNotEmpty()) {
                    feedPostDao.upsertAll(merged)
                }
            }
        }

        // 2. Se houver slots diários (Manhã, Tarde, Noite) em falta no Supabase para os 7 agentes,
        // aciona a Edge Function (Mistral, Groq, Gemini e OpenRouter configurados no Supabase)
        val dueSlotsNow = seedAgentsService.generateDailyAgentPosts(now)
        val hasMissingDueSlots = dueSlotsNow.any { it.id !in remoteIds }
        if (hasMissingDueSlots && (now - lastEdgeDueSlotsSyncAt) >= 300_000L) {
            lastEdgeDueSlotsSyncAt = now
            cloud.invokePublishDueAgentSlotsCloud().onSuccess { edgePosts ->
                if (edgePosts.isNotEmpty()) {
                    edgePosts.forEach { remoteIds.add(it.id) }
                    feedPostDao.upsertAll(edgePosts)
                }
            }
        }

        // 3. Fallback: garante no Supabase apenas os slots ainda ausentes caso a Edge Function não tenha respondido
        val missingDailySeeds = dueSlotsNow.filter { it.id !in remoteIds }
        if (missingDailySeeds.isNotEmpty()) {
            coroutineScope {
                missingDailySeeds.map { seedPost ->
                    async { runCatching { cloud.upsertSocialFeedPostCloud(seedPost) } }
                }.awaitAll()
            }
        }
        syncConnectionsFromCloud()
        notifyForNewConnectedPublications()
    }

    suspend fun publishSocialPost(
        feedType: String,
        emotionalCategory: String,
        title: String,
        description: String,
        mediaFilenames: List<String> = emptyList(),
        authorLocationOverride: String = "",
    ): SocialFeedPostEntity {
        val cleanDesc = InputSanitizer.requireSafeText(description, "Conteúdo", 1500, required = true, allowNewlines = true)
        val rawOrFallbackTitle = title.trim().ifBlank {
            cleanDesc.lineSequence().firstOrNull()?.take(InputSanitizer.MAX_PRODUCT_TITLE).orEmpty()
        }
        val cleanTitle = InputSanitizer.requireSafeText(
            rawOrFallbackTitle,
            "Título",
            InputSanitizer.MAX_PRODUCT_TITLE,
            required = true,
        )
        val profile = sellerProfileDao.getProfileSnapshot()
        val ownConnections = maxOf(connectionDao.countAcceptedHuman(), profile?.connectionsCount ?: 0)
        val now = System.currentTimeMillis()
        val isStore = profile?.isStoreAccount() == true
        val durationHours = if (isStore) 48L else 24L
        val postId = "soc_" + UUID.randomUUID().toString().take(10)
        val post = SocialFeedPostEntity(
            id = postId,
            feedType = feedType,
            emotionalCategory = if (feedType == FeedType.COMUNIDADE) {
                emotionalCategory.ifBlank { EmotionalCategory.DEBATE }
            } else {
                ""
            },
            title = cleanTitle,
            description = cleanDesc,
            mediaPathsJson = ProductEntity.encodeStringListJson(mediaFilenames),
            authorId = profile?.deviceId.orEmpty(),
            authorName = profile?.name?.ifBlank { "Membro Konexão" } ?: "Membro Konexão",
            authorAvatar = profile?.avatarPath.orEmpty(),
            authorLocation = authorLocationOverride.ifBlank {
                profile?.let { "${it.originMunicipality}, ${it.originProvince}" } ?: "Luanda, Angola"
            },
            authorBadge = profile?.publicRoleBadge().orEmpty(),
            isSeed = false,
            accountType = profile?.accountType ?: AccountType.PERSON,
            sponsorScope = SponsorScope.LOCAL,
            likesCount = 0,
            userLiked = false,
            commentsCount = 0,
            viewsCount = 0,
            authorConnectionsCount = ownConnections,
            createdAt = now,
            expiresAt = now + (durationHours * 60L * 60L * 1000L),
            syncStatus = "PENDING_UPLOAD",
        )
        feedPostDao.upsert(post)

        var synced = false
        try {
            val res = cloudClient?.takeIf { it.isConfigured }?.upsertSocialFeedPostCloud(post)
            if (res?.isSuccess == true) {
                synced = true
                feedPostDao.upsert(post.copy(syncStatus = "SYNCED"))
                val cloud = cloudClient
                if (cloud != null && profile != null) {
                    runCatching { notifyConnectedPeersForSocialPostCloud(cloud, post, profile.deviceId) }
                }
            }
        } catch (e: Exception) {
            synced = false
        }

        if (!synced) {
            onOfflineAction?.invoke("Sem internet. A sua ação será enviada automaticamente quando a rede voltar.")
            if (context != null) {
                try {
                    val constraints = androidx.work.Constraints.Builder()
                        .setRequiredNetworkType(androidx.work.NetworkType.CONNECTED)
                        .build()
                    val workRequest = androidx.work.OneTimeWorkRequestBuilder<com.example.worker.UploadPostWorker>()
                        .setInputData(androidx.work.workDataOf("POST_ID" to postId))
                        .setConstraints(constraints)
                        .setBackoffCriteria(androidx.work.BackoffPolicy.EXPONENTIAL, 15, java.util.concurrent.TimeUnit.SECONDS)
                        .addTag("upload_post_$postId")
                        .build()
                    androidx.work.WorkManager.getInstance(context).enqueue(workRequest)
                } catch (e: Exception) {}
            }
        }
        return post
    }

    private suspend fun notifyConnectedPeersForSocialPostCloud(
        cloud: SupabaseCloudClient,
        post: SocialFeedPostEntity,
        ownDeviceId: String,
    ) {
        val accepted = connectionDao.getAllSnapshot().filter {
            it.status == ConnectionStatus.ACCEPTED && !it.isEditorialAgentFollow()
        }
        if (accepted.isEmpty()) return
        val peerDeviceIds = linkedSetOf<String>()
        for (conn in accepted) {
            val extracted = ConnectedPublicationMatcher.extractPeerDeviceId(conn.id, ownDeviceId)
            if (!extracted.isNullOrBlank()) {
                peerDeviceIds.add(extracted)
            } else if (conn.peerPhone.isNotBlank()) {
                cloud.fetchSellerByContact(conn.peerPhone).getOrNull()?.deviceId
                    ?.takeIf { it.isNotBlank() && it != ownDeviceId }
                    ?.let { peerDeviceIds.add(it) }
            }
        }
        if (peerDeviceIds.isEmpty()) return
        val now = System.currentTimeMillis()
        val areaLabel = if (post.feedType == FeedType.MUNDO) "Mundo" else "Comunidade"
        val snippet = post.title.ifBlank { post.description.take(45) }
        for (peerId in peerDeviceIds) {
            val notif = AppNotificationEntity(
                id = "conn_post_${post.id}_$peerId",
                title = "Nova publicação de ${post.authorName}",
                message = "\"$snippet\" em $areaLabel",
                category = "CONNECTION_POST",
                targetProductId = "SOCIAL:${post.feedType}:${post.id}",
                openComments = false,
                isRead = false,
                createdAt = now,
                feedPostId = post.id,
            )
            runCatching { cloud.pushNotificationCloud(peerId, notif) }
        }
    }

    suspend fun incrementPostViews(postId: String) {
        feedPostDao.incrementViews(postId)
    }

    suspend fun toggleLikePost(post: SocialFeedPostEntity) {
        val nextLiked = !post.userLiked
        val nextLikes = if (nextLiked) post.likesCount + 1 else (post.likesCount - 1).coerceAtLeast(0)
        val nextDisliked = if (nextLiked) false else post.userDisliked
        val nextDislikes = if (nextLiked && post.userDisliked) {
            (post.dislikesCount - 1).coerceAtLeast(0)
        } else {
            post.dislikesCount
        }
        feedPostDao.updateReactions(
            id = post.id,
            likesCount = nextLikes,
            userLiked = nextLiked,
            dislikesCount = nextDislikes,
            userDisliked = nextDisliked,
        )
    }

    suspend fun toggleDislikePost(post: SocialFeedPostEntity) {
        val nextDisliked = !post.userDisliked
        val nextDislikes = if (nextDisliked) post.dislikesCount + 1 else (post.dislikesCount - 1).coerceAtLeast(0)
        val nextLiked = if (nextDisliked) false else post.userLiked
        val nextLikes = if (nextDisliked && post.userLiked) {
            (post.likesCount - 1).coerceAtLeast(0)
        } else {
            post.likesCount
        }
        feedPostDao.updateReactions(
            id = post.id,
            likesCount = nextLikes,
            userLiked = nextLiked,
            dislikesCount = nextDislikes,
            userDisliked = nextDisliked,
        )
    }

    suspend fun reactWithEmoji(post: SocialFeedPostEntity, emoji: String) {
        val cleanEmoji = emoji.trim()
        if (cleanEmoji.isBlank()) return
        val latest = feedPostDao.getPostById(post.id) ?: post
        val counts = latest.effectiveReactionCounts().toMutableMap()
        val currentEmoji = latest.effectiveUserReaction()

        val nextEmoji = if (currentEmoji == cleanEmoji) {
            counts[cleanEmoji] = ((counts[cleanEmoji] ?: 0) - 1).coerceAtLeast(0)
            ""
        } else {
            if (currentEmoji.isNotBlank()) {
                counts[currentEmoji] = ((counts[currentEmoji] ?: 0) - 1).coerceAtLeast(0)
            }
            counts[cleanEmoji] = (counts[cleanEmoji] ?: 0) + 1
            cleanEmoji
        }

        val nextLikes = (counts["❤️"] ?: 0).coerceAtLeast(0)
        val nextDislikes = (counts["😢"] ?: 0).coerceAtLeast(0)
        val encodedJson = ProductEntity.encodeIntMapJson(counts)

        feedPostDao.updateEmojiReaction(
            id = latest.id,
            reactionsJson = encodedJson,
            userReactionEmoji = nextEmoji,
            likesCount = nextLikes,
            userLiked = nextEmoji == "❤️",
            dislikesCount = nextDislikes,
            userDisliked = nextEmoji == "😢",
        )
    }

    suspend fun addSocialComment(
        post: SocialFeedPostEntity,
        authorName: String,
        authorLocation: String,
        text: String,
        parentCommentId: String? = null,
    ) {
        val cleanText = InputSanitizer.requireSafeText(text, "Comentário", 400, required = true, allowNewlines = true)
        val profile = sellerProfileDao.getProfileSnapshot()
        val resolvedName = authorName.trim().ifBlank {
            profile?.name?.ifBlank { "Anónimo" } ?: "Anónimo"
        }
        val resolvedLoc = authorLocation.trim().ifBlank {
            profile?.originProvince?.ifBlank { "Luanda" } ?: "Luanda"
        }
        val comment = SocialFeedCommentEntity(
            id = "scom_" + UUID.randomUUID().toString().take(10),
            postId = post.id,
            authorName = resolvedName,
            authorLocation = resolvedLoc,
            text = cleanText,
            parentCommentId = parentCommentId?.takeIf { it.isNotBlank() },
            isSeedReply = false,
            createdAt = System.currentTimeMillis(),
        )
        feedCommentDao.insert(comment)
        val count = feedCommentDao.countForPost(post.id)
        val nextCount = maxOf(count, post.commentsCount + 1)
        feedPostDao.updateCommentsCount(post.id, nextCount)
        val cloud = cloudClient?.takeIf { it.isConfigured }
        if (cloud != null) {
            cloud.upsertSocialFeedCommentCloud(comment)
            val myDeviceId = profile?.deviceId?.trim().orEmpty()
            if (!post.isSeed && post.authorId.isNotBlank() && post.authorId != myDeviceId) {
                val locSuffix = if (resolvedLoc.isNotBlank()) " ($resolvedLoc)" else ""
                val titleSnippet = post.title.ifBlank { post.description.take(36) }
                val notif = AppNotificationEntity(
                    id = "scom_${comment.id}_${post.authorId}",
                    title = if (parentCommentId.isNullOrBlank()) {
                        "Novo comentário em \"$titleSnippet\""
                    } else {
                        "Nova resposta em \"$titleSnippet\""
                    },
                    message = "$resolvedName$locSuffix comentou: \"$cleanText\"",
                    category = "COMMENT",
                    targetProductId = "SOCIAL:${post.feedType}:${post.id}",
                    openComments = true,
                    isRead = false,
                    createdAt = comment.createdAt,
                    feedPostId = post.id,
                )
                runCatching { cloud.pushNotificationCloud(post.authorId, notif) }
            }
        }
    }

    // --- KONEXÕES (CONECTADOS, SOLICITAÇÕES & BLOQUEIOS) ---

    suspend fun requestOrAcceptConnection(
        peerName: String,
        peerPhone: String = "",
        peerLocation: String = "Angola",
        peerBadge: String = "",
        targetDeviceId: String = "",
        status: String = ConnectionStatus.PENDING_OUTGOING,
        isAgentFollow: Boolean = false,
    ): UserConnectionEntity {
        val cleanName = InputSanitizer.requireSafeText(peerName, "Nome", 60, required = true)
        val authProfile = sellerProfileDao.getProfileSnapshot()
        if (authProfile == null || authProfile.name.isBlank()) {
            throw ChatAuthRequiredException("Entre ou crie a sua conta para se conectar na Konexão.")
        }
        val slug = cleanName.lowercase().filter { it.isLetterOrDigit() }.take(20)
        val existingByName = connectionDao.getAllSnapshot()
            .firstOrNull { it.peerName.equals(cleanName, ignoreCase = true) }

        val effectiveStatus = if (isAgentFollow) ConnectionStatus.ACCEPTED else status

        if (existingByName != null && existingByName.status == ConnectionStatus.ACCEPTED) {
            return existingByName
        }
        if (existingByName != null && existingByName.status == ConnectionStatus.PENDING_OUTGOING && effectiveStatus == ConnectionStatus.PENDING_OUTGOING) {
            return existingByName
        }

        if (!isAgentFollow && (effectiveStatus == ConnectionStatus.ACCEPTED || effectiveStatus == ConnectionStatus.PENDING_OUTGOING)) {
            if (existingByName?.status != ConnectionStatus.ACCEPTED) {
                val profile = sellerProfileDao.getProfileSnapshot()
                val maxLimit = profile?.maxHumanConnectionsLimit() ?: 50
                val currentHuman = connectionDao.countAcceptedHuman()
                if (currentHuman >= maxLimit) {
                    val tierName = profile?.tierLabel() ?: "Utilizador Básico"
                    throw IllegalStateException(
                        "Limite de $maxLimit conexões humanas atingido ($tierName). Verifique o BI ou use Conta Empresa para expandir.",
                    )
                }
            }
        }

        val myProfile = sellerProfileDao.getProfileSnapshot()
        val myDeviceId = myProfile?.deviceId?.trim().orEmpty()
        val resolvedTargetDeviceId = if (!isAgentFollow) {
            targetDeviceId.trim().ifBlank {
                if (peerPhone.isNotBlank()) {
                    cloudClient?.takeIf { it.isConfigured }
                        ?.fetchSellerByContact(peerPhone.trim())
                        ?.getOrNull()
                        ?.deviceId
                        .orEmpty()
                } else {
                    ""
                }
            }
        } else {
            ""
        }

        val id = when {
            isAgentFollow -> "conn_agent_$slug"
            myDeviceId.isNotBlank() && resolvedTargetDeviceId.isNotBlank() && myDeviceId != resolvedTargetDeviceId ->
                "creq__${myDeviceId}__${resolvedTargetDeviceId}"
            else -> "conn_$slug"
        }

        val now = System.currentTimeMillis()
        val item = UserConnectionEntity(
            id = id,
            peerName = cleanName,
            peerPhone = if (isAgentFollow) ConnectionKind.AGENT_FOLLOW_PHONE else peerPhone.trim(),
            peerLocation = peerLocation.ifBlank { "Angola" },
            peerBadge = if (isAgentFollow) peerBadge.ifBlank { "Agente Editorial" } else peerBadge,
            status = effectiveStatus,
            createdAt = now,
        )
        connectionDao.upsert(item)

        if (id.startsWith("creq__") && effectiveStatus == ConnectionStatus.PENDING_OUTGOING && myProfile != null) {
            val cloud = cloudClient?.takeIf { it.isConfigured }
            if (cloud != null) {
                val cloudRow = UserConnectionEntity(
                    id = id,
                    peerName = myProfile.name.ifBlank { "Utilizador Konexão" },
                    peerPhone = myProfile.contact,
                    peerLocation = "${myProfile.originMunicipality}, ${myProfile.originProvince}",
                    peerBadge = myProfile.tierLabel(),
                    status = ConnectionStatus.PENDING_INCOMING,
                    createdAt = now,
                )
                cloud.upsertConnectionCloud(cloudRow)
                val reqNotif = AppNotificationEntity(
                    id = "creq_notif_${myDeviceId}_$resolvedTargetDeviceId",
                    title = "Novo pedido de conexão",
                    message = "${myProfile.name.ifBlank { "Alguém" }} quer conectar-se contigo. Aceite em Menu > Konexões > Pedidos.",
                    category = "CONNECTION_REQUEST",
                    targetProductId = "MENU:CONNECTIONS",
                    openComments = false,
                    isRead = false,
                    createdAt = now,
                )
                cloud.pushNotificationCloud(resolvedTargetDeviceId, reqNotif)
            }
        } else if (!id.startsWith("creq__") && !isAgentFollow) {
            cloudClient?.takeIf { it.isConfigured }?.upsertConnectionCloud(item)
        }

        refreshOwnConnectionsCount()
        return item
    }

    suspend fun acceptPendingAgentConnection(agentName: String): UserConnectionEntity? {
        val cleanName = agentName.trim()
        val slug = cleanName.lowercase().filter { it.isLetterOrDigit() }.take(20)
        val existing = connectionDao.getById("conn_agent_$slug")
            ?: connectionDao.getAllSnapshot().firstOrNull {
                it.isEditorialAgentFollow() && it.peerName.equals(cleanName, ignoreCase = true)
            }
            ?: return null

        if (existing.status != ConnectionStatus.PENDING_OUTGOING) return existing

        val updated = existing.copy(status = ConnectionStatus.ACCEPTED)
        connectionDao.upsert(updated)

        val now = System.currentTimeMillis()
        val notif = AppNotificationEntity(
            id = "conn_acc_${updated.id}_$now",
            title = "Conexão aceite!",
            message = "${updated.peerName} aceitou o teu pedido de conexão.",
            category = "CONNECTION_ACCEPTED",
            targetProductId = "MENU:CONNECTIONS",
            openComments = false,
            isRead = false,
            createdAt = now,
        )
        notificationDao?.insertNotification(notif)
        onConnectionAccepted?.invoke(updated, notif)
        return updated
    }

    suspend fun syncConnectionsFromCloud() {
        val cloud = cloudClient?.takeIf { it.isConfigured } ?: return
        val myDeviceId = sellerProfileDao.getProfileSnapshot()?.deviceId?.trim().orEmpty()
        if (myDeviceId.isBlank()) return

        cloud.fetchCloudConnectionsForDevice(myDeviceId).onSuccess { remoteRows ->
            var countChanged = false
            for (remote in remoteRows) {
                when {
                    remote.id.endsWith("__$myDeviceId") -> {
                        val local = connectionDao.getById(remote.id)
                        if (local == null) {
                            connectionDao.upsert(remote)
                            if (remote.status == ConnectionStatus.ACCEPTED) {
                                countChanged = true
                            } else if (remote.status == ConnectionStatus.PENDING_INCOMING) {
                                val requesterId = remote.id.split("__").getOrNull(1).orEmpty()
                                val reqNotifId = if (requesterId.isNotBlank()) {
                                    "creq_notif_${requesterId}_$myDeviceId"
                                } else {
                                    "creq_notif_${remote.id}"
                                }
                                if (notificationDao != null && notificationDao.getNotificationById(reqNotifId) == null) {
                                    val reqNotif = AppNotificationEntity(
                                        id = reqNotifId,
                                        title = "Novo pedido de conexão",
                                        message = "${remote.peerName} quer conectar-se contigo. Aceite em Menu > Konexões > Pedidos.",
                                        category = "CONNECTION_REQUEST",
                                        targetProductId = "MENU:CONNECTIONS",
                                        openComments = false,
                                        isRead = false,
                                        createdAt = remote.createdAt,
                                    )
                                    notificationDao.insertNotification(reqNotif)
                                    onNewNotification?.invoke(reqNotif)
                                }
                            }
                        } else if (local.status != ConnectionStatus.BLOCKED && local.status != remote.status) {
                            connectionDao.upsert(local.copy(status = remote.status))
                            countChanged = true
                        }
                    }

                    remote.id.startsWith("creq__${myDeviceId}__") -> {
                        val local = connectionDao.getById(remote.id)
                        if (local == null) {
                            val targetDeviceId = remote.id.split("__").getOrNull(2).orEmpty()
                            val targetProfile = if (targetDeviceId.isNotBlank()) {
                                cloud.fetchSellerProfileCloud(targetDeviceId).getOrNull()
                            } else {
                                null
                            }
                            if (targetProfile != null) {
                                val mappedStatus = if (remote.status == ConnectionStatus.PENDING_INCOMING) {
                                    ConnectionStatus.PENDING_OUTGOING
                                } else {
                                    remote.status
                                }
                                val restored = UserConnectionEntity(
                                    id = remote.id,
                                    peerName = targetProfile.name.ifBlank { "Utilizador Konexão" },
                                    peerPhone = targetProfile.contact,
                                    peerLocation = "${targetProfile.originMunicipality}, ${targetProfile.originProvince}",
                                    peerBadge = targetProfile.tierLabel(),
                                    status = mappedStatus,
                                    createdAt = remote.createdAt,
                                )
                                connectionDao.upsert(restored)
                                if (mappedStatus == ConnectionStatus.ACCEPTED) {
                                    countChanged = true
                                }
                            }
                            continue
                        }
                        if (local.status == ConnectionStatus.PENDING_OUTGOING && remote.status == ConnectionStatus.ACCEPTED) {
                            val updated = local.copy(status = ConnectionStatus.ACCEPTED)
                            connectionDao.upsert(updated)
                            countChanged = true

                            val notifId = "conn_acc_${remote.id}"
                            if (notificationDao?.getNotificationById(notifId) == null) {
                                val notif = AppNotificationEntity(
                                    id = notifId,
                                    title = "Conexão aceite!",
                                    message = "${updated.peerName} aceitou o teu pedido de conexão. Já podes enviar mensagem!",
                                    category = "CONNECTION_ACCEPTED",
                                    targetProductId = "MENU:CONNECTIONS",
                                    openComments = false,
                                    isRead = false,
                                    createdAt = System.currentTimeMillis(),
                                )
                                notificationDao?.insertNotification(notif)
                                onConnectionAccepted?.invoke(updated, notif)
                            }
                        } else if (remote.status == ConnectionStatus.BLOCKED && local.status != ConnectionStatus.BLOCKED) {
                            connectionDao.upsert(local.copy(status = ConnectionStatus.BLOCKED))
                            countChanged = true
                        }
                    }
                }
            }
            if (countChanged) {
                refreshOwnConnectionsCount()
            }
        }
    }

    suspend fun unfollowAgentByName(agentName: String) {
        val slug = agentName.trim().lowercase().filter { it.isLetterOrDigit() }.take(20)
        if (slug.isNotBlank()) {
            connectionDao.deleteById("conn_agent_$slug")
            connectionDao.deleteById("conn_$slug")
        }
        refreshOwnConnectionsCount()
    }

    suspend fun updateConnectionStatus(conn: UserConnectionEntity, newStatus: String) {
        if (!conn.isEditorialAgentFollow() && newStatus == ConnectionStatus.ACCEPTED && conn.status != ConnectionStatus.ACCEPTED) {
            val profile = sellerProfileDao.getProfileSnapshot()
            val maxLimit = profile?.maxHumanConnectionsLimit() ?: 50
            val currentHuman = connectionDao.countAcceptedHuman()
            if (currentHuman >= maxLimit) {
                val tierName = profile?.tierLabel() ?: "Utilizador Básico"
                throw IllegalStateException(
                    "Limite de $maxLimit conexões humanas atingido ($tierName). Verifique o BI ou use Conta Empresa para expandir.",
                )
            }
        }

        val updated = conn.copy(status = newStatus)
        connectionDao.upsert(updated)
        refreshOwnConnectionsCount()

        val cloud = cloudClient?.takeIf { it.isConfigured } ?: return
        if (conn.id.startsWith("creq__")) {
            val parts = conn.id.split("__")
            val requesterId = parts.getOrNull(1).orEmpty()
            cloud.upsertConnectionCloud(updated)

            if (conn.status == ConnectionStatus.PENDING_INCOMING &&
                newStatus == ConnectionStatus.ACCEPTED &&
                requesterId.isNotBlank()
            ) {
                val myName = sellerProfileDao.getProfileSnapshot()?.name?.ifBlank { "Um utilizador" } ?: "Um utilizador"
                val notif = AppNotificationEntity(
                    id = "conn_acc_${conn.id}",
                    title = "Conexão aceite!",
                    message = "$myName aceitou o teu pedido de conexão. Já podes enviar mensagem!",
                    category = "CONNECTION_ACCEPTED",
                    targetProductId = "MENU:CONNECTIONS",
                    openComments = false,
                    isRead = false,
                    createdAt = System.currentTimeMillis(),
                )
                cloud.pushNotificationCloud(requesterId, notif)
            }
        } else {
            cloud.upsertConnectionCloud(updated)
        }
    }

    suspend fun removeConnection(id: String) {
        connectionDao.deleteById(id)
        if (id.startsWith("creq__")) {
            cloudClient?.takeIf { it.isConfigured }?.deleteConnectionCloud(id)
        }
        refreshOwnConnectionsCount()
    }

    private suspend fun refreshOwnConnectionsCount() {
        val acceptedCount = connectionDao.countAcceptedHuman()
        val profile = sellerProfileDao.getProfileSnapshot() ?: return
        sellerProfileDao.saveProfile(profile.copy(connectionsCount = acceptedCount))
        if (profile.deviceId.isNotBlank()) {
            feedPostDao.updateAuthorConnectionsCount(profile.deviceId, acceptedCount)
        }
        if (profile.contact.isNotBlank()) {
            productDao?.updateAuthorConnectionsCount(profile.contact, acceptedCount)
        }
        cloudClient?.takeIf { it.isConfigured }?.syncAuthorConnectionsCountCloud(
            deviceId = profile.deviceId,
            sellerContact = profile.contact,
            connectionsCount = acceptedCount,
        )
    }

    suspend fun notifyForNewConnectedPublications(now: Long = System.currentTimeMillis()): List<AppNotificationEntity> {
        val notifDao = notificationDao ?: return emptyList()
        val acceptedConnections = connectionDao.getAllSnapshot()
            .filter { it.status == ConnectionStatus.ACCEPTED }
        if (acceptedConnections.isEmpty()) return emptyList()

        val profile = sellerProfileDao.getProfileSnapshot()
        val ownName = profile?.name?.trim()?.lowercase().orEmpty()
        val ownContact = profile?.contact?.trim().orEmpty()
        val ownDevice = profile?.deviceId?.trim().orEmpty()
        val matcher = ConnectedPublicationMatcher.Index(acceptedConnections, ownDevice)
        val cutoff48h = now - ProductRepository.NOTIFICATION_TTL_MS
        val created = mutableListOf<AppNotificationEntity>()

        // 1. Publicações da Comunidade e Mundo (incluindo Agentes seguidos e conexões por ID, telefone ou nome)
        val recentSocial = feedPostDao.getAllPostsSnapshot()
            .filter { it.createdAt >= cutoff48h && !it.isExpired(now) }
        for (post in recentSocial) {
            val authorKey = post.authorName.trim().lowercase()
            if (authorKey.isBlank()) continue
            if (ownDevice.isNotBlank() && post.authorId == ownDevice) continue
            if (ownDevice.isBlank() && ownName.isNotBlank() && authorKey == ownName) continue
            val conn = matcher.match(
                authorId = post.authorId,
                authorContact = "",
                authorName = post.authorName,
            ) ?: continue
            if (!ConnectedPublicationMatcher.isWithinPublicationWindow(post.createdAt, conn.createdAt)) continue

            val targetId = "SOCIAL:${post.feedType}:${post.id}"
            val notifId = "conn_post_${post.id}"
            val cloudNotifId = if (ownDevice.isNotBlank()) "conn_post_${post.id}_$ownDevice" else ""
            if (notifStateStore?.isConnectionTargetDismissed(post.id, targetId, "conn_post_") == true) continue
            val alreadyExists = notifDao.getNotificationById(notifId) != null ||
                (cloudNotifId.isNotBlank() && notifDao.getNotificationById(cloudNotifId) != null) ||
                notifDao.getLatestByTargetProductId(targetId) != null
            if (alreadyExists) continue

            val displayAuthor = post.authorName.ifBlank { conn.peerName }
            val areaLabel = if (post.feedType == FeedType.MUNDO) "Mundo" else "Comunidade"
            val notif = AppNotificationEntity(
                id = notifId,
                title = "Nova publicação de $displayAuthor",
                message = "\"${post.title.ifBlank { post.description.take(45) }}\" em $areaLabel",
                category = "CONNECTION_POST",
                targetProductId = targetId,
                openComments = false,
                isRead = false,
                createdAt = maxOf(post.createdAt, now),
                feedPostId = post.id,
            )
            if (notifStateStore?.isDismissed(notif) == true) continue
            notifDao.insertNotification(notif)
            created.add(notif)
            onNewNotification?.invoke(notif)
        }

        // 2. Anúncios de utilizadores conectados no Mercado
        val recentProducts = productDao?.getAllProductsSnapshot().orEmpty()
            .filter { it.createdAt >= cutoff48h && !it.isExpired(now) }
        for (prod in recentProducts) {
            val sellerKey = prod.sellerName.trim().lowercase()
            if (sellerKey.isBlank() && prod.sellerContact.isBlank()) continue
            if (ownContact.isNotBlank() && prod.sellerContact.filter { it.isDigit() } == ownContact.filter { it.isDigit() }) continue
            if (ownName.isNotBlank() && ownContact.isBlank() && sellerKey == ownName) continue
            val conn = matcher.match(
                authorId = "",
                authorContact = prod.sellerContact,
                authorName = prod.sellerName,
            ) ?: continue
            if (!ConnectedPublicationMatcher.isWithinPublicationWindow(prod.createdAt, conn.createdAt)) continue

            val notifId = "conn_prod_${prod.id}"
            val cloudNotifId = if (ownDevice.isNotBlank()) "conn_prod_${prod.id}_$ownDevice" else ""
            if (notifStateStore?.isConnectionTargetDismissed(prod.id, prod.id, "conn_prod_") == true) continue
            val alreadyExists = notifDao.getNotificationById(notifId) != null ||
                (cloudNotifId.isNotBlank() && notifDao.getNotificationById(cloudNotifId) != null) ||
                notifDao.getLatestByTargetProductId(prod.id) != null
            if (alreadyExists) continue

            val displaySeller = prod.sellerName.ifBlank { conn.peerName }
            val notif = AppNotificationEntity(
                id = notifId,
                title = "Nova publicação de $displaySeller",
                message = "\"${prod.title}\" no Mercado",
                category = "CONNECTION_POST",
                targetProductId = prod.id,
                openComments = false,
                isRead = false,
                createdAt = maxOf(prod.createdAt, now),
                productId = prod.id,
            )
            if (notifStateStore?.isDismissed(notif) == true) continue
            notifDao.insertNotification(notif)
            created.add(notif)
            onNewNotification?.invoke(notif)
        }

        return created
    }

    // --- PUBLICAÇÕES GUARDADAS (FAVORITOS) ---

    suspend fun toggleSaveItem(
        targetId: String,
        targetType: String,
        title: String,
        subtitle: String = "",
        authorName: String = "",
    ): Boolean {
        val existing = savedPostDao.getById(targetId)
        return if (existing != null) {
            savedPostDao.deleteById(targetId)
            false
        } else {
            val saved = SavedPostEntity(
                targetId = targetId,
                targetType = targetType,
                title = title.take(120),
                subtitle = subtitle.take(180),
                authorName = authorName.take(80),
                savedAt = System.currentTimeMillis(),
            )
            savedPostDao.upsert(saved)
            cloudClient?.takeIf { it.isConfigured }?.upsertSavedPostCloud(saved)
            true
        }
    }

    // --- SUGESTÕES & DENÚNCIAS ---

    suspend fun submitSuggestionOrReport(
        kind: String,
        reason: String,
        details: String = "",
        targetId: String = "",
        targetAuthor: String = "",
    ): FeedbackReportEntity {
        val cleanReason = InputSanitizer.requireSafeText(reason, "Assunto", 120, required = true)
        val cleanDetails = InputSanitizer.sanitizeText(details, 600, allowNewlines = true)
        val profile = sellerProfileDao.getProfileSnapshot()
        val item = FeedbackReportEntity(
            id = "${kind.lowercase().take(4)}_" + UUID.randomUUID().toString().take(10),
            kind = kind,
            targetId = targetId,
            targetAuthor = targetAuthor.take(80),
            reason = cleanReason,
            details = cleanDetails,
            reporterName = profile?.name?.ifBlank { "Visitante Konexão" } ?: "Visitante Konexão",
            reporterContact = profile?.contact.orEmpty(),
            status = "OPEN",
            createdAt = System.currentTimeMillis(),
        )
        feedbackReportDao.upsert(item)
        cloudClient?.takeIf { it.isConfigured }?.upsertFeedbackReportCloud(item)
        return item
    }

    suspend fun resolveFeedbackReport(id: String) {
        feedbackReportDao.updateStatus(id, "RESOLVED")
    }

    // --- CHAT UNIFICADO (PESSOA & COMERCIAL • TEXTO, ÁUDIO AAC & FICHEIROS) ---

    suspend fun openOrCreateTextConversation(
        contextType: String,
        contextTitle: String,
        peerId: String,
        peerName: String,
        peerPhone: String = "",
        peerAvatar: String = "",
        peerAccountType: String = AccountType.PERSON,
        peerBadge: String = "",
        initialSystemHint: String = "",
    ): ChatConversationEntity {
        val profile = sellerProfileDao.getProfileSnapshot()
        if (profile == null || profile.name.isBlank()) {
            throw ChatAuthRequiredException("Entre ou crie a sua conta para iniciar conversas na Konexão.")
        }

        val myDeviceId = profile.deviceId.trim()
        val myPhone = profile.contact.trim()
        val myName = profile.name.trim()
        val myAccountType = if (profile.isStoreAccount()) AccountType.STORE else AccountType.PERSON
        val myBadge = profile.publicRoleBadge()

        val cleanPeerId = peerId.trim()
        val cleanPeerName = peerName.trim().ifBlank { "Contacto Konexão" }
        val cleanPeerPhone = peerPhone.trim()
        val cleanPeerAvatar = peerAvatar.trim()

        if (
            ChatIdentityHelper.isSameParticipant(
                aId = myDeviceId,
                aPhone = myPhone,
                aName = myName,
                bId = cleanPeerId,
                bPhone = cleanPeerPhone,
                bName = cleanPeerName,
            )
        ) {
            throw IllegalStateException("Não é possível iniciar uma conversa consigo mesmo.")
        }

        // Enriquecer identidade com Conexões locais se existir correspondência
        val allConnections = connectionDao.getAllSnapshot()
        val matchedConn = allConnections.firstOrNull { conn ->
            val connPeerId = ConnectedPublicationMatcher.extractPeerDeviceId(conn.id, myDeviceId).orEmpty()
            ChatIdentityHelper.isSameParticipant(
                aId = connPeerId,
                aPhone = conn.peerPhone,
                aName = conn.peerName,
                bId = cleanPeerId,
                bPhone = cleanPeerPhone,
                bName = cleanPeerName,
            )
        }
        var resolvedPeerId = cleanPeerId.ifBlank {
            matchedConn?.let { ConnectedPublicationMatcher.extractPeerDeviceId(it.id, myDeviceId) }.orEmpty()
        }
        var resolvedPeerPhone = cleanPeerPhone.ifBlank { matchedConn?.peerPhone.orEmpty() }
        var resolvedPeerName = cleanPeerName
        var resolvedPeerAvatar = cleanPeerAvatar
        var resolvedPeerAccountType = peerAccountType
        var resolvedPeerBadgeRaw = peerBadge.ifBlank { matchedConn?.peerBadge.orEmpty() }

        val cloud = cloudClient?.takeIf { it.isConfigured }
        if (cloud != null && (resolvedPeerPhone.isBlank() || resolvedPeerAvatar.isBlank() || resolvedPeerId.isBlank() || resolvedPeerName == "Contacto Konexão")) {
            val remotePeer = resolveCloudSellerProfile(
                cloud = cloud,
                peerId = resolvedPeerId,
                peerPhone = resolvedPeerPhone,
                myDeviceId = myDeviceId,
                myPhone = myPhone,
                myName = myName,
            )
            if (remotePeer != null) {
                resolvedPeerId = resolvedPeerId.ifBlank { remotePeer.deviceId.trim() }
                resolvedPeerPhone = resolvedPeerPhone.ifBlank { remotePeer.contact.trim() }
                if (resolvedPeerName == "Contacto Konexão" && remotePeer.name.isNotBlank()) {
                    resolvedPeerName = remotePeer.name.trim()
                }
                resolvedPeerAvatar = resolvedPeerAvatar.ifBlank { remotePeer.avatarPath.trim() }
                if (remotePeer.isStoreAccount()) {
                    resolvedPeerAccountType = AccountType.STORE
                }
                if (resolvedPeerBadgeRaw.isBlank()) {
                    resolvedPeerBadgeRaw = remotePeer.publicRoleBadge()
                }
            }
        }
        if (cloud != null && resolvedPeerAvatar.isNotBlank()) {
            runCatching { cloud.ensureAvatarCached(resolvedPeerAvatar) }
        }

        val resolvedPeerBadge = ChatIdentityHelper.resolveBadgeLabel(
            rawBadge = resolvedPeerBadgeRaw,
            accountType = resolvedPeerAccountType,
        )
        resolvedPeerAccountType = if (
            ChatIdentityHelper.isCommercialAccount(resolvedPeerAccountType, resolvedPeerBadge) ||
            ChatContextType.isCommercial(contextType)
        ) {
            AccountType.STORE
        } else {
            AccountType.PERSON
        }
        val normalizedContextType = if (resolvedPeerAccountType == AccountType.STORE) {
            ChatContextType.COMMERCIAL
        } else {
            ChatContextType.PERSONAL
        }
        val normalizedTopic = contextTitle.trim()
            .takeIf { it.isNotBlank() && !it.equals("Konexão Direta", ignoreCase = true) }
            .orEmpty()

        val symmetricId = ChatIdentityHelper.buildSymmetricConversationId(
            myDeviceId = myDeviceId,
            myPhone = myPhone,
            myName = myName,
            peerId = resolvedPeerId,
            peerPhone = resolvedPeerPhone,
            peerName = resolvedPeerName,
        )

        // Procurar conversa já existente com a mesma pessoa (incluindo IDs legados)
        val allConvs = chatDao.getAllConversationsSnapshot()
        val existing = allConvs.firstOrNull { conv ->
            conv.id == symmetricId ||
                ChatIdentityHelper.isSameParticipant(
                    aId = conv.peerId,
                    aPhone = conv.peerPhone,
                    aName = conv.peerName,
                    bId = resolvedPeerId,
                    bPhone = resolvedPeerPhone,
                    bName = resolvedPeerName,
                )
        }

        if (existing != null) {
            markConversationRead(existing.id)
            val existingPeerIsMe = ChatIdentityHelper.isSameParticipant(
                myDeviceId, myPhone, myName,
                existing.peerId, existing.peerPhone, existing.peerName,
            )
            val updatedExisting = existing.copy(
                contextType = if (normalizedContextType == ChatContextType.COMMERCIAL) {
                    ChatContextType.COMMERCIAL
                } else {
                    existing.contextType
                },
                contextTitle = normalizedTopic.ifBlank { existing.contextTitle },
                peerId = if (existingPeerIsMe) resolvedPeerId else existing.peerId.ifBlank { resolvedPeerId },
                peerName = if (existingPeerIsMe || existing.peerName == "Contacto Konexão") resolvedPeerName else existing.peerName,
                peerPhone = if (existingPeerIsMe) resolvedPeerPhone else existing.peerPhone.ifBlank { resolvedPeerPhone },
                peerAvatar = if (existingPeerIsMe) resolvedPeerAvatar else existing.peerAvatar.ifBlank { resolvedPeerAvatar },
                peerAccountType = if (resolvedPeerAccountType == AccountType.STORE) AccountType.STORE else existing.peerAccountType,
                peerBadge = resolvedPeerBadge.ifBlank { existing.peerBadge },
                initiatorId = myDeviceId,
                initiatorName = myName,
                initiatorPhone = myPhone,
                initiatorAccountType = myAccountType,
                initiatorBadge = myBadge,
                unreadCount = 0,
            )
            if (updatedExisting != existing) {
                chatDao.upsertConversation(updatedExisting)
                cloud?.upsertConversationCloud(updatedExisting)
            }
            return updatedExisting
        }

        val now = System.currentTimeMillis()
        val conv = ChatConversationEntity(
            id = symmetricId,
            contextType = normalizedContextType,
            contextTitle = normalizedTopic,
            peerId = resolvedPeerId,
            peerName = resolvedPeerName,
            peerPhone = resolvedPeerPhone,
            peerAvatar = resolvedPeerAvatar,
            peerAccountType = resolvedPeerAccountType,
            peerBadge = resolvedPeerBadge,
            initiatorId = myDeviceId,
            initiatorName = myName,
            initiatorPhone = myPhone,
            initiatorAccountType = myAccountType,
            initiatorBadge = myBadge,
            lastMessageText = initialSystemHint.ifBlank {
                if (normalizedTopic.isNotBlank()) "Sobre: $normalizedTopic" else "Conversa iniciada"
            },
            lastMessageAt = now,
            unreadCount = 0,
            isFavorite = false,
        )
        chatDao.upsertConversation(conv)
        cloud?.upsertConversationCloud(conv)
        return conv
    }

    private suspend fun resolveCloudSellerProfile(
        cloud: SupabaseCloudClient,
        peerId: String,
        peerPhone: String,
        myDeviceId: String,
        myPhone: String,
        myName: String,
    ): SellerProfileEntity? {
        val cleanId = peerId.trim()
        val byId = if (cleanId.isNotBlank() && !cleanId.startsWith("creq__")) {
            cloud.fetchSellerProfileCloud(cleanId).getOrNull()
        } else {
            null
        }
        val candidate = byId ?: peerPhone.trim().takeIf { it.isNotBlank() }?.let {
            cloud.fetchSellerByContact(it).getOrNull()
        } ?: return null
        val isSelf = ChatIdentityHelper.isSameParticipant(
            myDeviceId, myPhone, myName,
            candidate.deviceId, candidate.contact, candidate.name,
        )
        return if (isSelf) null else candidate
    }

    suspend fun enrichConversationPeer(conversationId: String) {
        if (conversationId.isBlank()) return
        val conv = chatDao.getConversationById(conversationId) ?: return
        val cloud = cloudClient?.takeIf { it.isConfigured } ?: return
        val profile = sellerProfileDao.getProfileSnapshot()
        val myDeviceId = profile?.deviceId?.trim().orEmpty()
        val myPhone = profile?.contact?.trim().orEmpty()
        val myName = profile?.name?.trim().orEmpty()

        val peerIsMe = ChatIdentityHelper.isSameParticipant(
            myDeviceId, myPhone, myName,
            conv.peerId, conv.peerPhone, conv.peerName,
        )
        val needsEnrichment = peerIsMe ||
            conv.peerName.isBlank() ||
            conv.peerName == "Contacto Konexão" ||
            conv.peerPhone.isBlank() ||
            conv.peerAvatar.isBlank()
        if (!needsEnrichment) {
            if (conv.peerAvatar.isNotBlank()) {
                runCatching { cloud.ensureAvatarCached(conv.peerAvatar) }
            }
            return
        }

        var candidatePeerId = if (peerIsMe) "" else conv.peerId
        var candidatePeerPhone = if (peerIsMe) "" else conv.peerPhone
        if (candidatePeerId.isBlank()) {
            val msgs = chatDao.getMessagesSnapshot(conversationId)
            val otherMsg = msgs.firstOrNull { msg ->
                !ChatIdentityHelper.isSameParticipant(myDeviceId, myPhone, myName, msg.senderId, "", msg.senderName)
            }
            if (otherMsg != null) {
                candidatePeerId = otherMsg.senderId
            }
        }
        val remotePeer = resolveCloudSellerProfile(
            cloud = cloud,
            peerId = candidatePeerId,
            peerPhone = candidatePeerPhone,
            myDeviceId = myDeviceId,
            myPhone = myPhone,
            myName = myName,
        ) ?: return

        if (remotePeer.avatarPath.isNotBlank()) {
            runCatching { cloud.ensureAvatarCached(remotePeer.avatarPath) }
        }
        val updated = conv.copy(
            peerId = if (peerIsMe) remotePeer.deviceId else conv.peerId.ifBlank { remotePeer.deviceId },
            peerName = if (peerIsMe || conv.peerName == "Contacto Konexão" || conv.peerName.isBlank()) {
                remotePeer.name.ifBlank { conv.peerName }
            } else {
                conv.peerName
            },
            peerPhone = if (peerIsMe) remotePeer.contact else conv.peerPhone.ifBlank { remotePeer.contact },
            peerAvatar = if (peerIsMe) remotePeer.avatarPath else conv.peerAvatar.ifBlank { remotePeer.avatarPath },
            peerAccountType = if (remotePeer.isStoreAccount()) AccountType.STORE else conv.peerAccountType,
            peerBadge = conv.peerBadge.ifBlank { remotePeer.publicRoleBadge() },
        )
        if (updated != conv) {
            chatDao.upsertConversation(updated)
        }
    }

    suspend fun markConversationRead(conversationId: String) {
        chatDao.markConversationRead(conversationId)
        val profile = sellerProfileDao.getProfileSnapshot()
        val myDeviceId = profile?.deviceId?.trim().orEmpty()
        val msgs = chatDao.getMessagesSnapshot(conversationId)
        val incomingUnread = msgs.filter { msg ->
            msg.senderId != myDeviceId && msg.deliveryStatus != MessageDeliveryStatus.READ
        }
        if (incomingUnread.isNotEmpty()) {
            val bySender = incomingUnread.groupBy { it.senderId }
            bySender.forEach { (senderId, senderMsgs) ->
                val maxTs = senderMsgs.maxOfOrNull { it.createdAt } ?: return@forEach
                chatDao.markOutgoingMessagesStatus(conversationId, senderId, maxTs, MessageDeliveryStatus.READ)
                cloudClient?.takeIf { it.isConfigured }?.updateMessagesDeliveryStatusCloud(
                    conversationId = conversationId,
                    senderId = senderId,
                    upToCreatedAt = maxTs,
                    newStatus = MessageDeliveryStatus.READ,
                )
            }
        }
    }

    suspend fun toggleConversationFavorite(conv: ChatConversationEntity) {
        chatDao.updateFavorite(conv.id, !conv.isFavorite)
    }

    suspend fun sendTextMessage(
        conversation: ChatConversationEntity,
        rawText: String,
        senderId: String,
        senderName: String,
        replyTo: ChatMessageEntity? = null,
    ): ChatMessageEntity {
        val cleanText = InputSanitizer.requireSafeText(rawText, "Mensagem", 600, required = true, allowNewlines = true)
        val previewText = ChatAttachmentCodec.friendlyPreviewText(cleanText)
        val replyPreview = replyTo?.text?.let { ChatAttachmentCodec.friendlyPreviewText(it) }?.take(120).orEmpty()
        val now = System.currentTimeMillis()
        val hasCloud = cloudClient?.isConfigured == true
        val initialStatus = if (hasCloud) MessageDeliveryStatus.SENDING else MessageDeliveryStatus.SENT
        val msg = ChatMessageEntity(
            id = "msg_" + UUID.randomUUID().toString().take(12),
            conversationId = conversation.id,
            senderId = senderId,
            senderName = senderName.ifBlank { "Eu" },
            text = cleanText,
            replyToText = replyPreview,
            replyToSender = replyTo?.senderName.orEmpty(),
            isEdited = false,
            deliveryStatus = initialStatus,
            createdAt = now,
        )
        chatDao.upsertMessage(msg)

        val profile = sellerProfileDao.getProfileSnapshot()
        val myDeviceId = profile?.deviceId?.trim().orEmpty().ifBlank { senderId }
        val myPhone = profile?.contact?.trim().orEmpty()
        val myName = profile?.name?.trim().orEmpty().ifBlank { senderName.ifBlank { "Eu" } }
        val myAccountType = if (profile?.isStoreAccount() == true) AccountType.STORE else AccountType.PERSON
        val myBadge = profile?.publicRoleBadge().orEmpty()

        val isConvPeerMe = ChatIdentityHelper.isSameParticipant(
            myDeviceId, myPhone, myName,
            conversation.peerId, conversation.peerPhone, conversation.peerName,
        )
        val isConvInitMe = ChatIdentityHelper.isSameParticipant(
            myDeviceId, myPhone, myName,
            conversation.initiatorId, conversation.initiatorPhone, conversation.initiatorName,
        )
        val flipFromInitiator = isConvPeerMe && !isConvInitMe
        val updatedConv = conversation.copy(
            peerId = if (flipFromInitiator) conversation.initiatorId else conversation.peerId,
            peerName = if (flipFromInitiator) {
                conversation.initiatorName.ifBlank { conversation.peerName }
            } else {
                conversation.peerName
            },
            peerPhone = if (flipFromInitiator) conversation.initiatorPhone else conversation.peerPhone,
            peerAccountType = if (flipFromInitiator) {
                conversation.initiatorAccountType
            } else {
                conversation.peerAccountType
            },
            peerBadge = if (flipFromInitiator) conversation.initiatorBadge else conversation.peerBadge,
            initiatorId = myDeviceId,
            initiatorName = myName,
            initiatorPhone = myPhone,
            initiatorAccountType = myAccountType,
            initiatorBadge = myBadge,
            lastMessageText = previewText,
            lastMessageAt = now,
            unreadCount = 0,
        )
        chatDao.upsertConversation(updatedConv)

        if (hasCloud) {
            val cloud = cloudClient!!
            cloud.upsertConversationCloud(updatedConv)
            val sentMsg = msg.copy(deliveryStatus = MessageDeliveryStatus.SENT)
            val cloudResult = cloud.upsertTextMessageCloud(sentMsg)
            if (cloudResult.isSuccess) {
                chatDao.updateMessageDeliveryStatus(msg.id, MessageDeliveryStatus.SENT)
                return sentMsg
            }
        }
        return msg
    }

    suspend fun editTextMessage(message: ChatMessageEntity, newText: String) {
        val clean = InputSanitizer.requireSafeText(newText, "Mensagem", 600, required = true, allowNewlines = true)
        val previewText = ChatAttachmentCodec.friendlyPreviewText(clean)
        chatDao.editMessage(message.id, clean)
        val conv = chatDao.getConversationById(message.conversationId)
        if (conv != null) {
            chatDao.upsertConversation(conv.copy(lastMessageText = previewText))
        }
        cloudClient?.takeIf { it.isConfigured }?.upsertTextMessageCloud(message.copy(text = clean, isEdited = true))
    }

    suspend fun deleteTextMessage(message: ChatMessageEntity) {
        chatDao.deleteMessage(message.id)
        cloudClient?.takeIf { it.isConfigured }?.deleteMessageCloud(message.id)
    }

    suspend fun deleteConversation(conversationId: String) {
        chatDao.deleteMessagesForConversation(conversationId)
        chatDao.deleteConversation(conversationId)
        cloudClient?.takeIf { it.isConfigured }?.deleteConversationCloud(conversationId)
    }

    suspend fun syncConversationsAndMessagesFromCloud(activeConversationId: String? = null) {
        val cloud = cloudClient?.takeIf { it.isConfigured } ?: return
        val profile = sellerProfileDao.getProfileSnapshot()
        val myDeviceId = profile?.deviceId?.trim().orEmpty()
        val myPhoneKey = ChatIdentityHelper.normalizePhoneKey(profile?.contact.orEmpty())
        val myName = profile?.name?.trim().orEmpty()
        val myCanonicalKey = ChatIdentityHelper.canonicalParticipantKey(myDeviceId, myPhoneKey, myName)
        val accepted = connectionDao.getAllSnapshot().filter { it.status == ConnectionStatus.ACCEPTED }
        val peerIds = accepted.mapNotNull { ConnectedPublicationMatcher.extractPeerDeviceId(it.id, myDeviceId) }.toSet()
        val peerPhones = accepted.map { ChatIdentityHelper.normalizePhoneKey(it.peerPhone) }.filter { it.length >= 6 }.toSet()
        val peerNames = accepted.map { it.peerName.trim().lowercase() }.filter { it.isNotBlank() }.toSet()

        cloud.fetchConversationsCloud().onSuccess { remoteConvs ->
            val updatedIds = linkedSetOf<String>()
            val sellerCache = mutableMapOf<String, SellerProfileEntity?>()
            suspend fun cachedSellerLookup(peerId: String, peerPhone: String): SellerProfileEntity? {
                val key = peerId.trim().ifBlank { peerPhone.trim() }
                if (key.isBlank()) return null
                if (sellerCache.containsKey(key)) return sellerCache[key]
                val fetched = resolveCloudSellerProfile(
                    cloud = cloud,
                    peerId = peerId,
                    peerPhone = peerPhone,
                    myDeviceId = myDeviceId,
                    myPhone = myPhoneKey,
                    myName = myName,
                )
                sellerCache[key] = fetched
                return fetched
            }

            for (rc in remoteConvs) {
                val local = chatDao.getConversationById(rc.id)
                val peerPhoneKey = ChatIdentityHelper.normalizePhoneKey(rc.peerPhone)
                val initPhoneKey = ChatIdentityHelper.normalizePhoneKey(rc.initiatorPhone)

                val isPeerMe = ChatIdentityHelper.isSameParticipant(
                    aId = myDeviceId,
                    aPhone = myPhoneKey,
                    aName = myName,
                    bId = rc.peerId,
                    bPhone = peerPhoneKey,
                    bName = rc.peerName,
                )
                val isInitiatorMe = rc.initiatorId.isNotBlank() && ChatIdentityHelper.isSameParticipant(
                    aId = myDeviceId,
                    aPhone = myPhoneKey,
                    aName = myName,
                    bId = rc.initiatorId,
                    bPhone = initPhoneKey,
                    bName = rc.initiatorName,
                )

                val belongsToUser = local != null ||
                    isPeerMe ||
                    isInitiatorMe ||
                    (myDeviceId.isNotBlank() && rc.id.contains(myDeviceId, ignoreCase = true)) ||
                    rc.id.contains(myCanonicalKey, ignoreCase = true) ||
                    (rc.peerId.isNotBlank() && rc.peerId in peerIds) ||
                    (peerPhoneKey.length >= 6 && peerPhoneKey in peerPhones) ||
                    rc.peerName.trim().lowercase() in peerNames
                if (!belongsToUser) continue

                val hasNewRemoteMsg = local != null && rc.lastMessageAt > local.lastMessageAt &&
                    rc.id != activeConversationId
                val nextUnread = when {
                    rc.id == activeConversationId -> 0
                    local == null -> 1
                    hasNewRemoteMsg -> local.unreadCount + 1
                    else -> local.unreadCount
                }

                // Se fui o destinatário desta conversa na nuvem (isPeerMe && !isInitiatorMe),
                // inverter a perspetiva para mostrar sempre os dados do remetente (outro participante).
                // Se um registo legado colapsou peer==initiator==eu, preservar os dados válidos locais se existirem.
                var displayPeerId: String
                var displayPeerName: String
                var displayPeerPhone: String
                var displayPeerAvatar: String
                var displayPeerAccountType: String
                var displayPeerBadge: String
                if (isPeerMe && !isInitiatorMe) {
                    displayPeerId = rc.initiatorId.ifBlank { local?.peerId.orEmpty() }
                    displayPeerName = rc.initiatorName.ifBlank { local?.peerName.orEmpty() }.ifBlank { "Contacto Konexão" }
                    displayPeerPhone = rc.initiatorPhone.ifBlank { local?.peerPhone.orEmpty() }
                    displayPeerAvatar = local?.peerAvatar.orEmpty()
                    displayPeerAccountType = if (rc.initiatorName.isNotBlank()) rc.initiatorAccountType else local?.peerAccountType ?: AccountType.PERSON
                    displayPeerBadge = rc.initiatorBadge.ifBlank { local?.peerBadge.orEmpty() }
                } else if (isPeerMe && isInitiatorMe && local != null && !ChatIdentityHelper.isSameParticipant(
                        myDeviceId, myPhoneKey, myName,
                        local.peerId, local.peerPhone, local.peerName,
                    )
                ) {
                    displayPeerId = local.peerId
                    displayPeerName = local.peerName.ifBlank { "Contacto Konexão" }
                    displayPeerPhone = local.peerPhone
                    displayPeerAvatar = local.peerAvatar
                    displayPeerAccountType = local.peerAccountType
                    displayPeerBadge = local.peerBadge
                } else {
                    displayPeerId = rc.peerId.ifBlank { local?.peerId.orEmpty() }
                    displayPeerName = rc.peerName.ifBlank { local?.peerName.orEmpty() }.ifBlank { "Contacto Konexão" }
                    displayPeerPhone = rc.peerPhone.ifBlank { local?.peerPhone.orEmpty() }
                    displayPeerAvatar = rc.peerAvatar.ifBlank { local?.peerAvatar.orEmpty() }
                    displayPeerAccountType = if (rc.peerAccountType == AccountType.STORE || local?.peerAccountType == AccountType.STORE) {
                        AccountType.STORE
                    } else {
                        rc.peerAccountType
                    }
                    displayPeerBadge = rc.peerBadge.ifBlank { local?.peerBadge.orEmpty() }
                }

                // Se displayPeerAvatar ou telefone estiver em falta, enriquecer pelo perfil na nuvem
                if (displayPeerAvatar.isBlank() || displayPeerPhone.isBlank() || displayPeerName == "Contacto Konexão") {
                    val seller = cachedSellerLookup(displayPeerId, displayPeerPhone)
                    if (seller != null) {
                        displayPeerId = displayPeerId.ifBlank { seller.deviceId }
                        if (displayPeerName == "Contacto Konexão" && seller.name.isNotBlank()) {
                            displayPeerName = seller.name
                        }
                        displayPeerPhone = displayPeerPhone.ifBlank { seller.contact }
                        displayPeerAvatar = displayPeerAvatar.ifBlank { seller.avatarPath }
                        if (seller.isStoreAccount()) displayPeerAccountType = AccountType.STORE
                        displayPeerBadge = displayPeerBadge.ifBlank { seller.publicRoleBadge() }
                    }
                }
                if (displayPeerAvatar.isNotBlank()) {
                    runCatching { cloud.ensureAvatarCached(displayPeerAvatar) }
                }

                val normalizedContext = if (
                    displayPeerAccountType == AccountType.STORE ||
                    ChatContextType.isCommercial(rc.contextType)
                ) {
                    ChatContextType.COMMERCIAL
                } else {
                    ChatContextType.PERSONAL
                }

                chatDao.upsertConversation(
                    rc.copy(
                        contextType = normalizedContext,
                        peerId = displayPeerId,
                        peerName = displayPeerName,
                        peerPhone = displayPeerPhone,
                        peerAvatar = displayPeerAvatar,
                        peerAccountType = displayPeerAccountType,
                        peerBadge = displayPeerBadge,
                        lastMessageText = ChatAttachmentCodec.friendlyPreviewText(rc.lastMessageText),
                        unreadCount = nextUnread,
                        isFavorite = local?.isFavorite ?: false,
                    ),
                )
                if (local == null || rc.lastMessageAt > local.lastMessageAt || rc.id == activeConversationId) {
                    updatedIds.add(rc.id)
                }
            }
            if (!activeConversationId.isNullOrBlank()) {
                updatedIds.add(activeConversationId)
            }
            for (convId in updatedIds.take(10)) {
                cloud.fetchMessagesForConversationCloud(convId).onSuccess { remoteMsgs ->
                    if (remoteMsgs.isEmpty()) return@onSuccess
                    val existingLocal = chatDao.getMessagesSnapshot(convId).associateBy { it.id }
                    val latestPeerMsgTs = remoteMsgs
                        .filter { msg -> msg.senderId != myDeviceId && msg.senderId.isNotBlank() }
                        .maxOfOrNull { it.createdAt } ?: 0L

                    val merged = remoteMsgs.map { remote ->
                        val localMsg = existingLocal[remote.id]
                        var bestStatus = MessageDeliveryStatus.maxOfStatus(
                            localMsg?.deliveryStatus ?: MessageDeliveryStatus.SENT,
                            remote.deliveryStatus,
                        )
                        // Se o destinatário já respondeu depois desta mensagem minha, ela foi lida
                        if (remote.senderId == myDeviceId && latestPeerMsgTs >= remote.createdAt && latestPeerMsgTs > 0L) {
                            bestStatus = MessageDeliveryStatus.READ
                        }
                        remote.copy(deliveryStatus = bestStatus)
                    }
                    chatDao.upsertMessages(merged)

                    // Se a conversa tinha um peer provisório ou colapsado, corrigir com base no outro remetente e perfil
                    val firstPeerMsg = merged.firstOrNull { msg ->
                        !ChatIdentityHelper.isSameParticipant(myDeviceId, myPhoneKey, myName, msg.senderId, "", msg.senderName) &&
                            msg.senderName.isNotBlank() && msg.senderName != "Eu"
                    }
                    if (firstPeerMsg != null) {
                        val conv = chatDao.getConversationById(convId)
                        val convPeerIsMe = conv != null && ChatIdentityHelper.isSameParticipant(
                            myDeviceId, myPhoneKey, myName, conv.peerId, conv.peerPhone, conv.peerName,
                        )
                        if (conv != null && (convPeerIsMe || conv.peerName == "Contacto Konexão" || conv.peerPhone.isBlank() || conv.peerAvatar.isBlank())) {
                            val seller = cachedSellerLookup(
                                firstPeerMsg.senderId.ifBlank { if (convPeerIsMe) "" else conv.peerId },
                                if (convPeerIsMe) "" else conv.peerPhone,
                            )
                            val repaired = conv.copy(
                                peerId = if (convPeerIsMe) {
                                    seller?.deviceId?.ifBlank { firstPeerMsg.senderId } ?: firstPeerMsg.senderId
                                } else {
                                    conv.peerId.ifBlank { seller?.deviceId.orEmpty().ifBlank { firstPeerMsg.senderId } }
                                },
                                peerName = if (convPeerIsMe || conv.peerName == "Contacto Konexão") {
                                    seller?.name?.ifBlank { firstPeerMsg.senderName } ?: firstPeerMsg.senderName
                                } else {
                                    conv.peerName
                                },
                                peerPhone = if (convPeerIsMe) {
                                    seller?.contact.orEmpty()
                                } else {
                                    conv.peerPhone.ifBlank { seller?.contact.orEmpty() }
                                },
                                peerAvatar = if (convPeerIsMe) {
                                    seller?.avatarPath.orEmpty()
                                } else {
                                    conv.peerAvatar.ifBlank { seller?.avatarPath.orEmpty() }
                                },
                                peerAccountType = if (seller?.isStoreAccount() == true) AccountType.STORE else conv.peerAccountType,
                                peerBadge = conv.peerBadge.ifBlank { seller?.publicRoleBadge().orEmpty() },
                            )
                            if (repaired != conv) {
                                chatDao.upsertConversation(repaired)
                            }
                        }
                    }

                    // Enviar recibos de entrega (DELIVERED) ou leitura (READ) para mensagens recebidas
                    val targetReceiptStatus = if (convId == activeConversationId) {
                        MessageDeliveryStatus.READ
                    } else {
                        MessageDeliveryStatus.DELIVERED
                    }
                    merged
                        .filter { msg ->
                            msg.senderId != myDeviceId &&
                                msg.senderId.isNotBlank() &&
                                MessageDeliveryStatus.rank(msg.deliveryStatus) < MessageDeliveryStatus.rank(targetReceiptStatus)
                        }
                        .groupBy { it.senderId }
                        .forEach { (senderId, senderMsgs) ->
                            val maxTs = senderMsgs.maxOfOrNull { it.createdAt } ?: return@forEach
                            chatDao.markOutgoingMessagesStatus(convId, senderId, maxTs, targetReceiptStatus)
                            cloud.updateMessagesDeliveryStatusCloud(convId, senderId, maxTs, targetReceiptStatus)
                        }
                }
            }
        }
    }

    // --- SEED AGENTS ADMIN ACTIONS ---

    suspend fun updateSeedAgentConfig(agent: SeedAgentConfigEntity) {
        val updated = agent.copy(updatedAt = System.currentTimeMillis())
        seedAgentDao.upsert(updated)
        cloudClient?.takeIf { it.isConfigured }?.upsertSeedAgentConfigCloud(updated)
    }

    suspend fun triggerSeedAgentPost(
        agentId: String,
        topic: String,
        category: String,
    ): GeneratedAgentPost {
        ensureSeedDataInitialized()
        val agent = seedAgentDao.getById(agentId)
            ?: seedAgentsService.defaultAgents().firstOrNull { it.id == agentId }
            ?: seedAgentsService.defaultAgents().first()

        val generated = seedAgentsService.generatePostForAgent(agent, topic, category)
        val now = System.currentTimeMillis()
        val post = generated.persistedPost?.copy(
            title = generated.persistedPost.title.take(InputSanitizer.MAX_PRODUCT_TITLE),
            expiresAt = if (generated.persistedPost.expiresAt > 0L) {
                generated.persistedPost.expiresAt
            } else {
                generated.persistedPost.createdAt + SeedAgentsService.AGENT_POST_DURATION_MS
            },
        ) ?: SocialFeedPostEntity(
            id = "seed_gen_" + UUID.randomUUID().toString().take(10),
            feedType = generated.feedType,
            emotionalCategory = generated.emotionalCategory,
            title = generated.title.take(InputSanitizer.MAX_PRODUCT_TITLE),
            description = generated.description,
            authorId = agent.id,
            authorName = agent.fullName,
            authorLocation = if (generated.feedType == FeedType.MUNDO) "Luanda / Global" else "Luanda, AO",
            authorBadge = agent.badge,
            isSeed = true,
            likesCount = 0,
            userLiked = false,
            commentsCount = 0,
            authorConnectionsCount = 280 + ((agent.id.hashCode() and 0x7FFFFFFF) % 120),
            createdAt = now,
            expiresAt = now + SeedAgentsService.AGENT_POST_DURATION_MS,
        )
        feedPostDao.upsert(post)
        val updatedAgent = agent.copy(postsCount = agent.postsCount + 1, updatedAt = now)
        seedAgentDao.upsert(updatedAgent)
        cloudClient?.takeIf { it.isConfigured }?.let { cloud ->
            if (generated.persistedPost == null) {
                cloud.upsertSocialFeedPostCloud(post)
            }
            cloud.upsertSeedAgentConfigCloud(updatedAgent)
        }
        notifyForNewConnectedPublications(now)
        return generated
    }

    suspend fun publishDueAgentSlotsViaCloud(): Result<Int> {
        val cloud = cloudClient?.takeIf { it.isConfigured }
            ?: return Result.failure(IllegalStateException("Supabase não configurado."))
        lastEdgeDueSlotsSyncAt = System.currentTimeMillis()
        return cloud.invokePublishDueAgentSlotsCloud().map { posts ->
            if (posts.isNotEmpty()) {
                feedPostDao.upsertAll(posts)
            }
            posts.size
        }
    }

    suspend fun sweepExpiredSocialAndSponsors(now: Long = System.currentTimeMillis()): Int {
        val deactivatedSponsors = feedPostDao.deactivateExpiredSponsors(now)
        val deletedPosts = feedPostDao.deleteExpiredSocialPosts(now)
        return deactivatedSponsors + deletedPosts
    }

    suspend fun testAllAiModels(): List<AiModelTestResult> =
        seedAgentsService.testAllAiModels()
}

object ConnectedPublicationMatcher {
    private const val GRACE_WINDOW_MS = 3_600_000L // 1h tolerância para fuso horário/sincronização

    fun extractPeerDeviceId(connectionId: String, ownDeviceId: String): String? {
        if (!connectionId.startsWith("creq__")) return null
        val parts = connectionId.split("__")
        if (parts.size < 3) return null
        val requester = parts[1].trim()
        val target = parts[2].trim()
        return when {
            ownDeviceId.isNotBlank() && requester == ownDeviceId && target.isNotBlank() -> target
            ownDeviceId.isNotBlank() && target == ownDeviceId && requester.isNotBlank() -> requester
            else -> target.ifBlank { requester }.takeIf { it.isNotBlank() && it != ownDeviceId }
        }
    }

    fun isWithinPublicationWindow(postCreatedAt: Long, connectionCreatedAt: Long): Boolean {
        if (connectionCreatedAt <= 0L) return true
        return postCreatedAt >= (connectionCreatedAt - GRACE_WINDOW_MS)
    }

    class Index(
        acceptedConnections: List<UserConnectionEntity>,
        ownDeviceId: String,
    ) {
        private val byDeviceId = linkedMapOf<String, UserConnectionEntity>()
        private val byPhoneDigits = linkedMapOf<String, UserConnectionEntity>()
        private val byNameLower = linkedMapOf<String, UserConnectionEntity>()

        private fun normalizePhoneKey(raw: String): String {
            val digits = raw.filter { it.isDigit() }
            return if (digits.length >= 9) digits.takeLast(9) else digits
        }

        init {
            for (conn in acceptedConnections) {
                if (conn.status != ConnectionStatus.ACCEPTED) continue
                extractPeerDeviceId(conn.id, ownDeviceId)?.let { devId ->
                    byDeviceId.putIfAbsent(devId, conn)
                }
                val phoneKey = normalizePhoneKey(conn.peerPhone)
                if (phoneKey.length >= 6) {
                    byPhoneDigits.putIfAbsent(phoneKey, conn)
                }
                val nameKey = conn.peerName.trim().lowercase()
                if (nameKey.isNotBlank()) {
                    byNameLower.putIfAbsent(nameKey, conn)
                }
            }
        }

        fun match(
            authorId: String,
            authorContact: String,
            authorName: String,
        ): UserConnectionEntity? {
            val cleanId = authorId.trim()
            if (cleanId.isNotBlank()) {
                byDeviceId[cleanId]?.let { return it }
            }
            val contactKey = normalizePhoneKey(authorContact)
            if (contactKey.length >= 6) {
                byPhoneDigits[contactKey]?.let { return it }
            }
            val cleanName = authorName.trim().lowercase()
            if (cleanName.isNotBlank()) {
                byNameLower[cleanName]?.let { return it }
            }
            return null
        }
    }
}

class ChatAuthRequiredException(message: String) : IllegalStateException(message)

object ChatIdentityHelper {
    fun normalizePhoneKey(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return if (digits.length >= 9) digits.takeLast(9) else digits
    }

    fun canonicalParticipantKey(
        deviceId: String,
        phone: String,
        name: String,
    ): String {
        val cleanId = deviceId.trim()
        if (cleanId.isNotBlank() && !cleanId.startsWith("creq__")) {
            val safeId = cleanId.lowercase().filter { it.isLetterOrDigit() || it == '_' }.take(24)
            if (safeId.isNotBlank()) return "id_$safeId"
        }
        val phoneKey = normalizePhoneKey(phone)
        if (phoneKey.length >= 6) return "ph_$phoneKey"
        val safeName = name.trim().lowercase().filter { it.isLetterOrDigit() }.take(20).ifBlank { "user" }
        return "nm_$safeName"
    }

    fun buildSymmetricConversationId(
        myDeviceId: String,
        myPhone: String,
        myName: String,
        peerId: String,
        peerPhone: String,
        peerName: String,
    ): String {
        val k1 = canonicalParticipantKey(myDeviceId, myPhone, myName)
        val k2 = canonicalParticipantKey(peerId, peerPhone, peerName)
        val sorted = listOf(k1, k2).sorted()
        return "chat_v2_${sorted[0]}__${sorted[1]}"
    }

    fun isCommercialAccount(accountType: String, badge: String): Boolean =
        accountType == AccountType.STORE ||
            badge.contains("Empresa", ignoreCase = true) ||
            badge.contains("Loja", ignoreCase = true)

    fun resolveBadgeLabel(rawBadge: String, accountType: String): String {
        val trimmed = rawBadge.trim()
        if (trimmed.isNotBlank()) return trimmed
        return if (accountType == AccountType.STORE) "Loja Oficial" else ""
    }

    fun isSameParticipant(
        aId: String,
        aPhone: String,
        aName: String,
        bId: String,
        bPhone: String,
        bName: String,
    ): Boolean {
        val cleanAId = aId.trim()
        val cleanBId = bId.trim()
        if (cleanAId.isNotBlank() && cleanBId.isNotBlank() &&
            !cleanAId.startsWith("creq__") && !cleanBId.startsWith("creq__") &&
            cleanAId == cleanBId
        ) {
            return true
        }
        val phoneA = normalizePhoneKey(aPhone)
        val phoneB = normalizePhoneKey(bPhone)
        if (phoneA.length >= 6 && phoneB.length >= 6 && phoneA == phoneB) {
            return true
        }
        val nameA = aName.trim().lowercase()
        val nameB = bName.trim().lowercase()
        return nameA.isNotBlank() && nameB.isNotBlank() && nameA == nameB &&
            (cleanAId.isBlank() || cleanBId.isBlank()) &&
            (phoneA.isBlank() || phoneB.isBlank())
    }
}

