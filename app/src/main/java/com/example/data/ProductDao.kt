package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {
    @Query("SELECT * FROM products ORDER BY isFeatured DESC, sellerVerified DESC, createdAt DESC")
    fun observeAllProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    fun observeProductById(id: String): Flow<ProductEntity?>

    @Query("SELECT * FROM products ORDER BY isFeatured DESC, sellerVerified DESC, createdAt DESC")
    suspend fun getAllProductsSnapshot(): List<ProductEntity>

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun getProductById(id: String): ProductEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: ProductEntity)

    @Query("UPDATE products SET isFeatured = :isFeatured WHERE id = :id")
    suspend fun updateFeatured(id: String, isFeatured: Boolean)

    @Query("UPDATE products SET isFeatured = :isFeatured, sponsoredUntil = :sponsoredUntil WHERE id = :id")
    suspend fun updateSponsor(id: String, isFeatured: Boolean, sponsoredUntil: Long)

    @Query("UPDATE products SET isFeatured = :isFeatured, sponsoredUntil = :sponsoredUntil, sponsorScope = :sponsorScope, expiresAt = :expiresAt WHERE id = :id")
    suspend fun updateSponsorWithScope(id: String, isFeatured: Boolean, sponsoredUntil: Long, sponsorScope: String, expiresAt: Long)

    @Query("UPDATE products SET likesCount = :likesCount, userLiked = :userLiked WHERE id = :id")
    suspend fun updateLike(id: String, likesCount: Int, userLiked: Boolean)

    @Query("UPDATE products SET firesCount = :firesCount, userFired = :userFired WHERE id = :id")
    suspend fun updateFire(id: String, firesCount: Int, userFired: Boolean)

    @Query("UPDATE products SET reactionsJson = :reactionsJson, userReactionEmoji = :userReactionEmoji, likesCount = :likesCount, userLiked = :userLiked, firesCount = :firesCount, userFired = :userFired WHERE id = :id")
    suspend fun updateEmojiReaction(
        id: String,
        reactionsJson: String,
        userReactionEmoji: String,
        likesCount: Int,
        userLiked: Boolean,
        firesCount: Int,
        userFired: Boolean,
    )

    @Query("UPDATE products SET commentsCount = :commentsCount WHERE id = :id")
    suspend fun updateCommentsCount(id: String, commentsCount: Int)

    @Query("UPDATE products SET commentsCount = :commentsCount, userCommented = :userCommented WHERE id = :id")
    suspend fun updateCommentsAndUserFlag(id: String, commentsCount: Int, userCommented: Boolean)

    @Query("UPDATE products SET viewsCount = viewsCount + 1 WHERE id = :id")
    suspend fun incrementViewsCount(id: String)

    @Query("UPDATE products SET viewsCount = :viewsCount WHERE id = :id")
    suspend fun updateViewsCount(id: String, viewsCount: Int)

    @Query("UPDATE products SET viewsCount = :viewsCount, regionReachJson = :regionReachJson WHERE id = :id")
    suspend fun updateViewsAndRegions(id: String, viewsCount: Int, regionReachJson: String)

    @Query("UPDATE products SET regionReachJson = :regionReachJson WHERE id = :id")
    suspend fun updateRegionReachJson(id: String, regionReachJson: String)

    @Query("UPDATE products SET expiresAt = :newExpiresAt WHERE id = :id")
    suspend fun renewProduct(id: String, newExpiresAt: Long)

    @Query("UPDATE products SET sellerVerified = :verified")
    suspend fun updateAllSellerVerified(verified: Boolean)

    @Query("UPDATE products SET authorConnectionsCount = :count WHERE sellerContact = :sellerContact AND :sellerContact != ''")
    suspend fun updateAuthorConnectionsCount(sellerContact: String, count: Int)

    @Query("SELECT COUNT(*) FROM products WHERE createdAt >= :sinceTimestamp")
    fun observeCountCreatedSince(sinceTimestamp: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM products WHERE createdAt >= :sinceTimestamp")
    suspend fun countCreatedSince(sinceTimestamp: Long): Int

    @Query("UPDATE products SET isFeatured = 0, sponsorScope = 'LOCAL' WHERE isFeatured = 1 AND sponsoredUntil > 0 AND sponsoredUntil <= :now")
    suspend fun deactivateExpiredSponsors(now: Long): Int

    @Query("SELECT * FROM products WHERE expiresAt > 0 AND expiresAt <= :staleBeforeMs")
    suspend fun getStaleExpiredProducts(staleBeforeMs: Long): List<ProductEntity>

    @Query("DELETE FROM products WHERE expiresAt > 0 AND expiresAt <= :staleBeforeMs")
    suspend fun deleteStaleExpiredProducts(staleBeforeMs: Long): Int

    @Query("UPDATE products SET title = :title, description = :description, priceKwanza = :priceKwanza, priceOnRequest = :priceOnRequest, isNegotiable = :isNegotiable WHERE id = :id")
    suspend fun updateProductContent(
        id: String,
        title: String,
        description: String,
        priceKwanza: Long,
        priceOnRequest: Boolean,
        isNegotiable: Boolean,
    )

    @Query("DELETE FROM products WHERE id = :id")
    suspend fun deleteProductById(id: String)
}
