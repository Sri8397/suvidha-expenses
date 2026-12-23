package com.just_sri.suvidha.expenses.constants

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.roundToLong

/** Spend categories; "Other" is always last and cannot be removed. */
val defaultExpenseCategories = listOf(
    "Rent", "Utilities", "Food", "Transport", "Health", "Shopping", "Other"
)

/** Earn categories. Older versions mixed "Salary" and "Earn" into the spend list; they move here on first load. */
val defaultIncomeCategories = listOf("Salary", "Earn")

val LocalCurrency = compositionLocalOf { "₹" }

val supportedCurrencies = listOf(
    "₹" to "₹  Rupee",
    "$" to "$  Dollar",
    "€" to "€  Euro",
    "£" to "£  Pound",
    "¥" to "¥  Yen / Yuan",
    "₩" to "₩  Won",
    "CHF" to "CHF  Franc",
    "AED" to "AED  Dirham",
    "฿" to "฿  Baht",
    "₱" to "₱  Peso",
    "₫" to "₫  Dong",
    "kr" to "kr  Krona / Krone"
)

val currencyCodeToSymbol = mapOf(
    "INR" to "₹",
    "USD" to "$",
    "EUR" to "€",
    "GBP" to "£",
    "JPY" to "¥",
    "KRW" to "₩",
    "CHF" to "CHF",
    "AED" to "AED",
    "THB" to "฿",
    "PHP" to "₱",
    "VND" to "₫",
    "SEK" to "kr",
)

val symbolToCurrencyCode = mapOf(
    "₹" to "INR",
    "$" to "USD",
    "€" to "EUR",
    "£" to "GBP",
    "¥" to "JPY",
    "₩" to "KRW",
    "CHF" to "CHF",
    "AED" to "AED",
    "฿" to "THB",
    "₱" to "PHP",
    "₫" to "VND",
    "kr" to "SEK",
)

fun currencySymbol(currencyCodeOrSymbol: String): String {
    symbolToCurrencyCode[currencyCodeOrSymbol]?.let { return currencyCodeOrSymbol }
    currencyCodeToSymbol[currencyCodeOrSymbol]?.let { return it }
    return runCatching { java.util.Currency.getInstance(currencyCodeOrSymbol).symbol }.getOrDefault(currencyCodeOrSymbol)
}

fun currencyCodeFor(symbolOrCode: String): String {
    symbolToCurrencyCode[symbolOrCode]?.let { return it }
    if (symbolOrCode.matches(Regex("[A-Z]{3}"))) return symbolOrCode
    return "INR"
}

val LocalZoneId = compositionLocalOf { ZoneId.systemDefault() }

data class TimezoneOption(
    val id: String,
    val continent: String,
    val city: String,
    val offsetString: String
)

private val timezoneContinents = setOf(
    "Africa", "America", "Antarctica", "Asia", "Atlantic", "Australia", "Europe", "Indian", "Pacific"
)

val timezoneIds: List<String> by lazy {
    ZoneId.getAvailableZoneIds()
        .filter { it.substringBefore('/') in timezoneContinents && '/' in it }
        .sortedWith(compareBy<String>({ it.substringBefore('/') }, { it.substringAfter('/').replace('_', ' ') }))
}

fun timezoneOption(id: String, now: Instant = Instant.now()): TimezoneOption {
    val offset = ZoneId.of(id).rules.getOffset(now)
    val continent = id.substringBefore('/')
    val city = id.substringAfter('/').replace('_', ' ')
    val offsetString = if (offset.totalSeconds == 0) "UTC" else "UTC${offset.id}"
    return TimezoneOption(id, continent, city, offsetString)
}

private const val PAISA_PER_RUPEE: Long = 100L
private const val GROUP_DIGITS_FIRST: Int = 3
private const val GROUP_DIGITS_REST: Int = 2

/** Groups whole rupees the Indian way: 1,13,882. The last three digits form one group, the rest group in pairs. */
fun groupIndian(whole: Long): String {
    val digits: String = whole.toString()
    if (digits.length <= GROUP_DIGITS_FIRST) return digits
    val tail: String = digits.takeLast(GROUP_DIGITS_FIRST)
    val head: String = digits.dropLast(GROUP_DIGITS_FIRST)
    return head.reversed().chunked(GROUP_DIGITS_REST).joinToString(",").reversed() + "," + tail
}

/** The one amount format for every screen: 1,13,882.50 with paisa, or 500 when the amount is whole rupees. */
fun money(value: Double): String {
    val totalPaisa: Long = abs(value * PAISA_PER_RUPEE).roundToLong()
    val sign: String = if (value < 0.0 && totalPaisa > 0L) "-" else ""
    val whole: String = groupIndian(totalPaisa / PAISA_PER_RUPEE)
    val paisa: Long = totalPaisa % PAISA_PER_RUPEE
    return if (paisa == 0L) sign + whole else sign + whole + "." + paisa.toString().padStart(2, '0')
}

/**
 * Fixed sheet sizes so every sheet of a kind looks the same: EXTRA_SMALL for plain confirmations and the
 * long-press message menu, SMALL for short action lists, MEDIUM for one input or a short form,
 * LARGE for a choice list, FULL for full forms.
 */
enum class SheetHeight(val fraction: Float) {
    FULL(1f),
    LARGE(0.8f),
    MEDIUM(0.6f),
    SMALL(0.4f),
    EXTRA_SMALL(0.2f),
}

/** Used when the system does not report a status bar height (for example before the first layout). */
val FALLBACK_STATUS_BAR_TOP: Dp = 24.dp

/** Space kept clear under scrolling lists so the floating add button never covers the last row's amount. */
val BOTTOM_ACTION_CLEARANCE: Dp = 96.dp
