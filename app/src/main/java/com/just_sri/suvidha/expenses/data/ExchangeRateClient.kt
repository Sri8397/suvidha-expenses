package com.just_sri.suvidha.expenses.data

import android.content.SharedPreferences
import com.just_sri.suvidha.expenses.domain.ExchangeRates
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

/**
 * Daily European Central Bank reference rates through Frankfurter (no API key). The request carries only a currency
 * code. Rates change once per working day, so the network is asked at most every [STALE_AFTER_MILLIS]; offline, the
 * last good copy is used.
 */
internal class ExchangeRateClient(
    private val prefs: SharedPreferences,
    private val http: OkHttpClient = OkHttpClient.Builder().callTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS).build(),
) {
    fun cached(): ExchangeRates? = prefs.getString(CACHE_KEY, null)?.let { runCatching { decode(JSONObject(it)) }.getOrNull() }

    /** Fresh rates when the cache is stale and the network answers; otherwise the cached copy (maybe null). */
    suspend fun refreshIfStale(nowMillis: Long): ExchangeRates? = withContext(Dispatchers.IO) {
        val current: ExchangeRates? = cached()
        if (current != null && nowMillis - current.fetchedAtMillis < STALE_AFTER_MILLIS) return@withContext current
        fetch(nowMillis)?.also { prefs.edit().putString(CACHE_KEY, encode(it).toString()).apply() } ?: current
    }

    private fun fetch(nowMillis: Long): ExchangeRates? = runCatching {
        val request: Request = Request.Builder().url("$ENDPOINT?base=$BASE_CODE").build()
        http.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@runCatching null
            val body: JSONObject = JSONObject(response.body?.string().orEmpty())
            ExchangeRates(BASE_CODE, body.getString("date"), nowMillis, readRates(body.getJSONObject("rates")))
        }
    }.getOrNull()

    private fun encode(rates: ExchangeRates): JSONObject = JSONObject().put("base", rates.baseCode).put("date", rates.rateDate)
        .put("fetchedAt", rates.fetchedAtMillis).put("rates", JSONObject(rates.rates))

    private fun decode(json: JSONObject): ExchangeRates =
        ExchangeRates(json.getString("base"), json.getString("date"), json.getLong("fetchedAt"), readRates(json.getJSONObject("rates")))

    private fun readRates(json: JSONObject): Map<String, Double> = json.keys().asSequence().associateWith { key: String -> json.getDouble(key) }

    private companion object {
        const val ENDPOINT: String = "https://api.frankfurter.dev/v1/latest"
        const val BASE_CODE: String = "EUR"
        const val CACHE_KEY: String = "fx_rates_v2"
        const val TIMEOUT_SECONDS: Long = 10
        const val STALE_AFTER_MILLIS: Long = 12 * 60 * 60 * 1000L
    }
}
