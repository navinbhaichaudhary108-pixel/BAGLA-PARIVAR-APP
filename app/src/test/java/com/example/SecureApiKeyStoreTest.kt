package com.example

import com.example.data.AesGcmSecretCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import javax.crypto.AEADBadTagException
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

class SecureApiKeyStoreTest {

    private fun generateTestKey(): SecretKey {
        val kg = KeyGenerator.getInstance("AES")
        kg.init(256)
        return kg.generateKey()
    }

    @Test
    fun encryptAndDecryptRoundTripNeverExposesPlaintext() {
        val key = generateTestKey()
        val apiKey = "AIzaSyExampleSecretKeyForBaglaParivarTest12345"
        val aad = "bagla:sarthi:gemini_api_key:v1"

        val encrypted = AesGcmSecretCodec.encrypt(apiKey, key, aad)

        assertTrue(AesGcmSecretCodec.isEncryptedPayload(encrypted))
        assertFalse(encrypted.contains(apiKey))
        assertFalse(encrypted.contains("AIzaSy"))
        assertEquals(apiKey, AesGcmSecretCodec.decrypt(encrypted, key, aad))
    }

    @Test
    fun encryptingSameKeyTwiceProducesDistinctRandomCiphertexts() {
        val key = generateTestKey()
        val apiKey = "AIzaSySameKeyDifferentNonce99999"

        val c1 = AesGcmSecretCodec.encrypt(apiKey, key)
        val c2 = AesGcmSecretCodec.encrypt(apiKey, key)

        assertNotEquals(c1, c2)
        assertEquals(apiKey, AesGcmSecretCodec.decrypt(c1, key))
        assertEquals(apiKey, AesGcmSecretCodec.decrypt(c2, key))
    }

    @Test(expected = AEADBadTagException::class)
    fun tamperedCiphertextFailsAuthentication() {
        val key = generateTestKey()
        val encrypted = AesGcmSecretCodec.encrypt("AIzaSyTamperCheckKey0001", key, "aad-1")
        val parts = encrypted.split(':')
        val tamperedBody = parts[2].replaceFirstChar { if (it == 'A') 'B' else 'A' }
        val tampered = "${parts[0]}:${parts[1]}:$tamperedBody"

        AesGcmSecretCodec.decrypt(tampered, key, "aad-1")
    }

    @Test(expected = AEADBadTagException::class)
    fun wrongKeyOrWrongAssociatedDataFailsDecryption() {
        val key1 = generateTestKey()
        val key2 = generateTestKey()
        val encrypted = AesGcmSecretCodec.encrypt("AIzaSyWrongKeyCheck", key1, "aad-correct")

        AesGcmSecretCodec.decrypt(encrypted, key2, "aad-correct")
    }

    @Test
    fun malformedOrLegacyPlaintextPayloadReturnsNull() {
        val key = generateTestKey()
        assertFalse(AesGcmSecretCodec.isEncryptedPayload("AIzaSyLegacyPlaintextKey"))
        assertNull(AesGcmSecretCodec.decrypt("AIzaSyLegacyPlaintextKey", key))
        assertNull(AesGcmSecretCodec.decrypt("", key))
    }
}
