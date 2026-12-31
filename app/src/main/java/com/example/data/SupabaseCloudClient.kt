package com.example.data

import android.util.Log
import com.example.BuildConfig
import com.example.i18n.AppI18n
import com.example.util.RateLimitHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.withContext
import okhttp3.Dns
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.Inet4Address
import java.net.InetAddress
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLPeerUnverifiedException

data class SqlRpcOutcome(
    val ok: Boolean,
    val error: String = "",
    val newBalance: Long = 0L,
    val bonusGranted: Boolean = false,
    val sellerTier: String = "",
)

data class DtTransferCloudResult(
    val ok: Boolean,
    val senderNewBalance: Long = 0L,
    val recipientName: String = "",
    val recipientAccount: String = "",
    val error: String = "",
)

data class ReactionSqlOutcome(
    val ok: Boolean,
    val alreadyReacted: Boolean = false,
    val reactionType: String = "",
    val likesCount: Int = 0,
    val firesCount: Int = 0,
    val error: String = "",
)

data class CommentSqlOutcome(
    val ok: Boolean,
    val alreadyCommented: Boolean = false,
    val commentsCount: Int = 0,
    val error: String = "",
)

data class ViewSqlOutcome(
    val ok: Boolean,
    val viewsCount: Int = 0,
    val regionStats: Map<String, Int> = emptyMap(),
    val error: String = "",
)

data class SellerRecoverySqlOutcome(
    val ok: Boolean,
    val seller: SellerProfileEntity? = null,
    val requiresPin: Boolean = false,
    val requiresLegacyAccount: Boolean = false,
    val needsPinSetup: Boolean = false,
    val locked: Boolean = false,
    val deviceSecret: String = "",
    val error: String = "",
)

data class AdminAuthSqlOutcome(
    val ok: Boolean,
    val member: AdminMemberEntity? = null,
    val jwt: String = "",
    val error: String = "",
)

data class ReferralClaimOutcome(
    val ok: Boolean,
    val inviterName: String = "",
    val inviterAccount: String = "",
    val bonusDt: Long = 0L,
    val error: String = "",
)

data class ReferralStatsOutcome(
    val ok: Boolean,
    val totalInvites: Int = 0,
    val totalBonusDt: Long = 0L,
    val referredBy: String = "",
)

data class DocumentAiVerificationOutcome(
    val ok: Boolean,
    val aiAvailable: Boolean = false,
    val approved: Boolean = false,
    val status: String = BiVerificationStatus.PENDING,
    val targetTier: String = SellerTier.VERIFIED,
    val confidence: Int = 0,
    val aiRecommendation: String = "MANUAL_REVIEW",
    val aiConfidence: Double = 0.0,
    val aiReason: String = "",
    val extractedDocNumber: String = "",
    val expiresAtMs: Long = 0L,
    val summary: String = "",
    val rejectionReason: String = "",
    val deletedCloudFiles: Boolean = false,
)

data class SignedVerificationDocument(
    val role: String,
    val path: String,
    val signedUrl: String,
)

data class ExtractedVerificationDocument(
    val role: String,
    val docType: String = "",
    val documentNumber: String = "",
    val holderOrCompanyName: String = "",
    val issueDate: String = "",
    val expiryDate: String = "",
    val isExpired: Boolean = false,
    val summary: String = "",
)

data class PendingVerificationItem(
    val deviceId: String,
    val name: String,
    val contact: String = "",
    val biNumber: String = "",
    val companyNif: String = "",
    val sellerTier: String = SellerTier.BASIC,
    val targetVerificationTier: String = SellerTier.VERIFIED,
    val biStatus: String = BiVerificationStatus.PENDING,
    val submittedAt: Long = 0L,
    val biPhotoPath: String = "",
    val biBackPhotoPath: String = "",
    val selfiePhotoPath: String = "",
    val signedBiFront: String = "",
    val signedBiBack: String = "",
    val signedSelfie: String = "",
    val signedDocuments: List<SignedVerificationDocument> = emptyList(),
    val extractedDocuments: List<ExtractedVerificationDocument> = emptyList(),
    val aiRecommendation: String = "MANUAL_REVIEW",
    val aiConfidence: Double = 0.0,
    val aiReason: String = "",
    val aiVerificationSummary: String = "",
    val documentExpiresAt: Long = 0L,
)

data class AppVersionInfo(
    val versionCode: Int,
    val downloadUrl: String,
    val apkUrl: String = "",
    val apkSha256: String = "",
)

data class DeviceBreakdownItem(
    val label: String,
    val count: Int,
)

data class SuperAdminDeviceStats(
    val totalDevices: Int = 0,
    val totalInstallations: Int = 0,
    val registeredDevices: Int = 0,
    val unregisteredDevices: Int = 0,
    val activeLast24h: Int = 0,
    val activeLast7d: Int = 0,
    val newToday: Int = 0,
    val byProvince: List<DeviceBreakdownItem> = emptyList(),
    val byVersion: List<DeviceBreakdownItem> = emptyList(),
)

data class PostRegionViewStat(
    val province: String,
    val municipality: String,
    val viewCount: Int,
)

data class ConnectionRpcOutcome(
    val ok: Boolean,
    val action: String = "",
    val id: String = "",
    val status: String = "",
    val error: String = "",
)

data class AppSettingsInfo(
    val forceUpdate: Boolean = false,
    val downloadUrl: String = "https://bit.ly/KonexaoOficial",
    val minVersionCode: Int = 0,
    val inAppUpdateEnabled: Boolean = true,
    val updatedAt: Long = 0L,
)

enum class AdminStatsPeriod(val label: String) {
    TODAY("Hoje"),
    WEEK("Esta Semana"),
    MONTH("Este Mês"),
}

data class MunicipalityUserCount(
    val municipality: String,
    val userCount: Int,
)

data class ProvinceUserBreakdown(
    val province: String,
    val userCount: Int,
    val municipalities: List<MunicipalityUserCount> = emptyList(),
)

data class AdminMacroStats(
    val period: AdminStatsPeriod = AdminStatsPeriod.MONTH,
    val totalRegisteredUsers: Int = 0,
    val totalPublications: Int = 0,
    val totalProducts: Int = 0,
    val totalSocialPosts: Int = 0,
    val totalViews: Long = 0L,
    val usersByProvince: List<ProvinceUserBreakdown> = emptyList(),
    val usersByMunicipality: List<MunicipalityUserCount> = emptyList(),
    val generatedAt: Long = System.currentTimeMillis(),
)

data class DeviceAnalyticsSummary(
    val totalInstallations: Int = 0,
    val activeDevices30d: Int = 0,
    val inactiveDevices30d: Int = 0,
    val byProvince: List<ProvinceUserBreakdown> = emptyList(),
    val generatedAt: Long = System.currentTimeMillis(),
)

data class RemoteConversationRecord(
    val conversation: ChatConversationEntity,
    val lastSenderId: String = "",
)

class SupabaseCloudClient(
    private val mediaStorage: LocalMediaStorage,
) {
    private val rawBaseUrl: String = readBuildConfigSafely { BuildConfig.SUPABASE_URL }
        .trim()
        .trim('"', '\'')
        .replace("\r", "")
        .replace("\n", "")
        .trimEnd('/')

    private val baseUrl: String = rawBaseUrl
        .removeSuffix("/rest/v1")
        .removeSuffix("/storage/v1")
        .removeSuffix("/functions/v1")
        .trimEnd('/')

    private val anonKey: String = readBuildConfigSafely { BuildConfig.SUPABASE_ANON_KEY }
        .trim()
        .trim('"', '\'')
        .replace("\r", "")
        .replace("\n", "")

    private val validHttpBaseUrl: Boolean = runCatching {
        baseUrl.startsWith("https://") &&
            !baseUrl.contains("DEFAULT_VALUE", ignoreCase = true) &&
            baseUrl.toHttpUrlOrNull() != null
    }.getOrDefault(false)

    private val validAnonKey: Boolean = anonKey.isNotBlank() &&
        !anonKey.contains("DEFAULT_VALUE", ignoreCase = true) &&
        anonKey.all { ch -> ch.code in 0x21..0x7E }

    val isConfigured: Boolean
        get() = validHttpBaseUrl && validAnonKey

    val isOfflineMode: Boolean
        get() = !isConfigured

    private fun extractSupabaseErrorDetail(code: Int, rawBody: String, prefix: String): String {
        val parsed = runCatching {
            val obj = JSONObject(rawBody)
            obj.optString("message").ifBlank {
                obj.optString("error").ifBlank { obj.optString("hint") }
            }
        }.getOrNull().orEmpty().trim()
        return if (parsed.isNotBlank()) "$prefix ($code): $parsed" else "$prefix ($code)"
    }

    val configurationWarning: String? = when {
        !validHttpBaseUrl -> AppI18n.get("SUPABASE_URL ausente ou inválida — Modo Offline ativado.")
        !validAnonKey -> AppI18n.get("SUPABASE_ANON_KEY ausente ou inválida — Modo Offline ativado.")
        else -> null
    }

    init {
        configurationWarning?.let { warning ->
            Log.w(TAG, warning)
        }
    }

    private val ipv4FirstDns = object : Dns {
        override fun lookup(hostname: String): List<InetAddress> {
            val all = Dns.SYSTEM.lookup(hostname)
            val v4 = all.filterIsInstance<Inet4Address>()
            val other = all.filter { it !is Inet4Address }
            return (v4 + other).ifEmpty { all }
        }
    }

    private val fallbackRotatedDns = object : Dns {
        override fun lookup(hostname: String): List<InetAddress> {
            val all = Dns.SYSTEM.lookup(hostname)
            val v4 = all.filterIsInstance<Inet4Address>().reversed()
            val other = all.filter { it !is Inet4Address }
            return (v4 + other).ifEmpty { all }
        }
    }

    private val client: OkHttpClient by lazy {
        // Confia na cadeia oficial de CAs do Android + TLS 1.2/1.3 + verificação de hostname
        // (cleartextTrafficPermitted="false" em network_security_config.xml).
        // Evita bloqueios totais em APKs Release quando a Cloudflare/Supabase roda certificados automaticamente.
        OkHttpClient.Builder()
            .dns(ipv4FirstDns)
            .retryOnConnectionFailure(true)
            .addInterceptor { chain ->
                try {
                    chain.proceed(chain.request())
                } catch (e: SSLPeerUnverifiedException) {
                    Log.e(TAG, "Falha de verificação TLS/SSL: ${e.message}", e)
                    notifySslPinningError()
                    throw IOException(SSL_PINNING_ERROR_MESSAGE, e)
                }
            }
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .build()
    }

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    @Volatile
    private var cachedPublicSellersDirectory: List<SellerProfileEntity> = emptyList()

    @Volatile
    private var cachedPublicSellersAtMs: Long = 0L

    @Volatile
    private var sessionAdminEmail: String = ""

    @Volatile
    private var sessionAdminPasswordHash: String = ""

    @Volatile
    private var sessionAdminJwt: String = ""

    @Volatile
    private var sessionDeviceId: String = ""

    @Volatile
    private var sessionDeviceSecret: String = ""

    fun setAdminSession(email: String, passwordHash: String, jwt: String = "") {
        sessionAdminEmail = email.trim().lowercase()
        sessionAdminPasswordHash = passwordHash.trim().lowercase()
        sessionAdminJwt = jwt.trim()
    }

    fun clearAdminSession() {
        sessionAdminEmail = ""
        sessionAdminPasswordHash = ""
        sessionAdminJwt = ""
    }

    fun setUserDeviceSession(deviceId: String, deviceSecret: String = "") {
        val nextDevice = deviceId.trim()
        val deviceChanged = sessionDeviceId.isNotBlank() && sessionDeviceId != nextDevice
        sessionDeviceId = nextDevice
        if (deviceSecret.isNotBlank()) {
            sessionDeviceSecret = deviceSecret.trim()
        } else if (deviceChanged) {
            sessionDeviceSecret = ""
        }
    }

    fun clearUserDeviceSession() {
        sessionDeviceId = ""
        sessionDeviceSecret = ""
    }

    private fun Request.Builder.withSupabaseHeaders(prefer: String? = null): Request.Builder {
        if (validAnonKey) {
            runCatching {
                header("apikey", anonKey)
                header("Authorization", "Bearer $anonKey")
            }.onFailure { err ->
                Log.w(TAG, "Cabeçalho Supabase inválido: ${err.message}")
            }
        }
        if (!prefer.isNullOrBlank()) {
            runCatching { header("Prefer", prefer) }
        }
        return this
    }

    private fun Request.Builder.withAdminHeaders(prefer: String? = null): Request.Builder {
        if (validAnonKey) {
            runCatching { header("apikey", anonKey) }
        }
        val bearer = sessionAdminJwt.ifBlank { anonKey }
        if (bearer.isNotBlank()) {
            runCatching { header("Authorization", "Bearer $bearer") }
        }
        if (!prefer.isNullOrBlank()) {
            runCatching { header("Prefer", prefer) }
        }
        return this
    }

    fun anonKeyForRealtime(): String = if (validAnonKey) anonKey else ""

    fun openRealtimeWebSocket(listener: WebSocketListener): WebSocket? {
        if (!isConfigured) return null
        return runCatching {
            val wsBase = when {
                baseUrl.startsWith("https://") -> "wss://" + baseUrl.removePrefix("https://")
                baseUrl.startsWith("http://") -> "ws://" + baseUrl.removePrefix("http://")
                else -> return null
            }
            val encodedKey = java.net.URLEncoder.encode(anonKey, "UTF-8")
            val req = Request.Builder()
                .url("$wsBase/realtime/v1/websocket?apikey=$encodedKey&vsn=1.0.0")
                .build()
            client.newWebSocket(req, listener)
        }.onFailure { err ->
            Log.w(TAG, "Falha ao abrir WebSocket Realtime (continuando em modo offline): ${err.message}")
        }.getOrNull()
    }

    companion object {
        private const val TAG = "SupabaseCloudClient"
        private const val PUBLIC_SELLERS_SELECT =
            "device_id,account_number,seller_tier,account_type,name,bio,origin_province,origin_municipality,target_province,target_municipality,avatar_path,bi_status,connections_count,marital_status,updated_at,company_nif"
        private const val PUBLIC_SELLERS_FALLBACK_SELECT =
            "device_id,account_number,seller_tier,name,bio,origin_province,origin_municipality,target_province,target_municipality,avatar_path,bi_status,connections_count,updated_at"
        const val SSL_PINNING_ERROR_MESSAGE =
            "Falha de segurança na ligação HTTPS. Verifique a data/hora do telemóvel ou a sua rede e tente novamente."

        private val _sslErrorEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
        val sslErrorEvents: SharedFlow<String> = _sslErrorEvents.asSharedFlow()

        @Volatile
        private var lastSslAlertEpochMs: Long = 0L

        fun notifySslPinningError() {
            val now = System.currentTimeMillis()
            if (now - lastSslAlertEpochMs >= 4_000L) {
                lastSslAlertEpochMs = now
                _sslErrorEvents.tryEmit(AppI18n.get(SSL_PINNING_ERROR_MESSAGE))
            }
        }

        private inline fun readBuildConfigSafely(block: () -> String?): String =
            try {
                block().orEmpty()
            } catch (t: Throwable) {
                Log.w(TAG, "Falha ao ler BuildConfig do Secrets: ${t.message}")
                ""
            }

        fun periodStartEpochMs(period: AdminStatsPeriod, nowMs: Long = System.currentTimeMillis()): Long {
            val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Africa/Luanda")).apply {
                timeInMillis = nowMs
                set(java.util.Calendar.HOUR_OF_DAY, 0)
                set(java.util.Calendar.MINUTE, 0)
                set(java.util.Calendar.SECOND, 0)
                set(java.util.Calendar.MILLISECOND, 0)
                when (period) {
                    AdminStatsPeriod.TODAY -> Unit
                    AdminStatsPeriod.WEEK -> {
                        firstDayOfWeek = java.util.Calendar.MONDAY
                        set(java.util.Calendar.DAY_OF_WEEK, java.util.Calendar.MONDAY)
                    }
                    AdminStatsPeriod.MONTH -> {
                        set(java.util.Calendar.DAY_OF_MONTH, 1)
                    }
                }
            }
            return cal.timeInMillis
        }
    }

    // --- STORAGE ---

    suspend fun uploadMediaFile(
        bucket: String,
        objectPath: String,
        file: File,
        mimeType: String = "image/jpeg",
    ): Result<String> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
        if (!file.exists()) return@withContext Result.failure(IllegalStateException(AppI18n.format("Ficheiro inexistente: %s", file.name)))

        runCatching {
            val url = "$baseUrl/storage/v1/object/$bucket/$objectPath"
            val body = file.asRequestBody(mimeType.toMediaType())
            val req = Request.Builder()
                .url(url)
                .withSupabaseHeaders()
                .post(body)
                .build()

            val (firstCode, firstErr) = client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) return@runCatching "$baseUrl/storage/v1/object/public/$bucket/$objectPath"
                resp.code to resp.body?.string().orEmpty()
            }
            val alreadyExists = firstCode == 409 ||
                firstErr.contains("already exists", ignoreCase = true) ||
                firstErr.contains("duplicate", ignoreCase = true)
            if (alreadyExists) {
                return@runCatching "$baseUrl/storage/v1/object/public/$bucket/$objectPath"
            }
            // Fallback com x-upsert apenas se o bucket permitir substituição explícita
            val upsertReq = Request.Builder()
                .url(url)
                .withSupabaseHeaders()
                .header("x-upsert", "true")
                .post(file.asRequestBody(mimeType.toMediaType()))
                .build()
            client.newCall(upsertReq).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val err = resp.body?.string().orEmpty()
                    val dup = resp.code == 409 ||
                        err.contains("already exists", ignoreCase = true) ||
                        err.contains("duplicate", ignoreCase = true)
                    if (!dup) {
                        throw IllegalStateException("Upload Storage (${resp.code}): $err")
                    }
                }
            }
            "$baseUrl/storage/v1/object/public/$bucket/$objectPath"
        }
    }

    suspend fun deleteStorageObjects(bucket: String, objectPaths: List<String>): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!isConfigured || objectPaths.isEmpty()) return@withContext Result.success(Unit)
            runCatching {
                val payload = JSONObject().put("prefixes", JSONArray(objectPaths))
                val req = Request.Builder()
                    .url("$baseUrl/storage/v1/object/$bucket")
                    .withSupabaseHeaders()
                    .delete(payload.toString().toRequestBody(jsonMediaType))
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful && resp.code != 404) {
                        throw IllegalStateException("Erro ao apagar Storage (${resp.code})")
                    }
                }
            }
        }

    suspend fun downloadMediaIfMissing(bucket: String, objectPath: String, localFilename: String): Boolean =
        withContext(Dispatchers.IO) {
            if (!isConfigured || localFilename.isBlank()) return@withContext false
            val dest = File(mediaStorage.mediaDir, localFilename)
            if (dest.exists() && dest.length() > 0L) return@withContext true

            runCatching {
                val url = "$baseUrl/storage/v1/object/public/$bucket/$objectPath"
                val req = Request.Builder().url(url).get().build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@runCatching false
                    val bytes = resp.body?.byteStream() ?: return@runCatching false
                    FileOutputStream(dest).use { out -> bytes.copyTo(out) }
                    true
                }
            }.getOrDefault(false)
        }

    // --- PRODUCTS ---

    suspend fun uploadProduct(
        product: ProductEntity,
        sellerDeviceId: String = sessionDeviceId,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
        runCatching {
            RateLimitHelper.checkRateLimit(
                supabaseUrl = baseUrl,
                anonKey = anonKey,
                client = client,
                actionKey = "publish_product:${product.sellerContact.ifBlank { product.sellerName }}",
                maxLimit = 10,
                windowSeconds = 60,
            ).getOrThrow()
            val filenames = product.mediaFilenames()
            filenames.forEach { fname ->
                val lower = fname.lowercase()
                val isExternalOrVideo = lower.startsWith("http://") || lower.startsWith("https://") ||
                    lower.endsWith(".mp4") || lower.endsWith(".mov") ||
                    lower.endsWith(".mkv") || lower.endsWith(".webm")
                if (!isExternalOrVideo) {
                    val f = mediaStorage.getMediaFile(fname)
                    if (f != null && f.exists()) {
                        uploadMediaFile("product-media", "products/${product.id}/$fname", f, "image/jpeg").getOrThrow()
                    }
                }
            }
            if (product.thumbnailPath.isNotBlank() && product.thumbnailPath !in filenames && !product.thumbnailPath.startsWith("http")) {
                val tf = mediaStorage.getMediaFile(product.thumbnailPath)
                if (tf != null && tf.exists()) {
                    uploadMediaFile("product-media", "products/${product.id}/${product.thumbnailPath}", tf, "image/jpeg")
                }
            }
            if (product.sellerAvatarPath.isNotBlank()) {
                val af = mediaStorage.getMediaFile(product.sellerAvatarPath)
                if (af != null && af.exists()) {
                    uploadMediaFile("product-media", "avatars/${product.sellerAvatarPath}", af, "image/jpeg")
                }
            }

            val effSellerDeviceId = sellerDeviceId.trim().ifBlank { sessionDeviceId }

            fun buildPayload(includeExtended: Boolean) = JSONObject().apply {
                put("id", product.id)
                put("title", product.title)
                put("description", product.description)
                put("price_kwanza", product.priceKwanza)
                put("price_on_request", product.priceOnRequest)
                put("is_negotiable", product.isNegotiable)
                put("post_mode", product.postMode)
                put("category", product.category)
                put("location", product.location)
                put("seller_name", product.sellerName)
                put("seller_contact", product.sellerContact)
                put("alternative_contact", product.alternativeContact)
                put("seller_avatar_path", product.sellerAvatarPath)
                put("seller_verified", product.sellerVerified)
                put("origin_province", product.originProvince)
                put("origin_municipality", product.originMunicipality)
                put("target_province", product.targetProvince)
                put("target_municipality", product.targetMunicipality)
                put("is_featured", product.isFeatured)
                put("sponsored_until", product.sponsoredUntil)
                put("media_type", product.mediaType)
                put("media_paths_json", product.mediaPathsJson)
                put("thumbnail_path", product.thumbnailPath)
                put("video_duration_ms", product.videoDurationMs)
                put("total_media_bytes", product.totalMediaBytes)
                put("created_at", product.createdAt)
                put("expires_at", product.expiresAt)
                put("likes_count", product.likesCount)
                put("fires_count", product.firesCount)
                put("comments_count", product.commentsCount)
                put("views_count", product.viewsCount)
                if (includeExtended) {
                    if (effSellerDeviceId.isNotBlank()) {
                        put("seller_device_id", effSellerDeviceId)
                    }
                    put("author_connections_count", product.authorConnectionsCount)
                    put("account_type", product.accountType)
                    put("sponsor_scope", product.sponsorScope)
                }
            }

            // Usa ignore-duplicates (INSERT puro) pois UPDATE anónimo em products foi revogado por segurança no Trilho F.
            val req = Request.Builder()
                .url("$baseUrl/rest/v1/products?on_conflict=id")
                .withSupabaseHeaders("resolution=ignore-duplicates")
                .post(buildPayload(true).toString().toRequestBody(jsonMediaType))
                .build()

            val firstCode = client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful || resp.code == 409) return@runCatching
                if (resp.code == 400 || resp.code == 404) resp.code else {
                    throw IllegalStateException("Erro ao publicar na nuvem (${resp.code}): ${resp.body?.string()}")
                }
            }
            if (firstCode == 400 || firstCode == 404) {
                val fallbackReq = Request.Builder()
                    .url("$baseUrl/rest/v1/products?on_conflict=id")
                    .withSupabaseHeaders("resolution=ignore-duplicates")
                    .post(buildPayload(false).toString().toRequestBody(jsonMediaType))
                    .build()
                client.newCall(fallbackReq).execute().use { resp ->
                    if (!resp.isSuccessful && resp.code != 409) {
                        throw IllegalStateException("Erro ao publicar na nuvem (${resp.code}): ${resp.body?.string()}")
                    }
                }
            }
        }
    }

    private suspend fun parseAndHydrateProduct(obj: JSONObject, now: Long): ProductEntity {
        val entity = ProductEntity(
            id = obj.getString("id"),
            title = obj.optString("title"),
            description = obj.optString("description"),
            priceKwanza = obj.optLong("price_kwanza", 0L),
            priceOnRequest = obj.optBoolean("price_on_request", false),
            isNegotiable = obj.optBoolean("is_negotiable", false),
            postMode = obj.optString("post_mode", ProductPostMode.SELL).ifBlank { ProductPostMode.SELL },
            category = obj.optString("category", "Outros"),
            location = obj.optString("location"),
            sellerName = obj.optString("seller_name"),
            sellerContact = obj.optString("seller_contact"),
            alternativeContact = obj.optString("alternative_contact"),
            sellerAvatarPath = obj.optString("seller_avatar_path"),
            sellerVerified = obj.optBoolean("seller_verified", false),
            accountType = obj.optString("account_type", AccountType.STORE).ifBlank { AccountType.STORE },
            originProvince = obj.optString("origin_province", "Luanda"),
            originMunicipality = obj.optString("origin_municipality", "Luanda"),
            targetProvince = obj.optString("target_province", "Luanda"),
            targetMunicipality = obj.optString("target_municipality", "Luanda"),
            isFeatured = obj.optBoolean("is_featured", false),
            sponsoredUntil = obj.optLong("sponsored_until", 0L),
            sponsorScope = obj.optString("sponsor_scope", SponsorScope.LOCAL).ifBlank { SponsorScope.LOCAL },
            mediaType = obj.optString("media_type", ProductMediaType.PHOTOS.raw),
            mediaPathsJson = obj.optString("media_paths_json", "[]"),
            thumbnailPath = obj.optString("thumbnail_path"),
            videoDurationMs = obj.optLong("video_duration_ms", 0L),
            totalMediaBytes = obj.optLong("total_media_bytes", 0L),
            createdAt = obj.optLong("created_at", now),
            expiresAt = obj.optLong("expires_at", now + 48 * 3600 * 1000L),
            likesCount = obj.optInt("likes_count", 0),
            firesCount = obj.optInt("fires_count", 0),
            commentsCount = obj.optInt("comments_count", 0),
            viewsCount = obj.optInt("views_count", 0),
            authorConnectionsCount = obj.optInt("author_connections_count", 0),
        )
        entity.mediaFilenames().forEach { fname ->
            downloadMediaIfMissing("product-media", "products/${entity.id}/$fname", fname)
        }
        if (entity.thumbnailPath.isNotBlank()) {
            downloadMediaIfMissing("product-media", "products/${entity.id}/${entity.thumbnailPath}", entity.thumbnailPath)
        }
        if (entity.sellerAvatarPath.isNotBlank()) {
            downloadMediaIfMissing("product-media", "avatars/${entity.sellerAvatarPath}", entity.sellerAvatarPath)
        }
        return entity
    }

    suspend fun fetchActiveProducts(limit: Int = 40, offset: Int = 0): Result<List<ProductEntity>> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
        runCatching {
            val now = System.currentTimeMillis()
            val targetMax = limit.coerceIn(1, 600)
            val pageSize = minOf(200, targetMax)
            val result = mutableListOf<ProductEntity>()
            var currentOffset = offset.coerceAtLeast(0)
            while (result.size < targetMax) {
                val requestLimit = minOf(pageSize, targetMax - result.size)
                val url = "$baseUrl/rest/v1/products?expires_at=gt.$now&order=is_featured.desc,seller_verified.desc,created_at.desc&limit=$requestLimit&offset=$currentOffset"
                val req = Request.Builder().url(url).withSupabaseHeaders().get().build()
                val bodyStr = client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) throw IllegalStateException("Erro ao buscar vitrine (${resp.code})")
                    resp.body?.string().orEmpty()
                }
                val arr = JSONArray(bodyStr.ifBlank { "[]" })
                for (i in 0 until arr.length()) {
                    result.add(parseAndHydrateProduct(arr.getJSONObject(i), now))
                }
                if (arr.length() < requestLimit) break
                currentOffset += requestLimit
            }
            result
        }
    }

    suspend fun fetchProductByIdCloud(productId: String): Result<ProductEntity?> = withContext(Dispatchers.IO) {
        if (!isConfigured || productId.isBlank()) {
            return@withContext Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
        }
        runCatching {
            val encodedId = java.net.URLEncoder.encode(productId.trim(), "UTF-8")
            val req = Request.Builder()
                .url("$baseUrl/rest/v1/products?id=eq.$encodedId&limit=1")
                .withSupabaseHeaders()
                .get()
                .build()
            val bodyStr = client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IllegalStateException("Erro ao buscar produto (${resp.code})")
                resp.body?.string().orEmpty()
            }
            val arr = JSONArray(bodyStr)
            if (arr.length() == 0) null else parseAndHydrateProduct(arr.getJSONObject(0), System.currentTimeMillis())
        }
    }

    suspend fun patchProductFields(productId: String, fields: JSONObject): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) return@withContext Result.success(Unit)
            runCatching {
                val req = Request.Builder()
                    .url("$baseUrl/rest/v1/products?id=eq.$productId")
                    .withSupabaseHeaders()
                    .patch(fields.toString().toRequestBody(jsonMediaType))
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) throw IllegalStateException("Erro ao atualizar anúncio (${resp.code})")
                }
            }
        }

    suspend fun updateMyProductRpc(
        productId: String,
        deviceId: String = "",
        pinHash: String = "",
        deviceSecret: String = "",
        title: String? = null,
        description: String? = null,
        priceKwanza: Long? = null,
        priceOnRequest: Boolean? = null,
        isNegotiable: Boolean? = null,
        expiresAt: Long? = null,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isConfigured || productId.isBlank()) return@withContext Result.success(Unit)
        runCatching {
            val effDevice = deviceId.trim().ifBlank { sessionDeviceId }
            val effSecret = deviceSecret.trim().ifBlank { sessionDeviceSecret }
            if (effDevice.isNotBlank() && (pinHash.isNotBlank() || effSecret.isNotBlank())) {
                val payload = JSONObject().apply {
                    put("p_device_id", effDevice)
                    if (pinHash.isNotBlank()) put("p_pin_hash", pinHash.trim().lowercase())
                    if (effSecret.isNotBlank()) put("p_device_secret", effSecret)
                    put("p_product_id", productId.trim())
                    if (title != null) put("p_title", title)
                    if (description != null) put("p_description", description)
                    if (priceKwanza != null) put("p_price_kwanza", priceKwanza)
                    if (priceOnRequest != null) put("p_price_on_request", priceOnRequest)
                    if (isNegotiable != null) put("p_is_negotiable", isNegotiable)
                    if (expiresAt != null) put("p_expires_at", expiresAt)
                }
                val rpcReq = Request.Builder()
                    .url("$baseUrl/rest/v1/rpc/update_my_product_rpc")
                    .withSupabaseHeaders()
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()
                val rpcDone = client.newCall(rpcReq).execute().use { resp ->
                    when {
                        resp.isSuccessful -> {
                            val root = JSONObject(resp.body?.string().orEmpty().ifBlank { "{}" })
                            if (!root.optBoolean("ok", false)) {
                                throw IllegalStateException(root.optString("error", "Sem permissão para atualizar anúncio."))
                            }
                            true
                        }
                        resp.code == 404 -> false
                        else -> throw IllegalStateException("Erro ao atualizar anúncio (${resp.code})")
                    }
                }
                if (rpcDone) return@runCatching
            }
            val fallback = JSONObject().apply {
                if (title != null) put("title", title)
                if (description != null) put("description", description)
                if (priceKwanza != null) put("price_kwanza", priceKwanza)
                if (priceOnRequest != null) put("price_on_request", priceOnRequest)
                if (isNegotiable != null) put("is_negotiable", isNegotiable)
                if (expiresAt != null) put("expires_at", expiresAt)
            }
            patchProductFields(productId, fallback).getOrThrow()
        }
    }

    suspend fun deleteCloudProduct(
        productId: String,
        deviceId: String = "",
        pinHash: String = "",
        deviceSecret: String = "",
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.success(Unit)
        runCatching {
            val effDevice = deviceId.trim().ifBlank { sessionDeviceId }
            val effSecret = deviceSecret.trim().ifBlank { sessionDeviceSecret }
            if (effDevice.isNotBlank() && (pinHash.isNotBlank() || effSecret.isNotBlank())) {
                val payload = JSONObject().apply {
                    put("p_device_id", effDevice)
                    put("p_product_id", productId.trim())
                    if (pinHash.isNotBlank()) put("p_pin_hash", pinHash.trim().lowercase())
                    if (effSecret.isNotBlank()) put("p_device_secret", effSecret)
                }
                val rpcReq = Request.Builder()
                    .url("$baseUrl/rest/v1/rpc/delete_my_product_rpc")
                    .withSupabaseHeaders()
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()
                val rpcDone = client.newCall(rpcReq).execute().use { resp ->
                    when {
                        resp.isSuccessful -> {
                            val root = JSONObject(resp.body?.string().orEmpty().ifBlank { "{}" })
                            if (!root.optBoolean("ok", false)) {
                                throw IllegalStateException(root.optString("error", "Sem permissão para apagar anúncio."))
                            }
                            true
                        }
                        resp.code == 404 -> false
                        else -> throw IllegalStateException("Erro ao apagar anúncio (${resp.code})")
                    }
                }
                if (rpcDone) return@runCatching
            }
            val req = Request.Builder()
                .url("$baseUrl/rest/v1/products?id=eq.$productId")
                .withSupabaseHeaders()
                .delete()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful && resp.code != 403 && resp.code != 404) {
                    throw IllegalStateException("Erro ao apagar anúncio (${resp.code})")
                }
            }
        }
    }

    suspend fun recordProductViewSql(
        productId: String,
        actorId: String,
        region: String = "Não informada",
    ): Result<ViewSqlOutcome> = withContext(Dispatchers.IO) {
        if (!isConfigured || productId.isBlank() || actorId.isBlank()) {
            return@withContext Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
        }
        runCatching {
            val cleanRegion = region.trim().ifBlank { "Não informada" }.take(50)
            val payload = JSONObject().apply {
                put("p_product_id", productId)
                put("p_actor_id", actorId)
                put("p_region", cleanRegion)
            }
            val req = Request.Builder()
                .url("$baseUrl/rest/v1/rpc/record_product_view")
                .withSupabaseHeaders()
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.code == 404) {
                    return@runCatching ViewSqlOutcome(ok = false, error = "RPC_NOT_FOUND")
                }
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Erro SQL ao registar alcance (${resp.code}): $bodyStr")
                }
                val json = JSONObject(bodyStr)
                val regObj = json.optJSONObject("region_stats")
                val regMap = buildMap<String, Int> {
                    if (regObj != null) {
                        val keys = regObj.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            val v = regObj.optInt(k, 0)
                            if (k.isNotBlank() && v > 0) put(k, v)
                        }
                    }
                }
                ViewSqlOutcome(
                    ok = json.optBoolean("ok", false),
                    viewsCount = json.optInt("views_count", 0),
                    regionStats = regMap,
                    error = json.optString("error"),
                )
            }
        }
    }

    suspend fun fetchRegionalReachForProducts(productIds: List<String>): Result<Map<String, Map<String, Int>>> =
        withContext(Dispatchers.IO) {
            val cleanIds = productIds.map { it.trim() }.filter { it.isNotBlank() }.distinct()
            if (!isConfigured || cleanIds.isEmpty()) {
                return@withContext Result.success(emptyMap())
            }
            runCatching {
                val payload = JSONObject().apply {
                    put("p_product_ids", JSONArray(cleanIds))
                }
                val req = Request.Builder()
                    .url("$baseUrl/rest/v1/rpc/get_products_reach_by_region")
                    .withSupabaseHeaders()
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@runCatching emptyMap()
                    val bodyStr = resp.body?.string().orEmpty()
                    if (bodyStr.isBlank()) return@runCatching emptyMap()
                    val root = JSONObject(bodyStr)
                    buildMap<String, Map<String, Int>> {
                        val pKeys = root.keys()
                        while (pKeys.hasNext()) {
                            val pid = pKeys.next()
                            val regObj = root.optJSONObject(pid) ?: continue
                            val regMap = buildMap<String, Int> {
                                val rKeys = regObj.keys()
                                while (rKeys.hasNext()) {
                                    val reg = rKeys.next()
                                    val cnt = regObj.optInt(reg, 0)
                                    if (reg.isNotBlank() && cnt > 0) put(reg, cnt)
                                }
                            }
                            if (regMap.isNotEmpty()) put(pid, regMap)
                        }
                    }
                }
            }
        }

    // --- COMMENTS & REACTIONS (VIA SUPABASE SQL) ---

    suspend fun reactToProductSql(
        productId: String,
        actorId: String,
        reactionType: String,
    ): Result<ReactionSqlOutcome> = withContext(Dispatchers.IO) {
        if (!isConfigured || productId.isBlank() || actorId.isBlank()) {
            return@withContext Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
        }
        runCatching {
            val payload = JSONObject().apply {
                put("p_product_id", productId)
                put("p_actor_id", actorId)
                put("p_reaction_type", reactionType)
            }
            val req = Request.Builder()
                .url("$baseUrl/rest/v1/rpc/react_to_product")
                .withSupabaseHeaders()
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.code == 404) {
                    return@runCatching ReactionSqlOutcome(ok = false, error = "RPC_NOT_FOUND")
                }
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Erro SQL ao reagir (${resp.code}): $bodyStr")
                }
                val json = JSONObject(bodyStr)
                ReactionSqlOutcome(
                    ok = json.optBoolean("ok", false),
                    alreadyReacted = json.optBoolean("already_reacted", false),
                    reactionType = json.optString("reaction_type"),
                    likesCount = json.optInt("likes_count", 0),
                    firesCount = json.optInt("fires_count", 0),
                    error = json.optString("error"),
                )
            }
        }
    }

    suspend fun fetchActorReactionsCloud(actorIds: List<String>): Result<Map<String, String>> =
        withContext(Dispatchers.IO) {
            val cleanIds = actorIds.map { it.trim() }.filter { it.isNotBlank() }.distinct()
            if (!isConfigured || cleanIds.isEmpty()) {
                return@withContext Result.success(emptyMap())
            }
            runCatching {
                val joined = cleanIds.joinToString(",") {
                    java.net.URLEncoder.encode(it, "UTF-8")
                }
                val url = "$baseUrl/rest/v1/product_reactions?select=product_id,reaction_type&actor_id=in.($joined)"
                val req = Request.Builder().url(url).withSupabaseHeaders().get().build()
                val body = client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@runCatching emptyMap()
                    resp.body?.string().orEmpty()
                }
                val arr = JSONArray(body)
                buildMap {
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val pid = o.optString("product_id")
                        val rType = o.optString("reaction_type")
                        if (pid.isNotBlank() && rType.isNotBlank()) {
                            put(pid, rType)
                        }
                    }
                }
            }
        }

    suspend fun addProductCommentSql(comment: ProductCommentEntity): Result<CommentSqlOutcome> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) {
                return@withContext Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
            }
            runCatching {
                val payload = JSONObject().apply {
                    put("p_id", comment.id)
                    put("p_product_id", comment.productId)
                    put("p_author_name", comment.authorName)
                    put("p_author_location", comment.authorLocation)
                    put("p_text", comment.text)
                    if (!comment.parentCommentId.isNullOrBlank()) {
                        put("p_parent_comment_id", comment.parentCommentId)
                    } else {
                        put("p_parent_comment_id", JSONObject.NULL)
                    }
                    put("p_is_seller_reply", comment.isSellerReply)
                    put("p_author_actor_id", comment.authorActorId)
                    put("p_created_at", comment.createdAt)
                }
                val req = Request.Builder()
                    .url("$baseUrl/rest/v1/rpc/add_product_comment")
                    .withSupabaseHeaders()
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (resp.code == 404) {
                        return@runCatching CommentSqlOutcome(ok = false, error = "RPC_NOT_FOUND")
                    }
                    val bodyStr = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("Erro SQL ao comentar (${resp.code}): $bodyStr")
                    }
                    val json = JSONObject(bodyStr)
                    CommentSqlOutcome(
                        ok = json.optBoolean("ok", false),
                        alreadyCommented = json.optBoolean("already_commented", false),
                        commentsCount = json.optInt("comments_count", 0),
                        error = json.optString("error"),
                    )
                }
            }
        }

    suspend fun postComment(comment: ProductCommentEntity): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.success(Unit)
        runCatching {
            val payload = JSONObject().apply {
                put("id", comment.id)
                put("product_id", comment.productId)
                put("author_name", comment.authorName)
                put("author_location", comment.authorLocation)
                put("text", comment.text)
                if (!comment.parentCommentId.isNullOrBlank()) put("parent_comment_id", comment.parentCommentId)
                put("is_seller_reply", comment.isSellerReply)
                put("author_actor_id", comment.authorActorId)
                put("created_at", comment.createdAt)
            }
            // Usa ignore-duplicates (INSERT puro) pois UPDATE anónimo em product_comments foi revogado no Trilho F.
            val req = Request.Builder()
                .url("$baseUrl/rest/v1/product_comments?on_conflict=id")
                .withSupabaseHeaders("resolution=ignore-duplicates")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful && resp.code != 409) {
                    throw IllegalStateException("Erro ao publicar comentário (${resp.code})")
                }
            }
        }
    }

    suspend fun fetchCommentsForProduct(productId: String): Result<List<ProductCommentEntity>> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) return@withContext Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
            runCatching {
                val url = "$baseUrl/rest/v1/product_comments?product_id=eq.$productId&order=created_at.asc"
                val req = Request.Builder().url(url).withSupabaseHeaders().get().build()
                val body = client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) throw IllegalStateException("Erro comentários (${resp.code})")
                    resp.body?.string().orEmpty()
                }
                val arr = JSONArray(body)
                buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        add(
                            ProductCommentEntity(
                                id = o.getString("id"),
                                productId = o.getString("product_id"),
                                authorName = o.optString("author_name"),
                                authorLocation = o.optString("author_location"),
                                text = o.optString("text"),
                                parentCommentId = o.optString("parent_comment_id").takeIf { it.isNotBlank() && it != "null" },
                                isSellerReply = o.optBoolean("is_seller_reply", false),
                                authorActorId = o.optString("author_actor_id"),
                                createdAt = o.optLong("created_at", System.currentTimeMillis()),
                            ),
                        )
                    }
                }
            }
        }

    // --- SELLERS, BI + SELFIE (VIA SUPABASE SQL) ---

    suspend fun upsertSeller(
        profile: SellerProfileEntity,
        pinHash: String = profile.pinHash,
        deviceSecret: String = "",
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.success(Unit)
        runCatching {
            RateLimitHelper.checkRateLimit(
                supabaseUrl = baseUrl,
                anonKey = anonKey,
                client = client,
                actionKey = "register_seller:${profile.deviceId}",
                maxLimit = 8,
                windowSeconds = 60,
            ).getOrThrow()
            if (profile.avatarPath.isNotBlank() && !profile.avatarPath.startsWith("http")) {
                val af = mediaStorage.getMediaFile(profile.avatarPath)
                if (af != null && af.exists()) {
                    runCatching {
                        uploadMediaFile("product-media", "avatars/${profile.avatarPath}", af, "image/jpeg")
                    }
                }
            }
            val payload = JSONObject().apply {
                put("device_id", profile.deviceId)
                put("account_number", profile.accountNumber)
                put("seller_tier", profile.sellerTier)
                put("account_type", profile.accountType)
                put("access_code", profile.accessCode)
                put("pin_hash", profile.pinHash)
                put("marital_status", profile.maritalStatus)
                put("company_nif", profile.companyNif)
                put("name", profile.name)
                put("bio", profile.bio)
                put("contact", profile.contact)
                put("origin_province", profile.originProvince)
                put("origin_municipality", profile.originMunicipality)
                put("target_province", profile.targetProvince)
                put("target_municipality", profile.targetMunicipality)
                put("avatar_path", profile.avatarPath)
                put("bi_number", profile.biNumber)
                put("bi_photo_path", profile.biPhotoPath)
                put("bi_back_photo_path", profile.biBackPhotoPath)
                put("selfie_photo_path", profile.selfiePhotoPath)
                put("updated_at", profile.updatedAt)
            }
            val effSecret = deviceSecret.trim().ifBlank { sessionDeviceSecret }
            val rpcPayload = JSONObject().apply {
                put("p_payload", payload)
                if (pinHash.isNotBlank()) put("p_pin_hash", pinHash.trim().lowercase())
                if (effSecret.isNotBlank()) put("p_device_secret", effSecret)
            }
            val rpcReq = Request.Builder()
                .url("$baseUrl/rest/v1/rpc/upsert_my_seller_profile")
                .withSupabaseHeaders()
                .post(rpcPayload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(rpcReq).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Erro ao sincronizar perfil seguro (${resp.code}): ${bodyStr.take(140)}")
                }
                val root = JSONObject(bodyStr.ifBlank { "{}" })
                if (!root.optBoolean("ok", false)) {
                    throw IllegalStateException(root.optString("error", "Sem permissão para atualizar este perfil."))
                }
            }
        }
    }

    suspend fun submitBiToCloud(
        profile: SellerProfileEntity,
        frontFile: File,
        backFile: File,
        selfieFile: File,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
        runCatching {
            val dev = profile.deviceId
            uploadMediaFile("verification-docs", "$dev/${frontFile.name}", frontFile).getOrThrow()
            uploadMediaFile("verification-docs", "$dev/${backFile.name}", backFile).getOrThrow()
            uploadMediaFile("verification-docs", "$dev/${selfieFile.name}", selfieFile).getOrThrow()
            upsertSeller(profile).getOrThrow()
        }
    }

    private suspend fun createSignedVerificationUploadUrl(
        deviceId: String,
        role: String,
        pinHash: String = "",
        deviceSecret: String = "",
    ): Pair<String, String> = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("action", "CREATE_UPLOAD_URL")
            put("deviceId", deviceId.trim())
            put("role", role.trim().lowercase())
            if (pinHash.isNotBlank()) put("pinHash", pinHash.trim().lowercase())
            if (deviceSecret.isNotBlank()) put("deviceSecret", deviceSecret.trim())
        }
        val req = Request.Builder()
            .url("$baseUrl/functions/v1/verify-document-ai")
            .withSupabaseHeaders()
            .header("x-konexao-device-id", deviceId.trim())
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        client.newCall(req).execute().use { resp ->
            val bodyStr = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                val msg = runCatching { JSONObject(bodyStr).optString("error") }.getOrNull().orEmpty()
                throw IllegalStateException(msg.ifBlank { "Erro ao preparar upload seguro (${resp.code})." })
            }
            val root = JSONObject(bodyStr)
            if (!root.optBoolean("ok", false)) {
                throw IllegalStateException(root.optString("error", "Sem permissão para enviar documento."))
            }
            val path = root.optString("path").trim()
            val signedUrl = root.optString("signedUrl").trim()
            if (path.isBlank() || !signedUrl.startsWith("https://")) {
                throw IllegalStateException("URL de upload seguro inválida.")
            }
            path to signedUrl
        }
    }

    private suspend fun uploadToSignedUrl(
        signedUrl: String,
        file: File,
        mimeType: String = "image/jpeg",
    ) = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url(signedUrl)
            .put(file.asRequestBody(mimeType.toMediaType()))
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("Falha no envio seguro do ficheiro (${resp.code}).")
            }
        }
    }

    suspend fun uploadDocumentBundleToCloud(
        deviceId: String,
        roleFiles: Map<String, File>,
        pinHash: String = "",
        deviceSecret: String = "",
    ): Result<Map<String, String>> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
        runCatching {
            val uploadedByRole = linkedMapOf<String, String>()
            val effSecret = deviceSecret.ifBlank { sessionDeviceSecret }
            for ((role, file) in roleFiles) {
                if (!file.exists()) continue
                val (path, signedUrl) = createSignedVerificationUploadUrl(
                    deviceId = deviceId,
                    role = role,
                    pinHash = pinHash,
                    deviceSecret = effSecret,
                )
                uploadToSignedUrl(signedUrl, file, "image/jpeg")
                uploadedByRole[role] = path
            }
            uploadedByRole
        }
    }

    suspend fun invokeVerifyDocumentAiCloud(
        deviceId: String,
        verificationType: String,
        documentNumber: String,
        companyNif: String,
        expectedName: String,
        expectedBirthDate: String,
        imagesBase64: List<Pair<String, String>>,
        rolePaths: Map<String, String>,
        pinHash: String = "",
        deviceSecret: String = "",
    ): Result<DocumentAiVerificationOutcome> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
        runCatching {
            val imgArr = JSONArray()
            for ((role, b64) in imagesBase64) {
                imgArr.put(
                    JSONObject()
                        .put("role", role)
                        .put("base64", b64)
                        .put("mimeType", "image/jpeg"),
                )
            }
            val rolePathsObj = JSONObject()
            for ((role, path) in rolePaths) {
                rolePathsObj.put(role, path)
            }
            val effSecret = deviceSecret.ifBlank { sessionDeviceSecret }
            val payload = JSONObject().apply {
                put("action", "VERIFY")
                put("deviceId", deviceId)
                if (pinHash.isNotBlank()) put("pinHash", pinHash.trim().lowercase())
                if (effSecret.isNotBlank()) put("deviceSecret", effSecret)
                put("verificationType", verificationType)
                put("documentNumber", documentNumber)
                put("companyNif", companyNif)
                put("expectedName", expectedName)
                put("expectedBirthDate", expectedBirthDate)
                put("storagePaths", JSONArray(rolePaths.values.toList()))
                put("rolePaths", rolePathsObj)
                put("images", imgArr)
            }
            val req = Request.Builder()
                .url("$baseUrl/functions/v1/verify-document-ai")
                .withSupabaseHeaders()
                .header("x-konexao-device-id", deviceId)
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val msg = runCatching { JSONObject(bodyStr).optString("error") }.getOrNull().orEmpty()
                    throw IllegalStateException(msg.ifBlank { "Serviço de verificação indisponível (${resp.code})." })
                }
                val json = JSONObject(bodyStr)
                if (!json.optBoolean("ok", false)) {
                    throw IllegalStateException(json.optString("error", "Falha ao analisar documentos."))
                }
                val confPct = json.optInt("confidence", 0)
                val aiConf = json.optDouble("ai_confidence", confPct / 100.0).coerceIn(0.0, 1.0)
                DocumentAiVerificationOutcome(
                    ok = true,
                    aiAvailable = json.optBoolean("aiAvailable", false),
                    approved = false,
                    status = BiVerificationStatus.PENDING,
                    targetTier = json.optString("targetTier", SellerTier.VERIFIED),
                    confidence = confPct,
                    aiRecommendation = json.optString("ai_recommendation", "MANUAL_REVIEW"),
                    aiConfidence = aiConf,
                    aiReason = json.optString("ai_reason", ""),
                    extractedDocNumber = json.optString("extractedDocNumber", ""),
                    expiresAtMs = json.optLong("expiresAtMs", 0L),
                    summary = json.optString("summary", ""),
                    rejectionReason = json.optString("rejectionReason", ""),
                    deletedCloudFiles = false,
                )
            }
        }
    }

    suspend fun fetchPendingVerificationsCloud(
        adminEmail: String,
        adminPasswordHash: String,
    ): Result<List<PendingVerificationItem>> = withContext(Dispatchers.IO) {
        if (!isConfigured) {
            return@withContext Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
        }
        if (sessionAdminJwt.isBlank() && (adminEmail.isBlank() || adminPasswordHash.isBlank())) {
            return@withContext Result.failure(IllegalStateException("Sessão administrativa necessária."))
        }
        runCatching {
            val payload = JSONObject().apply {
                put("action", "ADMIN_PENDING")
            }
            val req = Request.Builder()
                .url("$baseUrl/functions/v1/verify-document-ai")
                .withAdminHeaders()
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val errMsg = runCatching { JSONObject(bodyStr).optString("error") }.getOrNull().orEmpty()
                    throw IllegalStateException(errMsg.ifBlank { "Erro ao carregar pendentes (${resp.code})." })
                }
                val root = JSONObject(bodyStr)
                if (!root.optBoolean("ok", false)) {
                    throw IllegalStateException(root.optString("error", "Sem permissão administrativa."))
                }
                val arr = root.optJSONArray("items") ?: JSONArray()
                buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val docsArr = o.optJSONArray("signed_documents")
                        val signedDocs = if (docsArr != null) {
                            buildList {
                                for (j in 0 until docsArr.length()) {
                                    val d = docsArr.optJSONObject(j) ?: continue
                                    val sUrl = d.optString("signedUrl").trim()
                                    if (sUrl.isNotBlank()) {
                                        add(
                                            SignedVerificationDocument(
                                                role = d.optString("role"),
                                                path = d.optString("path"),
                                                signedUrl = sUrl,
                                            ),
                                        )
                                    }
                                }
                            }
                        } else {
                            emptyList()
                        }
                        val extractedArr = o.optJSONArray("extracted_documents_json")
                            ?: runCatching {
                                val raw = o.optString("extracted_documents_json").trim()
                                if (raw.startsWith("[")) JSONArray(raw) else null
                            }.getOrNull()
                        val extractedDocs = if (extractedArr != null) {
                            buildList {
                                for (j in 0 until extractedArr.length()) {
                                    val e = extractedArr.optJSONObject(j) ?: continue
                                    add(
                                        ExtractedVerificationDocument(
                                            role = e.optString("role").trim().lowercase(),
                                            docType = e.optString("doc_type").trim(),
                                            documentNumber = e.optString("document_number").trim(),
                                            holderOrCompanyName = e.optString("holder_or_company_name").trim(),
                                            issueDate = e.optString("issue_date").trim(),
                                            expiryDate = e.optString("expiry_date").trim(),
                                            isExpired = e.optBoolean("is_expired", false),
                                            summary = e.optString("summary").trim(),
                                        ),
                                    )
                                }
                            }
                        } else {
                            emptyList()
                        }
                        add(
                            PendingVerificationItem(
                                deviceId = o.optString("device_id"),
                                name = o.optString("name"),
                                contact = o.optString("contact"),
                                biNumber = o.optString("bi_number"),
                                companyNif = o.optString("company_nif"),
                                sellerTier = o.optString("seller_tier", SellerTier.BASIC),
                                targetVerificationTier = o.optString("target_verification_tier", SellerTier.VERIFIED),
                                biStatus = o.optString("bi_status", BiVerificationStatus.PENDING),
                                submittedAt = o.optLong("submitted_at", 0L),
                                biPhotoPath = o.optString("bi_photo_path"),
                                biBackPhotoPath = o.optString("bi_back_photo_path"),
                                selfiePhotoPath = o.optString("selfie_photo_path"),
                                signedBiFront = o.optString("signed_bi_front"),
                                signedBiBack = o.optString("signed_bi_back"),
                                signedSelfie = o.optString("signed_selfie"),
                                signedDocuments = signedDocs,
                                extractedDocuments = extractedDocs,
                                aiRecommendation = o.optString("ai_recommendation", "MANUAL_REVIEW"),
                                aiConfidence = o.optDouble("ai_confidence", 0.0).coerceIn(0.0, 1.0),
                                aiReason = o.optString("ai_reason"),
                                aiVerificationSummary = o.optString("ai_verification_summary"),
                                documentExpiresAt = o.optLong("document_expires_at", 0L),
                            ),
                        )
                    }
                }
            }
        }
    }

    suspend fun deleteMyVerificationDocsCloud(
        deviceId: String,
        pinHash: String,
    ): Result<Int> = withContext(Dispatchers.IO) {
        if (!isConfigured) {
            return@withContext Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
        }
        if (deviceId.isBlank() || pinHash.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Autenticação necessária para apagar documentos."))
        }
        runCatching {
            val payload = JSONObject().apply {
                put("action", "DELETE_MY_DOCS")
                put("deviceId", deviceId.trim())
                put("pinHash", pinHash.trim().lowercase())
            }
            val req = Request.Builder()
                .url("$baseUrl/functions/v1/verify-document-ai")
                .withSupabaseHeaders()
                .header("x-konexao-device-id", deviceId.trim())
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val errMsg = runCatching { JSONObject(bodyStr).optString("error") }.getOrNull().orEmpty()
                    throw IllegalStateException(errMsg.ifBlank { "Erro ao apagar documentos (${resp.code})." })
                }
                val json = JSONObject(bodyStr)
                if (!json.optBoolean("ok", false)) {
                    throw IllegalStateException(json.optString("error", "Não foi possível apagar os documentos."))
                }
                json.optInt("deletedCount", 0)
            }
        }
    }

    suspend fun verifySellerAccessCodeSql(
        contact: String,
        accessCode: String,
    ): Result<SellerRecoverySqlOutcome> = withContext(Dispatchers.IO) {
        if (!isConfigured || contact.isBlank() || accessCode.isBlank()) {
            return@withContext Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
        }
        runCatching {
            val payload = JSONObject().apply {
                put("p_contact", contact.trim())
                put("p_access_code", accessCode.trim().uppercase())
            }
            val req = Request.Builder()
                .url("$baseUrl/rest/v1/rpc/verify_seller_access_code")
                .withSupabaseHeaders()
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.code == 404) {
                    return@runCatching SellerRecoverySqlOutcome(ok = false, error = "RPC_NOT_FOUND")
                }
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Erro ao validar código de acesso (${resp.code}).")
                }
                val json = JSONObject(bodyStr)
                val sellerObj = json.optJSONObject("seller")
                SellerRecoverySqlOutcome(
                    ok = json.optBoolean("ok", false),
                    seller = sellerObj?.let { parseSellerJson(it) },
                    locked = json.optBoolean("locked", false),
                    deviceSecret = json.optString("device_secret"),
                    error = json.optString("error"),
                )
            }
        }
    }

    suspend fun checkRecoveryCodeSql(
        contact: String,
        accessCode: String,
    ): Result<SellerRecoverySqlOutcome> = withContext(Dispatchers.IO) {
        if (!isConfigured || contact.isBlank() || accessCode.isBlank()) {
            return@withContext Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
        }
        runCatching {
            val payload = JSONObject().apply {
                put("p_contact", contact.trim())
                put("p_access_code", accessCode.trim().uppercase())
            }
            val req = Request.Builder()
                .url("$baseUrl/rest/v1/rpc/check_recovery_code_rpc")
                .withSupabaseHeaders()
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.code == 404) {
                    return@runCatching SellerRecoverySqlOutcome(ok = false, error = "RPC_NOT_FOUND")
                }
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Erro ao validar código de acesso (${resp.code}).")
                }
                val json = JSONObject(bodyStr)
                SellerRecoverySqlOutcome(
                    ok = json.optBoolean("ok", false),
                    locked = json.optBoolean("locked", false),
                    error = json.optString("error"),
                )
            }
        }
    }

    suspend fun completeAccountRecoverySql(
        oldContact: String,
        accessCode: String,
        newContact: String,
        newPinHash: String,
    ): Result<SellerRecoverySqlOutcome> = withContext(Dispatchers.IO) {
        if (!isConfigured) {
            return@withContext Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
        }
        runCatching {
            val payload = JSONObject().apply {
                put("p_old_contact", oldContact.trim())
                put("p_access_code", accessCode.trim().uppercase())
                put("p_new_contact", newContact.trim())
                put("p_new_pin_hash", newPinHash.trim().lowercase())
            }
            val req = Request.Builder()
                .url("$baseUrl/rest/v1/rpc/complete_account_recovery")
                .withSupabaseHeaders()
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.code == 404) {
                    return@runCatching SellerRecoverySqlOutcome(ok = false, error = "RPC_NOT_FOUND")
                }
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Erro ao recuperar conta (${resp.code}).")
                }
                val json = JSONObject(bodyStr)
                val sellerObj = json.optJSONObject("seller")
                SellerRecoverySqlOutcome(
                    ok = json.optBoolean("ok", false),
                    seller = sellerObj?.let { parseSellerJson(it) },
                    deviceSecret = json.optString("device_secret"),
                    error = json.optString("error"),
                )
            }
        }
    }

    suspend fun setSellerPinSql(
        deviceId: String,
        oldClientHash: String = "",
        newClientHash: String,
    ): Result<SqlRpcOutcome> = withContext(Dispatchers.IO) {
        if (!isConfigured || deviceId.isBlank()) {
            return@withContext Result.success(SqlRpcOutcome(ok = true))
        }
        runCatching {
            val payload = JSONObject().apply {
                put("p_device_id", deviceId)
                put("p_old_client_hash", oldClientHash)
                put("p_new_client_hash", newClientHash)
            }
            val req = Request.Builder()
                .url("$baseUrl/rest/v1/rpc/set_seller_pin")
                .withSupabaseHeaders()
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.code == 404) {
                    return@runCatching SqlRpcOutcome(ok = false, error = "RPC_NOT_FOUND")
                }
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Erro ao guardar PIN (${resp.code}): $bodyStr")
                }
                val json = JSONObject(bodyStr)
                SqlRpcOutcome(
                    ok = json.optBoolean("ok", false),
                    error = json.optString("error"),
                )
            }
        }
    }

    suspend fun verifySellerRecoverySql(
        contact: String,
        clientPinHash: String = "",
        accountNumber: String = "",
    ): Result<SellerRecoverySqlOutcome> = withContext(Dispatchers.IO) {
        if (!isConfigured || contact.isBlank()) {
            return@withContext Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
        }
        runCatching {
            val payload = JSONObject().apply {
                put("p_contact", contact.trim())
                put("p_client_hash", clientPinHash.trim())
                put("p_account_number", accountNumber.trim().uppercase())
            }
            val req = Request.Builder()
                .url("$baseUrl/rest/v1/rpc/verify_seller_recovery")
                .withSupabaseHeaders()
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.code == 404) {
                    return@runCatching SellerRecoverySqlOutcome(ok = false, error = "RPC_NOT_FOUND")
                }
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Erro ao validar recuperação (${resp.code}): $bodyStr")
                }
                val json = JSONObject(bodyStr)
                val ok = json.optBoolean("ok", false)
                val sellerObj = json.optJSONObject("seller")
                val seller = sellerObj?.let { parseSellerJson(it) }
                SellerRecoverySqlOutcome(
                    ok = ok,
                    seller = seller,
                    requiresPin = json.optBoolean("requires_pin", false),
                    requiresLegacyAccount = json.optBoolean("requires_legacy_account", false),
                    needsPinSetup = json.optBoolean("needs_pin_setup", false),
                    locked = json.optBoolean("locked", false),
                    error = json.optString("error"),
                )
            }
        }
    }

    suspend fun issueDeviceSecretSql(
        deviceId: String,
        pinHash: String = "",
    ): Result<String> = withContext(Dispatchers.IO) {
        if (!isConfigured || deviceId.isBlank()) {
            return@withContext Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
        }
        runCatching {
            val payload = JSONObject().apply {
                put("p_device_id", deviceId.trim())
                put("p_pin_hash", pinHash.trim().lowercase())
            }
            val req = Request.Builder()
                .url("$baseUrl/rest/v1/rpc/issue_device_secret")
                .withSupabaseHeaders()
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.code == 404) throw IllegalStateException("RPC_NOT_FOUND")
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Erro ao emitir credencial (${resp.code})")
                }
                val json = JSONObject(bodyStr)
                if (!json.optBoolean("ok", false)) {
                    throw IllegalStateException(json.optString("error", "Falha ao autenticar dispositivo."))
                }
                val secret = json.optString("device_secret").trim()
                if (secret.isNotBlank()) {
                    setUserDeviceSession(deviceId, secret)
                }
                secret
            }
        }
    }

    suspend fun purchasePlanWithWalletSql(
        deviceId: String,
        planType: String,
        pinHash: String = "",
        deviceSecret: String = "",
    ): Result<SqlRpcOutcome> = withContext(Dispatchers.IO) {
        if (!isConfigured || deviceId.isBlank()) {
            return@withContext Result.success(SqlRpcOutcome(ok = true))
        }
        runCatching {
            val effectiveSecret = deviceSecret.ifBlank { sessionDeviceSecret }
            val payload = JSONObject().apply {
                put("p_device_id", deviceId)
                put("p_plan_type", planType)
                if (pinHash.isNotBlank()) put("p_pin_hash", pinHash.trim().lowercase())
                if (effectiveSecret.isNotBlank()) put("p_device_secret", effectiveSecret)
            }
            val req = Request.Builder()
                .url("$baseUrl/rest/v1/rpc/purchase_plan_with_wallet")
                .withSupabaseHeaders()
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.code == 404) return@runCatching SqlRpcOutcome(ok = false, error = "RPC_NOT_FOUND")
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) throw IllegalStateException("Erro ao ativar plano (${resp.code}): $bodyStr")
                val json = JSONObject(bodyStr)
                SqlRpcOutcome(
                    ok = json.optBoolean("ok", false),
                    error = json.optString("error"),
                    newBalance = json.optLong("new_balance", 0L),
                )
            }
        }
    }

    suspend fun sponsorProductWithWalletSql(
        deviceId: String,
        productId: String,
        durationHours: Int,
        pinHash: String = "",
        deviceSecret: String = "",
    ): Result<SqlRpcOutcome> = withContext(Dispatchers.IO) {
        if (!isConfigured || deviceId.isBlank()) {
            return@withContext Result.success(SqlRpcOutcome(ok = true))
        }
        runCatching {
            val effectiveSecret = deviceSecret.ifBlank { sessionDeviceSecret }
            val payload = JSONObject().apply {
                put("p_device_id", deviceId)
                put("p_product_id", productId)
                put("p_duration_hours", durationHours)
                if (pinHash.isNotBlank()) put("p_pin_hash", pinHash.trim().lowercase())
                if (effectiveSecret.isNotBlank()) put("p_device_secret", effectiveSecret)
            }
            val req = Request.Builder()
                .url("$baseUrl/rest/v1/rpc/sponsor_product_with_wallet")
                .withSupabaseHeaders()
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.code == 404) return@runCatching SqlRpcOutcome(ok = false, error = "RPC_NOT_FOUND")
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) throw IllegalStateException("Erro ao patrocinar (${resp.code}): $bodyStr")
                val json = JSONObject(bodyStr)
                SqlRpcOutcome(
                    ok = json.optBoolean("ok", false),
                    error = json.optString("error"),
                    newBalance = json.optLong("new_balance", 0L),
                )
            }
        }
    }

    suspend fun boostItemWithWalletSql(
        deviceId: String,
        itemType: String,
        targetId: String,
        scope: String,
        days: Int,
        pinHash: String = "",
        deviceSecret: String = "",
    ): Result<SqlRpcOutcome> = withContext(Dispatchers.IO) {
        if (!isConfigured || deviceId.isBlank()) {
            return@withContext Result.success(SqlRpcOutcome(ok = true))
        }
        runCatching {
            val effectiveSecret = deviceSecret.ifBlank { sessionDeviceSecret }
            val payload = JSONObject().apply {
                put("p_device_id", deviceId.trim())
                put("p_item_type", itemType.trim().uppercase())
                put("p_target_id", targetId.trim())
                put("p_scope", scope.trim().uppercase())
                put("p_days", days.coerceIn(1, 30))
                if (pinHash.isNotBlank()) put("p_pin_hash", pinHash.trim().lowercase())
                if (effectiveSecret.isNotBlank()) put("p_device_secret", effectiveSecret)
            }
            val req = Request.Builder()
                .url("$baseUrl/rest/v1/rpc/boost_item_with_wallet_rpc")
                .withSupabaseHeaders()
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.code == 404) return@runCatching SqlRpcOutcome(ok = false, error = "RPC_NOT_FOUND")
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) throw IllegalStateException("Erro ao impulsionar (${resp.code}): $bodyStr")
                val json = JSONObject(bodyStr)
                SqlRpcOutcome(
                    ok = json.optBoolean("ok", false),
                    error = json.optString("error"),
                    newBalance = json.optLong("new_balance", 0L),
                )
            }
        }
    }

    suspend fun claimReferralBonusSql(
        invitedDeviceId: String,
        inviterCode: String,
    ): Result<ReferralClaimOutcome> = withContext(Dispatchers.IO) {
        if (!isConfigured || invitedDeviceId.isBlank() || inviterCode.isBlank()) {
            return@withContext Result.success(ReferralClaimOutcome(ok = false, error = "Convite ignorado."))
        }
        runCatching {
            val payload = JSONObject().apply {
                put("p_invited_device_id", invitedDeviceId)
                put("p_inviter_code", inviterCode.trim().uppercase())
            }
            val req = Request.Builder()
                .url("$baseUrl/rest/v1/rpc/claim_referral_bonus")
                .withSupabaseHeaders()
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.code == 404) {
                    return@runCatching ReferralClaimOutcome(ok = false, error = "RPC_NOT_FOUND")
                }
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Erro ao aplicar convite (${resp.code}): $bodyStr")
                }
                val json = JSONObject(bodyStr)
                ReferralClaimOutcome(
                    ok = json.optBoolean("ok", false),
                    inviterName = json.optString("inviter_name"),
                    inviterAccount = json.optString("inviter_account"),
                    bonusDt = json.optLong("bonus_dt", 0L),
                    error = json.optString("error"),
                )
            }
        }
    }

    suspend fun getReferralStatsSql(
        deviceId: String,
    ): Result<ReferralStatsOutcome> = withContext(Dispatchers.IO) {
        if (!isConfigured || deviceId.isBlank()) {
            return@withContext Result.success(ReferralStatsOutcome(ok = false))
        }
        runCatching {
            val payload = JSONObject().apply {
                put("p_device_id", deviceId)
            }
            val req = Request.Builder()
                .url("$baseUrl/rest/v1/rpc/get_referral_stats")
                .withSupabaseHeaders()
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.code == 404) {
                    return@runCatching ReferralStatsOutcome(ok = false)
                }
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@runCatching ReferralStatsOutcome(ok = false)
                }
                val json = JSONObject(bodyStr)
                ReferralStatsOutcome(
                    ok = json.optBoolean("ok", false),
                    totalInvites = json.optInt("total_invites", 0),
                    totalBonusDt = json.optLong("total_bonus_dt", 0L),
                    referredBy = json.optString("referred_by"),
                )
            }
        }
    }

    suspend fun approveBiAndGrantBonusSql(
        deviceId: String,
        adminEmail: String = "",
        adminPasswordHash: String = "",
    ): Result<SqlRpcOutcome> = withContext(Dispatchers.IO) {
        if (!isConfigured || deviceId.isBlank()) {
            return@withContext Result.success(SqlRpcOutcome(ok = true))
        }
        runCatching {
            val payload = JSONObject().apply {
                put("p_device_id", deviceId)
                put("p_admin_email", adminEmail)
                put("p_admin_password_hash", adminPasswordHash)
            }
            val req = Request.Builder()
                .url("$baseUrl/rest/v1/rpc/approve_bi_and_grant_bonus")
                .withAdminHeaders()
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.code == 404) {
                    return@runCatching SqlRpcOutcome(ok = false, error = "RPC_NOT_FOUND")
                }
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Erro SQL ao aprovar BI (${resp.code}): $bodyStr")
                }
                val json = JSONObject(bodyStr)
                SqlRpcOutcome(
                    ok = json.optBoolean("ok", false),
                    error = json.optString("error"),
                    newBalance = json.optLong("new_balance", 0L),
                    bonusGranted = json.optBoolean("bonus_granted", false),
                    sellerTier = json.optString("seller_tier", ""),
                )
            }
        }
    }

    suspend fun rejectBiSecureSql(
        deviceId: String,
        reason: String,
        adminEmail: String,
        adminPasswordHash: String,
    ): Result<SqlRpcOutcome> = withContext(Dispatchers.IO) {
        if (!isConfigured || deviceId.isBlank()) {
            return@withContext Result.success(SqlRpcOutcome(ok = true))
        }
        runCatching {
            val payload = JSONObject().apply {
                put("p_device_id", deviceId)
                put("p_reason", reason)
                put("p_admin_email", adminEmail)
                put("p_admin_password_hash", adminPasswordHash)
            }
            val req = Request.Builder()
                .url("$baseUrl/rest/v1/rpc/reject_bi_secure")
                .withAdminHeaders()
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.code == 404) return@runCatching SqlRpcOutcome(ok = false, error = "RPC_NOT_FOUND")
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) throw IllegalStateException("Erro SQL ao recusar BI (${resp.code}): $bodyStr")
                val json = JSONObject(bodyStr)
                SqlRpcOutcome(ok = json.optBoolean("ok", false), error = json.optString("error"))
            }
        }
    }

    suspend fun updateBiStatusCloud(deviceId: String, status: String, reason: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) return@withContext Result.success(Unit)
            runCatching {
                val payload = JSONObject().apply {
                    put("bi_status", status)
                    put("bi_rejection_reason", reason)
                    put("updated_at", System.currentTimeMillis())
                }
                val req = Request.Builder()
                    .url("$baseUrl/rest/v1/sellers?device_id=eq.$deviceId")
                    .withSupabaseHeaders()
                    .patch(payload.toString().toRequestBody(jsonMediaType))
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) throw IllegalStateException("Erro ao atualizar BI (${resp.code})")
                }
            }
        }

    // --- RECEIPTS & SQL ANTI-REUSE VALIDATION & NOTIFICATIONS & CONFIG ---

    suspend fun checkReceiptFileHashExistsCloud(fileSha256: String): Result<Boolean> = withContext(Dispatchers.IO) {
        if (!isConfigured || fileSha256.isBlank()) return@withContext Result.success(false)
        runCatching {
            val rpcPayload = JSONObject().apply {
                put("p_file_sha256", fileSha256)
            }
            val rpcReq = Request.Builder()
                .url("$baseUrl/rest/v1/rpc/check_receipt_sha256_exists")
                .withSupabaseHeaders()
                .post(rpcPayload.toString().toRequestBody(jsonMediaType))
                .build()
            val rpcOutcome = client.newCall(rpcReq).execute().use { resp ->
                if (resp.isSuccessful) {
                    val raw = resp.body?.string().orEmpty().trim()
                    if (raw == "true" || raw == "false") return@use raw.toBoolean()
                    runCatching { JSONObject(raw).optBoolean("exists", false) }.getOrDefault(false)
                } else if (resp.code == 404) {
                    null
                } else {
                    throw IllegalStateException("Não foi possível verificar duplicidade no servidor (${resp.code}).")
                }
            }
            if (rpcOutcome != null) return@runCatching rpcOutcome

            val legacyReq = Request.Builder()
                .url("$baseUrl/rest/v1/rpc/check_receipt_file_hash_exists")
                .withSupabaseHeaders()
                .post(rpcPayload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(legacyReq).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Não foi possível validar o comprovativo no servidor (${resp.code}).")
                }
                val raw = resp.body?.string().orEmpty().trim()
                if (raw == "true" || raw == "false") return@use raw.toBoolean()
                runCatching { JSONObject(raw).optBoolean("exists", false) }.getOrDefault(false)
            }
        }
    }

    suspend fun uploadReceiptAndSubmitDossierSql(
        receipt: PaymentReceiptEntity,
        imageFile: File,
        pinHash: String = "",
        deviceSecret: String = "",
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
        runCatching {
            val effSecret = deviceSecret.trim().ifBlank { sessionDeviceSecret }
            val (objectPath, signedUrl) = createSignedVerificationUploadUrl(
                deviceId = receipt.deviceId,
                role = "receipt",
                pinHash = pinHash,
                deviceSecret = effSecret,
            )
            uploadToSignedUrl(signedUrl, imageFile, "image/jpeg")

            val receiptJson = JSONObject().apply {
                put("id", receipt.id)
                put("seller_name", receipt.sellerName)
                put("seller_phone", receipt.sellerPhone)
                put("payer_name", receipt.payerName)
                put("plan_type", receipt.planType)
                put("amount_kz", receipt.amountKz)
                put("transaction_ref", receipt.transactionRef)
                put("receipt_image_path", objectPath)
                put("tx_date_time", receipt.txDateTime)
                put("bank_channel", receipt.bankChannel)
                put("ai_risk_level", receipt.aiRiskLevel)
                put("ai_dossier_summary", receipt.aiDossierSummary)
                put("destination_matches", receipt.destinationMatches)
                put("file_sha256", receipt.fileSha256)
                put("tx_fingerprint", receipt.txFingerprint)
                put("created_at", receipt.createdAt)
            }
            val v2Payload = JSONObject().apply {
                put("p_device_id", receipt.deviceId.trim())
                if (pinHash.isNotBlank()) put("p_pin_hash", pinHash.trim().lowercase())
                if (effSecret.isNotBlank()) put("p_device_secret", effSecret)
                put("p_receipt", receiptJson)
            }
            val v2Req = Request.Builder()
                .url("$baseUrl/rest/v1/rpc/submit_payment_receipt_v2")
                .withSupabaseHeaders()
                .post(v2Payload.toString().toRequestBody(jsonMediaType))
                .build()

            val v2Handled = client.newCall(v2Req).execute().use { resp ->
                when {
                    resp.code == 404 -> false
                    !resp.isSuccessful -> {
                        val bodyStr = resp.body?.string().orEmpty()
                        throw IllegalStateException("Erro SQL ao enviar comprovativo (${resp.code}): $bodyStr")
                    }
                    else -> {
                        val json = JSONObject(resp.body?.string().orEmpty().ifBlank { "{}" })
                        if (!json.optBoolean("ok", false)) {
                            throw IllegalArgumentException(
                                json.optString("error", "Este comprovativo não pôde ser validado."),
                            )
                        }
                        true
                    }
                }
            }
            if (v2Handled) return@runCatching

            val legacyPayload = JSONObject().apply {
                put("p_id", receipt.id)
                put("p_device_id", receipt.deviceId)
                put("p_seller_name", receipt.sellerName)
                put("p_seller_phone", receipt.sellerPhone)
                put("p_payer_name", receipt.payerName)
                put("p_plan_type", receipt.planType)
                put("p_amount_kz", receipt.amountKz)
                put("p_transaction_ref", receipt.transactionRef)
                put("p_receipt_image_path", objectPath)
                put("p_tx_date_time", receipt.txDateTime)
                put("p_bank_channel", receipt.bankChannel)
                put("p_ai_risk_level", receipt.aiRiskLevel)
                put("p_ai_dossier_summary", receipt.aiDossierSummary)
                put("p_destination_matches", receipt.destinationMatches)
                put("p_file_sha256", receipt.fileSha256)
                put("p_tx_fingerprint", receipt.txFingerprint)
                put("p_created_at", receipt.createdAt)
            }
            val legacyReq = Request.Builder()
                .url("$baseUrl/rest/v1/rpc/submit_receipt_dossier")
                .withSupabaseHeaders()
                .post(legacyPayload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(legacyReq).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Erro SQL ao enviar comprovativo (${resp.code}): $bodyStr")
                }
                val json = JSONObject(bodyStr.ifBlank { "{}" })
                if (!json.optBoolean("ok", false)) {
                    throw IllegalArgumentException(
                        json.optString("error", "Este comprovativo não pôde ser validado."),
                    )
                }
            }
        }
    }

    suspend fun approveReceiptAndCreditSql(
        receiptId: String,
        confirmedAmountKz: Long?,
        adminEmail: String = "",
        adminPasswordHash: String = "",
    ): Result<SqlRpcOutcome> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.success(SqlRpcOutcome(ok = true))
        runCatching {
            val payload = JSONObject().apply {
                put("p_receipt_id", receiptId)
                if (confirmedAmountKz != null) {
                    put("p_confirmed_amount_kz", confirmedAmountKz)
                } else {
                    put("p_confirmed_amount_kz", JSONObject.NULL)
                }
                put("p_admin_email", adminEmail)
                put("p_admin_password_hash", adminPasswordHash)
            }
            val req = Request.Builder()
                .url("$baseUrl/rest/v1/rpc/approve_receipt_and_credit")
                .withAdminHeaders()
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.code == 404) {
                    return@runCatching SqlRpcOutcome(ok = false, error = "RPC_NOT_FOUND")
                }
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Erro SQL ao aprovar comprovativo (${resp.code}): $bodyStr")
                }
                val json = JSONObject(bodyStr)
                SqlRpcOutcome(
                    ok = json.optBoolean("ok", false),
                    error = json.optString("error"),
                    newBalance = json.optLong("new_balance", 0L),
                )
            }
        }
    }

    suspend fun rejectReceiptSecureSql(
        receiptId: String,
        reason: String,
        adminEmail: String,
        adminPasswordHash: String,
    ): Result<SqlRpcOutcome> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.success(SqlRpcOutcome(ok = true))
        runCatching {
            val payload = JSONObject().apply {
                put("p_receipt_id", receiptId)
                put("p_reason", reason)
                put("p_admin_email", adminEmail)
                put("p_admin_password_hash", adminPasswordHash)
            }
            val req = Request.Builder()
                .url("$baseUrl/rest/v1/rpc/reject_receipt_secure")
                .withAdminHeaders()
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.code == 404) return@runCatching SqlRpcOutcome(ok = false, error = "RPC_NOT_FOUND")
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) throw IllegalStateException("Erro SQL ao rejeitar comprovativo (${resp.code}): $bodyStr")
                val json = JSONObject(bodyStr)
                SqlRpcOutcome(ok = json.optBoolean("ok", false), error = json.optString("error"))
            }
        }
    }

    suspend fun submitReceiptToCloud(receipt: PaymentReceiptEntity, imageFile: File, alreadyUploaded: Boolean = false): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) return@withContext Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
            runCatching {
                if (!alreadyUploaded) {
                    uploadMediaFile("verification-docs", "receipts/${receipt.id}.jpg", imageFile).getOrThrow()
                }
                val payload = JSONObject().apply {
                    put("id", receipt.id)
                    put("seller_name", receipt.sellerName)
                    put("seller_phone", receipt.sellerPhone)
                    put("payer_name", receipt.payerName)
                    put("device_id", receipt.deviceId)
                    put("plan_type", receipt.planType)
                    put("amount_kz", receipt.amountKz)
                    put("transaction_ref", receipt.transactionRef)
                    put("receipt_image_path", "receipts/${receipt.id}.jpg")
                    put("tx_date_time", receipt.txDateTime)
                    put("bank_channel", receipt.bankChannel)
                    put("ai_risk_level", receipt.aiRiskLevel)
                    put("ai_dossier_summary", receipt.aiDossierSummary)
                    put("destination_matches", receipt.destinationMatches)
                    put("file_sha256", receipt.fileSha256)
                    put("tx_fingerprint", receipt.txFingerprint)
                    put("status", receipt.status)
                    put("rejection_reason", receipt.rejectionReason)
                    put("created_at", receipt.createdAt)
                }
                val req = Request.Builder()
                    .url("$baseUrl/rest/v1/payment_receipts")
                    .withSupabaseHeaders()
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        if (resp.code == 409) {
                            deleteStorageObjects("verification-docs", listOf("receipts/${receipt.id}.jpg"))
                            throw IllegalArgumentException("Este comprovativo já foi utilizado anteriormente noutra conta!")
                        }
                        throw IllegalStateException("Erro ao enviar comprovativo (${resp.code})")
                    }
                }
            }
        }

    suspend fun fetchAllReceiptsCloud(
        adminEmail: String = "",
        adminPasswordHash: String = "",
    ): Result<List<PaymentReceiptEntity>> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
        runCatching {
            if (sessionAdminJwt.isBlank() && (adminEmail.isBlank() || adminPasswordHash.isBlank())) {
                throw IllegalStateException("Sessão de administrador necessária.")
            }
            val payload = JSONObject().apply {
                put("p_admin_email", adminEmail.trim().lowercase())
                put("p_admin_hash", adminPasswordHash.trim())
            }
            val rpcReq = Request.Builder()
                .url("$baseUrl/rest/v1/rpc/get_receipts_admin")
                .withAdminHeaders()
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            val rpcBody = client.newCall(rpcReq).execute().use { resp ->
                if (!resp.isSuccessful) throw IllegalStateException("Erro comprovativos admin (${resp.code})")
                resp.body?.string().orEmpty()
            }
            val root = JSONObject(rpcBody.ifBlank { "{}" })
            if (!root.optBoolean("ok", false)) {
                throw IllegalStateException(root.optString("error", "Sem permissão."))
            }
            val arr = root.optJSONArray("receipts") ?: JSONArray()
            parseReceiptsJsonArray(arr.toString(), downloadImages = true)
        }
    }

    suspend fun fetchReceiptsForDeviceCloud(
        deviceId: String,
        pinHash: String = "",
        deviceSecret: String = "",
    ): Result<List<PaymentReceiptEntity>> =
        withContext(Dispatchers.IO) {
            if (!isConfigured || deviceId.isBlank()) {
                return@withContext Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
            }
            runCatching {
                val effSecret = deviceSecret.trim().ifBlank { sessionDeviceSecret }
                if (pinHash.isBlank() && effSecret.isBlank()) {
                    throw IllegalStateException("Autenticação necessária para consultar comprovativos.")
                }
                val v2Payload = JSONObject().apply {
                    put("p_device_id", deviceId.trim())
                    if (pinHash.isNotBlank()) put("p_pin_hash", pinHash.trim().lowercase())
                    if (effSecret.isNotBlank()) put("p_device_secret", effSecret)
                }
                val v2Req = Request.Builder()
                    .url("$baseUrl/rest/v1/rpc/get_my_receipts_v2")
                    .withSupabaseHeaders()
                    .post(v2Payload.toString().toRequestBody(jsonMediaType))
                    .build()
                val v2Body = client.newCall(v2Req).execute().use { resp ->
                    when {
                        resp.isSuccessful -> resp.body?.string().orEmpty()
                        resp.code == 404 -> null
                        else -> throw IllegalStateException("Erro comprovativos do vendedor (${resp.code})")
                    }
                }
                if (v2Body != null) {
                    val root = JSONObject(v2Body.ifBlank { "{}" })
                    if (!root.optBoolean("ok", false)) {
                        throw IllegalStateException(root.optString("error", "Sessão inválida."))
                    }
                    val arr = root.optJSONArray("receipts") ?: JSONArray()
                    return@runCatching parseReceiptsJsonArray(arr.toString(), downloadImages = false)
                }

                val legacyPayload = JSONObject().apply {
                    put("p_device_id", deviceId.trim())
                    put("p_pin_hash", pinHash.trim().lowercase())
                }
                val rpcReq = Request.Builder()
                    .url("$baseUrl/rest/v1/rpc/get_my_receipts")
                    .withSupabaseHeaders()
                    .post(legacyPayload.toString().toRequestBody(jsonMediaType))
                    .build()
                val rpcBody = client.newCall(rpcReq).execute().use { resp ->
                    if (!resp.isSuccessful) throw IllegalStateException("Erro comprovativos do vendedor (${resp.code})")
                    resp.body?.string().orEmpty()
                }
                val root = JSONObject(rpcBody.ifBlank { "{}" })
                if (!root.optBoolean("ok", false)) {
                    throw IllegalStateException(root.optString("error", "PIN inválido."))
                }
                val arr = root.optJSONArray("receipts") ?: JSONArray()
                parseReceiptsJsonArray(arr.toString(), downloadImages = false)
            }
        }

    private suspend fun parseReceiptsJsonArray(body: String, downloadImages: Boolean): List<PaymentReceiptEntity> {
        val arr = JSONArray(body)
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val id = o.getString("id")
                val localName = "cloud_rec_$id.jpg"
                if (downloadImages) {
                    downloadMediaIfMissing("verification-docs", o.optString("receipt_image_path"), localName)
                }
                add(
                    PaymentReceiptEntity(
                        id = id,
                        sellerName = o.optString("seller_name"),
                        sellerPhone = o.optString("seller_phone"),
                        payerName = o.optString("payer_name"),
                        deviceId = o.optString("device_id"),
                        planType = o.optString("plan_type", SellerPlanType.MONTHLY),
                        amountKz = o.optLong("amount_kz", 0L),
                        transactionRef = o.optString("transaction_ref"),
                        receiptImagePath = localName,
                        txDateTime = o.optString("tx_date_time"),
                        bankChannel = o.optString("bank_channel"),
                        aiRiskLevel = o.optString("ai_risk_level", ReceiptAiRisk.PENDING),
                        aiDossierSummary = o.optString("ai_dossier_summary"),
                        destinationMatches = o.optBoolean("destination_matches", false),
                        fileSha256 = o.optString("file_sha256"),
                        txFingerprint = o.optString("tx_fingerprint"),
                        status = o.optString("status", ReceiptStatus.PENDING),
                        rejectionReason = o.optString("rejection_reason"),
                        createdAt = o.optLong("created_at", System.currentTimeMillis()),
                        reviewedAt = if (o.isNull("reviewed_at")) null else o.optLong("reviewed_at"),
                    ),
                )
            }
        }
    }

    suspend fun updateReceiptStatusCloud(
        receiptId: String,
        status: String,
        reason: String,
        amountKz: Long? = null,
    ): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) return@withContext Result.success(Unit)
            runCatching {
                val payload = JSONObject().apply {
                    put("status", status)
                    put("rejection_reason", reason)
                    put("reviewed_at", System.currentTimeMillis())
                    if (amountKz != null) put("amount_kz", amountKz)
                }
                val req = Request.Builder()
                    .url("$baseUrl/rest/v1/payment_receipts?id=eq.$receiptId")
                    .withSupabaseHeaders()
                    .patch(payload.toString().toRequestBody(jsonMediaType))
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) throw IllegalStateException("Erro atualizar comprovativo (${resp.code})")
                }
            }
        }

    suspend fun pushNotificationCloud(
        deviceId: String,
        notif: AppNotificationEntity,
        senderDeviceId: String = sessionDeviceId,
        pinHash: String = "",
        deviceSecret: String = sessionDeviceSecret,
    ): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!isConfigured || deviceId.isBlank()) return@withContext Result.success(Unit)
            runCatching {
                val effSender = senderDeviceId.trim().ifBlank { sessionDeviceId }
                val effSecret = deviceSecret.trim().ifBlank { sessionDeviceSecret }
                val rpcPayload = JSONObject().apply {
                    put("p_target_device_id", deviceId.trim())
                    put("p_notif_id", notif.id)
                    put("p_title", notif.title)
                    put("p_message", notif.message)
                    put("p_category", notif.category)
                    put("p_target_product_id", notif.targetProductId ?: "")
                    put("p_product_id", notif.resolveProductId() ?: "")
                    put("p_feed_post_id", notif.resolveFeedPostId() ?: "")
                    put("p_open_comments", notif.openComments)
                    put("p_suggested_title", notif.suggestedTitle ?: "")
                    put("p_created_at", notif.createdAt)
                    if (effSender.isNotBlank()) put("p_sender_device_id", effSender)
                    if (pinHash.isNotBlank()) put("p_pin_hash", pinHash.trim().lowercase())
                    if (effSecret.isNotBlank()) put("p_device_secret", effSecret)
                }
                val rpcReq = Request.Builder()
                    .url("$baseUrl/rest/v1/rpc/push_notification_rpc")
                    .withSupabaseHeaders()
                    .post(rpcPayload.toString().toRequestBody(jsonMediaType))
                    .build()
                val rpcDone = client.newCall(rpcReq).execute().use { resp ->
                    when {
                        resp.isSuccessful -> {
                            val root = JSONObject(resp.body?.string().orEmpty().ifBlank { "{}" })
                            if (!root.optBoolean("ok", false)) {
                                throw IllegalStateException(root.optString("error", "Erro ao enviar notificação."))
                            }
                            true
                        }
                        resp.code == 404 -> false
                        else -> throw IllegalStateException("Erro notificação (${resp.code})")
                    }
                }
                if (rpcDone) return@runCatching

                val payload = JSONObject().apply {
                    put("id", notif.id)
                    put("device_id", deviceId)
                    put("title", notif.title)
                    put("message", notif.message)
                    put("category", notif.category)
                    if (notif.targetProductId != null) put("target_product_id", notif.targetProductId)
                    notif.resolveProductId()?.let { put("product_id", it) }
                    notif.resolveFeedPostId()?.let { put("feed_post_id", it) }
                    put("open_comments", notif.openComments)
                    if (!notif.suggestedTitle.isNullOrBlank()) put("suggested_title", notif.suggestedTitle)
                    put("is_read", notif.isRead)
                    put("created_at", notif.createdAt)
                }
                val req = Request.Builder()
                    .url("$baseUrl/rest/v1/app_notifications?on_conflict=id")
                    .withSupabaseHeaders("resolution=merge-duplicates")
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) throw IllegalStateException("Erro notificação (${resp.code})")
                }
            }
        }

    suspend fun activateSellerPlanCloud(
        deviceId: String,
        planType: String,
        startedAt: Long,
        expiresAt: Long,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isConfigured || deviceId.isBlank()) return@withContext Result.success(Unit)
        runCatching {
            val payload = JSONObject().apply {
                put("plan_type", planType)
                put("plan_started_at", startedAt)
                put("plan_expires_at", expiresAt)
                put("updated_at", System.currentTimeMillis())
            }
            val req = Request.Builder()
                .url("$baseUrl/rest/v1/sellers?device_id=eq.$deviceId")
                .withSupabaseHeaders()
                .patch(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IllegalStateException("Erro ao ativar plano na nuvem (${resp.code})")
            }
        }
    }

    suspend fun updateSellerWalletCloud(
        deviceId: String,
        newBalanceKz: Long,
        verificationBonusGranted: Boolean? = null,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isConfigured || deviceId.isBlank()) return@withContext Result.success(Unit)
        runCatching {
            val payload = JSONObject().apply {
                put("wallet_balance_kz", newBalanceKz)
                if (verificationBonusGranted != null) {
                    put("verification_bonus_granted", verificationBonusGranted)
                }
                put("updated_at", System.currentTimeMillis())
            }
            val req = Request.Builder()
                .url("$baseUrl/rest/v1/sellers?device_id=eq.$deviceId")
                .withSupabaseHeaders()
                .patch(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IllegalStateException("Erro ao atualizar carteira (${resp.code})")
            }
        }
    }

    suspend fun transferDtCloud(
        senderDeviceId: String,
        recipientAccount: String,
        amountDt: Long,
        note: String = "",
        pinHash: String = "",
        deviceSecret: String = "",
    ): Result<DtTransferCloudResult> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
        runCatching {
            val effectiveSecret = deviceSecret.ifBlank { sessionDeviceSecret }
            val payload = JSONObject().apply {
                put("p_sender_device_id", senderDeviceId)
                put("p_recipient_account", recipientAccount.trim().uppercase())
                put("p_amount", amountDt)
                put("p_note", note.trim())
                if (pinHash.isNotBlank()) put("p_pin_hash", pinHash.trim().lowercase())
                if (effectiveSecret.isNotBlank()) put("p_device_secret", effectiveSecret)
            }
            val req = Request.Builder()
                .url("$baseUrl/rest/v1/rpc/transfer_dt")
                .withSupabaseHeaders()
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Erro na transferência (${resp.code}): $bodyStr")
                }
                val json = JSONObject(bodyStr)
                DtTransferCloudResult(
                    ok = json.optBoolean("ok", false),
                    senderNewBalance = json.optLong("sender_new_balance", 0L),
                    recipientName = json.optString("recipient_name"),
                    recipientAccount = json.optString("recipient_account"),
                    error = json.optString("error"),
                )
            }
        }
    }

    suspend fun upsertWalletTransactionCloud(
        tx: WalletTransactionEntity,
        pinHash: String = "",
    ): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!isConfigured || tx.deviceId.isBlank()) return@withContext Result.success(Unit)
            runCatching {
                if (pinHash.isNotBlank()) {
                    val rpcPayload = JSONObject().apply {
                        put("p_device_id", tx.deviceId.trim())
                        put("p_pin_hash", pinHash.trim().lowercase())
                        put("p_tx_id", tx.id)
                        put("p_type", tx.type)
                        put("p_amount_kz", tx.amountKz)
                        put("p_description", tx.description)
                        put("p_created_at", tx.createdAt)
                    }
                    val rpcReq = Request.Builder()
                        .url("$baseUrl/rest/v1/rpc/record_my_wallet_transaction")
                        .withSupabaseHeaders()
                        .post(rpcPayload.toString().toRequestBody(jsonMediaType))
                        .build()
                    val rpcBody = client.newCall(rpcReq).execute().use { resp ->
                        when {
                            resp.isSuccessful -> resp.body?.string().orEmpty()
                            resp.code == 404 -> null
                            else -> throw IllegalStateException("Erro movimento carteira (${resp.code})")
                        }
                    }
                    if (rpcBody != null) {
                        val root = JSONObject(rpcBody)
                        if (!root.optBoolean("ok", false)) {
                            throw IllegalStateException(root.optString("error", "Erro ao registar movimento."))
                        }
                        return@runCatching
                    }
                }
                val payload = JSONObject().apply {
                    put("id", tx.id)
                    put("device_id", tx.deviceId)
                    put("type", tx.type)
                    put("amount_kz", tx.amountKz)
                    put("description", tx.description)
                    put("created_at", tx.createdAt)
                }
                val req = Request.Builder()
                    .url("$baseUrl/rest/v1/wallet_transactions")
                    .withSupabaseHeaders("resolution=merge-duplicates")
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) throw IllegalStateException("Erro movimento carteira (${resp.code})")
                }
            }
        }

    private fun parseWalletTransactionsJsonArray(arr: JSONArray, fallbackDeviceId: String): List<WalletTransactionEntity> =
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    WalletTransactionEntity(
                        id = o.getString("id"),
                        deviceId = o.optString("device_id", fallbackDeviceId),
                        type = o.optString("type", WalletTxType.TOPUP),
                        amountKz = o.optLong("amount_kz", 0L),
                        description = o.optString("description"),
                        createdAt = o.optLong("created_at", System.currentTimeMillis()),
                    ),
                )
            }
        }

    suspend fun fetchWalletTransactionsCloud(
        deviceId: String,
        pinHash: String = "",
        deviceSecret: String = "",
    ): Result<List<WalletTransactionEntity>> =
        withContext(Dispatchers.IO) {
            if (!isConfigured || deviceId.isBlank()) {
                return@withContext Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
            }
            runCatching {
                val effSecret = deviceSecret.trim().ifBlank { sessionDeviceSecret }
                if (pinHash.isBlank() && effSecret.isBlank()) {
                    throw IllegalStateException("Autenticação necessária para consultar movimentos.")
                }
                val v2Payload = JSONObject().apply {
                    put("p_device_id", deviceId.trim())
                    if (pinHash.isNotBlank()) put("p_pin_hash", pinHash.trim().lowercase())
                    if (effSecret.isNotBlank()) put("p_device_secret", effSecret)
                }
                val v2Req = Request.Builder()
                    .url("$baseUrl/rest/v1/rpc/get_my_wallet_transactions_v2")
                    .withSupabaseHeaders()
                    .post(v2Payload.toString().toRequestBody(jsonMediaType))
                    .build()
                val v2Body = client.newCall(v2Req).execute().use { resp ->
                    when {
                        resp.isSuccessful -> resp.body?.string().orEmpty()
                        resp.code == 404 -> null
                        else -> throw IllegalStateException("Erro movimentos carteira (${resp.code})")
                    }
                }
                if (v2Body != null) {
                    val root = JSONObject(v2Body.ifBlank { "{}" })
                    if (!root.optBoolean("ok", false)) {
                        throw IllegalStateException(root.optString("error", "Sessão inválida."))
                    }
                    val arr = root.optJSONArray("transactions") ?: JSONArray()
                    return@runCatching parseWalletTransactionsJsonArray(arr, deviceId)
                }

                val legacyPayload = JSONObject().apply {
                    put("p_device_id", deviceId.trim())
                    put("p_pin_hash", pinHash.trim().lowercase())
                }
                val rpcReq = Request.Builder()
                    .url("$baseUrl/rest/v1/rpc/get_my_wallet_transactions")
                    .withSupabaseHeaders()
                    .post(legacyPayload.toString().toRequestBody(jsonMediaType))
                    .build()
                val rpcBody = client.newCall(rpcReq).execute().use { resp ->
                    if (!resp.isSuccessful) throw IllegalStateException("Erro movimentos carteira (${resp.code})")
                    resp.body?.string().orEmpty()
                }
                val root = JSONObject(rpcBody.ifBlank { "{}" })
                if (!root.optBoolean("ok", false)) {
                    throw IllegalStateException(root.optString("error", "PIN inválido."))
                }
                val arr = root.optJSONArray("transactions") ?: JSONArray()
                parseWalletTransactionsJsonArray(arr, deviceId)
            }
        }

    suspend fun fetchSellerProfileCloud(
        deviceId: String,
        pinHash: String = "",
        deviceSecret: String = "",
    ): Result<SellerProfileEntity?> = withContext(Dispatchers.IO) {
        if (!isConfigured || deviceId.isBlank()) return@withContext Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
        runCatching {
            val effSecret = deviceSecret.trim().ifBlank { sessionDeviceSecret }
            if (pinHash.isNotBlank() || effSecret.isNotBlank()) {
                val v2Payload = JSONObject().apply {
                    put("p_device_id", deviceId.trim())
                    if (pinHash.isNotBlank()) put("p_pin_hash", pinHash.trim().lowercase())
                    if (effSecret.isNotBlank()) put("p_device_secret", effSecret)
                }
                val v2Req = Request.Builder()
                    .url("$baseUrl/rest/v1/rpc/get_my_seller_profile_v2")
                    .withSupabaseHeaders()
                    .post(v2Payload.toString().toRequestBody(jsonMediaType))
                    .build()
                val v2Body = client.newCall(v2Req).execute().use { resp ->
                    when {
                        resp.isSuccessful -> resp.body?.string().orEmpty()
                        resp.code == 404 -> null
                        else -> throw IllegalStateException("Erro perfil (${resp.code})")
                    }
                }
                if (v2Body != null) {
                    val root = JSONObject(v2Body.ifBlank { "{}" })
                    if (!root.optBoolean("ok", false)) {
                        throw IllegalStateException(root.optString("error", "Sessão inválida."))
                    }
                    val sellerObj = root.optJSONObject("seller") ?: return@runCatching null
                    return@runCatching parseSellerJson(sellerObj).also { ensureAvatarCached(it.avatarPath) }
                }

                if (pinHash.isNotBlank()) {
                    val legacyPayload = JSONObject().apply {
                        put("p_device_id", deviceId.trim())
                        put("p_pin_hash", pinHash.trim().lowercase())
                    }
                    val rpcReq = Request.Builder()
                        .url("$baseUrl/rest/v1/rpc/get_my_seller_profile")
                        .withSupabaseHeaders()
                        .post(legacyPayload.toString().toRequestBody(jsonMediaType))
                        .build()
                    val rpcBody = client.newCall(rpcReq).execute().use { resp ->
                        when {
                            resp.isSuccessful -> resp.body?.string().orEmpty()
                            resp.code == 404 -> null
                            else -> throw IllegalStateException("Erro perfil (${resp.code})")
                        }
                    }
                    if (rpcBody != null) {
                        val root = JSONObject(rpcBody.ifBlank { "{}" })
                        if (!root.optBoolean("ok", false)) {
                            throw IllegalStateException(root.optString("error", "PIN inválido."))
                        }
                        val sellerObj = root.optJSONObject("seller") ?: return@runCatching null
                        return@runCatching parseSellerJson(sellerObj).also { ensureAvatarCached(it.avatarPath) }
                    }
                }
            }
            val encodedDev = java.net.URLEncoder.encode(deviceId.trim(), "UTF-8")
            val viewReq = Request.Builder()
                .url("$baseUrl/rest/v1/public_sellers_directory?device_id=eq.$encodedDev&limit=1")
                .withSupabaseHeaders()
                .get()
                .build()
            val viewBody = client.newCall(viewReq).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                resp.body?.string().orEmpty()
            }
            val viewArr = JSONArray(viewBody.ifBlank { "[]" })
            if (viewArr.length() == 0) return@runCatching null
            parseSellerJson(viewArr.getJSONObject(0)).also { ensureAvatarCached(it.avatarPath) }
        }
    }

    suspend fun searchPublicSellersCloud(
        query: String,
        limit: Int = 250,
    ): Result<List<SellerProfileEntity>> = withContext(Dispatchers.IO) {
        if (!isConfigured) {
            return@withContext Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
        }
        runCatching {
            val merged = linkedMapOf<String, SellerProfileEntity>()

            fun mergeRow(seller: SellerProfileEntity) {
                if (seller.name.isBlank()) return
                val key = seller.deviceId.trim().ifBlank { seller.name.trim().lowercase() }
                if (key.isNotBlank() && !merged.containsKey(key)) {
                    merged[key] = seller
                }
            }

            fun fetchFromViewOrTable(queryParams: String): List<SellerProfileEntity> {
                fun tryFetch(table: String, selectCols: String): String? = runCatching {
                    val url = "$baseUrl/rest/v1/$table?select=$selectCols&$queryParams"
                    val req = Request.Builder().url(url).withSupabaseHeaders().get().build()
                    client.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) resp.body?.string().orEmpty() else null
                    }
                }.getOrNull()

                val rawJson = tryFetch("public_sellers", PUBLIC_SELLERS_SELECT)
                    ?: tryFetch("public_sellers_directory", PUBLIC_SELLERS_SELECT)
                    ?: tryFetch("public_sellers", PUBLIC_SELLERS_FALLBACK_SELECT)
                    ?: tryFetch("public_sellers_directory", PUBLIC_SELLERS_FALLBACK_SELECT)
                    ?: throw IllegalStateException("Erro ao pesquisar utilizadores na nuvem.")
                if (rawJson.isBlank()) return emptyList()
                val arr = JSONArray(rawJson)
                val out = ArrayList<SellerProfileEntity>(arr.length())
                for (i in 0 until arr.length()) {
                    out.add(parseSellerJson(arr.getJSONObject(i)))
                }
                return out
            }

            val nowMs = System.currentTimeMillis()
            val directory = if (cachedPublicSellersDirectory.isNotEmpty() && (nowMs - cachedPublicSellersAtMs) < 60_000L) {
                cachedPublicSellersDirectory
            } else {
                val fetched = runCatching {
                    fetchFromViewOrTable("order=updated_at.desc&limit=${limit.coerceIn(50, 300)}")
                }.getOrDefault(emptyList())
                if (fetched.isNotEmpty()) {
                    cachedPublicSellersDirectory = fetched
                    cachedPublicSellersAtMs = nowMs
                }
                fetched
            }
            directory.forEach(::mergeRow)

            val cleanToken = query
                .trim()
                .replace("(", " ")
                .replace(")", " ")
                .replace(",", " ")
                .replace("*", " ")
                .trim()
            if (cleanToken.length >= 2) {
                val firstWord = cleanToken.split(Regex("\\s+")).firstOrNull()?.take(40).orEmpty()
                if (firstWord.length >= 2) {
                    val enc = java.net.URLEncoder.encode(firstWord, "UTF-8").replace("+", "%20")
                    val orFilter = "or=(name.ilike.*$enc*,account_number.ilike.*$enc*,bio.ilike.*$enc*,origin_province.ilike.*$enc*,origin_municipality.ilike.*$enc*)"
                    val targeted = runCatching {
                        fetchFromViewOrTable("$orFilter&order=updated_at.desc&limit=120")
                    }.getOrDefault(emptyList())
                    targeted.forEach(::mergeRow)
                }
            }

            merged.values.toList()
        }
    }

    suspend fun fetchSellerByAccountNumber(accountQuery: String): Result<SellerProfileEntity?> =
        withContext(Dispatchers.IO) {
            if (!isConfigured || accountQuery.isBlank()) {
                return@withContext Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
            }
            runCatching {
                val clean = accountQuery.trim().uppercase()
                val rpcPayload = JSONObject().apply { put("p_query", clean) }
                val rpcReq = Request.Builder()
                    .url("$baseUrl/rest/v1/rpc/find_seller_by_account_rpc")
                    .withSupabaseHeaders()
                    .post(rpcPayload.toString().toRequestBody(jsonMediaType))
                    .build()
                val rpcBody = client.newCall(rpcReq).execute().use { resp ->
                    when {
                        resp.isSuccessful -> resp.body?.string().orEmpty()
                        resp.code == 404 -> null
                        else -> null
                    }
                }
                if (rpcBody != null) {
                    val root = JSONObject(rpcBody.ifBlank { "{}" })
                    if (!root.optBoolean("ok", false)) return@runCatching null
                    val sellerObj = root.optJSONObject("seller") ?: return@runCatching null
                    return@runCatching parseSellerJson(sellerObj).also { ensureAvatarCached(it.avatarPath) }
                }

                val encoded = java.net.URLEncoder.encode(clean, "UTF-8")
                val req = Request.Builder()
                    .url("$baseUrl/rest/v1/public_sellers_directory?select=$PUBLIC_SELLERS_SELECT&or=(account_number.ilike.$encoded,device_id.ilike.$encoded)&limit=1")
                    .withSupabaseHeaders()
                    .get()
                    .build()
                val body = client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@runCatching null
                    resp.body?.string().orEmpty()
                }
                val arr = JSONArray(body.ifBlank { "[]" })
                if (arr.length() == 0) return@runCatching null
                parseSellerJson(arr.getJSONObject(0)).also { ensureAvatarCached(it.avatarPath) }
            }
        }

    suspend fun fetchSellerByContact(contact: String): Result<SellerProfileEntity?> = withContext(Dispatchers.IO) {
        if (!isConfigured || contact.isBlank()) return@withContext Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
        runCatching {
            val cleanDigits = contact.filter { it.isDigit() }
            if (cleanDigits.length < 9) return@runCatching null
            val suffix = cleanDigits.takeLast(9)
            val query = "contact=ilike.*$suffix"
            val req = Request.Builder()
                .url("$baseUrl/rest/v1/sellers?$query&limit=5")
                .withSupabaseHeaders()
                .get()
                .build()
            val body = client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) null else resp.body?.string().orEmpty()
            }
            if (!body.isNullOrBlank()) {
                val arr = JSONArray(body)
                var matchedObj: JSONObject? = null
                for (i in 0 until arr.length()) {
                    val candidate = arr.getJSONObject(i)
                    val candidateDigits = candidate.optString("contact").filter { it.isDigit() }
                    if (candidateDigits.takeLast(9) == suffix) {
                        matchedObj = candidate
                        break
                    }
                }
                if (matchedObj != null) {
                    return@runCatching parseSellerJson(matchedObj).also { ensureAvatarCached(it.avatarPath) }
                }
            }
            // Com RLS fechado em public.sellers (Trilho F), resolve via RPC segura resolve_chat_peer
            resolveChatPeerCloud(phone = contact).getOrNull()
        }
    }

    suspend fun resolveChatPeerCloud(
        deviceId: String = "",
        phone: String = "",
        name: String = "",
    ): Result<SellerProfileEntity?> = withContext(Dispatchers.IO) {
        if (!isConfigured || (deviceId.isBlank() && phone.isBlank() && name.isBlank())) {
            return@withContext Result.success(null)
        }
        runCatching {
            val payload = JSONObject().apply {
                put("p_device_id", deviceId.trim())
                put("p_phone", phone.trim())
                put("p_name", name.trim())
            }
            val req = Request.Builder()
                .url("$baseUrl/rest/v1/rpc/resolve_chat_peer")
                .withSupabaseHeaders()
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            val body = client.newCall(req).execute().use { resp ->
                when {
                    resp.isSuccessful -> resp.body?.string().orEmpty()
                    resp.code == 404 -> return@runCatching null
                    else -> return@runCatching null
                }
            }
            val root = JSONObject(body)
            if (!root.optBoolean("ok", false)) return@runCatching null
            val sellerObj = root.optJSONObject("seller") ?: return@runCatching null
            parseSellerJson(sellerObj).also { ensureAvatarCached(it.avatarPath) }
        }
    }

    suspend fun ensureAvatarCached(avatarPath: String) {
        val clean = avatarPath.trim()
        if (clean.isBlank() || clean.startsWith("http://") || clean.startsWith("https://")) return
        downloadMediaIfMissing("product-media", "avatars/$clean", clean)
    }

    private fun parseSellerJson(o: JSONObject): SellerProfileEntity {
        val tier = o.optString("seller_tier", SellerTier.BASIC)
        val rawAcctType = o.optString("account_type", "")
        val resolvedAcctType = when {
            rawAcctType == AccountType.STORE -> AccountType.STORE
            rawAcctType == AccountType.PERSON -> AccountType.PERSON
            tier == SellerTier.COMPANY -> AccountType.STORE
            else -> AccountType.PERSON
        }
        val rawAccessCode = o.optString("access_code", "")
        return SellerProfileEntity(
            id = 1,
            deviceId = o.optString("device_id"),
            accountNumber = o.optString("account_number"),
            accessCode = if (rawAccessCode.isNotBlank()) rawAccessCode else generateSecureAccessCode(),
            sellerTier = tier,
            accountType = resolvedAcctType,
            companyNif = if (o.isNull("company_nif")) "" else o.optString("company_nif").trim().takeUnless { it.equals("null", ignoreCase = true) }.orEmpty(),
            name = o.optString("name"),
            bio = o.optString("bio"),
            contact = o.optString("contact"),
            originProvince = o.optString("origin_province", "Luanda"),
            originMunicipality = o.optString("origin_municipality", "Luanda"),
            targetProvince = o.optString("target_province", "Luanda"),
            targetMunicipality = o.optString("target_municipality", "Luanda"),
            avatarPath = o.optString("avatar_path"),
            planType = o.optString("plan_type", SellerPlanType.TRIAL),
            planStartedAt = o.optLong("plan_started_at", System.currentTimeMillis()),
            planExpiresAt = o.optLong("plan_expires_at", System.currentTimeMillis()),
            walletBalanceKz = o.optLong("wallet_balance_kz", 0L),
            verificationBonusGranted = o.optBoolean("verification_bonus_granted", false),
            lastSensitiveEditAt = o.optLong("last_sensitive_edit_at", 0L),
            biNumber = o.optString("bi_number"),
            biPhotoPath = o.optString("bi_photo_path"),
            biBackPhotoPath = o.optString("bi_back_photo_path"),
            selfiePhotoPath = o.optString("selfie_photo_path"),
            biStatus = o.optString("bi_status", BiVerificationStatus.NONE),
            biRejectionReason = o.optString("bi_rejection_reason"),
            aiVerificationSummary = o.optString("ai_verification_summary"),
            pinHash = o.optString("pin_hash"),
            updatedAt = o.optLong("updated_at", System.currentTimeMillis()),
            referredBy = o.optString("referred_by"),
            connectionsCount = o.optInt("connections_count", 0),
            maritalStatus = o.optString("marital_status"),
            documentExpiresAt = o.optLong("document_expires_at", 0L).takeIf { it > 0L }
                ?: (System.currentTimeMillis() + (5L * 365L * 24L * 60L * 60L * 1000L)),
        )
    }

    suspend fun fetchNotificationsCloud(
        deviceId: String,
        pinHash: String = "",
        deviceSecret: String = "",
    ): Result<List<AppNotificationEntity>> =
        withContext(Dispatchers.IO) {
            if (!isConfigured || deviceId.isBlank()) {
                return@withContext Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
            }
            runCatching {
                val effSecret = deviceSecret.trim().ifBlank { sessionDeviceSecret }
                val payload = JSONObject().apply {
                    put("p_device_id", deviceId.trim())
                    if (pinHash.isNotBlank()) put("p_pin_hash", pinHash.trim().lowercase())
                    if (effSecret.isNotBlank()) put("p_device_secret", effSecret)
                }
                val rpcReq = Request.Builder()
                    .url("$baseUrl/rest/v1/rpc/get_my_notifications_v2")
                    .withSupabaseHeaders()
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()
                val rpcBody = client.newCall(rpcReq).execute().use { resp ->
                    when {
                        resp.isSuccessful -> resp.body?.string().orEmpty()
                        resp.code == 404 -> null
                        else -> throw IllegalStateException("Erro notificações (${resp.code})")
                    }
                }
                val arr = if (rpcBody != null) {
                    val root = JSONObject(rpcBody.ifBlank { "{}" })
                    if (!root.optBoolean("ok", false)) {
                        throw IllegalStateException(root.optString("error", "Sessão inválida."))
                    }
                    root.optJSONArray("notifications") ?: JSONArray()
                } else {
                    val encodedDev = java.net.URLEncoder.encode(deviceId, "UTF-8")
                    val req = Request.Builder()
                        .url("$baseUrl/rest/v1/app_notifications?or=(device_id.eq.$encodedDev,device_id.eq.ALL_SELLERS)&order=created_at.desc&limit=60")
                        .withSupabaseHeaders()
                        .get()
                        .build()
                    val body = client.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) throw IllegalStateException("Erro notificações (${resp.code})")
                        resp.body?.string().orEmpty()
                    }
                    JSONArray(body.ifBlank { "[]" })
                }
                buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val rawTarget = o.optString("target_product_id").takeIf { it.isNotBlank() && it != "null" }
                        val rawProdId = o.optString("product_id").takeIf { it.isNotBlank() && it != "null" }
                        val rawFeedPostId = o.optString("feed_post_id").takeIf { it.isNotBlank() && it != "null" }
                        val resolvedTarget = rawTarget
                            ?: rawFeedPostId?.let { "SOCIAL:COMUNIDADE:$it" }
                            ?: rawProdId
                        add(
                            AppNotificationEntity(
                                id = o.getString("id"),
                                title = o.optString("title"),
                                message = o.optString("message"),
                                category = o.optString("category", "SYSTEM"),
                                targetProductId = resolvedTarget,
                                openComments = o.optBoolean("open_comments", false),
                                suggestedTitle = o.optString("suggested_title").takeIf { it.isNotBlank() && it != "null" },
                                isRead = o.optBoolean("is_read", false),
                                createdAt = o.optLong("created_at", System.currentTimeMillis()),
                                productId = rawProdId,
                                feedPostId = rawFeedPostId,
                            ),
                        )
                    }
                }
            }
        }

    suspend fun markNotificationsReadCloud(
        deviceId: String,
        ids: List<String>? = null,
        pinHash: String = "",
        deviceSecret: String = sessionDeviceSecret,
    ): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!isConfigured || deviceId.isBlank()) return@withContext Result.success(Unit)
            runCatching {
                val effDev = deviceId.trim()
                val effSecret = deviceSecret.trim().ifBlank { sessionDeviceSecret }
                val cleanIds = ids?.map { it.trim() }?.filter { it.isNotBlank() }?.takeIf { it.isNotEmpty() }
                if (pinHash.isNotBlank() || effSecret.isNotBlank()) {
                    val rpcPayload = JSONObject().apply {
                        put("p_device_id", effDev)
                        if (pinHash.isNotBlank()) put("p_pin_hash", pinHash.trim().lowercase())
                        if (effSecret.isNotBlank()) put("p_device_secret", effSecret)
                        if (cleanIds != null) put("p_ids", JSONArray(cleanIds))
                    }
                    val rpcReq = Request.Builder()
                        .url("$baseUrl/rest/v1/rpc/mark_my_notifications_read_rpc")
                        .withSupabaseHeaders()
                        .post(rpcPayload.toString().toRequestBody(jsonMediaType))
                        .build()
                    val rpcDone = client.newCall(rpcReq).execute().use { resp ->
                        when {
                            resp.isSuccessful -> {
                                val root = JSONObject(resp.body?.string().orEmpty().ifBlank { "{}" })
                                if (!root.optBoolean("ok", false)) {
                                    throw IllegalStateException(root.optString("error", "Sessão inválida."))
                                }
                                true
                            }
                            resp.code == 404 -> false
                            else -> throw IllegalStateException("Erro ao marcar notificações como lidas (${resp.code})")
                        }
                    }
                    if (rpcDone) return@runCatching
                }

                val encodedDev = java.net.URLEncoder.encode(effDev, "UTF-8")
                val idFilter = cleanIds?.let { list ->
                    val joined = list.joinToString(",") { java.net.URLEncoder.encode(it, "UTF-8") }
                    "&id=in.($joined)"
                }.orEmpty()
                val payload = JSONObject().apply { put("is_read", true) }
                val req = Request.Builder()
                    .url("$baseUrl/rest/v1/app_notifications?device_id=eq.$encodedDev$idFilter")
                    .withSupabaseHeaders()
                    .patch(payload.toString().toRequestBody(jsonMediaType))
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful && resp.code != 404) {
                        throw IllegalStateException("Erro ao marcar notificações como lidas (${resp.code})")
                    }
                }
            }
        }

    suspend fun deleteNotificationsCloud(
        deviceId: String,
        ids: List<String>? = null,
        pinHash: String = "",
        deviceSecret: String = sessionDeviceSecret,
    ): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!isConfigured || deviceId.isBlank()) return@withContext Result.success(Unit)
            runCatching {
                val effDev = deviceId.trim()
                val effSecret = deviceSecret.trim().ifBlank { sessionDeviceSecret }
                val cleanIds = ids?.map { it.trim() }?.filter { it.isNotBlank() }?.takeIf { it.isNotEmpty() }
                if (pinHash.isNotBlank() || effSecret.isNotBlank()) {
                    val rpcPayload = JSONObject().apply {
                        put("p_device_id", effDev)
                        if (pinHash.isNotBlank()) put("p_pin_hash", pinHash.trim().lowercase())
                        if (effSecret.isNotBlank()) put("p_device_secret", effSecret)
                        if (cleanIds != null) put("p_ids", JSONArray(cleanIds))
                    }
                    val rpcReq = Request.Builder()
                        .url("$baseUrl/rest/v1/rpc/delete_my_notifications_rpc")
                        .withSupabaseHeaders()
                        .post(rpcPayload.toString().toRequestBody(jsonMediaType))
                        .build()
                    val rpcDone = client.newCall(rpcReq).execute().use { resp ->
                        when {
                            resp.isSuccessful -> {
                                val root = JSONObject(resp.body?.string().orEmpty().ifBlank { "{}" })
                                if (!root.optBoolean("ok", false)) {
                                    throw IllegalStateException(root.optString("error", "Sessão inválida."))
                                }
                                true
                            }
                            resp.code == 404 -> false
                            else -> throw IllegalStateException("Erro ao eliminar notificações na nuvem (${resp.code})")
                        }
                    }
                    if (rpcDone) return@runCatching
                }

                val encodedDev = java.net.URLEncoder.encode(effDev, "UTF-8")
                val idFilter = cleanIds?.let { list ->
                    val joined = list.joinToString(",") { java.net.URLEncoder.encode(it, "UTF-8") }
                    "&id=in.($joined)"
                }.orEmpty()
                val req = Request.Builder()
                    .url("$baseUrl/rest/v1/app_notifications?device_id=eq.$encodedDev$idFilter")
                    .withSupabaseHeaders()
                    .delete()
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful && resp.code != 404) {
                        throw IllegalStateException("Erro ao eliminar notificações na nuvem (${resp.code})")
                    }
                }
            }
        }

    suspend fun fetchAppConfig(): Result<AdminConfigEntity?> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
        runCatching {
            val rpcReq = Request.Builder()
                .url("$baseUrl/rest/v1/rpc/get_public_payment_config")
                .withSupabaseHeaders()
                .post("{}".toRequestBody(jsonMediaType))
                .build()
            client.newCall(rpcReq).execute().use { resp ->
                if (resp.isSuccessful) {
                    val o = JSONObject(resp.body?.string().orEmpty())
                    return@runCatching AdminConfigEntity(
                        id = 1,
                        adminEmail = o.optString("admin_email", AdminRoles.PRIMARY_ADMIN_EMAIL),
                        passwordHash = "",
                        hasAdminPassword = o.optBoolean("has_admin_password", false),
                        paymentIban = o.optString("payment_iban", "AO06 0000 0000 0000 0000 0000 0"),
                        paymentExpressPhone = o.optString("payment_express_phone", "923 000 000"),
                        paymentBeneficiary = o.optString("payment_beneficiary", "Konexão Administração"),
                        updatedAt = o.optLong("updated_at", System.currentTimeMillis()),
                    )
                }
            }
            null
        }
    }

    suspend fun setupPrimaryAdminSql(email: String, passwordHash: String): Result<SqlRpcOutcome> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) return@withContext Result.success(SqlRpcOutcome(ok = true))
            runCatching {
                val payload = JSONObject().apply {
                    put("p_email", email)
                    put("p_password_hash", passwordHash)
                }
                val req = Request.Builder()
                    .url("$baseUrl/rest/v1/rpc/setup_primary_admin")
                    .withSupabaseHeaders()
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()
                client.newCall(req).execute().use { resp ->
                    val bodyStr = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) throw IllegalStateException("Erro ao configurar admin (${resp.code}): $bodyStr")
                    val json = JSONObject(bodyStr)
                    SqlRpcOutcome(ok = json.optBoolean("ok", false), error = json.optString("error"))
                }
            }
        }

    suspend fun authenticateAdminMemberSql(email: String, passwordHash: String): Result<AdminAuthSqlOutcome> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) return@withContext Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
            runCatching {
                val payload = JSONObject().apply {
                    put("p_email", email)
                    put("p_password_hash", passwordHash)
                }
                val req = Request.Builder()
                    .url("$baseUrl/rest/v1/rpc/authenticate_admin_member")
                    .withSupabaseHeaders()
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (resp.code == 404) return@runCatching AdminAuthSqlOutcome(ok = false, error = "RPC_NOT_FOUND")
                    val bodyStr = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) throw IllegalStateException("Erro autenticação admin (${resp.code}): $bodyStr")
                    val json = JSONObject(bodyStr)
                    val ok = json.optBoolean("ok", false)
                    val mObj = json.optJSONObject("member")
                    val member = mObj?.let { o ->
                        AdminMemberEntity(
                            email = o.getString("email").trim().lowercase(),
                            displayName = o.optString("display_name"),
                            passwordHash = "",
                            role = o.optString("role", AdminRoles.MODERATOR),
                            canReviewPayments = o.optBoolean("can_review_payments", false),
                            canReviewBi = o.optBoolean("can_review_bi", false),
                            canModerateProducts = o.optBoolean("can_moderate_products", false),
                            canManagePaymentInfo = o.optBoolean("can_manage_payment_info", false),
                            canManageAdmins = o.optBoolean("can_manage_admins", false),
                            isPrimary = o.optBoolean("is_primary", false),
                            isActive = o.optBoolean("is_active", true),
                            createdAt = o.optLong("created_at", System.currentTimeMillis()),
                            updatedAt = o.optLong("updated_at", System.currentTimeMillis()),
                        )
                    }
                    AdminAuthSqlOutcome(ok = ok, member = member, error = json.optString("error"))
                }
            }
        }

    suspend fun signInAdminWithSupabaseAuth(
        email: String,
        password: String,
    ): Result<AdminAuthSqlOutcome> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
        runCatching {
            val authPayload = JSONObject().apply {
                put("email", email.trim().lowercase())
                put("password", password)
            }
            val authReq = Request.Builder()
                .url("$baseUrl/auth/v1/token?grant_type=password")
                .header("apikey", anonKey)
                .header("Content-Type", "application/json")
                .post(authPayload.toString().toRequestBody(jsonMediaType))
                .build()
            val jwt = client.newCall(authReq).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val msg = runCatching {
                        val j = JSONObject(bodyStr)
                        j.optString("error_description").ifBlank { j.optString("msg") }
                    }.getOrNull().orEmpty()
                    return@runCatching AdminAuthSqlOutcome(
                        ok = false,
                        error = AppI18n.translateDynamic(msg.ifBlank { "E-mail ou senha administrativa incorretos." }),
                    )
                }
                JSONObject(bodyStr).optString("access_token").trim()
            }
            if (jwt.isBlank()) {
                return@runCatching AdminAuthSqlOutcome(ok = false, error = AppI18n.get("Token de sessão administrativo ausente."))
            }

            val profileReq = Request.Builder()
                .url("$baseUrl/rest/v1/rpc/get_my_admin_profile")
                .header("apikey", anonKey)
                .header("Authorization", "Bearer $jwt")
                .post("{}".toRequestBody(jsonMediaType))
                .build()
            client.newCall(profileReq).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@runCatching AdminAuthSqlOutcome(
                        ok = false,
                        error = AppI18n.format("Sem permissão de administrador para este e-mail (%d).", resp.code),
                    )
                }
                val json = JSONObject(bodyStr)
                if (!json.optBoolean("ok", false)) {
                    return@runCatching AdminAuthSqlOutcome(
                        ok = false,
                        error = AppI18n.translateDynamic(json.optString("error", "Este e-mail não tem permissão administrativa.")),
                    )
                }
                val o = json.optJSONObject("member")
                    ?: return@runCatching AdminAuthSqlOutcome(ok = false, error = AppI18n.get("Perfil admin inválido."))
                val member = AdminMemberEntity(
                    email = o.getString("email").trim().lowercase(),
                    displayName = o.optString("display_name"),
                    passwordHash = "",
                    role = o.optString("role", AdminRoles.MODERATOR),
                    canReviewPayments = o.optBoolean("can_review_payments", false),
                    canReviewBi = o.optBoolean("can_review_bi", false),
                    canModerateProducts = o.optBoolean("can_moderate_products", false),
                    canManagePaymentInfo = o.optBoolean("can_manage_payment_info", false),
                    canManageAdmins = o.optBoolean("can_manage_admins", false),
                    isPrimary = o.optBoolean("is_primary", false),
                    isActive = o.optBoolean("is_active", true),
                    createdAt = o.optLong("created_at", System.currentTimeMillis()),
                    updatedAt = o.optLong("updated_at", System.currentTimeMillis()),
                )
                sessionAdminEmail = member.email
                sessionAdminJwt = jwt
                AdminAuthSqlOutcome(ok = true, member = member, jwt = jwt)
            }
        }
    }

    suspend fun fetchAdminMembersSafe(
        adminEmail: String,
        adminPasswordHash: String,
    ): Result<List<AdminMemberEntity>> = withContext(Dispatchers.IO) {
        if (!isConfigured || adminEmail.isBlank() || adminPasswordHash.isBlank()) {
            return@withContext Result.failure(IllegalStateException(AppI18n.get("Sessão administrativa necessária.")))
        }
        runCatching {
            val payload = JSONObject().apply {
                put("p_admin_email", adminEmail)
                put("p_admin_password_hash", adminPasswordHash)
            }
            val req = Request.Builder()
                .url("$baseUrl/rest/v1/rpc/list_admin_members_safe")
                .withAdminHeaders()
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            val bodyStr = client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IllegalStateException(AppI18n.format("Erro equipa admin (%d)", resp.code))
                resp.body?.string().orEmpty()
            }
            val root = JSONObject(bodyStr)
            if (!root.optBoolean("ok", false)) {
                throw IllegalStateException(AppI18n.translateDynamic(root.optString("error", AppI18n.get("Sem permissão."))))
            }
            val arr = root.optJSONArray("members") ?: JSONArray()
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        AdminMemberEntity(
                            email = o.getString("email").trim().lowercase(),
                            displayName = o.optString("display_name"),
                            passwordHash = "",
                            role = o.optString("role", AdminRoles.MODERATOR),
                            canReviewPayments = o.optBoolean("can_review_payments", false),
                            canReviewBi = o.optBoolean("can_review_bi", false),
                            canModerateProducts = o.optBoolean("can_moderate_products", false),
                            canManagePaymentInfo = o.optBoolean("can_manage_payment_info", false),
                            canManageAdmins = o.optBoolean("can_manage_admins", false),
                            isPrimary = o.optBoolean("is_primary", false),
                            isActive = o.optBoolean("is_active", true),
                            createdAt = o.optLong("created_at", System.currentTimeMillis()),
                            updatedAt = o.optLong("updated_at", System.currentTimeMillis()),
                        ),
                    )
                }
            }
        }
    }

    suspend fun upsertAdminMemberSecure(
        adminEmail: String,
        adminPasswordHash: String,
        member: AdminMemberEntity,
        targetPasswordHash: String = "",
    ): Result<SqlRpcOutcome> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.success(SqlRpcOutcome(ok = true))
        runCatching {
            val payload = JSONObject().apply {
                put("p_admin_email", adminEmail)
                put("p_admin_password_hash", adminPasswordHash)
                put("p_target_email", member.email)
                put("p_display_name", member.displayName)
                put("p_target_password_hash", targetPasswordHash)
                put("p_role", member.role)
                put("p_can_review_payments", member.canReviewPayments)
                put("p_can_review_bi", member.canReviewBi)
                put("p_can_moderate_products", member.canModerateProducts)
                put("p_can_manage_payment_info", member.canManagePaymentInfo)
                put("p_can_manage_admins", member.canManageAdmins)
                put("p_is_active", member.isActive)
            }
            val req = Request.Builder()
                .url("$baseUrl/rest/v1/rpc/upsert_admin_member_secure")
                .withAdminHeaders()
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) throw IllegalStateException("Erro ao sincronizar membro (${resp.code}): $bodyStr")
                val json = JSONObject(bodyStr)
                SqlRpcOutcome(ok = json.optBoolean("ok", false), error = json.optString("error"))
            }
        }
    }

    suspend fun deleteAdminMemberSecure(
        adminEmail: String,
        adminPasswordHash: String,
        targetEmail: String,
    ): Result<SqlRpcOutcome> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.success(SqlRpcOutcome(ok = true))
        runCatching {
            val payload = JSONObject().apply {
                put("p_admin_email", adminEmail)
                put("p_admin_password_hash", adminPasswordHash)
                put("p_target_email", targetEmail.trim().lowercase())
            }
            val req = Request.Builder()
                .url("$baseUrl/rest/v1/rpc/delete_admin_member_secure")
                .withAdminHeaders()
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) throw IllegalStateException("Erro ao remover membro (${resp.code}): $bodyStr")
                val json = JSONObject(bodyStr)
                SqlRpcOutcome(ok = json.optBoolean("ok", false), error = json.optString("error"))
            }
        }
    }

    suspend fun updatePaymentConfigSecure(
        adminEmail: String,
        adminPasswordHash: String,
        iban: String,
        expressPhone: String,
        beneficiary: String,
    ): Result<SqlRpcOutcome> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.success(SqlRpcOutcome(ok = true))
        runCatching {
            val payload = JSONObject().apply {
                put("p_admin_email", adminEmail)
                put("p_admin_password_hash", adminPasswordHash)
                put("p_iban", iban)
                put("p_express_phone", expressPhone)
                put("p_beneficiary", beneficiary)
            }
            val req = Request.Builder()
                .url("$baseUrl/rest/v1/rpc/update_payment_config_secure")
                .withAdminHeaders()
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) throw IllegalStateException("Erro config pagamento (${resp.code}): $bodyStr")
                val json = JSONObject(bodyStr)
                SqlRpcOutcome(ok = json.optBoolean("ok", false), error = json.optString("error"))
            }
        }
    }

    // --- SEARCH DEMANDS (MISSED SEARCHES -> SELLER OPPORTUNITIES) ---

    suspend fun fetchCloudSearchDemandByKey(termKey: String): SearchDemandEntity? = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext null
        runCatching {
            val encoded = java.net.URLEncoder.encode(termKey, "UTF-8")
            val req = Request.Builder()
                .url("$baseUrl/rest/v1/search_demands?term_key=eq.$encoded&limit=1")
                .withSupabaseHeaders()
                .get()
                .build()
            val body = client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                resp.body?.string().orEmpty()
            }
            val arr = JSONArray(body)
            if (arr.length() == 0) return@runCatching null
            val o = arr.getJSONObject(0)
            SearchDemandEntity(
                termKey = o.getString("term_key"),
                displayTerm = o.optString("display_term", termKey),
                province = o.optString("province", "Todas"),
                municipality = o.optString("municipality", "Todos").ifBlank { "Todos" },
                searchesCount = o.optInt("searches_count", 1),
                lastSearchedAt = o.optLong("last_searched_at", System.currentTimeMillis()),
                lastNotifiedAt = o.optLong("last_notified_at", 0L),
            )
        }.getOrNull()
    }

    suspend fun upsertSearchDemand(demand: SearchDemandEntity): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.success(Unit)
        runCatching {
            fun buildPayload(includeExtended: Boolean) = JSONObject().apply {
                put("term_key", demand.termKey)
                put("display_term", demand.displayTerm)
                put("province", demand.province)
                if (includeExtended) {
                    put("municipality", demand.municipality)
                }
                put("searches_count", demand.searchesCount)
                put("last_searched_at", demand.lastSearchedAt)
                put("last_notified_at", demand.lastNotifiedAt)
            }
            val req = Request.Builder()
                .url("$baseUrl/rest/v1/search_demands?on_conflict=term_key")
                .withSupabaseHeaders("resolution=merge-duplicates")
                .post(buildPayload(true).toString().toRequestBody(jsonMediaType))
                .build()
            val firstCode = client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) return@runCatching
                if (resp.code == 400 || resp.code == 404) resp.code else throw IllegalStateException("Erro ao gravar procura (${resp.code})")
            }
            if (firstCode == 400 || firstCode == 404) {
                val fallbackReq = Request.Builder()
                    .url("$baseUrl/rest/v1/search_demands?on_conflict=term_key")
                    .withSupabaseHeaders("resolution=merge-duplicates")
                    .post(buildPayload(false).toString().toRequestBody(jsonMediaType))
                    .build()
                client.newCall(fallbackReq).execute().use { resp ->
                    if (!resp.isSuccessful) throw IllegalStateException("Erro ao gravar procura (${resp.code})")
                }
            }
        }
    }

    suspend fun fetchTopSearchDemands(): Result<List<SearchDemandEntity>> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
        runCatching {
            val req = Request.Builder()
                .url("$baseUrl/rest/v1/search_demands?order=searches_count.desc,last_searched_at.desc&limit=30")
                .withSupabaseHeaders()
                .get()
                .build()
            val body = client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IllegalStateException("Erro procuras (${resp.code})")
                resp.body?.string().orEmpty()
            }
            val arr = JSONArray(body)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        SearchDemandEntity(
                            termKey = o.getString("term_key"),
                            displayTerm = o.optString("display_term"),
                            province = o.optString("province", "Todas"),
                            municipality = o.optString("municipality", "Todos").ifBlank { "Todos" },
                            searchesCount = o.optInt("searches_count", 1),
                            lastSearchedAt = o.optLong("last_searched_at", System.currentTimeMillis()),
                            lastNotifiedAt = o.optLong("last_notified_at", 0L),
                        ),
                    )
                }
            }
        }
    }

    // --- DIAGNOSTIC PING ---

    suspend fun testConnection(): Result<String> = withContext(Dispatchers.IO) {
        if (!isConfigured) {
            return@withContext Result.failure(
                IllegalStateException(AppI18n.get("SUPABASE_URL e SUPABASE_ANON_KEY ainda não estão configurados nos Secrets do AI Studio.")),
            )
        }
        val host = runCatching { java.net.URI(baseUrl).host.orEmpty() }.getOrDefault("")
        if (host.contains("supabase.com") || baseUrl.contains("/dashboard/")) {
            return@withContext Result.success(
                AppI18n.format(
                    "❌ SUPABASE_URL inválido (%s): colou o link do painel do navegador. Use o Project URL em Project Settings -> Data API (ex: https://xxxx.supabase.co).",
                    host,
                ),
            )
        }
        runCatching {
            val publicTables = listOf(
                "products?select=id&limit=1",
                "product_reactions?select=id&limit=1",
                "search_demands?select=term_key&limit=1",
            )
            val protectedTables = listOf(
                "app_config?select=id&limit=1",
                "sellers?select=device_id&limit=1",
                "payment_receipts?select=id&limit=1",
                "wallet_transactions?select=id&limit=1",
                "admin_members?select=email&limit=1",
            )
            val missing = mutableListOf<String>()
            var protectedOkCount = 0
            var sampleDetail = ""
            publicTables.forEach { query ->
                val req = Request.Builder()
                    .url("$baseUrl/rest/v1/$query")
                    .withSupabaseHeaders()
                    .get()
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        val tableName = query.substringBefore("?")
                        missing.add("$tableName (HTTP ${resp.code})")
                        if (sampleDetail.isBlank()) {
                            val rawErr = resp.body?.string().orEmpty().trim()
                            sampleDetail = runCatching {
                                val obj = JSONObject(rawErr)
                                listOf(obj.optString("code"), obj.optString("message"))
                                    .filter { it.isNotBlank() }
                                    .joinToString(": ")
                            }.getOrElse {
                                rawErr.take(120).replace("\n", " ")
                            }
                        }
                    }
                }
            }
            protectedTables.forEach { query ->
                val req = Request.Builder()
                    .url("$baseUrl/rest/v1/$query")
                    .withSupabaseHeaders()
                    .get()
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful || resp.code == 401 || resp.code == 403) {
                        protectedOkCount++
                    } else {
                        val tableName = query.substringBefore("?")
                        missing.add("$tableName (HTTP ${resp.code})")
                    }
                }
            }
            if (missing.isEmpty()) {
                AppI18n.format(
                    "✅ Tudo OK em %s! Tabelas públicas responderam HTTP 200 e %d tabela(s) privada(s) estão protegidas (HTTP 401/403).",
                    host,
                    protectedOkCount,
                )
            } else {
                val hint = if (sampleDetail.isNotBlank()) {
                    "\n" + AppI18n.format("Detalhe (%s): %s", host, sampleDetail)
                } else {
                    "\n" + AppI18n.format("Host testado: %s", host)
                }
                AppI18n.format(
                    "⚠️ Ligação OK com %s, mas falta criar/expor no SQL Editor deste projeto: %s",
                    host,
                    missing.joinToString(", "),
                ) + hint
            }
        }
    }

    // --- COMUNIDADE & MUNDO FEEDS, CHAT (TEXTO APENAS) E AGENTES IA ---

    private suspend fun parseAndHydrateSocialPost(o: JSONObject): SocialFeedPostEntity {
        val createdAtMs = o.optLong("created_at", System.currentTimeMillis())
        val isSeedPost = o.optBoolean("is_seed", false)
        val rawExpiresAt = o.optLong("expires_at", 0L)
        val effectiveExpiresAt = if (isSeedPost && rawExpiresAt <= 0L) {
            createdAtMs + SeedAgentsService.AGENT_POST_DURATION_MS
        } else {
            rawExpiresAt
        }
        val post = SocialFeedPostEntity(
            id = o.getString("id"),
            feedType = o.optString("feed_type", FeedType.COMUNIDADE),
            emotionalCategory = o.optString("emotional_category"),
            title = o.optString("title"),
            description = o.optString("description"),
            mediaPathsJson = o.optString("media_paths_json", "[]").ifBlank { "[]" },
            authorId = o.optString("author_id"),
            authorName = o.optString("author_name", "Participante"),
            authorAvatar = o.optString("author_avatar"),
            authorLocation = o.optString("author_location", "Luanda, AO"),
            authorBadge = o.optString("author_badge"),
            isSeed = isSeedPost,
            isFeatured = o.optBoolean("is_featured", false),
            sponsoredUntil = o.optLong("sponsored_until", 0L),
            sponsorScope = o.optString("sponsor_scope", SponsorScope.LOCAL).ifBlank { SponsorScope.LOCAL },
            accountType = o.optString("account_type", AccountType.PERSON).ifBlank { AccountType.PERSON },
            likesCount = o.optInt("likes_count", 0),
            dislikesCount = o.optInt("dislikes_count", 0),
            commentsCount = o.optInt("comments_count", 0),
            viewsCount = o.optInt("views_count", 0),
            authorConnectionsCount = o.optInt("author_connections_count", 0),
            createdAt = createdAtMs,
            expiresAt = effectiveExpiresAt,
        )
        post.mediaFilenames().forEach { fname ->
            if (!fname.startsWith("http://") && !fname.startsWith("https://")) {
                downloadMediaIfMissing("product-media", "social/${post.id}/$fname", fname)
            }
        }
        if (post.authorAvatar.isNotBlank() && !post.authorAvatar.startsWith("http")) {
            downloadMediaIfMissing("product-media", "avatars/${post.authorAvatar}", post.authorAvatar)
        }
        return post
    }

    suspend fun fetchSocialFeedPostsCloud(limit: Int = 40, offset: Int = 0): Result<List<SocialFeedPostEntity>> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) return@withContext Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
            runCatching {
                val graceCutoff = System.currentTimeMillis() - (2L * 60L * 60L * 1000L)
                val targetMax = limit.coerceIn(1, 600)
                val pageSize = minOf(200, targetMax)
                val out = mutableListOf<SocialFeedPostEntity>()
                var currentOffset = offset.coerceAtLeast(0)
                while (out.size < targetMax) {
                    val requestLimit = minOf(pageSize, targetMax - out.size)
                    val url = "$baseUrl/rest/v1/feed_posts?or=(expires_at.eq.0,expires_at.gt.$graceCutoff)&order=is_featured.desc,created_at.desc&limit=$requestLimit&offset=$currentOffset"
                    val req = Request.Builder()
                        .url(url)
                        .withSupabaseHeaders()
                        .get()
                        .build()
                    val body = client.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) throw IllegalStateException("Erro feed (${resp.code})")
                        resp.body?.string().orEmpty()
                    }
                    val arr = JSONArray(body.ifBlank { "[]" })
                    for (i in 0 until arr.length()) {
                        out.add(parseAndHydrateSocialPost(arr.getJSONObject(i)))
                    }
                    if (arr.length() < requestLimit) break
                    currentOffset += requestLimit
                }
                out
            }
        }

    suspend fun fetchSocialPostByIdCloud(postId: String): Result<SocialFeedPostEntity?> =
        withContext(Dispatchers.IO) {
            if (!isConfigured || postId.isBlank()) {
                return@withContext Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
            }
            runCatching {
                val encodedId = java.net.URLEncoder.encode(postId.trim(), "UTF-8")
                val req = Request.Builder()
                    .url("$baseUrl/rest/v1/feed_posts?id=eq.$encodedId&limit=1")
                    .withSupabaseHeaders()
                    .get()
                    .build()
                val body = client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) throw IllegalStateException("Erro ao buscar publicação (${resp.code})")
                    resp.body?.string().orEmpty()
                }
                val arr = JSONArray(body)
                if (arr.length() == 0) null else parseAndHydrateSocialPost(arr.getJSONObject(0))
            }
        }

    suspend fun upsertSocialFeedPostCloud(post: SocialFeedPostEntity): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) return@withContext Result.success(Unit)
            runCatching {
                RateLimitHelper.checkRateLimit(
                    supabaseUrl = baseUrl,
                    anonKey = anonKey,
                    client = client,
                    actionKey = "publish_social:${post.authorId.ifBlank { post.authorName }}",
                    maxLimit = 10,
                    windowSeconds = 60,
                ).getOrThrow()
                post.mediaFilenames().forEach { fname ->
                    val lower = fname.lowercase()
                    val isExternalOrNonImage = lower.startsWith("http://") || lower.startsWith("https://") ||
                        lower.endsWith(".mp4") || lower.endsWith(".mov") ||
                        lower.endsWith(".mkv") || lower.endsWith(".webm") ||
                        lower.endsWith(".pdf") || lower.endsWith(".doc") || lower.endsWith(".docx")
                    if (!isExternalOrNonImage) {
                        val f = mediaStorage.getMediaFile(fname)
                        if (f != null && f.exists()) {
                            var uploadRes = uploadMediaFile("product-media", "social/${post.id}/$fname", f, "image/jpeg")
                            if (uploadRes.isFailure) {
                                uploadRes = uploadMediaFile("product-media", "social/${post.id}/$fname", f, "image/jpeg")
                            }
                            uploadRes.getOrThrow()
                        }
                    }
                }
                if (post.authorAvatar.isNotBlank() && !post.authorAvatar.startsWith("http")) {
                    val af = mediaStorage.getMediaFile(post.authorAvatar)
                    if (af != null && af.exists()) {
                        runCatching {
                            uploadMediaFile("product-media", "avatars/${post.authorAvatar}", af, "image/jpeg")
                        }
                    }
                }
                fun buildPayload(includeExtended: Boolean) = JSONObject().apply {
                    put("id", post.id)
                    put("feed_type", post.feedType)
                    put("emotional_category", post.emotionalCategory)
                    put("title", post.title)
                    put("description", post.description)
                    put("author_id", post.authorId)
                    put("author_name", post.authorName)
                    put("author_avatar", post.authorAvatar)
                    put("author_location", post.authorLocation)
                    put("author_badge", post.authorBadge)
                    put("is_seed", post.isSeed)
                    put("likes_count", post.likesCount)
                    put("comments_count", post.commentsCount)
                    if (includeExtended) {
                        put("dislikes_count", post.dislikesCount)
                        put("views_count", post.viewsCount)
                        put("author_connections_count", post.authorConnectionsCount)
                        put("media_paths_json", post.mediaPathsJson)
                        put("is_featured", post.isFeatured)
                        put("sponsored_until", post.sponsoredUntil)
                        put("sponsor_scope", post.sponsorScope)
                        put("account_type", post.accountType)
                        put("expires_at", post.expiresAt)
                    }
                    put("created_at", post.createdAt)
                }
                // Usa ignore-duplicates (INSERT puro) pois UPDATE anónimo em feed_posts foi revogado por segurança no Trilho F.
                val req = Request.Builder()
                    .url("$baseUrl/rest/v1/feed_posts?on_conflict=id")
                    .withSupabaseHeaders("resolution=ignore-duplicates")
                    .post(buildPayload(true).toString().toRequestBody(jsonMediaType))
                    .build()
                val (firstCode, firstBody) = client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful || resp.code == 409) return@runCatching
                    resp.code to resp.body?.string().orEmpty()
                }
                if (firstCode == 400 || firstCode == 404) {
                    val fallbackReq = Request.Builder()
                        .url("$baseUrl/rest/v1/feed_posts?on_conflict=id")
                        .withSupabaseHeaders("resolution=ignore-duplicates")
                        .post(buildPayload(false).toString().toRequestBody(jsonMediaType))
                        .build()
                    client.newCall(fallbackReq).execute().use { resp ->
                        if (!resp.isSuccessful && resp.code != 409) {
                            val errBody = resp.body?.string().orEmpty().take(180).trim()
                            val detail = if (errBody.isNotBlank()) ": $errBody" else ""
                            throw IllegalStateException("Erro post social (HTTP ${resp.code})$detail")
                        }
                    }
                } else {
                    val snippet = firstBody.take(180).trim()
                    val detail = if (snippet.isNotBlank()) ": $snippet" else ""
                    throw IllegalStateException("Erro post social (HTTP $firstCode)$detail")
                }
            }
        }

    suspend fun updateMyFeedPostRpc(
        postId: String,
        deviceId: String = "",
        pinHash: String = "",
        deviceSecret: String = "",
        title: String? = null,
        description: String? = null,
        expiresAt: Long? = null,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isConfigured || postId.isBlank()) return@withContext Result.success(Unit)
        runCatching {
            val effDevice = deviceId.trim().ifBlank { sessionDeviceId }
            val effSecret = deviceSecret.trim().ifBlank { sessionDeviceSecret }
            if (effDevice.isNotBlank() && (pinHash.isNotBlank() || effSecret.isNotBlank())) {
                val payload = JSONObject().apply {
                    put("p_device_id", effDevice)
                    if (pinHash.isNotBlank()) put("p_pin_hash", pinHash.trim().lowercase())
                    if (effSecret.isNotBlank()) put("p_device_secret", effSecret)
                    put("p_post_id", postId.trim())
                    if (title != null) put("p_title", title)
                    if (description != null) put("p_description", description)
                    if (expiresAt != null) put("p_expires_at", expiresAt)
                }
                val rpcReq = Request.Builder()
                    .url("$baseUrl/rest/v1/rpc/update_my_feed_post_rpc")
                    .withSupabaseHeaders()
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()
                val rpcDone = client.newCall(rpcReq).execute().use { resp ->
                    when {
                        resp.isSuccessful -> {
                            val root = JSONObject(resp.body?.string().orEmpty().ifBlank { "{}" })
                            if (!root.optBoolean("ok", false)) {
                                throw IllegalStateException(root.optString("error", "Sem permissão para atualizar publicação."))
                            }
                            true
                        }
                        resp.code == 404 -> false
                        else -> throw IllegalStateException("Erro ao atualizar publicação (${resp.code})")
                    }
                }
                if (rpcDone) return@runCatching
            }
            val fallbackFields = JSONObject().apply {
                if (title != null) put("title", title)
                if (description != null) put("description", description)
                if (expiresAt != null) put("expires_at", expiresAt)
            }
            patchSocialFeedPostFields(postId, fallbackFields).getOrThrow()
        }
    }

    suspend fun reportClientError(
        area: String,
        errorCode: String,
        message: String,
        deviceId: String = "",
        appVersion: String = "",
    ) = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext
        runCatching {
            val payload = JSONObject().apply {
                put("p_device_id", deviceId.trim().ifBlank { sessionDeviceId }.take(80))
                put("p_area", area.trim().take(48))
                put("p_error_code", errorCode.trim().take(40))
                put("p_message", message.replace(Regex("[\r\n\t]+"), " ").take(300))
                put("p_app_version", appVersion.trim().take(32))
            }
            val req = Request.Builder()
                .url("$baseUrl/rest/v1/rpc/log_client_error_rpc")
                .withSupabaseHeaders()
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().close()
        }
    }

    suspend fun patchSocialFeedPostFields(postId: String, fields: JSONObject): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!isConfigured || postId.isBlank()) return@withContext Result.success(Unit)
            runCatching {
                val encodedId = java.net.URLEncoder.encode(postId.trim(), "UTF-8")
                val req = Request.Builder()
                    .url("$baseUrl/rest/v1/feed_posts?id=eq.$encodedId")
                    .withSupabaseHeaders()
                    .patch(fields.toString().toRequestBody(jsonMediaType))
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) throw IllegalStateException("Erro ao atualizar publicação (${resp.code})")
                }
            }
        }

    suspend fun deleteCloudSocialPost(
        postId: String,
        deviceId: String = "",
        pinHash: String = "",
        deviceSecret: String = "",
    ): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!isConfigured || postId.isBlank()) return@withContext Result.success(Unit)
            runCatching {
                val effDevice = deviceId.trim().ifBlank { sessionDeviceId }
                val effSecret = deviceSecret.trim().ifBlank { sessionDeviceSecret }
                if (effDevice.isNotBlank() && (pinHash.isNotBlank() || effSecret.isNotBlank())) {
                    val payload = JSONObject().apply {
                        put("p_device_id", effDevice)
                        put("p_post_id", postId.trim())
                        if (pinHash.isNotBlank()) put("p_pin_hash", pinHash.trim().lowercase())
                        if (effSecret.isNotBlank()) put("p_device_secret", effSecret)
                    }
                    val rpcReq = Request.Builder()
                        .url("$baseUrl/rest/v1/rpc/delete_my_feed_post_rpc")
                        .withSupabaseHeaders()
                        .post(payload.toString().toRequestBody(jsonMediaType))
                        .build()
                    val rpcDone = client.newCall(rpcReq).execute().use { resp ->
                        when {
                            resp.isSuccessful -> {
                                val root = JSONObject(resp.body?.string().orEmpty().ifBlank { "{}" })
                                if (!root.optBoolean("ok", false)) {
                                    throw IllegalStateException(root.optString("error", "Sem permissão para eliminar publicação."))
                                }
                                true
                            }
                            resp.code == 404 -> false
                            else -> throw IllegalStateException("Erro ao eliminar publicação (${resp.code})")
                        }
                    }
                    if (rpcDone) return@runCatching
                }
                val encodedId = java.net.URLEncoder.encode(postId.trim(), "UTF-8")
                val req = Request.Builder()
                    .url("$baseUrl/rest/v1/feed_posts?id=eq.$encodedId")
                    .withSupabaseHeaders()
                    .delete()
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful && resp.code != 403 && resp.code != 404) {
                        throw IllegalStateException("Erro ao eliminar publicação (${resp.code})")
                    }
                }
            }
        }

    suspend fun fetchSocialFeedCommentsCloud(postId: String): Result<List<SocialFeedCommentEntity>> =
        withContext(Dispatchers.IO) {
            if (!isConfigured || postId.isBlank()) {
                return@withContext Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
            }
            runCatching {
                val encodedId = java.net.URLEncoder.encode(postId.trim(), "UTF-8")
                val req = Request.Builder()
                    .url("$baseUrl/rest/v1/feed_comments?post_id=eq.$encodedId&order=created_at.asc&limit=200")
                    .withSupabaseHeaders()
                    .get()
                    .build()
                val body = client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) throw IllegalStateException("Erro comentários sociais (${resp.code})")
                    resp.body?.string().orEmpty()
                }
                val arr = JSONArray(body)
                buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        add(
                            SocialFeedCommentEntity(
                                id = o.getString("id"),
                                postId = o.optString("post_id", postId),
                                authorName = o.optString("author_name", "Participante"),
                                authorLocation = o.optString("author_location"),
                                text = o.optString("text"),
                                parentCommentId = o.optString("parent_comment_id").takeIf { it.isNotBlank() && it != "null" },
                                isSeedReply = o.optBoolean("is_seed_reply", false),
                                createdAt = o.optLong("created_at", System.currentTimeMillis()),
                            ),
                        )
                    }
                }
            }
        }

    suspend fun upsertSocialFeedCommentCloud(comment: SocialFeedCommentEntity): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) return@withContext Result.success(Unit)
            runCatching {
                fun buildPayload(includeParent: Boolean) = JSONObject().apply {
                    put("id", comment.id)
                    put("post_id", comment.postId)
                    put("author_name", comment.authorName)
                    put("author_location", comment.authorLocation)
                    put("text", comment.text)
                    if (includeParent && !comment.parentCommentId.isNullOrBlank()) {
                        put("parent_comment_id", comment.parentCommentId)
                    }
                    put("is_seed_reply", comment.isSeedReply)
                    put("created_at", comment.createdAt)
                }
                val hasParent = !comment.parentCommentId.isNullOrBlank()
                // Usa ignore-duplicates (INSERT puro) pois UPDATE anónimo em feed_comments foi revogado no Trilho F.
                val req = Request.Builder()
                    .url("$baseUrl/rest/v1/feed_comments?on_conflict=id")
                    .withSupabaseHeaders("resolution=ignore-duplicates")
                    .post(buildPayload(hasParent).toString().toRequestBody(jsonMediaType))
                    .build()
                val firstCode = client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful || resp.code == 409) return@runCatching
                    resp.code
                }
                if (hasParent && (firstCode == 400 || firstCode == 404)) {
                    val fallbackReq = Request.Builder()
                        .url("$baseUrl/rest/v1/feed_comments?on_conflict=id")
                        .withSupabaseHeaders("resolution=ignore-duplicates")
                        .post(buildPayload(false).toString().toRequestBody(jsonMediaType))
                        .build()
                    client.newCall(fallbackReq).execute().use { resp ->
                        if (!resp.isSuccessful && resp.code != 409) {
                            throw IllegalStateException("Erro comentário social (${resp.code})")
                        }
                    }
                } else {
                    throw IllegalStateException("Erro comentário social ($firstCode)")
                }
            }
        }

    private fun parseConversationsJsonArray(arr: JSONArray): List<RemoteConversationRecord> =
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val conv = ChatConversationEntity(
                    id = o.getString("id"),
                    contextType = o.optString("context_type", ChatContextType.PERSONAL),
                    contextTitle = o.optString("context_title"),
                    peerId = o.optString("peer_id"),
                    peerName = o.optString("peer_name", "Contacto Konexão"),
                    peerPhone = o.optString("peer_phone"),
                    peerAvatar = o.optString("peer_avatar"),
                    peerAccountType = o.optString("peer_account_type", AccountType.PERSON),
                    peerBadge = o.optString("peer_badge"),
                    initiatorId = o.optString("initiator_id"),
                    initiatorName = o.optString("initiator_name"),
                    initiatorPhone = o.optString("initiator_phone"),
                    initiatorAccountType = o.optString("initiator_account_type", AccountType.PERSON),
                    initiatorBadge = o.optString("initiator_badge"),
                    lastMessageText = o.optString("last_message_text"),
                    lastMessageAt = o.optLong("last_message_at", System.currentTimeMillis()),
                )
                val lastSenderId = o.optString("last_sender_id").takeIf { it != "null" }.orEmpty().trim()
                add(RemoteConversationRecord(conversation = conv, lastSenderId = lastSenderId))
            }
        }

    private fun parseMessagesJsonArray(arr: JSONArray, fallbackConversationId: String): List<ChatMessageEntity> =
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    ChatMessageEntity(
                        id = o.getString("id"),
                        conversationId = o.optString("conversation_id", fallbackConversationId),
                        senderId = o.optString("sender_id"),
                        senderName = o.optString("sender_name", "Contacto"),
                        text = o.optString("text"),
                        replyToText = o.optString("reply_to_text"),
                        replyToSender = o.optString("reply_to_sender"),
                        isEdited = o.optBoolean("is_edited", false),
                        deliveryStatus = o.optString("delivery_status", MessageDeliveryStatus.SENT)
                            .ifBlank { MessageDeliveryStatus.SENT },
                        createdAt = o.optLong("created_at", System.currentTimeMillis()),
                    ),
                )
            }
        }

    suspend fun fetchConversationsCloud(
        limit: Int = 60,
        deviceId: String = "",
        pinHash: String = "",
    ): Result<List<ChatConversationEntity>> =
        fetchConversationsWithMetaCloud(limit, deviceId, pinHash).map { rows -> rows.map { it.conversation } }

    suspend fun fetchConversationsWithMetaCloud(
        limit: Int = 60,
        deviceId: String = "",
        pinHash: String = "",
        deviceSecret: String = "",
    ): Result<List<RemoteConversationRecord>> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) return@withContext Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
            runCatching {
                val effSecret = deviceSecret.trim().ifBlank { sessionDeviceSecret }
                if (deviceId.isNotBlank() && (pinHash.isNotBlank() || effSecret.isNotBlank())) {
                    val rpcBody = callChatRpcWithSecretFallback(
                        rpcName = "get_my_conversations",
                        basePayload = JSONObject().apply {
                            put("p_device_id", deviceId.trim())
                            if (pinHash.isNotBlank()) put("p_pin_hash", pinHash.trim().lowercase())
                        },
                        deviceSecret = effSecret,
                        fallbackLabel = "Erro conversas",
                    )
                    if (rpcBody != null) {
                        val root = JSONObject(rpcBody)
                        if (!root.optBoolean("ok", false)) {
                            throw IllegalStateException(root.optString("error", "Sessão inválida."))
                        }
                        val arr = root.optJSONArray("conversations") ?: JSONArray()
                        return@runCatching parseConversationsJsonArray(arr)
                    }
                }
                val req = Request.Builder()
                    .url("$baseUrl/rest/v1/conversations?order=last_message_at.desc&limit=$limit")
                    .withSupabaseHeaders()
                    .get()
                    .build()
                val body = client.newCall(req).execute().use { resp ->
                    val bodyStr = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        throw IllegalStateException(
                            extractSupabaseErrorDetail(resp.code, bodyStr, "Erro conversas"),
                        )
                    }
                    bodyStr
                }
                parseConversationsJsonArray(JSONArray(body))
            }
        }

    private fun callChatRpcWithSecretFallback(
        rpcName: String,
        basePayload: JSONObject,
        deviceSecret: String,
        fallbackLabel: String,
    ): String? {
        fun exec(payload: JSONObject): String? {
            val req = Request.Builder()
                .url("$baseUrl/rest/v1/rpc/$rpcName")
                .withSupabaseHeaders()
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            return client.newCall(req).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                when {
                    resp.isSuccessful -> bodyStr
                    resp.code == 404 -> null
                    else -> throw IllegalStateException(
                        extractSupabaseErrorDetail(resp.code, bodyStr, fallbackLabel),
                    )
                }
            }
        }
        if (deviceSecret.isNotBlank()) {
            val withSecret = JSONObject(basePayload.toString()).apply {
                put("p_device_secret", deviceSecret)
            }
            val first = exec(withSecret)
            if (first != null) return first
            if (basePayload.optString("p_pin_hash").isBlank()) return null
        }
        return exec(basePayload)
    }

    suspend fun upsertConversationCloud(
        conv: ChatConversationEntity,
        lastSenderId: String = "",
        deviceId: String = "",
        pinHash: String = "",
        deviceSecret: String = "",
    ): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) return@withContext Result.success(Unit)
            runCatching {
                val effSecret = deviceSecret.trim().ifBlank { sessionDeviceSecret }
                if (deviceId.isNotBlank() && (pinHash.isNotBlank() || effSecret.isNotBlank())) {
                    val rpcPayload = JSONObject().apply {
                        put("p_device_id", deviceId.trim())
                        if (pinHash.isNotBlank()) put("p_pin_hash", pinHash.trim().lowercase())
                        put("p_id", conv.id)
                        put("p_context_type", conv.contextType)
                        put("p_context_title", conv.contextTitle)
                        put("p_peer_id", conv.peerId)
                        put("p_peer_name", conv.peerName)
                        put("p_peer_phone", conv.peerPhone)
                        put("p_peer_avatar", conv.peerAvatar)
                        put("p_peer_account_type", conv.peerAccountType)
                        put("p_peer_badge", conv.peerBadge)
                        put("p_initiator_id", conv.initiatorId)
                        put("p_initiator_name", conv.initiatorName)
                        put("p_initiator_phone", conv.initiatorPhone)
                        put("p_initiator_account_type", conv.initiatorAccountType)
                        put("p_initiator_badge", conv.initiatorBadge)
                        put("p_last_message_text", conv.lastMessageText)
                        put("p_last_message_at", conv.lastMessageAt)
                        put("p_last_sender_id", lastSenderId)
                    }
                    val rpcBody = callChatRpcWithSecretFallback(
                        rpcName = "upsert_conversation",
                        basePayload = rpcPayload,
                        deviceSecret = effSecret,
                        fallbackLabel = "Erro conversa",
                    )
                    if (rpcBody != null) {
                        val root = JSONObject(rpcBody)
                        if (!root.optBoolean("ok", false)) {
                            throw IllegalStateException(root.optString("error", "Sem permissão para atualizar conversa."))
                        }
                        return@runCatching
                    }
                }
                fun buildPayload(includeExtended: Boolean): JSONObject = JSONObject().apply {
                    put("id", conv.id)
                    put("context_type", conv.contextType)
                    put("context_title", conv.contextTitle)
                    put("peer_id", conv.peerId)
                    put("peer_name", conv.peerName)
                    put("peer_phone", conv.peerPhone)
                    put("peer_avatar", conv.peerAvatar)
                    put("last_message_text", conv.lastMessageText)
                    put("last_message_at", conv.lastMessageAt)
                    if (includeExtended) {
                        put("peer_account_type", conv.peerAccountType)
                        put("peer_badge", conv.peerBadge)
                        put("initiator_id", conv.initiatorId)
                        put("initiator_name", conv.initiatorName)
                        put("initiator_phone", conv.initiatorPhone)
                        put("initiator_account_type", conv.initiatorAccountType)
                        put("initiator_badge", conv.initiatorBadge)
                        if (lastSenderId.isNotBlank()) {
                            put("last_sender_id", lastSenderId)
                        }
                    }
                }
                val req = Request.Builder()
                    .url("$baseUrl/rest/v1/conversations?on_conflict=id")
                    .withSupabaseHeaders("resolution=merge-duplicates")
                    .post(buildPayload(true).toString().toRequestBody(jsonMediaType))
                    .build()
                val (firstCode, firstErrBody) = client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) return@runCatching
                    resp.code to resp.body?.string().orEmpty()
                }
                if (firstCode == 400 || firstCode == 404) {
                    val fallbackReq = Request.Builder()
                        .url("$baseUrl/rest/v1/conversations?on_conflict=id")
                        .withSupabaseHeaders("resolution=merge-duplicates")
                        .post(buildPayload(false).toString().toRequestBody(jsonMediaType))
                        .build()
                    client.newCall(fallbackReq).execute().use { resp ->
                        val bodyStr = resp.body?.string().orEmpty()
                        if (!resp.isSuccessful) {
                            throw IllegalStateException(
                                extractSupabaseErrorDetail(resp.code, bodyStr, "Erro conversa"),
                            )
                        }
                    }
                } else {
                    throw IllegalStateException(
                        extractSupabaseErrorDetail(firstCode, firstErrBody, "Erro conversa"),
                    )
                }
            }
        }

    suspend fun fetchMessagesForConversationCloud(
        conversationId: String,
        limit: Int = 120,
        deviceId: String = "",
        pinHash: String = "",
        deviceSecret: String = "",
    ): Result<List<ChatMessageEntity>> =
        withContext(Dispatchers.IO) {
            if (!isConfigured || conversationId.isBlank()) {
                return@withContext Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
            }
            runCatching {
                val effSecret = deviceSecret.trim().ifBlank { sessionDeviceSecret }
                if (deviceId.isNotBlank() && (pinHash.isNotBlank() || effSecret.isNotBlank())) {
                    val payload = JSONObject().apply {
                        put("p_device_id", deviceId.trim())
                        if (pinHash.isNotBlank()) put("p_pin_hash", pinHash.trim().lowercase())
                        put("p_conversation_id", conversationId.trim())
                    }
                    val rpcBody = callChatRpcWithSecretFallback(
                        rpcName = "get_messages",
                        basePayload = payload,
                        deviceSecret = effSecret,
                        fallbackLabel = "Erro mensagens",
                    )
                    if (rpcBody != null) {
                        val root = JSONObject(rpcBody)
                        if (!root.optBoolean("ok", false)) {
                            throw IllegalStateException(root.optString("error", "Conversa não encontrada."))
                        }
                        val arr = root.optJSONArray("messages") ?: JSONArray()
                        return@runCatching parseMessagesJsonArray(arr, conversationId)
                    }
                }
                val enc = java.net.URLEncoder.encode(conversationId.trim(), "UTF-8")
                val req = Request.Builder()
                    .url("$baseUrl/rest/v1/messages?conversation_id=eq.$enc&order=created_at.asc&limit=$limit")
                    .withSupabaseHeaders()
                    .get()
                    .build()
                val body = client.newCall(req).execute().use { resp ->
                    val bodyStr = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        throw IllegalStateException(
                            extractSupabaseErrorDetail(resp.code, bodyStr, "Erro mensagens"),
                        )
                    }
                    bodyStr
                }
                parseMessagesJsonArray(JSONArray(body), conversationId)
            }
        }

    suspend fun upsertTextMessageCloud(
        msg: ChatMessageEntity,
        pinHash: String = "",
        deviceSecret: String = "",
    ): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) return@withContext Result.success(Unit)
            runCatching {
                val effSecret = deviceSecret.trim().ifBlank { sessionDeviceSecret }
                if (msg.senderId.isNotBlank() && (pinHash.isNotBlank() || effSecret.isNotBlank())) {
                    val rpcPayload = JSONObject().apply {
                        put("p_device_id", msg.senderId.trim())
                        if (pinHash.isNotBlank()) put("p_pin_hash", pinHash.trim().lowercase())
                        put("p_conversation_id", msg.conversationId.trim())
                        put("p_message_id", msg.id)
                        put("p_sender_name", msg.senderName)
                        put("p_text", msg.text)
                        put("p_reply_to_text", msg.replyToText)
                        put("p_reply_to_sender", msg.replyToSender)
                    }
                    val rpcBody = callChatRpcWithSecretFallback(
                        rpcName = "send_message",
                        basePayload = rpcPayload,
                        deviceSecret = effSecret,
                        fallbackLabel = "Erro mensagem",
                    )
                    if (rpcBody != null) {
                        val root = JSONObject(rpcBody)
                        if (!root.optBoolean("ok", false)) {
                            throw IllegalStateException(root.optString("error", "Erro ao enviar mensagem."))
                        }
                        return@runCatching
                    }
                }
                fun buildPayload(includeDeliveryStatus: Boolean): JSONObject = JSONObject().apply {
                    put("id", msg.id)
                    put("conversation_id", msg.conversationId)
                    put("sender_id", msg.senderId)
                    put("sender_name", msg.senderName)
                    put("text", msg.text)
                    put("reply_to_text", msg.replyToText)
                    put("reply_to_sender", msg.replyToSender)
                    put("is_edited", msg.isEdited)
                    put("created_at", msg.createdAt)
                    if (includeDeliveryStatus) {
                        put("delivery_status", msg.deliveryStatus)
                    }
                }
                val req = Request.Builder()
                    .url("$baseUrl/rest/v1/messages?on_conflict=id")
                    .withSupabaseHeaders("resolution=merge-duplicates")
                    .post(buildPayload(true).toString().toRequestBody(jsonMediaType))
                    .build()
                val (firstCode, firstErrBody) = client.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) return@runCatching
                    resp.code to resp.body?.string().orEmpty()
                }
                if (firstCode == 400 || firstCode == 404) {
                    val fallbackReq = Request.Builder()
                        .url("$baseUrl/rest/v1/messages?on_conflict=id")
                        .withSupabaseHeaders("resolution=merge-duplicates")
                        .post(buildPayload(false).toString().toRequestBody(jsonMediaType))
                        .build()
                    client.newCall(fallbackReq).execute().use { resp ->
                        val bodyStr = resp.body?.string().orEmpty()
                        if (!resp.isSuccessful) {
                            throw IllegalStateException(
                                extractSupabaseErrorDetail(resp.code, bodyStr, "Erro mensagem"),
                            )
                        }
                    }
                } else {
                    throw IllegalStateException(
                        extractSupabaseErrorDetail(firstCode, firstErrBody, "Erro mensagem"),
                    )
                }
            }
        }

    suspend fun updateMessagesDeliveryStatusCloud(
        conversationId: String,
        senderId: String,
        upToCreatedAt: Long,
        newStatus: String,
        deviceId: String = "",
        pinHash: String = "",
        deviceSecret: String = "",
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isConfigured || conversationId.isBlank() || senderId.isBlank()) {
            return@withContext Result.success(Unit)
        }
        runCatching {
            val effSecret = deviceSecret.trim().ifBlank { sessionDeviceSecret }
            if (deviceId.isNotBlank() && (pinHash.isNotBlank() || effSecret.isNotBlank())) {
                val rpcPayload = JSONObject().apply {
                    put("p_device_id", deviceId.trim())
                    if (pinHash.isNotBlank()) put("p_pin_hash", pinHash.trim().lowercase())
                    put("p_conversation_id", conversationId.trim())
                    put("p_sender_id", senderId.trim())
                    put("p_up_to_created_at", upToCreatedAt)
                    put("p_new_status", newStatus)
                }
                val rpcBody = callChatRpcWithSecretFallback(
                    rpcName = "update_messages_delivery_status",
                    basePayload = rpcPayload,
                    deviceSecret = effSecret,
                    fallbackLabel = "Erro estado entrega",
                )
                if (rpcBody != null) {
                    val root = JSONObject(rpcBody)
                    if (!root.optBoolean("ok", false)) {
                        throw IllegalStateException(root.optString("error", "Erro ao atualizar estado."))
                    }
                    return@runCatching
                }
            }
            val encConv = java.net.URLEncoder.encode(conversationId.trim(), "UTF-8")
            val encSender = java.net.URLEncoder.encode(senderId.trim(), "UTF-8")
            val filter = if (newStatus == MessageDeliveryStatus.DELIVERED) {
                "&delivery_status=neq.READ"
            } else {
                ""
            }
            val payload = JSONObject().apply {
                put("delivery_status", newStatus)
            }
            val req = Request.Builder()
                .url("$baseUrl/rest/v1/messages?conversation_id=eq.$encConv&sender_id=eq.$encSender&created_at=lte.$upToCreatedAt$filter")
                .withSupabaseHeaders()
                .patch(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful && resp.code != 400 && resp.code != 404) {
                    throw IllegalStateException("Erro estado entrega (${resp.code})")
                }
            }
        }
    }

    suspend fun deleteMessageCloud(
        messageId: String,
        deviceId: String = "",
        pinHash: String = "",
        deviceSecret: String = "",
    ): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!isConfigured || messageId.isBlank()) return@withContext Result.success(Unit)
            runCatching {
                val effSecret = deviceSecret.trim().ifBlank { sessionDeviceSecret }
                if (deviceId.isNotBlank() && (pinHash.isNotBlank() || effSecret.isNotBlank())) {
                    val rpcPayload = JSONObject().apply {
                        put("p_device_id", deviceId.trim())
                        if (pinHash.isNotBlank()) put("p_pin_hash", pinHash.trim().lowercase())
                        put("p_message_id", messageId.trim())
                    }
                    val rpcBody = callChatRpcWithSecretFallback(
                        rpcName = "delete_message",
                        basePayload = rpcPayload,
                        deviceSecret = effSecret,
                        fallbackLabel = "Erro ao apagar mensagem",
                    )
                    if (rpcBody != null) {
                        val root = JSONObject(rpcBody)
                        if (!root.optBoolean("ok", false)) {
                            throw IllegalStateException(root.optString("error", "Sem permissão para apagar mensagem."))
                        }
                        return@runCatching
                    }
                }
                val enc = java.net.URLEncoder.encode(messageId.trim(), "UTF-8")
                val req = Request.Builder()
                    .url("$baseUrl/rest/v1/messages?id=eq.$enc")
                    .withSupabaseHeaders()
                    .delete()
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful && resp.code != 404) {
                        throw IllegalStateException("Erro ao apagar mensagem (${resp.code})")
                    }
                }
            }
        }

    suspend fun deleteConversationCloud(
        conversationId: String,
        deviceId: String = "",
        pinHash: String = "",
        deviceSecret: String = "",
    ): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!isConfigured || conversationId.isBlank()) return@withContext Result.success(Unit)
            runCatching {
                val effSecret = deviceSecret.trim().ifBlank { sessionDeviceSecret }
                if (deviceId.isNotBlank() && (pinHash.isNotBlank() || effSecret.isNotBlank())) {
                    val rpcPayload = JSONObject().apply {
                        put("p_device_id", deviceId.trim())
                        if (pinHash.isNotBlank()) put("p_pin_hash", pinHash.trim().lowercase())
                        put("p_conversation_id", conversationId.trim())
                    }
                    val rpcBody = callChatRpcWithSecretFallback(
                        rpcName = "delete_conversation",
                        basePayload = rpcPayload,
                        deviceSecret = effSecret,
                        fallbackLabel = "Erro ao apagar conversa",
                    )
                    if (rpcBody != null) {
                        val root = JSONObject(rpcBody)
                        if (!root.optBoolean("ok", false)) {
                            throw IllegalStateException(root.optString("error", "Sem permissão para apagar conversa."))
                        }
                        return@runCatching
                    }
                }
                val enc = java.net.URLEncoder.encode(conversationId.trim(), "UTF-8")
                val delMsgsReq = Request.Builder()
                    .url("$baseUrl/rest/v1/messages?conversation_id=eq.$enc")
                    .withSupabaseHeaders()
                    .delete()
                    .build()
                client.newCall(delMsgsReq).execute().use { resp ->
                    if (!resp.isSuccessful && resp.code != 404) {
                        throw IllegalStateException("Erro ao apagar mensagens (${resp.code})")
                    }
                }
                val delConvReq = Request.Builder()
                    .url("$baseUrl/rest/v1/conversations?id=eq.$enc")
                    .withSupabaseHeaders()
                    .delete()
                    .build()
                client.newCall(delConvReq).execute().use { resp ->
                    if (!resp.isSuccessful && resp.code != 404) {
                        throw IllegalStateException("Erro ao apagar conversa (${resp.code})")
                    }
                }
            }
        }

    suspend fun upsertSeedAgentConfigCloud(agent: SeedAgentConfigEntity): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) return@withContext Result.success(Unit)
            runCatching {
                val payload = JSONObject().apply {
                    put("id", agent.id)
                    put("full_name", agent.fullName)
                    put("feed_scope", agent.feedScope)
                    put("default_category", agent.defaultCategory)
                    put("biography", agent.biography)
                    put("badge", agent.badge)
                    put("is_active", agent.isActive)
                    put("auto_post_enabled", agent.autoPostEnabled)
                    put("auto_reply_enabled", agent.autoReplyEnabled)
                    put("confidence_threshold", agent.confidenceThreshold.toDouble())
                    put("posts_count", agent.postsCount)
                    put("replies_count", agent.repliesCount)
                    put("updated_at", agent.updatedAt)
                }
                val req = Request.Builder()
                    .url("$baseUrl/rest/v1/seed_agents?on_conflict=id")
                    .withSupabaseHeaders("resolution=merge-duplicates")
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) throw IllegalStateException("Erro agente (${resp.code})")
                }
            }
        }

    suspend fun requestOrAcceptConnectionRpc(
        myDeviceId: String,
        peerDeviceId: String,
        myName: String,
        myPhone: String,
        myLocation: String,
        myBadge: String,
        createdAt: Long,
        pinHash: String = "",
        deviceSecret: String = "",
    ): Result<ConnectionRpcOutcome?> = withContext(Dispatchers.IO) {
        if (!isConfigured || myDeviceId.isBlank() || peerDeviceId.isBlank()) {
            return@withContext Result.success(null)
        }
        runCatching {
            val effSecret = deviceSecret.ifBlank { sessionDeviceSecret }
            val payload = JSONObject().apply {
                put("p_my_id", myDeviceId.trim())
                put("p_peer_id", peerDeviceId.trim())
                put("p_my_name", myName.trim())
                put("p_my_phone", myPhone.trim())
                put("p_my_location", myLocation.ifBlank { "Angola" })
                put("p_my_badge", myBadge.trim())
                put("p_created_at", createdAt)
                if (pinHash.isNotBlank()) put("p_pin_hash", pinHash.trim().lowercase())
                if (effSecret.isNotBlank()) put("p_device_secret", effSecret)
            }
            val req = Request.Builder()
                .url("$baseUrl/rest/v1/rpc/request_or_accept_connection_rpc")
                .withSupabaseHeaders()
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            val body = client.newCall(req).execute().use { resp ->
                when {
                    resp.isSuccessful -> resp.body?.string().orEmpty()
                    resp.code == 404 -> return@runCatching null
                    else -> {
                        val errStr = resp.body?.string().orEmpty()
                        throw IllegalStateException(
                            extractSupabaseErrorDetail(resp.code, errStr, "Erro conexão"),
                        )
                    }
                }
            }
            val root = JSONObject(body)
            ConnectionRpcOutcome(
                ok = root.optBoolean("ok", false),
                action = root.optString("action"),
                id = root.optString("id"),
                status = root.optString("status"),
                error = root.optString("error"),
            )
        }
    }

    suspend fun upsertConnectionCloud(
        conn: UserConnectionEntity,
        deviceId: String = "",
        pinHash: String = "",
        deviceSecret: String = "",
    ): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) return@withContext Result.success(Unit)
            runCatching {
                val effDevice = deviceId.trim().ifBlank { sessionDeviceId }
                val effSecret = deviceSecret.trim().ifBlank { sessionDeviceSecret }
                if (effDevice.isNotBlank() && (pinHash.isNotBlank() || effSecret.isNotBlank())) {
                    val payload = JSONObject().apply {
                        put("p_device_id", effDevice)
                        if (pinHash.isNotBlank()) put("p_pin_hash", pinHash.trim().lowercase())
                        if (effSecret.isNotBlank()) put("p_device_secret", effSecret)
                        put("p_connection_id", conn.id)
                        put("p_status", conn.status)
                        put("p_peer_name", conn.peerName)
                        put("p_peer_phone", conn.peerPhone)
                        put("p_peer_location", conn.peerLocation)
                        put("p_peer_badge", conn.peerBadge)
                    }
                    val req = Request.Builder()
                        .url("$baseUrl/rest/v1/rpc/update_my_connection_rpc")
                        .withSupabaseHeaders()
                        .post(payload.toString().toRequestBody(jsonMediaType))
                        .build()
                    client.newCall(req).execute().use { resp ->
                        val bodyStr = resp.body?.string().orEmpty()
                        if (!resp.isSuccessful) {
                            throw IllegalStateException(
                                extractSupabaseErrorDetail(resp.code, bodyStr, "Erro conexão"),
                            )
                        }
                        val root = JSONObject(bodyStr.ifBlank { "{}" })
                        if (!root.optBoolean("ok", false)) {
                            throw IllegalStateException(root.optString("error", "Sem permissão para atualizar conexão."))
                        }
                    }
                    return@runCatching
                }
            }
        }

    suspend fun fetchCloudConnectionsForDevice(
        deviceId: String,
        pinHash: String = "",
        deviceSecret: String = "",
    ): Result<List<UserConnectionEntity>> =
        withContext(Dispatchers.IO) {
            if (!isConfigured || deviceId.isBlank()) return@withContext Result.success(emptyList())
            runCatching {
                val effSecret = deviceSecret.trim().ifBlank { sessionDeviceSecret }
                val payload = JSONObject().apply {
                    put("p_device_id", deviceId.trim())
                    if (pinHash.isNotBlank()) put("p_pin_hash", pinHash.trim().lowercase())
                    if (effSecret.isNotBlank()) put("p_device_secret", effSecret)
                }
                val rpcReq = Request.Builder()
                    .url("$baseUrl/rest/v1/rpc/get_my_connections_v2")
                    .withSupabaseHeaders()
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()
                val body = client.newCall(rpcReq).execute().use { resp ->
                    if (!resp.isSuccessful) throw IllegalStateException("Erro ao sincronizar conexões (${resp.code})")
                    resp.body?.string().orEmpty()
                }
                val root = JSONObject(body.ifBlank { "{}" })
                if (!root.optBoolean("ok", false)) {
                    throw IllegalStateException(root.optString("error", "Sessão inválida."))
                }
                val arr = root.optJSONArray("connections") ?: JSONArray()
                buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        add(
                            UserConnectionEntity(
                                id = o.getString("id"),
                                peerName = o.optString("peer_name"),
                                peerPhone = o.optString("peer_phone"),
                                peerLocation = o.optString("peer_location", "Angola"),
                                peerBadge = o.optString("peer_badge"),
                                status = o.optString("status", ConnectionStatus.PENDING_INCOMING),
                                createdAt = o.optLong("created_at", System.currentTimeMillis()),
                            ),
                        )
                    }
                }
            }
        }

    suspend fun deleteConnectionCloud(
        id: String,
        deviceId: String = "",
        pinHash: String = "",
        deviceSecret: String = "",
    ): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!isConfigured || id.isBlank()) return@withContext Result.success(Unit)
            runCatching {
                val effDevice = deviceId.trim().ifBlank { sessionDeviceId }
                val effSecret = deviceSecret.trim().ifBlank { sessionDeviceSecret }
                if (effDevice.isBlank() || (pinHash.isBlank() && effSecret.isBlank())) return@runCatching
                val payload = JSONObject().apply {
                    put("p_device_id", effDevice)
                    if (pinHash.isNotBlank()) put("p_pin_hash", pinHash.trim().lowercase())
                    if (effSecret.isNotBlank()) put("p_device_secret", effSecret)
                    put("p_connection_id", id.trim())
                }
                val req = Request.Builder()
                    .url("$baseUrl/rest/v1/rpc/delete_my_connection_rpc")
                    .withSupabaseHeaders()
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) throw IllegalStateException("Erro ao remover conexão (${resp.code})")
                }
            }
        }

    suspend fun syncAuthorConnectionsCountCloud(
        deviceId: String,
        sellerContact: String,
        connectionsCount: Int,
        pinHash: String = "",
        deviceSecret: String = "",
    ) = withContext(Dispatchers.IO) {
        if (!isConfigured || deviceId.isBlank()) return@withContext
        val effSecret = deviceSecret.trim().ifBlank { sessionDeviceSecret }
        if (pinHash.isBlank() && effSecret.isBlank()) return@withContext
        runCatching {
            val payload = JSONObject().apply {
                put("p_device_id", deviceId.trim())
                if (pinHash.isNotBlank()) put("p_pin_hash", pinHash.trim().lowercase())
                if (effSecret.isNotBlank()) put("p_device_secret", effSecret)
            }
            client.newCall(
                Request.Builder()
                    .url("$baseUrl/rest/v1/rpc/sync_my_connections_count_rpc")
                    .withSupabaseHeaders()
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build(),
            ).execute().close()
        }
    }

    suspend fun upsertSavedPostCloud(item: SavedPostEntity): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) return@withContext Result.success(Unit)
            runCatching {
                val payload = JSONObject().apply {
                    put("target_id", item.targetId)
                    put("target_type", item.targetType)
                    put("title", item.title)
                    put("subtitle", item.subtitle)
                    put("author_name", item.authorName)
                    put("saved_at", item.savedAt)
                }
                val req = Request.Builder()
                    .url("$baseUrl/rest/v1/saved_posts?on_conflict=target_id")
                    .withSupabaseHeaders("resolution=merge-duplicates")
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) throw IllegalStateException("Erro guardar (${resp.code})")
                }
            }
        }

    suspend fun upsertFeedbackReportCloud(item: FeedbackReportEntity): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) return@withContext Result.success(Unit)
            runCatching {
                val payload = JSONObject().apply {
                    put("id", item.id)
                    put("kind", item.kind)
                    put("target_id", item.targetId)
                    put("target_author", item.targetAuthor)
                    put("reason", item.reason)
                    put("details", item.details)
                    put("reporter_name", item.reporterName)
                    put("reporter_contact", item.reporterContact)
                    put("status", item.status)
                    put("created_at", item.createdAt)
                }
                // INSERT puro: SELECT/UPDATE/DELETE em feedback_reports foram revogados por segurança no Trilho F.
                val req = Request.Builder()
                    .url("$baseUrl/rest/v1/feedback_reports")
                    .withSupabaseHeaders()
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful && resp.code != 409) {
                        throw IllegalStateException("Erro registo (${resp.code})")
                    }
                }
            }
        }

    // --- SUPABASE EDGE FUNCTION: SEED AGENTS AI (Mistral, Groq, Gemini, OpenRouter) ---

    private fun edgeFunctionHttpClient(useRotatedHttp1Fallback: Boolean = false): OkHttpClient {
        val builder = client.newBuilder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(55, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
        if (useRotatedHttp1Fallback) {
            builder
                .dns(fallbackRotatedDns)
                .protocols(listOf(Protocol.HTTP_1_1))
        }
        return builder.build()
    }

    private suspend fun postEdgeFunctionWithRetry(
        functionName: String,
        payloadJson: String,
        extraHeaders: Map<String, String> = emptyMap(),
    ): String {
        val url = "$baseUrl/functions/v1/$functionName"
        fun executeOnce(useFallback: Boolean): String {
            val reqBuilder = Request.Builder()
                .url(url)
                .withSupabaseHeaders()
            if (sessionDeviceId.isNotBlank()) {
                reqBuilder.header("x-konexao-device-id", sessionDeviceId)
            }
            extraHeaders.forEach { (k, v) ->
                if (v.isNotBlank()) reqBuilder.header(k, v)
            }
            val req = reqBuilder
                .post(payloadJson.toRequestBody(jsonMediaType))
                .build()
            return edgeFunctionHttpClient(useRotatedHttp1Fallback = useFallback).newCall(req).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val serverError = runCatching { JSONObject(text).optString("error") }
                        .getOrDefault("")
                        .trim()
                    val msg = serverError.ifBlank {
                        "Edge Function $functionName HTTP ${resp.code}: ${text.take(120)}"
                    }
                    throw IllegalStateException(msg)
                }
                text
            }
        }

        return try {
            executeOnce(useFallback = false)
        } catch (firstErr: IOException) {
            Log.w(TAG, "Edge Function $functionName falhou na 1.ª tentativa (${firstErr.message}); a tentar via IPv4 HTTP/1.1")
            runCatching { client.connectionPool.evictAll() }
            delay(400L)
            try {
                executeOnce(useFallback = true)
            } catch (secondErr: IOException) {
                Log.w(TAG, "Edge Function $functionName falhou na 2.ª tentativa: ${secondErr.message}")
                throw IOException(
                    AppI18n.get("Sem ligação ao servidor de tradução. Verifique a sua internet e tente novamente."),
                    secondErr,
                )
            }
        }
    }

    private fun adminEdgeHeaders(): Map<String, String> =
        if (sessionAdminJwt.isNotBlank()) mapOf("Authorization" to "Bearer $sessionAdminJwt") else emptyMap()

    suspend fun invokePublishDueAgentSlotsCloud(): Result<List<SocialFeedPostEntity>> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) return@withContext Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
            runCatching {
                val payload = JSONObject().apply {
                    put("action", "publish_due_slots")
                    if (sessionAdminEmail.isNotBlank() && sessionAdminPasswordHash.isNotBlank()) {
                        put("adminEmail", sessionAdminEmail)
                        put("adminPasswordHash", sessionAdminPasswordHash)
                    }
                }
                val raw = postEdgeFunctionWithRetry("seed-agents-ai", payload.toString(), adminEdgeHeaders())
                val root = JSONObject(raw)
                if (!root.optBoolean("ok", false)) {
                    throw IllegalStateException(AppI18n.translateDynamic(root.optString("error", AppI18n.get("Falha na Edge Function"))))
                }
                val arr = root.optJSONArray("posts") ?: JSONArray()
                buildList {
                    for (i in 0 until arr.length()) {
                        add(parseAndHydrateSocialPost(arr.getJSONObject(i)))
                    }
                }
            }.onFailure { err ->
                Log.w(TAG, "Edge Function seed-agents-ai (publish_due_slots) indisponível: ${err.message}")
            }
        }

    suspend fun invokeSeedAgentGenerateCloud(
        agentId: String,
        topic: String,
        category: String,
    ): Result<SocialFeedPostEntity> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) return@withContext Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
            runCatching {
                val payload = JSONObject().apply {
                    put("action", "generate_post")
                    put("agentId", agentId)
                    put("topic", topic)
                    put("category", category)
                    if (sessionAdminEmail.isNotBlank() && sessionAdminPasswordHash.isNotBlank()) {
                        put("adminEmail", sessionAdminEmail)
                        put("adminPasswordHash", sessionAdminPasswordHash)
                    }
                }
                val raw = postEdgeFunctionWithRetry("seed-agents-ai", payload.toString(), adminEdgeHeaders())
                val root = JSONObject(raw)
                if (!root.optBoolean("ok", false)) {
                    throw IllegalStateException(AppI18n.translateDynamic(root.optString("error", AppI18n.get("Falha na Edge Function"))))
                }
                val postObj = root.optJSONObject("post")
                    ?: throw IllegalStateException(AppI18n.get("Resposta sem post gerado."))
                parseAndHydrateSocialPost(postObj)
            }.onFailure { err ->
                Log.w(TAG, "Edge Function seed-agents-ai (generate_post) indisponível: ${err.message}")
            }
        }

    suspend fun invokeTestAiModelsCloud(): Result<List<AiModelTestResult>> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) return@withContext Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
            runCatching {
                val payload = JSONObject().apply {
                    put("action", "test_models")
                    if (sessionAdminEmail.isNotBlank() && sessionAdminPasswordHash.isNotBlank()) {
                        put("adminEmail", sessionAdminEmail)
                        put("adminPasswordHash", sessionAdminPasswordHash)
                    }
                }
                val raw = postEdgeFunctionWithRetry("seed-agents-ai", payload.toString(), adminEdgeHeaders())
                val root = JSONObject(raw)
                if (!root.optBoolean("ok", false)) {
                    throw IllegalStateException(AppI18n.translateDynamic(root.optString("error", AppI18n.get("Erro ao testar chaves no Supabase"))))
                }
                val arr = root.optJSONArray("results") ?: JSONArray()
                buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        add(
                            AiModelTestResult(
                                modelKey = o.optString("modelKey"),
                                displayName = o.optString("displayName"),
                                isOnline = o.optBoolean("isOnline", false),
                                latencyMs = o.optLong("latencyMs", 0L),
                                message = o.optString("message"),
                            ),
                        )
                    }
                }
            }.onFailure { err ->
                Log.w(TAG, "Edge Function seed-agents-ai (test_models) indisponível: ${err.message}")
            }
        }

    suspend fun invokeTranslateTextCloud(
        title: String,
        text: String,
        targetLanguage: String,
    ): Result<Pair<String, String>> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) return@withContext Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
            runCatching {
                val payload = JSONObject().apply {
                    put("title", title)
                    put("text", text)
                    put("targetLanguage", targetLanguage)
                }
                val deviceHeaders = if (sessionDeviceId.isNotBlank()) {
                    mapOf("x-konexao-device-id" to sessionDeviceId)
                } else {
                    emptyMap()
                }
                val raw = postEdgeFunctionWithRetry("translate-post", payload.toString(), deviceHeaders)
                val root = JSONObject(raw)
                if (!root.optBoolean("ok", false)) {
                    throw IllegalStateException(AppI18n.translateDynamic(root.optString("error", AppI18n.get("Não foi possível traduzir o texto."))))
                }
                val hasTranslateKeys = root.has("translatedTitle") ||
                    root.has("translatedText") ||
                    root.has("translated_title") ||
                    root.has("translated_text") ||
                    root.has("translation")
                if (!hasTranslateKeys) {
                    throw IllegalStateException(
                        AppI18n.get("A função de tradução no Supabase está desatualizada. Implante a Edge Function translate-post."),
                    )
                }
                val translatedTitle = root.optString("translatedTitle", "")
                    .ifBlank { root.optString("translated_title", "") }
                    .trim()
                val translatedText = root.optString("translatedText", "")
                    .ifBlank { root.optString("translated_text", "") }
                    .ifBlank { root.optString("translation", "") }
                    .trim()
                if (translatedText.isBlank() && translatedTitle.isBlank()) {
                    throw IllegalStateException(AppI18n.get("O servidor devolveu uma tradução vazia. Tente novamente."))
                }
                translatedTitle to translatedText
            }.onFailure { err ->
                Log.w(TAG, "Edge Function translate-post indisponível: ${err.message}")
            }
        }

    // --- SUPABASE EDGE FUNCTION: ANALYZE RECEIPT AI ---

    suspend fun invokeAnalyzeReceiptAiCloud(
        imageBase64: String,
        fileSha256: String,
        planType: String,
        expectedExpress: String,
        expectedIban: String,
        expectedBeneficiary: String,
    ): Result<ReceiptAiResult> =
        withContext(Dispatchers.IO) {
            if (!isConfigured) return@withContext Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
            runCatching {
                val payload = JSONObject().apply {
                    put("imageBase64", imageBase64)
                    put("fileSha256", fileSha256)
                    put("planType", planType)
                    if (sessionDeviceId.isNotBlank()) put("deviceId", sessionDeviceId)
                    if (sessionDeviceSecret.isNotBlank()) put("deviceSecret", sessionDeviceSecret)
                }
                val raw = postEdgeFunctionWithRetry("analyze-receipt-ai", payload.toString())
                val root = JSONObject(raw)
                if (!root.optBoolean("ok", false)) {
                    throw IllegalStateException(AppI18n.translateDynamic(root.optString("error", AppI18n.get("Falha na análise de comprovativo via Supabase."))))
                }
                val resultObj = root.optJSONObject("result")
                    ?: return@runCatching PlaceholderAiReceiptAnalyzer().analyzeReceipt(
                        imageFile = File(""),
                        fileSha256 = fileSha256,
                        planType = planType,
                        expectedExpress = expectedExpress,
                        expectedIban = expectedIban,
                        expectedBeneficiary = expectedBeneficiary,
                    )
                val aiAvailable = root.optBoolean("aiAvailable", true)
                if (!aiAvailable) {
                    return@runCatching ReceiptAiResult(
                        duplicate = false,
                        isValidReceipt = true,
                        aiAvailable = false,
                        tamperRisk = ReceiptAiRisk.PENDING,
                        dossierSummary = resultObj.optString(
                            "dossier_summary",
                            "Leitura automática de IA inativa no servidor — aguarda conferência manual do Administrador.",
                        ),
                    )
                }
                ReceiptAiParser.parseGeminiReceiptJson(resultObj.toString())
            }.onFailure { err ->
                Log.w(TAG, "Edge Function analyze-receipt-ai indisponível: ${err.message}")
            }
        }

    // --- APP VERSION CHECK (SUPABASE TABLE: app_versions) ---

    suspend fun fetchLatestAppVersion(): Result<AppVersionInfo?> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.success(null)
        runCatching {
            fun executeSelect(selectCols: String): Pair<Int, String> {
                val req = Request.Builder()
                    .url("$baseUrl/rest/v1/app_versions?select=$selectCols&order=version_code.desc&limit=1")
                    .withSupabaseHeaders()
                    .get()
                    .build()
                return client.newCall(req).execute().use { resp ->
                    resp.code to resp.body?.string().orEmpty()
                }
            }
            var (statusCode, raw) = executeSelect("version_code,download_url,apk_url,apk_sha256")
            if (statusCode == 400) {
                val fallback = executeSelect("version_code,download_url")
                statusCode = fallback.first
                raw = fallback.second
            }
            if (statusCode !in 200..299) {
                throw IllegalStateException("HTTP $statusCode ao consultar app_versions")
            }
            val arr = JSONArray(raw.ifBlank { "[]" })
            if (arr.length() == 0) return@runCatching null
            val o = arr.getJSONObject(0)
            val code = o.optInt("version_code", 0)
            val url = o.optString("download_url")
                .trim()
                .takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
                ?: "https://bit.ly/KonexaoOficial"
            val apkUrl = o.optString("apk_url")
                .trim()
                .takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
                .orEmpty()
            val apkSha256 = o.optString("apk_sha256")
                .trim()
                .takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
                .orEmpty()
            AppVersionInfo(
                versionCode = code,
                downloadUrl = url,
                apkUrl = apkUrl,
                apkSha256 = apkSha256,
            )
        }.onFailure { err ->
            Log.w(TAG, "Falha ao verificar versão em app_versions: ${err.message}")
        }
    }

    // --- APP INSTALLATION DEVICE TRACKING (SUPER ADMIN) ---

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
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isConfigured || installId.isBlank()) return@withContext Result.success(Unit)
        runCatching {
            val payload = JSONObject().apply {
                put("p_install_id", installId.trim())
                put("p_device_fingerprint", deviceFingerprint.trim())
                put("p_seller_device_id", sellerDeviceId.trim())
                put("p_is_registered", isRegistered)
                put("p_app_version", appVersion.trim())
                put("p_app_version_code", appVersionCode.coerceAtLeast(1))
                put("p_device_model", deviceModel.trim())
                put("p_os_version", osVersion.trim())
                put("p_province", province.trim())
                put("p_municipality", municipality.trim())
            }
            val req = Request.Builder()
                .url("$baseUrl/rest/v1/rpc/register_app_device")
                .withSupabaseHeaders()
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful && resp.code != 404) {
                    throw IllegalStateException("Erro heartbeat dispositivo (${resp.code})")
                }
            }
        }.onFailure { err ->
            Log.w(TAG, "Falha ao registar dispositivo: ${err.message}")
        }
    }

    suspend fun fetchSuperAdminDeviceStats(
        adminEmail: String,
        adminPasswordHash: String,
    ): Result<SuperAdminDeviceStats> = withContext(Dispatchers.IO) {
        if (!isConfigured) {
            return@withContext Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
        }
        if (sessionAdminJwt.isBlank() && (adminEmail.isBlank() || adminPasswordHash.isBlank())) {
            return@withContext Result.failure(IllegalStateException(AppI18n.get("Sessão de Super Administrador necessária.")))
        }
        runCatching {
            val payload = JSONObject().apply {
                put("p_admin_email", adminEmail.trim())
                put("p_admin_password_hash", adminPasswordHash.trim())
            }
            val req = Request.Builder()
                .url("$baseUrl/rest/v1/rpc/get_super_admin_device_stats")
                .withAdminHeaders()
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            val bodyStr = client.newCall(req).execute().use { resp ->
                if (resp.code == 404) {
                    throw IllegalStateException(AppI18n.get("Função SQL get_super_admin_device_stats ainda não foi executada no Supabase."))
                }
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException(AppI18n.format("Erro estatísticas de dispositivos (%d): %s", resp.code, raw.take(120)))
                }
                raw
            }
            val root = JSONObject(bodyStr)
            if (!root.optBoolean("ok", false)) {
                throw IllegalStateException(AppI18n.translateDynamic(root.optString("error", "Sem permissão para consultar dispositivos.")))
            }
            fun parseBreakdown(arr: JSONArray?): List<DeviceBreakdownItem> {
                if (arr == null) return emptyList()
                return buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val lbl = obj.optString("label").trim()
                        val cnt = obj.optInt("count", 0)
                        if (lbl.isNotBlank() && cnt > 0) {
                            add(DeviceBreakdownItem(label = lbl, count = cnt))
                        }
                    }
                }
            }
            SuperAdminDeviceStats(
                totalDevices = root.optInt("total_devices", 0),
                totalInstallations = root.optInt("total_installations", 0),
                registeredDevices = root.optInt("registered_devices", 0),
                unregisteredDevices = root.optInt("unregistered_devices", 0),
                activeLast24h = root.optInt("active_last_24h", 0),
                activeLast7d = root.optInt("active_last_7d", 0),
                newToday = root.optInt("new_today", 0),
                byProvince = parseBreakdown(root.optJSONArray("by_province")),
                byVersion = parseBreakdown(root.optJSONArray("by_version")),
            )
        }
    }

    // --- REGIONAL ANALYTICS (post_views_by_region) ---

    suspend fun recordPostViewByRegion(
        postId: String,
        province: String,
        municipality: String,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val cleanPostId = postId.trim()
        if (!isConfigured || cleanPostId.isBlank()) return@withContext Result.success(Unit)
        val cleanProvince = province.trim().ifBlank { "Luanda" }.take(60)
        val cleanMunicipality = municipality.trim().ifBlank { "Sede ($cleanProvince)" }.take(80)
        runCatching {
            val rpcPayload = JSONObject().apply {
                put("p_post_id", cleanPostId)
                put("p_province", cleanProvince)
                put("p_municipality", cleanMunicipality)
            }
            val rpcReq = Request.Builder()
                .url("$baseUrl/rest/v1/rpc/record_post_view_by_region")
                .withSupabaseHeaders()
                .post(rpcPayload.toString().toRequestBody(jsonMediaType))
                .build()
            val rpcHandled = client.newCall(rpcReq).execute().use { resp ->
                resp.isSuccessful
            }
            if (rpcHandled) return@runCatching

            val encPost = java.net.URLEncoder.encode(cleanPostId, "UTF-8")
            val encProv = java.net.URLEncoder.encode(cleanProvince, "UTF-8")
            val encMun = java.net.URLEncoder.encode(cleanMunicipality, "UTF-8")
            val lookupReq = Request.Builder()
                .url("$baseUrl/rest/v1/post_views_by_region?post_id=eq.$encPost&province=eq.$encProv&municipality=eq.$encMun&select=view_count&limit=1")
                .withSupabaseHeaders()
                .get()
                .build()
            var existingCount: Int? = null
            val lookupOk = client.newCall(lookupReq).execute().use { resp ->
                if (!resp.isSuccessful) return@use false
                val arr = JSONArray(resp.body?.string().orEmpty().ifBlank { "[]" })
                if (arr.length() > 0) {
                    existingCount = arr.getJSONObject(0).optInt("view_count", 0)
                }
                true
            }
            if (!lookupOk) return@runCatching

            if (existingCount != null) {
                val patchBody = JSONObject().apply {
                    put("view_count", (existingCount ?: 0) + 1)
                }
                val patchReq = Request.Builder()
                    .url("$baseUrl/rest/v1/post_views_by_region?post_id=eq.$encPost&province=eq.$encProv&municipality=eq.$encMun")
                    .withSupabaseHeaders()
                    .patch(patchBody.toString().toRequestBody(jsonMediaType))
                    .build()
                client.newCall(patchReq).execute().close()
            } else {
                val insertBody = JSONObject().apply {
                    put("post_id", cleanPostId)
                    put("province", cleanProvince)
                    put("municipality", cleanMunicipality)
                    put("view_count", 1)
                }
                val insertReq = Request.Builder()
                    .url("$baseUrl/rest/v1/post_views_by_region")
                    .withSupabaseHeaders()
                    .post(insertBody.toString().toRequestBody(jsonMediaType))
                    .build()
                client.newCall(insertReq).execute().close()
            }
        }.onFailure { err ->
            Log.w(TAG, "Falha opcional ao registar post_views_by_region: ${err.message}")
        }
    }

    suspend fun fetchPostViewsByRegion(postId: String): Result<List<PostRegionViewStat>> =
        withContext(Dispatchers.IO) {
            val cleanPostId = postId.trim()
            if (!isConfigured || cleanPostId.isBlank()) {
                return@withContext Result.success(emptyList())
            }
            runCatching {
                val encPost = java.net.URLEncoder.encode(cleanPostId, "UTF-8")
                val req = Request.Builder()
                    .url("$baseUrl/rest/v1/post_views_by_region?post_id=eq.$encPost&select=province,municipality,view_count&order=view_count.desc")
                    .withSupabaseHeaders()
                    .get()
                    .build()
                val raw = client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@runCatching emptyList()
                    resp.body?.string().orEmpty()
                }
                val arr = JSONArray(raw.ifBlank { "[]" })
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val prov = obj.optString("province").trim()
                        val mun = obj.optString("municipality").trim()
                        val count = obj.optInt("view_count", 0)
                        if (prov.isNotBlank() && count > 0) {
                            add(
                                PostRegionViewStat(
                                    province = prov,
                                    municipality = mun.ifBlank { "Sede ($prov)" },
                                    viewCount = count,
                                ),
                            )
                        }
                    }
                }
            }
        }

    // --- APP SETTINGS / FORCED UPDATE (app_settings) ---

    suspend fun fetchAppSettings(): Result<AppSettingsInfo> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.success(AppSettingsInfo())
        runCatching {
            fun executeSelect(selectCols: String): Pair<Int, String> {
                val req = Request.Builder()
                    .url("$baseUrl/rest/v1/app_settings?id=eq.1&select=$selectCols&limit=1")
                    .withSupabaseHeaders()
                    .get()
                    .build()
                return client.newCall(req).execute().use { resp ->
                    resp.code to resp.body?.string().orEmpty()
                }
            }
            var (code, raw) = executeSelect("force_update,download_url,min_version_code,in_app_update_enabled,updated_at")
            if (code == 400) {
                val fallbackMid = executeSelect("force_update,download_url,min_version_code,updated_at")
                code = fallbackMid.first
                raw = fallbackMid.second
            }
            if (code == 400) {
                val fallbackOld = executeSelect("force_update,download_url,updated_at")
                code = fallbackOld.first
                raw = fallbackOld.second
            }
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code ao consultar app_settings")
            }
            val arr = JSONArray(raw.ifBlank { "[]" })
            if (arr.length() == 0) return@runCatching AppSettingsInfo()
            val o = arr.getJSONObject(0)
            AppSettingsInfo(
                forceUpdate = o.optBoolean("force_update", false),
                downloadUrl = o.optString("download_url")
                    .trim()
                    .takeIf { it.startsWith("http://") || it.startsWith("https://") }
                    ?: "https://bit.ly/KonexaoOficial",
                minVersionCode = o.optInt("min_version_code", 0).coerceAtLeast(0),
                inAppUpdateEnabled = if (o.has("in_app_update_enabled") && !o.isNull("in_app_update_enabled")) {
                    o.optBoolean("in_app_update_enabled", true)
                } else {
                    true
                },
                updatedAt = o.optLong("updated_at", 0L),
            )
        }.onFailure { err ->
            Log.w(TAG, "Falha ao consultar app_settings: ${err.message}")
        }
    }

    suspend fun updateAppSettingsForceUpdate(
        adminEmail: String,
        adminPasswordHash: String,
        forceUpdate: Boolean,
        downloadUrl: String = "https://bit.ly/KonexaoOficial",
        minVersionCode: Int = 0,
        fallbackInAppUpdateEnabled: Boolean = true,
    ): Result<AppSettingsInfo> = withContext(Dispatchers.IO) {
        if (!isConfigured) {
            return@withContext Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado neste dispositivo.")))
        }
        val cleanUrl = downloadUrl.trim()
            .takeIf { it.startsWith("https://", ignoreCase = true) }
            ?: "https://bit.ly/KonexaoOficial"
        val cleanMinVersion = minVersionCode.coerceAtLeast(0)
        val now = System.currentTimeMillis()
        runCatching {
            val hasAdminCreds = adminEmail.isNotBlank() && adminPasswordHash.isNotBlank()
            if (!hasAdminCreds && sessionAdminJwt.isBlank()) {
                throw IllegalStateException(AppI18n.get("Sessão de administrador necessária para alterar atualização forçada."))
            }
            fun executeRpc(includeMinVersion: Boolean): Pair<Int, String> {
                val rpcPayload = JSONObject().apply {
                    put("p_admin_email", adminEmail.trim())
                    put("p_admin_password_hash", adminPasswordHash.trim())
                    put("p_force_update", forceUpdate)
                    put("p_download_url", cleanUrl)
                    if (includeMinVersion) {
                        put("p_min_version_code", cleanMinVersion)
                    }
                }
                val rpcReqBuilder = Request.Builder()
                    .url("$baseUrl/rest/v1/rpc/set_app_force_update")
                    .withSupabaseHeaders()
                if (sessionAdminJwt.isNotBlank()) {
                    rpcReqBuilder.header("Authorization", "Bearer $sessionAdminJwt")
                }
                val rpcReq = rpcReqBuilder
                    .post(rpcPayload.toString().toRequestBody(jsonMediaType))
                    .build()
                return client.newCall(rpcReq).execute().use { resp ->
                    resp.code to resp.body?.string().orEmpty()
                }
            }
            var (code, body) = executeRpc(includeMinVersion = true)
            if (code == 404) {
                val fallback = executeRpc(includeMinVersion = false)
                code = fallback.first
                body = fallback.second
            }
            if (code == 404) {
                throw IllegalStateException(AppI18n.get("Função segura set_app_force_update ausente no Supabase. Execute o SQL de blindagem."))
            }
            if (code !in 200..299) {
                throw IllegalStateException(AppI18n.format("Erro ao atualizar app_settings (%d): %s", code, body.take(120)))
            }
            val root = JSONObject(body.ifBlank { "{}" })
            if (root.has("ok") && !root.optBoolean("ok", true)) {
                throw IllegalStateException(AppI18n.translateDynamic(root.optString("error", "Sem permissão para alterar app_settings.")))
            }
            AppSettingsInfo(
                forceUpdate = root.optBoolean("force_update", forceUpdate),
                downloadUrl = root.optString("download_url").trim()
                    .takeIf { it.startsWith("https://", ignoreCase = true) }
                    ?: cleanUrl,
                minVersionCode = root.optInt("min_version_code", cleanMinVersion).coerceAtLeast(0),
                inAppUpdateEnabled = if (root.has("in_app_update_enabled") && !root.isNull("in_app_update_enabled")) {
                    root.optBoolean("in_app_update_enabled", fallbackInAppUpdateEnabled)
                } else {
                    fallbackInAppUpdateEnabled
                },
                updatedAt = root.optLong("updated_at", now),
            )
        }
    }

    suspend fun setInAppUpdateEnabled(
        adminEmail: String,
        adminPasswordHash: String,
        enabled: Boolean,
        currentSettings: AppSettingsInfo,
    ): Result<AppSettingsInfo> = withContext(Dispatchers.IO) {
        if (!isConfigured) {
            return@withContext Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado neste dispositivo.")))
        }
        val now = System.currentTimeMillis()
        runCatching {
            val hasAdminCreds = adminEmail.isNotBlank() && adminPasswordHash.isNotBlank()
            if (!hasAdminCreds && sessionAdminJwt.isBlank()) {
                throw IllegalStateException(AppI18n.get("Sessão de administrador necessária."))
            }
            val payload = JSONObject().apply {
                put("p_admin_email", adminEmail.trim())
                put("p_admin_password_hash", adminPasswordHash.trim())
                put("p_enabled", enabled)
            }
            val reqBuilder = Request.Builder()
                .url("$baseUrl/rest/v1/rpc/set_in_app_update_enabled")
                .withSupabaseHeaders()
            if (sessionAdminJwt.isNotBlank()) {
                reqBuilder.header("Authorization", "Bearer $sessionAdminJwt")
            }
            val req = reqBuilder
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.code == 404) {
                    throw IllegalStateException(AppI18n.get("Execute o SQL de atualização interna no Supabase primeiro."))
                }
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException(AppI18n.format("Erro ao atualizar opção (%d): %s", resp.code, body.take(120)))
                }
                val root = JSONObject(body.ifBlank { "{}" })
                if (root.has("ok") && !root.optBoolean("ok", true)) {
                    throw IllegalStateException(AppI18n.translateDynamic(root.optString("error", "Sem permissão.")))
                }
                currentSettings.copy(
                    inAppUpdateEnabled = root.optBoolean("in_app_update_enabled", enabled),
                    updatedAt = root.optLong("updated_at", now),
                )
            }
        }
    }

    // --- ADMIN MACRO STATISTICS ---

    suspend fun fetchAdminMacroStats(
        adminEmail: String,
        adminPasswordHash: String,
        period: AdminStatsPeriod,
    ): Result<AdminMacroStats> = withContext(Dispatchers.IO) {
        if (!isConfigured) {
            return@withContext Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
        }
        runCatching {
            if (sessionAdminJwt.isNotBlank() || (adminEmail.isNotBlank() && adminPasswordHash.isNotBlank())) {
                val rpcPayload = JSONObject().apply {
                    put("p_admin_email", adminEmail.trim())
                    put("p_admin_password_hash", adminPasswordHash.trim())
                    put("p_period", period.name)
                }
                val rpcReq = Request.Builder()
                    .url("$baseUrl/rest/v1/rpc/get_admin_macro_stats")
                    .withAdminHeaders()
                    .post(rpcPayload.toString().toRequestBody(jsonMediaType))
                    .build()
                val rpcParsed: AdminMacroStats? = client.newCall(rpcReq).execute().use { resp ->
                    if (resp.code == 404) {
                        null
                    } else {
                        val raw = resp.body?.string().orEmpty()
                        if (!resp.isSuccessful) {
                            throw IllegalStateException(AppI18n.format("Erro estatísticas macro (%d): %s", resp.code, raw.take(120)))
                        }
                        val root = JSONObject(raw.ifBlank { "{}" })
                        if (!root.optBoolean("ok", false)) {
                            throw IllegalStateException(AppI18n.translateDynamic(root.optString("error", "Sem permissão para consultar estatísticas.")))
                        }
                        val provincesArr = root.optJSONArray("by_province") ?: JSONArray()
                        val provinces = buildList {
                            for (i in 0 until provincesArr.length()) {
                                val pObj = provincesArr.optJSONObject(i) ?: continue
                                val pName = pObj.optString("province").trim().ifBlank { "Não definida" }
                                val pCount = pObj.optInt("count", 0)
                                val munArr = pObj.optJSONArray("municipalities") ?: JSONArray()
                                val muns = buildList {
                                    for (j in 0 until munArr.length()) {
                                        val mObj = munArr.optJSONObject(j) ?: continue
                                        val mName = mObj.optString("municipality").trim().ifBlank { "Sede ($pName)" }
                                        val mCount = mObj.optInt("count", 0)
                                        if (mCount > 0) {
                                            add(MunicipalityUserCount(municipality = mName, userCount = mCount))
                                        }
                                    }
                                }
                                if (pCount > 0) {
                                    add(
                                        ProvinceUserBreakdown(
                                            province = pName,
                                            userCount = pCount,
                                            municipalities = muns,
                                        ),
                                    )
                                }
                            }
                        }
                        val flatMunsArr = root.optJSONArray("by_municipality") ?: JSONArray()
                        val flatMuns = buildList {
                            for (i in 0 until flatMunsArr.length()) {
                                val mObj = flatMunsArr.optJSONObject(i) ?: continue
                                val mName = mObj.optString("municipality").trim()
                                val mCount = mObj.optInt("count", 0)
                                if (mName.isNotBlank() && mCount > 0) {
                                    add(MunicipalityUserCount(municipality = mName, userCount = mCount))
                                }
                            }
                        }
                        AdminMacroStats(
                            period = period,
                            totalRegisteredUsers = root.optInt("total_registered_users", 0),
                            totalPublications = root.optInt("total_publications", 0),
                            totalProducts = root.optInt("total_products", 0),
                            totalSocialPosts = root.optInt("total_social_posts", 0),
                            totalViews = root.optLong("total_views", 0L),
                            usersByProvince = provinces,
                            usersByMunicipality = flatMuns,
                        )
                    }
                }
                if (rpcParsed != null) return@runCatching rpcParsed
            }

            // Fallback REST: agrega sellers, products e feed_posts diretamente se a RPC ainda não tiver sido executada
            val sinceMs = periodStartEpochMs(period)
            val sellersRaw = executeSimpleGet("$baseUrl/rest/v1/sellers?select=device_id,origin_province,origin_municipality,plan_started_at,updated_at")
            val productsRaw = executeSimpleGet("$baseUrl/rest/v1/products?select=id,views_count,created_at&created_at=gte.$sinceMs")
            val feedRaw = executeSimpleGet("$baseUrl/rest/v1/feed_posts?select=id,views_count,created_at&created_at=gte.$sinceMs")

            val sellersArr = JSONArray(sellersRaw.ifBlank { "[]" })
            val productsArr = JSONArray(productsRaw.ifBlank { "[]" })
            val feedArr = JSONArray(feedRaw.ifBlank { "[]" })

            val provinceToMuns = linkedMapOf<String, LinkedHashMap<String, Int>>()
            var usersCount = 0
            for (i in 0 until sellersArr.length()) {
                val s = sellersArr.optJSONObject(i) ?: continue
                val startedAt = s.optLong("plan_started_at", 0L).takeIf { it > 0L } ?: s.optLong("updated_at", 0L)
                if (startedAt >= sinceMs) {
                    usersCount++
                    val prov = s.optString("origin_province").trim().ifBlank { "Luanda" }
                    val mun = s.optString("origin_municipality").trim().ifBlank { "Sede ($prov)" }
                    val munMap = provinceToMuns.getOrPut(prov) { linkedMapOf() }
                    munMap[mun] = (munMap[mun] ?: 0) + 1
                }
            }

            var prodViews = 0L
            for (i in 0 until productsArr.length()) {
                val p = productsArr.optJSONObject(i) ?: continue
                prodViews += p.optLong("views_count", 0L).coerceAtLeast(0L)
            }
            var feedViews = 0L
            for (i in 0 until feedArr.length()) {
                val f = feedArr.optJSONObject(i) ?: continue
                feedViews += f.optLong("views_count", 0L).coerceAtLeast(0L)
            }

            val provinceBreakdowns = provinceToMuns.entries
                .map { (prov, munMap) ->
                    val muns = munMap.entries
                        .map { MunicipalityUserCount(municipality = it.key, userCount = it.value) }
                        .sortedByDescending { it.userCount }
                    ProvinceUserBreakdown(
                        province = prov,
                        userCount = muns.sumOf { it.userCount },
                        municipalities = muns,
                    )
                }
                .sortedByDescending { it.userCount }

            val flatMunicipalities = provinceBreakdowns
                .flatMap { pb ->
                    pb.municipalities.map { m ->
                        MunicipalityUserCount(
                            municipality = "${m.municipality} (${pb.province})",
                            userCount = m.userCount,
                        )
                    }
                }
                .sortedByDescending { it.userCount }

            AdminMacroStats(
                period = period,
                totalRegisteredUsers = usersCount,
                totalPublications = productsArr.length() + feedArr.length(),
                totalProducts = productsArr.length(),
                totalSocialPosts = feedArr.length(),
                totalViews = prodViews + feedViews,
                usersByProvince = provinceBreakdowns,
                usersByMunicipality = flatMunicipalities,
            )
        }
    }

    private fun executeSimpleGet(url: String): String {
        val req = Request.Builder()
            .url(url)
            .withSupabaseHeaders()
            .get()
            .build()
        return client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("HTTP ${resp.code} ao consultar dados no Supabase")
            }
            resp.body?.string().orEmpty()
        }
    }

    // --- DEVICE ANALYTICS (device_analytics) ---

    suspend fun trackDeviceAnalytics(
        deviceId: String,
        province: String,
        municipality: String,
        appVersion: String,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val cleanId = deviceId.trim()
        if (!isConfigured || cleanId.isBlank()) return@withContext Result.success(Unit)
        val cleanProv = province.trim().ifBlank { "Luanda" }.take(60)
        val cleanMun = municipality.trim().ifBlank { "Sede ($cleanProv)" }.take(80)
        val cleanVer = appVersion.trim().ifBlank { "1.0" }.take(24)
        val now = System.currentTimeMillis()
        runCatching {
            val payload = JSONObject().apply {
                put("p_device_id", cleanId)
                put("p_province", cleanProv)
                put("p_municipality", cleanMun)
                put("p_app_version", cleanVer)
            }
            val req = Request.Builder()
                .url("$baseUrl/rest/v1/rpc/track_device_analytics")
                .withSupabaseHeaders()
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            val handled = client.newCall(req).execute().use { resp ->
                if (resp.code == 404) {
                    false
                } else {
                    resp.isSuccessful
                }
            }
            if (handled) return@runCatching

            val upsertBody = JSONObject().apply {
                put("device_id", cleanId)
                put("last_active_at", now)
                put("province", cleanProv)
                put("municipality", cleanMun)
                put("app_version", cleanVer)
            }
            val upsertReq = Request.Builder()
                .url("$baseUrl/rest/v1/device_analytics?on_conflict=device_id")
                .withSupabaseHeaders()
                .header("Prefer", "resolution=merge-duplicates,return=minimal")
                .post(upsertBody.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(upsertReq).execute().close()
        }
    }

    suspend fun fetchDeviceAnalyticsStats(
        adminEmail: String,
        adminPasswordHash: String,
    ): Result<DeviceAnalyticsSummary> = withContext(Dispatchers.IO) {
        if (!isConfigured) {
            return@withContext Result.failure(IllegalStateException(AppI18n.get("Supabase não configurado.")))
        }
        runCatching {
            if (sessionAdminJwt.isNotBlank() || (adminEmail.isNotBlank() && adminPasswordHash.isNotBlank())) {
                val rpcPayload = JSONObject().apply {
                    put("p_admin_email", adminEmail.trim())
                    put("p_admin_password_hash", adminPasswordHash.trim())
                }
                val rpcReq = Request.Builder()
                    .url("$baseUrl/rest/v1/rpc/get_device_analytics_summary")
                    .withAdminHeaders()
                    .post(rpcPayload.toString().toRequestBody(jsonMediaType))
                    .build()
                val parsed: DeviceAnalyticsSummary? = client.newCall(rpcReq).execute().use { resp ->
                    if (resp.code == 404) {
                        null
                    } else {
                        val raw = resp.body?.string().orEmpty()
                        if (!resp.isSuccessful) {
                            throw IllegalStateException(AppI18n.format("Erro estatísticas de dispositivos (%d): %s", resp.code, raw.take(120)))
                        }
                        val root = JSONObject(raw.ifBlank { "{}" })
                        if (!root.optBoolean("ok", false)) {
                            throw IllegalStateException(AppI18n.translateDynamic(root.optString("error", "Sem permissão para consultar device_analytics.")))
                        }
                        val provArr = root.optJSONArray("by_province") ?: JSONArray()
                        val provinces = buildList {
                            for (i in 0 until provArr.length()) {
                                val pObj = provArr.optJSONObject(i) ?: continue
                                val pName = pObj.optString("province").trim().ifBlank { "Luanda" }
                                val pCount = pObj.optInt("count", 0)
                                val munArr = pObj.optJSONArray("municipalities") ?: JSONArray()
                                val muns = buildList {
                                    for (j in 0 until munArr.length()) {
                                        val mObj = munArr.optJSONObject(j) ?: continue
                                        val mName = mObj.optString("municipality").trim().ifBlank { "Sede ($pName)" }
                                        val mCount = mObj.optInt("count", 0)
                                        if (mCount > 0) {
                                            add(MunicipalityUserCount(municipality = mName, userCount = mCount))
                                        }
                                    }
                                }
                                if (pCount > 0) {
                                    add(
                                        ProvinceUserBreakdown(
                                            province = pName,
                                            userCount = pCount,
                                            municipalities = muns,
                                        ),
                                    )
                                }
                            }
                        }
                        DeviceAnalyticsSummary(
                            totalInstallations = root.optInt("total_installations", 0),
                            activeDevices30d = root.optInt("active_devices_30d", 0),
                            inactiveDevices30d = root.optInt("inactive_devices_30d", 0),
                            byProvince = provinces,
                        )
                    }
                }
                if (parsed != null) return@runCatching parsed
            }

            val raw = executeSimpleGet("$baseUrl/rest/v1/device_analytics?select=device_id,installed_at,last_active_at,province,municipality")
            val arr = JSONArray(raw.ifBlank { "[]" })
            val nowMs = System.currentTimeMillis()
            val thirtyDaysMs = 30L * 24L * 60L * 60L * 1000L
            val threshold = nowMs - thirtyDaysMs

            var active30 = 0
            var inactive30 = 0
            val provinceMap = linkedMapOf<String, LinkedHashMap<String, Int>>()

            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val lastActive = o.optLong("last_active_at", 0L)
                if (lastActive >= threshold) active30++ else inactive30++

                val prov = o.optString("province").trim().ifBlank { "Luanda" }
                val mun = o.optString("municipality").trim().ifBlank { "Sede ($prov)" }
                val munMap = provinceMap.getOrPut(prov) { linkedMapOf() }
                munMap[mun] = (munMap[mun] ?: 0) + 1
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

            DeviceAnalyticsSummary(
                totalInstallations = arr.length(),
                activeDevices30d = active30,
                inactiveDevices30d = inactive30,
                byProvince = provinces,
            )
        }
    }

    /**
     * Obtém os identificadores reais de utilizadores atualmente online (ativos nos últimos [windowMs] ms)
     * com base em `device_analytics.last_active_at` cruzado com `sellers`.
     */
    suspend fun fetchOnlineAuthorKeys(windowMs: Long = 180_000L): Result<Set<String>> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.success(emptySet())
        runCatching {
            val cutoff = System.currentTimeMillis() - windowMs
            val rawActive = executeSimpleGet(
                "$baseUrl/rest/v1/device_analytics?select=device_id,last_active_at&last_active_at=gte.$cutoff&limit=200",
            )
            val activeArr = JSONArray(rawActive.ifBlank { "[]" })
            val keys = hashSetOf<String>()
            val activeSellerIds = mutableListOf<String>()
            for (i in 0 until activeArr.length()) {
                val obj = activeArr.optJSONObject(i) ?: continue
                val devId = obj.optString("device_id").trim()
                if (devId.isNotBlank()) {
                    keys.add(devId.lowercase())
                    if (devId.startsWith("AGO-", ignoreCase = true)) {
                        activeSellerIds.add(devId)
                    }
                }
            }
            if (activeSellerIds.isNotEmpty()) {
                val batchIds = activeSellerIds.take(80).joinToString(",") {
                    java.net.URLEncoder.encode(it, "UTF-8")
                }
                val sellersRaw = runCatching {
                    executeSimpleGet(
                        "$baseUrl/rest/v1/public_sellers_directory?select=device_id,name&device_id=in.($batchIds)",
                    )
                }.getOrDefault("[]")
                val sellersArr = JSONArray(sellersRaw.ifBlank { "[]" })
                for (i in 0 until sellersArr.length()) {
                    val sObj = sellersArr.optJSONObject(i) ?: continue
                    val sId = sObj.optString("device_id").trim().lowercase()
                    val sName = sObj.optString("name").trim().lowercase()
                    if (sId.isNotBlank()) keys.add(sId)
                    if (sName.isNotBlank()) keys.add("name:$sName")
                }
            }
            keys.toSet()
        }
    }
}
