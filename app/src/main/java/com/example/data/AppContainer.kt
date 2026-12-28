package com.example.data

import android.app.Application
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.work.WorkManager
import com.example.BuildConfig
import com.example.i18n.AppI18n
import com.example.util.LocalNotificationHelper
import com.example.util.NetworkMonitor
import com.example.util.PublicationCountdownEngine
import com.example.worker.SyncQueueManager
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.security.MessageDigest

/**
 * Shared singleton dependency container so decoupled ViewModels share the exact same
 * Room database, encrypted preferences, repositories, cloud client, actor identity,
 * and cross-tab UI state.
 */
class AppContainer private constructor(application: Application) {

    val securePrefs: SecurePrefsManager = SecurePrefsManager(application)
    val onboardingPreferences: OnboardingPreferences = OnboardingPreferences(application)
    val networkMonitor: NetworkMonitor = NetworkMonitor(application)
    val database: AngoMercadoDatabase = AngoMercadoDatabase.getInstance(application)
    val mediaStorage: LocalMediaStorage = LocalMediaStorage(application)
    val cloudClient: SupabaseCloudClient = SupabaseCloudClient(mediaStorage)
    val realtimeManager: SupabaseRealtimeManager = SupabaseRealtimeManager(cloudClient)
    val syncQueueManager: SyncQueueManager = SyncQueueManager(application)
    val workManager: WorkManager? = syncQueueManager.workManager

    val isOfflineMode: Boolean
        get() = cloudClient.isOfflineMode

    val cloudConfigurationWarning: String?
        get() = cloudClient.configurationWarning

    private val backgroundHandler = CoroutineExceptionHandler { _, throwable ->
        Log.w("AppContainer", "Exceção capturada em tarefa de fundo: ${throwable.message}")
    }
    private val backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.IO + backgroundHandler)

    val productRepository: ProductRepository = ProductRepository(
        database.productDao(),
        database.sellerProfileDao(),
        database.productCommentDao(),
        database.paymentReceiptDao(),
        database.appNotificationDao(),
        database.adminConfigDao(),
        database.adminMemberDao(),
        database.searchDemandDao(),
        database.walletTransactionDao(),
        database.userInteractionDao(),
        mediaStorage,
        cloudClient,
        aiReceiptAnalyzer = SupabaseReceiptAnalyzer(cloudClient),
        onReceiptStatusChanged = { updatedReceipt ->
            LocalNotificationHelper.notifyReceiptStatusChanged(application, updatedReceipt)
        },
        context = application,
        syncQueueManager = syncQueueManager,
        onOfflineAction = { msg -> emitFeedback(msg) },
        socialFeedPostDao = database.socialFeedPostDao(),
        connectionDao = database.userConnectionDao(),
        onNewNotification = { notif ->
            LocalNotificationHelper.notifyGeneralAlert(application, notif)
        },
        adminAuditLogDao = database.adminAuditLogDao(),
    )

    val socialChatRepository: SocialAndChatRepository = SocialAndChatRepository(
        database.socialFeedPostDao(),
        database.socialFeedCommentDao(),
        database.chatDao(),
        database.seedAgentDao(),
        database.sellerProfileDao(),
        database.userConnectionDao(),
        database.savedPostDao(),
        database.feedbackReportDao(),
        cloudClient,
        seedAgentsService = SeedAgentsService(cloudClient = cloudClient),
        productDao = database.productDao(),
        notificationDao = database.appNotificationDao(),
        onConnectionAccepted = { conn, notif ->
            LocalNotificationHelper.notifyConnectionAccepted(
                context = application,
                peerName = conn.peerName,
                notificationId = notif.id,
                isAgent = conn.isEditorialAgentFollow(),
            )
            emitFeedback(
                if (conn.isEditorialAgentFollow()) {
                    AppI18n.format("%s aceitou o teu pedido de conexão!", conn.peerName)
                } else {
                    AppI18n.format("%s aceitou a tua conexão! Já podes enviar mensagem.", conn.peerName)
                },
            )
        },
        context = application,
        onOfflineAction = { msg -> emitFeedback(msg) },
        onNewNotification = { notif ->
            LocalNotificationHelper.notifyGeneralAlert(application, notif)
        },
        mediaStorage = mediaStorage,
    )

    val installationActorId: String = securePrefs.getOrCreateInstallationActorId()

    val deviceFingerprint: String = runCatching {
        val rawAndroidId = Settings.Secure.getString(
            application.contentResolver,
            Settings.Secure.ANDROID_ID,
        )?.trim().orEmpty()
        if (rawAndroidId.isBlank() || rawAndroidId.equals("9774d56d682e549c", ignoreCase = true)) {
            ""
        } else {
            val digest = MessageDigest.getInstance("SHA-256")
                .digest("konexao_device_v1:$rawAndroidId".toByteArray(Charsets.UTF_8))
            digest.joinToString("") { "%02x".format(it) }
        }
    }.getOrDefault("")

    private val _storageBytes = MutableStateFlow(0L)
    val storageBytes: StateFlow<Long> = _storageBytes.asStateFlow()

    private val _reactionFeedback = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val reactionFeedback: SharedFlow<String> = _reactionFeedback.asSharedFlow()

    private val _biometricTxRequired = MutableStateFlow(securePrefs.isBiometricRequiredForTransactions())
    val biometricTxRequired: StateFlow<Boolean> = _biometricTxRequired.asStateFlow()

    // Shared geographic filters across Vitrine, Comunidade, Mundo and KonexaoTopChrome
    val selectedProvince = MutableStateFlow("Todas")
    val selectedMunicipality = MutableStateFlow("Todos")
    val communityMunicipality = MutableStateFlow("Todos")
    val detectedDeviceProvince = MutableStateFlow<String?>(null)
    val activeChatConversationId = MutableStateFlow<String?>(null)
    val pendingDeepLinkTarget = MutableStateFlow<Pair<String, Boolean>?>(null)

    // Shared guest commenter identity (stored encrypted via SecurePrefsManager)
    val guestName = MutableStateFlow(securePrefs.getString(SecurePrefsManager.KEY_GUEST_NAME, ""))
    val guestProvince = MutableStateFlow(securePrefs.getString(SecurePrefsManager.KEY_GUEST_PROVINCE, "Luanda"))
    val guestMunicipality = MutableStateFlow(securePrefs.getString(SecurePrefsManager.KEY_GUEST_MUNICIPALITY, "Ingombota"))

    private val _countdownClockMs = MutableStateFlow(System.currentTimeMillis())
    val countdownClockMs: StateFlow<Long> = _countdownClockMs.asStateFlow()

    init {
        runCatching {
            networkMonitor.start()
        }.onFailure { err ->
            Log.w("AppContainer", "NetworkMonitor indisponível no arranque: ${err.message}")
        }
        runCatching {
            realtimeManager.start()
        }.onFailure { err ->
            Log.w("AppContainer", "Realtime indisponível no arranque (modo offline): ${err.message}")
        }
        runCatching {
            syncQueueManager.schedulePublicationLifecycleSweep()
        }.onFailure { err ->
            Log.w("AppContainer", "Sweep periódico indisponível no arranque: ${err.message}")
        }
        runCatching {
            syncQueueManager.scheduleNotificationSync()
        }.onFailure { err ->
            Log.w("AppContainer", "Sincronização de notificações indisponível no arranque: ${err.message}")
        }
        backgroundScope.launch {
            kotlinx.coroutines.flow.combine(
                database.chatDao().observeConversations(),
                activeChatConversationId,
            ) { conversations, activeId ->
                buildList {
                    activeId?.trim()?.takeIf { it.isNotBlank() }?.let { add(it) }
                    conversations.forEach { conv ->
                        if (conv.id.isNotBlank()) add(conv.id)
                    }
                }.distinct()
            }.collect { convIds ->
                runCatching { realtimeManager.setConversationIds(convIds) }
            }
        }
        backgroundScope.launch {
            try {
                runCatching { reportDeviceHeartbeat() }
                sweepExpiredPublications()
                val pendingPosts = database.socialFeedPostDao().getPendingUploadPosts()
                pendingPosts.forEach { post ->
                    syncQueueManager.schedulePostUpload(post.id)
                }
                val pendingTxs = database.walletTransactionDao().getPendingTransactions()
                pendingTxs.forEach { tx ->
                    val recoveredRecipient = if (tx.type == com.example.data.WalletTxType.TRANSFER_OUT) {
                        val afterPrefix = tx.description.substringAfter("Transferência para ", "").trim()
                        afterPrefix.substringBefore(" •").trim().takeIf { !it.contains("(") && it.length >= 4 }.orEmpty()
                    } else {
                        ""
                    }
                    syncQueueManager.scheduleWalletSync(
                        txId = tx.id,
                        recipientAccount = recoveredRecipient,
                        amountDt = kotlin.math.abs(tx.amountKz),
                        note = tx.description.substringAfter(" • ", ""),
                    )
                }
            } catch (t: Throwable) {
                Log.w("AppContainer", "Erro ao sincronizar pendências no arranque: ${t.message}")
            }
        }
        // Relógio inteligente de contagem regressiva para todos os tipos de publicação
        backgroundScope.launch {
            while (isActive) {
                try {
                    val now = System.currentTimeMillis()
                    _countdownClockMs.value = now
                    val products = runCatching { database.productDao().getAllProductsSnapshot() }.getOrDefault(emptyList())
                    val posts = runCatching { database.socialFeedPostDao().getAllPostsSnapshot() }.getOrDefault(emptyList())
                    val graceCutoff = now - PublicationCountdownEngine.OWNER_REPUBLISH_GRACE_AFTER_EXPIRY_MS
                    val hasExpiredNow = products.any {
                        (it.isFeatured && it.sponsoredUntil in 1..now) ||
                            (it.expiresAt in 1..graceCutoff)
                    } || posts.any {
                        (it.isFeatured && it.sponsoredUntil in 1..now) ||
                            (it.isSeed && it.isExpired(now)) ||
                            (!it.isSeed && it.expiresAt in 1..graceCutoff)
                    }
                    if (hasExpiredNow) {
                        runCatching { sweepExpiredPublications(now) }
                    }
                    val nextDelay = PublicationCountdownEngine.computeNextWakeDelayMs(products, posts, now)
                    delay(nextDelay)
                } catch (t: Throwable) {
                    Log.w("AppContainer", "Erro no ciclo de contagem regressiva: ${t.message}")
                    delay(60_000L)
                }
            }
        }
    }

    suspend fun sweepExpiredPublications(now: Long = System.currentTimeMillis()): Int {
        val marketChanges = runCatching { productRepository.sweepExpiredMarketAndSponsors(now) }.getOrDefault(0)
        val socialChanges = runCatching { socialChatRepository.sweepExpiredSocialAndSponsors(now) }.getOrDefault(0)
        _countdownClockMs.value = now
        return marketChanges + socialChanges
    }

    suspend fun currentActorId(): String =
        productRepository.getSellerProfile()?.deviceId?.takeIf { it.isNotBlank() } ?: installationActorId

    suspend fun currentActorIds(): List<String> =
        listOfNotNull(
            installationActorId,
            productRepository.getSellerProfile()?.deviceId?.takeIf { it.isNotBlank() },
        ).distinct()

    suspend fun refreshStorageBytes() {
        _storageBytes.value = runCatching { productRepository.getTotalStorageBytes() }.getOrDefault(0L)
    }

    suspend fun reportDeviceHeartbeat(explicitProfile: SellerProfileEntity? = null) {
        val profile = explicitProfile ?: runCatching { productRepository.getSellerProfile() }.getOrNull()
        val sellerDeviceId = profile?.deviceId?.trim().orEmpty()
        val isRegistered = sellerDeviceId.isNotBlank()
        val province = profile?.originProvince?.takeIf { it.isNotBlank() }
            ?: detectedDeviceProvince.value?.takeIf { it.isNotBlank() }
            ?: selectedProvince.value.takeIf { it.isNotBlank() && it != "Todas" }
            ?: guestProvince.value
        val municipality = profile?.originMunicipality?.takeIf { it.isNotBlank() }
            ?: guestMunicipality.value
        val deviceModel = listOf(Build.MANUFACTURER, Build.MODEL)
            .map { it?.trim().orEmpty() }
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(" ")
            .ifBlank { "Android" }
        val osVersion = "Android ${Build.VERSION.RELEASE ?: ""}".trim()
        productRepository.registerAppDeviceHeartbeat(
            installId = installationActorId,
            deviceFingerprint = deviceFingerprint,
            sellerDeviceId = sellerDeviceId,
            isRegistered = isRegistered,
            appVersion = BuildConfig.VERSION_NAME,
            appVersionCode = BuildConfig.VERSION_CODE,
            deviceModel = deviceModel,
            osVersion = osVersion,
            province = province,
            municipality = municipality,
        )
    }

    fun emitFeedback(message: String) {
        _reactionFeedback.tryEmit(message)
    }

    suspend fun emitFeedbackSuspend(message: String) {
        _reactionFeedback.emit(message)
    }

    fun setBiometricTxRequired(required: Boolean) {
        securePrefs.setBiometricRequiredForTransactions(required)
        _biometricTxRequired.value = required
    }

    fun saveGuestIdentity(name: String, province: String, municipality: String) {
        securePrefs.putString(SecurePrefsManager.KEY_GUEST_NAME, name)
        securePrefs.putString(SecurePrefsManager.KEY_GUEST_PROVINCE, province)
        securePrefs.putString(SecurePrefsManager.KEY_GUEST_MUNICIPALITY, municipality)
        guestName.value = name
        guestProvince.value = province
        guestMunicipality.value = municipality
    }

    companion object {
        @Volatile
        private var INSTANCE: AppContainer? = null

        fun getInstance(application: Application): AppContainer {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: AppContainer(application).also { INSTANCE = it }
            }
        }
    }
}
