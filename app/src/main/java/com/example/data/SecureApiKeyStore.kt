package com.example.data

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Log
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Pure-JVM & Android API 24+ AES-256-GCM authenticated encryption codec.
 * Produces versioned payloads (`v1:<base64_iv>:<base64_ciphertext_and_tag>`) using a fresh
 * 12-byte random IV on every write so plaintext secrets are never stored on disk.
 */
internal object AesGcmSecretCodec {
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val PAYLOAD_VERSION = "v1"
    private const val GCM_TAG_LENGTH_BITS = 128
    private const val IV_LENGTH_BYTES = 12
    private const val BASE64_ALPHABET =
        "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"

    private val secureRandom = SecureRandom()

    fun encrypt(plaintext: String, secretKey: SecretKey, associatedData: String = ""): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        // Let AndroidKeyStore generate its own randomized IV when required, or supply a fresh IV for software keys.
        val (iv, ciphertextWithTag) = try {
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val generatedIv = cipher.iv
            if (associatedData.isNotEmpty()) {
                cipher.updateAAD(associatedData.toByteArray(StandardCharsets.UTF_8))
            }
            generatedIv to cipher.doFinal(plaintext.toByteArray(StandardCharsets.UTF_8))
        } catch (_: Exception) {
            val freshIv = ByteArray(IV_LENGTH_BYTES).also { secureRandom.nextBytes(it) }
            val fallbackCipher = Cipher.getInstance(TRANSFORMATION)
            fallbackCipher.init(
                Cipher.ENCRYPT_MODE,
                secretKey,
                GCMParameterSpec(GCM_TAG_LENGTH_BITS, freshIv)
            )
            if (associatedData.isNotEmpty()) {
                fallbackCipher.updateAAD(associatedData.toByteArray(StandardCharsets.UTF_8))
            }
            freshIv to fallbackCipher.doFinal(plaintext.toByteArray(StandardCharsets.UTF_8))
        }
        return "$PAYLOAD_VERSION:${encodeBase64(iv)}:${encodeBase64(ciphertextWithTag)}"
    }

    fun decrypt(encodedPayload: String, secretKey: SecretKey, associatedData: String = ""): String? {
        if (encodedPayload.isBlank()) return null
        val parts = encodedPayload.split(':')
        if (parts.size != 3 || parts[0] != PAYLOAD_VERSION) return null
        val iv = decodeBase64(parts[1]) ?: return null
        val ciphertextWithTag = decodeBase64(parts[2]) ?: return null
        if (iv.size != IV_LENGTH_BYTES || ciphertextWithTag.size < 16) return null
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(
            Cipher.DECRYPT_MODE,
            secretKey,
            GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv)
        )
        if (associatedData.isNotEmpty()) {
            cipher.updateAAD(associatedData.toByteArray(StandardCharsets.UTF_8))
        }
        val plaintextBytes = cipher.doFinal(ciphertextWithTag)
        return String(plaintextBytes, StandardCharsets.UTF_8)
    }

    fun isEncryptedPayload(raw: String?): Boolean {
        if (raw.isNullOrBlank()) return false
        val parts = raw.split(':')
        return parts.size == 3 && parts[0] == PAYLOAD_VERSION && parts[1].isNotBlank() && parts[2].isNotBlank()
    }

    internal fun encodeBase64(input: ByteArray): String {
        val out = StringBuilder(((input.size + 2) / 3) * 4)
        var i = 0
        while (i < input.size) {
            val b0 = input[i++].toInt() and 0xFF
            val hasB1 = i < input.size
            val b1 = if (hasB1) input[i++].toInt() and 0xFF else 0
            val hasB2 = i < input.size
            val b2 = if (hasB2) input[i++].toInt() and 0xFF else 0
            val triple = (b0 shl 16) or (b1 shl 8) or b2
            out.append(BASE64_ALPHABET[(triple ushr 18) and 0x3F])
            out.append(BASE64_ALPHABET[(triple ushr 12) and 0x3F])
            out.append(if (hasB1) BASE64_ALPHABET[(triple ushr 6) and 0x3F] else '=')
            out.append(if (hasB2) BASE64_ALPHABET[triple and 0x3F] else '=')
        }
        return out.toString()
    }

    internal fun decodeBase64(input: String): ByteArray? {
        val cleaned = input.trim()
        if (cleaned.isEmpty() || cleaned.length % 4 != 0) return null
        val padCount = when {
            cleaned.endsWith("==") -> 2
            cleaned.endsWith("=") -> 1
            else -> 0
        }
        val out = ByteArray((cleaned.length / 4) * 3 - padCount)
        var outIdx = 0
        var i = 0
        while (i < cleaned.length) {
            val c0 = decodeChar(cleaned[i++])
            val c1 = decodeChar(cleaned[i++])
            val ch2 = cleaned[i++]
            val ch3 = cleaned[i++]
            val c2 = if (ch2 == '=') 0 else decodeChar(ch2)
            val c3 = if (ch3 == '=') 0 else decodeChar(ch3)
            if (c0 < 0 || c1 < 0 || c2 < 0 || c3 < 0) return null
            val triple = (c0 shl 18) or (c1 shl 12) or (c2 shl 6) or c3
            if (outIdx < out.size) out[outIdx++] = ((triple ushr 16) and 0xFF).toByte()
            if (outIdx < out.size) out[outIdx++] = ((triple ushr 8) and 0xFF).toByte()
            if (outIdx < out.size) out[outIdx++] = (triple and 0xFF).toByte()
        }
        return out
    }

    private fun decodeChar(ch: Char): Int = when (ch) {
        in 'A'..'Z' -> ch - 'A'
        in 'a'..'z' -> ch - 'a' + 26
        in '0'..'9' -> ch - '0' + 52
        '+' -> 62
        '/' -> 63
        else -> -1
    }
}

/**
 * Hardware-backed Android Keystore AES-256-GCM encrypted store for sensitive admin secrets
 * (such as the Gemini API key).
 *
 * - Encrypts secrets using a non-exportable 256-bit AES-GCM key inside `AndroidKeyStore`.
 * - Stores ONLY authenticated ciphertext in dedicated `bagla_secure_secrets_prefs`.
 * - Automatically migrates any legacy plaintext key from `bagla_parivar_ecosystem_store`
 *   on first access and immediately deletes the plaintext copy.
 */
class SecureApiKeyStore(context: Context) {

    private val appContext = context.applicationContext
    private val securePrefs: SharedPreferences =
        appContext.getSharedPreferences(SECURE_PREFS_NAME, Context.MODE_PRIVATE)
    private val legacyPrefs: SharedPreferences =
        appContext.getSharedPreferences(LEGACY_PREFS_NAME, Context.MODE_PRIVATE)

    @Synchronized
    fun loadGeminiApiKey(): String {
        migrateLegacyPlaintextKeyIfNeeded()
        val encrypted = securePrefs.getString(KEY_ENCRYPTED_GEMINI_API_KEY, null) ?: return ""
        return runCatching {
            val secretKey = getOrCreateMasterKey()
            AesGcmSecretCodec.decrypt(encrypted, secretKey, AAD_GEMINI_API_KEY).orEmpty().trim()
        }.onFailure { err ->
            Log.w(TAG, "Unable to decrypt stored Gemini API key (clearing corrupted entry): ${err.message}")
            securePrefs.edit().remove(KEY_ENCRYPTED_GEMINI_API_KEY).apply()
        }.getOrDefault("")
    }

    @Synchronized
    fun saveGeminiApiKey(apiKey: String) {
        val cleaned = apiKey.trim()
        // Always purge any legacy plaintext entry so secrets never remain unencrypted
        purgeLegacyPlaintextKey()
        if (cleaned.isEmpty()) {
            securePrefs.edit().remove(KEY_ENCRYPTED_GEMINI_API_KEY).apply()
            return
        }
        runCatching {
            val secretKey = getOrCreateMasterKey()
            val ciphertext = AesGcmSecretCodec.encrypt(cleaned, secretKey, AAD_GEMINI_API_KEY)
            securePrefs.edit().putString(KEY_ENCRYPTED_GEMINI_API_KEY, ciphertext).apply()
        }.onFailure { err ->
            Log.e(TAG, "Failed to encrypt Gemini API key with Android Keystore: ${err.message}")
        }
    }

    @Synchronized
    fun clearGeminiApiKey() {
        purgeLegacyPlaintextKey()
        securePrefs.edit().remove(KEY_ENCRYPTED_GEMINI_API_KEY).apply()
    }

    @Synchronized
    fun migrateLegacyPlaintextKeyIfNeeded(): Boolean {
        val legacyPlaintext = legacyPrefs.getString(LEGACY_KEY_GEMINI_API_KEY, null)?.trim().orEmpty()
        if (legacyPlaintext.isEmpty()) return false

        val alreadyStoredEncrypted = securePrefs.contains(KEY_ENCRYPTED_GEMINI_API_KEY)
        if (!alreadyStoredEncrypted) {
            runCatching {
                val secretKey = getOrCreateMasterKey()
                val ciphertext = AesGcmSecretCodec.encrypt(legacyPlaintext, secretKey, AAD_GEMINI_API_KEY)
                securePrefs.edit().putString(KEY_ENCRYPTED_GEMINI_API_KEY, ciphertext).commit()
            }.onFailure { err ->
                Log.e(TAG, "Legacy Gemini API key encryption migration failed: ${err.message}")
                return false
            }
        }
        // Immediately erase legacy plaintext copy once safely migrated
        purgeLegacyPlaintextKey()
        return true
    }

    private fun purgeLegacyPlaintextKey() {
        if (legacyPrefs.contains(LEGACY_KEY_GEMINI_API_KEY)) {
            legacyPrefs.edit().remove(LEGACY_KEY_GEMINI_API_KEY).commit()
        }
    }

    private fun getOrCreateMasterKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    companion object {
        private const val TAG = "SecureApiKeyStore"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "bagla_parivar_secrets_master_key_v1"
        private const val SECURE_PREFS_NAME = "bagla_secure_secrets_prefs"
        private const val KEY_ENCRYPTED_GEMINI_API_KEY = "enc_sarthi_gemini_api_key_v1"
        private const val AAD_GEMINI_API_KEY = "bagla:sarthi:gemini_api_key:v1"

        private const val LEGACY_PREFS_NAME = "bagla_parivar_ecosystem_store"
        private const val LEGACY_KEY_GEMINI_API_KEY = "sarthi_gemini_api_key"
    }
}
