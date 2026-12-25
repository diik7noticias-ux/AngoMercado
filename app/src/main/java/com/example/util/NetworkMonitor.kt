package com.example.util

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.bluetooth.le.BluetoothLeAdvertiser
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import android.os.ParcelUuid
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.i18n.AppI18n
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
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
 * Monitoriza o estado real de conectividade via [ConnectivityManager] + sondagem HTTP leve
 * (para evitar falsos positivos quando os dados móveis estão ligados sem tráfego real) e ativa
 * automaticamente o modo Bluetooth P2P (BLE Advertise + Scan) sempre que o dispositivo
 * fica sem ligação à internet, desativando-o ao recuperar a ligação.
 */
class NetworkMonitor(context: Context) {

    private val appContext = context.applicationContext
    private val connectivityManager: ConnectivityManager? = runCatching {
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    }.getOrNull()

    private val bluetoothAdapter: BluetoothAdapter? by lazy {
        runCatching {
            val bm = appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            bm?.adapter
        }.getOrNull()
    }

    private val _isOnline = MutableStateFlow(checkCurrentConnectivity())
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val _isBluetoothP2pActive = MutableStateFlow(false)
    val isBluetoothP2pActive: StateFlow<Boolean> = _isBluetoothP2pActive.asStateFlow()

    private val _p2pStatusMessage = MutableStateFlow(
        if (_isOnline.value) AppI18n.get("Ligado à internet") else AppI18n.get("Modo Bluetooth P2P preparado"),
    )
    val p2pStatusMessage: StateFlow<String> = _p2pStatusMessage.asStateFlow()

    private val _nearbyPeersDetected = MutableStateFlow(0)
    val nearbyPeersDetected: StateFlow<Int> = _nearbyPeersDetected.asStateFlow()

    private val discoveredAddresses = LinkedHashSet<String>()
    private val isStarted = AtomicBoolean(false)
    private val isProbing = AtomicBoolean(false)
    private var monitorScope: CoroutineScope? = null
    private var periodicJob: Job? = null
    private var activeAdvertiser: BluetoothLeAdvertiser? = null
    private var activeScanner: BluetoothLeScanner? = null
    private var advertiseRunning = false
    private var scanRunning = false

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            val caps = runCatching { connectivityManager?.getNetworkCapabilities(network) }.getOrNull()
            val validated = caps != null &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            if (!validated) {
                handleConnectivityChanged(online = false)
            }
            verifyRealInternetAsync()
        }

        override fun onLost(network: Network) {
            val stillValidated = checkCurrentConnectivity()
            handleConnectivityChanged(online = stillValidated)
            if (stillValidated) verifyRealInternetAsync()
        }

        override fun onUnavailable() {
            handleConnectivityChanged(online = false)
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            val hasValidated = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            if (!hasValidated) {
                handleConnectivityChanged(online = false)
            } else {
                verifyRealInternetAsync()
            }
        }
    }

    private val advertiseCallback = object : AdvertiseCallback() {
        override fun onStartSuccess(settingsInEffect: AdvertiseSettings?) {
            advertiseRunning = true
        }

        override fun onStartFailure(errorCode: Int) {
            advertiseRunning = false
            Log.w(TAG, "Bluetooth P2P advertising indisponível (código $errorCode).")
        }
    }

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult?) {
            val address = result?.device?.address ?: return
            synchronized(discoveredAddresses) {
                discoveredAddresses.add(address)
                _nearbyPeersDetected.value = discoveredAddresses.size
            }
        }

        override fun onScanFailed(errorCode: Int) {
            scanRunning = false
            Log.w(TAG, "Bluetooth P2P scan indisponível (código $errorCode).")
        }
    }

    fun start() {
        if (!isStarted.compareAndSet(false, true)) return
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        monitorScope = scope

        val initialOnline = checkCurrentConnectivity()
        _isOnline.value = initialOnline

        runCatching {
            connectivityManager?.registerDefaultNetworkCallback(networkCallback)
        }.onFailure { err ->
            Log.w(TAG, "Falha ao registar ConnectivityManager callback: ${err.message}")
        }

        if (!initialOnline) {
            activateBluetoothP2pMode()
        } else {
            deactivateBluetoothP2pMode()
        }

        verifyRealInternetAsync()
        periodicJob = scope.launch {
            while (isActive) {
                delay(PERIODIC_PROBE_INTERVAL_MS)
                verifyRealInternetNow()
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
        deactivateBluetoothP2pMode()
    }

    /**
     * Reavalia o estado real de rede e Bluetooth (útil ao voltar à app ou após permissões).
     */
    fun refreshState() {
        if (!checkCurrentConnectivity()) {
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
            val hasNetworkTransport = hasRawInternetTransport()
            if (!hasNetworkTransport) {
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
        val changed = _isOnline.value != online
        _isOnline.value = online
        if (!online) {
            if (changed || !_isBluetoothP2pActive.value) {
                activateBluetoothP2pMode()
            }
        } else {
            if (changed || _isBluetoothP2pActive.value) {
                deactivateBluetoothP2pMode()
            }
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

    @SuppressLint("MissingPermission")
    private fun activateBluetoothP2pMode() {
        _isBluetoothP2pActive.value = true

        val adapter = bluetoothAdapter
        if (adapter == null) {
            _p2pStatusMessage.value = AppI18n.get("Modo Offline P2P ativo (Bluetooth indisponível neste aparelho)")
            return
        }
        if (!hasBluetoothPermissions()) {
            _p2pStatusMessage.value = AppI18n.get("Modo Bluetooth P2P em espera (ative a permissão Bluetooth)")
            return
        }
        val adapterEnabled = runCatching { adapter.isEnabled }.getOrDefault(false)
        if (!adapterEnabled) {
            _p2pStatusMessage.value = AppI18n.get("Modo Bluetooth P2P em espera (ative o Bluetooth do dispositivo)")
            return
        }

        _p2pStatusMessage.value = AppI18n.get("Modo Bluetooth P2P ativo (Offline)")

        if (!advertiseRunning) {
            runCatching {
                val advertiser = adapter.bluetoothLeAdvertiser
                if (advertiser != null) {
                    val settings = AdvertiseSettings.Builder()
                        .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_POWER)
                        .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_LOW)
                        .setConnectable(true)
                        .build()
                    val data = AdvertiseData.Builder()
                        .setIncludeDeviceName(false)
                        .addServiceUuid(ParcelUuid(KONEXAO_P2P_SERVICE_UUID))
                        .build()
                    advertiser.startAdvertising(settings, data, advertiseCallback)
                    activeAdvertiser = advertiser
                }
            }.onFailure { err ->
                Log.w(TAG, "Erro ao iniciar Bluetooth P2P advertise: ${err.message}")
            }
        }

        if (!scanRunning) {
            runCatching {
                val scanner = adapter.bluetoothLeScanner
                if (scanner != null) {
                    val filter = ScanFilter.Builder()
                        .setServiceUuid(ParcelUuid(KONEXAO_P2P_SERVICE_UUID))
                        .build()
                    val settings = ScanSettings.Builder()
                        .setScanMode(ScanSettings.SCAN_MODE_LOW_POWER)
                        .build()
                    scanner.startScan(listOf(filter), settings, scanCallback)
                    activeScanner = scanner
                    scanRunning = true
                }
            }.onFailure { err ->
                Log.w(TAG, "Erro ao iniciar Bluetooth P2P scan: ${err.message}")
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun deactivateBluetoothP2pMode() {
        if (hasBluetoothPermissions()) {
            if (advertiseRunning) {
                runCatching { activeAdvertiser?.stopAdvertising(advertiseCallback) }
            }
            if (scanRunning) {
                runCatching { activeScanner?.stopScan(scanCallback) }
            }
        }
        advertiseRunning = false
        scanRunning = false
        activeAdvertiser = null
        activeScanner = null
        synchronized(discoveredAddresses) {
            discoveredAddresses.clear()
            _nearbyPeersDetected.value = 0
        }
        _isBluetoothP2pActive.value = false
        _p2pStatusMessage.value = AppI18n.get("Ligado à internet")
    }

    private fun hasBluetoothPermissions(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.BLUETOOTH_SCAN) ==
                PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(appContext, Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(appContext, Manifest.permission.BLUETOOTH_ADVERTISE) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.BLUETOOTH) ==
                PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        }
    }

    companion object {
        private const val TAG = "NetworkMonitor"
        private const val PROBE_TIMEOUT_MS = 3500
        private const val PERIODIC_PROBE_INTERVAL_MS = 25_000L
        val KONEXAO_P2P_SERVICE_UUID: UUID = UUID.fromString("0000FE9A-0000-1000-8000-00805F9B34FB")
    }
}
