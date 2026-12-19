package com.example.util

import android.content.Context
import android.content.SharedPreferences
import com.example.data.AppNotificationEntity
import org.json.JSONArray

/**
 * Persiste localmente os IDs de notificações lidas, eliminadas/limpas e termos de procura
 * gerados pelo próprio dispositivo, impedindo que a sincronização com o Supabase ou ciclos
 * periódicos voltem a recriar alertas já tratados pelo utilizador.
 */
class NotificationStateStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @Synchronized
    fun markRead(ids: Collection<String>) {
        if (ids.isEmpty()) return
        val current = readSet(KEY_READ_IDS)
        ids.map { it.trim() }.filter { it.isNotBlank() }.forEach { current.add(it) }
        writeSet(KEY_READ_IDS, current)
    }

    @Synchronized
    fun isRead(id: String): Boolean {
        val clean = id.trim()
        if (clean.isBlank()) return false
        return clean in readSet(KEY_READ_IDS)
    }

    @Synchronized
    fun markDismissed(notifications: Collection<AppNotificationEntity>) {
        if (notifications.isEmpty()) return
        val dismissed = readSet(KEY_DISMISSED_IDS)
        notifications.forEach { n ->
            collectDismissKeys(n).forEach { dismissed.add(it) }
        }
        writeSet(KEY_DISMISSED_IDS, dismissed)
    }

    @Synchronized
    fun isDismissed(notif: AppNotificationEntity): Boolean {
        val dismissed = readSet(KEY_DISMISSED_IDS)
        return collectDismissKeys(notif).any { it in dismissed }
    }

    @Synchronized
    fun isConnectionTargetDismissed(
        itemId: String,
        targetProductId: String,
        prefix: String,
    ): Boolean {
        val dismissed = readSet(KEY_DISMISSED_IDS)
        val cleanItem = itemId.trim()
        val cleanTarget = targetProductId.trim()
        if (cleanItem.isNotBlank() && "$prefix$cleanItem" in dismissed) return true
        if (cleanTarget.isNotBlank() && "conn_target:$cleanTarget" in dismissed) return true
        return false
    }

    @Synchronized
    fun markSelfDemand(term: String) {
        val norm = term.trim().lowercase()
        if (norm.isBlank()) return
        val current = readSet(KEY_SELF_DEMAND_TERMS)
        current.add(norm)
        writeSet(KEY_SELF_DEMAND_TERMS, current)
    }

    @Synchronized
    fun isSelfDemand(term: String?): Boolean {
        val norm = term?.trim()?.lowercase().orEmpty()
        if (norm.isBlank()) return false
        return norm in readSet(KEY_SELF_DEMAND_TERMS)
    }

    @Synchronized
    fun isMessageNotified(messageId: String): Boolean {
        val clean = messageId.trim()
        if (clean.isBlank()) return true
        return clean in readSet(KEY_NOTIFIED_MSG_IDS)
    }

    @Synchronized
    fun markMessageNotified(messageId: String) {
        val clean = messageId.trim()
        if (clean.isBlank()) return
        val current = readSet(KEY_NOTIFIED_MSG_IDS)
        current.add(clean)
        writeSet(KEY_NOTIFIED_MSG_IDS, current)
    }

    private fun collectDismissKeys(n: AppNotificationEntity): Set<String> {
        val keys = linkedSetOf<String>()
        val cleanId = n.id.trim()
        if (cleanId.isNotBlank()) keys.add(cleanId)

        if (n.category == "CONNECTION_POST") {
            n.resolveFeedPostId()?.let { keys.add("conn_post_$it") }
            n.resolveProductId()?.let { keys.add("conn_prod_$it") }
            n.targetProductId?.trim()?.takeIf { it.isNotBlank() }?.let {
                keys.add("conn_target:$it")
            }
            if (cleanId.startsWith("conn_post_")) {
                val base = cleanId.removePrefix("conn_post_").substringBeforeLast("_AGO-").trim()
                if (base.isNotBlank()) keys.add("conn_post_$base")
            } else if (cleanId.startsWith("conn_prod_")) {
                val base = cleanId.removePrefix("conn_prod_").substringBeforeLast("_AGO-").trim()
                if (base.isNotBlank()) keys.add("conn_prod_$base")
            }
        }
        return keys
    }

    private fun readSet(key: String): LinkedHashSet<String> {
        val raw = prefs.getString(key, null) ?: return linkedSetOf()
        val result = linkedSetOf<String>()
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val v = arr.optString(i).trim()
                if (v.isNotBlank()) result.add(v)
            }
        }
        return result
    }

    private fun writeSet(key: String, set: LinkedHashSet<String>) {
        val trimmed = if (set.size > MAX_ENTRIES) {
            set.toList().takeLast(MAX_ENTRIES)
        } else {
            set.toList()
        }
        val arr = JSONArray()
        trimmed.forEach { arr.put(it) }
        prefs.edit().putString(key, arr.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "konexao_notif_state_v1"
        private const val KEY_READ_IDS = "read_ids"
        private const val KEY_DISMISSED_IDS = "dismissed_ids"
        private const val KEY_SELF_DEMAND_TERMS = "self_demand_terms"
        private const val KEY_NOTIFIED_MSG_IDS = "notified_msg_ids"
        private const val MAX_ENTRIES = 600
    }
}
