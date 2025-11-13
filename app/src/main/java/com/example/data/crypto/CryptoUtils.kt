package com.example.data.crypto

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.security.SecureRandom
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

object CryptoUtils {

    private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val PIN_ITERATIONS = 310_000
    private const val BACKUP_ITERATIONS = 600_000
    private const val KEY_LENGTH = 256
    private const val GCM_IV_LENGTH = 12
    private const val GCM_TAG_LENGTH = 128
    private const val SALT_LENGTH = 16
    private val WRBK_MAGIC = "WRBK".toByteArray(Charsets.US_ASCII)

    private val secureRandom = SecureRandom()

    fun encodeBase64(bytes: ByteArray): String {
        return try {
            java.util.Base64.getEncoder().encodeToString(bytes)
        } catch (_: Throwable) {
            android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
        }
    }

    fun decodeBase64(str: String): ByteArray {
        return try {
            java.util.Base64.getDecoder().decode(str.trim())
        } catch (_: Throwable) {
            android.util.Base64.decode(str.trim(), android.util.Base64.NO_WRAP)
        }
    }

    fun generateSalt(): String {
        val salt = ByteArray(SALT_LENGTH)
        secureRandom.nextBytes(salt)
        return encodeBase64(salt)
    }

    fun hashPin(pin: String, saltBase64: String): String {
        val salt = decodeBase64(saltBase64)
        val spec = PBEKeySpec(pin.toCharArray(), salt, PIN_ITERATIONS, KEY_LENGTH)
        val factory = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM)
        val hash = factory.generateSecret(spec).encoded
        return encodeBase64(hash)
    }

    fun verifyPin(enteredPin: String, storedHashBase64: String, saltBase64: String): Boolean {
        val computedHash = hashPin(enteredPin, saltBase64)
        return computedHash == storedHashBase64
    }

    fun deriveKeyFromPassphrase(passphrase: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, BACKUP_ITERATIONS, KEY_LENGTH)
        val factory = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM)
        val keyBytes = factory.generateSecret(spec).encoded
        return SecretKeySpec(keyBytes, "AES")
    }

    fun encryptBackup(plainJson: String, passphrase: String): ByteArray {
        val salt = ByteArray(SALT_LENGTH)
        secureRandom.nextBytes(salt)

        val iv = ByteArray(GCM_IV_LENGTH)
        secureRandom.nextBytes(iv)

        val key = deriveKeyFromPassphrase(passphrase, salt)

        // GZIP compress JSON
        val bos = ByteArrayOutputStream()
        GZIPOutputStream(bos).use { gzip ->
            gzip.write(plainJson.toByteArray(Charsets.UTF_8))
        }
        val compressed = bos.toByteArray()

        // AES-256-GCM encryption
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        val spec = GCMParameterSpec(GCM_TAG_LENGTH, iv)
        cipher.init(Cipher.ENCRYPT_MODE, key, spec)

        // Header as AAD
        val headerBuffer = ByteBuffer.allocate(WRBK_MAGIC.size + 2 + 2 + salt.size + iv.size)
        headerBuffer.put(WRBK_MAGIC)
        headerBuffer.putShort(1.toShort()) // Format version
        headerBuffer.putShort(1.toShort()) // Schema version
        headerBuffer.put(salt)
        headerBuffer.put(iv)
        val headerBytes = headerBuffer.array()

        cipher.updateAAD(headerBytes)
        val ciphertext = cipher.doFinal(compressed)

        // Complete .wrbak file: Header + Ciphertext (with GCM tag appended)
        val finalBuffer = ByteBuffer.allocate(headerBytes.size + ciphertext.size)
        finalBuffer.put(headerBytes)
        finalBuffer.put(ciphertext)
        return finalBuffer.array()
    }

    fun decryptBackup(backupBytes: ByteArray, passphrase: String): String {
        val buffer = ByteBuffer.wrap(backupBytes)

        val magic = ByteArray(WRBK_MAGIC.size)
        buffer.get(magic)
        if (!magic.contentEquals(WRBK_MAGIC)) {
            throw IllegalArgumentException("Invalid backup file: header magic mismatch")
        }

        val formatVersion = buffer.short
        val schemaVersion = buffer.short

        val salt = ByteArray(SALT_LENGTH)
        buffer.get(salt)

        val iv = ByteArray(GCM_IV_LENGTH)
        buffer.get(iv)

        val headerSize = WRBK_MAGIC.size + 2 + 2 + salt.size + iv.size
        val headerBytes = backupBytes.copyOfRange(0, headerSize)
        val cipherBytes = backupBytes.copyOfRange(headerSize, backupBytes.size)

        val key = deriveKeyFromPassphrase(passphrase, salt)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        val spec = GCMParameterSpec(GCM_TAG_LENGTH, iv)
        cipher.init(Cipher.DECRYPT_MODE, key, spec)
        cipher.updateAAD(headerBytes)

        val decryptedGzip = cipher.doFinal(cipherBytes)

        // GZIP decompress
        val bis = ByteArrayInputStream(decryptedGzip)
        val decompressedBos = ByteArrayOutputStream()
        GZIPInputStream(bis).use { gzip ->
            gzip.copyTo(decompressedBos)
        }
        return decompressedBos.toString(Charsets.UTF_8.name())
    }
}
