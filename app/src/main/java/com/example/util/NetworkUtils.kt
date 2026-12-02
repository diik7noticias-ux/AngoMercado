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
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return NetworkQuality.OFFLINE
        val activeNetwork = connectivityManager.activeNetwork ?: return NetworkQuality.OFFLINE
        val capabilities = connectivityManager.getNetworkCapabilities(activeNetwork) ?: return NetworkQuality.OFFLINE
        if (!capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
            return NetworkQuality.OFFLINE
        }
        val downstreamKbps = capabilities.linkDownstreamBandwidthKbps
        // If speed is reported and under 800 kbps, or transport is weak, consider slow
        if (downstreamKbps in 1..800) {
            return NetworkQuality.SLOW
        }
        return NetworkQuality.ONLINE
    }
}
