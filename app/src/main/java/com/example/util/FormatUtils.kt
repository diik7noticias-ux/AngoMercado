package com.example.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FormatUtils {
    private val angolaLocale = Locale.Builder().setLanguage("pt").setRegion("AO").build()

    fun formatPrice(priceKwanza: Long, priceOnRequest: Boolean, isNegotiable: Boolean = false): String {
        if (priceOnRequest || priceKwanza <= 0L) {
            return if (isNegotiable) "A combinar (Negociável)" else "Sob consulta"
        }
        val symbols = DecimalFormatSymbols(angolaLocale).apply {
            groupingSeparator = ' '
        }
        val formatter = DecimalFormat("#,###", symbols)
        val formatted = "${formatter.format(priceKwanza)} Kz"
        return if (isNegotiable) "$formatted • Negociável" else formatted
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

    fun formatDate(timestamp: Long): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy • HH:mm", angolaLocale)
        return sdf.format(Date(timestamp))
    }

    fun formatTime(timestamp: Long): String {
        val sdf = SimpleDateFormat("HH:mm", angolaLocale)
        return sdf.format(Date(timestamp))
    }

    fun formatPublicationDateTime(
        timestamp: Long,
        now: Long = System.currentTimeMillis(),
        timeZone: java.util.TimeZone = java.util.TimeZone.getDefault(),
    ): String {
        val timeFmt = SimpleDateFormat("HH:mm", angolaLocale).apply { this.timeZone = timeZone }
        val timeStr = timeFmt.format(Date(timestamp))

        val targetCal = java.util.Calendar.getInstance(timeZone).apply { timeInMillis = timestamp }
        val todayCal = java.util.Calendar.getInstance(timeZone).apply { timeInMillis = now }
        if (targetCal.get(java.util.Calendar.YEAR) == todayCal.get(java.util.Calendar.YEAR) &&
            targetCal.get(java.util.Calendar.DAY_OF_YEAR) == todayCal.get(java.util.Calendar.DAY_OF_YEAR)
        ) {
            return "hoje $timeStr"
        }

        val yesterdayCal = java.util.Calendar.getInstance(timeZone).apply {
            timeInMillis = now
            add(java.util.Calendar.DAY_OF_YEAR, -1)
        }
        if (targetCal.get(java.util.Calendar.YEAR) == yesterdayCal.get(java.util.Calendar.YEAR) &&
            targetCal.get(java.util.Calendar.DAY_OF_YEAR) == yesterdayCal.get(java.util.Calendar.DAY_OF_YEAR)
        ) {
            return "ontem $timeStr"
        }

        val fullFmt = SimpleDateFormat("dd/MM/yyyy HH:mm", angolaLocale).apply { this.timeZone = timeZone }
        return fullFmt.format(Date(timestamp))
    }

    fun formatRelativeTime(timestamp: Long): String {
        val diffMs = (System.currentTimeMillis() - timestamp).coerceAtLeast(0L)
        val minutes = diffMs / 60_000L
        val hours = minutes / 60L
        val days = hours / 24L
        return when {
            minutes < 1L -> "Agora"
            minutes < 60L -> "${minutes}m"
            hours < 24L -> "${hours}h"
            days < 7L -> "${days}d"
            else -> SimpleDateFormat("dd/MM/yyyy", angolaLocale).format(Date(timestamp))
        }
    }
}
