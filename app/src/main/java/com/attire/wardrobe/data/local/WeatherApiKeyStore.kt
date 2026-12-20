package com.attire.wardrobe.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.nio.ByteBuffer
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

interface ApiKeyStore {
    fun getKey(): String?
    fun saveKey(apiKey: String)
    fun clearKey()
    fun hasKey(): Boolean = !getKey().isNullOrBlank()
}

/**
 * Stores the user-supplied WeatherAPI key using Android Keystore AES-GCM encryption
 * in app-private storage. Never logs or exposes the key in plain DataStore/Room/backups.
 */
class AndroidKeystoreApiKeyStore(private val context: Context) : ApiKeyStore {

    private val keyFile: File
        get() = File(context.filesDir, KEY_FILE_NAME)

    override fun getKey(): String? {
        val file = keyFile
        if (!file.exists()) return null
        return try {
            val bytes = file.readBytes()
            if (bytes.size <= GCM_IV_LENGTH + 4) {
                file.delete()
                return null
            }
            val buffer = ByteBuffer.wrap(bytes)
            val iv = ByteArray(GCM_IV_LENGTH)
            buffer.get(iv)
            val cipherText = ByteArray(buffer.remaining())
            buffer.get(cipherText)

            val secretKey = getOrCreateSecretKey()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(cipherText), Charsets.UTF_8).trim().takeIf { it.isNotEmpty() }
        } catch (_: Exception) {
            // Keystore invalidation or corrupted payload: clear and ask user to re-enter
            file.delete()
            null
        }
    }

    override fun saveKey(apiKey: String) {
        val trimmed = apiKey.trim()
        if (trimmed.isEmpty()) {
            clearKey()
            return
        }
        val secretKey = getOrCreateSecretKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)
        val iv = cipher.iv
        val cipherText = cipher.doFinal(trimmed.toByteArray(Charsets.UTF_8))

        val payload = ByteBuffer.allocate(iv.size + cipherText.size)
            .put(iv)
            .put(cipherText)
            .array()

        keyFile.writeBytes(payload)
    }

    override fun clearKey() {
        if (keyFile.exists()) {
            keyFile.delete()
        }
    }

    private fun getOrCreateSecretKey(): SecretKey {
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
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "attire_weather_api_key_v1"
        private const val KEY_FILE_NAME = "weather_key.enc"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_IV_LENGTH = 12
        private const val GCM_TAG_BITS = 128
    }
}
