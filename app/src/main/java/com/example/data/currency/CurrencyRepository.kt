package com.example.data.currency

import com.example.data.db.CurrencyRateDao
import com.example.data.db.CurrencyRateEntity
import com.example.data.prefs.PreferencesRepository
import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import java.util.concurrent.TimeUnit

data class ExchangeRateResponse(
    @Json(name = "result") val result: String? = null,
    @Json(name = "base_code") val baseCode: String? = null,
    @Json(name = "rates") val rates: Map<String, Double>? = null
)

interface ExchangeRateApi {
    @GET("v6/latest/USD")
    suspend fun getLatestUsdRates(): ExchangeRateResponse
}

sealed class RateRefreshStatus {
    data object Idle : RateRefreshStatus()
    data object Loading : RateRefreshStatus()
    data class LiveUpdated(val timestampMs: Long) : RateRefreshStatus()
    data class OfflineError(val message: String, val lastCachedMs: Long) : RateRefreshStatus()
}

class CurrencyRepository(
    private val dao: CurrencyRateDao,
    private val prefs: PreferencesRepository
) {
    private val api: ExchangeRateApi by lazy {
        val client = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
        val moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
        Retrofit.Builder()
            .baseUrl("https://open.er-api.com/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(ExchangeRateApi::class.java)
    }

    val cachedRates: Flow<List<CurrencyRateEntity>> = dao.getAllRates()

    val commonCurrencies: List<Pair<String, String>> = listOf(
        "USD" to "US Dollar",
        "EUR" to "Euro",
        "GBP" to "British Pound",
        "INR" to "Indian Rupee",
        "BDT" to "Bangladeshi Taka",
        "JPY" to "Japanese Yen",
        "CNY" to "Chinese Yuan",
        "AUD" to "Australian Dollar",
        "CAD" to "Canadian Dollar",
        "CHF" to "Swiss Franc",
        "SGD" to "Singapore Dollar",
        "AED" to "UAE Dirham",
        "SAR" to "Saudi Riyal",
        "MYR" to "Malaysian Ringgit",
        "KRW" to "South Korean Won",
        "TRY" to "Turkish Lira",
        "BRL" to "Brazilian Real",
        "MXN" to "Mexican Peso",
        "PKR" to "Pakistani Rupee",
        "IDR" to "Indonesian Rupiah"
    )

    suspend fun refreshLiveRates(): RateRefreshStatus {
        return try {
            val response = api.getLatestUsdRates()
            val ratesMap = response.rates
            if (response.result == "success" && !ratesMap.isNullOrEmpty()) {
                val now = System.currentTimeMillis()
                val entities = ratesMap.entries.map { (code, rate) ->
                    CurrencyRateEntity(code = code, rateFromUsd = rate, updatedAt = now)
                }
                dao.insertAll(entities)
                prefs.setCurrencyUpdated(now)
                RateRefreshStatus.LiveUpdated(now)
            } else {
                val last = dao.getLastUpdated() ?: 0L
                RateRefreshStatus.OfflineError("Unexpected response from exchange rate service", last)
            }
        } catch (e: Exception) {
            val last = dao.getLastUpdated() ?: 0L
            RateRefreshStatus.OfflineError(
                if (last > 0) "Offline — showing cached rates (not live)"
                else "No internet connection and no cached rates yet",
                last
            )
        }
    }
}
