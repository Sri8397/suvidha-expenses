package com.just_sri.suvidha.expenses.ui.screens

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.just_sri.suvidha.expenses.domain.NameLimits
import com.just_sri.suvidha.expenses.identity.UsernameService
import com.just_sri.suvidha.expenses.ui.components.CountedTextField
import com.just_sri.suvidha.expenses.ui.theme.Green
import com.just_sri.suvidha.expenses.ui.theme.Muted
import kotlinx.coroutines.delay

private val RESERVED_USERNAMES: Set<String> = setOf("admin", "suvidha", "root", "support", "official", "help")
private const val AVAILABILITY_DELAY_MS: Long = 350
private val USERNAME_RULES: String = "${NameLimits.USERNAME_MIN}–${NameLimits.USERNAME_MAX} characters, a–z, 0–9 or _"

/** The username being edited in Edit profile; it is claimed only when the whole profile is saved. */
@Stable
internal class UsernameDraft(val initial: String) {
    var input: String by mutableStateOf(initial)
    var availability: UsernameService.Availability? by mutableStateOf(null)
    var isChecking: Boolean by mutableStateOf(false)
    var saveError: String? by mutableStateOf(null)
    val isChanged: Boolean get() = input != initial
    val isTooShort: Boolean get() = input.length < NameLimits.USERNAME_MIN
    val isReserved: Boolean get() = input in RESERVED_USERNAMES
    val isTaken: Boolean get() = isReserved || availability is UsernameService.Availability.Taken
    val canSave: Boolean get() = !isChanged || (!isTooShort && !isTaken && !isChecking)
    /** The new username to claim, or null when it did not change. */
    val changedValue: String? get() = input.takeIf { isChanged }
}

@Composable
internal fun rememberUsernameDraft(current: String?, checkAvailability: suspend (String) -> UsernameService.Availability): UsernameDraft {
    val draft: UsernameDraft = remember(current) { UsernameDraft(current?.removePrefix("@")?.lowercase()?.trim().orEmpty()) }
    LaunchedEffect(draft.input) { checkDraft(draft, checkAvailability) }
    return draft
}

private suspend fun checkDraft(draft: UsernameDraft, checkAvailability: suspend (String) -> UsernameService.Availability) {
    draft.saveError = null
    draft.availability = null
    draft.isChecking = false
    if (!draft.isChanged || draft.isTooShort || draft.isReserved) return
    draft.isChecking = true
    delay(AVAILABILITY_DELAY_MS)
    draft.availability = runCatching { checkAvailability(draft.input) }.getOrNull()
    draft.isChecking = false
}

private fun cleanUsername(value: String): String = value.lowercase().filter { it in 'a'..'z' || it in '0'..'9' || it == '_' }

private fun usernameStatus(draft: UsernameDraft): String = when {
    draft.saveError != null -> draft.saveError.orEmpty()
    !draft.isChanged -> USERNAME_RULES
    draft.isTooShort -> "Minimum ${NameLimits.USERNAME_MIN} characters"
    draft.isTaken -> "Username is already taken"
    draft.isChecking -> "Checking availability…"
    else -> "Username is available"
}

@Composable
private fun usernameStatusColor(draft: UsernameDraft): Color = when {
    !draft.isChanged || draft.isChecking -> Muted
    else -> Green
}

/** Same field style as Display name: label, status on the left and character count on the right. */
@Composable
internal fun UsernameField(draft: UsernameDraft, onDone: () -> Unit) {
    val isError: Boolean = draft.saveError != null || (draft.isChanged && (draft.isTooShort || draft.isTaken))
    CountedTextField(
        value = draft.input,
        onChange = { draft.input = cleanUsername(it) },
        label = "Username",
        maxLength = NameLimits.USERNAME_MAX,
        status = usernameStatus(draft),
        statusColor = usernameStatusColor(draft),
        isError = isError,
        prefix = "@",
        keyboard = KeyboardOptions(keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Done, autoCorrectEnabled = false),
        keyboardActions = KeyboardActions(onDone = { onDone() })
    )
}
