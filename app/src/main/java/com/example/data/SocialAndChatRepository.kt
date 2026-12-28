package com.example.data

import com.example.i18n.AppI18n
import com.example.util.ChatAttachmentCodec
import com.example.util.InputSanitizer
import com.example.util.PublishAttachmentCodec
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
    private val mediaStorage: LocalMediaStorage? = null,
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
        // Limpa publicações de agentes expiradas (24h), publicações de utilizadores após 24h de carência e desativa patrocínios vencidos
        sweepExpiredSocialAndSponsors(now)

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

        // Publicações de mercado dos agentes (João Baptista; Kwanza Economia News recebe notícias reais no sync)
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

    private fun mergeRemoteSocialPost(
        r: SocialFeedPostEntity,
        local: SocialFeedPostEntity?,
    ): SocialFeedPostEntity {
        if (local == null) return r
        val preferLocalSeedCopy = r.isSeed && local.isSeed &&
            r.title.length > InputSanitizer.MAX_PRODUCT_TITLE
        return r.copy(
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
    }

    suspend fun syncSingleSocialPostFromCloud(postId: String): Boolean {
        val cleanId = postId.trim()
        if (cleanId.isBlank()) return false
        val cloud = cloudClient?.takeIf { it.isConfigured } ?: return false
        val remote = cloud.fetchSocialPostByIdCloud(cleanId).getOrNull() ?: return false
        val local = feedPostDao.getPostById(remote.id)
        feedPostDao.upsert(mergeRemoteSocialPost(remote, local))
        return true
    }

    suspend fun syncFeedsFromCloud(
        limit: Int = 40,
        includeRssFetch: Boolean = true,
    ) {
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
        cloud.fetchSocialFeedPostsCloud(limit = limit).onSuccess { remote ->
            remote.forEach { remoteIds.add(it.id) }
            if (remote.isNotEmpty()) {
                val graceCutoff = now - com.example.util.PublicationCountdownEngine.OWNER_REPUBLISH_GRACE_AFTER_EXPIRY_MS
                val merged = remote
                    .filter { r ->
                        if (r.isSeed) !r.isExpired(now)
                        else r.expiresAt <= 0L || r.expiresAt > graceCutoff
                    }
                    .map { r -> mergeRemoteSocialPost(r, feedPostDao.getPostById(r.id)) }
                if (merged.isNotEmpty()) {
                    feedPostDao.upsertAll(merged)
                }
            }
        }

        if (!includeRssFetch) {
            notifyForNewConnectedPublications()
            return
        }

        // 2. Buscar notícias reais via RSS para as 3 empresas de notícias (zero alucinação)
        val realNewsByAgent = runCatching { RealNewsFetcher.fetchAllAgentNewsBuckets() }.getOrDefault(emptyMap())

        if (productDao != null) {
            val marketEconomyNews = realNewsByAgent[SeedAgentsService.NEWS_AGENT_ECONOMY_ID].orEmpty()
            if (marketEconomyNews.isNotEmpty()) {
                val marketProducts = seedAgentsService.generateDailyMarketAgentProducts(now, marketEconomyNews)
                marketProducts.forEach { prod ->
                    if (productDao.getProductById(prod.id) == null) {
                        productDao.insertProduct(prod)
                    }
                }
            }
        }

        // 3. Se houver slots diários (Manhã, Tarde, Noite) em falta no Supabase para os 7 agentes,
        // aciona a Edge Function (Mistral, Groq, Gemini e OpenRouter configurados no Supabase)
        val dueSlotsNow = seedAgentsService.generateDailyAgentPosts(now, realNewsByAgent)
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

        // 4. Fallback: garante no Supabase apenas os slots ainda ausentes caso a Edge Function não tenha respondido
        // (Empresas de notícias só entram se houver artigo RSS real verificado em realNewsByAgent)
        val missingDailySeeds = dueSlotsNow.filter { it.id !in remoteIds }
        if (missingDailySeeds.isNotEmpty()) {
            feedPostDao.upsertAll(missingDailySeeds)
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
        val cleanDesc = InputSanitizer.requireSafeText(description, "Conteúdo", 2400, required = true, allowNewlines = true)
        val parsedDesc = com.example.util.PublishAttachmentCodec.extract(cleanDesc)
        val rawOrFallbackTitle = title.trim().ifBlank {
            parsedDesc.cleanText.lineSequence().firstOrNull { it.isNotBlank() }?.take(InputSanitizer.MAX_PRODUCT_TITLE)
                ?: parsedDesc.attachments.firstOrNull()?.let { att ->
                    AppI18n.format("%s partilhado", com.example.util.PublishAttachmentCodec.kindDisplayLabel(att.kind))
                }.orEmpty()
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
        val durationHours = 48L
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
        var syncFailure: Throwable? = null
        val cloud = cloudClient?.takeIf { it.isConfigured }
        if (cloud != null) {
            try {
                val res = cloud.upsertSocialFeedPostCloud(post)
                if (res.isSuccess) {
                    synced = true
                    feedPostDao.upsert(post.copy(syncStatus = "SYNCED"))
                    if (profile != null) {
                        runCatching {
                            notifyConnectedPeersForSocialPostCloud(
                                cloud = cloud,
                                post = post,
                                ownDeviceId = profile.deviceId,
                                pinHash = profile.pinHash,
                            )
                        }
                    }
                } else {
                    syncFailure = res.exceptionOrNull()
                }
            } catch (e: Exception) {
                syncFailure = e
                synced = false
            }
        }

        if (!synced) {
            val errMsg = syncFailure?.message.orEmpty()
            val isSslFailure = syncFailure is javax.net.ssl.SSLException ||
                syncFailure?.cause is javax.net.ssl.SSLException ||
                errMsg.contains("HTTPS", ignoreCase = true) ||
                errMsg.contains("SSL", ignoreCase = true) ||
                errMsg == SupabaseCloudClient.SSL_PINNING_ERROR_MESSAGE
            val isNetworkFailure = !isSslFailure && (
                syncFailure is java.net.UnknownHostException ||
                    syncFailure is java.net.ConnectException ||
                    syncFailure is java.net.SocketTimeoutException ||
                    syncFailure is java.io.IOException ||
                    !com.example.util.NetworkUtils.isNetworkAvailable(context)
                )
            val isHttpPermanent = Regex("HTTP\\s+4(?!08|29)\\d\\d").containsMatchIn(errMsg)

            val isTimeoutFailure = syncFailure is java.net.SocketTimeoutException ||
                errMsg.contains("timeout", ignoreCase = true) ||
                errMsg.contains("HTTP 500", ignoreCase = true) ||
                errMsg.contains("HTTP 502", ignoreCase = true) ||
                errMsg.contains("HTTP 503", ignoreCase = true) ||
                errMsg.contains("HTTP 504", ignoreCase = true)

            if (syncFailure != null) {
                android.util.Log.w("SocialAndChatRepo", "Falha ao sincronizar post ${post.id}: $errMsg", syncFailure)
                if (cloud != null && !isNetworkFailure && !isSslFailure) {
                    val codeMatch = Regex("HTTP\\s+(\\d{3})").find(errMsg)?.groupValues?.getOrNull(1).orEmpty()
                    runCatching {
                        cloud.reportClientError(
                            area = "publish_social",
                            errorCode = codeMatch.ifBlank { syncFailure.javaClass.simpleName },
                            message = errMsg.ifBlank { "Erro ao sincronizar publicação" },
                            deviceId = profile?.deviceId.orEmpty(),
                        )
                    }
                }
            }

            if (cloud == null) {
                onOfflineAction?.invoke(AppI18n.get("Servidor ainda não configurado. A publicação ficou guardada localmente."))
            } else if (isSslFailure) {
                onOfflineAction?.invoke(AppI18n.translateDynamic(SupabaseCloudClient.SSL_PINNING_ERROR_MESSAGE))
            } else if (isTimeoutFailure) {
                onOfflineAction?.invoke(AppI18n.get("Servidor temporariamente lento. A publicação ficou na fila e será reenviada automaticamente."))
            } else if (isNetworkFailure) {
                onOfflineAction?.invoke(AppI18n.get("Sem internet. A publicação será enviada automaticamente quando a rede voltar."))
            } else {
                val readableReason = AppI18n.translateDynamic(errMsg.ifBlank { "Erro desconhecido no servidor." }.take(140))
                onOfflineAction?.invoke(AppI18n.format("Não foi possível enviar para o servidor: %s", readableReason))
            }

            if (context != null && cloud != null && !isHttpPermanent) {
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
                } catch (_: Exception) {}
            } else if (isHttpPermanent) {
                runCatching { feedPostDao.updateSyncStatus(post.id, "FAILED") }
            }
        }
        return post
    }

    private suspend fun notifyConnectedPeersForSocialPostCloud(
        cloud: SupabaseCloudClient,
        post: SocialFeedPostEntity,
        ownDeviceId: String,
        pinHash: String = "",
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
        val snippet = post.title.ifBlank { PublishAttachmentCodec.friendlyPreviewText(post.description).take(45) }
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
            runCatching {
                cloud.pushNotificationCloud(
                    deviceId = peerId,
                    notif = notif,
                    senderDeviceId = ownDeviceId,
                    pinHash = pinHash,
                )
            }
        }
    }

    suspend fun incrementPostViews(
        postId: String,
        province: String = "Luanda",
        municipality: String = "",
    ) {
        feedPostDao.incrementViews(postId)
        val cloud = cloudClient?.takeIf { it.isConfigured } ?: return
        cloud.recordPostViewByRegion(
            postId = postId,
            province = province,
            municipality = municipality,
        )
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
                val titleSnippet = post.title.ifBlank { PublishAttachmentCodec.friendlyPreviewText(post.description).take(36) }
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
                runCatching {
                    cloud.pushNotificationCloud(
                        deviceId = post.authorId,
                        notif = notif,
                        senderDeviceId = myDeviceId,
                        pinHash = profile?.pinHash.orEmpty(),
                    )
                }
            }
        }
    }

    // --- KONEXÕES (CONECTADOS, SOLICITAÇÕES & BLOQUEIOS) ---

    private fun findMatchingHumanConnections(
        all: List<UserConnectionEntity>,
        myDeviceId: String,
        targetDeviceId: String,
        peerPhone: String,
        peerName: String,
    ): List<UserConnectionEntity> {
        val cleanTargetId = targetDeviceId.trim()
        val targetPhoneKey = ChatIdentityHelper.normalizePhoneKey(peerPhone)
        val cleanNameLower = peerName.trim().lowercase()
        return all.filter { conn ->
            if (conn.isEditorialAgentFollow()) return@filter false
            val connPeerId = ConnectedPublicationMatcher.extractPeerDeviceId(conn.id, myDeviceId).orEmpty()
            val connPhoneKey = ChatIdentityHelper.normalizePhoneKey(conn.peerPhone)
            val idMatches = cleanTargetId.isNotBlank() && connPeerId.isNotBlank() &&
                connPeerId.equals(cleanTargetId, ignoreCase = true)
            val idConflicts = cleanTargetId.isNotBlank() && connPeerId.isNotBlank() &&
                !connPeerId.equals(cleanTargetId, ignoreCase = true)
            val phoneMatches = targetPhoneKey.length >= 6 && connPhoneKey.length >= 6 &&
                connPhoneKey == targetPhoneKey
            val phoneConflicts = targetPhoneKey.length >= 6 && connPhoneKey.length >= 6 &&
                connPhoneKey != targetPhoneKey
            val nameMatches = cleanNameLower.isNotBlank() &&
                conn.peerName.trim().lowercase() == cleanNameLower &&
                !idConflicts && !phoneConflicts
            idMatches || phoneMatches || nameMatches
        }
    }

    private fun pickBestConnection(matches: List<UserConnectionEntity>): UserConnectionEntity? {
        if (matches.isEmpty()) return null
        val rank = mapOf(
            ConnectionStatus.BLOCKED to 4,
            ConnectionStatus.ACCEPTED to 3,
            ConnectionStatus.PENDING_INCOMING to 2,
            ConnectionStatus.PENDING_OUTGOING to 1,
        )
        return matches.sortedWith(
            compareByDescending<UserConnectionEntity> { rank[it.status] ?: 0 }
                .thenByDescending { it.id.startsWith("creq__") }
                .thenByDescending { it.createdAt },
        ).firstOrNull()
    }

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
            throw ChatAuthRequiredException(AppI18n.get("Entre ou crie a sua conta para se conectar na Konexão."))
        }
        val slug = cleanName.lowercase().filter { it.isLetterOrDigit() }.take(20)
        val effectiveStatus = if (isAgentFollow) ConnectionStatus.ACCEPTED else status
        val myDeviceId = authProfile.deviceId.trim()
        val cloud = cloudClient?.takeIf { it.isConfigured }

        if (isAgentFollow) {
            val existingAgent = connectionDao.getAllSnapshot().firstOrNull {
                it.isEditorialAgentFollow() && it.peerName.equals(cleanName, ignoreCase = true)
            }
            if (existingAgent != null && existingAgent.status == ConnectionStatus.ACCEPTED) {
                return existingAgent
            }
        }

        // 1. Resolver deviceId do destinatário (mesmo quando vindo do Mercado com RLS ativo)
        var resolvedTargetDeviceId = if (!isAgentFollow) targetDeviceId.trim() else ""
        if (!isAgentFollow && resolvedTargetDeviceId.isBlank()) {
            val localHintMatch = findMatchingHumanConnections(
                all = connectionDao.getAllSnapshot(),
                myDeviceId = myDeviceId,
                targetDeviceId = "",
                peerPhone = peerPhone,
                peerName = cleanName,
            ).firstOrNull { it.id.startsWith("creq__") }
            resolvedTargetDeviceId = localHintMatch?.let {
                ConnectedPublicationMatcher.extractPeerDeviceId(it.id, myDeviceId)
            }.orEmpty()
        }
        if (!isAgentFollow && resolvedTargetDeviceId.isBlank() && cloud != null) {
            resolvedTargetDeviceId = cloud.resolveChatPeerCloud(
                phone = peerPhone.trim(),
                name = cleanName,
            ).getOrNull()?.deviceId
                ?.trim()
                .orEmpty()
                .ifBlank {
                    if (peerPhone.isNotBlank()) {
                        cloud.fetchSellerByContact(peerPhone.trim()).getOrNull()?.deviceId.orEmpty().trim()
                    } else {
                        ""
                    }
                }
        }

        // 2. Sincronizar pedidos recentes da nuvem antes de decidir (evita duplo envio mútuo)
        if (!isAgentFollow && cloud != null && myDeviceId.isNotBlank()) {
            runCatching { syncConnectionsFromCloud() }
        }

        // 3. Verificar se já existe conexão ou pedido (inclusive PENDING_INCOMING do outro lado!)
        if (!isAgentFollow) {
            val existingMatches = findMatchingHumanConnections(
                all = connectionDao.getAllSnapshot(),
                myDeviceId = myDeviceId,
                targetDeviceId = resolvedTargetDeviceId,
                peerPhone = peerPhone,
                peerName = cleanName,
            )
            val existing = pickBestConnection(existingMatches)
            if (existing != null) {
                when (existing.status) {
                    ConnectionStatus.BLOCKED -> {
                        throw IllegalStateException(AppI18n.get("Este contacto está na sua lista de bloqueados."))
                    }
                    ConnectionStatus.ACCEPTED -> return existing
                    ConnectionStatus.PENDING_INCOMING -> {
                        if (effectiveStatus == ConnectionStatus.PENDING_OUTGOING ||
                            effectiveStatus == ConnectionStatus.ACCEPTED
                        ) {
                            updateConnectionStatus(existing, ConnectionStatus.ACCEPTED)
                            return existing.copy(status = ConnectionStatus.ACCEPTED)
                        }
                        return existing
                    }
                    ConnectionStatus.PENDING_OUTGOING -> {
                        if (effectiveStatus == ConnectionStatus.PENDING_OUTGOING) {
                            return existing
                        }
                    }
                }
            }
        }

        if (!isAgentFollow && (effectiveStatus == ConnectionStatus.ACCEPTED || effectiveStatus == ConnectionStatus.PENDING_OUTGOING)) {
            val maxLimit = authProfile.maxHumanConnectionsLimit()
            val currentHuman = connectionDao.countAcceptedHuman()
            if (currentHuman >= maxLimit) {
                val tierName = AppI18n.badgeOrTierDisplay(authProfile.tierLabel())
                throw IllegalStateException(
                    AppI18n.format(
                        "Limite de %d conexões humanas atingido (%s). Verifique o BI ou use Conta Empresa para expandir.",
                        maxLimit,
                        tierName,
                    ),
                )
            }
        }

        val now = System.currentTimeMillis()
        var finalStatus = effectiveStatus
        var resolvedId = when {
            isAgentFollow -> "conn_agent_$slug"
            myDeviceId.isNotBlank() && resolvedTargetDeviceId.isNotBlank() && myDeviceId != resolvedTargetDeviceId ->
                "creq__${myDeviceId}__${resolvedTargetDeviceId}"
            else -> "conn_$slug"
        }

        // 4. Usar RPC atómica na nuvem quando ambos deviceIds estão presentes
        var handledByRpc = false
        if (!isAgentFollow && resolvedId.startsWith("creq__") && effectiveStatus == ConnectionStatus.PENDING_OUTGOING && cloud != null) {
            val rpcResult = cloud.requestOrAcceptConnectionRpc(
                myDeviceId = myDeviceId,
                peerDeviceId = resolvedTargetDeviceId,
                myName = authProfile.name.ifBlank { "Utilizador Konexão" },
                myPhone = authProfile.contact,
                myLocation = "${authProfile.originMunicipality}, ${authProfile.originProvince}",
                myBadge = authProfile.tierLabel(),
                createdAt = now,
                pinHash = authProfile.pinHash,
            )
            val rpcOutcome = rpcResult.getOrNull()

            if (rpcOutcome != null) {
                if (!rpcOutcome.ok) {
                    throw IllegalStateException(AppI18n.translateDynamic(rpcOutcome.error.ifBlank { "Não foi possível enviar o pedido." }))
                }
                handledByRpc = true
                if (rpcOutcome.id.isNotBlank()) {
                    resolvedId = rpcOutcome.id
                }
                if (rpcOutcome.action.equals("ACCEPTED", ignoreCase = true) ||
                    rpcOutcome.status.equals(ConnectionStatus.ACCEPTED, ignoreCase = true)
                ) {
                    finalStatus = ConnectionStatus.ACCEPTED
                }
            } else if (rpcResult.isFailure) {
                val err = rpcResult.exceptionOrNull()
                if (err is IllegalStateException && !err.message.isNullOrBlank()) {
                    throw err
                }
            }
        }

        val item = UserConnectionEntity(
            id = resolvedId,
            peerName = cleanName,
            peerPhone = if (isAgentFollow) ConnectionKind.AGENT_FOLLOW_PHONE else peerPhone.trim(),
            peerLocation = peerLocation.ifBlank { "Angola" },
            peerBadge = if (isAgentFollow) peerBadge.ifBlank { "Agente Editorial" } else peerBadge,
            status = finalStatus,
            createdAt = now,
        )
        connectionDao.upsert(item)

        if (!isAgentFollow && resolvedId.startsWith("creq__") && cloud != null) {
            if (finalStatus == ConnectionStatus.ACCEPTED) {
                // O outro utilizador já tinha enviado pedido; notifica-o da aceitação automática mútua
                val notif = AppNotificationEntity(
                    id = "conn_acc_${resolvedId}",
                    title = "Conexão aceite!",
                    message = "${authProfile.name.ifBlank { "Um utilizador" }} também se conectou contigo. Já podem conversar!",
                    category = "CONNECTION_ACCEPTED",
                    targetProductId = "MENU:CONNECTIONS",
                    openComments = false,
                    isRead = false,
                    createdAt = now,
                )
                runCatching {
                    cloud.pushNotificationCloud(
                        deviceId = resolvedTargetDeviceId,
                        notif = notif,
                        senderDeviceId = myDeviceId,
                        pinHash = authProfile.pinHash,
                    )
                }
            } else if (finalStatus == ConnectionStatus.PENDING_OUTGOING) {
                if (!handledByRpc) {
                    val cloudRow = UserConnectionEntity(
                        id = resolvedId,
                        peerName = authProfile.name.ifBlank { "Utilizador Konexão" },
                        peerPhone = authProfile.contact,
                        peerLocation = "${authProfile.originMunicipality}, ${authProfile.originProvince}",
                        peerBadge = authProfile.tierLabel(),
                        status = ConnectionStatus.PENDING_INCOMING,
                        createdAt = now,
                    )
                    cloud.upsertConnectionCloud(
                        conn = cloudRow,
                        deviceId = myDeviceId,
                        pinHash = authProfile.pinHash,
                    )
                }
            }
        } else if (!resolvedId.startsWith("creq__") && !isAgentFollow) {
            cloud?.upsertConnectionCloud(
                conn = item,
                deviceId = myDeviceId,
                pinHash = authProfile.pinHash,
            )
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
        val profile = sellerProfileDao.getProfileSnapshot() ?: return
        val myDeviceId = profile.deviceId.trim()
        if (myDeviceId.isBlank()) return

        cloud.fetchCloudConnectionsForDevice(myDeviceId, pinHash = profile.pinHash).onSuccess { remoteRows ->
            var countChanged = false
            val remoteIds = remoteRows.mapTo(HashSet()) { it.id }
            val myNameLower = profile.name.trim().lowercase()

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
                        } else {
                            val betterName = remote.peerName.takeIf { it.isNotBlank() && it != "Utilizador Konexão" } ?: local.peerName
                            val updatedStatus = if (local.status != ConnectionStatus.BLOCKED) remote.status else local.status
                            if (local.status != updatedStatus || local.peerName != betterName) {
                                connectionDao.upsert(
                                    local.copy(
                                        status = updatedStatus,
                                        peerName = betterName,
                                        peerLocation = remote.peerLocation.takeIf { it.isNotBlank() && it != "Angola" } ?: local.peerLocation,
                                        peerBadge = remote.peerBadge.ifBlank { local.peerBadge },
                                    ),
                                )
                                if (local.status != updatedStatus) countChanged = true
                            }
                        }
                    }

                    remote.id.startsWith("creq__${myDeviceId}__") -> {
                        val local = connectionDao.getById(remote.id)
                        if (local == null) {
                            val targetDeviceId = remote.id.split("__").getOrNull(2).orEmpty()
                            val remoteNameUsable = remote.peerName.isNotBlank() &&
                                remote.peerName != "Utilizador Konexão" &&
                                remote.peerName.trim().lowercase() != myNameLower
                            val targetProfile = if (targetDeviceId.isNotBlank() && !remoteNameUsable) {
                                cloud.fetchSellerProfileCloud(targetDeviceId).getOrNull()
                                    ?: cloud.resolveChatPeerCloud(deviceId = targetDeviceId).getOrNull()
                            } else {
                                null
                            }
                            val mappedStatus = if (remote.status == ConnectionStatus.PENDING_INCOMING) {
                                ConnectionStatus.PENDING_OUTGOING
                            } else {
                                remote.status
                            }
                            val restored = UserConnectionEntity(
                                id = remote.id,
                                peerName = targetProfile?.name?.ifBlank { null }
                                    ?: if (remoteNameUsable) remote.peerName else "Utilizador Konexão",
                                peerPhone = targetProfile?.contact?.ifBlank { null }
                                    ?: if (remoteNameUsable) remote.peerPhone else "",
                                peerLocation = targetProfile?.let { "${it.originMunicipality}, ${it.originProvince}" }
                                    ?.takeIf { it.isNotBlank() && it != ", " }
                                    ?: remote.peerLocation.ifBlank { "Angola" },
                                peerBadge = targetProfile?.tierLabel()?.ifBlank { null }
                                    ?: remote.peerBadge,
                                status = mappedStatus,
                                createdAt = remote.createdAt,
                            )
                            connectionDao.upsert(restored)
                            if (mappedStatus == ConnectionStatus.ACCEPTED) {
                                countChanged = true
                            }
                            continue
                        }
                        if (local.status == ConnectionStatus.PENDING_OUTGOING && remote.status == ConnectionStatus.ACCEPTED) {
                            val updated = local.copy(
                                status = ConnectionStatus.ACCEPTED,
                                peerName = remote.peerName.takeIf { it.isNotBlank() && it != "Utilizador Konexão" && it.trim().lowercase() != myNameLower } ?: local.peerName,
                            )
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

            // Reconciliar remoções vindas da nuvem (ex.: o outro utilizador desconectou ou cancelou o pedido)
            if (remoteRows.size < 5000) {
                val nowMs = System.currentTimeMillis()
                val staleLocals = connectionDao.getAllSnapshot().filter { local ->
                    local.id.startsWith("creq__") &&
                        local.id !in remoteIds &&
                        local.status != ConnectionStatus.BLOCKED &&
                        (nowMs - local.createdAt) > 60_000L
                }
                for (stale in staleLocals) {
                    connectionDao.deleteById(stale.id)
                    countChanged = true
                }
            }

            if (deduplicateMutualHumanConnections(myDeviceId, cloud)) {
                countChanged = true
            }
            if (countChanged) {
                refreshOwnConnectionsCount()
            }
        }
    }

    private suspend fun deduplicateMutualHumanConnections(
        myDeviceId: String,
        cloud: SupabaseCloudClient,
    ): Boolean {
        val human = connectionDao.getAllSnapshot().filter { !it.isEditorialAgentFollow() }
        if (human.size < 2) return false

        val visited = BooleanArray(human.size)
        var changed = false

        fun areSamePeer(a: UserConnectionEntity, b: UserConnectionEntity): Boolean {
            val aPeerId = ConnectedPublicationMatcher.extractPeerDeviceId(a.id, myDeviceId).orEmpty()
            val bPeerId = ConnectedPublicationMatcher.extractPeerDeviceId(b.id, myDeviceId).orEmpty()
            return ChatIdentityHelper.isSameParticipant(
                aId = aPeerId,
                aPhone = a.peerPhone,
                aName = a.peerName,
                bId = bPeerId,
                bPhone = b.peerPhone,
                bName = b.peerName,
            )
        }

        for (i in human.indices) {
            if (visited[i]) continue
            val cluster = mutableListOf<UserConnectionEntity>()
            val queue = ArrayDeque<Int>()
            queue.add(i)
            visited[i] = true
            while (queue.isNotEmpty()) {
                val idx = queue.removeFirst()
                val cur = human[idx]
                cluster.add(cur)
                for (j in human.indices) {
                    if (!visited[j] && areSamePeer(cur, human[j])) {
                        visited[j] = true
                        queue.add(j)
                    }
                }
            }
            if (cluster.size <= 1) continue

            val hasBlocked = cluster.any { it.status == ConnectionStatus.BLOCKED }
            val hasAccepted = cluster.any { it.status == ConnectionStatus.ACCEPTED }
            val incoming = cluster.firstOrNull { it.status == ConnectionStatus.PENDING_INCOMING }
            val outgoing = cluster.firstOrNull { it.status == ConnectionStatus.PENDING_OUTGOING }
            val mutualPending = !hasBlocked && !hasAccepted && incoming != null && outgoing != null

            val winnerBase = when {
                hasBlocked -> pickBestConnection(cluster.filter { it.status == ConnectionStatus.BLOCKED })!!
                hasAccepted -> pickBestConnection(cluster.filter { it.status == ConnectionStatus.ACCEPTED })!!
                mutualPending -> incoming!!
                else -> pickBestConnection(cluster)!!
            }

            val mergedWinner = winnerBase.copy(
                peerName = cluster.firstOrNull { it.peerName.isNotBlank() && it.peerName != "Utilizador Konexão" }?.peerName
                    ?: winnerBase.peerName,
                peerPhone = winnerBase.peerPhone.ifBlank {
                    cluster.firstOrNull { it.peerPhone.isNotBlank() }?.peerPhone.orEmpty()
                },
                peerLocation = winnerBase.peerLocation.takeIf { it.isNotBlank() && it != "Angola" }
                    ?: cluster.firstOrNull { it.peerLocation.isNotBlank() && it.peerLocation != "Angola" }?.peerLocation
                    ?: winnerBase.peerLocation,
                peerBadge = winnerBase.peerBadge.ifBlank {
                    cluster.firstOrNull { it.peerBadge.isNotBlank() }?.peerBadge.orEmpty()
                },
                status = if (mutualPending) ConnectionStatus.ACCEPTED else winnerBase.status,
            )

            if (mergedWinner != winnerBase) {
                connectionDao.upsert(mergedWinner)
                changed = true
            }
            if (mutualPending) {
                val myProfile = sellerProfileDao.getProfileSnapshot()
                runCatching {
                    cloud.upsertConnectionCloud(
                        conn = mergedWinner,
                        deviceId = myProfile?.deviceId.orEmpty(),
                        pinHash = myProfile?.pinHash.orEmpty(),
                    )
                }
                val notifId = "conn_acc_${mergedWinner.id}"
                if (notificationDao?.getNotificationById(notifId) == null) {
                    val notif = AppNotificationEntity(
                        id = notifId,
                        title = "Conexão aceite!",
                        message = "${mergedWinner.peerName} também se conectou contigo. Já podes enviar mensagem!",
                        category = "CONNECTION_ACCEPTED",
                        targetProductId = "MENU:CONNECTIONS",
                        openComments = false,
                        isRead = false,
                        createdAt = System.currentTimeMillis(),
                    )
                    notificationDao?.insertNotification(notif)
                    onConnectionAccepted?.invoke(mergedWinner, notif)
                }
            }

            for (dup in cluster) {
                if (dup.id == mergedWinner.id) continue
                connectionDao.deleteById(dup.id)
                if (dup.id.startsWith("creq__")) {
                    val myProfile = sellerProfileDao.getProfileSnapshot()
                    runCatching {
                        cloud.deleteConnectionCloud(
                            id = dup.id,
                            deviceId = myProfile?.deviceId.orEmpty(),
                            pinHash = myProfile?.pinHash.orEmpty(),
                        )
                    }
                }
                changed = true
            }
        }
        return changed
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
                val tierName = AppI18n.badgeOrTierDisplay(profile?.tierLabel() ?: "Básico")
                throw IllegalStateException(
                    AppI18n.format(
                        "Limite de %d conexões humanas atingido (%s). Verifique o BI ou use Conta Empresa para expandir.",
                        maxLimit,
                        tierName,
                    ),
                )
            }
        }

        val updated = conn.copy(status = newStatus)
        connectionDao.upsert(updated)
        refreshOwnConnectionsCount()

        val cloud = cloudClient?.takeIf { it.isConfigured } ?: return
        val myProfile = sellerProfileDao.getProfileSnapshot()
        if (conn.id.startsWith("creq__")) {
            cloud.upsertConnectionCloud(
                conn = updated,
                deviceId = myProfile?.deviceId.orEmpty(),
                pinHash = myProfile?.pinHash.orEmpty(),
            )
        } else {
            cloud.upsertConnectionCloud(
                conn = updated,
                deviceId = myProfile?.deviceId.orEmpty(),
                pinHash = myProfile?.pinHash.orEmpty(),
            )
        }
    }

    suspend fun removeConnection(id: String) {
        val target = connectionDao.getById(id)
        val myProfile = sellerProfileDao.getProfileSnapshot()
        val myDeviceId = myProfile?.deviceId.orEmpty().trim()
        val cloud = cloudClient?.takeIf { it.isConfigured }

        val idsToRemove = linkedSetOf(id)
        if (id.startsWith("creq__")) {
            val parts = id.split("__")
            val a = parts.getOrNull(1).orEmpty()
            val b = parts.getOrNull(2).orEmpty()
            if (a.isNotBlank() && b.isNotBlank()) {
                idsToRemove.add("creq__${b}__${a}")
            }
        }
        if (target != null && !target.isEditorialAgentFollow()) {
            val targetPeerId = ConnectedPublicationMatcher.extractPeerDeviceId(target.id, myDeviceId).orEmpty()
            findMatchingHumanConnections(
                all = connectionDao.getAllSnapshot(),
                myDeviceId = myDeviceId,
                targetDeviceId = targetPeerId,
                peerPhone = target.peerPhone,
                peerName = target.peerName,
            ).forEach { idsToRemove.add(it.id) }
        }

        for (remId in idsToRemove) {
            connectionDao.deleteById(remId)
            if (remId.startsWith("creq__") && cloud != null) {
                cloud.deleteConnectionCloud(
                    id = remId,
                    deviceId = myDeviceId,
                    pinHash = myProfile?.pinHash.orEmpty(),
                )
            }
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
            pinHash = profile.pinHash,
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
                message = "\"${post.title.ifBlank { PublishAttachmentCodec.friendlyPreviewText(post.description).take(45) }}\" em $areaLabel",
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
            throw ChatAuthRequiredException(AppI18n.get("Entre ou crie a sua conta para iniciar conversas na Konexão."))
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
            throw IllegalStateException(AppI18n.get("Não é possível iniciar uma conversa consigo mesmo."))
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

        // Procurar conversa já existente com a mesma pessoa (incluindo IDs legados ou baseados em telefone)
        val allConvs = chatDao.getAllConversationsSnapshot()
        val existingMatches = allConvs.filter { conv ->
            val hint = ChatIdentityHelper.extractOtherParticipantHint(conv.id, myDeviceId, myPhone, myName)
            val hintPhoneMatches = hint != null &&
                hint.phoneHint.length >= 6 &&
                ChatIdentityHelper.normalizePhoneKey(resolvedPeerPhone) == hint.phoneHint
            val hintIdMatches = hint != null &&
                hint.deviceIdHint.isNotBlank() &&
                resolvedPeerId.isNotBlank() &&
                resolvedPeerId.lowercase().filter { it.isLetterOrDigit() || it == '_' }.take(24) == hint.deviceIdHint.lowercase()
            conv.id == symmetricId ||
                hintPhoneMatches ||
                hintIdMatches ||
                ChatIdentityHelper.isSameParticipant(
                    aId = conv.peerId,
                    aPhone = conv.peerPhone,
                    aName = conv.peerName,
                    bId = resolvedPeerId,
                    bPhone = resolvedPeerPhone,
                    bName = resolvedPeerName,
                )
        }
        val existing = existingMatches.firstOrNull { it.id == symmetricId }
            ?: existingMatches.maxByOrNull { it.lastMessageAt }

        if (existing != null) {
            markConversationRead(existing.id)
            val existingPeerIsMe = ChatIdentityHelper.isParticipantMe(
                myId = myDeviceId,
                myPhone = myPhone,
                myName = myName,
                otherId = existing.peerId,
                otherPhone = existing.peerPhone,
                otherName = existing.peerName,
            )
            val canUpgradeToSymmetric = existing.id != symmetricId &&
                symmetricId.startsWith("chat_v2_id_") &&
                symmetricId.contains("__id_")
            val targetId = if (canUpgradeToSymmetric) symmetricId else existing.id

            val updatedExisting = existing.copy(
                id = targetId,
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
            if (canUpgradeToSymmetric) {
                chatDao.reassignMessagesConversation(existing.id, targetId)
                chatDao.upsertConversation(updatedExisting)
                chatDao.deleteConversation(existing.id)
                cloud?.upsertConversationCloud(
                    conv = updatedExisting,
                    deviceId = myDeviceId,
                    pinHash = profile.pinHash,
                )
            } else if (updatedExisting != existing) {
                chatDao.upsertConversation(updatedExisting)
                cloud?.upsertConversationCloud(
                    conv = updatedExisting,
                    deviceId = myDeviceId,
                    pinHash = profile.pinHash,
                )
            }
            mergeDuplicateLocalConversations(preferredKeepId = targetId)
            return chatDao.getConversationById(targetId) ?: updatedExisting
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
        cloud?.upsertConversationCloud(
            conv = conv,
            deviceId = myDeviceId,
            pinHash = profile.pinHash,
        )
        mergeDuplicateLocalConversations(preferredKeepId = conv.id)
        return chatDao.getConversationById(conv.id) ?: conv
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
        val byContact = if (byId == null && peerPhone.isNotBlank()) {
            cloud.fetchSellerByContact(peerPhone.trim()).getOrNull()
        } else {
            null
        }
        val candidate = byId ?: byContact ?: cloud.resolveChatPeerCloud(
            deviceId = cleanId.takeIf { !it.startsWith("creq__") }.orEmpty(),
            phone = peerPhone.trim(),
        ).getOrNull() ?: return null
        val isSelf = ChatIdentityHelper.isSameParticipant(
            myDeviceId, myPhone, myName,
            candidate.deviceId, candidate.contact, candidate.name,
        )
        return if (isSelf) null else candidate
    }

    suspend fun enrichConversationPeer(conversationId: String) {
        if (conversationId.isBlank()) return
        val conv = chatDao.getConversationById(conversationId) ?: return
        val profile = sellerProfileDao.getProfileSnapshot()
        val myDeviceId = profile?.deviceId?.trim().orEmpty()
        val myPhone = profile?.contact?.trim().orEmpty()
        val myName = profile?.name?.trim().orEmpty()
        val myAccountType = if (profile?.isStoreAccount() == true) AccountType.STORE else AccountType.PERSON
        val myBadge = profile?.publicRoleBadge().orEmpty()

        val peerIsMe = ChatIdentityHelper.isParticipantMe(
            myId = myDeviceId,
            myPhone = myPhone,
            myName = myName,
            otherId = conv.peerId,
            otherPhone = conv.peerPhone,
            otherName = conv.peerName,
        )
        val initIsMe = ChatIdentityHelper.isParticipantMe(
            myId = myDeviceId,
            myPhone = myPhone,
            myName = myName,
            otherId = conv.initiatorId,
            otherPhone = conv.initiatorPhone,
            otherName = conv.initiatorName,
        )
        val needsEnrichment = peerIsMe ||
            conv.peerName.isBlank() ||
            conv.peerName == "Contacto Konexão" ||
            conv.peerPhone.isBlank() ||
            conv.peerAvatar.isBlank()
        val cloud = cloudClient?.takeIf { it.isConfigured }
        if (!needsEnrichment) {
            if (cloud != null && conv.peerAvatar.isNotBlank()) {
                runCatching { cloud.ensureAvatarCached(conv.peerAvatar) }
            }
            return
        }

        var nextPeerId = if (peerIsMe) "" else conv.peerId
        var nextPeerName = if (peerIsMe) "" else conv.peerName
        var nextPeerPhone = if (peerIsMe) "" else conv.peerPhone
        var nextPeerAvatar = if (peerIsMe) "" else conv.peerAvatar
        var nextPeerAccountType = conv.peerAccountType
        var nextPeerBadge = conv.peerBadge

        // 1. Se o outro participante está em initiator* (perspetiva invertida), usá-lo imediatamente
        if ((peerIsMe || nextPeerName.isBlank() || nextPeerName == "Contacto Konexão") &&
            conv.initiatorName.isNotBlank() && !initIsMe
        ) {
            nextPeerId = nextPeerId.ifBlank { conv.initiatorId }
            nextPeerName = conv.initiatorName
            nextPeerPhone = nextPeerPhone.ifBlank { conv.initiatorPhone }
            nextPeerAccountType = conv.initiatorAccountType
            nextPeerBadge = nextPeerBadge.ifBlank { conv.initiatorBadge }
        }

        // 2. Procurar nas mensagens locais pelo outro remetente
        if (nextPeerId.isBlank() || nextPeerName.isBlank() || nextPeerName == "Contacto Konexão") {
            val msgs = chatDao.getMessagesSnapshot(conversationId)
            val otherMsg = msgs.firstOrNull { msg ->
                !ChatIdentityHelper.isParticipantMe(myDeviceId, myPhone, myName, msg.senderId, "", msg.senderName) &&
                    msg.senderName.isNotBlank() && msg.senderName != "Eu"
            }
            if (otherMsg != null) {
                nextPeerId = nextPeerId.ifBlank { otherMsg.senderId }
                if (nextPeerName.isBlank() || nextPeerName == "Contacto Konexão") {
                    nextPeerName = otherMsg.senderName
                }
            }
        }

        // 3. Procurar pista nas Conexões aceites e na chave simétrica do ID (chat_v2_k1__k2)
        val hint = ChatIdentityHelper.extractOtherParticipantHint(
            conversationId = conversationId,
            myDeviceId = myDeviceId,
            myPhone = myPhone,
            myName = myName,
        )
        if (nextPeerId.isBlank() || nextPeerPhone.isBlank() || nextPeerName.isBlank() || nextPeerName == "Contacto Konexão") {
            val accepted = connectionDao.getAllSnapshot().filter { it.status == ConnectionStatus.ACCEPTED }
            val matchedConn = accepted.firstOrNull { conn ->
                val connPeerId = ConnectedPublicationMatcher.extractPeerDeviceId(conn.id, myDeviceId).orEmpty()
                !ChatIdentityHelper.isParticipantMe(myDeviceId, myPhone, myName, connPeerId, conn.peerPhone, conn.peerName) && (
                    (nextPeerId.isNotBlank() && connPeerId.equals(nextPeerId, ignoreCase = true)) ||
                        (nextPeerName.isNotBlank() && nextPeerName != "Contacto Konexão" && conn.peerName.trim().equals(nextPeerName.trim(), ignoreCase = true)) ||
                        (hint != null && hint.matchesConnection(conn, connPeerId))
                    )
            }
            if (matchedConn != null) {
                val connPeerId = ConnectedPublicationMatcher.extractPeerDeviceId(matchedConn.id, myDeviceId).orEmpty()
                nextPeerId = nextPeerId.ifBlank { connPeerId }
                if (nextPeerName.isBlank() || nextPeerName == "Contacto Konexão") {
                    nextPeerName = matchedConn.peerName
                }
                nextPeerPhone = nextPeerPhone.ifBlank { matchedConn.peerPhone }
                nextPeerBadge = nextPeerBadge.ifBlank { matchedConn.peerBadge }
            }
            if (nextPeerId.isBlank() && hint?.deviceIdHint?.isNotBlank() == true) {
                nextPeerId = hint.deviceIdHint
            }
            if (nextPeerPhone.isBlank() && hint?.phoneHint?.isNotBlank() == true) {
                nextPeerPhone = hint.phoneHint
            }
        }

        // 4. Enriquecer com o perfil completo na nuvem
        val remotePeer = if (cloud != null) {
            resolveCloudSellerProfile(
                cloud = cloud,
                peerId = nextPeerId,
                peerPhone = nextPeerPhone,
                myDeviceId = myDeviceId,
                myPhone = myPhone,
                myName = myName,
            )
        } else {
            null
        }
        if (remotePeer != null) {
            nextPeerId = nextPeerId.ifBlank { remotePeer.deviceId }
            if (nextPeerName.isBlank() || nextPeerName == "Contacto Konexão") {
                nextPeerName = remotePeer.name.ifBlank { nextPeerName }
            }
            nextPeerPhone = nextPeerPhone.ifBlank { remotePeer.contact }
            nextPeerAvatar = nextPeerAvatar.ifBlank { remotePeer.avatarPath }
            if (remotePeer.isStoreAccount()) nextPeerAccountType = AccountType.STORE
            nextPeerBadge = nextPeerBadge.ifBlank { remotePeer.publicRoleBadge() }
        }
        if (cloud != null && nextPeerAvatar.isNotBlank()) {
            runCatching { cloud.ensureAvatarCached(nextPeerAvatar) }
        }

        val finalPeerName = nextPeerName.ifBlank {
            if (peerIsMe) "Contacto Konexão" else conv.peerName
        }
        val updated = conv.copy(
            peerId = nextPeerId,
            peerName = finalPeerName,
            peerPhone = nextPeerPhone,
            peerAvatar = nextPeerAvatar,
            peerAccountType = nextPeerAccountType,
            peerBadge = nextPeerBadge,
            initiatorId = if (peerIsMe && myDeviceId.isNotBlank()) myDeviceId else conv.initiatorId,
            initiatorName = if (peerIsMe && myName.isNotBlank()) myName else conv.initiatorName,
            initiatorPhone = if (peerIsMe && myPhone.isNotBlank()) myPhone else conv.initiatorPhone,
            initiatorAccountType = if (peerIsMe) myAccountType else conv.initiatorAccountType,
            initiatorBadge = if (peerIsMe) myBadge else conv.initiatorBadge,
        )
        if (updated != conv) {
            chatDao.upsertConversation(updated)
        }
    }

    private fun isChatMessageFromMe(
        msg: ChatMessageEntity,
        myDeviceId: String,
        myPhone: String,
        myName: String,
    ): Boolean {
        val cleanMyId = myDeviceId.trim()
        val cleanMsgId = msg.senderId.trim()
        if (cleanMyId.isNotBlank() && cleanMsgId.isNotBlank()) {
            return cleanMsgId.equals(cleanMyId, ignoreCase = true)
        }
        return msg.senderName == "Eu" ||
            ChatIdentityHelper.isParticipantMe(cleanMyId, myPhone, myName, cleanMsgId, "", msg.senderName)
    }

    suspend fun markConversationRead(conversationId: String) {
        chatDao.markConversationRead(conversationId)
        val profile = sellerProfileDao.getProfileSnapshot()
        val myDeviceId = profile?.deviceId?.trim().orEmpty()
        val myPhone = profile?.contact?.trim().orEmpty()
        val myName = profile?.name?.trim().orEmpty()
        val msgs = chatDao.getMessagesSnapshot(conversationId)
        val incomingUnread = msgs.filter { msg ->
            !isChatMessageFromMe(msg, myDeviceId, myPhone, myName) &&
                msg.senderId.isNotBlank() &&
                msg.deliveryStatus != MessageDeliveryStatus.READ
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
                    deviceId = myDeviceId,
                    pinHash = profile?.pinHash.orEmpty(),
                )
            }
        }
    }

    suspend fun toggleConversationFavorite(conv: ChatConversationEntity) {
        chatDao.updateFavorite(conv.id, !conv.isFavorite)
    }

    suspend fun sendMessagesBatch(
        conversation: ChatConversationEntity,
        rawTexts: List<String>,
        senderId: String,
        senderName: String,
        replyTo: ChatMessageEntity? = null,
    ): List<ChatMessageEntity> {
        val cleanedItems = rawTexts.map {
            InputSanitizer.requireSafeText(it, "Mensagem", 600, required = true, allowNewlines = true)
        }
        if (cleanedItems.isEmpty()) return emptyList()

        val existingMsgs = chatDao.getMessagesSnapshot(conversation.id)
        var nextTs = maxOf(
            System.currentTimeMillis(),
            (existingMsgs.maxOfOrNull { it.createdAt } ?: 0L) + 1L,
        )
        val hasCloud = cloudClient?.isConfigured == true
        val initialStatus = if (hasCloud) MessageDeliveryStatus.SENDING else MessageDeliveryStatus.SENT
        val createdMessages = cleanedItems.mapIndexed { idx, cleanText ->
            val ts = nextTs + idx
            ChatMessageEntity(
                id = "msg_" + UUID.randomUUID().toString().take(12),
                conversationId = conversation.id,
                senderId = senderId,
                senderName = senderName.ifBlank { "Eu" },
                text = cleanText,
                replyToText = if (idx == 0) {
                    replyTo?.text?.let { ChatAttachmentCodec.friendlyPreviewText(it) }?.take(120).orEmpty()
                } else {
                    ""
                },
                replyToSender = if (idx == 0) replyTo?.senderName.orEmpty() else "",
                isEdited = false,
                deliveryStatus = initialStatus,
                createdAt = ts,
            )
        }
        chatDao.upsertMessages(createdMessages)
        context?.let { com.example.util.KonexaoMessageSounds.playSent(it) }

        val lastPreview = ChatAttachmentCodec.friendlyPreviewText(cleanedItems.last())
        val lastAt = createdMessages.last().createdAt

        val profile = sellerProfileDao.getProfileSnapshot()
        val myDeviceId = profile?.deviceId?.trim().orEmpty().ifBlank { senderId }
        val myPhone = profile?.contact?.trim().orEmpty()
        val myName = profile?.name?.trim().orEmpty().ifBlank { senderName.ifBlank { "Eu" } }
        val myAccountType = if (profile?.isStoreAccount() == true) AccountType.STORE else AccountType.PERSON
        val myBadge = profile?.publicRoleBadge().orEmpty()

        val isConvPeerMe = ChatIdentityHelper.isParticipantMe(
            myDeviceId, myPhone, myName,
            conversation.peerId, conversation.peerPhone, conversation.peerName,
        )
        val isConvInitMe = ChatIdentityHelper.isParticipantMe(
            myDeviceId, myPhone, myName,
            conversation.initiatorId, conversation.initiatorPhone, conversation.initiatorName,
        )
        val flipFromInitiator = isConvPeerMe && !isConvInitMe && conversation.initiatorName.isNotBlank()
        var resolvedPeerId = if (flipFromInitiator) conversation.initiatorId else if (isConvPeerMe) "" else conversation.peerId
        var resolvedPeerName = if (flipFromInitiator) conversation.initiatorName else if (isConvPeerMe) "" else conversation.peerName
        var resolvedPeerPhone = if (flipFromInitiator) conversation.initiatorPhone else if (isConvPeerMe) "" else conversation.peerPhone
        var resolvedPeerAvatar = if (isConvPeerMe) "" else conversation.peerAvatar
        var resolvedPeerAccountType = if (flipFromInitiator) conversation.initiatorAccountType else conversation.peerAccountType
        var resolvedPeerBadge = if (flipFromInitiator) conversation.initiatorBadge else conversation.peerBadge

        if (resolvedPeerName.isBlank() || resolvedPeerName == "Contacto Konexão") {
            val otherMsg = existingMsgs.firstOrNull { msg ->
                !ChatIdentityHelper.isParticipantMe(myDeviceId, myPhone, myName, msg.senderId, "", msg.senderName) &&
                    msg.senderName.isNotBlank() && msg.senderName != "Eu"
            }
            if (otherMsg != null) {
                resolvedPeerId = resolvedPeerId.ifBlank { otherMsg.senderId }
                resolvedPeerName = otherMsg.senderName
            }
        }
        if (resolvedPeerId.isBlank() && hasCloud && (resolvedPeerPhone.isNotBlank() || resolvedPeerName.isNotBlank())) {
            val resolvedCloudPeer = resolveCloudSellerProfile(
                cloud = cloudClient!!,
                peerId = "",
                peerPhone = resolvedPeerPhone,
                myDeviceId = myDeviceId,
                myPhone = myPhone,
                myName = myName,
            )
            if (resolvedCloudPeer != null) {
                resolvedPeerId = resolvedCloudPeer.deviceId.trim()
                if (resolvedPeerName.isBlank() || resolvedPeerName == "Contacto Konexão") {
                    resolvedPeerName = resolvedCloudPeer.name.ifBlank { resolvedPeerName }
                }
                resolvedPeerAvatar = resolvedPeerAvatar.ifBlank { resolvedCloudPeer.avatarPath }
            }
        }
        val updatedConv = conversation.copy(
            peerId = resolvedPeerId,
            peerName = resolvedPeerName.ifBlank { "Contacto Konexão" },
            peerPhone = resolvedPeerPhone,
            peerAvatar = resolvedPeerAvatar,
            peerAccountType = resolvedPeerAccountType,
            peerBadge = resolvedPeerBadge,
            initiatorId = myDeviceId,
            initiatorName = myName,
            initiatorPhone = myPhone,
            initiatorAccountType = myAccountType,
            initiatorBadge = myBadge,
            lastMessageText = lastPreview,
            lastMessageAt = lastAt,
            unreadCount = 0,
        )
        chatDao.upsertConversation(updatedConv)

        if (hasCloud) {
            val cloud = cloudClient!!
            val myPinHash = profile?.pinHash.orEmpty()
            val convUploadRes = cloud.upsertConversationCloud(
                conv = updatedConv,
                lastSenderId = myDeviceId,
                deviceId = myDeviceId,
                pinHash = myPinHash,
            )
            convUploadRes.exceptionOrNull()?.let { convErr ->
                android.util.Log.w("KonexaoChat", "Falha ao sincronizar conversa ${updatedConv.id}: ${convErr.message}")
            }
            var firstServerError: Throwable? = null
            var notifiedOfflineOnce = false
            val syncedMessages = createdMessages.map { msg ->
                val sentMsg = msg.copy(deliveryStatus = MessageDeliveryStatus.SENT)
                val cloudResult = cloud.upsertTextMessageCloud(sentMsg, pinHash = myPinHash)
                if (cloudResult.isSuccess) {
                    chatDao.updateMessageDeliveryStatus(msg.id, MessageDeliveryStatus.SENT)
                    sentMsg
                } else {
                    val err = cloudResult.exceptionOrNull()
                    if (err != null && !isNetworkConnectivityError(err)) {
                        chatDao.updateMessageDeliveryStatus(msg.id, MessageDeliveryStatus.FAILED)
                        if (firstServerError == null) firstServerError = err
                        msg.copy(deliveryStatus = MessageDeliveryStatus.FAILED)
                    } else {
                        if (!notifiedOfflineOnce) {
                            notifiedOfflineOnce = true
                            onOfflineAction?.invoke(AppI18n.get("Sem ligação. A mensagem será enviada quando estiver online."))
                        }
                        msg
                    }
                }
            }
            firstServerError?.let { throw it }
            return syncedMessages
        }
        return createdMessages
    }

    suspend fun retryChatMessage(message: ChatMessageEntity) {
        val cloud = cloudClient?.takeIf { it.isConfigured } ?: run {
            chatDao.updateMessageDeliveryStatus(message.id, MessageDeliveryStatus.SENT)
            return
        }
        chatDao.updateMessageDeliveryStatus(message.id, MessageDeliveryStatus.SENDING)
        val profile = sellerProfileDao.getProfileSnapshot()
        val myDeviceId = profile?.deviceId?.trim().orEmpty()
        val myPinHash = profile?.pinHash.orEmpty()
        val conv = chatDao.getConversationById(message.conversationId)
        if (conv != null && myDeviceId.isNotBlank()) {
            cloud.upsertConversationCloud(
                conv = conv,
                lastSenderId = myDeviceId,
                deviceId = myDeviceId,
                pinHash = myPinHash,
            )
        }
        val sentMsg = message.copy(deliveryStatus = MessageDeliveryStatus.SENT)
        val res = cloud.upsertTextMessageCloud(sentMsg, pinHash = myPinHash)
        if (res.isSuccess) {
            chatDao.updateMessageDeliveryStatus(message.id, MessageDeliveryStatus.SENT)
        } else {
            val err = res.exceptionOrNull()
            if (err != null && !isNetworkConnectivityError(err)) {
                chatDao.updateMessageDeliveryStatus(message.id, MessageDeliveryStatus.FAILED)
                throw err
            } else {
                onOfflineAction?.invoke(AppI18n.get("Sem ligação. A mensagem será enviada quando estiver online."))
            }
        }
    }

    private fun isNetworkConnectivityError(t: Throwable): Boolean {
        var cur: Throwable? = t
        while (cur != null) {
            if (cur is java.io.IOException) return true
            cur = cur.cause
        }
        return false
    }

    suspend fun sendTextMessage(
        conversation: ChatConversationEntity,
        rawText: String,
        senderId: String,
        senderName: String,
        replyTo: ChatMessageEntity? = null,
    ): ChatMessageEntity =
        sendMessagesBatch(
            conversation = conversation,
            rawTexts = listOf(rawText),
            senderId = senderId,
            senderName = senderName,
            replyTo = replyTo,
        ).first()

    suspend fun editTextMessage(message: ChatMessageEntity, newText: String) {
        val clean = InputSanitizer.requireSafeText(newText, "Mensagem", 600, required = true, allowNewlines = true)
        val previewText = ChatAttachmentCodec.friendlyPreviewText(clean)
        chatDao.editMessage(message.id, clean)
        val conv = chatDao.getConversationById(message.conversationId)
        if (conv != null) {
            chatDao.upsertConversation(conv.copy(lastMessageText = previewText))
        }
        val profile = sellerProfileDao.getProfileSnapshot()
        cloudClient?.takeIf { it.isConfigured }?.upsertTextMessageCloud(
            msg = message.copy(text = clean, isEdited = true),
            pinHash = profile?.pinHash.orEmpty(),
        )
    }

    suspend fun deleteTextMessage(message: ChatMessageEntity) {
        chatDao.deleteMessage(message.id)
        val remaining = chatDao.getMessagesSnapshot(message.conversationId)
        val conv = chatDao.getConversationById(message.conversationId)
        if (conv != null) {
            val latest = remaining.maxByOrNull { it.createdAt }
            val updatedConv = if (latest != null) {
                conv.copy(
                    lastMessageText = ChatAttachmentCodec.friendlyPreviewText(latest.text),
                    lastMessageAt = latest.createdAt,
                )
            } else {
                conv.copy(
                    lastMessageText = "Conversa iniciada",
                    unreadCount = 0,
                )
            }
            chatDao.upsertConversation(updatedConv)
        }
        val profile = sellerProfileDao.getProfileSnapshot()
        cloudClient?.takeIf { it.isConfigured }?.deleteMessageCloud(
            messageId = message.id,
            deviceId = profile?.deviceId.orEmpty(),
            pinHash = profile?.pinHash.orEmpty(),
        )
    }

    suspend fun deleteConversation(conversationId: String) {
        chatDao.deleteMessagesForConversation(conversationId)
        chatDao.deleteConversation(conversationId)
        val profile = sellerProfileDao.getProfileSnapshot()
        cloudClient?.takeIf { it.isConfigured }?.deleteConversationCloud(
            conversationId = conversationId,
            deviceId = profile?.deviceId.orEmpty(),
            pinHash = profile?.pinHash.orEmpty(),
        )
    }

    suspend fun syncConversationsAndMessagesFromCloud(activeConversationId: String? = null) {
        val cloud = cloudClient?.takeIf { it.isConfigured } ?: return
        val profile = sellerProfileDao.getProfileSnapshot()
        val myDeviceId = profile?.deviceId?.trim().orEmpty()
        val myPhoneKey = ChatIdentityHelper.normalizePhoneKey(profile?.contact.orEmpty())
        val myName = profile?.name?.trim().orEmpty()
        val myAccountType = if (profile?.isStoreAccount() == true) AccountType.STORE else AccountType.PERSON
        val myBadge = profile?.publicRoleBadge().orEmpty()
        val myCanonicalKey = ChatIdentityHelper.canonicalParticipantKey(myDeviceId, myPhoneKey, myName)
        val accepted = connectionDao.getAllSnapshot().filter { it.status == ConnectionStatus.ACCEPTED }
        val peerIds = accepted.mapNotNull { ConnectedPublicationMatcher.extractPeerDeviceId(it.id, myDeviceId) }.toSet()
        val peerPhones = accepted.map { ChatIdentityHelper.normalizePhoneKey(it.peerPhone) }.filter { it.length >= 6 }.toSet()
        val peerNames = accepted.map { it.peerName.trim().lowercase() }.filter { it.isNotBlank() }.toSet()

        val myPinHash = profile?.pinHash.orEmpty()
        if (myDeviceId.isNotBlank()) {
            val pendingSending = runCatching { chatDao.getPendingSendingMessages() }.getOrDefault(emptyList())
            val syncedConvIds = HashSet<String>()
            for (msg in pendingSending) {
                if (syncedConvIds.add(msg.conversationId)) {
                    val conv = chatDao.getConversationById(msg.conversationId)
                    if (conv != null) {
                        cloud.upsertConversationCloud(
                            conv = conv,
                            lastSenderId = myDeviceId,
                            deviceId = myDeviceId,
                            pinHash = myPinHash,
                        ).onFailure { err ->
                            android.util.Log.w("KonexaoChat", "Retry conversa ${conv.id} falhou: ${err.message}")
                        }
                    }
                }
                val res = cloud.upsertTextMessageCloud(msg, pinHash = myPinHash)
                if (res.isSuccess) {
                    chatDao.updateMessageDeliveryStatus(msg.id, MessageDeliveryStatus.SENT)
                } else {
                    val err = res.exceptionOrNull()
                    if (err != null && !isNetworkConnectivityError(err)) {
                        android.util.Log.w("KonexaoChat", "Retry mensagem ${msg.id} falhou no servidor: ${err.message}")
                    }
                }
            }
        }
        cloud.fetchConversationsWithMetaCloud(
            deviceId = myDeviceId,
            pinHash = myPinHash,
        ).onSuccess { remoteRecords ->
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

            for (record in remoteRecords) {
                val rc = record.conversation
                val lastSenderId = record.lastSenderId
                val local = chatDao.getConversationById(rc.id)
                val peerPhoneKey = ChatIdentityHelper.normalizePhoneKey(rc.peerPhone)
                val initPhoneKey = ChatIdentityHelper.normalizePhoneKey(rc.initiatorPhone)

                val isPeerMe = ChatIdentityHelper.isParticipantMe(
                    myId = myDeviceId,
                    myPhone = myPhoneKey,
                    myName = myName,
                    otherId = rc.peerId,
                    otherPhone = peerPhoneKey,
                    otherName = rc.peerName,
                )
                val isInitiatorMe = (rc.initiatorId.isNotBlank() || rc.initiatorName.isNotBlank() || initPhoneKey.length >= 6) &&
                    ChatIdentityHelper.isParticipantMe(
                        myId = myDeviceId,
                        myPhone = myPhoneKey,
                        myName = myName,
                        otherId = rc.initiatorId,
                        otherPhone = initPhoneKey,
                        otherName = rc.initiatorName,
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

                val lastSenderIsMe = lastSenderId.isNotBlank() &&
                    myDeviceId.isNotBlank() &&
                    lastSenderId.equals(myDeviceId, ignoreCase = true)
                val initialUnread = when {
                    rc.id == activeConversationId -> 0
                    lastSenderIsMe -> 0
                    else -> local?.unreadCount ?: 0
                }

                val safeLocal = local?.takeIf {
                    !ChatIdentityHelper.isParticipantMe(
                        myDeviceId, myPhoneKey, myName,
                        it.peerId, it.peerPhone, it.peerName,
                    )
                }

                // Garantir que displayPeer representa sempre o OUTRO participante (nunca o próprio utilizador)
                var displayPeerId: String
                var displayPeerName: String
                var displayPeerPhone: String
                var displayPeerAvatar: String
                var displayPeerAccountType: String
                var displayPeerBadge: String
                if (isPeerMe && !isInitiatorMe) {
                    displayPeerId = rc.initiatorId.ifBlank { safeLocal?.peerId.orEmpty() }
                    displayPeerName = rc.initiatorName.ifBlank { safeLocal?.peerName.orEmpty() }.ifBlank { "Contacto Konexão" }
                    displayPeerPhone = rc.initiatorPhone.ifBlank { safeLocal?.peerPhone.orEmpty() }
                    displayPeerAvatar = safeLocal?.peerAvatar.orEmpty()
                    displayPeerAccountType = if (rc.initiatorName.isNotBlank()) rc.initiatorAccountType else safeLocal?.peerAccountType ?: AccountType.PERSON
                    displayPeerBadge = rc.initiatorBadge.ifBlank { safeLocal?.peerBadge.orEmpty() }
                } else if (isPeerMe && isInitiatorMe) {
                    displayPeerId = safeLocal?.peerId.orEmpty()
                    displayPeerName = safeLocal?.peerName?.ifBlank { "Contacto Konexão" } ?: "Contacto Konexão"
                    displayPeerPhone = safeLocal?.peerPhone.orEmpty()
                    displayPeerAvatar = safeLocal?.peerAvatar.orEmpty()
                    displayPeerAccountType = safeLocal?.peerAccountType ?: AccountType.PERSON
                    displayPeerBadge = safeLocal?.peerBadge.orEmpty()
                } else {
                    displayPeerId = rc.peerId.ifBlank { safeLocal?.peerId.orEmpty() }
                    displayPeerName = rc.peerName.ifBlank { safeLocal?.peerName.orEmpty() }.ifBlank { "Contacto Konexão" }
                    displayPeerPhone = rc.peerPhone.ifBlank { safeLocal?.peerPhone.orEmpty() }
                    displayPeerAvatar = rc.peerAvatar.ifBlank { safeLocal?.peerAvatar.orEmpty() }
                    displayPeerAccountType = if (rc.peerAccountType == AccountType.STORE || safeLocal?.peerAccountType == AccountType.STORE) {
                        AccountType.STORE
                    } else {
                        rc.peerAccountType
                    }
                    displayPeerBadge = rc.peerBadge.ifBlank { safeLocal?.peerBadge.orEmpty() }
                }

                if (myName.isNotBlank() && displayPeerName.trim().equals(myName, ignoreCase = true)) {
                    displayPeerId = ""
                    displayPeerName = "Contacto Konexão"
                    displayPeerPhone = ""
                    displayPeerAvatar = ""
                    displayPeerBadge = ""
                }

                // Se ainda faltar identidade ou parecer ser o próprio utilizador, extrair pista de rc.id + conexões
                if (displayPeerName == "Contacto Konexão" || displayPeerPhone.isBlank() || displayPeerId.isBlank()) {
                    val hint = ChatIdentityHelper.extractOtherParticipantHint(rc.id, myDeviceId, myPhoneKey, myName)
                    val matchedConn = accepted.firstOrNull { conn ->
                        val connPeerId = ConnectedPublicationMatcher.extractPeerDeviceId(conn.id, myDeviceId).orEmpty()
                        !ChatIdentityHelper.isParticipantMe(myDeviceId, myPhoneKey, myName, connPeerId, conn.peerPhone, conn.peerName) && (
                            (hint != null && hint.matchesConnection(conn, connPeerId)) ||
                                (displayPeerId.isNotBlank() && connPeerId.equals(displayPeerId, ignoreCase = true)) ||
                                (displayPeerName != "Contacto Konexão" && conn.peerName.trim().equals(displayPeerName.trim(), ignoreCase = true))
                            )
                    }
                    if (matchedConn != null) {
                        val connPeerId = ConnectedPublicationMatcher.extractPeerDeviceId(matchedConn.id, myDeviceId).orEmpty()
                        displayPeerId = displayPeerId.ifBlank { connPeerId }
                        if (displayPeerName == "Contacto Konexão" && matchedConn.peerName.isNotBlank()) {
                            displayPeerName = matchedConn.peerName
                        }
                        displayPeerPhone = displayPeerPhone.ifBlank { matchedConn.peerPhone }
                        displayPeerBadge = displayPeerBadge.ifBlank { matchedConn.peerBadge }
                        if (ChatIdentityHelper.isCommercialAccount("", matchedConn.peerBadge)) {
                            displayPeerAccountType = AccountType.STORE
                        }
                    }
                    if (displayPeerId.isBlank() && hint?.deviceIdHint?.isNotBlank() == true) {
                        displayPeerId = hint.deviceIdHint
                    }
                    if (displayPeerPhone.isBlank() && hint?.phoneHint?.isNotBlank() == true) {
                        displayPeerPhone = hint.phoneHint
                    }
                }

                // Enriquecer telefone/avatar/nome pelo perfil na nuvem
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
                        initiatorId = if (isPeerMe && !isInitiatorMe) {
                            myDeviceId.ifBlank { rc.peerId }
                        } else {
                            myDeviceId.ifBlank { rc.initiatorId }
                        },
                        initiatorName = if (isPeerMe && !isInitiatorMe) {
                            myName.ifBlank { rc.peerName }
                        } else {
                            myName.ifBlank { rc.initiatorName }
                        },
                        initiatorPhone = if (isPeerMe && !isInitiatorMe) {
                            myPhoneKey.ifBlank { rc.peerPhone }
                        } else {
                            myPhoneKey.ifBlank { rc.initiatorPhone }
                        },
                        initiatorAccountType = if (myName.isNotBlank()) myAccountType else rc.initiatorAccountType,
                        initiatorBadge = if (myName.isNotBlank()) myBadge else rc.initiatorBadge,
                        lastMessageText = ChatAttachmentCodec.friendlyPreviewText(rc.lastMessageText),
                        unreadCount = initialUnread,
                        isFavorite = local?.isFavorite ?: false,
                    ),
                )
                val needsMessageInspection = displayPeerName == "Contacto Konexão" ||
                    displayPeerPhone.isBlank() ||
                    displayPeerAvatar.isBlank()
                if (
                    local == null ||
                    rc.lastMessageAt > local.lastMessageAt ||
                    rc.id == activeConversationId ||
                    needsMessageInspection ||
                    (initialUnread > 0 && local.unreadCount == 0)
                ) {
                    updatedIds.add(rc.id)
                }
            }
            if (!activeConversationId.isNullOrBlank()) {
                updatedIds.add(activeConversationId)
            }
            for (convId in updatedIds.take(40)) {
                cloud.fetchMessagesForConversationCloud(
                    conversationId = convId,
                    deviceId = myDeviceId,
                    pinHash = myPinHash,
                ).onSuccess { remoteMsgs ->
                    if (remoteMsgs.isEmpty()) {
                        val existingConv = chatDao.getConversationById(convId)
                        if (existingConv != null && existingConv.unreadCount != 0) {
                            chatDao.upsertConversation(existingConv.copy(unreadCount = 0))
                        }
                        return@onSuccess
                    }
                    val existingLocal = chatDao.getMessagesSnapshot(convId).associateBy { it.id }
                    val latestPeerMsgTs = remoteMsgs
                        .filter { msg -> !isChatMessageFromMe(msg, myDeviceId, myPhoneKey, myName) }
                        .maxOfOrNull { it.createdAt } ?: 0L

                    val merged = remoteMsgs.map { remote ->
                        val localMsg = existingLocal[remote.id]
                        var bestStatus = MessageDeliveryStatus.maxOfStatus(
                            localMsg?.deliveryStatus ?: MessageDeliveryStatus.SENT,
                            remote.deliveryStatus,
                        )
                        // Se o destinatário já respondeu depois desta mensagem minha, ela foi lida
                        if (isChatMessageFromMe(remote, myDeviceId, myPhoneKey, myName) &&
                            latestPeerMsgTs >= remote.createdAt &&
                            latestPeerMsgTs > 0L
                        ) {
                            bestStatus = MessageDeliveryStatus.READ
                        }
                        remote.copy(deliveryStatus = bestStatus)
                    }
                    chatDao.upsertMessages(merged)

                    // Calcular contagem exata de não lidas com base no remetente real da mensagem mais recente
                    val latestMsg = merged.maxByOrNull { it.createdAt }
                    val actualUnread = when {
                        convId == activeConversationId -> 0
                        latestMsg == null -> 0
                        isChatMessageFromMe(latestMsg, myDeviceId, myPhoneKey, myName) -> 0
                        else -> {
                            val lastMyMsgTs = merged
                                .filter { isChatMessageFromMe(it, myDeviceId, myPhoneKey, myName) }
                                .maxOfOrNull { it.createdAt } ?: 0L
                            merged.count { msg ->
                                !isChatMessageFromMe(msg, myDeviceId, myPhoneKey, myName) &&
                                    msg.createdAt > lastMyMsgTs &&
                                    msg.deliveryStatus != MessageDeliveryStatus.READ
                            }
                        }
                    }

                    // Se a conversa tinha um peer provisório ou colapsado, ou unread desatualizado, corrigir agora
                    val firstPeerMsg = merged.firstOrNull { msg ->
                        !isChatMessageFromMe(msg, myDeviceId, myPhoneKey, myName) &&
                            msg.senderName.isNotBlank() && msg.senderName != "Eu"
                    }
                    val conv = chatDao.getConversationById(convId)
                    if (conv != null) {
                        var nextConv = conv.copy(
                            unreadCount = actualUnread,
                            lastMessageText = latestMsg?.let { ChatAttachmentCodec.friendlyPreviewText(it.text) }
                                ?: conv.lastMessageText,
                            lastMessageAt = latestMsg?.createdAt?.coerceAtLeast(conv.lastMessageAt)
                                ?: conv.lastMessageAt,
                        )
                        if (firstPeerMsg != null) {
                            val convPeerIsMe = ChatIdentityHelper.isParticipantMe(
                                myDeviceId, myPhoneKey, myName, conv.peerId, conv.peerPhone, conv.peerName,
                            ) || (myName.isNotBlank() && conv.peerName.trim().equals(myName, ignoreCase = true))
                            if (convPeerIsMe || conv.peerName == "Contacto Konexão" || conv.peerPhone.isBlank() || conv.peerAvatar.isBlank()) {
                                val matchedConn = accepted.firstOrNull { conn ->
                                    val connPeerId = ConnectedPublicationMatcher.extractPeerDeviceId(conn.id, myDeviceId).orEmpty()
                                    !ChatIdentityHelper.isParticipantMe(myDeviceId, myPhoneKey, myName, connPeerId, conn.peerPhone, conn.peerName) && (
                                        (firstPeerMsg.senderId.isNotBlank() && connPeerId.equals(firstPeerMsg.senderId, ignoreCase = true)) ||
                                            conn.peerName.trim().equals(firstPeerMsg.senderName.trim(), ignoreCase = true)
                                        )
                                }
                                val seller = cachedSellerLookup(
                                    firstPeerMsg.senderId.ifBlank { if (convPeerIsMe) "" else conv.peerId },
                                    matchedConn?.peerPhone?.ifBlank { "" } ?: if (convPeerIsMe) "" else conv.peerPhone,
                                )
                                nextConv = nextConv.copy(
                                    peerId = if (convPeerIsMe) {
                                        seller?.deviceId?.ifBlank { firstPeerMsg.senderId } ?: firstPeerMsg.senderId
                                    } else {
                                        conv.peerId.ifBlank { seller?.deviceId.orEmpty().ifBlank { firstPeerMsg.senderId } }
                                    },
                                    peerName = if (convPeerIsMe || conv.peerName == "Contacto Konexão") {
                                        seller?.name?.ifBlank { matchedConn?.peerName }?.ifBlank { firstPeerMsg.senderName }
                                            ?: matchedConn?.peerName?.ifBlank { firstPeerMsg.senderName }
                                            ?: firstPeerMsg.senderName
                                    } else {
                                        conv.peerName
                                    },
                                    peerPhone = if (convPeerIsMe) {
                                        seller?.contact?.ifBlank { matchedConn?.peerPhone.orEmpty() } ?: matchedConn?.peerPhone.orEmpty()
                                    } else {
                                        conv.peerPhone.ifBlank { seller?.contact?.ifBlank { matchedConn?.peerPhone.orEmpty() } ?: matchedConn?.peerPhone.orEmpty() }
                                    },
                                    peerAvatar = if (convPeerIsMe) {
                                        seller?.avatarPath.orEmpty()
                                    } else {
                                        conv.peerAvatar.ifBlank { seller?.avatarPath.orEmpty() }
                                    },
                                    peerAccountType = if (seller?.isStoreAccount() == true ||
                                        ChatIdentityHelper.isCommercialAccount("", matchedConn?.peerBadge.orEmpty())
                                    ) {
                                        AccountType.STORE
                                    } else {
                                        conv.peerAccountType
                                    },
                                    peerBadge = if (convPeerIsMe) {
                                        seller?.publicRoleBadge()?.ifBlank { matchedConn?.peerBadge.orEmpty() } ?: matchedConn?.peerBadge.orEmpty()
                                    } else {
                                        conv.peerBadge.ifBlank { seller?.publicRoleBadge()?.ifBlank { matchedConn?.peerBadge.orEmpty() } ?: matchedConn?.peerBadge.orEmpty() }
                                    },
                                )
                            }
                        }
                        if (nextConv != conv) {
                            chatDao.upsertConversation(nextConv)
                        }

                        val ctx = context
                        val store = notifStateStore
                        val isNewIncomingForSound = latestMsg != null &&
                            latestMsg.id !in existingLocal &&
                            !isChatMessageFromMe(latestMsg, myDeviceId, myPhoneKey, myName) &&
                            (System.currentTimeMillis() - latestMsg.createdAt) <= 90_000L
                        if (ctx != null && isNewIncomingForSound) {
                            com.example.util.KonexaoMessageSounds.playReceived(ctx, latestMsg!!.id)
                        }
                        val isFreshIncoming = latestMsg != null &&
                            convId != activeConversationId &&
                            actualUnread > 0 &&
                            !isChatMessageFromMe(latestMsg, myDeviceId, myPhoneKey, myName) &&
                            (System.currentTimeMillis() - latestMsg.createdAt) <= 24L * 60L * 60L * 1000L
                        if (ctx != null && store != null && isFreshIncoming && !store.isMessageNotified(latestMsg!!.id)) {
                            val senderName = nextConv.peerName
                                .takeIf { it.isNotBlank() && it != "Contacto Konexão" }
                                ?: latestMsg.senderName.ifBlank { "Contacto Konexão" }
                            val avatarFile = nextConv.peerAvatar
                                .takeIf { it.isNotBlank() }
                                ?.let { mediaStorage?.getMediaFile(it) }
                                ?.takeIf { it.exists() }
                            com.example.util.LocalNotificationHelper.notifyIncomingMessage(
                                context = ctx,
                                conversationId = convId,
                                senderName = senderName,
                                messageText = latestMsg.text,
                                timestampMs = latestMsg.createdAt.takeIf { it > 0L } ?: System.currentTimeMillis(),
                                senderAvatarFile = avatarFile,
                                contextTitle = nextConv.contextTitle,
                                unreadCount = actualUnread,
                            )
                            store.markMessageNotified(latestMsg.id)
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
                            !isChatMessageFromMe(msg, myDeviceId, myPhoneKey, myName) &&
                                msg.senderId.isNotBlank() &&
                                MessageDeliveryStatus.rank(msg.deliveryStatus) < MessageDeliveryStatus.rank(targetReceiptStatus)
                        }
                        .groupBy { it.senderId }
                        .forEach { (senderId, senderMsgs) ->
                            val maxTs = senderMsgs.maxOfOrNull { it.createdAt } ?: return@forEach
                            chatDao.markOutgoingMessagesStatus(convId, senderId, maxTs, targetReceiptStatus)
                            cloud.updateMessagesDeliveryStatusCloud(
                                conversationId = convId,
                                senderId = senderId,
                                upToCreatedAt = maxTs,
                                newStatus = targetReceiptStatus,
                                deviceId = myDeviceId,
                                pinHash = myPinHash,
                            )
                        }
                }
            }
            mergeDuplicateLocalConversations(preferredKeepId = activeConversationId)
        }
    }

    private suspend fun mergeDuplicateLocalConversations(preferredKeepId: String? = null) {
        val all = chatDao.getAllConversationsSnapshot()
        if (all.size < 2) return
        val profile = sellerProfileDao.getProfileSnapshot()
        val myDeviceId = profile?.deviceId?.trim().orEmpty()
        val myPhone = profile?.contact?.trim().orEmpty()
        val myName = profile?.name?.trim().orEmpty()

        fun convPeerHint(conv: ChatConversationEntity): ChatIdentityHelper.ParticipantHint? =
            ChatIdentityHelper.extractOtherParticipantHint(conv.id, myDeviceId, myPhone, myName)

        fun areSameConversationPeer(a: ChatConversationEntity, b: ChatConversationEntity): Boolean {
            val aId = a.peerId.trim()
            val bId = b.peerId.trim()
            val aPhone = ChatIdentityHelper.normalizePhoneKey(a.peerPhone)
            val bPhone = ChatIdentityHelper.normalizePhoneKey(b.peerPhone)
            val aHint = convPeerHint(a)
            val bHint = convPeerHint(b)

            val idConflict = aId.isNotBlank() && bId.isNotBlank() && !aId.equals(bId, ignoreCase = true)
            val phoneConflict = aPhone.length >= 6 && bPhone.length >= 6 && aPhone != bPhone
            if (idConflict || phoneConflict) return false

            if (aId.isNotBlank() && bId.isNotBlank() && aId.equals(bId, ignoreCase = true)) return true
            if (aPhone.length >= 6 && bPhone.length >= 6 && aPhone == bPhone) return true
            if (aHint != null && aHint.phoneHint.length >= 6 && aHint.phoneHint == bPhone) return true
            if (bHint != null && bHint.phoneHint.length >= 6 && bHint.phoneHint == aPhone) return true
            if (aHint != null && bHint != null && aHint.phoneHint.length >= 6 && aHint.phoneHint == bHint.phoneHint) return true

            val cleanAName = a.peerName.trim().lowercase()
            val cleanBName = b.peerName.trim().lowercase()
            return cleanAName.isNotBlank() &&
                cleanBName.isNotBlank() &&
                cleanAName != "contacto konexão" &&
                cleanAName == cleanBName
        }

        val visited = BooleanArray(all.size)
        for (i in all.indices) {
            if (visited[i]) continue
            val cluster = mutableListOf<ChatConversationEntity>()
            val queue = ArrayDeque<Int>()
            queue.add(i)
            visited[i] = true
            while (queue.isNotEmpty()) {
                val idx = queue.removeFirst()
                val cur = all[idx]
                cluster.add(cur)
                for (j in all.indices) {
                    if (!visited[j] && areSameConversationPeer(cur, all[j])) {
                        visited[j] = true
                        queue.add(j)
                    }
                }
            }
            if (cluster.size <= 1) continue

            val winnerBase = cluster.firstOrNull { !preferredKeepId.isNullOrBlank() && it.id == preferredKeepId }
                ?: cluster.sortedWith(
                    compareByDescending<ChatConversationEntity> {
                        it.id.startsWith("chat_v2_id_") && it.id.contains("__id_")
                    }.thenByDescending { it.peerId.isNotBlank() }
                        .thenByDescending { it.lastMessageAt },
                ).first()

            for (dup in cluster) {
                if (dup.id == winnerBase.id) continue
                chatDao.reassignMessagesConversation(dup.id, winnerBase.id)
                chatDao.deleteConversation(dup.id)
            }

            val mergedMsgs = chatDao.getMessagesSnapshot(winnerBase.id)
            val latestMsg = mergedMsgs.maxByOrNull { it.createdAt }
            val bestPeerName = cluster.firstOrNull {
                it.peerName.isNotBlank() && it.peerName != "Contacto Konexão"
            }?.peerName ?: winnerBase.peerName

            val mergedWinner = winnerBase.copy(
                peerId = winnerBase.peerId.ifBlank { cluster.firstOrNull { it.peerId.isNotBlank() }?.peerId.orEmpty() },
                peerName = bestPeerName,
                peerPhone = winnerBase.peerPhone.ifBlank { cluster.firstOrNull { it.peerPhone.isNotBlank() }?.peerPhone.orEmpty() },
                peerAvatar = winnerBase.peerAvatar.ifBlank { cluster.firstOrNull { it.peerAvatar.isNotBlank() }?.peerAvatar.orEmpty() },
                peerAccountType = if (cluster.any { it.peerAccountType == AccountType.STORE }) AccountType.STORE else winnerBase.peerAccountType,
                peerBadge = winnerBase.peerBadge.ifBlank { cluster.firstOrNull { it.peerBadge.isNotBlank() }?.peerBadge.orEmpty() },
                contextType = if (cluster.any { ChatContextType.isCommercial(it.contextType) || it.peerAccountType == AccountType.STORE }) {
                    ChatContextType.COMMERCIAL
                } else {
                    winnerBase.contextType
                },
                contextTitle = winnerBase.contextTitle.ifBlank { cluster.firstOrNull { it.contextTitle.isNotBlank() }?.contextTitle.orEmpty() },
                lastMessageText = latestMsg?.let { ChatAttachmentCodec.friendlyPreviewText(it.text) }
                    ?: cluster.maxByOrNull { it.lastMessageAt }?.lastMessageText
                    ?: winnerBase.lastMessageText,
                lastMessageAt = maxOf(
                    latestMsg?.createdAt ?: 0L,
                    cluster.maxOfOrNull { it.lastMessageAt } ?: winnerBase.lastMessageAt,
                ),
                unreadCount = if (winnerBase.id == preferredKeepId) 0 else cluster.sumOf { it.unreadCount },
                isFavorite = cluster.any { it.isFavorite },
            )
            chatDao.upsertConversation(mergedWinner)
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
        val resolvedImages = AgentRepresentativeImages.resolveForContent(
            agentId = agent.id,
            title = generated.title,
            description = generated.description,
            rawCategory = generated.emotionalCategory,
        )
        val isStoreAccount = agent.id in setOf(
            SeedAgentsService.NEWS_AGENT_LOCAL_ID,
            "seed_joao",
            SeedAgentsService.NEWS_AGENT_ECONOMY_ID,
            SeedAgentsService.NEWS_AGENT_GLOBAL_ID,
        )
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
            mediaPathsJson = ProductEntity.encodeStringListJson(resolvedImages.images),
            authorId = agent.id,
            authorName = agent.fullName,
            authorLocation = if (generated.feedType == FeedType.MUNDO) "Luanda / Global" else "Luanda, AO",
            authorBadge = agent.badge,
            accountType = if (isStoreAccount) AccountType.STORE else AccountType.PERSON,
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
            ?: return Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
        lastEdgeDueSlotsSyncAt = System.currentTimeMillis()
        return cloud.invokePublishDueAgentSlotsCloud().map { posts ->
            if (posts.isNotEmpty()) {
                feedPostDao.upsertAll(posts)
            }
            posts.size
        }
    }

    suspend fun renewSocialPost(postId: String) {
        val newExpiresAt = System.currentTimeMillis() + (48L * 60L * 60L * 1000L)
        feedPostDao.renewSocialPost(postId, newExpiresAt)
        val cloud = cloudClient?.takeIf { it.isConfigured } ?: return
        val ownProfile = sellerProfileDao.getProfileSnapshot()
        cloud.updateMyFeedPostRpc(
            postId = postId,
            deviceId = ownProfile?.deviceId.orEmpty(),
            pinHash = ownProfile?.pinHash.orEmpty(),
            expiresAt = newExpiresAt,
        )
    }

    suspend fun editSocialPost(
        post: SocialFeedPostEntity,
        newTitle: String,
        newCleanDescription: String,
    ): Result<Unit> = runCatching {
        val existingParsed = com.example.util.PublishAttachmentCodec.extract(post.description)
        val cleanUserDesc = InputSanitizer.requireSafeText(
            newCleanDescription,
            "Conteúdo",
            2400,
            required = existingParsed.attachments.isEmpty(),
            allowNewlines = true,
        )
        val composedDesc = com.example.util.PublishAttachmentCodec.composeDescription(
            userText = cleanUserDesc,
            attachments = existingParsed.attachments,
        )
        val rawOrFallbackTitle = newTitle.trim().ifBlank {
            existingParsed.attachments.firstOrNull()?.let { att ->
                AppI18n.format("%s partilhado", com.example.util.PublishAttachmentCodec.kindDisplayLabel(att.kind))
            } ?: cleanUserDesc.lineSequence().firstOrNull { it.isNotBlank() }?.take(InputSanitizer.MAX_PRODUCT_TITLE).orEmpty()
        }
        val cleanTitle = InputSanitizer.requireSafeText(
            rawOrFallbackTitle,
            "Título",
            InputSanitizer.MAX_PRODUCT_TITLE,
            required = true,
        )
        feedPostDao.updatePostContent(post.id, cleanTitle, composedDesc)
        val cloud = cloudClient?.takeIf { it.isConfigured }
        if (cloud != null) {
            val ownProfile = sellerProfileDao.getProfileSnapshot()
            cloud.updateMyFeedPostRpc(
                postId = post.id,
                deviceId = ownProfile?.deviceId.orEmpty(),
                pinHash = ownProfile?.pinHash.orEmpty(),
                title = cleanTitle,
                description = composedDesc,
            ).getOrThrow()
        }
    }

    suspend fun deleteSocialPost(post: SocialFeedPostEntity) {
        val imageFiles = post.mediaFilenames()
            .filter { !it.startsWith("http://") && !it.startsWith("https://") }
        feedPostDao.deleteById(post.id)
        if (imageFiles.isNotEmpty()) {
            mediaStorage?.deleteFiles(imageFiles)
        }
        cloudClient?.takeIf { it.isConfigured }?.let { cloud ->
            val ownProfile = sellerProfileDao.getProfileSnapshot()
            runCatching {
                cloud.deleteCloudSocialPost(
                    postId = post.id,
                    deviceId = ownProfile?.deviceId.orEmpty(),
                    pinHash = ownProfile?.pinHash.orEmpty(),
                )
            }
            val cloudPaths = imageFiles.map { "social/${post.id}/$it" }
            if (cloudPaths.isNotEmpty()) {
                runCatching { cloud.deleteStorageObjects("product-media", cloudPaths) }
            }
        }
    }

    suspend fun sweepExpiredSocialAndSponsors(now: Long = System.currentTimeMillis()): Int {
        val deactivatedSponsors = feedPostDao.deactivateExpiredSponsors(now)
        val staleBefore = now - com.example.util.PublicationCountdownEngine.OWNER_REPUBLISH_GRACE_AFTER_EXPIRY_MS
        val expiredAgents = feedPostDao.getExpiredAgentPosts(now)
        val staleUserPosts = feedPostDao.getStaleExpiredUserPosts(staleBefore)
        val toPurge = expiredAgents + staleUserPosts

        if (toPurge.isNotEmpty()) {
            val ownProfile = sellerProfileDao.getProfileSnapshot()
            val cloud = cloudClient?.takeIf { it.isConfigured }
            val localFilesToDelete = mutableListOf<String>()

            toPurge.forEach { post ->
                val imageFiles = post.mediaFilenames()
                    .filter { !it.startsWith("http://") && !it.startsWith("https://") }
                localFilesToDelete.addAll(imageFiles)
                val isOwnUserPost = !post.isSeed && ownProfile != null && (
                    (ownProfile.deviceId.isNotBlank() && post.authorId == ownProfile.deviceId) ||
                        post.authorName.equals(ownProfile.name, ignoreCase = true)
                    )
                if (isOwnUserPost && cloud != null) {
                    runCatching {
                        cloud.deleteCloudSocialPost(
                            postId = post.id,
                            deviceId = ownProfile.deviceId,
                            pinHash = ownProfile.pinHash,
                        )
                    }
                    val cloudPaths = imageFiles.map { "social/${post.id}/$it" }
                    if (cloudPaths.isNotEmpty()) {
                        runCatching { cloud.deleteStorageObjects("product-media", cloudPaths) }
                    }
                }
            }

            if (localFilesToDelete.isNotEmpty()) {
                mediaStorage?.deleteFiles(localFilesToDelete)
            }
        }

        val deletedAgents = feedPostDao.deleteExpiredAgentPosts(now)
        val deletedUserPosts = feedPostDao.deleteStaleExpiredUserPosts(staleBefore)
        return deactivatedSponsors + deletedAgents + deletedUserPosts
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

    data class ParticipantHint(
        val deviceIdHint: String = "",
        val phoneHint: String = "",
        val nameHint: String = "",
    ) {
        fun matchesConnection(conn: UserConnectionEntity, connPeerId: String): Boolean {
            val cleanPeerIdNorm = connPeerId.trim().lowercase().filter { it.isLetterOrDigit() || it == '_' }.take(24)
            val cleanHintNorm = deviceIdHint.trim().lowercase().filter { it.isLetterOrDigit() || it == '_' }.take(24)
            if (deviceIdHint.isNotBlank() && connPeerId.isNotBlank() &&
                (connPeerId.equals(deviceIdHint, ignoreCase = true) || (cleanHintNorm.isNotBlank() && cleanPeerIdNorm == cleanHintNorm))
            ) {
                return true
            }
            val connPhone = normalizePhoneKey(conn.peerPhone)
            if (phoneHint.length >= 6 && connPhone.length >= 6 && connPhone == phoneHint) {
                return true
            }
            val connNameCompact = conn.peerName.trim().lowercase().filter { it.isLetterOrDigit() }.take(20)
            return nameHint.isNotBlank() && connNameCompact.isNotBlank() && connNameCompact == nameHint
        }
    }

    fun extractOtherParticipantHint(
        conversationId: String,
        myDeviceId: String,
        myPhone: String,
        myName: String,
    ): ParticipantHint? {
        if (!conversationId.startsWith("chat_v2_")) return null
        val body = conversationId.removePrefix("chat_v2_")
        val parts = body.split("__")
        if (parts.size != 2) return null

        val myIdKey = canonicalParticipantKey(myDeviceId, "", "").takeIf { myDeviceId.isNotBlank() }
        val myPhoneKey = normalizePhoneKey(myPhone).takeIf { it.length >= 6 }?.let { "ph_$it" }
        val myNameKey = myName.trim().lowercase().filter { it.isLetterOrDigit() }.take(20)
            .takeIf { it.isNotBlank() }?.let { "nm_$it" }

        fun isMyKey(k: String): Boolean {
            if (myIdKey != null && k.equals(myIdKey, ignoreCase = true)) return true
            if (myPhoneKey != null && k.equals(myPhoneKey, ignoreCase = true)) return true
            if (myNameKey != null && k.equals(myNameKey, ignoreCase = true)) return true
            return false
        }

        val otherKey = when {
            isMyKey(parts[0]) && !isMyKey(parts[1]) -> parts[1]
            isMyKey(parts[1]) && !isMyKey(parts[0]) -> parts[0]
            else -> return null
        }

        return when {
            otherKey.startsWith("id_") -> ParticipantHint(deviceIdHint = otherKey.removePrefix("id_"))
            otherKey.startsWith("ph_") -> ParticipantHint(phoneHint = otherKey.removePrefix("ph_"))
            otherKey.startsWith("nm_") -> ParticipantHint(nameHint = otherKey.removePrefix("nm_"))
            else -> null
        }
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
        if (phoneA.length >= 6 && phoneB.length >= 6) {
            return phoneA == phoneB
        }
        val nameA = aName.trim().lowercase()
        val nameB = bName.trim().lowercase()
        return nameA.isNotBlank() && nameB.isNotBlank() && nameA == nameB &&
            (cleanAId.isBlank() || cleanBId.isBlank()) &&
            (phoneA.isBlank() || phoneB.isBlank())
    }

    fun isParticipantMe(
        myId: String,
        myPhone: String,
        myName: String,
        otherId: String,
        otherPhone: String,
        otherName: String,
    ): Boolean {
        if (isSameParticipant(myId, myPhone, myName, otherId, otherPhone, otherName)) {
            return true
        }
        val phoneMe = normalizePhoneKey(myPhone)
        val phoneOther = normalizePhoneKey(otherPhone)
        if (phoneMe.length >= 6 && phoneOther.length >= 6 && phoneMe != phoneOther) {
            return false
        }
        val cleanMyName = myName.trim().lowercase()
        val cleanOtherName = otherName.trim().lowercase()
        return cleanMyName.isNotBlank() && cleanOtherName.isNotBlank() && cleanMyName == cleanOtherName
    }
}

