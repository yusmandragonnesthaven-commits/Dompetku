package com.example.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToLong

object Formatters {
  val BULAN = listOf(
    "Januari", "Februari", "Maret", "April", "Mei", "Juni",
    "Juli", "Agustus", "September", "Oktober", "November", "Desember"
  )

  private val idSymbols = DecimalFormatSymbols(Locale("id", "ID")).apply {
    groupingSeparator = '.'
    decimalSeparator = ','
  }

  private val intFormat = DecimalFormat("#,##0", idSymbols)
  private val dec2Format = DecimalFormat("#,##0.00", idSymbols)

  fun formatRp(amount: Double): String {
    val rounded = amount.roundToLong()
    val sign = if (rounded < 0) "-" else ""
    val absVal = kotlin.math.abs(rounded)
    return "${sign}Rp${intFormat.format(absVal)}"
  }

  fun formatNumber(value: Double, decimals: Int = 0): String =
    if (decimals <= 0) intFormat.format(value.roundToLong())
    else dec2Format.format(value)

  fun formatUsd(value: Double): String =
    String.format(Locale.US, "$%,.2f", value)

  fun today(): String {
    val cal = Calendar.getInstance()
    return "%04d-%02d-%02d".format(
      cal.get(Calendar.YEAR),
      cal.get(Calendar.MONTH) + 1,
      cal.get(Calendar.DAY_OF_MONTH),
    )
  }

  fun currentMonthKey(): String = today().substring(0, 7)

  fun monthKeyOf(date: String): String =
    if (date.length >= 7) date.substring(0, 7) else currentMonthKey()

  fun monthName(monthKey: String): String {
    val year = monthKey.take(4)
    val monthIdx = (monthKey.drop(5).toIntOrNull() ?: 1).coerceIn(1, 12) - 1
    return "${BULAN[monthIdx]} $year"
  }

  fun shortMonthName(monthKey: String): String {
    val monthIdx = (monthKey.drop(5).toIntOrNull() ?: 1).coerceIn(1, 12) - 1
    return BULAN[monthIdx].take(3)
  }

  fun monthsBack(count: Int): List<String> {
    val cal = Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, 1) }
    val result = mutableListOf<String>()
    for (i in (count - 1) downTo 0) {
      val c = (cal.clone() as Calendar).apply { add(Calendar.MONTH, -i) }
      result.add("%04d-%02d".format(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1))
    }
    return result
  }

  fun shiftMonth(monthKey: String, deltaMonths: Int): String {
    val y = monthKey.take(4).toIntOrNull() ?: 2026
    val m = (monthKey.drop(5).toIntOrNull() ?: 1) - 1
    val cal = Calendar.getInstance().apply {
      set(Calendar.YEAR, y)
      set(Calendar.MONTH, m)
      set(Calendar.DAY_OF_MONTH, 1)
      add(Calendar.MONTH, deltaMonths)
    }
    return "%04d-%02d".format(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
  }

  fun daysInMonth(monthKey: String): Int {
    val y = monthKey.take(4).toIntOrNull() ?: 2026
    val m = (monthKey.drop(5).toIntOrNull() ?: 1) - 1
    val cal = Calendar.getInstance().apply {
      set(Calendar.YEAR, y)
      set(Calendar.MONTH, m)
      set(Calendar.DAY_OF_MONTH, 1)
    }
    return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
  }

  fun formatShortDate(date: String): String {
    if (date.length < 10) return date
    val day = date.substring(8, 10)
    val mIdx = (date.substring(5, 7).toIntOrNull() ?: 1).coerceIn(1, 12) - 1
    return "$day ${BULAN[mIdx].take(3)}"
  }

  fun formatDateGroupHeader(date: String): String {
    if (date.length < 10) return date
    val day = date.substring(8, 10).toIntOrNull() ?: 1
    val mIdx = (date.substring(5, 7).toIntOrNull() ?: 1).coerceIn(1, 12) - 1
    return "$day ${BULAN[mIdx]}"
  }

  fun greetingForHour(hour: Int): String = when {
    hour < 11 -> "Selamat pagi ☀️"
    hour < 15 -> "Selamat siang 🌤️"
    hour < 19 -> "Selamat sore 🌇"
    else -> "Selamat malam 🌙"
  }
}
