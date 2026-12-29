package com.example.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.util.Log
import com.example.i18n.AppI18n
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Monitoriza o estado real de conectividade via [ConnectivityManager].
 * Evita sondagens HTTP repetitivas quando o próprio Android já validou acesso à internet,
 * reduzindo consumo de rede e bateria em segundo plano.
 */
class NetworkMonitor(context: Context) {

    private val appContext = context.applicationContext
    private val connectivityManager: ConnectivityManager? = runCatching {
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    }.getOrNull()

    private val _isOnline = MutableStateFlow(checkCurrentConnectivity())
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    // Mantidos por compatibilidade com a UI existente (Bluetooth P2P automático desativado para poupar bateria).
    private val _isBluetoothP2pActive = MutableStateFlow(false)
    val isBluetoothP2pActive: StateFlow<Boolean> = _isBluetoothP2pActive.asStateFlow()

    private val _p2pStatusMessage = MutableStateFlow(
        if (_isOnline.value) AppI18n.get("Ligado à internet") else AppI18n.get("Sem ligação à internet"),
    )
    val p2pStatusMessage: StateFlow<String> = _p2pStatusMessage.asStateFlow()

    private val _nearbyPeersDetected = MutableStateFlow(0)
    val nearbyPeersDetected: StateFlow<Int> = _nearbyPeersDetected.asStateFlow()

    private val isStarted = AtomicBoolean(false)
    private val isProbing = AtomicBoolean(false)
    private var monitorScope: CoroutineScope? = null
    private var periodicJob: Job? = null

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            val caps = runCatching { connectivityManager?.getNetworkCapabilities(network) }.getOrNull()
            val validated = caps != null &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            if (validated) {
                handleConnectivityChanged(online = true)
            } else {
                verifyRealInternetAsync()
            }
        }

        override fun onLost(network: Network) {
            val stillValidated = checkCurrentConnectivity()
            handleConnectivityChanged(online = stillValidated)
        }

        override fun onUnavailable() {
            handleConnectivityChanged(online = false)
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            val hasValidated = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            if (hasValidated) {
                handleConnectivityChanged(online = true)
            } else if (!hasRawInternetTransport()) {
                handleConnectivityChanged(online = false)
            }
        }
    }

    fun start() {
        if (!isStarted.compareAndSet(false, true)) return
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        monitorScope = scope

        val initialOnline = checkCurrentConnectivity()
        handleConnectivityChanged(online = initialOnline)

        runCatching {
            connectivityManager?.registerDefaultNetworkCallback(networkCallback)
        }.onFailure { err ->
            Log.w(TAG, "Falha ao registar ConnectivityManager callback: ${err.message}")
        }

        if (!initialOnline && hasRawInternetTransport()) {
            verifyRealInternetAsync()
        }

        periodicJob = scope.launch {
            while (isActive) {
                delay(PERIODIC_PROBE_INTERVAL_MS)
                // Só faz sondagem HTTP externa se o Android indicar rede ativa mas ainda não validada.
                if (checkCurrentConnectivity()) {
                    handleConnectivityChanged(online = true)
                } else if (hasRawInternetTransport()) {
                    verifyRealInternetNow()
                } else {
                    handleConnectivityChanged(online = false)
                }
            }
        }
    }

    fun stop() {
        if (!isStarted.compareAndSet(true, false)) return
        periodicJob?.cancel()
        periodicJob = null
        monitorScope?.cancel()
        monitorScope = null
        runCatching {
            connectivityManager?.unregisterNetworkCallback(networkCallback)
        }
    }

    fun refreshState() {
        if (checkCurrentConnectivity()) {
            handleConnectivityChanged(online = true)
            return
        }
        if (!hasRawInternetTransport()) {
            handleConnectivityChanged(online = false)
            return
        }
        verifyRealInternetAsync()
    }

    private fun verifyRealInternetAsync() {
        val scope = monitorScope ?: return
        scope.launch {
            verifyRealInternetNow()
        }
    }

    private fun verifyRealInternetNow() {
        if (!isProbing.compareAndSet(false, true)) return
        try {
            if (checkCurrentConnectivity()) {
                handleConnectivityChanged(online = true)
                return
            }
            if (!hasRawInternetTransport()) {
                handleConnectivityChanged(online = false)
                return
            }
            val supabaseHealthUrl = runCatching {
                val base = com.example.BuildConfig.SUPABASE_URL.trim().trimEnd('/')
                if (base.startsWith("https://")) "$base/auth/v1/health" else ""
            }.getOrDefault("")
            val reachable = probeHttpReachability("https://connectivitycheck.gstatic.com/generate_24") ||
                probeHttpReachability("https://clients3.google.com/generate_204") ||
                (supabaseHealthUrl.isNotBlank() && probeHttpReachability(supabaseHealthUrl))
            handleConnectivityChanged(online = reachable)
        } finally {
            isProbing.set(false)
        }
    }

    private fun probeHttpReachability(urlString: String): Boolean {
        return runCatching {
            val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = "HEAD"
                connectTimeout = PROBE_TIMEOUT_MS
                readTimeout = PROBE_TIMEOUT_MS
                instanceFollowRedirects = false
                useCaches = false
            }
            try {
                val code = conn.responseCode
                code in 200..399
            } finally {
                conn.disconnect()
            }
        }.getOrDefault(false)
    }

    internal fun handleConnectivityChanged(online: Boolean) {
        _isOnline.value = online
        _isBluetoothP2pActive.value = false
        _nearbyPeersDetected.value = 0
        _p2pStatusMessage.value = if (online) {
            AppI18n.get("Ligado à internet")
        } else {
            AppI18n.get("Sem ligação à internet")
        }
    }

    private fun hasRawInternetTransport(): Boolean {
        val cm = connectivityManager ?: return false
        return runCatching {
            val activeNetwork = cm.activeNetwork ?: return@runCatching false
            val capabilities = cm.getNetworkCapabilities(activeNetwork) ?: return@runCatching false
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(false)
    }

    private fun checkCurrentConnectivity(): Boolean {
        val cm = connectivityManager ?: return false
        return runCatching {
            val activeNetwork = cm.activeNetwork ?: return@runCatching false
            val capabilities = cm.getNetworkCapabilities(activeNetwork) ?: return@runCatching false
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        }.getOrDefault(false)
    }

    companion object {
        private const val TAG = "NetworkMonitor"
        private const val PROBE_TIMEOUT_MS = 3500
        private const val PERIODIC_PROBE_INTERVAL_MS = 120_000L
    }
}
