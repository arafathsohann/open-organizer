package org.fossify.messages.organizer

import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** File layout: magic, 16-byte salt, 12-byte IV, AES-256-GCM ciphertext. */
object BackupCrypto {
    private val magic = "OOBK1".toByteArray()
    private const val SALT_SIZE = 16
    private const val IV_SIZE = 12
    private const val TAG_BITS = 128
    private const val ITERATIONS = 210_000
    private const val KEY_BITS = 256

    fun newSalt() = ByteArray(SALT_SIZE).also { SecureRandom().nextBytes(it) }

    fun deriveKey(password: CharArray, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password, salt, ITERATIONS, KEY_BITS)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }

    fun encrypt(plain: ByteArray, key: ByteArray, salt: ByteArray): ByteArray {
        val iv = ByteArray(IV_SIZE).also { SecureRandom().nextBytes(it) }
        return magic + salt + iv + cipher(Cipher.ENCRYPT_MODE, key, iv).doFinal(plain)
    }

    /** Throws if the file is not a backup, was altered, or the password is wrong. */
    fun decrypt(data: ByteArray, password: CharArray): ByteArray {
        val headerSize = magic.size + SALT_SIZE + IV_SIZE
        require(data.size > headerSize && data.copyOf(magic.size).contentEquals(magic))
        val salt = data.copyOfRange(magic.size, magic.size + SALT_SIZE)
        val iv = data.copyOfRange(magic.size + SALT_SIZE, headerSize)
        val cipher = cipher(Cipher.DECRYPT_MODE, deriveKey(password, salt), iv)
        return cipher.doFinal(data, headerSize, data.size - headerSize)
    }

    private fun cipher(mode: Int, key: ByteArray, iv: ByteArray) = Cipher.getInstance("AES/GCM/NoPadding").apply {
        init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(TAG_BITS, iv))
    }
}
