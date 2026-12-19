package com.example.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

enum class NetworkQuality {
    ONLINE,
    SLOW,
    OFFLINE,
}

object NetworkUtils {
    fun isNetworkAvailable(context: Context?): Boolean {
        return checkNetworkQuality(context) != NetworkQuality.OFFLINE
    }

    fun observeIsOnline(context: Context): Flow<Boolean> = callbackFlow {
        val appContext = context.applicationContext
        trySend(isNetworkAvailable(appContext))

        val cm = runCatching {
            appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        }.getOrNull()

        if (cm == null) {
            awaitClose {}
            return@callbackFlow
        }

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                val caps = runCatching { cm.getNetworkCapabilities(network) }.getOrNull()
                val validated = caps != null &&
                    caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                    caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                trySend(validated)
            }

            override fun onLost(network: Network) {
                trySend(isNetworkAvailable(appContext))
            }

            override fun onUnavailable() {
                trySend(false)
            }

            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                val hasInternet = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                    networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                trySend(hasInternet)
            }
        }

        val registered = runCatching {
            cm.registerDefaultNetworkCallback(callback)
            true
        }.getOrDefault(false)

        awaitClose {
            if (registered) {
                runCatching { cm.unregisterNetworkCallback(callback) }
            }
        }
    }.distinctUntilChanged()

    fun checkNetworkQuality(context: Context?): NetworkQuality {
        if (context == null) return NetworkQuality.OFFLINE
        return runCatching {
            val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return@runCatching NetworkQuality.OFFLINE
            val activeNetwork = connectivityManager.activeNetwork ?: return@runCatching NetworkQuality.OFFLINE
            val capabilities = connectivityManager.getNetworkCapabilities(activeNetwork)
                ?: return@runCatching NetworkQuality.OFFLINE
            if (!capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) ||
                !capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            ) {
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
