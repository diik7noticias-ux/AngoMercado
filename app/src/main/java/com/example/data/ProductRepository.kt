package com.example.data

import android.net.Uri
import com.example.i18n.AppI18n
import com.example.util.InputSanitizer
import com.example.util.PublishAttachmentCodec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.UUID

data class PublishProductRequest(
    val title: String,
    val description: String,
    val priceKwanza: Long,
    val priceOnRequest: Boolean,
    val isNegotiable: Boolean,
    val category: String,
    val location: String,
    val sellerName: String,
    val sellerContact: String,
    val alternativeContact: String = "",
    val sellerAvatarPath: String = "",
    val sellerVerified: Boolean = false,
    val originProvince: String,
    val originMunicipality: String,
    val targetProvince: String,
    val targetMunicipality: String,
    val isFeatured: Boolean,
    val sponsorDays: Int = 0,
    val sponsorScope: String = SponsorScope.LOCAL,
    val mediaType: ProductMediaType,
    val mediaUris: List<Uri>,
    val postMode: String = ProductPostMode.SELL,
)

data class PublishEligibility(
    val canPublish: Boolean,
    val isPlanActive: Boolean,
    val remainingDays: Int,
    val planType: String,
    val todayCount: Int,
    val dailyLimit: Int = ProductRepository.DAILY_PUBLISH_LIMIT,
    val reason: String? = null,
)

class ProductRepository(
    private val dao: ProductDao,
    private val sellerProfileDao: SellerProfileDao,
    private val commentDao: ProductCommentDao,
    private val receiptDao: PaymentReceiptDao,
    private val notificationDao: AppNotificationDao,
    private val adminConfigDao: AdminConfigDao,
    private val adminMemberDao: AdminMemberDao,
    private val searchDemandDao: SearchDemandDao,
    private val walletTransactionDao: WalletTransactionDao,
    private val userInteractionDao: UserInteractionDao,
    val mediaStorage: LocalMediaStorage,
    private val cloudClient: SupabaseCloudClient? = null,
    private val aiReceiptAnalyzer: AiReceiptAnalyzer = PlaceholderAiReceiptAnalyzer(),
    private val onReceiptStatusChanged: ((PaymentReceiptEntity) -> Unit)? = null,
    private val context: android.content.Context? = null,
    private val syncQueueManager: com.example.worker.SyncQueueManager? = null,
    private val onOfflineAction: ((String) -> Unit)? = null,
    private val socialFeedPostDao: SocialFeedPostDao? = null,
    private val connectionDao: UserConnectionDao? = null,
    private val onNewNotification: ((AppNotificationEntity) -> Unit)? = null,
    private val adminAuditLogDao: AdminAuditLogDao? = null,
) {
    companion object {
        const val BASIC_DAILY_LIMIT = 3
        const val VERIFIED_DAILY_LIMIT = 5
        const val DAILY_PUBLISH_LIMIT = 5
        const val DAILY_PRICE_KZ = 50L
        const val WEEKLY_PRICE_KZ = 150L
        const val MONTHLY_PRICE_KZ = 450L
        const val VERIFIED_WELCOME_BONUS_DT = 300L
        const val MIN_TOPUP_DT = 100L
        const val SPONSOR_PRICE_12H_DT = 50L
        const val SPONSOR_PRICE_1D_DT = 100L
        const val SPONSOR_PRICE_3D_DT = 300L
        const val SPONSOR_PRICE_7D_DT = 600L
        const val SPONSOR_AD_PRICE_KZ = 100L
        const val MIN_TRANSFER_DT = 10L
        const val REFERRAL_BONUS_DT = 100L
        const val DEMAND_NOTIFY_COOLDOWN_MS = 24L * 60L * 60L * 1000L
        const val DEMAND_MIN_SEARCH_COUNT_TO_NOTIFY = 3
        const val NOTIFICATION_TTL_MS = 48L * 60L * 60L * 1000L
        private val SECURE_RANDOM = java.security.SecureRandom()

        fun planCostDt(planType: String): Long = when (planType) {
            SellerPlanType.MONTHLY -> MONTHLY_PRICE_KZ
            SellerPlanType.WEEKLY -> WEEKLY_PRICE_KZ
            SellerPlanType.DAILY -> DAILY_PRICE_KZ
            else -> WEEKLY_PRICE_KZ
        }

        fun planDurationDays(planType: String): Long = when (planType) {
            SellerPlanType.MONTHLY -> 30L
            SellerPlanType.WEEKLY -> 7L
            SellerPlanType.DAILY -> 1L
            else -> 7L
        }

        fun planLabel(planType: String): String = when (planType) {
            SellerPlanType.MONTHLY -> "Plano Mensal (30 dias)"
            SellerPlanType.WEEKLY -> "Plano Semanal (7 dias)"
            SellerPlanType.DAILY -> "Plano Diário (24 horas)"
            else -> "Plano Semanal (7 dias)"
        }

        fun sponsorCostForHours(hours: Int): Long = when {
            hours <= 12 -> SPONSOR_PRICE_12H_DT
            hours <= 24 -> SPONSOR_PRICE_1D_DT
            hours <= 72 -> SPONSOR_PRICE_3D_DT
            else -> SPONSOR_PRICE_7D_DT
        }

        fun sponsorCostForDays(days: Int): Long = when {
            days <= 0 -> 0L
            days == 1 -> SPONSOR_PRICE_1D_DT
            days == 3 -> SPONSOR_PRICE_3D_DT
            days >= 7 -> SPONSOR_PRICE_7D_DT
            else -> days * SPONSOR_PRICE_1D_DT
        }

        fun boostCostForScopeAndDays(scope: String, days: Int): Long {
            val validDays = days.coerceIn(1, 30)
            val nationalCost = sponsorCostForDays(validDays)
            return if (scope == SponsorScope.NATIONAL) {
                nationalCost
            } else {
                (nationalCost / 2L).coerceAtLeast(SPONSOR_PRICE_12H_DT)
            }
        }
    }

    @Volatile
    private var activeAdminEmail: String = ""

    @Volatile
    private var activeAdminPasswordHash: String = ""

    private val notifStateStore: com.example.util.NotificationStateStore? =
        context?.let { com.example.util.NotificationStateStore(it) }

    private val securePrefs: SecurePrefsManager? by lazy {
        context?.let { SecurePrefsManager(it) }
    }

    private suspend fun ensureCloudDeviceSecret(profile: SellerProfileEntity): String {
        val cloud = cloudClient?.takeIf { it.isConfigured } ?: return ""
        val cached = securePrefs?.getDeviceSecret().orEmpty()
        if (cached.isNotBlank()) {
            cloud.setUserDeviceSession(profile.deviceId, cached)
            return cached
        }
        val issued = cloud.issueDeviceSecretSql(profile.deviceId, profile.pinHash).getOrDefault("")
        if (issued.isNotBlank()) {
            securePrefs?.saveDeviceSecret(issued)
        } else {
            cloud.setUserDeviceSession(profile.deviceId)
        }
        return issued
    }

    fun clearAdminSession() {
        activeAdminEmail = ""
        activeAdminPasswordHash = ""
        securePrefs?.clearAdminJwt()
        cloudClient?.clearAdminSession()
    }

    val isCloudConfigured: Boolean
        get() = cloudClient?.isConfigured == true

    val allProducts: Flow<List<ProductEntity>> = dao.observeAllProducts()
    val sellerProfile: Flow<SellerProfileEntity?> = sellerProfileDao.observeProfile()
    val allReceipts: Flow<List<PaymentReceiptEntity>> = receiptDao.observeAllReceipts()
    val pendingReceipts: Flow<List<PaymentReceiptEntity>> = receiptDao.observePendingReceipts()
    val notifications: Flow<List<AppNotificationEntity>> = notificationDao.observeNotifications()
    val unreadNotificationsCount: Flow<Int> = notificationDao.observeUnreadCount()
    val adminConfig: Flow<AdminConfigEntity?> = adminConfigDao.observeConfig()
    val adminMembers: Flow<List<AdminMemberEntity>> = adminMemberDao.observeAllMembers()
    val adminAuditLogs: Flow<List<AdminAuditLogEntity>> = adminAuditLogDao?.observeAll() ?: emptyFlow()
    val topSearchDemands: Flow<List<SearchDemandEntity>> = searchDemandDao.observeTopDemands()
    val allSearchDemands: Flow<List<SearchDemandEntity>> = searchDemandDao.observeAllDemands()
    val walletTransactions: Flow<List<WalletTransactionEntity>> = walletTransactionDao.observeTransactions()

    fun observeTopDemandsByProvince(province: String): Flow<List<SearchDemandEntity>> =
        searchDemandDao.observeTopDemandsByProvince(province.ifBlank { "Todas" })

    fun observeProduct(id: String): Flow<ProductEntity?> = dao.observeProductById(id)

    suspend fun ensureProductLoaded(productId: String): ProductEntity? {
        if (productId.isBlank()) return null
        dao.getProductById(productId)?.let { return it }
        val cloud = cloudClient?.takeIf { it.isConfigured } ?: return null
        val remote = cloud.fetchProductByIdCloud(productId).getOrNull() ?: return null
        dao.insertProduct(remote)
        return remote
    }

    fun observeComments(productId: String): Flow<List<ProductCommentEntity>> =
        commentDao.observeCommentsForProduct(productId)

    fun observeTodayPublishCount(): Flow<Int> {
        val since24h = System.currentTimeMillis() - (24L * 60 * 60 * 1000L)
        return dao.observeCountCreatedSince(since24h)
    }

    suspend fun getAllProductsSnapshot(): List<ProductEntity> = dao.getAllProductsSnapshot()

    fun resolveMediaFile(filename: String): File? = mediaStorage.getMediaFile(filename)

    fun resolveShareUri(filename: String): Uri? = mediaStorage.getShareUri(filename)

    suspend fun getTotalStorageBytes(): Long = mediaStorage.getTotalStorageBytes()

    suspend fun getSellerProfile(): SellerProfileEntity? = sellerProfileDao.getProfileSnapshot()

    // --- CLOUD SYNC ---

    private suspend fun upsertMergedRemoteProduct(
        remote: ProductEntity,
        local: ProductEntity?,
        interaction: UserProductInteractionEntity?,
        cloudReaction: String,
        remoteRegions: Map<String, Int>,
    ) {
        val effectiveReaction = interaction?.reactionType?.takeIf { it.isNotBlank() } ?: cloudReaction

        if (cloudReaction.isNotBlank() && interaction?.reactionType != cloudReaction) {
            userInteractionDao.upsertInteraction(
                (interaction ?: UserProductInteractionEntity(productId = remote.id)).copy(
                    reactionType = cloudReaction,
                    updatedAt = System.currentTimeMillis(),
                ),
            )
        }

        val mergedUserLiked = effectiveReaction == ProductReactionType.LIKE || (local?.userLiked == true)
        val mergedUserFired = effectiveReaction == ProductReactionType.FIRE || (local?.userFired == true)
        val mergedUserCommented = (interaction?.hasCommented == true) || (local?.userCommented == true)

        val localRegions = local?.regionReachMap().orEmpty()
        val mergedRegions = if (remoteRegions.isNotEmpty() || localRegions.isNotEmpty()) {
            val combined = linkedMapOf<String, Int>()
            (remoteRegions.keys + localRegions.keys).forEach { reg ->
                val best = maxOf(remoteRegions[reg] ?: 0, localRegions[reg] ?: 0)
                if (best > 0) combined[reg] = best
            }
            ProductEntity.encodeIntMapJson(combined)
        } else {
            "{}"
        }

        val merged = if (local != null) {
            remote.copy(
                userLiked = mergedUserLiked,
                userFired = mergedUserFired,
                userCommented = mergedUserCommented,
                likesCount = maxOf(remote.likesCount, local.likesCount),
                firesCount = maxOf(remote.firesCount, local.firesCount),
                commentsCount = maxOf(remote.commentsCount, local.commentsCount),
                viewsCount = maxOf(remote.viewsCount, local.viewsCount),
                regionReachJson = mergedRegions,
                authorConnectionsCount = maxOf(remote.authorConnectionsCount, local.authorConnectionsCount),
                reactionsJson = local.reactionsJson,
                userReactionEmoji = local.userReactionEmoji.ifBlank {
                    when {
                        mergedUserLiked -> "❤️"
                        mergedUserFired -> "🔥"
                        else -> ""
                    }
                },
            )
        } else {
            remote.copy(
                userLiked = mergedUserLiked,
                userFired = mergedUserFired,
                userCommented = mergedUserCommented,
                regionReachJson = mergedRegions,
                userReactionEmoji = when {
                    mergedUserLiked -> "❤️"
                    mergedUserFired -> "🔥"
                    else -> ""
                },
            )
        }
        dao.insertProduct(merged)
    }

    suspend fun syncSingleProductFromCloud(
        productId: String,
        actorIds: List<String> = emptyList(),
    ): Result<Boolean> {
        val cleanId = productId.trim()
        if (cleanId.isBlank()) return Result.success(false)
        val cloud = cloudClient?.takeIf { it.isConfigured } ?: return Result.success(false)
        val remoteRes = cloud.fetchProductByIdCloud(cleanId)
        val remote = remoteRes.getOrElse { return Result.failure(it) } ?: return Result.success(false)

        val cleanActors = actorIds.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        val cloudReaction = if (cleanActors.isNotEmpty()) {
            cloud.fetchActorReactionsCloud(cleanActors).getOrDefault(emptyMap())[cleanId].orEmpty()
        } else {
            ""
        }
        val interaction = userInteractionDao.getAllInteractionsSnapshot().firstOrNull { it.productId == cleanId }
        val remoteRegions = cloud.fetchRegionalReachForProducts(listOf(cleanId)).getOrDefault(emptyMap())[cleanId].orEmpty()
        val local = dao.getProductById(cleanId)
        upsertMergedRemoteProduct(remote, local, interaction, cloudReaction, remoteRegions)
        return Result.success(true)
    }

    suspend fun syncVitrineFromCloud(
        actorIds: List<String> = emptyList(),
        fullSync: Boolean = false,
    ): Result<Int> {
        pruneExpiredNotifications()
        val cloud = cloudClient ?: return Result.success(dao.getAllProductsSnapshot().size)
        if (!cloud.isConfigured) return Result.success(dao.getAllProductsSnapshot().size)

        val cleanActors = actorIds.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        val cloudReactions = if (cleanActors.isNotEmpty()) {
            cloud.fetchActorReactionsCloud(cleanActors).getOrDefault(emptyMap())
        } else {
            emptyMap()
        }
        val localInteractions = userInteractionDao.getAllInteractionsSnapshot().associateBy { it.productId }

        val productsRes = cloud.fetchActiveProducts(limit = if (fullSync) 600 else 40)
        productsRes.onSuccess { remoteList ->
            val remoteIds = remoteList.map { it.id }
            val regionalReachMap = if (remoteIds.isNotEmpty()) {
                cloud.fetchRegionalReachForProducts(remoteIds).getOrDefault(emptyMap())
            } else {
                emptyMap()
            }

            remoteList.forEach { remote ->
                val local = dao.getProductById(remote.id)
                upsertMergedRemoteProduct(
                    remote = remote,
                    local = local,
                    interaction = localInteractions[remote.id],
                    cloudReaction = cloudReactions[remote.id].orEmpty(),
                    remoteRegions = regionalReachMap[remote.id].orEmpty(),
                )
            }
            if (fullSync && remoteList.size < 600) {
                val remoteIdSet = remoteIds.toHashSet()
                val nowMs = System.currentTimeMillis()
                val staleLocals = dao.getAllProductsSnapshot().filter { local ->
                    !remoteIdSet.contains(local.id) && (nowMs - local.createdAt) > 120_000L
                }
                for (stale in staleLocals) {
                    dao.deleteProductById(stale.id)
                }
            }
        }

        // Sync global payment coordinates without overwriting local admin credentials
        cloud.fetchAppConfig().onSuccess { remoteCfg ->
            if (remoteCfg != null) {
                val localCfg = adminConfigDao.getConfigSnapshot()
                adminConfigDao.saveConfig(
                    AdminConfigEntity(
                        id = 1,
                        adminEmail = localCfg?.adminEmail?.ifBlank { remoteCfg.adminEmail } ?: remoteCfg.adminEmail,
                        passwordHash = localCfg?.passwordHash ?: "",
                        hasAdminPassword = remoteCfg.hasAdminPassword || !localCfg?.passwordHash.isNullOrBlank(),
                        paymentIban = remoteCfg.paymentIban,
                        paymentExpressPhone = remoteCfg.paymentExpressPhone,
                        paymentBeneficiary = remoteCfg.paymentBeneficiary,
                        updatedAt = maxOf(localCfg?.updatedAt ?: 0L, remoteCfg.updatedAt),
                    ),
                )
            }
        }

        // Pull updates for this seller device (remote plan activation, BI decision, receipts, wallet, notifications)
        syncSellerReceiptsAndWalletFromCloud()

        cloud.fetchTopSearchDemands().onSuccess { remoteDemands ->
            remoteDemands.forEach { d -> searchDemandDao.upsertDemand(d) }
        }

        return productsRes.map { dao.getAllProductsSnapshot().size }
    }

    suspend fun syncSellerReceiptsAndWalletFromCloud() {
        val cloud = cloudClient ?: return
        if (!cloud.isConfigured) return
        val localProfile = sellerProfileDao.getProfileSnapshot() ?: return
        if (localProfile.deviceId.isBlank()) return

        val deviceSecret = ensureCloudDeviceSecret(localProfile)
        cloud.fetchSellerProfileCloud(localProfile.deviceId, localProfile.pinHash, deviceSecret).onSuccess { remoteProfile ->
            if (remoteProfile != null) {
                val hasPendingOutgoingWalletTx = walletTransactionDao.getPendingTransactions().any {
                    it.type == WalletTxType.TRANSFER_OUT
                }
                val ensuredAccount = remoteProfile.accountNumber.ifBlank {
                    localProfile.accountNumber.ifBlank { generateAccountNumber(remoteProfile.deviceId) }
                }
                if (remoteProfile.updatedAt >= localProfile.updatedAt) {
                    val cleaned = remoteProfile.copy(
                        id = 1,
                        accountNumber = ensuredAccount,
                        avatarPath = localProfile.avatarPath.ifBlank { remoteProfile.avatarPath },
                        maritalStatus = remoteProfile.maritalStatus.ifBlank { localProfile.maritalStatus },
                        biPhotoPath = remoteProfile.biPhotoPath.ifBlank { localProfile.biPhotoPath },
                        biBackPhotoPath = remoteProfile.biBackPhotoPath.ifBlank { localProfile.biBackPhotoPath },
                        selfiePhotoPath = remoteProfile.selfiePhotoPath.ifBlank { localProfile.selfiePhotoPath },
                        walletBalanceKz = if (hasPendingOutgoingWalletTx) {
                            localProfile.walletBalanceKz
                        } else {
                            remoteProfile.walletBalanceKz
                        },
                        pinHash = remoteProfile.pinHash.ifBlank { localProfile.pinHash },
                    )
                    sellerProfileDao.saveProfile(cleaned)
                    dao.updateAllSellerVerified(cleaned.isVerifiedSeller())
                } else if (!hasPendingOutgoingWalletTx) {
                    // Mesmo que o perfil local tenha sido editado recentemente (ex: avatar/bio),
                    // saldo, estado do BI e bónus vindos do servidor são autoritativos.
                    val resolvedBiStatus = if (
                        localProfile.biStatus == BiVerificationStatus.PENDING &&
                        remoteProfile.biStatus == BiVerificationStatus.NONE
                    ) {
                        localProfile.biStatus
                    } else {
                        remoteProfile.biStatus
                    }
                    val merged = localProfile.copy(
                        accountNumber = ensuredAccount,
                        maritalStatus = localProfile.maritalStatus.ifBlank { remoteProfile.maritalStatus },
                        walletBalanceKz = remoteProfile.walletBalanceKz,
                        verificationBonusGranted = localProfile.verificationBonusGranted || remoteProfile.verificationBonusGranted,
                        biStatus = resolvedBiStatus,
                        biRejectionReason = remoteProfile.biRejectionReason.ifBlank { localProfile.biRejectionReason },
                        sellerTier = if (resolvedBiStatus == BiVerificationStatus.VERIFIED) {
                            remoteProfile.sellerTier
                        } else {
                            localProfile.sellerTier
                        },
                        pinHash = localProfile.pinHash.ifBlank { remoteProfile.pinHash },
                    )
                    if (merged != localProfile) {
                        sellerProfileDao.saveProfile(merged)
                        dao.updateAllSellerVerified(merged.isVerifiedSeller())
                    }
                }
            }
        }

        cloud.fetchReceiptsForDeviceCloud(localProfile.deviceId, localProfile.pinHash, deviceSecret).onSuccess { remoteReceipts ->
            remoteReceipts.forEach { remote ->
                val existing = receiptDao.getReceiptById(remote.id)
                val preservedImagePath = existing?.receiptImagePath?.takeIf {
                    it.isNotBlank() && mediaStorage.getMediaFile(it)?.exists() == true
                } ?: remote.receiptImagePath
                val merged = remote.copy(receiptImagePath = preservedImagePath)

                val transitionedFromPending = existing != null &&
                    existing.status == ReceiptStatus.PENDING &&
                    (merged.status == ReceiptStatus.APPROVED || merged.status == ReceiptStatus.REJECTED)

                receiptDao.insertReceipt(merged)

                if (transitionedFromPending) {
                    onReceiptStatusChanged?.invoke(merged)
                }
            }
        }

        syncNotificationsFromCloud()

        cloud.fetchWalletTransactionsCloud(localProfile.deviceId, localProfile.pinHash, deviceSecret).onSuccess { remoteTxs ->
            remoteTxs.forEach { tx ->
                walletTransactionDao.insertTransaction(tx)
            }
        }
    }

    suspend fun syncCommentsFromCloud(productId: String, actorIds: List<String> = emptyList()) {
        val cloud = cloudClient ?: return
        if (!cloud.isConfigured) return
        val cleanActors = actorIds.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        cloud.fetchCommentsForProduct(productId).onSuccess { remoteComments ->
            remoteComments.forEach { c -> commentDao.insertComment(c) }
            val count = commentDao.getCommentsCountForProduct(productId)
            val existingInteraction = userInteractionDao.getInteraction(productId)
            val actorFoundInCloud = cleanActors.isNotEmpty() && remoteComments.any { c ->
                c.authorActorId in cleanActors && (c.parentCommentId.isNullOrBlank() || !c.isSellerReply)
            }
            val hasCommented = (existingInteraction?.hasCommented == true) || actorFoundInCloud
            if (actorFoundInCloud && existingInteraction?.hasCommented != true) {
                userInteractionDao.upsertInteraction(
                    (existingInteraction ?: UserProductInteractionEntity(productId = productId)).copy(
                        hasCommented = true,
                        updatedAt = System.currentTimeMillis(),
                    ),
                )
            }
            dao.updateCommentsAndUserFlag(productId, count, hasCommented)
        }
    }

    suspend fun syncAdminReceiptsFromCloud() {
        val cloud = cloudClient ?: return
        if (!cloud.isConfigured) return
        cloud.fetchAllReceiptsCloud(activeAdminEmail, activeAdminPasswordHash).onSuccess { remoteReceipts ->
            remoteReceipts.forEach { r -> receiptDao.insertReceipt(r) }
        }
        if (activeAdminEmail.isNotBlank()) {
            cloud.fetchAdminMembersSafe(activeAdminEmail, activeAdminPasswordHash).onSuccess { remoteMembers ->
                remoteMembers.forEach { m -> adminMemberDao.upsertMember(m) }
            }
        }
        cloud.fetchAppConfig().onSuccess { remoteCfg ->
            if (remoteCfg != null) {
                val localCfg = adminConfigDao.getConfigSnapshot()
                adminConfigDao.saveConfig(
                    AdminConfigEntity(
                        id = 1,
                        adminEmail = remoteCfg.adminEmail.ifBlank {
                            localCfg?.adminEmail?.ifBlank { AdminRoles.PRIMARY_ADMIN_EMAIL }
                                ?: AdminRoles.PRIMARY_ADMIN_EMAIL
                        },
                        passwordHash = localCfg?.passwordHash ?: "",
                        hasAdminPassword = remoteCfg.hasAdminPassword || !localCfg?.passwordHash.isNullOrBlank(),
                        paymentIban = remoteCfg.paymentIban,
                        paymentExpressPhone = remoteCfg.paymentExpressPhone,
                        paymentBeneficiary = remoteCfg.paymentBeneficiary,
                        updatedAt = maxOf(localCfg?.updatedAt ?: 0L, remoteCfg.updatedAt),
                    ),
                )
            }
        }
    }

    suspend fun testSupabaseConnection(): Result<String> {
        val cloud = cloudClient ?: return Result.failure(IllegalStateException(AppI18n.get("Cliente Supabase indisponível.")))
        return cloud.testConnection()
    }

    suspend fun recordMissedSearchDemand(
        query: String,
        province: String,
        municipality: String = "Todos",
    ) {
        val cleanDisplay = query.trim().replace(Regex("\\s+"), " ").take(50)
        if (!com.example.util.SearchDemandFilter.isEligibleCommercialQuery(cleanDisplay)) return
        val cleanTerm = cleanDisplay.lowercase()
        val cleanProv = province.trim().ifBlank { "Todas" }
        val cleanMun = municipality.trim().ifBlank { "Todos" }
        val termKey = "${com.example.util.SearchDemandFilter.normalize(cleanTerm)}__${cleanProv.lowercase()}"

        val now = System.currentTimeMillis()
        val localExisting = searchDemandDao.getByTermKey(termKey)
        val cloudExisting = cloudClient?.takeIf { it.isConfigured }?.fetchCloudSearchDemandByKey(termKey)

        val latestCount = maxOf(localExisting?.searchesCount ?: 0, cloudExisting?.searchesCount ?: 0)
        val newCount = latestCount + 1
        val lastNotified = maxOf(localExisting?.lastNotifiedAt ?: 0L, cloudExisting?.lastNotifiedAt ?: 0L)
        val shouldNotify = newCount >= DEMAND_MIN_SEARCH_COUNT_TO_NOTIFY &&
            (now - lastNotified) >= DEMAND_NOTIFY_COOLDOWN_MS

        val demand = SearchDemandEntity(
            termKey = termKey,
            displayTerm = cleanDisplay,
            province = cleanProv,
            municipality = cleanMun,
            searchesCount = newCount,
            lastSearchedAt = now,
            lastNotifiedAt = if (shouldNotify) now else lastNotified,
        )
        searchDemandDao.upsertDemand(demand)
        cloudClient?.takeIf { it.isConfigured }?.upsertSearchDemand(demand)
        notifStateStore?.markSelfDemand(cleanDisplay)

        if (shouldNotify) {
            val provHint = if (demand.province != "Todas") " em ${demand.province}" else ""
            val notif = AppNotificationEntity(
                id = "demand_" + UUID.randomUUID().toString().take(8),
                title = "🔎 Clientes procuram \"$cleanDisplay\"",
                message = "$newCount utilizadores procuraram \"$cleanDisplay\"$provHint sem resultados. Tem este item para publicar?",
                category = "DEMAND",
                suggestedTitle = cleanDisplay,
                isRead = false,
                createdAt = now,
            )
            // Não inserir localmente para quem pesquisou; apenas enviar para lojas na nuvem.
            cloudClient?.takeIf { it.isConfigured }?.pushNotificationCloud("ALL_SELLERS", notif)
        }
    }

    // --- SELLER PROFILE & BI ---

    suspend fun saveSellerProfile(
        profile: SellerProfileEntity,
        rawPin: String = "",
        inviteCode: String = "",
    ) {
        val existing = sellerProfileDao.getProfileSnapshot()
        val deviceId = profile.deviceId.ifBlank {
            existing?.deviceId?.ifBlank { generateDeviceId() } ?: generateDeviceId()
        }
        val initialAccountNumber = profile.accountNumber.ifBlank {
            existing?.accountNumber?.ifBlank { generateAccountNumber(deviceId) } ?: generateAccountNumber(deviceId)
        }
        val computedPinHash = if (rawPin.isNotBlank()) {
            require(InputSanitizer.isValidSellerPin(rawPin.trim())) {
                AppI18n.get("O PIN de segurança deve ter entre 6 e 8 dígitos numéricos.")
            }
            InputSanitizer.preHashSellerPin(rawPin.trim())
        } else {
            profile.pinHash.ifBlank { existing?.pinHash.orEmpty() }
        }
        val cleanName = InputSanitizer.requireSafeText(profile.name, "Nome", InputSanitizer.MAX_SELLER_NAME)
        val cleanBio = InputSanitizer.requireSafeText(profile.bio, "Biografia", InputSanitizer.MAX_BIO, required = false, allowNewlines = true)
        val cleanContact = InputSanitizer.sanitizePhone(profile.contact)
        val cleanBi = InputSanitizer.sanitizeBiNumber(profile.biNumber)
        val cleanInvite = InputSanitizer.sanitizeAccountNumber(inviteCode)

        val extraMarital = context?.let { ctx ->
            runCatching {
                SellerProfileExtrasStore.loadForSeller(
                    ctx,
                    profile.copy(deviceId = deviceId, contact = cleanContact),
                ).maritalStatus.trim()
            }.getOrDefault("")
        }.orEmpty()
        val resolvedMarital = profile.maritalStatus.ifBlank { existing?.maritalStatus.orEmpty() }.ifBlank { extraMarital }

        var normalized = if (existing != null) {
            profile.copy(
                deviceId = deviceId,
                accountNumber = initialAccountNumber,
                name = cleanName,
                bio = cleanBio,
                contact = cleanContact,
                sellerTier = profile.sellerTier.ifBlank { existing.sellerTier },
                companyNif = profile.companyNif.ifBlank { existing.companyNif },
                planType = profile.planType.ifBlank { existing.planType },
                planStartedAt = if (profile.planStartedAt > 0L) profile.planStartedAt else existing.planStartedAt,
                planExpiresAt = if (profile.planExpiresAt > 0L) profile.planExpiresAt else existing.planExpiresAt,
                walletBalanceKz = if (profile.walletBalanceKz > 0L) profile.walletBalanceKz else existing.walletBalanceKz,
                verificationBonusGranted = profile.verificationBonusGranted || existing.verificationBonusGranted,
                lastSensitiveEditAt = if (profile.lastSensitiveEditAt > 0L) profile.lastSensitiveEditAt else existing.lastSensitiveEditAt,
                biNumber = cleanBi.ifBlank { existing.biNumber },
                biPhotoPath = profile.biPhotoPath.ifBlank { existing.biPhotoPath },
                biBackPhotoPath = profile.biBackPhotoPath.ifBlank { existing.biBackPhotoPath },
                selfiePhotoPath = profile.selfiePhotoPath.ifBlank { existing.selfiePhotoPath },
                biStatus = if (profile.biStatus != BiVerificationStatus.NONE) profile.biStatus else existing.biStatus,
                biRejectionReason = profile.biRejectionReason.ifBlank { existing.biRejectionReason },
                aiVerificationSummary = profile.aiVerificationSummary.ifBlank { existing.aiVerificationSummary },
                pinHash = computedPinHash,
                referredBy = profile.referredBy.ifBlank { existing.referredBy },
                maritalStatus = resolvedMarital,
            )
        } else {
            profile.copy(
                deviceId = deviceId,
                accountNumber = initialAccountNumber,
                name = cleanName,
                bio = cleanBio,
                contact = cleanContact,
                biNumber = cleanBi,
                pinHash = computedPinHash,
                maritalStatus = resolvedMarital,
            )
        }

        val cloud = cloudClient?.takeIf { it.isConfigured }
        if (cloud != null) {
            try {
                var synced = false
                var attempt = 0
                var lastErr: Throwable? = null
                while (!synced && attempt < 3) {
                    val res = cloud.upsertSeller(normalized)
                    if (res.isSuccess) {
                        synced = true
                    } else {
                        val msg = res.exceptionOrNull()?.message.orEmpty()
                        val isAccountCollision = existing == null &&
                            (msg.contains("409") || msg.contains("23505")) &&
                            msg.contains("account_number", ignoreCase = true)
                        if (isAccountCollision) {
                            normalized = normalized.copy(accountNumber = generateAccountNumber(deviceId))
                            attempt++
                        } else {
                            lastErr = res.exceptionOrNull()
                            break
                        }
                    }
                }
                if (!synced) {
                    throw (lastErr ?: IllegalStateException(AppI18n.get("Não foi possível guardar a conta no servidor.")))
                }

                if (computedPinHash.isNotBlank()) {
                    val pinRes = cloud.setSellerPinSql(
                        deviceId = normalized.deviceId,
                        oldClientHash = existing?.pinHash.orEmpty(),
                        newClientHash = computedPinHash,
                    ).getOrThrow()
                    if (!pinRes.ok) {
                        val errMsg = if (pinRes.error == "RPC_NOT_FOUND") {
                            AppI18n.get("Função de segurança do PIN ainda não foi ativada no servidor.")
                        } else {
                            AppI18n.translateDynamic(pinRes.error.ifBlank { "Não foi possível guardar o PIN pessoal no servidor." })
                        }
                        throw IllegalStateException(errMsg)
                    }
                }
            } catch (t: Throwable) {
                if (existing == null) {
                    sellerProfileDao.clearProfile()
                }
                throw t
            }
        }

        sellerProfileDao.saveProfile(normalized)

        if (cloud != null && existing == null && cleanInvite.length >= 4) {
            val claimRes = cloud.claimReferralBonusSql(normalized.deviceId, cleanInvite).getOrNull()
            if (claimRes != null && claimRes.ok) {
                normalized = normalized.copy(referredBy = claimRes.inviterAccount)
                sellerProfileDao.saveProfile(normalized)
                addNotification(
                    title = "Código de Convite Aplicado!",
                    message = "O seu convite (${claimRes.inviterName}) foi validado e ${claimRes.inviterAccount} recebeu +$REFERRAL_BONUS_DT DT na carteira!",
                    category = "SYSTEM",
                )
            } else if (claimRes != null && claimRes.error != "RPC_NOT_FOUND" && claimRes.error.isNotBlank()) {
                addNotification(
                    title = "Convite não aplicado",
                    message = claimRes.error,
                    category = "SYSTEM",
                )
            }
        }
    }

    suspend fun saveSellerAvatar(uri: Uri): String = mediaStorage.saveAvatar(uri)

    suspend fun updateBasicAvatar(avatarUri: Uri): SellerProfileEntity {
        val profile = sellerProfileDao.getProfileSnapshot()
            ?: throw IllegalStateException(AppI18n.get("Inicie sessão primeiro."))
        val savedAvatar = mediaStorage.saveAvatar(avatarUri)
        if (profile.avatarPath.isNotBlank() && profile.avatarPath != savedAvatar) {
            mediaStorage.deleteFiles(listOf(profile.avatarPath))
        }
        val updated = profile.copy(
            avatarPath = savedAvatar,
            updatedAt = System.currentTimeMillis(),
        )
        sellerProfileDao.saveProfile(updated)
        cloudClient?.takeIf { it.isConfigured }?.upsertSeller(updated)
        return updated
    }

    suspend fun updateSellerBio(bio: String, maritalStatus: String? = null): SellerProfileEntity {
        val profile = sellerProfileDao.getProfileSnapshot()
            ?: throw IllegalStateException(AppI18n.get("Inicie sessão primeiro."))
        val cleanBio = InputSanitizer.requireSafeText(
            raw = bio,
            fieldLabel = "Biografia",
            maxLength = InputSanitizer.MAX_BIO,
            required = false,
            allowNewlines = true,
        )
        val cleanMarital = maritalStatus?.let { InputSanitizer.sanitizeText(it, 40) }
        val updated = profile.copy(
            bio = cleanBio,
            maritalStatus = cleanMarital ?: profile.maritalStatus,
            updatedAt = System.currentTimeMillis(),
        )
        sellerProfileDao.saveProfile(updated)
        cloudClient?.takeIf { it.isConfigured }?.upsertSeller(updated)
        return updated
    }

    suspend fun updateSellerMaritalStatus(maritalStatus: String): SellerProfileEntity {
        val profile = sellerProfileDao.getProfileSnapshot()
            ?: throw IllegalStateException(AppI18n.get("Inicie sessão primeiro."))
        val cleanMarital = InputSanitizer.sanitizeText(maritalStatus, 40)
        val updated = profile.copy(
            maritalStatus = cleanMarital,
            updatedAt = System.currentTimeMillis(),
        )
        sellerProfileDao.saveProfile(updated)
        cloudClient?.takeIf { it.isConfigured }?.upsertSeller(updated)
        return updated
    }

    suspend fun updateSensitiveProfile(
        name: String,
        contact: String,
        originProvince: String,
        originMunicipality: String,
        targetProvince: String,
        targetMunicipality: String,
        maritalStatus: String? = null,
    ): SellerProfileEntity {
        val profile = sellerProfileDao.getProfileSnapshot()
            ?: throw IllegalStateException(AppI18n.get("Inicie sessão primeiro."))
        val now = System.currentTimeMillis()
        if (!profile.canEditSensitiveInfo(now)) {
            val remaining = profile.daysUntilNextSensitiveEdit(now)
            throw IllegalStateException(AppI18n.format("Só pode alterar estes dados de 30 em 30 dias. Faltam %d dia(s).", remaining))
        }
        val cleanName = InputSanitizer.requireSafeText(name, "Nome", InputSanitizer.MAX_SELLER_NAME)
        val cleanContact = InputSanitizer.sanitizePhone(contact).trim()
        require(cleanContact.filter { it.isDigit() }.length >= 9) { AppI18n.get("Informe um número de telefone válido (mín. 9 dígitos).") }
        val cleanMarital = maritalStatus?.let { InputSanitizer.sanitizeText(it, 40) }

        val updated = profile.copy(
            name = cleanName,
            contact = cleanContact,
            originProvince = originProvince.ifBlank { "Luanda" },
            originMunicipality = InputSanitizer.sanitizeText(originMunicipality, InputSanitizer.MAX_LOCATION).ifBlank { "Luanda" },
            targetProvince = targetProvince.ifBlank { originProvince.ifBlank { "Luanda" } },
            targetMunicipality = InputSanitizer.sanitizeText(targetMunicipality, InputSanitizer.MAX_LOCATION)
                .ifBlank { originMunicipality.ifBlank { "Luanda" } },
            maritalStatus = cleanMarital ?: profile.maritalStatus,
            lastSensitiveEditAt = now,
            updatedAt = now,
        )
        val cloud = cloudClient?.takeIf { it.isConfigured }
        if (cloud != null) {
            cloud.upsertSeller(updated).getOrThrow()
        }
        sellerProfileDao.saveProfile(updated)
        return updated
    }

    suspend fun logoutSeller() {
        securePrefs?.clearDeviceSecret()
        cloudClient?.clearUserDeviceSession()
        sellerProfileDao.clearProfile()
        walletTransactionDao.clearAll()
        receiptDao.clearAll()
        notificationDao.clearAll()
    }

    suspend fun setSellerPin(oldPin: String, newPin: String): SellerProfileEntity {
        val profile = sellerProfileDao.getProfileSnapshot()
            ?: throw IllegalStateException(AppI18n.get("Inicie sessão primeiro."))
        val cleanNew = newPin.trim()
        require(InputSanitizer.isValidSellerPin(cleanNew)) {
            AppI18n.format("O PIN de segurança deve ter entre %d e %d dígitos numéricos.", InputSanitizer.MIN_SELLER_PIN, InputSanitizer.MAX_SELLER_PIN)
        }
        val newHash = InputSanitizer.preHashSellerPin(cleanNew)
        val oldHash = if (oldPin.isNotBlank()) InputSanitizer.preHashSellerPin(oldPin.trim()) else ""

        if (profile.pinHash.isNotBlank()) {
            require(oldHash == profile.pinHash) { AppI18n.get("O PIN atual está incorreto.") }
        }

        val cloud = cloudClient?.takeIf { it.isConfigured }
        if (cloud != null) {
            val sqlRes = cloud.setSellerPinSql(
                deviceId = profile.deviceId,
                oldClientHash = oldHash,
                newClientHash = newHash,
            ).getOrThrow()
            if (!sqlRes.ok && sqlRes.error != "RPC_NOT_FOUND") {
                throw IllegalStateException(AppI18n.translateDynamic(sqlRes.error.ifBlank { "Não foi possível guardar o PIN." }))
            }
        }

        val updated = profile.copy(pinHash = newHash, updatedAt = System.currentTimeMillis())
        sellerProfileDao.saveProfile(updated)
        return updated
    }

    suspend fun verifySellerRecovery(
        contact: String,
        pin: String = "",
        accountNumber: String = "",
    ): Result<SellerRecoverySqlOutcome> {
        val cleanPhone = InputSanitizer.sanitizePhone(contact)
        val cleanDigits = cleanPhone.filter { it.isDigit() }
        if (cleanDigits.length < 6) {
            return Result.failure(IllegalArgumentException(AppI18n.get("Insira um número de telefone válido.")))
        }
        val isAccessCode = pin.trim().startsWith("KNX", ignoreCase = true) || pin.trim().contains("-") || (pin.trim().length >= 8 && pin.trim().any { it.isLetter() })
        val clientPinHash = if (pin.isNotBlank() && !isAccessCode) InputSanitizer.preHashSellerPin(pin.trim()) else ""
        val cleanAccount = InputSanitizer.sanitizeAccountNumber(accountNumber)

        // Se for login com código de acesso (sem código mestre hardcoded!)
        if (isAccessCode) {
            val codeParam = pin.trim().uppercase()
            val cloud = cloudClient?.takeIf { it.isConfigured }
            if (cloud != null) {
                val rpcRes = cloud.verifySellerAccessCodeSql(cleanPhone, codeParam)
                val outcome = rpcRes.getOrNull()
                if (outcome != null && outcome.error != "RPC_NOT_FOUND") {
                    if (outcome.ok && outcome.seller != null) {
                        val merged = outcome.seller.copy(
                            accessCode = outcome.seller.accessCode.ifBlank { codeParam },
                        )
                        if (outcome.deviceSecret.isNotBlank()) {
                            securePrefs?.saveDeviceSecret(outcome.deviceSecret)
                            cloud.setUserDeviceSession(merged.deviceId, outcome.deviceSecret)
                        } else {
                            securePrefs?.clearDeviceSecret()
                            cloud.setUserDeviceSession(merged.deviceId)
                        }
                        loginWithExistingSeller(merged)
                        return Result.success(outcome.copy(seller = merged))
                    }
                    return Result.success(outcome)
                }
            }

            val local = sellerProfileDao.getProfileSnapshot()
            if (local != null && local.contact.filter { it.isDigit() }.takeLast(9) == cleanDigits.takeLast(9)) {
                if (local.accessCode.isNotBlank() && local.accessCode.equals(codeParam, ignoreCase = true)) {
                    loginWithExistingSeller(local)
                    return Result.success(SellerRecoverySqlOutcome(ok = true, seller = local))
                }
            }

            return Result.success(
                SellerRecoverySqlOutcome(
                    ok = false,
                    error = AppI18n.get("Código de acesso incorreto ou conta não encontrada."),
                ),
            )
        }

        val cloud = cloudClient?.takeIf { it.isConfigured }
        if (cloud != null) {
            val rpcRes = cloud.verifySellerRecoverySql(cleanPhone, clientPinHash, cleanAccount)
            val outcome = rpcRes.getOrNull()
            if (outcome != null && outcome.error != "RPC_NOT_FOUND") {
                if (outcome.ok && outcome.seller != null) {
                    val merged = outcome.seller.copy(pinHash = clientPinHash.ifBlank { outcome.seller.pinHash })
                    val prevDeviceId = sellerProfileDao.getProfileSnapshot()?.deviceId.orEmpty()
                    if (prevDeviceId.isNotBlank() && prevDeviceId != merged.deviceId) {
                        securePrefs?.clearDeviceSecret()
                        cloud.setUserDeviceSession(merged.deviceId)
                    }
                    loginWithExistingSeller(merged)
                    return Result.success(outcome.copy(seller = merged))
                }
                return Result.success(outcome)
            }
        }

        // Fallback local (quando offline ou antes do SQL novo)
        val local = sellerProfileDao.getProfileSnapshot()
        if (local != null && local.contact.filter { it.isDigit() }.endsWith(cleanDigits.takeLast(9))) {
            if (local.pinHash.isNotBlank()) {
                if (clientPinHash != local.pinHash) {
                    return Result.success(
                        SellerRecoverySqlOutcome(
                            ok = false,
                            requiresPin = true,
                            error = AppI18n.get("PIN de segurança incorreto."),
                        ),
                    )
                }
                loginWithExistingSeller(local)
                return Result.success(SellerRecoverySqlOutcome(ok = true, seller = local))
            } else {
                if (cleanAccount.isBlank() || !local.accountNumber.equals(cleanAccount, ignoreCase = true)) {
                    return Result.success(
                        SellerRecoverySqlOutcome(
                            ok = false,
                            requiresLegacyAccount = true,
                            error = AppI18n.get("Conta sem PIN definido. Confirme o seu Nº de Conta (ex: AM-123456)."),
                        ),
                    )
                }
                return Result.success(SellerRecoverySqlOutcome(ok = true, seller = local, needsPinSetup = true))
            }
        }

        return Result.success(
            SellerRecoverySqlOutcome(
                ok = false,
                error = AppI18n.get("Não foi possível validar os dados de recuperação."),
            ),
        )
    }

    suspend fun checkRecoveryCode(
        contact: String,
        accessCode: String,
    ): Result<SellerRecoverySqlOutcome> {
        val cleanPhone = InputSanitizer.sanitizePhone(contact)
        val cleanDigits = cleanPhone.filter { it.isDigit() }
        val cleanCode = accessCode.trim().uppercase()
        if (cleanDigits.length < 9 || cleanCode.length < 4) {
            return Result.success(
                SellerRecoverySqlOutcome(
                    ok = false,
                    error = AppI18n.get("Insira um número válido (9 dígitos) e o seu Código Master."),
                ),
            )
        }
        val cloud = cloudClient?.takeIf { it.isConfigured } ?: return Result.success(
            SellerRecoverySqlOutcome(ok = true),
        )
        val res = cloud.checkRecoveryCodeSql(cleanPhone, cleanCode)
        val outcome = res.getOrNull()
        if (outcome != null) {
            if (outcome.error == "RPC_NOT_FOUND") {
                return Result.success(SellerRecoverySqlOutcome(ok = true))
            }
            return Result.success(outcome)
        }
        return Result.failure(res.exceptionOrNull() ?: IllegalStateException(AppI18n.get("Sem ligação para validar o código.")))
    }

    suspend fun completeAccountRecovery(
        oldContact: String,
        accessCode: String,
        newContact: String,
        newPin: String,
    ): Result<SellerProfileEntity> {
        val cleanOld = oldContact.filter { it.isDigit() }
        val cleanCode = accessCode.trim()
        val cleanNew = InputSanitizer.sanitizePhone(newContact)
        val cleanPin = newPin.trim()

        if (cleanOld.length < 6 || cleanCode.isBlank() || cleanNew.filter { it.isDigit() }.length < 9) {
            return Result.failure(IllegalArgumentException(AppI18n.get("Insira os dados válidos para recuperação.")))
        }
        require(InputSanitizer.isValidSellerPin(cleanPin)) {
            AppI18n.format("O PIN pessoal deve ter entre %d e %d dígitos.", InputSanitizer.MIN_SELLER_PIN, InputSanitizer.MAX_SELLER_PIN)
        }
        val newPinHash = InputSanitizer.preHashSellerPin(cleanPin)

        val cloud = cloudClient?.takeIf { it.isConfigured }
        if (cloud != null) {
            val rpcRes = cloud.completeAccountRecoverySql(
                oldContact = oldContact,
                accessCode = cleanCode.uppercase(),
                newContact = cleanNew,
                newPinHash = newPinHash,
            )
            val outcome = rpcRes.getOrElse { err ->
                return Result.failure(err)
            }
            if (outcome.ok && outcome.seller != null) {
                val merged = outcome.seller.copy(
                    pinHash = newPinHash,
                    accessCode = outcome.seller.accessCode.ifBlank { cleanCode.uppercase() },
                )
                if (outcome.deviceSecret.isNotBlank()) {
                    securePrefs?.saveDeviceSecret(outcome.deviceSecret)
                    cloud.setUserDeviceSession(merged.deviceId, outcome.deviceSecret)
                } else {
                    securePrefs?.clearDeviceSecret()
                    cloud.setUserDeviceSession(merged.deviceId)
                }
                sellerProfileDao.saveProfile(merged)
                loginWithExistingSeller(merged)
                return Result.success(merged)
            }
            val msg = if (outcome.error == "RPC_NOT_FOUND") {
                AppI18n.get("Função de recuperação segura ainda não está disponível no servidor.")
            } else {
                AppI18n.translateDynamic(outcome.error.ifBlank { "Número anterior ou código de acesso incorretos." })
            }
            return Result.failure(IllegalStateException(msg))
        }

        val local = sellerProfileDao.getProfileSnapshot()
        if (local != null && local.contact.filter { it.isDigit() }.takeLast(9) == cleanOld.takeLast(9)) {
            if (local.accessCode.isNotBlank() && local.accessCode.equals(cleanCode, ignoreCase = true)) {
                val updated = local.copy(
                    contact = cleanNew,
                    pinHash = newPinHash,
                    updatedAt = System.currentTimeMillis(),
                )
                sellerProfileDao.saveProfile(updated)
                loginWithExistingSeller(updated)
                return Result.success(updated)
            }
        }

        return Result.failure(IllegalStateException(AppI18n.get("Número anterior ou código de acesso incorretos.")))
    }

    suspend fun loginWithExistingSeller(profile: SellerProfileEntity) {
        val currentDevice = profile.deviceId.ifBlank { generateDeviceId() }
        val wasMissingAccount = profile.accountNumber.isBlank()
        val accountNum = profile.accountNumber.ifBlank { generateAccountNumber(currentDevice) }
        val updated = profile.copy(
            id = 1,
            deviceId = currentDevice,
            accountNumber = accountNum,
            updatedAt = System.currentTimeMillis(),
        )
        sellerProfileDao.saveProfile(updated)
        dao.updateAllSellerVerified(updated.isVerifiedSeller())
        if (wasMissingAccount) {
            cloudClient?.takeIf { it.isConfigured }?.upsertSeller(updated)
        }
        ensureCloudDeviceSecret(updated)
        syncSellerReceiptsAndWalletFromCloud()
    }

    suspend fun getReferralStats(): ReferralStatsOutcome {
        val profile = sellerProfileDao.getProfileSnapshot() ?: return ReferralStatsOutcome(ok = false)
        val cloud = cloudClient?.takeIf { it.isConfigured } ?: return ReferralStatsOutcome(
            ok = false,
            referredBy = profile.referredBy,
        )
        return cloud.getReferralStatsSql(profile.deviceId).getOrElse {
            ReferralStatsOutcome(ok = false, referredBy = profile.referredBy)
        }
    }

    suspend fun findRecipientByAccount(accountQuery: String): Result<SellerProfileEntity?> {
        val clean = accountQuery.trim().uppercase()
        if (clean.length < 4) return Result.success(null)
        val cloud = cloudClient ?: return Result.failure(IllegalStateException(AppI18n.get("Cliente Supabase indisponível.")))
        if (!cloud.isConfigured) return Result.failure(IllegalStateException(AppI18n.get("Transferências entre contas requerem ligação ao Supabase.")))
        return cloud.fetchSellerByAccountNumber(clean)
    }

    suspend fun fetchPublicAuthorProfile(
        deviceId: String = "",
        contact: String = "",
    ): SellerProfileEntity? {
        val cloud = cloudClient?.takeIf { it.isConfigured } ?: return null
        if (deviceId.isNotBlank()) {
            cloud.fetchSellerProfileCloud(deviceId).getOrNull()?.let { return it }
        }
        if (contact.isNotBlank()) {
            cloud.fetchSellerByContact(contact).getOrNull()?.let { return it }
        }
        return null
    }

    suspend fun searchPublicSellers(query: String): List<SellerProfileEntity> {
        val merged = linkedMapOf<String, SellerProfileEntity>()
        sellerProfileDao.getProfileSnapshot()?.let { self ->
            if (self.name.isNotBlank()) {
                val key = self.deviceId.trim().ifBlank { self.name.trim().lowercase() }
                merged[key] = self
            }
        }
        val cloud = cloudClient?.takeIf { it.isConfigured }
        if (cloud != null) {
            cloud.searchPublicSellersCloud(query).getOrNull()?.forEach { seller ->
                if (seller.name.isNotBlank()) {
                    val key = seller.deviceId.trim().ifBlank { seller.name.trim().lowercase() }
                    if (!merged.containsKey(key)) {
                        merged[key] = seller
                    }
                }
            }
        }
        return merged.values.toList()
    }

    suspend fun recordAdminAuditLog(
        actorEmail: String,
        actorRole: String,
        actionType: String,
        targetLabel: String,
        details: String,
    ) {
        val dao = adminAuditLogDao ?: return
        val entry = AdminAuditLogEntity(
            id = "audit_${UUID.randomUUID()}",
            actorEmail = actorEmail.trim().ifBlank { "admin" },
            actorRole = actorRole.trim().ifBlank { AdminRoles.MODERATOR },
            actionType = actionType.trim(),
            targetLabel = targetLabel.trim().take(120),
            details = details.trim().take(400),
            createdAt = System.currentTimeMillis(),
        )
        runCatching { dao.insert(entry) }
    }

    suspend fun refreshSearchDemandsFromCloud(): Result<List<SearchDemandEntity>> {
        val cloud = cloudClient?.takeIf { it.isConfigured }
            ?: return Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
        return cloud.fetchTopSearchDemands().onSuccess { remote ->
            remote.forEach { d -> searchDemandDao.upsertDemand(d) }
        }
    }

    suspend fun sendGlobalBroadcastNotification(
        title: String,
        message: String,
        category: String = "SYSTEM",
    ): Result<Unit> {
        val cleanTitle = InputSanitizer.clampInput(title.trim(), 100)
        val cleanMessage = InputSanitizer.clampInput(message.trim(), 500)
        if (cleanTitle.length < 3) {
            return Result.failure(IllegalArgumentException(AppI18n.get("Insira um título com pelo menos 3 caracteres.")))
        }
        if (cleanMessage.length < 5) {
            return Result.failure(IllegalArgumentException(AppI18n.get("Insira uma mensagem com pelo menos 5 caracteres.")))
        }
        val safeCategory = when (category) {
            "PROMO", "DEMAND", "SYSTEM" -> category
            else -> "SYSTEM"
        }
        val notif = AppNotificationEntity(
            id = "bcast_" + UUID.randomUUID().toString().take(12),
            title = cleanTitle,
            message = cleanMessage,
            category = safeCategory,
            isRead = false,
            createdAt = System.currentTimeMillis(),
        )
        val cloud = cloudClient?.takeIf { it.isConfigured }
            ?: return Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
        return cloud.pushNotificationCloud("ALL_SELLERS", notif).onSuccess {
            runCatching { notificationDao.insertNotification(notif) }
        }
    }

    suspend fun ensureSellerAvatarCached(avatarPath: String) {
        val clean = avatarPath.trim()
        if (clean.isBlank()) return
        cloudClient?.takeIf { it.isConfigured }?.ensureAvatarCached(clean)
    }

    suspend fun transferDtToAccount(
        recipientAccount: String,
        amountDt: Long,
        note: String = "",
    ): DtTransferCloudResult {
        val sender = sellerProfileDao.getProfileSnapshot()
            ?: throw IllegalStateException(AppI18n.get("Inicie sessão primeiro."))
        require(sender.isVerifiedSeller()) {
            AppI18n.get("Verifique a sua conta (BI e Selfie) para ativar as transferências de DT.")
        }
        require(amountDt >= MIN_TRANSFER_DT) {
            AppI18n.format("O valor mínimo de transferência é %d DT.", MIN_TRANSFER_DT)
        }
        require(sender.walletBalanceKz >= amountDt) {
            AppI18n.format("Saldo insuficiente (%d DT disponíveis).", sender.walletBalanceKz)
        }
        val cleanTarget = recipientAccount.trim().uppercase()
        require(cleanTarget.length >= 4) { AppI18n.get("Informe o Número da Conta de destino (ex: AM-123456).") }
        require(cleanTarget != sender.accountNumber.uppercase() && cleanTarget != sender.deviceId.uppercase()) {
            AppI18n.get("Não pode transferir DT para a sua própria conta.")
        }

        val clientTxId = "tx_out_" + UUID.randomUUID().toString()
        val descNote = note.trim().takeIf { it.isNotBlank() }?.let { " • $it" } ?: ""
        val now = System.currentTimeMillis()

        val isOnline = com.example.util.NetworkUtils.isNetworkAvailable(context) && cloudClient?.isConfigured == true

        if (!isOnline) {
            // Guardar transação no Room com estado PENDING para envio em background
            val updatedBalance = sender.walletBalanceKz - amountDt
            val updatedSender = sender.copy(
                walletBalanceKz = updatedBalance,
                updatedAt = now,
            )
            sellerProfileDao.saveProfile(updatedSender)

            val pendingTx = WalletTransactionEntity(
                id = clientTxId,
                deviceId = sender.deviceId,
                type = WalletTxType.TRANSFER_OUT,
                amountKz = -amountDt,
                description = "Transferência para $cleanTarget$descNote",
                createdAt = now,
                syncStatus = "PENDING",
            )
            walletTransactionDao.insertTransaction(pendingTx)

            syncQueueManager?.scheduleWalletSync(
                txId = clientTxId,
                recipientAccount = cleanTarget,
                amountDt = amountDt,
                note = note,
            )

            onOfflineAction?.invoke(AppI18n.get("Sem internet. A sua ação será enviada automaticamente quando a rede voltar."))

            return DtTransferCloudResult(
                ok = true,
                senderNewBalance = updatedBalance,
                recipientName = cleanTarget,
                recipientAccount = cleanTarget,
                error = "",
            )
        }

        val cloud = cloudClient?.takeIf { it.isConfigured }
            ?: throw IllegalStateException(AppI18n.get("Transferências entre contas requerem ligação à internet e Supabase configurado."))

        val res = try {
            val deviceSecret = ensureCloudDeviceSecret(sender)
            cloud.transferDtCloud(
                senderDeviceId = sender.deviceId,
                recipientAccount = cleanTarget,
                amountDt = amountDt,
                note = note,
                pinHash = sender.pinHash,
                deviceSecret = deviceSecret,
            ).getOrThrow()
        } catch (e: Exception) {
            val noConnectionBeforeSend = e is java.net.UnknownHostException || e is java.net.ConnectException
            if (!noConnectionBeforeSend) {
                // Evita débito duplicado em caso de timeout após envio ou rejeição do servidor.
                runCatching { syncSellerReceiptsAndWalletFromCloud() }
                throw IllegalStateException(
                    AppI18n.get("Ligação instável durante a transferência. Verifique o saldo e o extrato antes de tentar novamente."),
                    e,
                )
            }
            // Sem ligação ao servidor: guardar no Room com estado PENDING e agendar Worker
            val updatedBalance = sender.walletBalanceKz - amountDt
            val updatedSender = sender.copy(
                walletBalanceKz = updatedBalance,
                updatedAt = now,
            )
            sellerProfileDao.saveProfile(updatedSender)

            val pendingTx = WalletTransactionEntity(
                id = clientTxId,
                deviceId = sender.deviceId,
                type = WalletTxType.TRANSFER_OUT,
                amountKz = -amountDt,
                description = "Transferência para $cleanTarget$descNote",
                createdAt = now,
                syncStatus = "PENDING",
            )
            walletTransactionDao.insertTransaction(pendingTx)

            syncQueueManager?.scheduleWalletSync(
                txId = clientTxId,
                recipientAccount = cleanTarget,
                amountDt = amountDt,
                note = note,
            )

            onOfflineAction?.invoke(AppI18n.get("Sem internet. A sua ação será enviada automaticamente quando a rede voltar."))

            return DtTransferCloudResult(
                ok = true,
                senderNewBalance = updatedBalance,
                recipientName = cleanTarget,
                recipientAccount = cleanTarget,
                error = "",
            )
        }

        if (!res.ok) {
            throw IllegalStateException(AppI18n.translateDynamic(res.error.ifBlank { "Não foi possível concluir a transferência." }))
        }

        val updatedSender = sender.copy(
            walletBalanceKz = res.senderNewBalance,
            updatedAt = now,
        )
        sellerProfileDao.saveProfile(updatedSender)

        val tx = WalletTransactionEntity(
            id = clientTxId,
            deviceId = sender.deviceId,
            type = WalletTxType.TRANSFER_OUT,
            amountKz = -amountDt,
            description = "Transferência para ${res.recipientName} (${res.recipientAccount})$descNote",
            createdAt = now,
            syncStatus = "SYNCED",
        )
        walletTransactionDao.insertTransaction(tx)
        val txUploadResult = cloud.upsertWalletTransactionCloud(tx, sender.pinHash)
        if (txUploadResult.isFailure) {
            // Transferência já foi concluída no servidor; agendar apenas o registo no extrato sem re-transferir.
            walletTransactionDao.updateSyncStatus(tx.id, "PENDING")
            syncQueueManager?.scheduleWalletSync(
                txId = tx.id,
                recipientAccount = "",
                amountDt = amountDt,
                note = note,
            )
        }
        return res
    }

    suspend fun checkPublishEligibility(): PublishEligibility {
        val profile = sellerProfileDao.getProfileSnapshot()
        val now = System.currentTimeMillis()
        val since24h = now - (24L * 60L * 60L * 1000L)

        if (profile == null) {
            return PublishEligibility(
                canPublish = false,
                isPlanActive = true,
                remainingDays = 0,
                planType = "",
                todayCount = 0,
                reason = AppI18n.get("Registe primeiro o seu perfil de vendedor."),
            )
        }

        val myPhone9 = profile.contact.filter { it.isDigit() }.takeLast(9)
        val todayCount = dao.getAllProductsSnapshot().count { product ->
            product.createdAt >= since24h && (
                (myPhone9.length >= 9 && product.sellerContact.filter { it.isDigit() }.takeLast(9) == myPhone9) ||
                    (profile.name.isNotBlank() && product.sellerName.equals(profile.name, ignoreCase = true))
                )
        }
        val limit = profile.dailyPublishLimit()
        val canPublish = todayCount < limit

        return PublishEligibility(
            canPublish = canPublish,
            isPlanActive = true,
            remainingDays = 99,
            planType = profile.sellerTier,
            todayCount = todayCount,
            dailyLimit = limit,
            reason = if (canPublish) {
                null
            } else {
                AppI18n.format(
                    "Atingiu o limite diário de %d publicações da sua conta (%s). Tente novamente amanhã ou evolua a sua conta.",
                    limit,
                    AppI18n.badgeOrTierDisplay(profile.tierLabel()),
                )
            },
        )
    }

    suspend fun submitBiVerification(
        biNumber: String,
        frontUri: Uri,
        backUri: Uri,
        selfieUri: Uri,
    ): SellerProfileEntity {
        val profile = sellerProfileDao.getProfileSnapshot()
            ?: throw IllegalStateException(AppI18n.get("Complete primeiro o seu perfil."))
        val verificationType = if (profile.sellerTier == SellerTier.STORE) {
            DocumentVerificationType.STORE_NIF
        } else {
            DocumentVerificationType.BI_PERSONAL
        }
        return submitDocumentVerification(
            verificationType = verificationType,
            biNumber = biNumber,
            companyNif = profile.companyNif,
            expectedName = profile.name,
            expectedBirthDate = "",
            roleUris = linkedMapOf(
                "bi_front" to frontUri,
                "bi_back" to backUri,
                "selfie" to selfieUri,
            ),
        )
    }

    suspend fun submitDocumentVerification(
        verificationType: String,
        biNumber: String,
        companyNif: String = "",
        expectedName: String = "",
        expectedBirthDate: String = "",
        roleUris: Map<String, Uri>,
    ): SellerProfileEntity {
        val cleanBi = InputSanitizer.sanitizeBiNumber(biNumber)
        val cleanNif = companyNif.filter { it.isDigit() }
        val profile = sellerProfileDao.getProfileSnapshot()
            ?: throw IllegalStateException(AppI18n.get("Complete primeiro o seu perfil."))

        when (verificationType) {
            DocumentVerificationType.BI_PERSONAL -> {
                require(cleanBi.length >= 6) { AppI18n.get("Digite um número de Bilhete de Identidade válido.") }
                require(roleUris.containsKey("bi_front") && roleUris.containsKey("bi_back") && roleUris.containsKey("selfie")) {
                    AppI18n.get("Capture frente do BI, verso do BI e selfie diretamente com a câmara.")
                }
            }
            DocumentVerificationType.STORE_NIF -> {
                require(cleanBi.length >= 6) { AppI18n.get("Digite um número de BI do proprietário válido.") }
                if (cleanNif.isNotBlank()) {
                    require(cleanNif.length >= 8) { AppI18n.get("Digite um NIF válido com pelo menos 8 dígitos.") }
                }
                require(
                    roleUris.containsKey("bi_front") &&
                        roleUris.containsKey("bi_back") &&
                        roleUris.containsKey("selfie"),
                ) {
                    AppI18n.get("Para Loja, capture BI (frente e verso) e selfie do proprietário com a câmara.")
                }
            }
            DocumentVerificationType.COMPANY_DOCS -> {
                require(cleanNif.length >= 8) { AppI18n.get("Digite um NIF empresarial válido com pelo menos 8 dígitos.") }
                val presentMandatory = MANDATORY_COMPANY_DOC_KEYS.count { roleUris.containsKey(it) }
                require(presentMandatory == MANDATORY_COMPANY_DOC_KEYS.size) {
                    AppI18n.format(
                        "Para Empresa, envie os 7 documentos obrigatórios (%d/7). Em falta destes documentos, registe-se como Loja.",
                        presentMandatory,
                    )
                }
            }
        }

        val oldFiles = listOf(profile.biPhotoPath, profile.biBackPhotoPath, profile.selfiePhotoPath)
            .filter { it.isNotBlank() }

        val savedByRole = linkedMapOf<String, String>()
        val fileByRole = linkedMapOf<String, File>()
        for ((role, uri) in roleUris) {
            val savedName = mediaStorage.saveDocumentImage("doc_$role", uri)
            savedByRole[role] = savedName
            mediaStorage.getMediaFile(savedName)?.let { fileByRole[role] = it }
        }
        val allSavedNames = savedByRole.values.toList()
        if (oldFiles.isNotEmpty()) {
            mediaStorage.deleteFiles(oldFiles)
        }

        val targetTier = when (verificationType) {
            DocumentVerificationType.COMPANY_DOCS -> SellerTier.COMPANY
            DocumentVerificationType.STORE_NIF -> SellerTier.STORE
            else -> SellerTier.VERIFIED
        }
        val targetAccountType = if (targetTier == SellerTier.STORE || targetTier == SellerTier.COMPANY) {
            AccountType.STORE
        } else {
            AccountType.PERSON
        }

        val cloud = cloudClient?.takeIf { it.isConfigured }
        var uploadedRolePaths: Map<String, String> = emptyMap()
        var outcome: DocumentAiVerificationOutcome? = null

        if (cloud != null) {
            val deviceSecret = ensureCloudDeviceSecret(profile)
            val uploadRes = cloud.uploadDocumentBundleToCloud(
                deviceId = profile.deviceId,
                roleFiles = fileByRole,
                pinHash = profile.pinHash,
                deviceSecret = deviceSecret,
            )
            uploadedRolePaths = uploadRes.getOrElse { err ->
                mediaStorage.deleteFiles(allSavedNames)
                throw IllegalStateException(AppI18n.format("Falha ao enviar os documentos para verificação segura: %s", err.message.orEmpty()))
            }

            val imagesBase64 = fileByRole.entries.mapNotNull { (role, file) ->
                runCatching {
                    val b64 = encodeImageFileBase64(file)
                    if (b64.isNotBlank()) role to b64 else null
                }.getOrNull()
            }

            outcome = cloud.invokeVerifyDocumentAiCloud(
                deviceId = profile.deviceId,
                verificationType = verificationType,
                documentNumber = cleanBi,
                companyNif = cleanNif,
                expectedName = expectedName.ifBlank { profile.name },
                expectedBirthDate = expectedBirthDate,
                imagesBase64 = imagesBase64,
                rolePaths = uploadedRolePaths,
                pinHash = profile.pinHash,
                deviceSecret = deviceSecret,
            ).getOrNull()
        }

        // Regra: A IA apenas RECOMENDA ('APPROVE' | 'REJECT' | 'MANUAL_REVIEW').
        // O estado final aguarda SEMPRE confirmação do Administrador ('PENDING') e os ficheiros ficam guardados.
        val finalStatus = BiVerificationStatus.PENDING
        val expiresAt = outcome?.expiresAtMs?.takeIf { it > 0L }
            ?: (System.currentTimeMillis() + (5L * 365L * 24L * 60L * 60L * 1000L))
        val recBadge = when (outcome?.aiRecommendation?.uppercase()) {
            "APPROVE" -> "Recomendação IA: Aprovar"
            "REJECT" -> "Recomendação IA: Rejeitar"
            else -> "Recomendação IA: Revisão Manual"
        }
        val confStr = outcome?.let { "${(it.aiConfidence * 100).toInt()}%" } ?: "N/D"
        val aiSummary = outcome?.summary?.ifBlank {
            "$recBadge ($confStr). ${outcome.aiReason}"
        } ?: "Documentos enviados e arquivados para revisão do Administrador."

        val cloudFrontPath = uploadedRolePaths["bi_front"] ?: uploadedRolePaths.values.firstOrNull().orEmpty()
        val cloudBackPath = uploadedRolePaths["bi_back"] ?: uploadedRolePaths.values.drop(1).firstOrNull().orEmpty()
        val cloudSelfiePath = uploadedRolePaths["selfie"] ?: uploadedRolePaths.values.drop(2).firstOrNull().orEmpty()

        val updated = profile.copy(
            companyNif = cleanNif.ifBlank { profile.companyNif },
            biNumber = cleanBi.ifBlank { outcome?.extractedDocNumber.orEmpty().ifBlank { profile.biNumber } },
            biPhotoPath = savedByRole["bi_front"] ?: allSavedNames.firstOrNull().orEmpty(),
            biBackPhotoPath = savedByRole["bi_back"] ?: allSavedNames.getOrNull(1).orEmpty(),
            selfiePhotoPath = savedByRole["selfie"] ?: allSavedNames.getOrNull(2).orEmpty(),
            biStatus = finalStatus,
            biRejectionReason = "",
            aiVerificationSummary = aiSummary,
            documentExpiresAt = expiresAt,
            updatedAt = System.currentTimeMillis(),
        )
        sellerProfileDao.saveProfile(updated)
        dao.updateAllSellerVerified(profile.isVerifiedSeller())

        // Se a Edge Function ainda não persistiu no servidor (ex: indisponível), garante registo remoto básico em PENDING
        if (cloud != null && outcome == null) {
            cloud.upsertSeller(
                updated.copy(
                    biPhotoPath = cloudFrontPath.ifBlank { updated.biPhotoPath },
                    biBackPhotoPath = cloudBackPath.ifBlank { updated.biBackPhotoPath },
                    selfiePhotoPath = cloudSelfiePath.ifBlank { updated.selfiePhotoPath },
                ),
            )
        }

        addNotification(
            title = "Documentos em Análise",
            message = "Os seus documentos foram recebidos e guardados com segurança. Um administrador irá confirmar a aprovação em breve.",
            category = "BI",
        )
        return sellerProfileDao.getProfileSnapshot() ?: updated
    }

    private fun encodeImageFileBase64(imageFile: File): String {
        val rawBytes = imageFile.readBytes()
        val decoded = android.graphics.BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
            ?: return android.util.Base64.encodeToString(rawBytes, android.util.Base64.NO_WRAP)
        val maxDim = 1280
        val scaled = if (decoded.width > maxDim || decoded.height > maxDim) {
            val ratio = minOf(maxDim.toFloat() / decoded.width, maxDim.toFloat() / decoded.height)
            val targetW = (decoded.width * ratio).toInt().coerceAtLeast(1)
            val targetH = (decoded.height * ratio).toInt().coerceAtLeast(1)
            android.graphics.Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                if (it !== decoded) decoded.recycle()
            }
        } else {
            decoded
        }
        val out = java.io.ByteArrayOutputStream()
        scaled.compress(android.graphics.Bitmap.CompressFormat.JPEG, 82, out)
        scaled.recycle()
        return android.util.Base64.encodeToString(out.toByteArray(), android.util.Base64.NO_WRAP)
    }

    private fun computeUriSha256(uri: Uri): String = runCatching {
        val md = java.security.MessageDigest.getInstance("SHA-256")
        context?.contentResolver?.openInputStream(uri)?.use { input ->
            val buf = ByteArray(8192)
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                md.update(buf, 0, read)
            }
        } ?: return ""
        md.digest().joinToString("") { "%02x".format(it) }
    }.getOrDefault("")

    suspend fun submitPaymentReceipt(
        planType: String,
        receiptUri: Uri,
    ): PaymentReceiptEntity {
        val profile = sellerProfileDao.getProfileSnapshot()
            ?: throw IllegalStateException(AppI18n.get("Complete primeiro o seu perfil de vendedor."))

        if (planType == SellerPlanType.WALLET_TOPUP) {
            require(profile.isStoreAccount() && profile.isVerifiedSeller()) {
                AppI18n.get("Apenas contas Loja ou Empresa verificadas podem carregar a carteira diretamente com comprovativo. Contas Pessoa podem receber DT e usar o saldo para impulsionar.")
            }
        }

        val originalSha256 = computeUriSha256(receiptUri)
        val savedImage = mediaStorage.saveDocumentImage("receipt", receiptUri)
        val imageFile = mediaStorage.getMediaFile(savedImage)
            ?: throw IllegalStateException(AppI18n.get("Não foi possível ler a imagem do comprovativo."))
        val fileSha256 = originalSha256.ifBlank { computeFileSha256(imageFile) }

        if (fileSha256.isNotBlank() && receiptDao.countByFileSha256(fileSha256) > 0) {
            mediaStorage.deleteFiles(listOf(savedImage))
            throw IllegalArgumentException(AppI18n.get("Este ficheiro de comprovativo já foi utilizado anteriormente."))
        }

        val cloud = cloudClient?.takeIf { it.isConfigured }
        if (cloud != null && fileSha256.isNotBlank()) {
            val dupCheck = cloud.checkReceiptFileHashExistsCloud(fileSha256)
                .getOrElse { err ->
                    mediaStorage.deleteFiles(listOf(savedImage))
                    throw IllegalStateException(AppI18n.get("Não foi possível validar o comprovativo no servidor. Verifique a ligação e tente novamente."), err)
                }
            if (dupCheck) {
                mediaStorage.deleteFiles(listOf(savedImage))
                throw IllegalArgumentException(AppI18n.get("Este ficheiro de comprovativo já foi utilizado noutro utilizador."))
            }
        }

        val receiptId = UUID.randomUUID().toString().take(12)
        val receiptDeviceSecret = if (cloud != null) ensureCloudDeviceSecret(profile) else ""
        val adminCfg = adminConfigDao.getConfigSnapshot()
        val aiResult = aiReceiptAnalyzer.analyzeReceipt(
            imageFile = imageFile,
            fileSha256 = fileSha256,
            planType = planType,
            expectedExpress = adminCfg?.paymentExpressPhone.orEmpty(),
            expectedIban = adminCfg?.paymentIban.orEmpty(),
            expectedBeneficiary = adminCfg?.paymentBeneficiary.orEmpty(),
        )
        if (aiResult.duplicate) {
            mediaStorage.deleteFiles(listOf(savedImage))
            throw IllegalArgumentException(
                AppI18n.translateDynamic(aiResult.duplicateMessage.ifBlank { "Este comprovativo já foi utilizado noutra conta." }),
            )
        }
        if (aiResult.aiAvailable && !aiResult.isValidReceipt) {
            mediaStorage.deleteFiles(listOf(savedImage))
            throw IllegalArgumentException(
                AppI18n.translateDynamic(aiResult.tamperReason.ifBlank { "A imagem não parece ser um comprovativo válido." }),
            )
        }
        if (!aiResult.aiAvailable && planType == SellerPlanType.WALLET_TOPUP) {
            mediaStorage.deleteFiles(listOf(savedImage))
            throw IllegalArgumentException(
                AppI18n.get("Não foi possível ler automaticamente o valor do comprovativo agora. Aguarde alguns instantes e tente enviar uma foto bem nítida."),
            )
        }

        val resolvedOpRef = aiResult.extractedOpRef.trim().uppercase()
            .ifBlank { "SQL-${receiptId.uppercase()}" }

        if (receiptDao.countByTransactionRef(resolvedOpRef) > 0 ||
            (aiResult.txFingerprint.isNotBlank() && receiptDao.countByTxFingerprint(aiResult.txFingerprint) > 0)
        ) {
            mediaStorage.deleteFiles(listOf(savedImage))
            throw IllegalArgumentException(AppI18n.get("Este comprovativo já foi registado anteriormente."))
        }

        val resolvedAmount = when (planType) {
            SellerPlanType.MONTHLY -> if (aiResult.amountDt > 0L) aiResult.amountDt else MONTHLY_PRICE_KZ
            SellerPlanType.WEEKLY -> if (aiResult.amountDt > 0L) aiResult.amountDt else WEEKLY_PRICE_KZ
            SellerPlanType.DAILY -> if (aiResult.amountDt > 0L) aiResult.amountDt else DAILY_PRICE_KZ
            else -> aiResult.amountDt
        }

        if (planType == SellerPlanType.WALLET_TOPUP && resolvedAmount > 0L && resolvedAmount < MIN_TOPUP_DT) {
            mediaStorage.deleteFiles(listOf(savedImage))
            throw IllegalArgumentException(AppI18n.format("O valor mínimo de carregamento é %d DT (%d Kz).", MIN_TOPUP_DT, MIN_TOPUP_DT))
        }

        val summary = buildString {
            if (aiResult.dossierSummary.isNotBlank()) {
                append(aiResult.dossierSummary)
            } else {
                append("Dossiê criado para conferência do Administrador.")
            }
            if (aiResult.tamperReason.isNotBlank()) {
                append(" Alerta: ").append(aiResult.tamperReason)
            }
        }

        val receipt = PaymentReceiptEntity(
            id = receiptId,
            sellerName = profile.name,
            sellerPhone = profile.contact,
            payerName = aiResult.payerName,
            deviceId = profile.deviceId.ifBlank { generateDeviceId() },
            planType = planType,
            amountKz = resolvedAmount,
            transactionRef = resolvedOpRef,
            receiptImagePath = savedImage,
            txDateTime = aiResult.txDateTime,
            bankChannel = aiResult.bankChannel,
            aiRiskLevel = aiResult.tamperRisk.ifBlank { ReceiptAiRisk.PENDING },
            aiDossierSummary = summary,
            destinationMatches = aiResult.destinationMatches,
            fileSha256 = fileSha256,
            txFingerprint = aiResult.txFingerprint,
            status = ReceiptStatus.PENDING,
            createdAt = System.currentTimeMillis(),
        )

        if (cloud != null) {
            val cloudRes = cloud.uploadReceiptAndSubmitDossierSql(
                receipt = receipt,
                imageFile = imageFile,
                pinHash = profile.pinHash,
                deviceSecret = receiptDeviceSecret,
            )
            cloudRes.onFailure { err ->
                mediaStorage.deleteFiles(listOf(savedImage))
                throw err
            }
        }

        receiptDao.insertReceipt(receipt)

        val amountLabel = if (resolvedAmount > 0L) "$resolvedAmount DT" else "valor a confirmar no Painel Admin"
        val notifMsg = if (planType == SellerPlanType.WALLET_TOPUP) {
            "Comprovativo enviado com bloqueio anti-reutilização ($amountLabel • Op. $resolvedOpRef). Aguarda confirmação do Administrador."
        } else {
            val chosenPlanLabel = "${planLabel(planType)} (${planCostDt(planType)} DT)"
            "Comprovativo enviado para o $chosenPlanLabel (Op. $resolvedOpRef). Aguarda confirmação do Administrador."
        }
        addNotification(
            title = "Comprovativo em Análise",
            message = notifMsg,
            category = "PAYMENT",
        )
        return receipt
    }

    suspend fun approvePaymentReceipt(receipt: PaymentReceiptEntity, confirmedAmountDtOverride: Long? = null) {
        val now = System.currentTimeMillis()
        val effectiveAmount = confirmedAmountDtOverride ?: receipt.amountKz
        if (receipt.planType == SellerPlanType.WALLET_TOPUP) {
            require(effectiveAmount >= MIN_TOPUP_DT) {
                AppI18n.format("O valor mínimo de carregamento é %d DT (informe o valor exato lido no comprovativo).", MIN_TOPUP_DT)
            }
        }

        val cloud = cloudClient?.takeIf { it.isConfigured }
        var rpcHandled = false
        if (cloud != null) {
            val rpcRes = cloud.approveReceiptAndCreditSql(
                receiptId = receipt.id,
                confirmedAmountKz = effectiveAmount,
                adminEmail = activeAdminEmail,
                adminPasswordHash = activeAdminPasswordHash,
            ).getOrNull()
            if (rpcRes != null) {
                if (rpcRes.ok) {
                    rpcHandled = true
                } else if (rpcRes.error != "RPC_NOT_FOUND") {
                    throw IllegalStateException(AppI18n.translateDynamic(rpcRes.error.ifBlank { "Erro ao aprovar comprovativo." }))
                }
            }
        }

        val updatedReceipt = receipt.copy(
            status = ReceiptStatus.APPROVED,
            rejectionReason = "",
            reviewedAt = now,
            amountKz = effectiveAmount,
        )
        receiptDao.updateStatusAndAmount(
            id = receipt.id,
            status = ReceiptStatus.APPROVED,
            reason = "",
            reviewedAt = now,
            amountKz = effectiveAmount,
        )

        val profile = sellerProfileDao.getProfileSnapshot()
        val isLocalSeller = profile != null && (profile.deviceId == receipt.deviceId || receipt.deviceId.isBlank())
        if (receipt.planType == SellerPlanType.WALLET_TOPUP) {
            var newBalance = effectiveAmount
            if (isLocalSeller && profile != null) {
                newBalance = profile.walletBalanceKz + effectiveAmount
                sellerProfileDao.saveProfile(
                    profile.copy(
                        walletBalanceKz = newBalance,
                        updatedAt = now,
                    ),
                )
            } else if (!rpcHandled && receipt.deviceId.isNotBlank()) {
                val remoteSeller = cloud?.fetchSellerProfileCloud(receipt.deviceId)?.getOrNull()
                if (remoteSeller != null) {
                    newBalance = remoteSeller.walletBalanceKz + effectiveAmount
                }
            }

            val tx = WalletTransactionEntity(
                id = "tx_" + UUID.randomUUID().toString().take(10),
                deviceId = receipt.deviceId.ifBlank { profile?.deviceId ?: "" },
                type = WalletTxType.TOPUP,
                amountKz = effectiveAmount,
                description = "Carregamento aprovado (Op. ${receipt.transactionRef})",
                createdAt = now,
            )
            if (isLocalSeller) {
                walletTransactionDao.insertTransaction(tx)
            }

            val notif = AppNotificationEntity(
                id = UUID.randomUUID().toString().take(12),
                title = "Carteira Carregada!",
                message = "Foram creditados $effectiveAmount DT na sua Carteira Konexão (Op. ${receipt.transactionRef}).",
                category = "PAYMENT",
                isRead = false,
                createdAt = now,
            )
            notificationDao.insertNotification(notif)
            if (isLocalSeller || profile == null) {
                onReceiptStatusChanged?.invoke(updatedReceipt)
            }

            if (cloud != null && !rpcHandled) {
                cloud.updateReceiptStatusCloud(receipt.id, ReceiptStatus.APPROVED, "", amountKz = effectiveAmount)
                if (receipt.deviceId.isNotBlank()) {
                    cloud.updateSellerWalletCloud(receipt.deviceId, newBalance)
                    cloud.upsertWalletTransactionCloud(tx)
                    cloud.pushNotificationCloud(receipt.deviceId, notif)
                }
            }
            return
        }

        val durationDays = planDurationDays(receipt.planType)
        var targetExpiry = now + (durationDays * 24L * 60L * 60L * 1000L)
        if (profile != null && (profile.deviceId == receipt.deviceId || receipt.deviceId.isBlank())) {
            val baseTime = maxOf(now, profile.planExpiresAt)
            targetExpiry = baseTime + (durationDays * 24L * 60L * 60L * 1000L)
            sellerProfileDao.saveProfile(
                profile.copy(
                    planType = receipt.planType,
                    planStartedAt = now,
                    planExpiresAt = targetExpiry,
                    updatedAt = now,
                ),
            )
        }

        val planLabel = planLabel(receipt.planType)
        val notif = AppNotificationEntity(
            id = UUID.randomUUID().toString().take(12),
            title = "Pagamento Confirmado!",
            message = "O seu $planLabel (Op. ${receipt.transactionRef}) foi aprovado e ativado na sua conta.",
            category = "PAYMENT",
            isRead = false,
            createdAt = now,
        )
        notificationDao.insertNotification(notif)
        if (isLocalSeller || profile == null) {
            onReceiptStatusChanged?.invoke(updatedReceipt)
        }

        if (cloud != null && !rpcHandled) {
            cloud.updateReceiptStatusCloud(receipt.id, ReceiptStatus.APPROVED, "", amountKz = effectiveAmount)
            if (receipt.deviceId.isNotBlank()) {
                cloud.activateSellerPlanCloud(receipt.deviceId, receipt.planType, now, targetExpiry)
                cloud.pushNotificationCloud(receipt.deviceId, notif)
            }
        }
    }

    suspend fun purchasePlanWithWallet(planType: String): SellerProfileEntity {
        val profile = sellerProfileDao.getProfileSnapshot()
            ?: throw IllegalStateException(AppI18n.get("Inicie sessão primeiro."))
        val cost = planCostDt(planType)
        val days = planDurationDays(planType)
        require(profile.walletBalanceKz >= cost) {
            AppI18n.format("Saldo insuficiente na carteira (%d DT necessários).", cost)
        }

        val now = System.currentTimeMillis()
        var effectiveNewBalance = profile.walletBalanceKz - cost
        val baseTime = maxOf(now, profile.planExpiresAt)
        val targetExpiry = baseTime + (days * 24L * 60L * 60L * 1000L)

        val cloud = cloudClient?.takeIf { it.isConfigured }
        var legacyFallbackNeeded = false
        if (cloud != null) {
            val deviceSecret = ensureCloudDeviceSecret(profile)
            val rpcRes = cloud.purchasePlanWithWalletSql(
                deviceId = profile.deviceId,
                planType = planType,
                pinHash = profile.pinHash,
                deviceSecret = deviceSecret,
            ).getOrThrow()
            if (!rpcRes.ok) {
                if (rpcRes.error == "RPC_NOT_FOUND") {
                    legacyFallbackNeeded = true
                } else {
                    syncSellerReceiptsAndWalletFromCloud()
                    throw IllegalStateException(AppI18n.translateDynamic(rpcRes.error.ifBlank { "Não foi possível ativar o plano." }))
                }
            } else {
                effectiveNewBalance = rpcRes.newBalance
            }
        }

        val updated = profile.copy(
            walletBalanceKz = effectiveNewBalance,
            planType = planType,
            planStartedAt = now,
            planExpiresAt = targetExpiry,
            updatedAt = now,
        )
        sellerProfileDao.saveProfile(updated)

        val planLabel = planLabel(planType)
        val tx = WalletTransactionEntity(
            id = "tx_" + UUID.randomUUID().toString().take(10),
            deviceId = updated.deviceId,
            type = WalletTxType.PLAN_PURCHASE,
            amountKz = -cost,
            description = "Aquisição do $planLabel",
            createdAt = now,
        )
        walletTransactionDao.insertTransaction(tx)

        val notif = AppNotificationEntity(
            id = UUID.randomUUID().toString().take(12),
            title = "Plano Ativado com a Carteira!",
            message = "O seu $planLabel foi ativado usando o saldo da carteira (-$cost DT).",
            category = "PAYMENT",
            isRead = false,
            createdAt = now,
        )
        notificationDao.insertNotification(notif)

        if (cloud != null && legacyFallbackNeeded) {
            cloud.upsertSeller(updated)
            cloud.upsertWalletTransactionCloud(tx, updated.pinHash)
            cloud.pushNotificationCloud(updated.deviceId, notif)
        } else if (cloud != null) {
            syncSellerReceiptsAndWalletFromCloud()
        }
        return sellerProfileDao.getProfileSnapshot() ?: updated
    }

    suspend fun sponsorProductWithWallet(productId: String, durationHours: Int = 24): SellerProfileEntity {
        val profile = sellerProfileDao.getProfileSnapshot()
            ?: throw IllegalStateException(AppI18n.get("Inicie sessão primeiro."))
        val product = dao.getProductById(productId)
            ?: throw IllegalStateException(AppI18n.get("Produto não encontrado."))
        val cost = sponsorCostForHours(durationHours)
        require(!product.isSponsorActive()) { AppI18n.get("Este anúncio já está patrocinado / em destaque.") }
        require(profile.walletBalanceKz >= cost) {
            AppI18n.format("Saldo insuficiente (%d DT necessários para patrocinar por %dh).", cost, durationHours)
        }

        val now = System.currentTimeMillis()
        val sponsoredUntil = now + (durationHours * 60L * 60L * 1000L)
        var effectiveNewBalance = profile.walletBalanceKz - cost

        val cloud = cloudClient?.takeIf { it.isConfigured }
        var legacyFallbackNeeded = false
        if (cloud != null) {
            val deviceSecret = ensureCloudDeviceSecret(profile)
            val rpcRes = cloud.sponsorProductWithWalletSql(
                deviceId = profile.deviceId,
                productId = productId,
                durationHours = durationHours,
                pinHash = profile.pinHash,
                deviceSecret = deviceSecret,
            ).getOrThrow()
            if (!rpcRes.ok) {
                if (rpcRes.error == "RPC_NOT_FOUND") {
                    legacyFallbackNeeded = true
                } else {
                    syncSellerReceiptsAndWalletFromCloud()
                    throw IllegalStateException(AppI18n.translateDynamic(rpcRes.error.ifBlank { "Não foi possível patrocinar o anúncio." }))
                }
            } else {
                effectiveNewBalance = rpcRes.newBalance
            }
        }

        val newExpiresAt = maxOf(product.expiresAt, sponsoredUntil)
        val updated = profile.copy(
            walletBalanceKz = effectiveNewBalance,
            updatedAt = now,
        )
        sellerProfileDao.saveProfile(updated)
        dao.updateSponsorWithScope(
            id = productId,
            isFeatured = true,
            sponsoredUntil = sponsoredUntil,
            sponsorScope = product.sponsorScope.ifBlank { SponsorScope.LOCAL },
            expiresAt = newExpiresAt,
        )

        val durationLabel = when {
            durationHours <= 12 -> "12 horas"
            durationHours <= 24 -> "1 dia"
            else -> "3 dias"
        }
        val tx = WalletTransactionEntity(
            id = "tx_" + UUID.randomUUID().toString().take(10),
            deviceId = updated.deviceId,
            type = WalletTxType.SPONSOR_AD,
            amountKz = -cost,
            description = "Patrocínio ($durationLabel): ${product.title}",
            createdAt = now,
        )
        walletTransactionDao.insertTransaction(tx)

        val notif = AppNotificationEntity(
            id = UUID.randomUUID().toString().take(12),
            title = "Anúncio Patrocinado! 🔥",
            message = "\"${product.title}\" subiu para o topo da vitrine por $durationLabel (-$cost DT).",
            category = "SYSTEM",
            targetProductId = productId,
            isRead = false,
            createdAt = now,
        )
        notificationDao.insertNotification(notif)

        if (cloud != null && legacyFallbackNeeded) {
            cloud.patchProductFields(
                productId,
                JSONObject()
                    .put("is_featured", true)
                    .put("sponsored_until", sponsoredUntil)
                    .put("expires_at", newExpiresAt),
            )
            cloud.updateSellerWalletCloud(updated.deviceId, effectiveNewBalance)
            cloud.upsertWalletTransactionCloud(tx, updated.pinHash)
            cloud.pushNotificationCloud(
                deviceId = updated.deviceId,
                notif = notif,
                senderDeviceId = updated.deviceId,
                pinHash = updated.pinHash,
                deviceSecret = ensureCloudDeviceSecret(updated),
            )
        } else if (cloud != null) {
            cloud.pushNotificationCloud(
                deviceId = updated.deviceId,
                notif = notif,
                senderDeviceId = updated.deviceId,
                pinHash = updated.pinHash,
                deviceSecret = ensureCloudDeviceSecret(updated),
            )
            syncSellerReceiptsAndWalletFromCloud()
        }
        return sellerProfileDao.getProfileSnapshot() ?: updated
    }

    suspend fun boostItemWithWallet(
        targetId: String,
        isProduct: Boolean,
        scope: String,
        days: Int,
    ): SellerProfileEntity {
        val profile = sellerProfileDao.getProfileSnapshot()
            ?: throw IllegalStateException(AppI18n.get("Inicie sessão primeiro."))
        val cleanScope = if (scope == SponsorScope.NATIONAL) SponsorScope.NATIONAL else SponsorScope.LOCAL
        val validDays = days.coerceIn(1, 30)
        val cost = boostCostForScopeAndDays(cleanScope, validDays)
        require(profile.walletBalanceKz >= cost) {
            AppI18n.format("Saldo insuficiente na carteira (%d DT necessários para impulsionar por %d dia(s)).", cost, validDays)
        }

        val now = System.currentTimeMillis()
        val durationMs = validDays * 24L * 60L * 60L * 1000L
        val sponsoredUntil = now + durationMs
        val scopeLabel = if (cleanScope == SponsorScope.NATIONAL) "Todo o Angola" else "Região Local"

        val productSnapshot = if (isProduct) {
            val product = dao.getProductById(targetId)
                ?: throw IllegalStateException(AppI18n.get("Anúncio não encontrado."))
            require(!product.isSponsorActive(now)) { AppI18n.get("Este anúncio já está impulsionado.") }
            product
        } else {
            null
        }
        val postDao = if (!isProduct) {
            socialFeedPostDao ?: throw IllegalStateException(AppI18n.get("Repositório social indisponível."))
        } else {
            null
        }
        val postSnapshot = if (!isProduct) {
            val post = postDao!!.getPostById(targetId)
                ?: throw IllegalStateException(AppI18n.get("Publicação não encontrada."))
            require(!post.isSponsorActive(now)) { AppI18n.get("Esta publicação já está impulsionada.") }
            post
        } else {
            null
        }

        var effectiveNewBalance = profile.walletBalanceKz - cost
        var legacyFallbackNeeded = false
        val cloud = cloudClient?.takeIf { it.isConfigured }
        val deviceSecret = if (cloud != null) ensureCloudDeviceSecret(profile) else ""
        if (cloud != null) {
            val rpcRes = cloud.boostItemWithWalletSql(
                deviceId = profile.deviceId,
                itemType = if (isProduct) "PRODUCT" else "FEED_POST",
                targetId = targetId,
                scope = cleanScope,
                days = validDays,
                pinHash = profile.pinHash,
                deviceSecret = deviceSecret,
            ).getOrThrow()
            if (!rpcRes.ok) {
                if (rpcRes.error == "RPC_NOT_FOUND") {
                    legacyFallbackNeeded = true
                } else {
                    syncSellerReceiptsAndWalletFromCloud()
                    throw IllegalStateException(AppI18n.translateDynamic(rpcRes.error.ifBlank { "Não foi possível impulsionar a publicação." }))
                }
            } else {
                effectiveNewBalance = rpcRes.newBalance
            }
        }

        val itemTitle: String
        val newExpiresAt: Long
        if (isProduct && productSnapshot != null) {
            itemTitle = productSnapshot.title
            newExpiresAt = maxOf(productSnapshot.expiresAt, sponsoredUntil)
            dao.updateSponsorWithScope(
                id = targetId,
                isFeatured = true,
                sponsoredUntil = sponsoredUntil,
                sponsorScope = cleanScope,
                expiresAt = newExpiresAt,
            )
            if (cloud != null && legacyFallbackNeeded) {
                cloud.patchProductFields(
                    targetId,
                    JSONObject()
                        .put("is_featured", true)
                        .put("sponsored_until", sponsoredUntil)
                        .put("sponsor_scope", cleanScope)
                        .put("expires_at", newExpiresAt),
                )
            }
        } else {
            val post = postSnapshot!!
            itemTitle = post.title.ifBlank { PublishAttachmentCodec.friendlyPreviewText(post.description).take(40) }
            newExpiresAt = maxOf(post.expiresAt, sponsoredUntil)
            postDao!!.updateSponsorWithScope(
                id = targetId,
                isFeatured = true,
                sponsoredUntil = sponsoredUntil,
                sponsorScope = cleanScope,
                expiresAt = newExpiresAt,
            )
            if (cloud != null && legacyFallbackNeeded) {
                val updatedPost = post.copy(
                    isFeatured = true,
                    sponsoredUntil = sponsoredUntil,
                    sponsorScope = cleanScope,
                    expiresAt = newExpiresAt,
                )
                cloud.upsertSocialFeedPostCloud(updatedPost)
            }
        }

        val updated = profile.copy(
            walletBalanceKz = effectiveNewBalance,
            updatedAt = now,
        )
        sellerProfileDao.saveProfile(updated)

        val tx = WalletTransactionEntity(
            id = "tx_" + UUID.randomUUID().toString().take(10),
            deviceId = updated.deviceId,
            type = WalletTxType.SPONSOR_AD,
            amountKz = -cost,
            description = "Impulsionar ($scopeLabel • ${validDays}d): $itemTitle",
            createdAt = now,
        )
        walletTransactionDao.insertTransaction(tx)

        val notif = AppNotificationEntity(
            id = UUID.randomUUID().toString().take(12),
            title = "Publicação Impulsionada! ⚡",
            message = "\"$itemTitle\" ganhou destaque ($scopeLabel) por $validDays dia${if (validDays > 1) "s" else ""} (-$cost DT).",
            category = "SYSTEM",
            targetProductId = if (isProduct) targetId else "SOCIAL:${postSnapshot?.feedType ?: FeedType.COMUNIDADE}:$targetId",
            isRead = false,
            createdAt = now,
            productId = if (isProduct) targetId else null,
            feedPostId = if (!isProduct) targetId else null,
        )
        notificationDao.insertNotification(notif)

        if (cloud != null) {
            if (legacyFallbackNeeded) {
                cloud.updateSellerWalletCloud(updated.deviceId, effectiveNewBalance)
                cloud.upsertWalletTransactionCloud(tx, updated.pinHash)
            } else {
                syncSellerReceiptsAndWalletFromCloud()
            }
            cloud.pushNotificationCloud(
                deviceId = updated.deviceId,
                notif = notif,
                senderDeviceId = updated.deviceId,
                pinHash = updated.pinHash,
                deviceSecret = deviceSecret,
            )
        }
        return sellerProfileDao.getProfileSnapshot() ?: updated
    }

    suspend fun rejectPaymentReceipt(receipt: PaymentReceiptEntity, reason: String) {
        val now = System.currentTimeMillis()
        val cleanReason = InputSanitizer.sanitizeText(reason, InputSanitizer.MAX_REJECTION_REASON)
            .ifBlank { "Não foi possível confirmar o valor na conta." }

        val cloud = cloudClient?.takeIf { it.isConfigured }
        var rpcHandled = false
        if (cloud != null) {
            val rpcRes = cloud.rejectReceiptSecureSql(
                receiptId = receipt.id,
                reason = cleanReason,
                adminEmail = activeAdminEmail,
                adminPasswordHash = activeAdminPasswordHash,
            ).getOrNull()
            if (rpcRes != null) {
                if (rpcRes.ok) {
                    rpcHandled = true
                } else if (rpcRes.error != "RPC_NOT_FOUND") {
                    throw IllegalStateException(AppI18n.translateDynamic(rpcRes.error.ifBlank { "Sem permissão para rejeitar comprovativo." }))
                }
            }
        }

        val updatedReceipt = receipt.copy(
            status = ReceiptStatus.REJECTED,
            rejectionReason = cleanReason,
            reviewedAt = now,
        )
        receiptDao.updateStatus(
            id = receipt.id,
            status = ReceiptStatus.REJECTED,
            reason = cleanReason,
            reviewedAt = now,
        )
        val notif = AppNotificationEntity(
            id = UUID.randomUUID().toString().take(12),
            title = "Comprovativo Não Aprovado",
            message = "Op. ${receipt.transactionRef}: $cleanReason",
            category = "PAYMENT",
            isRead = false,
            createdAt = now,
        )
        notificationDao.insertNotification(notif)
        val profile = sellerProfileDao.getProfileSnapshot()
        if (profile == null || profile.deviceId == receipt.deviceId || receipt.deviceId.isBlank()) {
            onReceiptStatusChanged?.invoke(updatedReceipt)
        }

        if (cloud != null && !rpcHandled) {
            cloud.updateReceiptStatusCloud(receipt.id, ReceiptStatus.REJECTED, cleanReason)
            if (receipt.deviceId.isNotBlank()) {
                cloud.pushNotificationCloud(receipt.deviceId, notif)
            }
        }
    }

    private suspend fun grantVerificationBonusIfNeeded(profile: SellerProfileEntity): SellerProfileEntity {
        if (profile.verificationBonusGranted) return profile
        val now = System.currentTimeMillis()
        val updated = profile.copy(
            walletBalanceKz = profile.walletBalanceKz + VERIFIED_WELCOME_BONUS_DT,
            verificationBonusGranted = true,
            updatedAt = now,
        )
        walletTransactionDao.insertTransaction(
            WalletTransactionEntity(
                id = "tx_" + UUID.randomUUID().toString().take(10),
                deviceId = profile.deviceId,
                type = WalletTxType.BONUS,
                amountKz = VERIFIED_WELCOME_BONUS_DT,
                description = "Bónus de boas-vindas • Verificação BI",
                createdAt = now,
            ),
        )
        return updated
    }

    suspend fun fetchPendingVerifications(): Result<List<PendingVerificationItem>> {
        val cloud = cloudClient?.takeIf { it.isConfigured }
            ?: return Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado neste dispositivo.")))
        return cloud.fetchPendingVerificationsCloud(
            adminEmail = activeAdminEmail,
            adminPasswordHash = activeAdminPasswordHash,
        )
    }

    suspend fun approveBiVerification(targetDeviceId: String = "") {
        val localProfile = sellerProfileDao.getProfileSnapshot()
        val resolvedDeviceId = targetDeviceId.ifBlank { localProfile?.deviceId.orEmpty() }
        require(resolvedDeviceId.isNotBlank()) { AppI18n.get("Conta alvo não identificada.") }

        val cloud = cloudClient?.takeIf { it.isConfigured }
        var serverBalance: Long? = null
        var serverTier = ""
        if (cloud != null) {
            val rpcOutcome = cloud.approveBiAndGrantBonusSql(
                deviceId = resolvedDeviceId,
                adminEmail = activeAdminEmail,
                adminPasswordHash = activeAdminPasswordHash,
            ).getOrThrow()
            if (!rpcOutcome.ok) {
                throw IllegalStateException(
                    if (rpcOutcome.error == "RPC_NOT_FOUND") {
                        AppI18n.get("Função de aprovação segura não encontrada no servidor.")
                    } else {
                        AppI18n.translateDynamic(rpcOutcome.error.ifBlank { "Permissão insuficiente para aprovar verificação." })
                    },
                )
            }
            if (rpcOutcome.newBalance > 0L) serverBalance = rpcOutcome.newBalance
            serverTier = rpcOutcome.sellerTier
        }

        // Mantém os ficheiros no Storage e localmente (auditoria).
        if (localProfile != null && localProfile.deviceId == resolvedDeviceId) {
            val resolvedTier = serverTier.ifBlank {
                when (localProfile.sellerTier) {
                    SellerTier.COMPANY -> SellerTier.COMPANY
                    SellerTier.STORE -> SellerTier.STORE
                    else -> SellerTier.VERIFIED
                }
            }
            var updated = localProfile.copy(
                sellerTier = resolvedTier,
                accountType = if (resolvedTier == SellerTier.STORE || resolvedTier == SellerTier.COMPANY) {
                    AccountType.STORE
                } else {
                    AccountType.PERSON
                },
                biStatus = BiVerificationStatus.VERIFIED,
                biRejectionReason = "",
                walletBalanceKz = serverBalance ?: localProfile.walletBalanceKz,
                updatedAt = System.currentTimeMillis(),
            )
            if (serverBalance == null) {
                updated = grantVerificationBonusIfNeeded(updated)
            } else {
                updated = updated.copy(verificationBonusGranted = true)
            }
            sellerProfileDao.saveProfile(updated)
            dao.updateAllSellerVerified(true)
            val notif = AppNotificationEntity(
                id = UUID.randomUUID().toString().take(12),
                title = "Conta Verificada + 300 DT!",
                message = "Os seus documentos foram confirmados pela administração! Recebeu ${VERIFIED_WELCOME_BONUS_DT} DT na carteira e o selo da sua conta.",
                category = "BI",
                isRead = false,
                createdAt = System.currentTimeMillis(),
            )
            notificationDao.insertNotification(notif)
        }
    }

    suspend fun rejectBiVerification(targetDeviceId: String = "", reason: String) {
        val localProfile = sellerProfileDao.getProfileSnapshot()
        val resolvedDeviceId = targetDeviceId.ifBlank { localProfile?.deviceId.orEmpty() }
        require(resolvedDeviceId.isNotBlank()) { AppI18n.get("Conta alvo não identificada.") }

        val cleanReason = InputSanitizer.sanitizeText(reason, InputSanitizer.MAX_REJECTION_REASON)
            .ifBlank { "Foto do BI ilegível ou selfie não coincide." }

        val cloud = cloudClient?.takeIf { it.isConfigured }
        if (cloud != null) {
            val rpcRes = cloud.rejectBiSecureSql(
                deviceId = resolvedDeviceId,
                reason = cleanReason,
                adminEmail = activeAdminEmail,
                adminPasswordHash = activeAdminPasswordHash,
            ).getOrThrow()
            if (!rpcRes.ok) {
                throw IllegalStateException(
                    if (rpcRes.error == "RPC_NOT_FOUND") {
                        AppI18n.get("Função de recusa segura não encontrada no servidor.")
                    } else {
                        AppI18n.translateDynamic(rpcRes.error.ifBlank { "Permissão insuficiente para recusar verificação." })
                    },
                )
            }
        }

        // Mantém os ficheiros no Storage e localmente (auditoria).
        if (localProfile != null && localProfile.deviceId == resolvedDeviceId) {
            val updated = localProfile.copy(
                biStatus = BiVerificationStatus.REJECTED,
                biRejectionReason = cleanReason,
                updatedAt = System.currentTimeMillis(),
            )
            sellerProfileDao.saveProfile(updated)
            dao.updateAllSellerVerified(false)
            val notif = AppNotificationEntity(
                id = UUID.randomUUID().toString().take(12),
                title = "Verificação Recusada",
                message = "Motivo: $cleanReason. Por favor envie novas fotos nítidas com a câmara.",
                category = "BI",
                isRead = false,
                createdAt = System.currentTimeMillis(),
            )
            notificationDao.insertNotification(notif)
        }
    }

    suspend fun deleteMyVerificationDocuments(): Result<Int> = runCatching {
        val profile = sellerProfileDao.getProfileSnapshot()
            ?: throw IllegalStateException(AppI18n.get("Complete primeiro o seu perfil."))
        val cloud = cloudClient?.takeIf { it.isConfigured }
        var deletedCount = 0
        if (cloud != null) {
            deletedCount = cloud.deleteMyVerificationDocsCloud(
                deviceId = profile.deviceId,
                pinHash = profile.pinHash,
            ).getOrThrow()
        }
        val localFiles = listOf(profile.biPhotoPath, profile.biBackPhotoPath, profile.selfiePhotoPath)
            .filter { it.isNotBlank() }
        if (localFiles.isNotEmpty()) {
            mediaStorage.deleteFiles(localFiles)
        }
        sellerProfileDao.saveProfile(
            profile.copy(
                biPhotoPath = "",
                biBackPhotoPath = "",
                selfiePhotoPath = "",
                updatedAt = System.currentTimeMillis(),
            ),
        )
        deletedCount
    }

    suspend fun markNotificationRead(id: String) {
        notificationDao.markAsRead(id)
        notifStateStore?.markRead(listOf(id))
        val profile = sellerProfileDao.getProfileSnapshot() ?: return
        val cloud = cloudClient?.takeIf { it.isConfigured } ?: return
        if (profile.deviceId.isNotBlank()) {
            val secret = ensureCloudDeviceSecret(profile)
            runCatching {
                cloud.markNotificationsReadCloud(
                    deviceId = profile.deviceId,
                    ids = listOf(id),
                    pinHash = profile.pinHash,
                    deviceSecret = secret,
                )
            }
        }
    }

    suspend fun markAllNotificationsRead() {
        val currentIds = notificationDao.getAllSnapshot().map { it.id }
        notificationDao.markAllAsRead()
        notifStateStore?.markRead(currentIds)
        val profile = sellerProfileDao.getProfileSnapshot() ?: return
        val cloud = cloudClient?.takeIf { it.isConfigured } ?: return
        if (profile.deviceId.isNotBlank()) {
            val secret = ensureCloudDeviceSecret(profile)
            runCatching {
                cloud.markNotificationsReadCloud(
                    deviceId = profile.deviceId,
                    ids = null,
                    pinHash = profile.pinHash,
                    deviceSecret = secret,
                )
            }
        }
    }

    suspend fun clearReadNotifications() {
        val readItems = notificationDao.getReadSnapshot()
        if (readItems.isEmpty()) return
        notifStateStore?.markDismissed(readItems)
        notificationDao.deleteReadNotifications()
        val profile = sellerProfileDao.getProfileSnapshot() ?: return
        val cloud = cloudClient?.takeIf { it.isConfigured } ?: return
        if (profile.deviceId.isNotBlank()) {
            val secret = ensureCloudDeviceSecret(profile)
            runCatching {
                cloud.deleteNotificationsCloud(
                    deviceId = profile.deviceId,
                    ids = readItems.map { it.id },
                    pinHash = profile.pinHash,
                    deviceSecret = secret,
                )
            }
        }
    }

    suspend fun deleteNotification(id: String) {
        val target = notificationDao.getNotificationById(id)
        if (target != null) {
            notifStateStore?.markDismissed(listOf(target))
        }
        notificationDao.deleteById(id)
        val profile = sellerProfileDao.getProfileSnapshot() ?: return
        val cloud = cloudClient?.takeIf { it.isConfigured } ?: return
        if (profile.deviceId.isNotBlank()) {
            val secret = ensureCloudDeviceSecret(profile)
            runCatching {
                cloud.deleteNotificationsCloud(
                    deviceId = profile.deviceId,
                    ids = listOf(id),
                    pinHash = profile.pinHash,
                    deviceSecret = secret,
                )
            }
        }
    }

    suspend fun clearAllNotifications() {
        val allItems = notificationDao.getAllSnapshot()
        if (allItems.isEmpty()) return
        notifStateStore?.markDismissed(allItems)
        notificationDao.clearAll()
        val profile = sellerProfileDao.getProfileSnapshot() ?: return
        val cloud = cloudClient?.takeIf { it.isConfigured } ?: return
        if (profile.deviceId.isNotBlank()) {
            val secret = ensureCloudDeviceSecret(profile)
            runCatching {
                cloud.deleteNotificationsCloud(
                    deviceId = profile.deviceId,
                    ids = null,
                    pinHash = profile.pinHash,
                    deviceSecret = secret,
                )
            }
        }
    }

    suspend fun pruneExpiredNotifications(maxAgeMs: Long = NOTIFICATION_TTL_MS) {
        val cutoff = System.currentTimeMillis() - maxAgeMs
        notificationDao.deleteOlderThan(cutoff)
        val profile = sellerProfileDao.getProfileSnapshot()
        val isStore = profile?.isStoreAccount() == true
        val staleDemands = notificationDao.getAllSnapshot().filter { n ->
            n.category == "DEMAND" && (
                !isStore ||
                    !com.example.util.SearchDemandFilter.isEligibleCommercialQuery(n.suggestedTitle ?: "") ||
                    notifStateStore?.isSelfDemand(n.suggestedTitle) == true
                )
        }
        if (staleDemands.isNotEmpty()) {
            notifStateStore?.markDismissed(staleDemands)
            staleDemands.forEach { notificationDao.deleteById(it.id) }
        }
    }

    /**
     * Ciclo automático para anúncios e patrocínios do Mercado:
     * 1) Desativa destaques (sponsoredUntil <= now) mantendo o anúncio ativo se dentro do prazo.
     * 2) Elimina definitivamente anúncios e as suas imagens locais/nuvem 24h após expirarem
     *    (período privado de 24h na conta do dono para republicar antes de apagar).
     */
    suspend fun sweepExpiredMarketAndSponsors(now: Long = System.currentTimeMillis()): Int {
        val deactivatedSponsors = dao.deactivateExpiredSponsors(now)
        val staleBefore = now - com.example.util.PublicationCountdownEngine.OWNER_REPUBLISH_GRACE_AFTER_EXPIRY_MS
        val staleProducts = dao.getStaleExpiredProducts(staleBefore)
        val deletedStale = if (staleProducts.isNotEmpty()) {
            val ownProfile = sellerProfileDao.getProfileSnapshot()
            val cloud = cloudClient?.takeIf { it.isConfigured }
            val localFilesToDelete = mutableListOf<String>()
            staleProducts.forEach { prod ->
                val prodFiles = buildList {
                    addAll(prod.mediaFilenames())
                    if (prod.thumbnailPath.isNotBlank() && prod.thumbnailPath !in this) {
                        add(prod.thumbnailPath)
                    }
                }
                localFilesToDelete.addAll(prodFiles)
                commentDao.deleteAllForProduct(prod.id)
                val isOwner = ownProfile != null && (
                    (ownProfile.contact.isNotBlank() && prod.sellerContact == ownProfile.contact) ||
                        prod.sellerName.equals(ownProfile.name, ignoreCase = true)
                    )
                if (isOwner && cloud != null) {
                    runCatching { cloud.deleteCloudProduct(prod.id) }
                    val cloudPaths = prodFiles
                        .filter { !it.startsWith("http://") && !it.startsWith("https://") }
                        .map { "products/${prod.id}/$it" }
                    if (cloudPaths.isNotEmpty()) {
                        runCatching { cloud.deleteStorageObjects("product-media", cloudPaths) }
                    }
                }
            }
            if (localFilesToDelete.isNotEmpty()) {
                mediaStorage.deleteFiles(localFilesToDelete)
            }
            dao.deleteStaleExpiredProducts(staleBefore)
        } else {
            0
        }
        pruneExpiredNotifications()
        return deactivatedSponsors + deletedStale
    }

    suspend fun syncNotificationsFromCloud() {
        val cloud = cloudClient ?: return
        if (!cloud.isConfigured) return
        val localProfile = sellerProfileDao.getProfileSnapshot() ?: return
        pruneExpiredNotifications()
        val deviceSecret = ensureCloudDeviceSecret(localProfile)
        cloud.fetchNotificationsCloud(
            deviceId = localProfile.deviceId,
            pinHash = localProfile.pinHash,
            deviceSecret = deviceSecret,
        ).onSuccess { remoteNotifs ->
            remoteNotifs.forEach { n ->
                upsertNotificationIfNew(n, localProfile)
            }
        }
    }

    suspend fun upsertRealtimeNotification(notif: AppNotificationEntity, recipientDeviceId: String = ""): Boolean {
        val localProfile = sellerProfileDao.getProfileSnapshot()
        val localDeviceId = localProfile?.deviceId?.trim().orEmpty()
        val cleanRecipient = recipientDeviceId.trim()
        if (cleanRecipient.isNotBlank() &&
            cleanRecipient != "ALL_SELLERS" &&
            localDeviceId.isNotBlank() &&
            cleanRecipient != localDeviceId
        ) {
            return false
        }
        return upsertNotificationIfNew(notif, localProfile)
    }

    private suspend fun upsertNotificationIfNew(
        n: AppNotificationEntity,
        cachedProfile: SellerProfileEntity? = null,
    ): Boolean {
        if (notifStateStore?.isDismissed(n) == true) return false
        if (n.category == "DEMAND") {
            val profile = cachedProfile ?: sellerProfileDao.getProfileSnapshot()
            if (profile == null || !profile.isStoreAccount()) return false
            if (!com.example.util.SearchDemandFilter.isEligibleCommercialQuery(n.suggestedTitle ?: "")) return false
            if (notifStateStore?.isSelfDemand(n.suggestedTitle) == true) return false
        }
        val existing = notificationDao.getNotificationById(n.id)
        if (existing != null) return false
        val lookupTarget = n.targetProductId ?: n.resolveFeedPostId() ?: n.resolveProductId()
        val targetDup = if (n.category == "CONNECTION_POST" && !lookupTarget.isNullOrBlank()) {
            notificationDao.getLatestByTargetProductId(lookupTarget)
        } else {
            null
        }
        if (targetDup != null) return false

        val effectiveRead = n.isRead || (notifStateStore?.isRead(n.id) == true)
        val normalized = n.copy(isRead = effectiveRead)
        notificationDao.insertNotification(normalized)
        if (!effectiveRead && normalized.category != "SYSTEM") {
            onNewNotification?.invoke(normalized)
        }
        return true
    }

    suspend fun addNotification(
        title: String,
        message: String,
        category: String = "SYSTEM",
        targetProductId: String? = null,
        openComments: Boolean = false,
        productId: String? = null,
        feedPostId: String? = null,
    ) {
        pruneExpiredNotifications()
        val resolvedProductId = productId ?: targetProductId?.takeIf {
            it.isNotBlank() && !it.startsWith("SOCIAL:") && !it.startsWith("MENU:")
        }
        val resolvedFeedPostId = feedPostId ?: targetProductId?.takeIf { it.startsWith("SOCIAL:") }
            ?.substringAfterLast(":")?.takeIf { it.isNotBlank() }
        val resolvedTarget = targetProductId
            ?: resolvedFeedPostId?.let { "SOCIAL:COMUNIDADE:$it" }
            ?: resolvedProductId
        notificationDao.insertNotification(
            AppNotificationEntity(
                id = UUID.randomUUID().toString().take(12),
                title = title,
                message = message,
                category = category,
                targetProductId = resolvedTarget,
                openComments = openComments,
                isRead = false,
                createdAt = System.currentTimeMillis(),
                productId = resolvedProductId,
                feedPostId = resolvedFeedPostId,
            ),
        )
    }

    suspend fun getAdminConfigSnapshot(): AdminConfigEntity? = adminConfigDao.getConfigSnapshot()

    suspend fun ensurePrimaryAdminSeeded() {
        val existingConfig = adminConfigDao.getConfigSnapshot()
        if (existingConfig == null) {
            adminConfigDao.saveConfig(
                AdminConfigEntity(
                    id = 1,
                    adminEmail = AdminRoles.PRIMARY_ADMIN_EMAIL,
                    passwordHash = "",
                    updatedAt = System.currentTimeMillis(),
                ),
            )
        } else if (existingConfig.adminEmail.isBlank()) {
            adminConfigDao.saveConfig(
                existingConfig.copy(adminEmail = AdminRoles.PRIMARY_ADMIN_EMAIL),
            )
        }

        val primaryMember = adminMemberDao.getMemberByEmail(AdminRoles.PRIMARY_ADMIN_EMAIL)
        if (primaryMember == null) {
            adminMemberDao.upsertMember(
                AdminMemberEntity(
                    email = AdminRoles.PRIMARY_ADMIN_EMAIL,
                    displayName = "Administrador Principal",
                    passwordHash = existingConfig?.passwordHash ?: "",
                    role = AdminRoles.SUPER_ADMIN,
                    canReviewPayments = true,
                    canReviewBi = true,
                    canModerateProducts = true,
                    canManagePaymentInfo = true,
                    canManageAdmins = true,
                    isPrimary = true,
                    isActive = true,
                ),
            )
        }
    }

    suspend fun setupAdminAccount(email: String, password: String): AdminMemberEntity {
        val cleanEmail = InputSanitizer.sanitizeEmail(email)
        require(cleanEmail.contains("@") && cleanEmail.length >= 5) { AppI18n.get("Digite um e-mail válido.") }
        require(password.length in 4..InputSanitizer.MAX_PASSWORD) {
            AppI18n.format("A senha deve ter entre 4 e %d caracteres.", InputSanitizer.MAX_PASSWORD)
        }
        val existing = adminConfigDao.getConfigSnapshot()
        val hash = hashPassword(cleanEmail, password)
        val now = System.currentTimeMillis()

        val cloud = cloudClient?.takeIf { it.isConfigured }
        if (cloud != null) {
            val rpcRes = cloud.setupPrimaryAdminSql(cleanEmail, hash).getOrThrow()
            if (!rpcRes.ok) {
                throw IllegalStateException(AppI18n.translateDynamic(rpcRes.error.ifBlank { "Erro ao configurar administrador." }))
            }
        }

        val config = (existing ?: AdminConfigEntity()).copy(
            id = 1,
            adminEmail = cleanEmail,
            passwordHash = hash,
            hasAdminPassword = true,
            updatedAt = now,
        )
        adminConfigDao.saveConfig(config)

        val primaryMember = AdminMemberEntity(
            email = cleanEmail,
            displayName = "Administrador Principal",
            passwordHash = hash,
            role = AdminRoles.SUPER_ADMIN,
            canReviewPayments = true,
            canReviewBi = true,
            canModerateProducts = true,
            canManagePaymentInfo = true,
            canManageAdmins = true,
            isPrimary = cleanEmail == AdminRoles.PRIMARY_ADMIN_EMAIL || existing == null,
            isActive = true,
            createdAt = now,
            updatedAt = now,
        )
        adminMemberDao.upsertMember(primaryMember)
        activeAdminEmail = cleanEmail
        activeAdminPasswordHash = hash
        return primaryMember
    }

    suspend fun authenticateAdminMember(email: String, password: String): AdminMemberEntity? {
        val cleanEmail = InputSanitizer.sanitizeEmail(email)
        if (cleanEmail.isBlank() || password.isBlank()) return null
        val hash = hashPassword(cleanEmail, password)

        val cloud = cloudClient?.takeIf { it.isConfigured }
        if (cloud != null) {
            val authRes = cloud.signInAdminWithSupabaseAuth(cleanEmail, password).getOrNull()
            if (authRes != null && authRes.ok && authRes.member != null && authRes.jwt.isNotBlank()) {
                activeAdminEmail = cleanEmail
                activeAdminPasswordHash = ""
                securePrefs?.saveAdminJwt(authRes.jwt)
                cloud.setAdminSession(cleanEmail, "", authRes.jwt)
                val cached = authRes.member.copy(passwordHash = "")
                adminMemberDao.upsertMember(cached)
                syncAdminReceiptsFromCloud()
                return cached
            }
            // Com a cloud configurada, exige sempre JWT real do Supabase Auth (sem fallback por hash local).
            return null
        }

        ensurePrimaryAdminSeeded()
        val member = adminMemberDao.getMemberByEmail(cleanEmail)
        if (member != null && member.isActive && member.passwordHash.isNotBlank() && member.passwordHash == hash) {
            activeAdminEmail = cleanEmail
            activeAdminPasswordHash = hash
            return member
        }

        val config = adminConfigDao.getConfigSnapshot()
        if (config != null && config.adminEmail.equals(cleanEmail, ignoreCase = true) &&
            config.passwordHash.isNotBlank() && config.passwordHash == hash
        ) {
            val promoted = AdminMemberEntity(
                email = cleanEmail,
                displayName = "Administrador Principal",
                passwordHash = hash,
                role = AdminRoles.SUPER_ADMIN,
                canReviewPayments = true,
                canReviewBi = true,
                canModerateProducts = true,
                canManagePaymentInfo = true,
                canManageAdmins = true,
                isPrimary = true,
                isActive = true,
            )
            adminMemberDao.upsertMember(promoted)
            activeAdminEmail = cleanEmail
            activeAdminPasswordHash = hash
            return promoted
        }
        return null
    }

    suspend fun saveAdminMember(
        email: String,
        displayName: String,
        password: String?,
        role: String,
        canReviewPayments: Boolean,
        canReviewBi: Boolean,
        canModerateProducts: Boolean,
        canManagePaymentInfo: Boolean,
        canManageAdmins: Boolean,
        isActive: Boolean = true,
    ): AdminMemberEntity {
        val cleanEmail = InputSanitizer.sanitizeEmail(email)
        require(cleanEmail.contains("@") && cleanEmail.length >= 5) { AppI18n.get("Digite um e-mail válido.") }
        val cleanName = InputSanitizer.sanitizeText(displayName, InputSanitizer.MAX_ADMIN_DISPLAY_NAME)
            .ifBlank { cleanEmail.substringBefore("@") }
        val existing = adminMemberDao.getMemberByEmail(cleanEmail)
        val cleanPass = password?.trim().orEmpty()

        val finalHash = when {
            cleanPass.isNotEmpty() -> {
                require(cleanPass.length in 8..InputSanitizer.MAX_PASSWORD) {
                    AppI18n.format("A senha deve ter entre 8 e %d caracteres.", InputSanitizer.MAX_PASSWORD)
                }
                hashPassword(cleanEmail, cleanPass)
            }
            existing != null && existing.passwordHash.isNotBlank() -> existing.passwordHash
            else -> ""
        }

        val isPrimary = cleanEmail == AdminRoles.PRIMARY_ADMIN_EMAIL || existing?.isPrimary == true
        val now = System.currentTimeMillis()
        val member = if (isPrimary) {
            AdminMemberEntity(
                email = cleanEmail,
                displayName = cleanName,
                passwordHash = finalHash,
                role = AdminRoles.SUPER_ADMIN,
                canReviewPayments = true,
                canReviewBi = true,
                canModerateProducts = true,
                canManagePaymentInfo = true,
                canManageAdmins = true,
                isPrimary = true,
                isActive = true,
                createdAt = existing?.createdAt ?: now,
                updatedAt = now,
            )
        } else {
            AdminMemberEntity(
                email = cleanEmail,
                displayName = cleanName,
                passwordHash = finalHash,
                role = role,
                canReviewPayments = canReviewPayments,
                canReviewBi = canReviewBi,
                canModerateProducts = canModerateProducts,
                canManagePaymentInfo = canManagePaymentInfo,
                canManageAdmins = canManageAdmins,
                isPrimary = false,
                isActive = isActive,
                createdAt = existing?.createdAt ?: now,
                updatedAt = now,
            )
        }

        val cloud = cloudClient?.takeIf { it.isConfigured }
        if (cloud != null) {
            val res = cloud.upsertAdminMemberSecure(
                adminEmail = activeAdminEmail,
                adminPasswordHash = activeAdminPasswordHash,
                member = member,
                targetPasswordHash = finalHash,
            ).getOrThrow()
            if (!res.ok) throw IllegalStateException(AppI18n.translateDynamic(res.error.ifBlank { "Erro ao guardar membro." }))
        } else if (finalHash.isBlank()) {
            throw IllegalArgumentException(AppI18n.get("Defina uma senha inicial (mín. 4 caracteres) para o novo membro."))
        }

        adminMemberDao.upsertMember(member)
        return member
    }

    suspend fun removeAdminMember(email: String) {
        val cleanEmail = InputSanitizer.sanitizeEmail(email)
        require(cleanEmail != AdminRoles.PRIMARY_ADMIN_EMAIL) {
            AppI18n.format("O administrador principal (%s) não pode ser removido.", AdminRoles.PRIMARY_ADMIN_EMAIL)
        }
        val existing = adminMemberDao.getMemberByEmail(cleanEmail)
        require(existing?.isPrimary != true) { AppI18n.get("O administrador principal não pode ser removido.") }
        cloudClient?.takeIf { it.isConfigured }?.let { cloud ->
            val res = cloud.deleteAdminMemberSecure(activeAdminEmail, activeAdminPasswordHash, cleanEmail).getOrThrow()
            if (!res.ok) throw IllegalStateException(AppI18n.translateDynamic(res.error.ifBlank { "Erro ao remover membro." }))
        }
        adminMemberDao.deleteMember(cleanEmail)
    }

    suspend fun updateAdminPaymentInfo(iban: String, expressPhone: String, beneficiary: String) {
        val cleanIban = InputSanitizer.sanitizeText(iban, InputSanitizer.MAX_IBAN)
        val cleanExpress = InputSanitizer.sanitizePhone(expressPhone, InputSanitizer.MAX_CONTACT_PHONE)
        val cleanBeneficiary = InputSanitizer.sanitizeText(beneficiary, InputSanitizer.MAX_BENEFICIARY)
        cloudClient?.takeIf { it.isConfigured }?.let { cloud ->
            val res = cloud.updatePaymentConfigSecure(
                adminEmail = activeAdminEmail,
                adminPasswordHash = activeAdminPasswordHash,
                iban = cleanIban,
                expressPhone = cleanExpress,
                beneficiary = cleanBeneficiary,
            ).getOrThrow()
            if (!res.ok) throw IllegalStateException(AppI18n.translateDynamic(res.error.ifBlank { "Erro ao guardar coordenadas." }))
        }
        val existing = adminConfigDao.getConfigSnapshot() ?: AdminConfigEntity()
        adminConfigDao.saveConfig(
            existing.copy(
                paymentIban = cleanIban,
                paymentExpressPhone = cleanExpress,
                paymentBeneficiary = cleanBeneficiary,
                updatedAt = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun toggleProductFeatured(productId: String, featured: Boolean) {
        dao.updateFeatured(productId, featured)
        cloudClient?.takeIf { it.isConfigured }?.patchProductFields(
            productId,
            JSONObject().put("is_featured", featured),
        )
    }

    suspend fun toggleLike(product: ProductEntity, actorId: String = ""): Result<Unit> =
        reactToProductOnce(product, actorId, ProductReactionType.LIKE)

    suspend fun toggleFire(product: ProductEntity, actorId: String = ""): Result<Unit> =
        reactToProductOnce(product, actorId, ProductReactionType.FIRE)

    suspend fun reactWithEmoji(
        product: ProductEntity,
        emoji: String,
        actorId: String = "",
    ): Result<Unit> {
        val cleanEmoji = emoji.trim()
        if (cleanEmoji.isBlank()) return Result.success(Unit)
        val latest = dao.getProductById(product.id) ?: product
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
        val nextFires = (counts["🔥"] ?: 0).coerceAtLeast(0)
        val nextUserLiked = nextEmoji == "❤️"
        val nextUserFired = nextEmoji == "🔥"
        val encodedJson = ProductEntity.encodeIntMapJson(counts)

        dao.updateEmojiReaction(
            id = latest.id,
            reactionsJson = encodedJson,
            userReactionEmoji = nextEmoji,
            likesCount = nextLikes,
            userLiked = nextUserLiked,
            firesCount = nextFires,
            userFired = nextUserFired,
        )

        val now = System.currentTimeMillis()
        val existingInteraction = userInteractionDao.getInteraction(latest.id)
        val interactionReactionType = when (nextEmoji) {
            "❤️" -> ProductReactionType.LIKE
            "🔥" -> ProductReactionType.FIRE
            "" -> ""
            else -> nextEmoji
        }
        userInteractionDao.upsertInteraction(
            (existingInteraction ?: UserProductInteractionEntity(latest.id)).copy(
                reactionType = interactionReactionType,
                updatedAt = now,
            ),
        )

        val cloud = cloudClient?.takeIf { it.isConfigured }
        if (cloud != null) {
            cloud.patchProductFields(
                latest.id,
                JSONObject()
                    .put("likes_count", nextLikes)
                    .put("fires_count", nextFires),
            )
            val effectiveActor = actorId.trim()
            if (effectiveActor.isNotBlank() && (nextEmoji == "❤️" || nextEmoji == "🔥")) {
                cloud.reactToProductSql(latest.id, effectiveActor, interactionReactionType)
            }
        }
        return Result.success(Unit)
    }

    private suspend fun reactToProductOnce(
        product: ProductEntity,
        actorId: String,
        reactionType: String,
    ): Result<Unit> {
        val existingInteraction = userInteractionDao.getInteraction(product.id)
        if (product.userLiked || product.userFired ||
            (existingInteraction != null && existingInteraction.reactionType.isNotBlank())
        ) {
            return Result.failure(IllegalStateException(AppI18n.get("Só pode reagir uma vez a este anúncio.")))
        }

        val now = System.currentTimeMillis()
        val effectiveActor = actorId.trim()
        val cloud = cloudClient?.takeIf { it.isConfigured }
        if (cloud != null && effectiveActor.isNotBlank()) {
            val sqlRes = cloud.reactToProductSql(product.id, effectiveActor, reactionType).getOrNull()
            if (sqlRes != null && sqlRes.error != "RPC_NOT_FOUND") {
                if (!sqlRes.ok) {
                    if (sqlRes.alreadyReacted) {
                        val recordedType = sqlRes.reactionType.ifBlank { ProductReactionType.LIKE }
                        userInteractionDao.upsertInteraction(
                            (existingInteraction ?: UserProductInteractionEntity(product.id)).copy(
                                reactionType = recordedType,
                                updatedAt = now,
                            ),
                        )
                        dao.updateLike(
                            product.id,
                            maxOf(product.likesCount, sqlRes.likesCount),
                            recordedType == ProductReactionType.LIKE,
                        )
                        dao.updateFire(
                            product.id,
                            maxOf(product.firesCount, sqlRes.firesCount),
                            recordedType == ProductReactionType.FIRE,
                        )
                    }
                    return Result.failure(
                        IllegalStateException(AppI18n.translateDynamic(sqlRes.error.ifBlank { "Só pode reagir uma vez a este anúncio." })),
                    )
                }
                userInteractionDao.upsertInteraction(
                    (existingInteraction ?: UserProductInteractionEntity(product.id)).copy(
                        reactionType = reactionType,
                        updatedAt = now,
                    ),
                )
                dao.updateLike(product.id, sqlRes.likesCount, reactionType == ProductReactionType.LIKE)
                dao.updateFire(product.id, sqlRes.firesCount, reactionType == ProductReactionType.FIRE)
                return Result.success(Unit)
            }
        }

        userInteractionDao.upsertInteraction(
            (existingInteraction ?: UserProductInteractionEntity(product.id)).copy(
                reactionType = reactionType,
                updatedAt = now,
            ),
        )
        if (reactionType == ProductReactionType.LIKE) {
            val newCount = product.likesCount + 1
            dao.updateLike(product.id, newCount, true)
            cloud?.patchProductFields(product.id, JSONObject().put("likes_count", newCount))
        } else {
            val newCount = product.firesCount + 1
            dao.updateFire(product.id, newCount, true)
            cloud?.patchProductFields(product.id, JSONObject().put("fires_count", newCount))
        }
        return Result.success(Unit)
    }

    suspend fun recordProductView(
        productId: String,
        actorId: String,
        region: String = "Não informada",
        municipality: String = "",
    ) {
        val cleanProductId = productId.trim()
        if (cleanProductId.isBlank()) return
        val existingInteraction = userInteractionDao.getInteraction(cleanProductId)
        if (existingInteraction?.hasViewed == true) return

        val cleanRegion = InputSanitizer.sanitizeText(region, 50).ifBlank { "Não informada" }
        val cleanMunicipality = InputSanitizer.sanitizeText(municipality, 60)
        val now = System.currentTimeMillis()
        userInteractionDao.upsertInteraction(
            (existingInteraction ?: UserProductInteractionEntity(cleanProductId)).copy(
                hasViewed = true,
                updatedAt = now,
            ),
        )

        val localProd = dao.getProductById(cleanProductId)
        if (localProd != null) {
            val regMap = localProd.regionReachMap().toMutableMap()
            regMap[cleanRegion] = (regMap[cleanRegion] ?: 0) + 1
            dao.updateViewsAndRegions(
                id = cleanProductId,
                viewsCount = localProd.viewsCount + 1,
                regionReachJson = ProductEntity.encodeIntMapJson(regMap),
            )
        } else {
            dao.incrementViewsCount(cleanProductId)
        }

        val effectiveActor = actorId.trim()
        val cloud = cloudClient?.takeIf { it.isConfigured }
        if (cloud != null && effectiveActor.isNotBlank()) {
            val sqlRes = cloud.recordProductViewSql(cleanProductId, effectiveActor, cleanRegion).getOrNull()
            if (sqlRes != null && sqlRes.ok && sqlRes.viewsCount > 0) {
                val refreshed = dao.getProductById(cleanProductId)
                val currentLocalViews = refreshed?.viewsCount ?: 0
                val mergedRegions = if (sqlRes.regionStats.isNotEmpty()) {
                    val base = (refreshed?.regionReachMap() ?: emptyMap()).toMutableMap()
                    sqlRes.regionStats.forEach { (reg, cnt) ->
                        base[reg] = maxOf(base[reg] ?: 0, cnt)
                    }
                    ProductEntity.encodeIntMapJson(base)
                } else {
                    refreshed?.regionReachJson ?: "{}"
                }
                dao.updateViewsAndRegions(
                    id = cleanProductId,
                    viewsCount = maxOf(currentLocalViews, sqlRes.viewsCount),
                    regionReachJson = mergedRegions,
                )
            }
            cloud.recordPostViewByRegion(
                postId = cleanProductId,
                province = cleanRegion,
                municipality = cleanMunicipality,
            )
        }
    }

    suspend fun renewProduct(productId: String) {
        val newExpiresAt = System.currentTimeMillis() + (48 * 60 * 60 * 1000L)
        dao.renewProduct(productId, newExpiresAt)
        val cloud = cloudClient?.takeIf { it.isConfigured } ?: return
        val profile = sellerProfileDao.getProfileSnapshot()
        val deviceSecret = profile?.let { ensureCloudDeviceSecret(it) }.orEmpty()
        cloud.updateMyProductRpc(
            productId = productId,
            deviceId = profile?.deviceId.orEmpty(),
            pinHash = profile?.pinHash.orEmpty(),
            deviceSecret = deviceSecret,
            expiresAt = newExpiresAt,
        )
    }

    suspend fun addComment(
        productId: String,
        authorName: String,
        authorLocation: String = "",
        text: String,
        parentCommentId: String? = null,
        isSellerReply: Boolean = false,
        authorActorId: String = "",
        actorIds: List<String> = emptyList(),
    ): ProductCommentEntity {
        val cleanText = InputSanitizer.requireSafeText(
            raw = text,
            fieldLabel = "Comentário",
            maxLength = InputSanitizer.MAX_COMMENT_TEXT,
            required = true,
            allowNewlines = true,
        )
        val cleanAuthor = InputSanitizer.requireSafeText(
            raw = authorName,
            fieldLabel = "Nome",
            maxLength = InputSanitizer.MAX_AUTHOR_NAME,
            required = false,
        ).ifBlank { "Anónimo" }
        val cleanLocation = InputSanitizer.sanitizeText(authorLocation, InputSanitizer.MAX_LOCATION)
        val isReply = !parentCommentId.isNullOrBlank()
        val isPureSellerReply = isSellerReply && isReply
        val effectiveActors = (actorIds + authorActorId)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
        val primaryActor = authorActorId.trim().ifBlank { effectiveActors.firstOrNull().orEmpty() }

        val existingInteraction = userInteractionDao.getInteraction(productId)
        val localProduct = dao.getProductById(productId)

        if (!isReply) {
            val localActorCount = if (effectiveActors.isNotEmpty()) {
                commentDao.countUserCommentsForProduct(productId, effectiveActors)
            } else {
                0
            }
            if (existingInteraction?.hasCommented == true ||
                localProduct?.userCommented == true ||
                localActorCount > 0
            ) {
                throw IllegalStateException(AppI18n.get("Só pode comentar uma vez neste anúncio. Toque em \"Responder\" num comentário para responder."))
            }
        }

        val now = System.currentTimeMillis()
        val comment = ProductCommentEntity(
            id = UUID.randomUUID().toString().take(12),
            productId = productId,
            authorName = cleanAuthor,
            authorLocation = cleanLocation,
            text = cleanText,
            parentCommentId = parentCommentId?.takeIf { it.isNotBlank() },
            isSellerReply = isPureSellerReply,
            authorActorId = primaryActor,
            createdAt = now,
        )

        var sqlHandled = false
        var cloudCount = 0
        val cloud = cloudClient?.takeIf { it.isConfigured }
        if (cloud != null && primaryActor.isNotBlank()) {
            val sqlRes = cloud.addProductCommentSql(comment).getOrNull()
            if (sqlRes != null && sqlRes.error != "RPC_NOT_FOUND") {
                if (!sqlRes.ok) {
                    if (isReply) {
                        // Fallback para persistir respostas na nuvem mesmo se a RPC antiga bloquear respostas de não-vendedores
                        cloud.postComment(comment)
                        sqlHandled = true
                    } else {
                        if (sqlRes.alreadyCommented) {
                            userInteractionDao.upsertInteraction(
                                (existingInteraction ?: UserProductInteractionEntity(productId)).copy(
                                    hasCommented = true,
                                    updatedAt = now,
                                ),
                            )
                            dao.updateCommentsAndUserFlag(
                                productId,
                                maxOf(localProduct?.commentsCount ?: 0, sqlRes.commentsCount),
                                true,
                            )
                        }
                        throw IllegalStateException(
                            AppI18n.translateDynamic(sqlRes.error.ifBlank { "Só pode comentar uma vez neste anúncio." }),
                        )
                    }
                } else {
                    sqlHandled = true
                    cloudCount = sqlRes.commentsCount
                }
            }
        }

        commentDao.insertComment(comment)
        if (!isReply) {
            userInteractionDao.upsertInteraction(
                (existingInteraction ?: UserProductInteractionEntity(productId)).copy(
                    hasCommented = true,
                    updatedAt = now,
                ),
            )
        }

        val count = maxOf(commentDao.getCommentsCountForProduct(productId), cloudCount)
        val finalUserCommented = !isReply || (localProduct?.userCommented == true) || (existingInteraction?.hasCommented == true)
        dao.updateCommentsAndUserFlag(productId, count, finalUserCommented)

        val product = dao.getProductById(productId)
        val localProfile = sellerProfileDao.getProfileSnapshot()
        val isOwnProduct = localProfile != null && product != null && (
            (localProfile.contact.isNotBlank() && localProfile.contact == product.sellerContact) ||
                (localProfile.name.isNotBlank() && localProfile.name.equals(product.sellerName, ignoreCase = true))
            )

        if (product != null) {
            val locSuffix = if (cleanLocation.isNotBlank()) " ($cleanLocation)" else ""
            val actionTitle = if (parentCommentId != null) {
                "Nova Resposta em \"${product.title}\""
            } else {
                "Novo Comentário em \"${product.title}\""
            }
            val notif = AppNotificationEntity(
                id = "pcom_${comment.id}",
                title = actionTitle,
                message = "$cleanAuthor$locSuffix comentou na tua publicação: \"$cleanText\"",
                category = "COMMENT",
                targetProductId = productId,
                openComments = true,
                isRead = false,
                createdAt = now,
                productId = productId,
            )
            if (cloud != null) {
                if (!sqlHandled) {
                    cloud.postComment(comment)
                    cloud.patchProductFields(productId, JSONObject().put("comments_count", count))
                }
                val sellerDeviceId = if (isOwnProduct) {
                    null
                } else {
                    product.sellerContact.takeIf { it.isNotBlank() }
                        ?.let { cloud.fetchSellerByContact(it).getOrNull()?.deviceId }
                }
                if (!sellerDeviceId.isNullOrBlank() && sellerDeviceId != localProfile?.deviceId) {
                    val deviceSecret = localProfile?.let { ensureCloudDeviceSecret(it) }.orEmpty()
                    cloud.pushNotificationCloud(
                        deviceId = sellerDeviceId,
                        notif = notif.copy(id = "pcom_${comment.id}_$sellerDeviceId"),
                        senderDeviceId = localProfile?.deviceId ?: primaryActor,
                        pinHash = localProfile?.pinHash.orEmpty(),
                        deviceSecret = deviceSecret,
                    )
                }
            } else if (!isOwnProduct) {
                notificationDao.insertNotification(notif)
            }
        } else if (cloud != null && !sqlHandled) {
            cloud.postComment(comment)
            cloud.patchProductFields(productId, JSONObject().put("comments_count", count))
        }
        return comment
    }

    suspend fun publishProduct(request: PublishProductRequest): ProductEntity {
        val eligibility = checkPublishEligibility()
        require(eligibility.canPublish) {
            eligibility.reason ?: AppI18n.get("Não é possível publicar agora. Verifique o seu Plano Vendedor.")
        }

        val cleanTitle = InputSanitizer.requireSafeText(
            raw = request.title,
            fieldLabel = "Nome do Produto",
            maxLength = InputSanitizer.MAX_PRODUCT_TITLE,
            required = true,
        )
        val cleanDesc = InputSanitizer.requireSafeText(
            raw = request.description,
            fieldLabel = "Descrição",
            maxLength = InputSanitizer.MAX_PRODUCT_DESCRIPTION,
            required = false,
            allowNewlines = true,
        )
        val cleanSellerName = InputSanitizer.sanitizeText(request.sellerName, InputSanitizer.MAX_SELLER_NAME)
        val cleanSellerContact = InputSanitizer.sanitizePhone(request.sellerContact)
        val cleanAltContact = InputSanitizer.sanitizePhone(request.alternativeContact)

        val profileSnapshot = sellerProfileDao.getProfileSnapshot()
        val sponsorDays = if (request.isFeatured && request.sponsorDays > 0) request.sponsorDays else 0
        val sponsorCost = sponsorCostForDays(sponsorDays)
        if (sponsorCost > 0L) {
            val currentBalance = profileSnapshot?.walletBalanceKz ?: 0L
            require(currentBalance >= sponsorCost) {
                AppI18n.format("Saldo insuficiente na carteira (%d DT necessários para patrocinar por %d dia(s)).", sponsorCost, sponsorDays)
            }
        }

        val extractedAttachments = PublishAttachmentCodec.extract(cleanDesc).attachments
        val totalFilesCount = request.mediaUris.size + extractedAttachments.size
        val isWanted = request.postMode == ProductPostMode.WANTED
        if (!isWanted && totalFilesCount == 0) {
            require(totalFilesCount > 0) {
                AppI18n.get("Adicione pelo menos 1 ficheiro ou foto à publicação.")
            }
        }
        require(totalFilesCount <= LocalMediaStorage.MAX_PUBLICATION_FILES) {
            AppI18n.get("Pode adicionar no máximo 4 ficheiros por publicação (independentemente do tipo).")
        }

        val productId = UUID.randomUUID().toString().take(12)
        val mediaBundle = when {
            request.mediaUris.isEmpty() -> {
                SavedMediaBundle(
                    filenames = emptyList(),
                    thumbnailFilename = "",
                    videoDurationMs = 0L,
                    totalBytes = 0L,
                )
            }
            request.mediaType == ProductMediaType.VIDEO && request.mediaUris.size == 1 -> {
                mediaStorage.saveVideo(productId, request.mediaUris.first())
            }
            else -> mediaStorage.savePhotos(productId, request.mediaUris)
        }

        val now = System.currentTimeMillis()
        val isSponsored = sponsorDays > 0 && sponsorCost > 0L
        val sponsoredUntil = if (isSponsored) now + (sponsorDays * 24L * 60L * 60L * 1000L) else 0L
        val ttlHours = 48L

        val entity = ProductEntity(
            id = productId,
            title = cleanTitle,
            description = cleanDesc,
            priceKwanza = request.priceKwanza.coerceAtLeast(0L),
            priceOnRequest = false,
            isNegotiable = request.isNegotiable,
            postMode = request.postMode.ifBlank { ProductPostMode.SELL },
            category = request.category.ifBlank { "Outros" },
            location = InputSanitizer.sanitizeText(request.location, InputSanitizer.MAX_LOCATION),
            sellerName = cleanSellerName,
            sellerContact = cleanSellerContact,
            alternativeContact = cleanAltContact,
            sellerAvatarPath = request.sellerAvatarPath,
            sellerVerified = request.sellerVerified,
            accountType = profileSnapshot?.accountType ?: AccountType.STORE,
            originProvince = request.originProvince.ifBlank { "Luanda" },
            originMunicipality = InputSanitizer.sanitizeText(request.originMunicipality, InputSanitizer.MAX_LOCATION).ifBlank { "Luanda" },
            targetProvince = request.targetProvince.ifBlank { request.originProvince.ifBlank { "Luanda" } },
            targetMunicipality = InputSanitizer.sanitizeText(request.targetMunicipality, InputSanitizer.MAX_LOCATION)
                .ifBlank { request.originMunicipality.ifBlank { "Luanda" } },
            isFeatured = isSponsored,
            sponsoredUntil = sponsoredUntil,
            sponsorScope = request.sponsorScope,
            mediaType = request.mediaType.raw,
            mediaPathsJson = ProductEntity.encodeStringListJson(mediaBundle.filenames),
            thumbnailPath = mediaBundle.thumbnailFilename,
            videoDurationMs = mediaBundle.videoDurationMs,
            totalMediaBytes = mediaBundle.totalBytes,
            createdAt = now,
            expiresAt = now + (ttlHours * 60 * 60 * 1000L),
            likesCount = 0,
            userLiked = false,
            firesCount = 0,
            userFired = false,
            commentsCount = 0,
            authorConnectionsCount = profileSnapshot?.connectionsCount ?: 0,
        )

        dao.insertProduct(entity)
        val cloud = cloudClient?.takeIf { it.isConfigured }

        if (isSponsored && profileSnapshot != null) {
            if (cloud != null) {
                // Garante publicação sem auto-patrocínio direto; só patrocina se a RPC atómica aprovar no servidor
                cloud.uploadProduct(
                    product = entity.copy(isFeatured = false, sponsoredUntil = 0L),
                    sellerDeviceId = profileSnapshot.deviceId,
                )
                val deviceSecret = ensureCloudDeviceSecret(profileSnapshot)
                val rpcRes = cloud.sponsorProductWithWalletSql(
                    deviceId = profileSnapshot.deviceId,
                    productId = productId,
                    durationHours = sponsorDays * 24,
                    pinHash = profileSnapshot.pinHash,
                    deviceSecret = deviceSecret,
                ).getOrNull()

                when {
                    rpcRes != null && rpcRes.ok -> {
                        val updatedProfile = profileSnapshot.copy(
                            walletBalanceKz = rpcRes.newBalance,
                            updatedAt = now,
                        )
                        sellerProfileDao.saveProfile(updatedProfile)
                        val notif = AppNotificationEntity(
                            id = UUID.randomUUID().toString().take(12),
                            title = "Produto Patrocinado na Vitrine!",
                            message = "\"$cleanTitle\" foi publicado com patrocínio de $sponsorDays dia(s) (-$sponsorCost DT).",
                            category = "SYSTEM",
                            targetProductId = productId,
                            isRead = false,
                            createdAt = now,
                        )
                        notificationDao.insertNotification(notif)
                        cloud.pushNotificationCloud(
                            deviceId = updatedProfile.deviceId,
                            notif = notif,
                            senderDeviceId = updatedProfile.deviceId,
                            pinHash = updatedProfile.pinHash,
                            deviceSecret = deviceSecret,
                        )
                        syncSellerReceiptsAndWalletFromCloud()
                        runCatching {
                            notifyConnectedPeersForProductCloud(
                                cloud = cloud,
                                product = entity,
                                ownDeviceId = updatedProfile.deviceId,
                                pinHash = updatedProfile.pinHash,
                                deviceSecret = deviceSecret,
                            )
                        }
                        return entity
                    }
                    rpcRes != null && !rpcRes.ok && rpcRes.error == "RPC_NOT_FOUND" -> {
                        val newBalance = (profileSnapshot.walletBalanceKz - sponsorCost).coerceAtLeast(0L)
                        val updatedProfile = profileSnapshot.copy(
                            walletBalanceKz = newBalance,
                            updatedAt = now,
                        )
                        sellerProfileDao.saveProfile(updatedProfile)
                        cloud.patchProductFields(
                            productId,
                            JSONObject()
                                .put("is_featured", true)
                                .put("sponsored_until", sponsoredUntil),
                        )
                        val tx = WalletTransactionEntity(
                            id = "tx_" + UUID.randomUUID().toString().take(10),
                            deviceId = updatedProfile.deviceId,
                            type = WalletTxType.SPONSOR_AD,
                            amountKz = -sponsorCost,
                            description = "Patrocínio ($sponsorDays dia${if (sponsorDays == 1) "" else "s"}): $cleanTitle",
                            createdAt = now,
                        )
                        walletTransactionDao.insertTransaction(tx)
                        cloud.updateSellerWalletCloud(updatedProfile.deviceId, newBalance)
                        cloud.upsertWalletTransactionCloud(tx, updatedProfile.pinHash)
                        return entity
                    }
                    else -> {
                        // Saldo no servidor insuficiente ou erro na RPC: mantém o anúncio publicado normalmente sem patrocínio
                        val unfeatured = entity.copy(isFeatured = false, sponsoredUntil = 0L)
                        dao.insertProduct(unfeatured)
                        syncSellerReceiptsAndWalletFromCloud()
                        addNotification(
                            title = "Publicado sem Patrocínio",
                            message = rpcRes?.error?.ifBlank { null }
                                ?: "Não foi possível confirmar o patrocínio no servidor. O anúncio \"$cleanTitle\" foi publicado normalmente.",
                            category = "SYSTEM",
                            targetProductId = productId,
                        )
                        return unfeatured
                    }
                }
            } else {
                val newBalance = (profileSnapshot.walletBalanceKz - sponsorCost).coerceAtLeast(0L)
                val updatedProfile = profileSnapshot.copy(
                    walletBalanceKz = newBalance,
                    updatedAt = now,
                )
                sellerProfileDao.saveProfile(updatedProfile)

                val tx = WalletTransactionEntity(
                    id = "tx_" + UUID.randomUUID().toString().take(10),
                    deviceId = updatedProfile.deviceId,
                    type = WalletTxType.SPONSOR_AD,
                    amountKz = -sponsorCost,
                    description = "Patrocínio ($sponsorDays dia${if (sponsorDays == 1) "" else "s"}): $cleanTitle",
                    createdAt = now,
                )
                walletTransactionDao.insertTransaction(tx)

                val notif = AppNotificationEntity(
                    id = UUID.randomUUID().toString().take(12),
                    title = "Produto Patrocinado na Vitrine!",
                    message = "\"$cleanTitle\" foi publicado com patrocínio de $sponsorDays dia(s) (-$sponsorCost DT).",
                    category = "SYSTEM",
                    targetProductId = productId,
                    isRead = false,
                    createdAt = now,
                )
                notificationDao.insertNotification(notif)
            }
        } else {
            cloud?.uploadProduct(
                product = entity,
                sellerDeviceId = profileSnapshot?.deviceId.orEmpty(),
            )
        }

        if (cloud != null && profileSnapshot != null) {
            val deviceSecret = ensureCloudDeviceSecret(profileSnapshot)
            runCatching {
                notifyConnectedPeersForProductCloud(
                    cloud = cloud,
                    product = entity,
                    ownDeviceId = profileSnapshot.deviceId,
                    pinHash = profileSnapshot.pinHash,
                    deviceSecret = deviceSecret,
                )
            }
        }

        return entity
    }

    private suspend fun notifyConnectedPeersForProductCloud(
        cloud: SupabaseCloudClient,
        product: ProductEntity,
        ownDeviceId: String,
        pinHash: String = "",
        deviceSecret: String = "",
    ) {
        val cDao = connectionDao ?: return
        val accepted = cDao.getAllSnapshot().filter {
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
        for (peerId in peerDeviceIds) {
            val notif = AppNotificationEntity(
                id = "conn_prod_${product.id}_$peerId",
                title = "Nova publicação de ${product.sellerName.ifBlank { "Conexão" }}",
                message = "\"${product.title}\" no Mercado",
                category = "CONNECTION_POST",
                targetProductId = product.id,
                openComments = false,
                isRead = false,
                createdAt = now,
                productId = product.id,
            )
            runCatching {
                cloud.pushNotificationCloud(
                    deviceId = peerId,
                    notif = notif,
                    senderDeviceId = ownDeviceId,
                    pinHash = pinHash,
                    deviceSecret = deviceSecret,
                )
            }
        }
    }

    suspend fun editProduct(
        product: ProductEntity,
        newTitle: String,
        newCleanDescription: String,
        newPriceKwanza: Long,
        newPriceOnRequest: Boolean,
        newIsNegotiable: Boolean,
    ): Result<Unit> = runCatching {
        val cleanTitle = InputSanitizer.requireSafeText(
            newTitle,
            "Título",
            InputSanitizer.MAX_PRODUCT_TITLE,
            required = true,
        )
        val cleanUserDesc = InputSanitizer.requireSafeText(
            newCleanDescription,
            "Descrição",
            2400,
            required = false,
            allowNewlines = true,
        )
        val existingParsed = com.example.util.PublishAttachmentCodec.extract(product.description)
        val composedDesc = com.example.util.PublishAttachmentCodec.composeDescription(
            userText = cleanUserDesc,
            attachments = existingParsed.attachments,
        )
        val effectivePrice = if (newPriceOnRequest) 0L else newPriceKwanza.coerceAtLeast(0L)
        dao.updateProductContent(
            id = product.id,
            title = cleanTitle,
            description = composedDesc,
            priceKwanza = effectivePrice,
            priceOnRequest = newPriceOnRequest,
            isNegotiable = newIsNegotiable,
        )
        val cloud = cloudClient?.takeIf { it.isConfigured }
        if (cloud != null) {
            val profile = sellerProfileDao.getProfileSnapshot()
            val deviceSecret = profile?.let { ensureCloudDeviceSecret(it) }.orEmpty()
            cloud.updateMyProductRpc(
                productId = product.id,
                deviceId = profile?.deviceId.orEmpty(),
                pinHash = profile?.pinHash.orEmpty(),
                deviceSecret = deviceSecret,
                title = cleanTitle,
                description = composedDesc,
                priceKwanza = effectivePrice,
                priceOnRequest = newPriceOnRequest,
                isNegotiable = newIsNegotiable,
            ).getOrThrow()
        }
    }

    suspend fun deleteProduct(product: ProductEntity) {
        val toDelete = buildList {
            addAll(product.mediaFilenames())
            if (product.thumbnailPath.isNotBlank() && product.thumbnailPath !in this) {
                add(product.thumbnailPath)
            }
        }
        dao.deleteProductById(product.id)
        commentDao.deleteAllForProduct(product.id)
        mediaStorage.deleteFiles(toDelete)

        cloudClient?.takeIf { it.isConfigured }?.let { cloud ->
            val profile = sellerProfileDao.getProfileSnapshot()
            val deviceSecret = profile?.let { ensureCloudDeviceSecret(it) }.orEmpty()
            cloud.deleteCloudProduct(
                productId = product.id,
                deviceId = profile?.deviceId.orEmpty(),
                pinHash = profile?.pinHash.orEmpty(),
                deviceSecret = deviceSecret,
            )
            val cloudPaths = toDelete.map { "products/${product.id}/$it" }
            if (cloudPaths.isNotEmpty()) {
                cloud.deleteStorageObjects("product-media", cloudPaths)
            }
        }
    }

    suspend fun fetchLatestAppVersion(): AppVersionInfo? {
        val cloud = cloudClient?.takeIf { it.isConfigured } ?: return null
        return cloud.fetchLatestAppVersion().getOrNull()
    }

    suspend fun registerAppDeviceHeartbeat(
        installId: String,
        deviceFingerprint: String,
        sellerDeviceId: String,
        isRegistered: Boolean,
        appVersion: String,
        appVersionCode: Int,
        deviceModel: String,
        osVersion: String,
        province: String,
        municipality: String,
    ) {
        val cloud = cloudClient?.takeIf { it.isConfigured } ?: return
        cloud.registerAppDeviceHeartbeat(
            installId = installId,
            deviceFingerprint = deviceFingerprint,
            sellerDeviceId = sellerDeviceId,
            isRegistered = isRegistered,
            appVersion = appVersion,
            appVersionCode = appVersionCode,
            deviceModel = deviceModel,
            osVersion = osVersion,
            province = province,
            municipality = municipality,
        )
    }

    suspend fun fetchSuperAdminDeviceStats(): Result<SuperAdminDeviceStats> {
        val cloud = cloudClient?.takeIf { it.isConfigured }
            ?: return Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado neste dispositivo.")))
        return cloud.fetchSuperAdminDeviceStats(
            adminEmail = activeAdminEmail,
            adminPasswordHash = activeAdminPasswordHash,
        )
    }

    suspend fun fetchPostViewsByRegion(postId: String): List<PostRegionViewStat> {
        val cloud = cloudClient?.takeIf { it.isConfigured } ?: return emptyList()
        return cloud.fetchPostViewsByRegion(postId).getOrDefault(emptyList())
    }

    suspend fun fetchAppSettings(): Result<AppSettingsInfo> {
        val cloud = cloudClient?.takeIf { it.isConfigured } ?: return Result.success(AppSettingsInfo())
        return cloud.fetchAppSettings()
    }

    suspend fun setForceUpdate(
        forceUpdate: Boolean,
        downloadUrl: String = "https://bit.ly/KonexaoOficial",
        minVersionCode: Int = 0,
        fallbackInAppUpdateEnabled: Boolean = true,
    ): Result<AppSettingsInfo> {
        val cloud = cloudClient?.takeIf { it.isConfigured }
            ?: return Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado neste dispositivo.")))
        return cloud.updateAppSettingsForceUpdate(
            adminEmail = activeAdminEmail,
            adminPasswordHash = activeAdminPasswordHash,
            forceUpdate = forceUpdate,
            downloadUrl = downloadUrl,
            minVersionCode = minVersionCode,
            fallbackInAppUpdateEnabled = fallbackInAppUpdateEnabled,
        )
    }

    suspend fun setInAppUpdateEnabled(
        enabled: Boolean,
        currentSettings: AppSettingsInfo,
    ): Result<AppSettingsInfo> {
        val cloud = cloudClient?.takeIf { it.isConfigured }
            ?: return Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado neste dispositivo.")))
        return cloud.setInAppUpdateEnabled(
            adminEmail = activeAdminEmail,
            adminPasswordHash = activeAdminPasswordHash,
            enabled = enabled,
            currentSettings = currentSettings,
        )
    }

    suspend fun fetchAdminMacroStats(period: AdminStatsPeriod): Result<AdminMacroStats> {
        val cloud = cloudClient?.takeIf { it.isConfigured }
        if (cloud != null) {
            val remote = cloud.fetchAdminMacroStats(
                adminEmail = activeAdminEmail,
                adminPasswordHash = activeAdminPasswordHash,
                period = period,
            )
            if (remote.isSuccess) return remote
        }

        // Fallback local com dados existentes no Room (para modo offline / sem ligação ao servidor)
        val sinceMs = SupabaseCloudClient.periodStartEpochMs(period)
        val localProducts = dao.getAllProductsSnapshot().filter { it.createdAt >= sinceMs }
        val localFeedPosts = socialFeedPostDao?.getAllPostsSnapshot().orEmpty().filter { it.createdAt >= sinceMs }
        val localProfile = sellerProfileDao.getProfileSnapshot()

        val provinceMap = linkedMapOf<String, LinkedHashMap<String, Int>>()
        var usersCount = 0
        if (localProfile != null) {
            val startedAt = localProfile.planStartedAt.takeIf { it > 0L } ?: System.currentTimeMillis()
            if (startedAt >= sinceMs) {
                usersCount = 1
                val prov = localProfile.originProvince.trim().ifBlank { "Luanda" }
                val mun = localProfile.originMunicipality.trim().ifBlank { AppI18n.format("Sede (%s)", prov) }
                val munMap = provinceMap.getOrPut(prov) { linkedMapOf() }
                munMap[mun] = (munMap[mun] ?: 0) + 1
            }
        }

        val provinces = provinceMap.entries.map { (prov, muns) ->
            val sortedMuns = muns.entries
                .map { MunicipalityUserCount(municipality = it.key, userCount = it.value) }
                .sortedByDescending { it.userCount }
            ProvinceUserBreakdown(
                province = prov,
                userCount = sortedMuns.sumOf { it.userCount },
                municipalities = sortedMuns,
            )
        }.sortedByDescending { it.userCount }

        val flatMuns = provinces.flatMap { pb ->
            pb.municipalities.map { m ->
                MunicipalityUserCount(
                    municipality = "${m.municipality} (${pb.province})",
                    userCount = m.userCount,
                )
            }
        }.sortedByDescending { it.userCount }

        val totalViews = localProducts.sumOf { it.viewsCount.toLong().coerceAtLeast(0L) } +
            localFeedPosts.sumOf { it.viewsCount.toLong().coerceAtLeast(0L) }

        return Result.success(
            AdminMacroStats(
                period = period,
                totalRegisteredUsers = usersCount,
                totalPublications = localProducts.size + localFeedPosts.size,
                totalProducts = localProducts.size,
                totalSocialPosts = localFeedPosts.size,
                totalViews = totalViews,
                usersByProvince = provinces,
                usersByMunicipality = flatMuns,
            ),
        )
    }

    suspend fun trackDeviceAnalytics(deviceId: String, province: String, municipality: String, appVersion: String) {
        val cloud = cloudClient?.takeIf { it.isConfigured } ?: return
        runCatching {
            cloud.trackDeviceAnalytics(deviceId, province, municipality, appVersion)
        }
    }

    suspend fun fetchOnlineAuthorKeys(): Set<String> {
        val cloud = cloudClient?.takeIf { it.isConfigured } ?: return emptySet()
        return cloud.fetchOnlineAuthorKeys().getOrDefault(emptySet())
    }

    suspend fun fetchDeviceAnalyticsStats(): Result<DeviceAnalyticsSummary> {
        val cloud = cloudClient?.takeIf { it.isConfigured }
            ?: return Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado neste dispositivo.")))
        return cloud.fetchDeviceAnalyticsStats(
            adminEmail = activeAdminEmail,
            adminPasswordHash = activeAdminPasswordHash,
        )
    }

    suspend fun translatePublicationText(
        title: String,
        text: String,
        targetLanguage: String,
    ): Result<Pair<String, String>> {
        val cloud = cloudClient?.takeIf { it.isConfigured }
            ?: return Result.failure(IllegalStateException(AppI18n.get("Tradução indisponível sem ligação ao Supabase.")))
        val deviceId = sellerProfileDao.getProfileSnapshot()?.deviceId
            ?: securePrefs?.getOrCreateInstallationActorId()
            .orEmpty()
        if (deviceId.isNotBlank()) {
            cloud.setUserDeviceSession(deviceId, securePrefs?.getDeviceSecret().orEmpty())
        }
        return cloud.invokeTranslateTextCloud(
            title = title,
            text = text,
            targetLanguage = targetLanguage,
        )
    }

    private fun generateDeviceId(): String =
        "AGO-" + UUID.randomUUID().toString().replace("-", "").take(10).uppercase()

    private fun generateAccountNumber(@Suppress("UNUSED_PARAMETER") deviceId: String): String {
        val digits = 1_000_000 + SECURE_RANDOM.nextInt(9_000_000)
        return "AM-$digits"
    }

    private fun computeFileSha256(file: File): String = runCatching {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(8192)
            var read = input.read(buf)
            while (read > 0) {
                md.update(buf, 0, read)
                read = input.read(buf)
            }
        }
        md.digest().joinToString("") { "%02x".format(it) }
    }.getOrDefault("")

    private fun hashPassword(email: String, password: String): String {
        val input = "$email:$password:angomercado_salt_v1"
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return digest.joinToString("") { "%02x".format(it) }
    }
}
