package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

object ProductPostMode {
    const val SELL = "SELL"
    const val WANTED = "WANTED"
}

object SponsorScope {
    const val LOCAL = "LOCAL"
    const val NATIONAL = "NATIONAL"
}

object ReactionEmojis {
    val all: List<String> = listOf("❤️", "🔥", "👍", "😂", "😮", "😢")
}

enum class ProductMediaType(val raw: String) {
    PHOTOS("PHOTOS"),
    VIDEO("VIDEO"),
    AUDIO("AUDIO"),
    MUSIC("MUSIC"),
    DOCUMENT("DOCUMENT"),
    FILE("FILE");

    companion object {
        fun fromRaw(value: String): ProductMediaType =
            entries.firstOrNull { it.raw == value } ?: PHOTOS
    }
}

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String = "",
    val priceKwanza: Long = 0L,
    val priceOnRequest: Boolean = false,
    val isNegotiable: Boolean = false,
    val postMode: String = ProductPostMode.SELL,
    val category: String = "Outros",
    val location: String = "Luanda",
    val sellerName: String = "",
    val sellerContact: String = "",
    val alternativeContact: String = "",
    val sellerAvatarPath: String = "",
    val sellerVerified: Boolean = false,
    val accountType: String = AccountType.STORE,
    val originProvince: String = "Luanda",
    val originMunicipality: String = "Luanda",
    val targetProvince: String = "Luanda",
    val targetMunicipality: String = "Luanda",
    val isFeatured: Boolean = false,
    val sponsoredUntil: Long = 0L,
    val sponsorScope: String = SponsorScope.LOCAL,
    val mediaType: String = ProductMediaType.PHOTOS.raw,
    val mediaPathsJson: String = "[]",
    val thumbnailPath: String = "",
    val videoDurationMs: Long = 0L,
    val totalMediaBytes: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
    val expiresAt: Long = createdAt + (48 * 60 * 60 * 1000L),
    val likesCount: Int = 0,
    val userLiked: Boolean = false,
    val firesCount: Int = 0,
    val userFired: Boolean = false,
    val commentsCount: Int = 0,
    val userCommented: Boolean = false,
    val viewsCount: Int = 0,
    val regionReachJson: String = "{}",
    val authorConnectionsCount: Int = 0,
    val reactionsJson: String = "{}",
    val userReactionEmoji: String = "",
) {
    fun isWantedRequest(): Boolean = postMode == ProductPostMode.WANTED

    fun isStoreAuthor(): Boolean = accountType == AccountType.STORE

    fun mediaTypeEnum(): ProductMediaType = ProductMediaType.fromRaw(mediaType)

    fun mediaFilenames(): List<String> = decodeStringListJson(mediaPathsJson)

    fun isExpired(now: Long = System.currentTimeMillis()): Boolean = now >= expiresAt

    fun remainingMillis(now: Long = System.currentTimeMillis()): Long =
        (expiresAt - now).coerceAtLeast(0L)

    fun remainingHours(now: Long = System.currentTimeMillis()): Int {
        val diff = expiresAt - now
        return if (diff <= 0L) 0 else ((diff / (60 * 60 * 1000L)).toInt().coerceAtLeast(1))
    }

    fun remainingFormatted(now: Long = System.currentTimeMillis()): String =
        com.example.util.PublicationCountdownEngine.formatDuration(remainingMillis(now))

    fun isSponsorActive(now: Long = System.currentTimeMillis()): Boolean =
        isFeatured && (sponsoredUntil <= 0L || now < sponsoredUntil)

    fun remainingSponsorHours(now: Long = System.currentTimeMillis()): Int {
        if (!isFeatured || sponsoredUntil <= 0L) return 0
        val diff = sponsoredUntil - now
        return if (diff <= 0L) 0 else ((diff + 3_599_999L) / 3_600_000L).toInt().coerceAtLeast(1)
    }

    fun remainingSponsorFormatted(now: Long = System.currentTimeMillis()): String {
        if (!isFeatured || sponsoredUntil <= 0L) return "Inativo"
        return com.example.util.PublicationCountdownEngine.formatDuration((sponsoredUntil - now).coerceAtLeast(0L))
    }

    fun regionReachMap(): Map<String, Int> = decodeIntMapJson(regionReachJson)

    fun topReachRegions(): List<Pair<String, Int>> =
        regionReachMap()
            .entries
            .filter { it.key.isNotBlank() && it.value > 0 }
            .sortedByDescending { it.value }
            .map { it.key to it.value }

    fun effectiveReactionCounts(): Map<String, Int> {
        val raw = decodeIntMapJson(reactionsJson)
        val result = linkedMapOf<String, Int>()
        ReactionEmojis.all.forEach { emoji ->
            val base = raw[emoji] ?: 0
            val count = when (emoji) {
                "❤️" -> maxOf(base, likesCount)
                "🔥" -> maxOf(base, firesCount)
                else -> base
            }
            result[emoji] = count.coerceAtLeast(0)
        }
        return result
    }

    fun totalReactionsCount(): Int = effectiveReactionCounts().values.sum()

    fun effectiveUserReaction(): String = userReactionEmoji.ifBlank {
        when {
            userLiked -> "❤️"
            userFired -> "🔥"
            else -> ""
        }
    }

    companion object {
        fun encodeIntMapJson(map: Map<String, Int>): String {
            if (map.isEmpty()) return "{}"
            return map.entries
                .filter { it.key.isNotBlank() && it.value > 0 }
                .sortedByDescending { it.value }
                .joinToString(prefix = "{", postfix = "}", separator = ",") { (k, v) ->
                    val escaped = k.replace("\\", "\\\\").replace("\"", "\\\"")
                    "\"$escaped\":$v"
                }
        }

        fun decodeIntMapJson(raw: String): Map<String, Int> {
            val trimmed = raw.trim()
            if (!trimmed.startsWith("{") || !trimmed.endsWith("}")) return emptyMap()
            val inner = trimmed.substring(1, trimmed.length - 1).trim()
            if (inner.isEmpty()) return emptyMap()
            val result = linkedMapOf<String, Int>()
            val pairs = mutableListOf<String>()
            val current = StringBuilder()
            var inQuotes = false
            var escaping = false
            for (ch in inner) {
                when {
                    escaping -> {
                        current.append(ch)
                        escaping = false
                    }
                    ch == '\\' && inQuotes -> escaping = true
                    ch == '"' -> {
                        inQuotes = !inQuotes
                        current.append(ch)
                    }
                    ch == ',' && !inQuotes -> {
                        pairs.add(current.toString())
                        current.clear()
                    }
                    else -> current.append(ch)
                }
            }
            if (current.isNotEmpty()) pairs.add(current.toString())
            for (pair in pairs) {
                val colonIdx = pair.lastIndexOf(':')
                if (colonIdx <= 0) continue
                val keyPart = pair.substring(0, colonIdx).trim()
                val valPart = pair.substring(colonIdx + 1).trim()
                val cleanKey = keyPart.removeSurrounding("\"").replace("\\\"", "\"").replace("\\\\", "\\").trim()
                val intVal = valPart.toIntOrNull() ?: continue
                if (cleanKey.isNotEmpty() && intVal > 0) {
                    result[cleanKey] = intVal
                }
            }
            return result
        }

        fun encodeStringListJson(items: List<String>): String =
            items.joinToString(prefix = "[", postfix = "]", separator = ",") { item ->
                val escaped = item.replace("\\", "\\\\").replace("\"", "\\\"")
                "\"$escaped\""
            }

        fun decodeStringListJson(raw: String): List<String> {
            val trimmed = raw.trim()
            if (!trimmed.startsWith("[") || !trimmed.endsWith("]")) return emptyList()
            val inner = trimmed.substring(1, trimmed.length - 1).trim()
            if (inner.isEmpty()) return emptyList()
            val result = mutableListOf<String>()
            val current = StringBuilder()
            var inQuotes = false
            var escaping = false
            for (ch in inner) {
                when {
                    escaping -> {
                        current.append(ch)
                        escaping = false
                    }
                    ch == '\\' && inQuotes -> escaping = true
                    ch == '"' -> inQuotes = !inQuotes
                    ch == ',' && !inQuotes -> {
                        val value = current.toString().trim()
                        if (value.isNotEmpty()) result.add(value)
                        current.clear()
                    }
                    inQuotes -> current.append(ch)
                }
            }
            val tail = current.toString().trim()
            if (tail.isNotEmpty()) result.add(tail)
            return result
        }
    }
}

object ProductCategories {
    val all: List<String> = listOf(
        "Eletrónica",
        "Moda",
        "Casa",
        "Alimentação",
        "Serviços",
        "Veículos",
        "Outros",
    )
}
