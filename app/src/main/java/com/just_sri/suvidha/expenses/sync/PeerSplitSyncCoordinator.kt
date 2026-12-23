package com.just_sri.suvidha.expenses.sync

import com.just_sri.suvidha.expenses.engine.SyncConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class PeerSplitSyncCoordinator(
    private val peers: PeerSplitService,
    val config: SyncConfig = SyncConfig(),
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) {
    private val mutex = Mutex()
    private var inFlight: Deferred<PeerSplitSyncResult>? = null

    suspend fun syncInBackground(): PeerSplitSyncResult {
        return mutex.withLock {
            val existing = inFlight
            if (existing != null && existing.isActive) {
                existing
            } else {
                val created = scope.async {
                    try {
                        peers.sync()
                    } finally {
                        mutex.withLock {
                            if (inFlight === this) inFlight = null
                        }
                    }
                }
                inFlight = created
                created
            }
        }.await()
    }
}
