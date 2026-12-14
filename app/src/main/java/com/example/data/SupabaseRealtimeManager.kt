package com.example.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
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
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicInteger

enum class RealtimeTable {
    PRODUCTS,
    PRODUCT_COMMENTS,
    FEED_POSTS,
    FEED_COMMENTS,
    APP_NOTIFICATIONS,
    USER_CONNECTIONS,
    CONVERSATIONS,
    MESSAGES,
    APP_SETTINGS,
    UNKNOWN,
    ;

    companion object {
        fun fromTableName(name: String): RealtimeTable = when (name.trim().lowercase()) {
            "products" -> PRODUCTS
            "product_comments" -> PRODUCT_COMMENTS
            "feed_posts" -> FEED_POSTS
            "feed_comments" -> FEED_COMMENTS
            "app_notifications" -> APP_NOTIFICATIONS
            "user_connections" -> USER_CONNECTIONS
            "conversations" -> CONVERSATIONS
            "messages" -> MESSAGES
            "app_settings" -> APP_SETTINGS
            else -> UNKNOWN
        }
    }
}

data class RealtimeChangeEvent(
    val table: RealtimeTable,
    val eventType: String,
    val recordId: String = "",
    val postId: String = "",
    val productId: String = "",
    val conversationId: String = "",
    val deviceId: String = "",
    val receivedAt: Long = System.currentTimeMillis(),
    val notificationRecord: AppNotificationEntity? = null,
    val appSettingsRecord: AppSettingsInfo? = null,
)

/**
 * Lightweight Supabase Realtime WebSocket client (Phoenix protocol) using existing OkHttpClient.
 * Automatically subscribes to postgres_changes on live tables, sends heartbeats, and reconnects
 * with exponential backoff on transient failures.
 */
class SupabaseRealtimeManager(
    private val cloudClient: SupabaseCloudClient,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _events = MutableSharedFlow<RealtimeChangeEvent>(extraBufferCapacity = 64)
    val events: SharedFlow<RealtimeChangeEvent> = _events.asSharedFlow()

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private var activeSocket: WebSocket? = null
    private var heartbeatJob: Job? = null
    private var reconnectJob: Job? = null
    private var started = false
    private var retryAttempt = 0
    @Volatile
    private var subscribedDeviceId: String = ""
    private val refCounter = AtomicInteger(1)

    @Synchronized
    fun setUserDeviceId(deviceId: String?) {
        val clean = deviceId?.trim().orEmpty()
        if (clean == subscribedDeviceId) return
        subscribedDeviceId = clean
        if (started && cloudClient.isConfigured) {
            reconnectNow()
        }
    }

    @Synchronized
    fun start() {
        if (!cloudClient.isConfigured) return
        if (started && activeSocket != null) return
        started = true
        connectInternal()
    }

    @Synchronized
    fun stop() {
        started = false
        heartbeatJob?.cancel()
        heartbeatJob = null
        reconnectJob?.cancel()
        reconnectJob = null
        activeSocket?.close(1000, "App stopped")
        activeSocket = null
        _isConnected.value = false
    }

    @Synchronized
    fun reconnectNow() {
        if (!cloudClient.isConfigured) return
        retryAttempt = 0
        reconnectJob?.cancel()
        activeSocket?.cancel()
        activeSocket = null
        started = true
        connectInternal()
    }

    @Synchronized
    private fun connectInternal() {
        if (!started || !cloudClient.isConfigured) return
        heartbeatJob?.cancel()
        activeSocket?.cancel()

        val ws = cloudClient.openRealtimeWebSocket(
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    if (webSocket !== activeSocket) return
                    retryAttempt = 0
                    _isConnected.value = true
                    sendJoinFrame(webSocket)
                    startHeartbeat(webSocket)
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    handleIncomingFrame(text)
                }

                override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                    if (webSocket === activeSocket) {
                        _isConnected.value = false
                    }
                    webSocket.close(1000, null)
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    if (webSocket === activeSocket) {
                        _isConnected.value = false
                        activeSocket = null
                        heartbeatJob?.cancel()
                        scheduleReconnect()
                    }
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    if (t is javax.net.ssl.SSLPeerUnverifiedException || t.cause is javax.net.ssl.SSLPeerUnverifiedException) {
                        SupabaseCloudClient.notifySslPinningError()
                    }
                    if (webSocket === activeSocket) {
                        _isConnected.value = false
                        activeSocket = null
                        heartbeatJob?.cancel()
                        scheduleReconnect()
                    }
                }
            },
        )
        activeSocket = ws
        if (ws == null) {
            scheduleReconnect()
        }
    }

    private fun sendJoinFrame(webSocket: WebSocket) {
        val generalTables = listOf(
            "products",
            "product_comments",
            "feed_posts",
            "feed_comments",
            "user_connections",
            "conversations",
            "messages",
            "app_settings",
        )
        val pgChanges = JSONArray().apply {
            generalTables.forEach { tbl ->
                put(
                    JSONObject().apply {
                        put("event", "*")
                        put("schema", "public")
                        put("table", tbl)
                    },
                )
            }
            val currentDev = subscribedDeviceId
            if (currentDev.isNotBlank()) {
                put(
                    JSONObject().apply {
                        put("event", "*")
                        put("schema", "public")
                        put("table", "app_notifications")
                        put("filter", "device_id=eq.$currentDev")
                    },
                )
            }
            put(
                JSONObject().apply {
                    put("event", "*")
                    put("schema", "public")
                    put("table", "app_notifications")
                    put("filter", "device_id=eq.ALL_SELLERS")
                },
            )
        }
        val config = JSONObject().apply {
            put("broadcast", JSONObject().put("self", false))
            put("presence", JSONObject().put("key", ""))
            put("postgres_changes", pgChanges)
        }
        val payload = JSONObject().apply {
            put("config", config)
            cloudClient.anonKeyForRealtime().takeIf { it.isNotBlank() }?.let { token ->
                put("access_token", token)
            }
        }
        val frame = JSONObject().apply {
            put("topic", "realtime:public")
            put("event", "phx_join")
            put("payload", payload)
            put("ref", refCounter.getAndIncrement().toString())
        }
        webSocket.send(frame.toString())
    }

    private fun startHeartbeat(webSocket: WebSocket) {
        heartbeatJob?.cancel()
        heartbeatJob = scope.launch {
            while (isActive && activeSocket === webSocket) {
                delay(25_000L)
                val hb = JSONObject().apply {
                    put("topic", "phoenix")
                    put("event", "heartbeat")
                    put("payload", JSONObject())
                    put("ref", "hb_${refCounter.getAndIncrement()}")
                }
                val ok = runCatching { webSocket.send(hb.toString()) }.getOrDefault(false)
                if (!ok) break
            }
        }
    }

    private fun scheduleReconnect() {
        if (!started) return
        if (reconnectJob?.isActive == true) return
        val delayMs = when (retryAttempt) {
            0 -> 2_000L
            1 -> 4_000L
            2 -> 8_000L
            3 -> 15_000L
            else -> 30_000L
        }
        retryAttempt = (retryAttempt + 1).coerceAtMost(5)
        reconnectJob = scope.launch {
            delay(delayMs)
            reconnectJob = null
            if (started && activeSocket == null) {
                connectInternal()
            }
        }
    }

    internal fun handleIncomingFrame(rawText: String) {
        val parsed = parseRealtimeFrame(rawText) ?: return
        _events.tryEmit(parsed)
    }

    companion object {
        internal fun parseRealtimeFrame(rawText: String): RealtimeChangeEvent? {
            if (rawText.isBlank()) return null
            val root = runCatching { JSONObject(rawText) }.getOrNull() ?: return null
            val event = root.optString("event")
            val payload = root.optJSONObject("payload") ?: return null

            val (tableName, eventType, recordObj) = when (event) {
                "postgres_changes" -> {
                    val data = payload.optJSONObject("data") ?: return null
                    val tbl = data.optString("table")
                    val type = data.optString("type", "UPDATE")
                    val rec = data.optJSONObject("record") ?: data.optJSONObject("old_record")
                    Triple(tbl, type, rec)
                }
                "INSERT", "UPDATE", "DELETE" -> {
                    val tbl = payload.optString("table")
                    val rec = payload.optJSONObject("record") ?: payload.optJSONObject("old_record")
                    Triple(tbl, event, rec)
                }
                else -> return null
            }

            val table = RealtimeTable.fromTableName(tableName)
            if (table == RealtimeTable.UNKNOWN) return null

            val notifEntity = if (table == RealtimeTable.APP_NOTIFICATIONS &&
                recordObj != null &&
                !eventType.equals("DELETE", ignoreCase = true)
            ) {
                val id = recordObj.optString("id").takeIf { it.isNotBlank() && it != "null" }
                val title = recordObj.optString("title").takeIf { it.isNotBlank() && it != "null" }
                if (id != null && title != null) {
                    val rawTarget = recordObj.optString("target_product_id").takeIf { it.isNotBlank() && it != "null" }
                    val rawProdId = recordObj.optString("product_id").takeIf { it.isNotBlank() && it != "null" }
                    val rawFeedPostId = recordObj.optString("feed_post_id").takeIf { it.isNotBlank() && it != "null" }
                    val resolvedTarget = rawTarget
                        ?: rawFeedPostId?.let { "SOCIAL:COMUNIDADE:$it" }
                        ?: rawProdId
                    AppNotificationEntity(
                        id = id,
                        title = title,
                        message = recordObj.optString("message"),
                        category = recordObj.optString("category", "SYSTEM"),
                        targetProductId = resolvedTarget,
                        openComments = recordObj.optBoolean("open_comments", false),
                        suggestedTitle = recordObj.optString("suggested_title").takeIf { it.isNotBlank() && it != "null" },
                        isRead = recordObj.optBoolean("is_read", false),
                        createdAt = recordObj.optLong("created_at", System.currentTimeMillis()),
                        productId = rawProdId,
                        feedPostId = rawFeedPostId,
                    )
                } else {
                    null
                }
            } else {
                null
            }

            val appSettingsEntity = if (table == RealtimeTable.APP_SETTINGS &&
                recordObj != null &&
                !eventType.equals("DELETE", ignoreCase = true)
            ) {
                AppSettingsInfo(
                    forceUpdate = recordObj.optBoolean("force_update", false),
                    downloadUrl = recordObj.optString("download_url")
                        .trim()
                        .takeIf { it.startsWith("http://") || it.startsWith("https://") }
                        ?: "https://bit.ly/KonexaoOficial",
                    updatedAt = recordObj.optLong("updated_at", System.currentTimeMillis()),
                )
            } else {
                null
            }

            return RealtimeChangeEvent(
                table = table,
                eventType = eventType,
                recordId = recordObj?.optString("id").orEmpty(),
                postId = recordObj?.optString("post_id").orEmpty().ifBlank { recordObj?.optString("feed_post_id").orEmpty() },
                productId = recordObj?.optString("product_id").orEmpty(),
                conversationId = recordObj?.optString("conversation_id").orEmpty(),
                deviceId = recordObj?.optString("device_id").orEmpty(),
                notificationRecord = notifEntity,
                appSettingsRecord = appSettingsEntity,
            )
        }
    }
}
