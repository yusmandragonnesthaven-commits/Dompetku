package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Url
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class OpenErApiResponse(
  val result: String? = null,
  @Json(name = "time_last_update_utc") val timeLastUpdateUtc: String? = null,
  val rates: Map<String, Double>? = null,
)

@JsonClass(generateAdapter = true)
data class GoldApiResponse(
  val name: String? = null,
  val price: Double? = null,
  val symbol: String? = null,
  val updatedAt: String? = null,
)

@JsonClass(generateAdapter = true)
data class FawazCurrencyResponse(
  val date: String? = null,
  val xau: Map<String, Double>? = null,
  val xag: Map<String, Double>? = null,
  val usd: Map<String, Double>? = null,
)

interface MarketApiService {
  @GET
  suspend fun getExchangeRates(@Url url: String): OpenErApiResponse

  @GET
  suspend fun getMetalSpot(@Url url: String): GoldApiResponse

  @GET
  suspend fun getFawazRates(@Url url: String): FawazCurrencyResponse

  companion object {
    const val OPEN_ER_USD_URL = "https://open.er-api.com/v6/latest/USD"
    const val GOLD_API_XAU_URL = "https://api.gold-api.com/price/XAU"
    const val GOLD_API_XAG_URL = "https://api.gold-api.com/price/XAG"
    const val FAWAZ_XAU_URL = "https://cdn.jsdelivr.net/npm/@fawazahmed0/currency-api@latest/v1/currencies/xau.json"
    const val FAWAZ_XAG_URL = "https://cdn.jsdelivr.net/npm/@fawazahmed0/currency-api@latest/v1/currencies/xag.json"
    const val FAWAZ_USD_URL = "https://cdn.jsdelivr.net/npm/@fawazahmed0/currency-api@latest/v1/currencies/usd.json"

    fun create(): MarketApiService {
      val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()
      val moshi = com.squareup.moshi.Moshi.Builder().build()
      return Retrofit.Builder()
        .baseUrl("https://open.er-api.com/")
        .client(client)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(MarketApiService::class.java)
    }
  }
}
