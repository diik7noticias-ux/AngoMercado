package com.example.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

object FeedType {
    const val MERCADO = "MERCADO"
    const val COMUNIDADE = "COMUNIDADE"
    const val MUNDO = "MUNDO"
}

object EmotionalCategory {
    const val ALL = "all"
    const val HUMOR = "humor"
    const val DEBATE = "debate"
    const val ALERTA = "alerta"

    fun labelOf(value: String): String = when (value.lowercase()) {
        HUMOR -> "Humor"
        DEBATE -> "Debate"
        ALERTA -> "Alerta"
        else -> "Geral"
    }
}

object ChatContextType {
    const val COMMERCIAL = "COMMERCIAL"
    const val PERSONAL = "PERSONAL"

    // Legado (mantido apenas para compatibilidade de registos antigos na BD/Supabase)
    const val MARKET = "MARKET"
    const val COMMUNITY = "COMMUNITY"
    const val DIRECT = "DIRECT"

    fun isCommercial(value: String): Boolean =
        value == COMMERCIAL || value == MARKET
}

object MessageDeliveryStatus {
    const val FAILED = "FAILED"
    const val SENDING = "SENDING"
    const val SENT = "SENT"
    const val DELIVERED = "DELIVERED"
    const val READ = "READ"

    fun rank(status: String): Int = when (status) {
        READ -> 3
        DELIVERED -> 2
        SENT -> 1
        SENDING -> 0
        else -> -1
    }

    fun maxOfStatus(a: String, b: String): String =
        if (rank(a) >= rank(b)) a else b
}

@Entity(tableName = "social_feed_posts")
data class SocialFeedPostEntity(
    @PrimaryKey val id: String,
    val feedType: String = FeedType.COMUNIDADE,
    val emotionalCategory: String = "",
    val title: String = "",
    val description: String,
    val mediaPathsJson: String = "[]",
    val authorId: String = "",
    val authorName: String,
    val authorAvatar: String = "",
    val authorLocation: String = "Luanda, AO",
    val authorBadge: String = "",
    val isSeed: Boolean = false,
    val isFeatured: Boolean = false,
    val sponsoredUntil: Long = 0L,
    val sponsorScope: String = SponsorScope.LOCAL,
    val accountType: String = AccountType.PERSON,
    val likesCount: Int = 0,
    val userLiked: Boolean = false,
    val dislikesCount: Int = 0,
    val userDisliked: Boolean = false,
    val commentsCount: Int = 0,
    val viewsCount: Int = 0,
    val authorConnectionsCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val expiresAt: Long = 0L,
    val syncStatus: String = "SYNCED",
    val reactionsJson: String = "{}",
    val userReactionEmoji: String = "",
) {
    fun mediaFilenames(): List<String> = ProductEntity.decodeStringListJson(mediaPathsJson)

    fun isStoreAuthor(): Boolean = accountType == AccountType.STORE

    fun isExpired(now: Long = System.currentTimeMillis()): Boolean =
        expiresAt > 0L && now >= expiresAt

    fun remainingMillis(now: Long = System.currentTimeMillis()): Long =
        if (expiresAt <= 0L) Long.MAX_VALUE else (expiresAt - now).coerceAtLeast(0L)

    fun remainingHours(now: Long = System.currentTimeMillis()): Int {
        if (expiresAt <= 0L) return 0
        val diff = expiresAt - now
        return if (diff <= 0L) 0 else ((diff + 3_599_999L) / 3_600_000L).toInt().coerceAtLeast(1)
    }

    fun remainingFormatted(now: Long = System.currentTimeMillis()): String =
        if (expiresAt <= 0L) com.example.i18n.AppI18n.get("Ativo") else com.example.util.PublicationCountdownEngine.formatDuration(remainingMillis(now))

    fun isSponsorActive(now: Long = System.currentTimeMillis()): Boolean =
        isFeatured && (sponsoredUntil <= 0L || now < sponsoredUntil)

    fun remainingSponsorHours(now: Long = System.currentTimeMillis()): Int {
        if (!isFeatured || sponsoredUntil <= 0L) return 0
        val diff = sponsoredUntil - now
        return if (diff <= 0L) 0 else ((diff + 3_599_999L) / 3_600_000L).toInt().coerceAtLeast(1)
    }

    fun remainingSponsorFormatted(now: Long = System.currentTimeMillis()): String {
        if (!isFeatured || sponsoredUntil <= 0L) return com.example.i18n.AppI18n.get("Inativo")
        return com.example.util.PublicationCountdownEngine.formatDuration((sponsoredUntil - now).coerceAtLeast(0L))
    }

    fun effectiveReactionCounts(): Map<String, Int> {
        val raw = ProductEntity.decodeIntMapJson(reactionsJson)
        val result = linkedMapOf<String, Int>()
        ReactionEmojis.all.forEach { emoji ->
            val base = raw[emoji] ?: 0
            val count = when (emoji) {
                "❤️" -> maxOf(base, likesCount)
                "😢" -> maxOf(base, dislikesCount)
                else -> base
            }
            result[emoji] = count.coerceAtLeast(0)
        }
        return result
    }

    fun totalReactionsCount(): Int = effectiveReactionCounts().values.sum()

    fun effectiveUserReaction(): String = userReactionEmoji.ifBlank {
        when {
            userLiked -> "❤️"
            userDisliked -> "😢"
            else -> ""
        }
    }
}

@Entity(tableName = "social_feed_comments")
data class SocialFeedCommentEntity(
    @PrimaryKey val id: String,
    val postId: String,
    val authorName: String,
    val authorLocation: String = "",
    val text: String,
    val parentCommentId: String? = null,
    val isSeedReply: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "chat_conversations")
data class ChatConversationEntity(
    @PrimaryKey val id: String,
    val contextType: String = ChatContextType.PERSONAL,
    val contextTitle: String = "",
    val peerId: String = "",
    val peerName: String,
    val peerPhone: String = "",
    val peerAvatar: String = "",
    val peerAccountType: String = AccountType.PERSON,
    val peerBadge: String = "",
    val initiatorId: String = "",
    val initiatorName: String = "",
    val initiatorPhone: String = "",
    val initiatorAccountType: String = AccountType.PERSON,
    val initiatorBadge: String = "",
    val lastMessageText: String = "",
    val lastMessageAt: Long = System.currentTimeMillis(),
    val unreadCount: Int = 0,
    val isFavorite: Boolean = false,
) {
    fun isCommercialPeer(): Boolean =
        peerAccountType == AccountType.STORE ||
            ChatContextType.isCommercial(contextType) ||
            peerBadge.contains("Empresa", ignoreCase = true) ||
            peerBadge.contains("Loja", ignoreCase = true)
}

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val senderId: String,
    val senderName: String,
    val text: String,
    val replyToText: String = "",
    val replyToSender: String = "",
    val isEdited: Boolean = false,
    val deliveryStatus: String = MessageDeliveryStatus.SENT,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "seed_agent_configs")
data class SeedAgentConfigEntity(
    @PrimaryKey val id: String,
    val fullName: String,
    val feedScope: String,
    val defaultCategory: String = "",
    val biography: String,
    val badge: String,
    val isActive: Boolean = true,
    val autoPostEnabled: Boolean = true,
    val autoReplyEnabled: Boolean = true,
    val confidenceThreshold: Float = 0.72f,
    val postsCount: Int = 0,
    val repliesCount: Int = 0,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Dao
interface SocialFeedPostDao {
    @Query("SELECT * FROM social_feed_posts WHERE feedType = :feedType ORDER BY createdAt DESC")
    fun observePostsByFeed(feedType: String): Flow<List<SocialFeedPostEntity>>

    @Query("SELECT * FROM social_feed_posts ORDER BY createdAt DESC")
    fun observeAllPosts(): Flow<List<SocialFeedPostEntity>>

    @Query("SELECT * FROM social_feed_posts ORDER BY createdAt DESC")
    suspend fun getAllPostsSnapshot(): List<SocialFeedPostEntity>

    @Query("SELECT * FROM social_feed_posts WHERE id = :id LIMIT 1")
    suspend fun getPostById(id: String): SocialFeedPostEntity?

    @Query("SELECT * FROM social_feed_posts WHERE id = :id LIMIT 1")
    fun observePostById(id: String): Flow<SocialFeedPostEntity?>

    @Query("SELECT * FROM social_feed_posts WHERE syncStatus = 'PENDING_UPLOAD' ORDER BY createdAt ASC")
    suspend fun getPendingUploadPosts(): List<SocialFeedPostEntity>

    @Query("UPDATE social_feed_posts SET syncStatus = :status WHERE id = :id")
    suspend fun updateSyncStatus(id: String, status: String)

    @Query("SELECT COUNT(*) FROM social_feed_posts")
    suspend fun countAll(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(posts: List<SocialFeedPostEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(post: SocialFeedPostEntity)

    @Query("UPDATE social_feed_posts SET likesCount = :likesCount, userLiked = :userLiked, dislikesCount = :dislikesCount, userDisliked = :userDisliked WHERE id = :id")
    suspend fun updateReactions(
        id: String,
        likesCount: Int,
        userLiked: Boolean,
        dislikesCount: Int,
        userDisliked: Boolean,
    )

    @Query("UPDATE social_feed_posts SET reactionsJson = :reactionsJson, userReactionEmoji = :userReactionEmoji, likesCount = :likesCount, userLiked = :userLiked, dislikesCount = :dislikesCount, userDisliked = :userDisliked WHERE id = :id")
    suspend fun updateEmojiReaction(
        id: String,
        reactionsJson: String,
        userReactionEmoji: String,
        likesCount: Int,
        userLiked: Boolean,
        dislikesCount: Int,
        userDisliked: Boolean,
    )

    @Query("UPDATE social_feed_posts SET commentsCount = :count WHERE id = :id")
    suspend fun updateCommentsCount(id: String, count: Int)

    @Query("UPDATE social_feed_posts SET viewsCount = viewsCount + 1 WHERE id = :id")
    suspend fun incrementViews(id: String)

    @Query("UPDATE social_feed_posts SET authorConnectionsCount = :count WHERE authorId = :authorId AND :authorId != ''")
    suspend fun updateAuthorConnectionsCount(authorId: String, count: Int)

    @Query("UPDATE social_feed_posts SET title = :title, description = :description WHERE id = :id")
    suspend fun updatePostContent(id: String, title: String, description: String)

    @Query("DELETE FROM social_feed_posts WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE social_feed_posts SET isFeatured = :isFeatured, sponsoredUntil = :sponsoredUntil, sponsorScope = :sponsorScope, expiresAt = :expiresAt WHERE id = :id")
    suspend fun updateSponsorWithScope(
        id: String,
        isFeatured: Boolean,
        sponsoredUntil: Long,
        sponsorScope: String,
        expiresAt: Long,
    )

    @Query("UPDATE social_feed_posts SET isFeatured = 0, sponsorScope = 'LOCAL' WHERE isFeatured = 1 AND sponsoredUntil > 0 AND sponsoredUntil <= :now")
    suspend fun deactivateExpiredSponsors(now: Long): Int

    @Query("SELECT * FROM social_feed_posts WHERE isSeed = 1 AND expiresAt > 0 AND expiresAt <= :now")
    suspend fun getExpiredAgentPosts(now: Long): List<SocialFeedPostEntity>

    @Query("DELETE FROM social_feed_posts WHERE isSeed = 1 AND expiresAt > 0 AND expiresAt <= :now")
    suspend fun deleteExpiredAgentPosts(now: Long): Int

    @Query("SELECT * FROM social_feed_posts WHERE isSeed = 0 AND expiresAt > 0 AND expiresAt <= :staleBeforeMs")
    suspend fun getStaleExpiredUserPosts(staleBeforeMs: Long): List<SocialFeedPostEntity>

    @Query("DELETE FROM social_feed_posts WHERE isSeed = 0 AND expiresAt > 0 AND expiresAt <= :staleBeforeMs")
    suspend fun deleteStaleExpiredUserPosts(staleBeforeMs: Long): Int

    @Query("UPDATE social_feed_posts SET expiresAt = :newExpiresAt WHERE id = :id")
    suspend fun renewSocialPost(id: String, newExpiresAt: Long)

    @Query("DELETE FROM social_feed_posts WHERE expiresAt > 0 AND expiresAt <= :now")
    suspend fun deleteExpiredSocialPosts(now: Long): Int

    @Query("UPDATE social_feed_posts SET commentsCount = 0 WHERE isSeed = 1")
    suspend fun resetSeedCommentsCount()
}

@Dao
interface SocialFeedCommentDao {
    @Query("SELECT * FROM social_feed_comments WHERE postId = :postId ORDER BY createdAt ASC")
    fun observeCommentsForPost(postId: String): Flow<List<SocialFeedCommentEntity>>

    @Query("SELECT * FROM social_feed_comments ORDER BY createdAt ASC")
    fun observeAllComments(): Flow<List<SocialFeedCommentEntity>>

    @Query("SELECT COUNT(*) FROM social_feed_comments WHERE postId = :postId")
    suspend fun countForPost(postId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(comment: SocialFeedCommentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(comments: List<SocialFeedCommentEntity>)

    @Query("DELETE FROM social_feed_comments WHERE isSeedReply = 1 OR id LIKE 'seed_comm_%'")
    suspend fun deleteSeedComments()
}

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_conversations ORDER BY isFavorite DESC, lastMessageAt DESC")
    fun observeConversations(): Flow<List<ChatConversationEntity>>

    @Query("SELECT * FROM chat_conversations ORDER BY isFavorite DESC, lastMessageAt DESC")
    suspend fun getAllConversationsSnapshot(): List<ChatConversationEntity>

    @Query("SELECT * FROM chat_conversations WHERE id = :id LIMIT 1")
    suspend fun getConversationById(id: String): ChatConversationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConversation(conversation: ChatConversationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConversations(conversations: List<ChatConversationEntity>)

    @Query("UPDATE chat_conversations SET unreadCount = 0 WHERE id = :conversationId")
    suspend fun markConversationRead(conversationId: String)

    @Query("UPDATE chat_conversations SET isFavorite = :isFavorite WHERE id = :conversationId")
    suspend fun updateFavorite(conversationId: String, isFavorite: Boolean)

    @Query("DELETE FROM chat_conversations WHERE id = :conversationId")
    suspend fun deleteConversation(conversationId: String)

    @Query("SELECT * FROM chat_messages WHERE conversationId = :conversationId ORDER BY createdAt ASC")
    fun observeMessages(conversationId: String): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE conversationId = :conversationId ORDER BY createdAt ASC")
    suspend fun getMessagesSnapshot(conversationId: String): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessage(message: ChatMessageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessages(messages: List<ChatMessageEntity>)

    @Query("UPDATE chat_messages SET text = :newText, isEdited = 1 WHERE id = :messageId")
    suspend fun editMessage(messageId: String, newText: String)

    @Query("UPDATE chat_messages SET deliveryStatus = :status WHERE id = :messageId")
    suspend fun updateMessageDeliveryStatus(messageId: String, status: String)

    @Query("UPDATE chat_messages SET deliveryStatus = :status WHERE conversationId = :conversationId AND senderId = :senderId AND createdAt <= :upToCreatedAt AND deliveryStatus != 'READ'")
    suspend fun markOutgoingMessagesStatus(
        conversationId: String,
        senderId: String,
        upToCreatedAt: Long,
        status: String,
    )

    @Query("DELETE FROM chat_messages WHERE id = :messageId")
    suspend fun deleteMessage(messageId: String)

    @Query("UPDATE chat_messages SET conversationId = :targetConversationId WHERE conversationId = :sourceConversationId")
    suspend fun reassignMessagesConversation(sourceConversationId: String, targetConversationId: String)

    @Query("DELETE FROM chat_messages WHERE conversationId = :conversationId")
    suspend fun deleteMessagesForConversation(conversationId: String)

    @Query("DELETE FROM chat_conversations")
    suspend fun clearAllConversations()

    @Query("DELETE FROM chat_messages")
    suspend fun clearAllMessages()

    @Query("SELECT * FROM chat_messages WHERE deliveryStatus = 'SENDING' ORDER BY createdAt ASC")
    suspend fun getPendingSendingMessages(): List<ChatMessageEntity>
}

@Dao
interface SeedAgentDao {
    @Query("SELECT * FROM seed_agent_configs ORDER BY id ASC")
    fun observeAgents(): Flow<List<SeedAgentConfigEntity>>

    @Query("SELECT * FROM seed_agent_configs ORDER BY id ASC")
    suspend fun getAllSnapshot(): List<SeedAgentConfigEntity>

    @Query("SELECT * FROM seed_agent_configs WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): SeedAgentConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(agents: List<SeedAgentConfigEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(agent: SeedAgentConfigEntity)
}

object ConnectionStatus {
    const val ACCEPTED = "ACCEPTED"
    const val PENDING_INCOMING = "PENDING_INCOMING"
    const val PENDING_OUTGOING = "PENDING_OUTGOING"
    const val BLOCKED = "BLOCKED"
}

object SavedTargetType {
    const val MERCADO = "MERCADO"
    const val COMUNIDADE = "COMUNIDADE"
    const val MUNDO = "MUNDO"
}

object FeedbackKind {
    const val SUGGESTION = "SUGGESTION"
    const val REPORT = "REPORT"
}

object ThemeModePreference {
    const val SYSTEM = "SYSTEM"
    const val LIGHT = "LIGHT"
    const val DARK = "DARK"
}

object AppThemePalette {
    const val SOLAR = "SOLAR"
    const val AMEIXA = "AMEIXA"
    const val OCEANO = "OCEANO"
    const val NOITE = "NOITE"
}

object ConnectionKind {
    const val AGENT_FOLLOW_PHONE = "AGENT_FOLLOW"
}

@Entity(tableName = "user_connections")
data class UserConnectionEntity(
    @PrimaryKey val id: String,
    val peerName: String,
    val peerPhone: String = "",
    val peerLocation: String = "Luanda, Angola",
    val peerBadge: String = "",
    val status: String = ConnectionStatus.ACCEPTED,
    val createdAt: Long = System.currentTimeMillis(),
) {
    fun isEditorialAgentFollow(): Boolean =
        id.startsWith("conn_agent_") || peerPhone == ConnectionKind.AGENT_FOLLOW_PHONE
}

@Entity(tableName = "saved_posts")
data class SavedPostEntity(
    @PrimaryKey val targetId: String,
    val targetType: String = SavedTargetType.MERCADO,
    val title: String,
    val subtitle: String = "",
    val authorName: String = "",
    val savedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "feedback_reports")
data class FeedbackReportEntity(
    @PrimaryKey val id: String,
    val kind: String = FeedbackKind.SUGGESTION,
    val targetId: String = "",
    val targetAuthor: String = "",
    val reason: String,
    val details: String = "",
    val reporterName: String = "Utilizador",
    val reporterContact: String = "",
    val status: String = "OPEN",
    val createdAt: Long = System.currentTimeMillis(),
)

@Dao
interface UserConnectionDao {
    @Query("SELECT * FROM user_connections ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<UserConnectionEntity>>

    @Query("SELECT * FROM user_connections ORDER BY createdAt DESC")
    suspend fun getAllSnapshot(): List<UserConnectionEntity>

    @Query("SELECT COUNT(*) FROM user_connections")
    suspend fun countAll(): Int

    @Query("SELECT COUNT(*) FROM user_connections WHERE status = 'ACCEPTED'")
    suspend fun countAccepted(): Int

    @Query("SELECT COUNT(*) FROM user_connections WHERE status = 'ACCEPTED' AND id NOT LIKE 'conn_agent_%' AND peerPhone != 'AGENT_FOLLOW'")
    suspend fun countAcceptedHuman(): Int

    @Query("SELECT * FROM user_connections WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): UserConnectionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: UserConnectionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<UserConnectionEntity>)

    @Query("DELETE FROM user_connections WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM user_connections WHERE id LIKE 'conn_seed_%'")
    suspend fun deleteSeedConnections()

    @Query("DELETE FROM user_connections")
    suspend fun clearAll()
}

@Dao
interface SavedPostDao {
    @Query("SELECT * FROM saved_posts ORDER BY savedAt DESC")
    fun observeAll(): Flow<List<SavedPostEntity>>

    @Query("SELECT * FROM saved_posts WHERE targetId = :targetId LIMIT 1")
    suspend fun getById(targetId: String): SavedPostEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: SavedPostEntity)

    @Query("DELETE FROM saved_posts WHERE targetId = :targetId")
    suspend fun deleteById(targetId: String)

    @Query("DELETE FROM saved_posts")
    suspend fun clearAll()
}

@Dao
interface FeedbackReportDao {
    @Query("SELECT * FROM feedback_reports ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<FeedbackReportEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: FeedbackReportEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<FeedbackReportEntity>)

    @Query("UPDATE feedback_reports SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: String, status: String)

    @Query("DELETE FROM feedback_reports")
    suspend fun clearAll()
}

