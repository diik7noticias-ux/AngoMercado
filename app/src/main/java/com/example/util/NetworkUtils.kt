package com.example.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

enum class NetworkQuality {
    ONLINE,
    SLOW,
    OFFLINE,
}

object NetworkUtils {
    fun isNetworkAvailable(context: Context?): Boolean {
        return checkNetworkQuality(context) != NetworkQuality.OFFLINE
    }

    fun checkNetworkQuality(context: Context?): NetworkQuality {
        if (context == null) return NetworkQuality.OFFLINE
        return runCatching {
            val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return@runCatching NetworkQuality.OFFLINE
            val activeNetwork = connectivityManager.activeNetwork ?: return@runCatching NetworkQuality.OFFLINE
            val capabilities = connectivityManager.getNetworkCapabilities(activeNetwork)
                ?: return@runCatching NetworkQuality.OFFLINE
            if (!capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
                return@runCatching NetworkQuality.OFFLINE
            }
            val downstreamKbps = capabilities.linkDownstreamBandwidthKbps
            if (downstreamKbps in 1..800) {
                NetworkQuality.SLOW
            } else {
                NetworkQuality.ONLINE
            }
        }.getOrDefault(NetworkQuality.OFFLINE)
    }
}
