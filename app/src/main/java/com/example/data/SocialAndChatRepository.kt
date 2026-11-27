package com.example.data

import com.example.util.InputSanitizer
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
    private val seedAgentsService: SeedAgentsService = SeedAgentsService(),
) {
    val comunidadePosts: Flow<List<SocialFeedPostEntity>> = feedPostDao.observePostsByFeed(FeedType.COMUNIDADE)
    val mundoPosts: Flow<List<SocialFeedPostEntity>> = feedPostDao.observePostsByFeed(FeedType.MUNDO)
    val conversations: Flow<List<ChatConversationEntity>> = chatDao.observeConversations()
    val seedAgents: Flow<List<SeedAgentConfigEntity>> = seedAgentDao.observeAgents()
    val connections: Flow<List<UserConnectionEntity>> = connectionDao.observeAll()
    val savedPosts: Flow<List<SavedPostEntity>> = savedPostDao.observeAll()
    val feedbackReports: Flow<List<FeedbackReportEntity>> = feedbackReportDao.observeAll()

    fun observeCommentsForPost(postId: String): Flow<List<SocialFeedCommentEntity>> =
        feedCommentDao.observeCommentsForPost(postId)

    fun observeMessages(conversationId: String): Flow<List<ChatMessageEntity>> =
        chatDao.observeMessages(conversationId)

    suspend fun ensureSeedDataInitialized() {
        if (seedAgentDao.getAllSnapshot().isEmpty()) {
            seedAgentDao.upsertAll(seedAgentsService.defaultAgents())
        }
        if (feedPostDao.countAll() == 0) {
            val now = System.currentTimeMillis()
            feedPostDao.upsertAll(seedAgentsService.initialSeedFeedPosts(now))
            feedCommentDao.upsertAll(seedAgentsService.initialSeedComments(now))
        }
        if (connectionDao.countAll() == 0) {
            val now = System.currentTimeMillis()
            connectionDao.upsertAll(
                listOf(
                    UserConnectionEntity(
                        id = "conn_seed_carlos",
                        peerName = "Carlos Mendes",
                        peerLocation = "Luanda, Maianga",
                        peerBadge = "Comunidade",
                        status = ConnectionStatus.ACCEPTED,
                        createdAt = now - 7_200_000L,
                    ),
                    UserConnectionEntity(
                        id = "conn_seed_marta",
                        peerName = "Marta Fernandes",
                        peerLocation = "Benguela, Centro",
                        peerBadge = "Mundo",
                        status = ConnectionStatus.ACCEPTED,
                        createdAt = now - 5_400_000L,
                    ),
                    UserConnectionEntity(
                        id = "conn_seed_joao",
                        peerName = "João Baptista",
                        peerLocation = "Huambo",
                        peerBadge = "Mercado",
                        status = ConnectionStatus.PENDING_INCOMING,
                        createdAt = now - 1_800_000L,
                    ),
                ),
            )
        }
    }

    suspend fun syncFeedsFromCloud() {
        val cloud = cloudClient?.takeIf { it.isConfigured } ?: return
        cloud.fetchSocialFeedPostsCloud().onSuccess { remote ->
            if (remote.isNotEmpty()) {
                val merged = remote.map { r ->
                    val local = feedPostDao.getPostById(r.id)
                    if (local != null) {
                        r.copy(
                            userLiked = local.userLiked,
                            likesCount = maxOf(r.likesCount, local.likesCount),
                            commentsCount = maxOf(r.commentsCount, local.commentsCount),
                        )
                    } else {
                        r
                    }
                }
                feedPostDao.upsertAll(merged)
            }
        }
    }

    suspend fun publishSocialPost(
        feedType: String,
        emotionalCategory: String,
        title: String,
        description: String,
        authorLocationOverride: String = "",
    ): SocialFeedPostEntity {
        val cleanTitle = InputSanitizer.requireSafeText(title, "Título", 90, required = true)
        val cleanDesc = InputSanitizer.requireSafeText(description, "Conteúdo", 600, required = true, allowNewlines = true)
        val profile = sellerProfileDao.getProfileSnapshot()
        val now = System.currentTimeMillis()
        val post = SocialFeedPostEntity(
            id = "soc_" + UUID.randomUUID().toString().take(10),
            feedType = feedType,
            emotionalCategory = if (feedType == FeedType.COMUNIDADE) {
                emotionalCategory.ifBlank { EmotionalCategory.DEBATE }
            } else {
                ""
            },
            title = cleanTitle,
            description = cleanDesc,
            authorId = profile?.deviceId.orEmpty(),
            authorName = profile?.name?.ifBlank { "Participante Konexão" } ?: "Participante Konexão",
            authorAvatar = profile?.avatarPath.orEmpty(),
            authorLocation = authorLocationOverride.ifBlank {
                profile?.let { "${it.originMunicipality}, ${it.originProvince}" } ?: "Luanda, Angola"
            },
            authorBadge = profile?.tierLabel().orEmpty(),
            isSeed = false,
            likesCount = 0,
            userLiked = false,
            commentsCount = 0,
            createdAt = now,
        )
        feedPostDao.upsert(post)
        cloudClient?.takeIf { it.isConfigured }?.upsertSocialFeedPostCloud(post)
        return post
    }

    suspend fun toggleLikePost(post: SocialFeedPostEntity) {
        val nextLiked = !post.userLiked
        val nextLikes = if (nextLiked) post.likesCount + 1 else (post.likesCount - 1).coerceAtLeast(0)
        feedPostDao.updateLike(post.id, nextLikes, nextLiked)
    }

    suspend fun addSocialComment(
        post: SocialFeedPostEntity,
        authorName: String,
        authorLocation: String,
        text: String,
    ) {
        val cleanText = InputSanitizer.requireSafeText(text, "Comentário", 400, required = true, allowNewlines = true)
        val profile = sellerProfileDao.getProfileSnapshot()
        val resolvedName = authorName.trim().ifBlank {
            profile?.name?.ifBlank { "Participante" } ?: "Participante"
        }
        val resolvedLoc = authorLocation.trim().ifBlank {
            profile?.let { "${it.originMunicipality}, ${it.originProvince}" } ?: "Angola"
        }
        val comment = SocialFeedCommentEntity(
            id = "scom_" + UUID.randomUUID().toString().take(10),
            postId = post.id,
            authorName = resolvedName,
            authorLocation = resolvedLoc,
            text = cleanText,
            isSeedReply = false,
            createdAt = System.currentTimeMillis(),
        )
        feedCommentDao.insert(comment)
        val count = feedCommentDao.countForPost(post.id)
        feedPostDao.updateCommentsCount(post.id, maxOf(count, post.commentsCount + 1))
        cloudClient?.takeIf { it.isConfigured }?.upsertSocialFeedCommentCloud(comment)
    }

    // --- KONEXÕES (CONECTADOS, SOLICITAÇÕES & BLOQUEIOS) ---

    suspend fun requestOrAcceptConnection(
        peerName: String,
        peerPhone: String = "",
        peerLocation: String = "Angola",
        peerBadge: String = "",
        status: String = ConnectionStatus.ACCEPTED,
    ): UserConnectionEntity {
        val cleanName = InputSanitizer.requireSafeText(peerName, "Nome", 60, required = true)
        val id = "conn_" + cleanName.lowercase().filter { it.isLetterOrDigit() }.take(20)
        val item = UserConnectionEntity(
            id = id,
            peerName = cleanName,
            peerPhone = peerPhone.trim(),
            peerLocation = peerLocation.ifBlank { "Angola" },
            peerBadge = peerBadge,
            status = status,
            createdAt = System.currentTimeMillis(),
        )
        connectionDao.upsert(item)
        cloudClient?.takeIf { it.isConfigured }?.upsertConnectionCloud(item)
        return item
    }

    suspend fun updateConnectionStatus(conn: UserConnectionEntity, newStatus: String) {
        val updated = conn.copy(status = newStatus)
        connectionDao.upsert(updated)
        cloudClient?.takeIf { it.isConfigured }?.upsertConnectionCloud(updated)
    }

    suspend fun removeConnection(id: String) {
        connectionDao.deleteById(id)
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
        val post = SocialFeedPostEntity(
            id = "seed_gen_" + UUID.randomUUID().toString().take(10),
            feedType = generated.feedType,
            emotionalCategory = generated.emotionalCategory,
            title = generated.title,
            description = generated.description,
            authorId = agent.id,
            authorName = agent.fullName,
            authorLocation = if (generated.feedType == FeedType.MUNDO) "Benguela / Global" else "Luanda, AO",
            authorBadge = agent.badge,
            isSeed = true,
            likesCount = 0,
            userLiked = false,
            commentsCount = 0,
            createdAt = now,
        )
        feedPostDao.upsert(post)
        val updatedAgent = agent.copy(postsCount = agent.postsCount + 1, updatedAt = now)
        seedAgentDao.upsert(updatedAgent)
        cloudClient?.takeIf { it.isConfigured }?.let { cloud ->
            cloud.upsertSocialFeedPostCloud(post)
            cloud.upsertSeedAgentConfigCloud(updatedAgent)
        }
        return generated
    }
}
