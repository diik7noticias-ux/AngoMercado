package com.example.util

import android.util.Base64
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Streaming AES-256-GCM encryption helper for private chat attachments and voice notes.
 *
 * File format on external servers:
 * `[12-byte random IV][AES-256-GCM ciphertext + 16-byte authentication tag]`
 *
 * Uses [Cipher.update] / [Cipher.doFinal] directly (instead of CipherInputStream)
 * so authentication tag failures (AEADBadTagException) are always enforced strictly
 * on every Android version.
 */
object ChatMediaCrypto {

    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val KEY_SIZE_BYTES = 32 // 256-bit
    private const val IV_SIZE_BYTES = 12 // standard 96-bit GCM nonce
    private const val TAG_SIZE_BITS = 128
    private const val TAG_SIZE_BYTES = TAG_SIZE_BITS / 8
    private const val BUFFER_SIZE = 8 * 1024

    private val secureRandom = SecureRandom()

    fun generateKeyBase64(): String {
        val keyBytes = ByteArray(KEY_SIZE_BYTES)
        secureRandom.nextBytes(keyBytes)
        return Base64.encodeToString(keyBytes, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
    }

    fun isValidKey(keyBase64: String): Boolean {
        val trimmed = keyBase64.trim()
        if (trimmed.isBlank()) return false
        return runCatching {
            val decoded = decodeKey(trimmed)
            decoded.size == KEY_SIZE_BYTES
        }.getOrDefault(false)
    }

    private fun decodeKey(keyBase64: String): ByteArray {
        val trimmed = keyBase64.trim()
        return Base64.decode(trimmed, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
    }

    /**
     * Encrypts [sourceFile] into [destFile] using AES-256-GCM with a fresh 96-bit IV.
     * Deletes [destFile] if encryption fails.
     */
    fun encryptFile(
        sourceFile: File,
        destFile: File,
        keyBase64: String,
    ): Result<File> {
        if (!sourceFile.exists() || !sourceFile.isFile || sourceFile.length() <= 0L) {
            return Result.failure(IllegalArgumentException("Source file missing or empty."))
        }
        return runCatching {
            val keyBytes = decodeKey(keyBase64)
            require(keyBytes.size == KEY_SIZE_BYTES) { "Invalid encryption key length." }

            val iv = ByteArray(IV_SIZE_BYTES)
            secureRandom.nextBytes(iv)

            val cipher = Cipher.getInstance(TRANSFORMATION).apply {
                init(
                    Cipher.ENCRYPT_MODE,
                    SecretKeySpec(keyBytes, "AES"),
                    GCMParameterSpec(TAG_SIZE_BITS, iv),
                )
            }

            destFile.parentFile?.mkdirs()
            if (destFile.exists()) destFile.delete()

            FileInputStream(sourceFile).use { input ->
                FileOutputStream(destFile).use { output ->
                    output.write(iv)
                    val buffer = ByteArray(BUFFER_SIZE)
                    var read: Int
                    while (input.read(buffer).also { read = it } != -1) {
                        val encryptedChunk = cipher.update(buffer, 0, read)
                        if (encryptedChunk != null && encryptedChunk.isNotEmpty()) {
                            output.write(encryptedChunk)
                        }
                    }
                    val finalBlock = cipher.doFinal()
                    if (finalBlock != null && finalBlock.isNotEmpty()) {
                        output.write(finalBlock)
                    }
                    output.flush()
                }
            }

            keyBytes.fill(0)
            destFile
        }.onFailure {
            runCatching { destFile.delete() }
        }
    }

    /**
     * Decrypts [sourceFile] (IV + ciphertext + GCM tag) into [destFile].
     * Strictly verifies the GCM authentication tag before succeeding; deletes [destFile] on any failure.
     */
    fun decryptFile(
        sourceFile: File,
        destFile: File,
        keyBase64: String,
    ): Result<File> {
        if (!sourceFile.exists() || !sourceFile.isFile || sourceFile.length() < (IV_SIZE_BYTES + TAG_SIZE_BYTES).toLong()) {
            return Result.failure(SecurityException("Encrypted file missing or truncated."))
        }
        return runCatching {
            val keyBytes = decodeKey(keyBase64)
            require(keyBytes.size == KEY_SIZE_BYTES) { "Invalid encryption key length." }

            destFile.parentFile?.mkdirs()
            if (destFile.exists()) destFile.delete()

            FileInputStream(sourceFile).use { input ->
                val iv = ByteArray(IV_SIZE_BYTES)
                var ivOffset = 0
                while (ivOffset < IV_SIZE_BYTES) {
                    val read = input.read(iv, ivOffset, IV_SIZE_BYTES - ivOffset)
                    if (read <= 0) throw SecurityException("Invalid encrypted header.")
                    ivOffset += read
                }

                val cipher = Cipher.getInstance(TRANSFORMATION).apply {
                    init(
                        Cipher.DECRYPT_MODE,
                        SecretKeySpec(keyBytes, "AES"),
                        GCMParameterSpec(TAG_SIZE_BITS, iv),
                    )
                }

                FileOutputStream(destFile).use { output ->
                    val buffer = ByteArray(BUFFER_SIZE)
                    var read: Int
                    while (input.read(buffer).also { read = it } != -1) {
                        val plainChunk = cipher.update(buffer, 0, read)
                        if (plainChunk != null && plainChunk.isNotEmpty()) {
                            output.write(plainChunk)
                        }
                    }
                    // Strictly verifies the 128-bit GCM authentication tag
                    val finalBlock = cipher.doFinal()
                    if (finalBlock != null && finalBlock.isNotEmpty()) {
                        output.write(finalBlock)
                    }
                    output.flush()
                }
            }

            keyBytes.fill(0)
            if (!destFile.exists() || destFile.length() <= 0L) {
                throw SecurityException("Decrypted file is empty.")
            }
            destFile
        }.onFailure {
            runCatching { destFile.delete() }
        }
    }
}
