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
    const val STORE = "STORE"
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

object DocumentVerificationType {
    const val BI_PERSONAL = "BI_PERSONAL"
    const val STORE_NIF = "STORE_NIF"
    const val COMPANY_DOCS = "COMPANY_DOCS"
}

data class CompanyDocumentSpec(
    val roleKey: String,
    val label: String,
)

val MANDATORY_COMPANY_DOCUMENTS = listOf(
    CompanyDocumentSpec("nif_doc", "NIF da Empresa"),
    CompanyDocumentSpec("certidao_comercial", "Certidão Comercial"),
    CompanyDocumentSpec("ficha_matricula", "Ficha de Matrícula"),
    CompanyDocumentSpec("diario_republica", "Diário da República"),
    CompanyDocumentSpec("estatuto", "Estatuto"),
    CompanyDocumentSpec("certificado_admissibilidade", "Certificado de Admissibilidade"),
    CompanyDocumentSpec("alvara_comercial", "Alvará Comercial"),
)

val MANDATORY_COMPANY_DOC_KEYS: Set<String> = MANDATORY_COMPANY_DOCUMENTS.map { it.roleKey }.toSet()

fun documentRoleLabel(role: String): String = when (role.trim().lowercase()) {
    "bi_front" -> "BI Frente"
    "bi_back" -> "BI Verso"
    "selfie" -> "Selfie"
    "nif_doc" -> "NIF da Empresa"
    "certidao_comercial", "certidao" -> "Certidão Comercial"
    "ficha_matricula" -> "Ficha de Matrícula"
    "diario_republica" -> "Diário da República"
    "estatuto", "estatutos" -> "Estatuto"
    "certificado_admissibilidade" -> "Certificado de Admissibilidade"
    "alvara_comercial", "alvara" -> "Alvará Comercial"
    else -> if (role.startsWith("extra_")) "Documento extra" else role.replace("_", " ").replaceFirstChar { it.uppercase() }
}

fun generateSecureAccessCode(): String {
    val rnd = java.security.SecureRandom()
    val part1 = 1000 + rnd.nextInt(9000)
    val part2 = 1000 + rnd.nextInt(9000)
    return "KNX-$part1-$part2"
}

@Entity(tableName = "seller_profile")
data class SellerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val deviceId: String = "",
    val accountNumber: String = "",
    val accessCode: String = generateSecureAccessCode(),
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
    val maritalStatus: String = "",
    val documentExpiresAt: Long = System.currentTimeMillis() + (5L * 365L * 24L * 60L * 60L * 1000L),
) {
    fun isDocumentValid(now: Long = System.currentTimeMillis()): Boolean = now < documentExpiresAt

    fun documentRemainingDays(now: Long = System.currentTimeMillis()): Int {
        val diff = documentExpiresAt - now
        if (diff <= 0L) return 0
        val dayMs = 24L * 60 * 60 * 1000L
        return ((diff + dayMs - 1) / dayMs).toInt().coerceAtLeast(1)
    }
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

    fun isStoreAccount(): Boolean = accountType == AccountType.STORE || sellerTier == SellerTier.COMPANY || sellerTier == SellerTier.STORE

    fun isPersonAccount(): Boolean = !isStoreAccount()

    fun isCompanyAccount(): Boolean = sellerTier == SellerTier.COMPANY

    fun isVerifiedSeller(): Boolean = biStatus == BiVerificationStatus.VERIFIED

    fun resolvedUserType(): String = when {
        sellerTier == SellerTier.COMPANY -> SellerTier.COMPANY
        sellerTier == SellerTier.STORE || accountType == AccountType.STORE -> SellerTier.STORE
        isVerifiedSeller() || sellerTier == SellerTier.VERIFIED -> SellerTier.VERIFIED
        else -> SellerTier.BASIC
    }

    fun publicRoleBadge(): String = when (resolvedUserType()) {
        SellerTier.COMPANY -> "Empresa"
        SellerTier.STORE -> "Loja"
        SellerTier.VERIFIED -> "Verificado"
        else -> "Básico"
    }

    fun tierLabel(): String = when (resolvedUserType()) {
        SellerTier.COMPANY -> "Empresa"
        SellerTier.STORE -> "Loja"
        SellerTier.VERIFIED -> "Verificado"
        else -> "Básico"
    }

    fun dailyPublishLimit(): Int = when (resolvedUserType()) {
        SellerTier.COMPANY -> 20
        SellerTier.STORE -> 10
        SellerTier.VERIFIED -> 5
        else -> 5
    }

    fun maxHumanConnectionsLimit(): Int = when (resolvedUserType()) {
        SellerTier.COMPANY -> 5000
        SellerTier.STORE -> 1000
        SellerTier.VERIFIED -> 300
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
