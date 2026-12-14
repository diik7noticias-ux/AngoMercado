package com.example.util

import android.os.Build
import java.io.File

object SecurityUtils {
    /**
     * Checks if running in an emulator or AI Studio preview environment.
     * We must be careful not to trigger false positives on standard test/preview devices.
     */
    fun isRunningInEmulator(): Boolean {
        return (Build.FINGERPRINT.startsWith("generic")
                || Build.FINGERPRINT.contains("generic")
                || Build.FINGERPRINT.contains("emulator")
                || Build.FINGERPRINT.startsWith("unknown")
                || Build.MODEL.contains("google_sdk")
                || Build.MODEL.contains("Emulator")
                || Build.MODEL.contains("Android SDK built for x86")
                || Build.MANUFACTURER.contains("Genymotion")
                || Build.BOARD == "unknown"
                || Build.DEVICE.contains("generic")
                || Build.HARDWARE.contains("goldfish")
                || Build.HARDWARE.contains("ranchu")
                || Build.PRODUCT.contains("sdk")
                || Build.PRODUCT.contains("google_sdk")
                || Build.PRODUCT.contains("sdk_gphone")
                || Build.PRODUCT.contains("emulator")
                || Build.PRODUCT.contains("simulator")
                || Build.FINGERPRINT.contains("vbox")
                || Build.FINGERPRINT.contains("test-keys"))
    }

    /**
     * Checks if the device is rooted.
     * CRITICAL: Ignores emulators and AI Studio preview environment to prevent breaking the preview.
     */
    fun isRooted(): Boolean {
        if (isRunningInEmulator()) {
            return false
        }
        val buildTags = Build.TAGS
        if (buildTags != null && buildTags.contains("test-keys")) {
            return true
        }
        val paths = arrayOf(
            "/system/app/Superuser.apk",
            "/sbin/su",
            "/system/bin/su",
            "/system/xbin/su",
            "/data/local/xbin/su",
            "/data/local/bin/su",
            "/system/sd/xbin/su",
            "/system/bin/failsafe/su",
            "/data/local/su"
        )
        for (path in paths) {
            if (File(path).exists()) {
                return true
            }
        }
        return runSuCommand()
    }

    private fun runSuCommand(): Boolean {
        var process: Process? = null
        try {
            process = Runtime.getRuntime().exec(arrayOf("which", "su"))
            val reader = process.inputStream.bufferedReader()
            return reader.readLine() != null
        } catch (e: Exception) {
            return false
        } finally {
            process?.destroy()
        }
    }

    /**
     * Returns true if device is secure (not rooted, or running in AI Studio preview/emulator).
     * If false, specific sensitive features like DT wallet transfers should be disabled.
     */
    fun isDeviceSecure(): Boolean {
        return !isRooted()
    }
}
