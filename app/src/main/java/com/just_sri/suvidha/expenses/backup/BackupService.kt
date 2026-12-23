package com.just_sri.suvidha.expenses.backup

import android.content.Context
import com.just_sri.suvidha.expenses.data.ExpenseDatabase
import com.just_sri.suvidha.expenses.identity.NostrIdentityStore
import com.just_sri.suvidha.expenses.identity.UsernameService
import com.just_sri.suvidha.expenses.mls.EncryptedKeyPackageBundleStore
import com.just_sri.suvidha.expenses.mls.EncryptedMlsGroupStateStore
import com.just_sri.suvidha.expenses.sync.PeerSplitService
import com.just_sri.suvidha.expenses.sync.PeerSplitSyncScheduler
import java.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Encrypted backup bytes and the fingerprint of the contents they hold. */
internal class ExportedBackup(val bytes: ByteArray, val fingerprint: String)

internal class BackupService(context: Context, database: ExpenseDatabase, private val peers: PeerSplitService) {
    private val appContext = context.applicationContext
    private val repo = ExpenseBackupRepository(database)
    private val identityStore = NostrIdentityStore(context)
    private val mlsStore = EncryptedMlsGroupStateStore(context)
    private val keyPackageStore = EncryptedKeyPackageBundleStore(context)
    private val profileStore = BackupProfileStore(appContext, UsernameService(appContext, peers.identityStore, peers.relay))

    /** Encrypted backup bytes for a manual backup; always written. Wipes [secret]. */
    suspend fun export(secret: CharArray): ByteArray = try {
        checkNotNull(encryptedExport(null) { plain: ByteArray -> EncryptedBackup.encrypt(plain, secret.copyOf()) }).bytes
    } finally { secret.fill('\u0000') }

    /** Scheduled backup with the cached key; null when the contents still match [lastFingerprint], so nothing is written. */
    suspend fun exportIfChanged(key: EncryptedBackup.DerivedKey, lastFingerprint: String?): ExportedBackup? =
        encryptedExport(lastFingerprint) { plain: ByteArray -> EncryptedBackup.encryptWithKey(plain, key) }

    private suspend fun encryptedExport(skipFingerprint: String?, encrypt: (ByteArray) -> ByteArray): ExportedBackup? = peers.operationMutex.withLock {
        withContext(Dispatchers.IO) {
            val snapshot: AppBackupSnapshot = captureSnapshot()
            val fingerprint: String = BackupFingerprint.of(snapshot)
            if (fingerprint == skipFingerprint) return@withContext null
            val plain: ByteArray = BackupJsonCodec.encode(snapshot)
            try { ExportedBackup(encrypt(plain), fingerprint) } finally { plain.fill(0) }
        }
    }

    private suspend fun captureSnapshot(): AppBackupSnapshot {
        val material = capture()
        return try {
            repo.createSnapshot(
                identityPrivateKeyHex = material.identity?.joinToString("") { "%02x".format(it) },
                mlsGroupStates = material.groups.map { (id, state) -> BackupMlsGroupState(id, encode(state)) },
                transportStateBase64 = material.transport?.let(::encode),
                keyPackageBundleBase64 = material.keyPackage?.let(::encode),
                profile = profileStore.capture())
        } finally { material.wipe() }
    }

    suspend fun restore(snapshot: AppBackupSnapshot) = peers.operationMutex.withLock {
        withContext(Dispatchers.IO) {
            val previous = capture()
            var imported: RecoveryMaterial? = null
            try {
                imported = RecoveryMaterial(snapshot.identityPrivateKeyHex?.let { hex -> ByteArray(hex.length / 2) { i -> hex.substring(i * 2, i * 2 + 2).toInt(16).toByte() } },
                    snapshot.mlsGroupStates.associate { it.groupId to Base64.getDecoder().decode(it.encodedStateBase64) },
                    snapshot.transportStateBase64?.let { Base64.getDecoder().decode(it) },
                    snapshot.keyPackageBundleBase64?.let { Base64.getDecoder().decode(it) })
                try {
                    apply(imported)
                    repo.replaceWith(snapshot)
                } catch (failure: Exception) {
                    try { apply(previous) } catch (rollback: Exception) { failure.addSuppressed(rollback) }
                    throw failure
                }
            } finally { previous.wipe(); imported?.wipe() }
            snapshot.profile?.let(profileStore::apply)
            PeerSplitSyncScheduler.request(appContext, afterChange = true)
        }
    }

    private suspend fun capture() = RecoveryMaterial(identityStore.exportPrivateKeyForEncryptedBackup(),
        mlsStore.exportAllForRecovery(), mlsStore.transportStore.exportForRecovery(), keyPackageStore.load())

    private suspend fun apply(material: RecoveryMaterial) {
        if (material.identity == null) identityStore.clear() else identityStore.restorePrivateKeyFromEncryptedBackup(material.identity)
        mlsStore.replaceAllFromRecovery(material.groups)
        mlsStore.transportStore.replaceFromRecovery(material.transport)
        if (material.keyPackage == null) keyPackageStore.delete() else keyPackageStore.save(material.keyPackage)
    }

    private fun encode(bytes: ByteArray) = Base64.getEncoder().encodeToString(bytes)
    private data class RecoveryMaterial(val identity: ByteArray?, val groups: Map<String, ByteArray>, val transport: ByteArray?, val keyPackage: ByteArray?) {
        fun wipe() { identity?.fill(0); groups.values.forEach { it.fill(0) }; transport?.fill(0); keyPackage?.fill(0) }
    }
}
