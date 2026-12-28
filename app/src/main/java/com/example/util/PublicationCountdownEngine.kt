package com.example.util

import com.example.data.ProductEntity
import com.example.data.SocialFeedPostEntity
import com.example.i18n.AppI18n

enum class PublicationKind {
    MARKET_AD,
    USER_SOCIAL_POST,
    AGENT_SEED_POST,
    SPONSORED_BOOST,
}

enum class ExpirationAction {
    DEACTIVATE_AND_GRACE_KEEP,
    DEACTIVATE_SPONSOR_ONLY,
    DELETE_IMMEDIATELY,
}

data class CountdownSnapshot(
    val kind: PublicationKind,
    val expiresAtMs: Long,
    val remainingMillis: Long,
    val isExpired: Boolean,
    val formattedRemaining: String,
    val onExpireAction: ExpirationAction,
)

/**
 * Algoritmo central de contagem regressiva e ciclo de vida para TODOS os tipos de publicação:
 * - Anúncios do Mercado (48h padrão ou dias patrocinados -> oculta da vitrine e dá 24h ao dono para republicar antes de eliminar)
 * - Publicações de Comunidade e Mundo de utilizadores (48h padrão ou dias patrocinados -> oculta do feed e dá 24h ao dono para republicar antes de eliminar)
 * - Publicações dos Agentes IA (24h exatas -> elimina imediatamente ao zerar)
 * - Destaques / Patrocínios (sponsoredUntil -> desativa destaque mantendo publicação ativa se válida)
 */
object PublicationCountdownEngine {
    const val OWNER_REPUBLISH_GRACE_AFTER_EXPIRY_MS: Long = 24L * 3_600_000L
    const val MARKET_OWNER_GRACE_AFTER_EXPIRY_MS: Long = OWNER_REPUBLISH_GRACE_AFTER_EXPIRY_MS
    const val MIN_WATCHDOG_DELAY_MS: Long = 15_000L
    const val DEFAULT_WATCHDOG_DELAY_MS: Long = 60_000L
    const val MAX_WATCHDOG_DELAY_MS: Long = 300_000L

    fun formatDuration(remainingMs: Long): String {
        if (remainingMs <= 0L) return AppI18n.get("Expirado")
        val totalSeconds = remainingMs / 1_000L
        val days = totalSeconds / 86_400L
        val hours = (totalSeconds % 86_400L) / 3_600L
        val minutes = (totalSeconds % 3_600L) / 60L
        val seconds = totalSeconds % 60L
        return when {
            days > 0L -> "${days}d ${hours}h"
            hours > 0L -> "${hours}h ${minutes}m"
            minutes > 0L -> "${minutes}m ${seconds}s"
            else -> "${seconds.coerceAtLeast(1L)}s"
        }
    }

    fun evaluateProduct(product: ProductEntity, now: Long = System.currentTimeMillis()): CountdownSnapshot {
        val remaining = (product.expiresAt - now).coerceAtLeast(0L)
        return CountdownSnapshot(
            kind = PublicationKind.MARKET_AD,
            expiresAtMs = product.expiresAt,
            remainingMillis = remaining,
            isExpired = remaining <= 0L,
            formattedRemaining = formatDuration(remaining),
            onExpireAction = ExpirationAction.DEACTIVATE_AND_GRACE_KEEP,
        )
    }

    fun evaluateProductSponsor(product: ProductEntity, now: Long = System.currentTimeMillis()): CountdownSnapshot? {
        if (!product.isFeatured || product.sponsoredUntil <= 0L) return null
        val remaining = (product.sponsoredUntil - now).coerceAtLeast(0L)
        return CountdownSnapshot(
            kind = PublicationKind.SPONSORED_BOOST,
            expiresAtMs = product.sponsoredUntil,
            remainingMillis = remaining,
            isExpired = remaining <= 0L,
            formattedRemaining = formatDuration(remaining),
            onExpireAction = ExpirationAction.DEACTIVATE_SPONSOR_ONLY,
        )
    }

    fun evaluateSocialPost(post: SocialFeedPostEntity, now: Long = System.currentTimeMillis()): CountdownSnapshot {
        val kind = if (post.isSeed) PublicationKind.AGENT_SEED_POST else PublicationKind.USER_SOCIAL_POST
        val onExpire = if (post.isSeed) ExpirationAction.DELETE_IMMEDIATELY else ExpirationAction.DEACTIVATE_AND_GRACE_KEEP
        if (post.expiresAt <= 0L) {
            return CountdownSnapshot(
                kind = kind,
                expiresAtMs = 0L,
                remainingMillis = Long.MAX_VALUE,
                isExpired = false,
                formattedRemaining = AppI18n.get("Ativo"),
                onExpireAction = onExpire,
            )
        }
        val remaining = (post.expiresAt - now).coerceAtLeast(0L)
        return CountdownSnapshot(
            kind = kind,
            expiresAtMs = post.expiresAt,
            remainingMillis = remaining,
            isExpired = remaining <= 0L,
            formattedRemaining = formatDuration(remaining),
            onExpireAction = onExpire,
        )
    }

    fun evaluateSocialSponsor(post: SocialFeedPostEntity, now: Long = System.currentTimeMillis()): CountdownSnapshot? {
        if (!post.isFeatured || post.sponsoredUntil <= 0L) return null
        val remaining = (post.sponsoredUntil - now).coerceAtLeast(0L)
        return CountdownSnapshot(
            kind = PublicationKind.SPONSORED_BOOST,
            expiresAtMs = post.sponsoredUntil,
            remainingMillis = remaining,
            isExpired = remaining <= 0L,
            formattedRemaining = formatDuration(remaining),
            onExpireAction = ExpirationAction.DEACTIVATE_SPONSOR_ONLY,
        )
    }

    /**
     * Calcula quanto tempo falta até a próxima expiração (publicação ou patrocínio)
     * para acordar o ciclo de limpeza sem desperdício de bateria.
     */
    fun computeNextWakeDelayMs(
        products: List<ProductEntity>,
        socialPosts: List<SocialFeedPostEntity>,
        now: Long = System.currentTimeMillis(),
    ): Long {
        var soonestDelta = Long.MAX_VALUE

        for (p in products) {
            if (p.expiresAt > now) {
                soonestDelta = minOf(soonestDelta, p.expiresAt - now)
            }
            if (p.isFeatured && p.sponsoredUntil > now) {
                soonestDelta = minOf(soonestDelta, p.sponsoredUntil - now)
            }
        }
        for (post in socialPosts) {
            if (post.expiresAt > now) {
                soonestDelta = minOf(soonestDelta, post.expiresAt - now)
            }
            if (post.isFeatured && post.sponsoredUntil > now) {
                soonestDelta = minOf(soonestDelta, post.sponsoredUntil - now)
            }
        }

        return when {
            soonestDelta == Long.MAX_VALUE -> DEFAULT_WATCHDOG_DELAY_MS
            soonestDelta <= MIN_WATCHDOG_DELAY_MS -> MIN_WATCHDOG_DELAY_MS
            soonestDelta > MAX_WATCHDOG_DELAY_MS -> DEFAULT_WATCHDOG_DELAY_MS
            else -> soonestDelta + 250L
        }
    }
}
