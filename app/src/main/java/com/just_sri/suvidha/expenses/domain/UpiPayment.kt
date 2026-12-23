package com.just_sri.suvidha.expenses.domain

import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale

/**
 * A payer-started UPI payment (NPCI ended person-to-person collect requests in October 2025).
 * Suvidha only builds the `upi://pay` link; the payer's own UPI app moves the money and asks for the PIN.
 */
internal object UpiPayment {
    const val CURRENCY_CODE: String = "INR"
    private const val SCHEME_PREFIX: String = "upi://pay?"
    private const val MAX_NOTE_LENGTH: Int = 50
    private val UPI_ID_PATTERN: Regex = Regex("^[A-Za-z0-9._-]{2,256}@[A-Za-z][A-Za-z0-9.]{1,63}$")

    /** A UPI ID looks like `name@bank`. Spaces around it are ignored. */
    fun isValidUpiId(input: String): Boolean = UPI_ID_PATTERN.matches(input.trim())

    /** Returns null when the UPI ID is invalid or the amount is not positive. */
    fun buildUri(upiId: String, payeeName: String, amount: Double, note: String): String? {
        if (!isValidUpiId(upiId) || amount <= 0.0) return null
        val parameters: List<Pair<String, String>> = listOf(
            "pa" to upiId.trim(),
            "pn" to payeeName.trim(),
            "am" to String.format(Locale.US, "%.2f", amount),
            "cu" to CURRENCY_CODE,
            "tn" to note.trim().take(MAX_NOTE_LENGTH),
        )
        return SCHEME_PREFIX + parameters.filter { it.second.isNotEmpty() }.joinToString("&") { "${it.first}=${encode(it.second)}" }
    }

    private fun encode(value: String): String = URLEncoder.encode(value, StandardCharsets.UTF_8.name()).replace("+", "%20")
}
