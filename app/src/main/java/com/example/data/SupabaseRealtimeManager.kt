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
 * Subscribes to postgres_changes on public tables and Realtime Broadcast channels for
 * RLS-closed tables (conversations/messages & app_notifications), sends heartbeats, and
 * reconnects with exponential backoff on transient failures.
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
    @Volatile
    private var subscribedConversationIds: Set<String> = emptySet()
    private val joinedBroadcastTopics = mutableSetOf<String>()
    private val refCounter = AtomicInteger(1)

    @Synchronized
    fun setUserDeviceId(deviceId: String?) {
        val clean = deviceId?.trim().orEmpty()
        if (clean == subscribedDeviceId) return
        subscribedDeviceId = clean
        val ws = activeSocket
        if (started && ws != null && _isConnected.value) {
            syncBroadcastSubscriptionsLocked(ws)
        } else if (started && cloudClient.isConfigured && ws == null) {
            reconnectNow()
        }
    }

    @Synchronized
    fun setConversationIds(conversationIds: Collection<String>) {
        val next = conversationIds.asSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .take(MAX_CONVERSATION_CHANNELS)
            .toSet()
        if (next == subscribedConversationIds) return
        subscribedConversationIds = next
        val ws = activeSocket
        if (started && ws != null && _isConnected.value) {
            syncBroadcastSubscriptionsLocked(ws)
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
        joinedBroadcastTopics.clear()
        activeSocket?.close(1000, "App stopped")
        activeSocket = null
        _isConnected.value = false
    }

    @Synchronized
    fun reconnectNow() {
        if (!cloudClient.isConfigured) return
        retryAttempt = 0
        reconnectJob?.cancel()
        joinedBroadcastTopics.clear()
        activeSocket?.cancel()
        activeSocket = null
        started = true
        connectInternal()
    }

    @Synchronized
    private fun connectInternal() {
        if (!started || !cloudClient.isConfigured) return
        heartbeatJob?.cancel()
        joinedBroadcastTopics.clear()
        activeSocket?.cancel()

        val ws = cloudClient.openRealtimeWebSocket(
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    onSocketOpened(webSocket)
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
                    onSocketDisconnected(webSocket)
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    if (t is javax.net.ssl.SSLPeerUnverifiedException || t.cause is javax.net.ssl.SSLPeerUnverifiedException) {
                        SupabaseCloudClient.notifySslPinningError()
                    }
                    onSocketDisconnected(webSocket)
                }
            },
        )
        activeSocket = ws
        if (ws == null) {
            scheduleReconnect()
        }
    }

    @Synchronized
    private fun onSocketOpened(webSocket: WebSocket) {
        if (webSocket !== activeSocket) return
        retryAttempt = 0
        joinedBroadcastTopics.clear()
        _isConnected.value = true
        sendPublicPostgresJoinFrame(webSocket)
        syncBroadcastSubscriptionsLocked(webSocket)
        startHeartbeat(webSocket)
    }

    @Synchronized
    private fun onSocketDisconnected(webSocket: WebSocket) {
        if (webSocket === activeSocket) {
            _isConnected.value = false
            activeSocket = null
            joinedBroadcastTopics.clear()
            heartbeatJob?.cancel()
            scheduleReconnect()
        }
    }

    private fun sendPublicPostgresJoinFrame(webSocket: WebSocket) {
        val publicTables = listOf(
            "products",
            "product_comments",
            "feed_posts",
            "feed_comments",
            "user_connections",
            "app_settings",
        )
        val pgChanges = JSONArray().apply {
            publicTables.forEach { tbl ->
                put(
                    JSONObject().apply {
                        put("event", "*")
                        put("schema", "public")
                        put("table", tbl)
                    },
                )
            }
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
        runCatching { webSocket.send(frame.toString()) }
    }

    private fun desiredBroadcastTopicsLocked(): Set<String> = linkedSetOf<String>().apply {
        add("realtime:notifications:ALL_SELLERS")
        val currentDev = subscribedDeviceId
        if (currentDev.isNotBlank()) {
            add("realtime:notifications:$currentDev")
            add("realtime:user_chat:$currentDev")
        }
        subscribedConversationIds.forEach { convId ->
            if (convId.isNotBlank()) {
                add("realtime:conversation:$convId")
            }
        }
    }

    private fun syncBroadcastSubscriptionsLocked(webSocket: WebSocket) {
        val desired = desiredBroadcastTopicsLocked()
        val toLeave = joinedBroadcastTopics.filterNot { it in desired }
        val toJoin = desired.filterNot { it in joinedBroadcastTopics }

        toLeave.forEach { topic ->
            if (sendLeaveTopic(webSocket, topic)) {
                joinedBroadcastTopics.remove(topic)
            }
        }
        toJoin.forEach { topic ->
            if (sendBroadcastJoin(webSocket, topic)) {
                joinedBroadcastTopics.add(topic)
            }
        }
    }

    private fun sendBroadcastJoin(webSocket: WebSocket, topic: String): Boolean {
        val config = JSONObject().apply {
            put(
                "broadcast",
                JSONObject().apply {
                    put("self", false)
                    put("ack", false)
                },
            )
            put("presence", JSONObject().put("key", ""))
        }
        val payload = JSONObject().apply {
            put("config", config)
            cloudClient.anonKeyForRealtime().takeIf { it.isNotBlank() }?.let { token ->
                put("access_token", token)
            }
        }
        val frame = JSONObject().apply {
            put("topic", topic)
            put("event", "phx_join")
            put("payload", payload)
            put("ref", refCounter.getAndIncrement().toString())
        }
        return runCatching { webSocket.send(frame.toString()) }.getOrDefault(false)
    }

    private fun sendLeaveTopic(webSocket: WebSocket, topic: String): Boolean {
        val frame = JSONObject().apply {
            put("topic", topic)
            put("event", "phx_leave")
            put("payload", JSONObject())
            put("ref", refCounter.getAndIncrement().toString())
        }
        return runCatching { webSocket.send(frame.toString()) }.getOrDefault(false)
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
        private const val MAX_CONVERSATION_CHANNELS = 30

        internal fun parseRealtimeFrame(rawText: String): RealtimeChangeEvent? {
            if (rawText.isBlank()) return null
            val root = runCatching { JSONObject(rawText) }.getOrNull() ?: return null
            val event = root.optString("event")
            val topic = root.optString("topic")
            val payload = root.optJSONObject("payload") ?: return null

            val (tableName, eventType, recordObj) = when (event) {
                "postgres_changes" -> {
                    val data = payload.optJSONObject("data") ?: return null
                    val tbl = data.optString("table")
                    val type = data.optString("type", "UPDATE")
                    val rec = data.optJSONObject("record") ?: data.optJSONObject("old_record")
                    Triple(tbl, type, rec)
                }
                "broadcast" -> {
                    val inner = payload.optJSONObject("payload") ?: payload
                    val tbl = inner.optString("table")
                        .ifBlank { payload.optString("table") }
                        .ifBlank {
                            when {
                                topic.startsWith("realtime:conversation:") ||
                                    topic.startsWith("realtime:user_chat:") -> "messages"
                                topic.startsWith("realtime:notifications:") -> "app_notifications"
                                else -> ""
                            }
                        }
                    val type = inner.optString("operation")
                        .ifBlank { inner.optString("type") }
                        .ifBlank { payload.optString("event") }
                        .ifBlank { "INSERT" }
                    val rec = inner.optJSONObject("record")
                        ?: inner.optJSONObject("new")
                        ?: inner.optJSONObject("old_record")
                        ?: payload.optJSONObject("record")
                        ?: inner.takeIf { it.has("id") || it.has("conversation_id") || it.has("device_id") }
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
                        .takeIf { it.startsWith("https://", ignoreCase = true) }
                        ?: "https://bit.ly/KonexaoOficial",
                    minVersionCode = recordObj.optInt("min_version_code", 0).coerceAtLeast(0),
                    inAppUpdateEnabled = if (recordObj.has("in_app_update_enabled") && !recordObj.isNull("in_app_update_enabled")) {
                        recordObj.optBoolean("in_app_update_enabled", true)
                    } else {
                        true
                    },
                    updatedAt = recordObj.optLong("updated_at", System.currentTimeMillis()),
                )
            } else {
                null
            }

            val resolvedConversationId = recordObj?.optString("conversation_id").orEmpty().ifBlank {
                if (topic.startsWith("realtime:conversation:")) topic.removePrefix("realtime:conversation:") else ""
            }
            val resolvedDeviceId = recordObj?.optString("device_id").orEmpty().ifBlank {
                if (topic.startsWith("realtime:notifications:")) topic.removePrefix("realtime:notifications:") else ""
            }

            return RealtimeChangeEvent(
                table = table,
                eventType = eventType,
                recordId = recordObj?.optString("id").orEmpty(),
                postId = recordObj?.optString("post_id").orEmpty().ifBlank { recordObj?.optString("feed_post_id").orEmpty() },
                productId = recordObj?.optString("product_id").orEmpty(),
                conversationId = resolvedConversationId,
                deviceId = resolvedDeviceId,
                notificationRecord = notifEntity,
                appSettingsRecord = appSettingsEntity,
            )
        }
    }
}
