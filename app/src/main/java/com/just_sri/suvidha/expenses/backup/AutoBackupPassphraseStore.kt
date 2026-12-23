package com.just_sri.suvidha.expenses.backup

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.nio.ByteBuffer
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Keeps the scheduled-backup passphrase encrypted with a non-exportable Android Keystore key,
 * so automatic backups can run while the app is closed. The passphrase is never stored in plain text.
 */
internal class AutoBackupPassphraseStore(private val context: Context) {
    private val file: File = File(context.noBackupFilesDir, "backup/auto-passphrase.v1")
    /** The key derived from the passphrase, also Keystore-encrypted, so scheduled backups skip the slow PBKDF2 step. */
    private val keyFile: File = File(context.noBackupFilesDir, "backup/auto-key.v1")

    @Synchronized
    fun save(passphrase: CharArray) {
        val plain: ByteArray = String(passphrase).toByteArray(Charsets.UTF_8)
        val encrypted: ByteArray = try { encrypt(plain) } finally { plain.fill(0) }
        writeAtomically(file, encrypted)
        keyFile.delete()
        BackupStatusStore.clearFingerprint(context)
    }

    /** The cached derived key, created from the saved passphrase on first use; null when no passphrase is saved. */
    @Synchronized
    fun loadOrCreateKey(): EncryptedBackup.DerivedKey? {
        if (keyFile.exists()) runCatching { decodeKey(decrypt(keyFile.readBytes())) }.getOrNull()?.let { return it }
        val derived: EncryptedBackup.DerivedKey = EncryptedBackup.deriveKey(load() ?: return null)
        val plain: ByteArray = encodeKey(derived)
        try { writeAtomically(keyFile, encrypt(plain)) } finally { plain.fill(0) }
        return derived
    }

    private fun encodeKey(derived: EncryptedBackup.DerivedKey): ByteArray =
        ByteBuffer.allocate(Int.SIZE_BYTES + derived.salt.size + derived.key.size).putInt(derived.iterations).put(derived.salt).put(derived.key).array()

    private fun decodeKey(plain: ByteArray): EncryptedBackup.DerivedKey = try {
        val buffer: ByteBuffer = ByteBuffer.wrap(plain)
        val iterations: Int = buffer.int
        val salt: ByteArray = ByteArray(SALT_BYTES).also(buffer::get)
        EncryptedBackup.DerivedKey(salt, iterations, ByteArray(buffer.remaining()).also(buffer::get))
    } finally { plain.fill(0) }

    private fun writeAtomically(target: File, encrypted: ByteArray) {
        target.parentFile?.mkdirs()
        val temp = File(target.parentFile, "${target.name}.tmp")
        try {
            temp.writeBytes(encrypted)
            Files.move(temp.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        } finally {
            encrypted.fill(0)
            temp.delete()
        }
    }

    fun exists(): Boolean = file.exists()

    @Synchronized
    fun load(): CharArray? {
        if (!file.exists()) return null
        val plain: ByteArray = decrypt(file.readBytes())
        return try { String(plain, Charsets.UTF_8).toCharArray() } finally { plain.fill(0) }
    }

    @Synchronized
    fun clear() {
        file.delete()
        keyFile.delete()
        KeyStore.getInstance("AndroidKeyStore").apply { load(null) }.deleteEntry(KEY_ALIAS)
    }

    private fun encrypt(plain: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, keystoreKey())
        val iv: ByteArray = cipher.iv
        require(iv.size == NONCE_BYTES) { "Unexpected Android Keystore nonce size." }
        return byteArrayOf(FORMAT_VERSION) + iv + cipher.doFinal(plain)
    }

    private fun decrypt(encoded: ByteArray): ByteArray {
        require(encoded.size > HEADER_BYTES && encoded[0] == FORMAT_VERSION) { "Invalid auto-backup passphrase file." }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, keystoreKey(), GCMParameterSpec(TAG_BITS, encoded.copyOfRange(1, HEADER_BYTES)))
        return cipher.doFinal(encoded, HEADER_BYTES, encoded.size - HEADER_BYTES)
    }

    private fun keystoreKey(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build(),
        )
        return generator.generateKey()
    }

    private companion object {
        const val KEY_ALIAS = "suvidha_auto_backup_passphrase_v1"
        const val FORMAT_VERSION: Byte = 1
        const val NONCE_BYTES = 12
        const val TAG_BITS = 128
        const val HEADER_BYTES = 1 + NONCE_BYTES
        const val SALT_BYTES = 16
    }
}
