package com.just_sri.suvidha.expenses.service

import com.just_sri.suvidha.expenses.domain.InviteLink
import com.just_sri.suvidha.expenses.domain.Nip05
import com.just_sri.suvidha.expenses.domain.Username
import java.util.Locale

internal data class ResolvedFriendIdentity(val publicId: String, val username: String? = null)

/** Normalizes every supported identity input; username resolution retains pin protection. */
internal class FriendIdentityResolver(
    private val resolveUsername: suspend (String) -> String,
    private val resolveAddress: suspend (String) -> String,
    private val pinUsername: (String, String) -> Unit,
) {
    fun isValid(input: String): Boolean = InviteLink.parse(input) != null ||
        PUBLIC_ID_PATTERN.matches(input.trim().lowercase(Locale.ROOT)) ||
        Username.isValid(input) || Nip05.looksLikeAddress(input)

    suspend fun resolve(input: String): ResolvedFriendIdentity {
        val text: String = input.trim()
        val invite: InviteLink.Invite? = InviteLink.parse(text)
        if (invite != null) return ResolvedFriendIdentity(invite.publicId)
        val key: String = text.lowercase(Locale.ROOT)
        if (PUBLIC_ID_PATTERN.matches(key)) return ResolvedFriendIdentity(key)
        if (Nip05.looksLikeAddress(text)) return checkedIdentity(resolveAddress(text))
        require(Username.isValid(text)) { INVALID_IDENTITY_MESSAGE }
        return checkedIdentity(resolveUsername(text), Username.canonical(text))
    }

    fun remember(identity: ResolvedFriendIdentity): Unit {
        identity.username?.let { username: String -> pinUsername(username, identity.publicId) }
    }

    private fun checkedIdentity(publicId: String, username: String? = null): ResolvedFriendIdentity {
        val key: String = publicId.trim().lowercase(Locale.ROOT)
        require(PUBLIC_ID_PATTERN.matches(key)) { "The username service returned an invalid public ID." }
        return ResolvedFriendIdentity(key, username)
    }

    companion object {
        val PUBLIC_ID_PATTERN: Regex = Regex("[0-9a-f]{64}")
        const val INVALID_IDENTITY_MESSAGE: String = "Enter a full 64-character public ID, an invite link, or a username (letters, numbers and _)."
    }
}
