package com.example.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import com.example.i18n.AppI18n
import kotlinx.coroutines.flow.Flow

object ReceiptStatus {
    const val PENDING = "PENDING"
    const val APPROVED = "APPROVED"
    const val REJECTED = "REJECTED"
}

object ReceiptAiRisk {
    const val LOW = "LOW"
    const val MEDIUM = "MEDIUM"
    const val HIGH = "HIGH"
    const val PENDING = "PENDING"
}

@Entity(
    tableName = "payment_receipts",
    indices = [Index(value = ["transactionRef"], unique = true)],
)
data class PaymentReceiptEntity(
    @PrimaryKey val id: String,
    val sellerName: String,
    val sellerPhone: String,
    val payerName: String = "",
    val deviceId: String,
    val planType: String,
    val amountKz: Long,
    val transactionRef: String,
    val receiptImagePath: String,
    val txDateTime: String = "",
    val bankChannel: String = "",
    val aiRiskLevel: String = ReceiptAiRisk.PENDING,
    val aiDossierSummary: String = "",
    val destinationMatches: Boolean = false,
    val fileSha256: String = "",
    val txFingerprint: String = "",
    val status: String = ReceiptStatus.PENDING,
    val rejectionReason: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val reviewedAt: Long? = null,
)

object WalletTxType {
    const val TOPUP = "TOPUP"
    const val BONUS = "BONUS"
    const val REFERRAL_BONUS = "REFERRAL_BONUS"
    const val TRANSFER_IN = "TRANSFER_IN"
    const val TRANSFER_OUT = "TRANSFER_OUT"
    const val PLAN_PURCHASE = "PLAN_PURCHASE"
    const val SPONSOR_AD = "SPONSOR_AD"
}

@Entity(tableName = "wallet_transactions")
data class WalletTransactionEntity(
    @PrimaryKey val id: String,
    val deviceId: String,
    val type: String,
    val amountKz: Long,
    val description: String,
    val createdAt: Long = System.currentTimeMillis(),
    val syncStatus: String = "SYNCED",
)

@Entity(tableName = "app_notifications")
data class AppNotificationEntity(
    @PrimaryKey val id: String,
    val title: String,
    val message: String,
    val category: String = "SYSTEM",
    val targetProductId: String? = null,
    val openComments: Boolean = false,
    val suggestedTitle: String? = null,
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val productId: String? = null,
    val feedPostId: String? = null,
) {
    fun resolveProductId(): String? =
        productId?.trim()?.takeIf { it.isNotBlank() }
            ?: targetProductId?.trim()?.takeIf {
                it.isNotBlank() && !it.startsWith("SOCIAL:") && !it.startsWith("MENU:")
            }

    fun resolveFeedPostId(): String? =
        feedPostId?.trim()?.takeIf { it.isNotBlank() }
            ?: targetProductId?.trim()?.takeIf { it.startsWith("SOCIAL:") }
                ?.substringAfterLast(":")?.trim()?.takeIf { it.isNotBlank() }
}

@Entity(tableName = "search_demands")
data class SearchDemandEntity(
    @PrimaryKey val termKey: String,
    val displayTerm: String,
    val province: String = "Todas",
    val municipality: String = "Todos",
    val searchesCount: Int = 1,
    val lastSearchedAt: Long = System.currentTimeMillis(),
    val lastNotifiedAt: Long = 0L,
)

object AdminRoles {
    const val PRIMARY_ADMIN_EMAIL = "diik7noticias@gmail.com"
    const val SUPER_ADMIN = "SUPER_ADMIN"
    const val FINANCE = "FINANCE"
    const val VERIFIER = "VERIFIER"
    const val MODERATOR = "MODERATOR"
    const val CUSTOM = "CUSTOM"

    fun label(role: String): String = when (role) {
        SUPER_ADMIN -> AppI18n.get("Administrador Principal")
        FINANCE -> AppI18n.get("Gestor Financeiro")
        VERIFIER -> AppI18n.get("Verificador de BI")
        MODERATOR -> AppI18n.get("Moderador de Vitrine")
        else -> AppI18n.get("Função Personalizada")
    }
}

@Entity(tableName = "admin_config")
data class AdminConfigEntity(
    @PrimaryKey val id: Int = 1,
    val adminEmail: String = AdminRoles.PRIMARY_ADMIN_EMAIL,
    val passwordHash: String = "",
    val hasAdminPassword: Boolean = false,
    val paymentIban: String = "AO06 0000 0000 0000 0000 0000 0",
    val paymentExpressPhone: String = "923 000 000",
    val paymentBeneficiary: String = "Konexão Administração",
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "admin_members")
data class AdminMemberEntity(
    @PrimaryKey val email: String,
    val displayName: String = "",
    val passwordHash: String = "",
    val role: String = AdminRoles.MODERATOR,
    val canReviewPayments: Boolean = false,
    val canReviewBi: Boolean = false,
    val canModerateProducts: Boolean = false,
    val canManagePaymentInfo: Boolean = false,
    val canManageAdmins: Boolean = false,
    val isPrimary: Boolean = false,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    fun roleLabel(): String = AdminRoles.label(role)

    fun permissionsSummary(): String {
        val perms = buildList {
            if (canReviewPayments) add(AppI18n.get("Pagamentos"))
            if (canReviewBi) add(AppI18n.get("BI/Selfie"))
            if (canModerateProducts) add(AppI18n.get("Moderação"))
            if (canManagePaymentInfo) add(AppI18n.get("IBAN/Express"))
            if (canManageAdmins) add(AppI18n.get("Gerir Equipa"))
        }
        return if (perms.isEmpty()) AppI18n.get("Apenas leitura (Resumo)") else perms.joinToString(" • ")
    }
}

@Dao
interface PaymentReceiptDao {
    @Query("SELECT * FROM payment_receipts ORDER BY createdAt DESC")
    fun observeAllReceipts(): Flow<List<PaymentReceiptEntity>>

    @Query("SELECT * FROM payment_receipts WHERE status = 'PENDING' ORDER BY createdAt ASC")
    fun observePendingReceipts(): Flow<List<PaymentReceiptEntity>>

    @Query("SELECT * FROM payment_receipts WHERE id = :id LIMIT 1")
    suspend fun getReceiptById(id: String): PaymentReceiptEntity?

    @Query("SELECT * FROM payment_receipts WHERE deviceId = :deviceId ORDER BY createdAt DESC")
    suspend fun getReceiptsByDeviceSnapshot(deviceId: String): List<PaymentReceiptEntity>

    @Query("SELECT COUNT(*) FROM payment_receipts WHERE transactionRef = :txRef")
    suspend fun countByTransactionRef(txRef: String): Int

    @Query("SELECT COUNT(*) FROM payment_receipts WHERE fileSha256 != '' AND fileSha256 = :fileSha256")
    suspend fun countByFileSha256(fileSha256: String): Int

    @Query("SELECT COUNT(*) FROM payment_receipts WHERE txFingerprint != '' AND txFingerprint = :txFingerprint")
    suspend fun countByTxFingerprint(txFingerprint: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReceipt(receipt: PaymentReceiptEntity)

    @Query("UPDATE payment_receipts SET status = :status, rejectionReason = :reason, reviewedAt = :reviewedAt, amountKz = :amountKz WHERE id = :id")
    suspend fun updateStatusAndAmount(id: String, status: String, reason: String, reviewedAt: Long, amountKz: Long)

    @Query("UPDATE payment_receipts SET status = :status, rejectionReason = :reason, reviewedAt = :reviewedAt WHERE id = :id")
    suspend fun updateStatus(id: String, status: String, reason: String, reviewedAt: Long)

    @Query("DELETE FROM payment_receipts")
    suspend fun clearAll()
}

@Dao
interface AppNotificationDao {
    @Query("SELECT * FROM app_notifications ORDER BY createdAt DESC")
    fun observeNotifications(): Flow<List<AppNotificationEntity>>

    @Query("SELECT COUNT(*) FROM app_notifications WHERE isRead = 0")
    fun observeUnreadCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: AppNotificationEntity)

    @Query("SELECT * FROM app_notifications WHERE id = :id LIMIT 1")
    suspend fun getNotificationById(id: String): AppNotificationEntity?

    @Query("SELECT * FROM app_notifications WHERE targetProductId = :targetId OR productId = :targetId OR feedPostId = :targetId ORDER BY createdAt DESC LIMIT 1")
    suspend fun getLatestByTargetProductId(targetId: String): AppNotificationEntity?

    @Query("UPDATE app_notifications SET isRead = 1 WHERE id = :id")
    suspend fun markAsRead(id: String)

    @Query("UPDATE app_notifications SET isRead = 1")
    suspend fun markAllAsRead()

    @Query("SELECT * FROM app_notifications ORDER BY createdAt DESC")
    suspend fun getAllSnapshot(): List<AppNotificationEntity>

    @Query("SELECT * FROM app_notifications WHERE isRead = 1")
    suspend fun getReadSnapshot(): List<AppNotificationEntity>

    @Query("DELETE FROM app_notifications WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM app_notifications WHERE isRead = 1")
    suspend fun deleteReadNotifications()

    @Query("SELECT COUNT(*) FROM app_notifications WHERE category = 'CONNECTION_POST' AND title = :title AND createdAt >= :sinceMs")
    suspend fun countConnectionPostsByTitleSince(title: String, sinceMs: Long): Int

    @Query("DELETE FROM app_notifications WHERE createdAt < :cutoffMs")
    suspend fun deleteOlderThan(cutoffMs: Long)

    @Query("DELETE FROM app_notifications")
    suspend fun clearAll()
}

@Dao
interface AdminConfigDao {
    @Query("SELECT * FROM admin_config WHERE id = 1 LIMIT 1")
    fun observeConfig(): Flow<AdminConfigEntity?>

    @Query("SELECT * FROM admin_config WHERE id = 1 LIMIT 1")
    suspend fun getConfigSnapshot(): AdminConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveConfig(config: AdminConfigEntity)
}

@Dao
interface AdminMemberDao {
    @Query("SELECT * FROM admin_members ORDER BY isPrimary DESC, createdAt ASC")
    fun observeAllMembers(): Flow<List<AdminMemberEntity>>

    @Query("SELECT * FROM admin_members ORDER BY isPrimary DESC, createdAt ASC")
    suspend fun getAllMembersSnapshot(): List<AdminMemberEntity>

    @Query("SELECT * FROM admin_members WHERE email = :email LIMIT 1")
    suspend fun getMemberByEmail(email: String): AdminMemberEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMember(member: AdminMemberEntity)

    @Query("DELETE FROM admin_members WHERE email = :email")
    suspend fun deleteMember(email: String)
}

@Dao
interface SearchDemandDao {
    @Query("SELECT * FROM search_demands ORDER BY searchesCount DESC, lastSearchedAt DESC LIMIT 12")
    fun observeTopDemands(): Flow<List<SearchDemandEntity>>

    @Query("SELECT * FROM search_demands ORDER BY searchesCount DESC, lastSearchedAt DESC LIMIT 50")
    fun observeAllDemands(): Flow<List<SearchDemandEntity>>

    @Query("SELECT * FROM search_demands WHERE :province = 'Todas' OR province = :province OR province = 'Todas' ORDER BY CASE WHEN province = :province THEN 0 ELSE 1 END, searchesCount DESC, lastSearchedAt DESC LIMIT 10")
    fun observeTopDemandsByProvince(province: String): Flow<List<SearchDemandEntity>>

    @Query("SELECT * FROM search_demands WHERE termKey = :termKey LIMIT 1")
    suspend fun getByTermKey(termKey: String): SearchDemandEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDemand(demand: SearchDemandEntity)
}

@Dao
interface WalletTransactionDao {
    @Query("SELECT * FROM wallet_transactions ORDER BY createdAt DESC LIMIT 60")
    fun observeTransactions(): Flow<List<WalletTransactionEntity>>

    @Query("SELECT * FROM wallet_transactions ORDER BY createdAt DESC")
    suspend fun getAllTransactionsSnapshot(): List<WalletTransactionEntity>

    @Query("SELECT * FROM wallet_transactions WHERE id = :id LIMIT 1")
    suspend fun getTransactionById(id: String): WalletTransactionEntity?

    @Query("SELECT * FROM wallet_transactions WHERE syncStatus = 'PENDING' ORDER BY createdAt ASC")
    suspend fun getPendingTransactions(): List<WalletTransactionEntity>

    @Query("UPDATE wallet_transactions SET syncStatus = :status WHERE id = :id")
    suspend fun updateSyncStatus(id: String, status: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(tx: WalletTransactionEntity)

    @Query("DELETE FROM wallet_transactions")
    suspend fun clearAll()
}

object AdminAuditAction {
    const val APPROVE_RECEIPT = "APPROVE_RECEIPT"
    const val REJECT_RECEIPT = "REJECT_RECEIPT"
    const val APPROVE_BI = "APPROVE_BI"
    const val REJECT_BI = "REJECT_BI"
    const val DELETE_OFFER = "DELETE_OFFER"
    const val DELETE_POST = "DELETE_POST"
    const val RESOLVE_REPORT = "RESOLVE_REPORT"
    const val UPDATE_PAYMENT_INFO = "UPDATE_PAYMENT_INFO"
    const val SAVE_ADMIN_MEMBER = "SAVE_ADMIN_MEMBER"
    const val REMOVE_ADMIN_MEMBER = "REMOVE_ADMIN_MEMBER"
    const val TOGGLE_FORCE_UPDATE = "TOGGLE_FORCE_UPDATE"
    const val SEND_BROADCAST = "SEND_BROADCAST"
}

@Entity(tableName = "admin_audit_logs")
data class AdminAuditLogEntity(
    @PrimaryKey val id: String,
    val actorEmail: String,
    val actorRole: String,
    val actionType: String,
    val targetLabel: String,
    val details: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Dao
interface AdminAuditLogDao {
    @Query("SELECT * FROM admin_audit_logs ORDER BY createdAt DESC LIMIT 300")
    fun observeAll(): Flow<List<AdminAuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: AdminAuditLogEntity)

    @Query("DELETE FROM admin_audit_logs WHERE createdAt < :cutoffMs")
    suspend fun clearOlderThan(cutoffMs: Long)
}

