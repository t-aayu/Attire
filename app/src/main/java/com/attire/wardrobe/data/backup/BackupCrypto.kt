package com.attire.wardrobe.data.backup

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Portable AES-256-GCM + PBKDF2-HMAC-SHA256 encryption for `.attirebackup` archives.
 *
 * Binary format (version 1):
 * - Magic: 4 bytes ("ATTB")
 * - Format version: 1 byte (1)
 * - Flags: 1 byte (0x01 = encrypted)
 * - PBKDF2 iterations: 4 bytes (big-endian int)
 * - Salt: 16 bytes
 * - Nonce: 12 bytes
 * - Ciphertext + 16-byte GCM tag (with the 38-byte header authenticated as AAD)
 */
object BackupCrypto {
    private val MAGIC = byteArrayOf('A'.code.toByte(), 'T'.code.toByte(), 'T'.code.toByte(), 'B'.code.toByte())
    private const val FORMAT_VERSION: Byte = 1
    private const val FLAG_ENCRYPTED: Byte = 0x01
    private const val SALT_BYTES = 16
    private const val NONCE_BYTES = 12
    private const val GCM_TAG_BITS = 128
    private const val KEY_BITS = 256
    const val DEFAULT_PBKDF2_ITERATIONS = 120_000

    sealed class CryptoException(message: String, cause: Throwable? = null) : Exception(message, cause)
    class InvalidPasswordException(cause: Throwable? = null) :
        CryptoException("Incorrect backup password or tampered archive.", cause)
    class UnsupportedFormatException(message: String) : CryptoException(message)
    class CorruptedArchiveException(message: String, cause: Throwable? = null) :
        CryptoException(message, cause)

    fun isEncryptedContainer(prefixBytes: ByteArray): Boolean {
        return prefixBytes.size >= 4 &&
            prefixBytes[0] == MAGIC[0] &&
            prefixBytes[1] == MAGIC[1] &&
            prefixBytes[2] == MAGIC[2] &&
            prefixBytes[3] == MAGIC[3]
    }

    fun isZipContainer(prefixBytes: ByteArray): Boolean {
        return prefixBytes.size >= 4 &&
            prefixBytes[0] == 0x50.toByte() &&
            prefixBytes[1] == 0x4B.toByte() &&
            prefixBytes[2] == 0x03.toByte() &&
            prefixBytes[3] == 0x04.toByte()
    }

    fun encrypt(
        plainZipBytes: ByteArray,
        password: CharArray,
        iterations: Int = DEFAULT_PBKDF2_ITERATIONS
    ): ByteArray {
        require(password.isNotEmpty()) { "Backup password must not be empty." }
        val rng = SecureRandom()
        val salt = ByteArray(SALT_BYTES).also { rng.nextBytes(it) }
        val nonce = ByteArray(NONCE_BYTES).also { rng.nextBytes(it) }
        val key = deriveKey(password, salt, iterations)

        val headerOut = ByteArrayOutputStream(38)
        DataOutputStream(headerOut).use { dos ->
            dos.write(MAGIC)
            dos.writeByte(FORMAT_VERSION.toInt())
            dos.writeByte(FLAG_ENCRYPTED.toInt())
            dos.writeInt(iterations)
            dos.write(salt)
            dos.write(nonce)
        }
        val header = headerOut.toByteArray()

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, nonce))
        cipher.updateAAD(header)
        val cipherBytes = cipher.doFinal(plainZipBytes)

        return ByteArray(header.size + cipherBytes.size).apply {
            System.arraycopy(header, 0, this, 0, header.size)
            System.arraycopy(cipherBytes, 0, this, header.size, cipherBytes.size)
        }
    }

    fun encryptStream(
        plainInput: InputStream,
        encryptedOutput: OutputStream,
        password: CharArray,
        iterations: Int = DEFAULT_PBKDF2_ITERATIONS
    ) {
        val plainBytes = plainInput.readBytes()
        val encrypted = encrypt(plainBytes, password, iterations)
        encryptedOutput.write(encrypted)
        encryptedOutput.flush()
    }

    fun decrypt(
        encryptedBytes: ByteArray,
        password: CharArray
    ): ByteArray {
        if (encryptedBytes.size < 38 + 16) {
            throw CorruptedArchiveException("Archive is too short to be a valid encrypted backup.")
        }
        val dis = DataInputStream(ByteArrayInputStream(encryptedBytes))
        val magic = ByteArray(4).also { dis.readFully(it) }
        if (!magic.contentEquals(MAGIC)) {
            throw UnsupportedFormatException("Not an Attire encrypted backup header.")
        }
        val version = dis.readByte()
        if (version != FORMAT_VERSION) {
            throw UnsupportedFormatException("Unsupported encrypted backup format version: $version")
        }
        val flags = dis.readByte()
        if (flags != FLAG_ENCRYPTED) {
            throw UnsupportedFormatException("Unsupported backup flags: $flags")
        }
        val iterations = dis.readInt()
        if (iterations !in 10_000..1_000_000) {
            throw CorruptedArchiveException("Invalid KDF iteration count: $iterations")
        }
        val salt = ByteArray(SALT_BYTES).also { dis.readFully(it) }
        val nonce = ByteArray(NONCE_BYTES).also { dis.readFully(it) }

        val header = encryptedBytes.copyOfRange(0, 38)
        val cipherBytes = encryptedBytes.copyOfRange(38, encryptedBytes.size)
        val key = deriveKey(password, salt, iterations)

        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, nonce))
            cipher.updateAAD(header)
            cipher.doFinal(cipherBytes)
        } catch (e: AEADBadTagException) {
            throw InvalidPasswordException(e)
        } catch (e: Exception) {
            throw CorruptedArchiveException("Failed to decrypt backup archive.", e)
        }
    }

    private fun deriveKey(password: CharArray, salt: ByteArray, iterations: Int): SecretKey {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(password, salt, iterations, KEY_BITS)
        return try {
            val secret = factory.generateSecret(spec)
            SecretKeySpec(secret.encoded, "AES")
        } finally {
            spec.clearPassword()
        }
    }
}

interface BackupCredentialStore {
    fun saveAutoBackupPassword(password: String)
    fun getAutoBackupPassword(): String?
    fun hasAutoBackupPassword(): Boolean
    fun clearAutoBackupPassword()
}

/**
 * Stores the automatic-backup password locally encrypted with Android Keystore AES-GCM.
 * Never persisted in plaintext and never included in portable `.attirebackup` files.
 */
class AndroidKeystoreBackupCredentialStore(
    private val context: Context
) : BackupCredentialStore {

    private val payloadFile: File
        get() = File(context.filesDir, PAYLOAD_FILE)

    override fun saveAutoBackupPassword(password: String) {
        val trimmed = password
        if (trimmed.isEmpty()) {
            clearAutoBackupPassword()
            return
        }
        val secretKey = getOrCreateKey()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(trimmed.toByteArray(Charsets.UTF_8))
        val out = ByteArray(1 + iv.size + ciphertext.size)
        out[0] = iv.size.toByte()
        System.arraycopy(iv, 0, out, 1, iv.size)
        System.arraycopy(ciphertext, 0, out, 1 + iv.size, ciphertext.size)
        payloadFile.writeBytes(out)
    }

    override fun getAutoBackupPassword(): String? {
        val file = payloadFile
        if (!file.exists()) return null
        return runCatching {
            val data = file.readBytes()
            if (data.size < 2) return null
            val ivLen = data[0].toInt() and 0xFF
            if (data.size <= 1 + ivLen) return null
            val iv = data.copyOfRange(1, 1 + ivLen)
            val ciphertext = data.copyOfRange(1 + ivLen, data.size)
            val key = getExistingKey() ?: return null
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        }.getOrNull()
    }

    override fun hasAutoBackupPassword(): Boolean = getAutoBackupPassword() != null

    override fun clearAutoBackupPassword() {
        payloadFile.delete()
    }

    private fun getExistingKey(): SecretKey? {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        return ks.getKey(KEY_ALIAS, null) as? SecretKey
    }

    private fun getOrCreateKey(): SecretKey {
        getExistingKey()?.let { return it }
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
        private const val KEY_ALIAS = "attire_auto_backup_cred_v1"
        private const val PAYLOAD_FILE = "backup_cred.enc"
    }
}
