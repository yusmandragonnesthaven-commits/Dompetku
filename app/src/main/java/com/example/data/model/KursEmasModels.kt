package com.example.data.model

enum class GoldPurity(val label: String, val factor: Double, val desc: String) {
  K24("24K (999.9)", 1.0, "Emas Murni / Logam Mulia"),
  K22("22K (916)", 0.916, "Emas Perhiasan Kadar Tinggi"),
  K18("18K (750)", 0.750, "Emas Perhiasan Standar"),
}

data class CurrencyRateItem(
  val code: String,
  val name: String,
  val flag: String,
  val idrPerUnit: Double,
  val unitPerUsd: Double,
)

data class GoldPriceData(
  val xauUsdPerOz: Double,
  val xauIdrPerGram24k: Double,
  val xagUsdPerOz: Double,
  val xagIdrPerGram: Double,
  val estimatedAntamBuyIdr: Double,
  val estimatedAntamBuybackIdr: Double,
)

data class KursEmasState(
  val isLoading: Boolean = false,
  val isFromCache: Boolean = false,
  val errorMessage: String? = null,
  val lastUpdatedLabel: String = "",
  val usdToIdr: Double = 0.0,
  val rates: List<CurrencyRateItem> = emptyList(),
  val gold: GoldPriceData? = null,
)
