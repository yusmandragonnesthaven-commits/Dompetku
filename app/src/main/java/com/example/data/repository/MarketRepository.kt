package com.example.data.repository

import com.example.data.local.PreferencesManager
import com.example.data.model.CurrencyRateItem
import com.example.data.model.GoldPriceData
import com.example.data.model.KursEmasState
import com.example.data.remote.MarketApiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MarketRepository(
  private val api: MarketApiService,
  private val prefs: PreferencesManager,
) {
  private data class CurrencyMeta(val code: String, val name: String, val flag: String)

  private val trackedCurrencies = listOf(
    CurrencyMeta("USD", "Dolar AS", "🇺🇸"),
    CurrencyMeta("SGD", "Dolar Singapura", "🇸🇬"),
    CurrencyMeta("MYR", "Ringgit Malaysia", "🇲🇾"),
    CurrencyMeta("EUR", "Euro", "🇪🇺"),
    CurrencyMeta("GBP", "Poundsterling", "🇬🇧"),
    CurrencyMeta("JPY", "Yen Jepang", "🇯🇵"),
    CurrencyMeta("AUD", "Dolar Australia", "🇦🇺"),
    CurrencyMeta("SAR", "Riyal Saudi", "🇸🇦"),
    CurrencyMeta("CNY", "Yuan Tiongkok", "🇨🇳"),
    CurrencyMeta("KRW", "Won Korea", "🇰🇷"),
    CurrencyMeta("THB", "Baht Thailand", "🇹🇭"),
    CurrencyMeta("HKD", "Dolar Hong Kong", "🇭🇰"),
  )

  suspend fun fetchLatest(forceRefresh: Boolean = true): KursEmasState = withContext(Dispatchers.IO) {
    if (!forceRefresh) {
      loadCachedState()?.let { return@withContext it }
    }

    try {
      val ratesMap = fetchUsdRatesMap()
      val usdToIdr = ratesMap["IDR"] ?: throw IllegalStateException("Kurs IDR tidak tersedia")

      val items = trackedCurrencies.mapNotNull { meta ->
        val perUsd = ratesMap[meta.code] ?: return@mapNotNull null
        if (perUsd <= 0.0) return@mapNotNull null
        val idrPerUnit = if (meta.code == "USD") usdToIdr else usdToIdr / perUsd
        CurrencyRateItem(
          code = meta.code,
          name = meta.name,
          flag = meta.flag,
          idrPerUnit = idrPerUnit,
          unitPerUsd = perUsd,
        )
      }

      val (xauUsdOz, xagUsdOz) = fetchMetalsUsd(usdToIdr)
      val xauIdrPerGram24k = (xauUsdOz * usdToIdr) / TROY_OUNCE_GRAMS
      val xagIdrPerGram = (xagUsdOz * usdToIdr) / TROY_OUNCE_GRAMS
      // Antam retail physical gold typically carries ~9% minting/spread over spot, buyback ~-2% from retail
      val antamBuyEstimate = xauIdrPerGram24k * 1.09
      val antamBuybackEstimate = antamBuyEstimate * 0.91

      val gold = GoldPriceData(
        xauUsdPerOz = xauUsdOz,
        xauIdrPerGram24k = xauIdrPerGram24k,
        xagUsdPerOz = xagUsdOz,
        xagIdrPerGram = xagIdrPerGram,
        estimatedAntamBuyIdr = antamBuyEstimate,
        estimatedAntamBuybackIdr = antamBuybackEstimate,
      )

      val nowLabel = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID")).format(Date())
      val state = KursEmasState(
        isLoading = false,
        isFromCache = false,
        errorMessage = null,
        lastUpdatedLabel = nowLabel,
        usdToIdr = usdToIdr,
        rates = items,
        gold = gold,
      )
      saveCache(state)
      state
    } catch (e: Exception) {
      val cached = loadCachedState()
      if (cached != null) {
        cached.copy(
          isLoading = false,
          isFromCache = true,
          errorMessage = "Menampilkan data tersimpan (gagal memuat terbaru)",
        )
      } else {
        KursEmasState(
          isLoading = false,
          isFromCache = false,
          errorMessage = "Tidak dapat terhubung ke server kurs & emas. Periksa koneksi internet lalu coba lagi.",
        )
      }
    }
  }

  private suspend fun fetchUsdRatesMap(): Map<String, Double> {
    return try {
      val er = api.getExchangeRates(MarketApiService.OPEN_ER_USD_URL)
      val r = er.rates
      if (!r.isNullOrEmpty() && r["IDR"] != null) r
      else throw IllegalStateException("Empty ER rates")
    } catch (_: Exception) {
      val fw = api.getFawazRates(MarketApiService.FAWAZ_USD_URL)
      val raw = fw.usd ?: throw IllegalStateException("Fallback rates unavailable")
      raw.mapKeys { it.key.uppercase(Locale.US) }
    }
  }

  private suspend fun fetchMetalsUsd(usdToIdr: Double): Pair<Double, Double> {
    var xauUsd = 0.0
    var xagUsd = 0.0

    try {
      xauUsd = api.getMetalSpot(MarketApiService.GOLD_API_XAU_URL).price ?: 0.0
      xagUsd = api.getMetalSpot(MarketApiService.GOLD_API_XAG_URL).price ?: 0.0
    } catch (_: Exception) {
    }

    if (xauUsd <= 0.0) {
      try {
        val xauResp = api.getFawazRates(MarketApiService.FAWAZ_XAU_URL)
        val map = xauResp.xau
        xauUsd = map?.get("usd") ?: ((map?.get("idr") ?: 0.0) / usdToIdr)
      } catch (_: Exception) {
      }
    }

    if (xagUsd <= 0.0) {
      try {
        val xagResp = api.getFawazRates(MarketApiService.FAWAZ_XAG_URL)
        val map = xagResp.xag
        xagUsd = map?.get("usd") ?: ((map?.get("idr") ?: 0.0) / usdToIdr)
      } catch (_: Exception) {
      }
    }

    if (xauUsd <= 0.0) {
      throw IllegalStateException("Harga emas spot tidak tersedia")
    }
    return xauUsd to xagUsd
  }

  private suspend fun saveCache(state: KursEmasState) {
    val root = JSONObject().apply {
      put("lastUpdatedLabel", state.lastUpdatedLabel)
      put("usdToIdr", state.usdToIdr)
      val arr = JSONArray()
      state.rates.forEach { r ->
        arr.put(
          JSONObject().apply {
            put("code", r.code)
            put("name", r.name)
            put("flag", r.flag)
            put("idrPerUnit", r.idrPerUnit)
            put("unitPerUsd", r.unitPerUsd)
          }
        )
      }
      put("rates", arr)
      state.gold?.let { g ->
        put(
          "gold",
          JSONObject().apply {
            put("xauUsdPerOz", g.xauUsdPerOz)
            put("xauIdrPerGram24k", g.xauIdrPerGram24k)
            put("xagUsdPerOz", g.xagUsdPerOz)
            put("xagIdrPerGram", g.xagIdrPerGram)
            put("estimatedAntamBuyIdr", g.estimatedAntamBuyIdr)
            put("estimatedAntamBuybackIdr", g.estimatedAntamBuybackIdr)
          }
        )
      }
    }
    prefs.saveKursCache(root.toString())
  }

  private suspend fun loadCachedState(): KursEmasState? {
    val raw = prefs.loadKursCache() ?: return null
    return try {
      val root = JSONObject(raw)
      val ratesArr = root.optJSONArray("rates") ?: JSONArray()
      val items = buildList {
        for (i in 0 until ratesArr.length()) {
          val o = ratesArr.getJSONObject(i)
          add(
            CurrencyRateItem(
              code = o.getString("code"),
              name = o.getString("name"),
              flag = o.getString("flag"),
              idrPerUnit = o.getDouble("idrPerUnit"),
              unitPerUsd = o.getDouble("unitPerUsd"),
            )
          )
        }
      }
      val gObj = root.optJSONObject("gold")
      val gold = gObj?.let {
        GoldPriceData(
          xauUsdPerOz = it.getDouble("xauUsdPerOz"),
          xauIdrPerGram24k = it.getDouble("xauIdrPerGram24k"),
          xagUsdPerOz = it.optDouble("xagUsdPerOz", 0.0),
          xagIdrPerGram = it.optDouble("xagIdrPerGram", 0.0),
          estimatedAntamBuyIdr = it.getDouble("estimatedAntamBuyIdr"),
          estimatedAntamBuybackIdr = it.getDouble("estimatedAntamBuybackIdr"),
        )
      }
      KursEmasState(
        isLoading = false,
        isFromCache = true,
        lastUpdatedLabel = root.optString("lastUpdatedLabel", ""),
        usdToIdr = root.optDouble("usdToIdr", 0.0),
        rates = items,
        gold = gold,
      )
    } catch (_: Exception) {
      null
    }
  }

  companion object {
    const val TROY_OUNCE_GRAMS = 31.1034768
  }
}
