package com.example.util

import com.example.i18n.AppI18n
import com.example.i18n.AppLanguage
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FormatUtils {
    private val angolaLocale = Locale.Builder().setLanguage("pt").setRegion("AO").build()

    fun formatPrice(
        priceKwanza: Long,
        priceOnRequest: Boolean,
        isNegotiable: Boolean = false,
        language: String = AppI18n.currentLanguage,
    ): String {
        if (priceOnRequest || priceKwanza <= 0L) {
            return if (isNegotiable) {
                AppI18n.get("A combinar (Negociável)", language)
            } else {
                AppI18n.get("Sob consulta", language)
            }
        }
        val symbols = DecimalFormatSymbols(angolaLocale).apply {
            groupingSeparator = ' '
        }
        val formatter = DecimalFormat("#,###", symbols)
        val formatted = "${formatter.format(priceKwanza)} Kz"
        return if (isNegotiable) {
            "$formatted • ${AppI18n.get("Negociável", language)}"
        } else {
            formatted
        }
    }

    fun formatDt(amount: Long): String {
        val symbols = DecimalFormatSymbols(angolaLocale).apply {
            groupingSeparator = ' '
        }
        val formatter = DecimalFormat("#,###", symbols)
        return "${formatter.format(amount)} DT"
    }

    fun formatKwanzas(amount: Long): String = formatDt(amount)

    fun formatBytes(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(Locale.US, "%.0f KB", kb)
        val mb = kb / 1024.0
        return String.format(Locale.US, "%.1f MB", mb)
    }

    fun formatDuration(durationMs: Long): String {
        if (durationMs <= 0L) return "0:00"
        val totalSeconds = (durationMs / 1000L).coerceAtLeast(1L)
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        return String.format(Locale.US, "%d:%02d", minutes, seconds)
    }

    fun formatDate(timestamp: Long, language: String = AppI18n.currentLanguage): String {
        val locale = AppLanguage.localeFor(language)
        val sdf = SimpleDateFormat("dd/MM/yyyy • HH:mm", locale)
        return sdf.format(Date(timestamp))
    }

    fun formatTime(timestamp: Long, language: String = AppI18n.currentLanguage): String {
        val locale = AppLanguage.localeFor(language)
        val sdf = SimpleDateFormat("HH:mm", locale)
        return sdf.format(Date(timestamp))
    }

    fun formatPublicationDateTime(
        timestamp: Long,
        now: Long = System.currentTimeMillis(),
        timeZone: java.util.TimeZone = java.util.TimeZone.getDefault(),
        language: String = AppI18n.currentLanguage,
    ): String {
        val locale = AppLanguage.localeFor(language)
        val timeFmt = SimpleDateFormat("HH:mm", locale).apply { this.timeZone = timeZone }
        val timeStr = timeFmt.format(Date(timestamp))

        val targetCal = java.util.Calendar.getInstance(timeZone).apply { timeInMillis = timestamp }
        val todayCal = java.util.Calendar.getInstance(timeZone).apply { timeInMillis = now }
        if (targetCal.get(java.util.Calendar.YEAR) == todayCal.get(java.util.Calendar.YEAR) &&
            targetCal.get(java.util.Calendar.DAY_OF_YEAR) == todayCal.get(java.util.Calendar.DAY_OF_YEAR)
        ) {
            return AppI18n.format("hoje %s", timeStr, lang = language)
        }

        val yesterdayCal = java.util.Calendar.getInstance(timeZone).apply {
            timeInMillis = now
            add(java.util.Calendar.DAY_OF_YEAR, -1)
        }
        if (targetCal.get(java.util.Calendar.YEAR) == yesterdayCal.get(java.util.Calendar.YEAR) &&
            targetCal.get(java.util.Calendar.DAY_OF_YEAR) == yesterdayCal.get(java.util.Calendar.DAY_OF_YEAR)
        ) {
            return AppI18n.format("ontem %s", timeStr, lang = language)
        }

        val fullFmt = SimpleDateFormat("dd/MM/yyyy HH:mm", locale).apply { this.timeZone = timeZone }
        return fullFmt.format(Date(timestamp))
    }

    fun formatRelativeTime(timestamp: Long, language: String = AppI18n.currentLanguage): String {
        val lang = AppLanguage.normalize(language)
        val diffMs = (System.currentTimeMillis() - timestamp).coerceAtLeast(0L)
        val minutes = diffMs / 60_000L
        val hours = minutes / 60L
        val days = hours / 24L
        return when {
            minutes < 1L -> AppI18n.get("Agora", lang)
            minutes < 60L -> "${minutes}m"
            hours < 24L -> "${hours}h"
            days < 7L -> if (lang == AppLanguage.FR) "${days}j" else "${days}d"
            else -> SimpleDateFormat("dd/MM/yyyy", AppLanguage.localeFor(lang)).format(Date(timestamp))
        }
    }

    /**
     * Formata o versionCode para exibição compacta no front-end,
     * mudando a versão principal a cada 100 builds (ex.: 53 -> "1.53", 100 -> "2.0", 105 -> "2.05").
     */
    fun formatDisplayVersion(versionCode: Int): String {
        if (versionCode <= 0) return "1.0"
        val major = 1 + (versionCode / 100)
        val minor = versionCode % 100
        return if (minor == 0) {
            "$major.0"
        } else {
            String.format(Locale.US, "%d.%02d", major, minor)
        }
    }
}
