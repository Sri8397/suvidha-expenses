package com.just_sri.suvidha.expenses.identity

import android.content.Context
import com.just_sri.suvidha.expenses.data.PeerPhotoStore
import com.just_sri.suvidha.expenses.data.ProfileAvatarStore
import com.just_sri.suvidha.expenses.domain.ProfilePhoto
import com.just_sri.suvidha.expenses.sync.PeerSplitRelaySync
import com.vitorpamplona.quartz.nip01Core.core.Event
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Publishes your public profile photo and fetches other people's, in the same way as [UsernameService]. */
internal class ProfilePhotoService(
    context: Context,
    private val identityStore: NostrIdentityStore,
    private val relay: PeerSplitRelaySync,
    private val ownPhotos: ProfileAvatarStore,
    private val peerPhotos: PeerPhotoStore,
    private val nowSeconds: () -> Long = { System.currentTimeMillis() / 1000 },
) {
    private val prefs = context.applicationContext.getSharedPreferences("expense_settings", Context.MODE_PRIVATE)

    fun isSharing(): Boolean = prefs.getBoolean(KEY_SHARING, true)

    /** Turns sharing on or off; the change is published on the next [publishIfDue]. */
    fun setSharing(isEnabled: Boolean) {
        prefs.edit().putBoolean(KEY_SHARING, isEnabled).putBoolean(KEY_PENDING, true).apply()
    }

    /** Call after your photo changes or is removed. */
    fun markChanged() {
        prefs.edit().putBoolean(KEY_PENDING, true).apply()
    }

    /** Publishes when something changed, or every few weeks so relays that prune old events keep it. */
    suspend fun publishIfDue() {
        val isPending: Boolean = prefs.getBoolean(KEY_PENDING, prefs.getLong(KEY_PUBLISHED_AT, 0L) == 0L)
        if (!isPending && nowSeconds() - prefs.getLong(KEY_PUBLISHED_AT, 0L) < REPUBLISH_SECONDS) return
        ProfilePhoto.Size.entries.forEach { size: ProfilePhoto.Size -> publish(size, if (isSharing()) ownPhotos.encode(size) else null) }
        prefs.edit().putBoolean(KEY_PENDING, false).putLong(KEY_PUBLISHED_AT, nowSeconds()).apply()
    }

    /** Refreshes the small photos of [keys] at most every few hours; returns true when anything was fetched. */
    suspend fun refreshSmallIfDue(keys: List<String>): Boolean {
        if (keys.isEmpty() || nowSeconds() - prefs.getLong(KEY_FETCHED_AT, 0L) < REFRESH_SECONDS) return false
        fetch(keys, ProfilePhoto.Size.SMALL)
        prefs.edit().putLong(KEY_FETCHED_AT, nowSeconds()).apply()
        return true
    }

    /** Fetches and caches the photos of [keys] in [size]. */
    suspend fun fetch(keys: List<String>, size: ProfilePhoto.Size) {
        val events: List<Event> = relay.queryEach(ProfilePhoto.filter(keys, size)).flatMap { it.second.orEmpty() }
        val photos: List<ProfilePhoto.Photo> = events.filter { it.pubKey in keys }
            .mapNotNull { ProfilePhoto.parse(it.pubKey, it.kind, it.tags, it.content, it.createdAt, size) }
        ProfilePhoto.latestByAuthor(photos).forEach { (key: String, photo: ProfilePhoto.Photo) -> peerPhotos.save(key, size, photo.jpeg) }
    }

    fun forget() {
        prefs.edit().remove(KEY_SHARING).remove(KEY_PENDING).remove(KEY_PUBLISHED_AT).remove(KEY_FETCHED_AT).apply()
        peerPhotos.clear()
    }

    private suspend fun publish(size: ProfilePhoto.Size, jpeg: ByteArray?) {
        val event: Event = withContext(Dispatchers.IO) {
            identityStore.getOrCreate().signer.sign<Event>(nowSeconds(), ProfilePhoto.KIND, ProfilePhoto.tags(size), ProfilePhoto.content(jpeg))
        }
        if (relay.publishAcks(event) == 0) throw IllegalStateException("Could not share your profile photo. It will retry later.")
    }

    private companion object {
        const val KEY_SHARING = "profile_photo_sharing"
        const val KEY_PENDING = "profile_photo_publish_pending"
        const val KEY_PUBLISHED_AT = "profile_photo_published_at"
        const val KEY_FETCHED_AT = "profile_photo_fetched_at"
        const val REPUBLISH_SECONDS = 14L * 24 * 3600
        const val REFRESH_SECONDS = 6L * 3600
    }
}
