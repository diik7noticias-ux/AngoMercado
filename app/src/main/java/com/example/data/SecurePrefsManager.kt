package com.example.data

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.security.KeyStore
import java.util.UUID

/**
 * Manages encrypted-at-rest preferences using AndroidX Security Crypto (MasterKey + EncryptedSharedPreferences).
 * Automatically migrates and removes legacy plaintext SharedPreferences ("angomercado_guest_prefs") on first startup.
 */
class SecurePrefsManager(context: Context) {

    private val appContext: Context = context.applicationContext

    private val prefs: SharedPreferences = createEncryptedPrefs(appContext)

    init {
        runCatching {
            migrateLegacyPrefsIfNeeded(appContext)
        }.onFailure { err ->
            Log.w(TAG, "Falha ao migrar preferências antigas: ${err.message}")
        }
    }

    private fun createEncryptedPrefs(context: Context): SharedPreferences {
        if ("robolectric".equals(Build.FINGERPRINT, ignoreCase = true)) {
            return context.getSharedPreferences(SECURE_PREFS_NAME, Context.MODE_PRIVATE)
        }
        return runCatching {
            buildEncryptedPrefs(context)
        }.getOrElse { firstErr ->
            Log.w(TAG, "EncryptedSharedPreferences falhou na 1ª tentativa; limpando Keystore: ${firstErr.message}")
            runCatching { context.deleteSharedPreferences(SECURE_PREFS_NAME) }
            runCatching {
                val ks = KeyStore.getInstance("AndroidKeyStore")
                ks.load(null)
                if (ks.containsAlias(MasterKey.DEFAULT_MASTER_KEY_ALIAS)) {
                    ks.deleteEntry(MasterKey.DEFAULT_MASTER_KEY_ALIAS)
                }
            }
            runCatching {
                buildEncryptedPrefs(context)
            }.getOrElse { secondErr ->
                Log.w(TAG, "Fallback para SharedPreferences padrão após falha do Keystore: ${secondErr.message}")
                context.getSharedPreferences(FALLBACK_PREFS_NAME, Context.MODE_PRIVATE)
            }
        }
    }

    private fun buildEncryptedPrefs(context: Context): SharedPreferences {
        val spec = KeyGenParameterSpec.Builder(
            MasterKey.DEFAULT_MASTER_KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()

        val masterKey = MasterKey.Builder(context)
            .setKeyGenParameterSpec(spec)
            .build()

        return EncryptedSharedPreferences.create(
            context,
            SECURE_PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }

    /**
     * Migrates any legacy plaintext keys from "angomercado_guest_prefs" into EncryptedSharedPreferences
     * and deletes the plaintext file so existing users do not lose their login/device identity.
     */
    private fun migrateLegacyPrefsIfNeeded(context: Context) {
        if (prefs.getBoolean(KEY_LEGACY_MIGRATED, false)) return

        val legacy = context.getSharedPreferences(LEGACY_GUEST_PREFS_NAME, Context.MODE_PRIVATE)
        val allLegacy = legacy.all
        val editor = prefs.edit()

        if (allLegacy.isNotEmpty()) {
            for ((key, value) in allLegacy) {
                if (!prefs.contains(key)) {
                    when (value) {
                        is String -> editor.putString(key, value)
                        is Int -> editor.putInt(key, value)
                        is Long -> editor.putLong(key, value)
                        is Boolean -> editor.putBoolean(key, value)
                        is Float -> editor.putFloat(key, value)
                    }
                }
            }
        }
        editor.putBoolean(KEY_LEGACY_MIGRATED, true).apply()

        // Wipe and delete legacy plaintext file
        legacy.edit().clear().apply()
        runCatching { context.deleteSharedPreferences(LEGACY_GUEST_PREFS_NAME) }
    }

    fun getString(key: String, defaultValue: String = ""): String =
        prefs.getString(key, defaultValue) ?: defaultValue

    fun putString(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }

    fun getInt(key: String, defaultValue: Int = 0): Int =
        prefs.getInt(key, defaultValue)

    fun putInt(key: String, value: Int) {
        prefs.edit().putInt(key, value).apply()
    }

    fun getLong(key: String, defaultValue: Long = 0L): Long =
        prefs.getLong(key, defaultValue)

    fun putLong(key: String, value: Long) {
        prefs.edit().putLong(key, value).apply()
    }

    fun getBoolean(key: String, defaultValue: Boolean = false): Boolean =
        prefs.getBoolean(key, defaultValue)

    fun putBoolean(key: String, value: Boolean) {
        prefs.edit().putBoolean(key, value).apply()
    }

    fun remove(key: String) {
        prefs.edit().remove(key).apply()
    }

    fun getOrCreateInstallationActorId(): String {
        val existing = getString(KEY_INSTALLATION_ACTOR_ID, "").trim()
        if (existing.isNotBlank()) return existing
        val generated = "USR-" + UUID.randomUUID().toString().replace("-", "").take(12).uppercase()
        putString(KEY_INSTALLATION_ACTOR_ID, generated)
        return generated
    }

    fun saveSellerSession(deviceId: String, accountNumber: String, walletBalanceDt: Long) {
        prefs.edit()
            .putString(KEY_SESSION_DEVICE_ID, deviceId)
            .putString(KEY_SESSION_ACCOUNT_NUMBER, accountNumber)
            .putLong(KEY_WALLET_BALANCE_DT, walletBalanceDt)
            .putString(KEY_SESSION_TOKEN, "sess_${deviceId}_${System.currentTimeMillis()}")
            .apply()
    }

    fun getSessionDeviceId(): String = getString(KEY_SESSION_DEVICE_ID, "")

    fun getSessionToken(): String = getString(KEY_SESSION_TOKEN, "")

    fun clearSellerSession() {
        prefs.edit()
            .remove(KEY_SESSION_DEVICE_ID)
            .remove(KEY_SESSION_ACCOUNT_NUMBER)
            .remove(KEY_WALLET_BALANCE_DT)
            .remove(KEY_SESSION_TOKEN)
            .remove(KEY_DEVICE_SECRET)
            .apply()
    }

    fun saveDeviceSecret(secret: String) {
        val clean = secret.trim()
        if (clean.isNotBlank()) {
            putString(KEY_DEVICE_SECRET, clean)
        }
    }

    fun getDeviceSecret(): String = getString(KEY_DEVICE_SECRET, "")

    fun clearDeviceSecret() {
        remove(KEY_DEVICE_SECRET)
    }

    fun saveAdminJwt(jwt: String) {
        val clean = jwt.trim()
        if (clean.isNotBlank()) {
            putString(KEY_ADMIN_JWT, clean)
        }
    }

    fun getAdminJwt(): String = getString(KEY_ADMIN_JWT, "")

    fun clearAdminJwt() {
        remove(KEY_ADMIN_JWT)
    }

    fun isBiometricRequiredForTransactions(): Boolean =
        getBoolean(KEY_BIOMETRIC_TX_REQUIRED, false)

    fun setBiometricRequiredForTransactions(required: Boolean) {
        putBoolean(KEY_BIOMETRIC_TX_REQUIRED, required)
    }

    fun getAppLanguage(): String =
        com.example.i18n.AppLanguage.normalize(getString(KEY_APP_LANGUAGE, com.example.i18n.AppLanguage.PT))

    fun setAppLanguage(languageCode: String) {
        putString(KEY_APP_LANGUAGE, com.example.i18n.AppLanguage.normalize(languageCode))
    }

    companion object {
        private const val TAG = "SecurePrefsManager"
        private const val SECURE_PREFS_NAME = "angomercado_secure_prefs"
        private const val FALLBACK_PREFS_NAME = "angomercado_fallback_prefs"
        private const val LEGACY_GUEST_PREFS_NAME = "angomercado_guest_prefs"

        const val KEY_LEGACY_MIGRATED = "_migrated_legacy_guest_prefs_v1"
        const val KEY_INSTALLATION_ACTOR_ID = "installation_actor_id"
        const val KEY_SESSION_DEVICE_ID = "session_device_id"
        const val KEY_SESSION_ACCOUNT_NUMBER = "session_account_number"
        const val KEY_SESSION_TOKEN = "session_token"
        const val KEY_DEVICE_SECRET = "device_secret_token"
        const val KEY_ADMIN_JWT = "admin_supabase_jwt"
        const val KEY_WALLET_BALANCE_DT = "wallet_balance_dt"
        const val KEY_BIOMETRIC_TX_REQUIRED = "biometric_tx_required"
        const val KEY_FORCE_UPDATE_CLICKED_AT = "force_update_clicked_at"
        const val KEY_FORCE_UPDATE_DISMISSED_AT = "force_update_dismissed_at"
        const val KEY_FORCE_UPDATE_DISMISSED_VERSION = "force_update_dismissed_version"

        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_APP_COLOR_THEME = "app_color_theme"
        const val KEY_APP_LANGUAGE = "app_language"
        const val KEY_WELLBEING_DAILY_LIMIT = "wellbeing_daily_limit"
        const val KEY_WELLBEING_PAUSE_MINUTES = "wellbeing_pause_minutes"
        const val KEY_RECENT_SEARCHES_JSON = "recent_searches_json"
        const val KEY_GUEST_NAME = "guest_name"
        const val KEY_GUEST_PROVINCE = "guest_province"
        const val KEY_GUEST_MUNICIPALITY = "guest_municipality"
        private const val KEY_PROFILE_EXTRAS_PREFIX = "seller_profile_extras_"
    }
}

data class SellerProfileExtras(
    val birthDate: String = "",
    val gender: String = "",
    val maritalStatus: String = "",
    val country: String = "Angola",
    val neighborhood: String = "",
    val ownerName: String = "",
) {
    fun hasPersonalDetails(): Boolean =
        birthDate.isNotBlank() || gender.isNotBlank() || maritalStatus.isNotBlank() || neighborhood.isNotBlank()
}

object SellerProfileExtrasStore {
    private fun normalizePhoneKey(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return if (digits.length >= 9) digits.takeLast(9) else digits
    }

    private fun encodeJson(extras: SellerProfileExtras): String {
        return org.json.JSONObject().apply {
            put("birthDate", extras.birthDate.trim())
            put("gender", extras.gender.trim())
            put("maritalStatus", extras.maritalStatus.trim())
            put("country", extras.country.trim().ifBlank { "Angola" })
            put("neighborhood", extras.neighborhood.trim())
            put("ownerName", extras.ownerName.trim())
        }.toString()
    }

    private fun decodeJson(raw: String): SellerProfileExtras? {
        if (raw.isBlank()) return null
        return runCatching {
            val obj = org.json.JSONObject(raw)
            SellerProfileExtras(
                birthDate = obj.optString("birthDate", ""),
                gender = obj.optString("gender", ""),
                maritalStatus = obj.optString("maritalStatus", ""),
                country = obj.optString("country", "Angola").ifBlank { "Angola" },
                neighborhood = obj.optString("neighborhood", ""),
                ownerName = obj.optString("ownerName", ""),
            )
        }.getOrNull()
    }

    fun saveForSeller(
        context: Context,
        seller: SellerProfileEntity,
        extras: SellerProfileExtras,
    ) {
        val prefs = SecurePrefsManager(context)
        val json = encodeJson(extras)
        if (seller.deviceId.isNotBlank()) {
            prefs.putString("seller_profile_extras_id_${seller.deviceId.trim()}", json)
        }
        val phoneKey = normalizePhoneKey(seller.contact)
        if (phoneKey.length >= 6) {
            prefs.putString("seller_profile_extras_ph_$phoneKey", json)
        }
    }

    fun loadForSeller(
        context: Context,
        seller: SellerProfileEntity,
    ): SellerProfileExtras {
        val prefs = SecurePrefsManager(context)
        if (seller.deviceId.isNotBlank()) {
            decodeJson(prefs.getString("seller_profile_extras_id_${seller.deviceId.trim()}", ""))?.let { return it }
        }
        val phoneKey = normalizePhoneKey(seller.contact)
        if (phoneKey.length >= 6) {
            decodeJson(prefs.getString("seller_profile_extras_ph_$phoneKey", ""))?.let { return it }
        }
        return SellerProfileExtras()
    }
}

