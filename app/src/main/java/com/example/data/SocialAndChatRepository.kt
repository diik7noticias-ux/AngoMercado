package com.example.data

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
    val comunidadePosts: Flow<List<SocialFeedPostEntity>> = feedPostDao.observePostsByFeed(FeedType.COMUNIDADE)
    val mundoPosts: Flow<List<SocialFeedPostEntity>> = feedPostDao.observePostsByFeed(FeedType.MUNDO)
    val conversations: Flow<List<ChatConversationEntity>> = chatDao.observeConversations()
    val seedAgents: Flow<List<SeedAgentConfigEntity>> = seedAgentDao.observeAgents()
    val connections: Flow<List<UserConnectionEntity>> = connectionDao.observeAll()
    val savedPosts: Flow<List<SavedPostEntity>> = savedPostDao.observeAll()
    val feedbackReports: Flow<List<FeedbackReportEntity>> = feedbackReportDao.observeAll()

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
        // Limpa publicações de agentes já expiradas (>24h) da base local
        feedPostDao.getAllPostsSnapshot()
            .filter { it.isSeed && it.isExpired(now) }
            .forEach { expired -> feedPostDao.deleteById(expired.id) }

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
                    .filterNot { it.isSeed && it.isExpired(now) }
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

    // --- TEXT-ONLY CHAT (NO CALLS, NO AUDIO, NO VIDEO, NO MEDIA) ---

    suspend fun openOrCreateTextConversation(
        contextType: String,
        contextTitle: String,
        peerId: String,
        peerName: String,
        peerPhone: String = "",
        initialSystemHint: String = "",
    ): ChatConversationEntity {
        val cleanPeerId = peerId.trim().ifBlank { peerName.lowercase().filter { it.isLetterOrDigit() }.take(16) }
        val cleanContextKey = contextTitle.lowercase().filter { it.isLetterOrDigit() }.take(18)
        val convId = "chat_${contextType.lowercase()}_${cleanPeerId}_$cleanContextKey"
        val existing = chatDao.getConversationById(convId)
        if (existing != null) {
            chatDao.markConversationRead(existing.id)
            return existing
        }
        val now = System.currentTimeMillis()
        val conv = ChatConversationEntity(
            id = convId,
            contextType = contextType,
            contextTitle = contextTitle,
            peerId = cleanPeerId,
            peerName = peerName.ifBlank { "Contacto Konexão" },
            peerPhone = peerPhone,
            lastMessageText = initialSystemHint.ifBlank { "Conversa iniciada • $contextTitle" },
            lastMessageAt = now,
            unreadCount = 0,
            isFavorite = false,
        )
        chatDao.upsertConversation(conv)
        cloudClient?.takeIf { it.isConfigured }?.upsertConversationCloud(conv)
        return conv
    }

    suspend fun markConversationRead(conversationId: String) {
        chatDao.markConversationRead(conversationId)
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
        val now = System.currentTimeMillis()
        val msg = ChatMessageEntity(
            id = "msg_" + UUID.randomUUID().toString().take(12),
            conversationId = conversation.id,
            senderId = senderId,
            senderName = senderName.ifBlank { "Eu" },
            text = cleanText,
            replyToText = replyTo?.text?.take(120).orEmpty(),
            replyToSender = replyTo?.senderName.orEmpty(),
            isEdited = false,
            createdAt = now,
        )
        chatDao.upsertMessage(msg)
        val updatedConv = conversation.copy(
            lastMessageText = cleanText,
            lastMessageAt = now,
            unreadCount = 0,
        )
        chatDao.upsertConversation(updatedConv)
        cloudClient?.takeIf { it.isConfigured }?.let { cloud ->
            cloud.upsertConversationCloud(updatedConv)
            cloud.upsertTextMessageCloud(msg)
        }
        return msg
    }

    suspend fun editTextMessage(message: ChatMessageEntity, newText: String) {
        val clean = InputSanitizer.requireSafeText(newText, "Mensagem", 600, required = true, allowNewlines = true)
        chatDao.editMessage(message.id, clean)
        val conv = chatDao.getConversationById(message.conversationId)
        if (conv != null) {
            chatDao.upsertConversation(conv.copy(lastMessageText = clean))
        }
        cloudClient?.takeIf { it.isConfigured }?.upsertTextMessageCloud(message.copy(text = clean, isEdited = true))
    }

    suspend fun deleteTextMessage(message: ChatMessageEntity) {
        chatDao.deleteMessage(message.id)
    }

    suspend fun deleteConversation(conversationId: String) {
        chatDao.deleteMessagesForConversation(conversationId)
        chatDao.deleteConversation(conversationId)
    }

    suspend fun syncConversationsAndMessagesFromCloud(activeConversationId: String? = null) {
        val cloud = cloudClient?.takeIf { it.isConfigured } ?: return
        val profile = sellerProfileDao.getProfileSnapshot()
        val myDeviceId = profile?.deviceId?.trim().orEmpty()
        val myPhoneDigits = profile?.contact?.filter { it.isDigit() }.orEmpty()
        val accepted = connectionDao.getAllSnapshot().filter { it.status == ConnectionStatus.ACCEPTED }
        val peerIds = accepted.mapNotNull { ConnectedPublicationMatcher.extractPeerDeviceId(it.id, myDeviceId) }.toSet()
        val peerPhones = accepted.map { it.peerPhone.filter { ch -> ch.isDigit() } }.filter { it.length >= 6 }.toSet()
        val peerNames = accepted.map { it.peerName.trim().lowercase() }.filter { it.isNotBlank() }.toSet()

        cloud.fetchConversationsCloud().onSuccess { remoteConvs ->
            val updatedIds = linkedSetOf<String>()
            for (rc in remoteConvs) {
                val local = chatDao.getConversationById(rc.id)
                val phoneDigits = rc.peerPhone.filter { it.isDigit() }
                val belongsToUser = local != null ||
                    (myDeviceId.isNotBlank() && (rc.peerId == myDeviceId || rc.id.contains(myDeviceId))) ||
                    (myPhoneDigits.length >= 6 && phoneDigits == myPhoneDigits) ||
                    (rc.peerId.isNotBlank() && rc.peerId in peerIds) ||
                    (phoneDigits.length >= 6 && phoneDigits in peerPhones) ||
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
                chatDao.upsertConversation(
                    rc.copy(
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
            for (convId in updatedIds.take(8)) {
                cloud.fetchMessagesForConversationCloud(convId).onSuccess { msgs ->
                    if (msgs.isNotEmpty()) {
                        chatDao.upsertMessages(msgs)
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
