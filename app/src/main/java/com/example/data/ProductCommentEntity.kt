package com.example.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "product_comments",
    indices = [Index(value = ["productId"])],
)
data class ProductCommentEntity(
    @PrimaryKey val id: String,
    val productId: String,
    val authorName: String,
    val authorLocation: String = "",
    val text: String,
    val parentCommentId: String? = null,
    val isSellerReply: Boolean = false,
    val authorActorId: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

object ProductReactionType {
    const val NONE = ""
    const val LIKE = "LIKE"
    const val FIRE = "FIRE"
}

@Entity(tableName = "user_product_interactions")
data class UserProductInteractionEntity(
    @PrimaryKey val productId: String,
    val reactionType: String = ProductReactionType.NONE,
    val hasCommented: Boolean = false,
    val hasViewed: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Dao
interface ProductCommentDao {
    @Query("SELECT * FROM product_comments WHERE productId = :productId ORDER BY createdAt ASC")
    fun observeCommentsForProduct(productId: String): Flow<List<ProductCommentEntity>>

    @Query("SELECT COUNT(*) FROM product_comments WHERE productId = :productId")
    suspend fun getCommentsCountForProduct(productId: String): Int

    @Query("SELECT COUNT(*) FROM product_comments WHERE productId = :productId AND authorActorId IN (:actorIds) AND (parentCommentId IS NULL OR isSellerReply = 0)")
    suspend fun countUserCommentsForProduct(productId: String, actorIds: List<String>): Int

    @Query("SELECT COUNT(*) FROM product_comments WHERE productId = :productId AND parentCommentId = :parentCommentId AND isSellerReply = 1")
    suspend fun countSellerRepliesToParent(productId: String, parentCommentId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComment(comment: ProductCommentEntity)

    @Query("DELETE FROM product_comments WHERE id = :commentId")
    suspend fun deleteComment(commentId: String)

    @Query("DELETE FROM product_comments WHERE productId = :productId")
    suspend fun deleteAllForProduct(productId: String)
}

@Dao
interface UserInteractionDao {
    @Query("SELECT * FROM user_product_interactions WHERE productId = :productId LIMIT 1")
    suspend fun getInteraction(productId: String): UserProductInteractionEntity?

    @Query("SELECT * FROM user_product_interactions")
    suspend fun getAllInteractionsSnapshot(): List<UserProductInteractionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInteraction(interaction: UserProductInteractionEntity)
}
