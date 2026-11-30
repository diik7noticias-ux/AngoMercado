package com.example.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

object SellerPlanType {
    const val TRIAL = "TRIAL"
    const val DAILY = "DAILY"
    const val WEEKLY = "WEEKLY"
    const val MONTHLY = "MONTHLY"
    const val WALLET_TOPUP = "WALLET_TOPUP"
}

object SellerTier {
    const val BASIC = "BASIC"
    const val VERIFIED = "VERIFIED"
    const val COMPANY = "COMPANY"
}

object AccountType {
    const val PERSON = "PERSON"
    const val STORE = "STORE"
}

object BiVerificationStatus {
    const val NONE = "NONE"
    const val PENDING = "PENDING"
    const val VERIFIED = "VERIFIED"
    const val REJECTED = "REJECTED"
}

@Entity(tableName = "seller_profile")
data class SellerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val deviceId: String = "",
    val accountNumber: String = "",
    val sellerTier: String = SellerTier.BASIC,
    val accountType: String = AccountType.PERSON,
    val companyNif: String = "",
    val name: String,
    val bio: String = "",
    val contact: String,
    val originProvince: String,
    val originMunicipality: String,
    val targetProvince: String,
    val targetMunicipality: String,
    val avatarPath: String = "",
    val planType: String = SellerPlanType.TRIAL,
    val planStartedAt: Long = System.currentTimeMillis(),
    val planExpiresAt: Long = System.currentTimeMillis() + (7L * 24 * 60 * 60 * 1000L),
    val walletBalanceKz: Long = 0L,
    val verificationBonusGranted: Boolean = false,
    val lastSensitiveEditAt: Long = 0L,
    val biNumber: String = "",
    val biPhotoPath: String = "",
    val biBackPhotoPath: String = "",
    val selfiePhotoPath: String = "",
    val biStatus: String = BiVerificationStatus.NONE,
    val biRejectionReason: String = "",
    val aiVerificationSummary: String = "",
    val pinHash: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val referredBy: String = "",
    val connectionsCount: Int = 0,
) {
    fun isPlanActive(now: Long = System.currentTimeMillis()): Boolean = now < planExpiresAt

    fun remainingDays(now: Long = System.currentTimeMillis()): Int {
        val diff = planExpiresAt - now
        if (diff <= 0L) return 0
        val dayMs = 24L * 60 * 60 * 1000L
        return ((diff + dayMs - 1) / dayMs).toInt().coerceAtLeast(1)
    }

    fun canEditSensitiveInfo(now: Long = System.currentTimeMillis()): Boolean {
        if (lastSensitiveEditAt <= 0L) return true
        val cooldownMs = 30L * 24 * 60 * 60 * 1000L
        return (now - lastSensitiveEditAt) >= cooldownMs
    }

    fun daysUntilNextSensitiveEdit(now: Long = System.currentTimeMillis()): Int {
        if (lastSensitiveEditAt <= 0L) return 0
        val cooldownMs = 30L * 24 * 60 * 60 * 1000L
        val remaining = cooldownMs - (now - lastSensitiveEditAt)
        if (remaining <= 0L) return 0
        val dayMs = 24L * 60 * 60 * 1000L
        return ((remaining + dayMs - 1) / dayMs).toInt().coerceAtLeast(1)
    }

    fun isStoreAccount(): Boolean = accountType == AccountType.STORE || sellerTier == SellerTier.COMPANY

    fun isPersonAccount(): Boolean = !isStoreAccount()

    fun isCompanyAccount(): Boolean = isStoreAccount()

    fun isVerifiedSeller(): Boolean = biStatus == BiVerificationStatus.VERIFIED

    fun publicRoleBadge(): String = if (isStoreAccount()) "Loja Oficial" else "Membro"

    fun tierLabel(): String = when {
        isStoreAccount() && isVerifiedSeller() -> "Loja Oficial Verificada"
        isStoreAccount() -> "Loja ou Empresa"
        isVerifiedSeller() -> "Membro Verificado"
        else -> "Membro"
    }

    fun dailyPublishLimit(): Int = when {
        isStoreAccount() && isVerifiedSeller() -> 10
        isVerifiedSeller() -> 5
        else -> 3
    }

    fun maxHumanConnectionsLimit(): Int = when {
        isStoreAccount() && isVerifiedSeller() -> 1000
        isStoreAccount() -> 500
        isVerifiedSeller() -> 200
        else -> 50
    }
}

@Dao
interface SellerProfileDao {
    @Query("SELECT * FROM seller_profile WHERE id = 1 LIMIT 1")
    fun observeProfile(): Flow<SellerProfileEntity?>

    @Query("SELECT * FROM seller_profile WHERE id = 1 LIMIT 1")
    suspend fun getProfileSnapshot(): SellerProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveProfile(profile: SellerProfileEntity)

    @Query("DELETE FROM seller_profile")
    suspend fun clearProfile()
}
