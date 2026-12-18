package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.GoldPurity
import com.example.data.model.KursEmasState
import com.example.data.model.TransactionType
import com.example.ui.components.DompetkuCard
import com.example.ui.components.DompetkuGhostButton
import com.example.ui.components.DompetkuPrimaryButton
import com.example.ui.components.SelectorDropdown
import com.example.ui.components.tourTarget
import com.example.ui.theme.LocalDompetkuTokens
import com.example.ui.viewmodel.TransactionPrefill
import com.example.util.Formatters
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KursEmasScreen(
  marketState: KursEmasState,
  onRefresh: () -> Unit,
  onRecordTransaction: (TransactionPrefill) -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalDompetkuTokens.current
  var activeTab by remember { mutableStateOf(0) } // 0 = Emas & Perak, 1 = Kurs & Konverter
  var selectedPurity by remember { mutableStateOf(GoldPurity.K24) }
  var goldGramInput by remember { mutableStateOf("1") }

  var fxAmountInput by remember { mutableStateOf("100") }
  var fromCurrency by remember { mutableStateOf("USD") }
  var toCurrency by remember { mutableStateOf("IDR") }

  val fieldColors = OutlinedTextFieldDefaults.colors(
    focusedTextColor = tokens.textPrimary,
    unfocusedTextColor = tokens.textPrimary,
    focusedContainerColor = tokens.inputColor,
    unfocusedContainerColor = tokens.inputColor,
    focusedBorderColor = tokens.accent,
    unfocusedBorderColor = tokens.cardBorderColor,
  )

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 128.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Status + Refresh Banner
    item {
      DompetkuCard {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Column(modifier = Modifier.weight(1f)) {
            val statusBadge = when {
              marketState.isLoading -> "⏳ Memuat harga pasar..."
              marketState.isFromCache -> "📦 Cache offline · ${marketState.lastUpdatedLabel}"
              marketState.lastUpdatedLabel.isNotEmpty() -> "🟢 Pasar live · ${marketState.lastUpdatedLabel}"
              else -> "Pasar Kurs & Logam Mulia"
            }
            Text(
              text = statusBadge,
              color = tokens.textPrimary,
              fontWeight = FontWeight.SemiBold,
              fontSize = 13.sp,
            )
            if (marketState.errorMessage != null) {
              Text(
                text = marketState.errorMessage,
                color = tokens.expenseColor,
                fontSize = 12.sp,
              )
            }
          }

          if (marketState.isLoading) {
            CircularProgressIndicator(
              color = tokens.accent,
              strokeWidth = 2.5.dp,
              modifier = Modifier.size(26.dp),
            )
          } else {
            IconButton(
              onClick = onRefresh,
              modifier = Modifier
                .tourTarget("btn_refresh_kurs")
                .testTag("btn_refresh_kurs"),
            ) {
              Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = "Muat ulang kurs dan emas",
                tint = tokens.accent,
              )
            }
          }
        }
      }
    }

    // Quick Summary Strip
    if (marketState.gold != null && marketState.usdToIdr > 0.0) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          DompetkuCard(
            overrideBrush = Brush.linearGradient(
              listOf(Color(0xFFD99B26), Color(0xFF9C6B10))
            ),
            modifier = Modifier.weight(1f),
          ) {
            Text("🪙 Emas 24K / gr", color = Color.White.copy(alpha = 0.88f), fontSize = 12.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = Formatters.formatRp(marketState.gold.xauIdrPerGram24k),
              color = Color.White,
              fontWeight = FontWeight.ExtraBold,
              fontSize = 18.sp,
            )
            Text(
              text = "${Formatters.formatUsd(marketState.gold.xauUsdPerOz)}/oz",
              color = Color.White.copy(alpha = 0.82f),
              fontSize = 11.sp,
            )
          }

          DompetkuCard(
            modifier = Modifier.weight(1f),
          ) {
            Text("🇺🇸 1 USD", color = tokens.textMuted, fontSize = 12.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = Formatters.formatRp(marketState.usdToIdr),
              color = tokens.accent,
              fontWeight = FontWeight.ExtraBold,
              fontSize = 18.sp,
            )
            Text(
              text = "Kurs tengah pasar",
              color = tokens.textMuted,
              fontSize = 11.sp,
            )
          }
        }
      }
    }

    // Tab Switcher
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(14.dp))
          .background(tokens.inputColor)
          .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        val tabs = listOf("🪙 Emas & Perak", "💱 Kurs & Konverter")
        tabs.forEachIndexed { idx, label ->
          val active = activeTab == idx
          Surface(
            onClick = { activeTab = idx },
            shape = RoundedCornerShape(10.dp),
            color = if (active) tokens.accent else Color.Transparent,
            modifier = Modifier
              .weight(1f)
              .height(44.dp)
              .testTag("tab_kurs_$idx"),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Text(
                text = label,
                color = if (active) tokens.onAccent else tokens.textPrimary,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                fontSize = 13.sp,
              )
            }
          }
        }
      }
    }

    if (marketState.gold == null && marketState.rates.isEmpty() && !marketState.isLoading) {
      item {
        DompetkuCard {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(text = "📡", fontSize = 36.sp)
            Text(
              text = "Data kurs & emas belum dimuat",
              color = tokens.textPrimary,
              fontWeight = FontWeight.Bold,
              fontSize = 16.sp,
            )
            DompetkuPrimaryButton(text = "Muat Ulang", onClick = onRefresh)
          }
        }
      }
    } else if (activeTab == 0) {
      val gold = marketState.gold
      if (gold != null) {
        val spotPerGram = gold.xauIdrPerGram24k * selectedPurity.factor
        val retailEstPerGram = gold.estimatedAntamBuyIdr * selectedPurity.factor
        val buybackEstPerGram = gold.estimatedAntamBuybackIdr * selectedPurity.factor

        // Purity Selector & Price Details
        item {
          DompetkuCard(title = "Harga Emas (${selectedPurity.label})") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                GoldPurity.entries.forEach { purity ->
                  val active = selectedPurity == purity
                  Surface(
                    onClick = { selectedPurity = purity },
                    shape = RoundedCornerShape(12.dp),
                    color = if (active) tokens.accent else tokens.inputColor,
                    modifier = Modifier
                      .weight(1f)
                      .height(44.dp),
                  ) {
                    Box(contentAlignment = Alignment.Center) {
                      Text(
                        text = purity.name.replace("K", "") + "K",
                        color = if (active) tokens.onAccent else tokens.textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                      )
                    }
                  }
                }
              }

              Text(text = selectedPurity.desc, color = tokens.textMuted, fontSize = 12.sp)

              MarketPriceRow("Harga Spot / gram", Formatters.formatRp(spotPerGram), tokens.textPrimary)
              MarketPriceRow("Estimasi Beli Fisik / gr", Formatters.formatRp(retailEstPerGram), tokens.accent)
              MarketPriceRow("Estimasi Buyback / gr", Formatters.formatRp(buybackEstPerGram), tokens.incomeColor)
              if (gold.xagIdrPerGram > 0.0) {
                MarketPriceRow("Perak Spot (XAG) / gr", Formatters.formatRp(gold.xagIdrPerGram), tokens.textMuted)
              }
            }
          }
        }

        // Gold Calculator
        item {
          val grams = goldGramInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
          val totalSpotIdr = grams * spotPerGram
          val totalRetailIdr = grams * retailEstPerGram

          DompetkuCard(title = "🧮 Kalkulator Investasi Emas") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              OutlinedTextField(
                value = goldGramInput,
                onValueChange = { raw ->
                  val filtered = raw.filter { it.isDigit() || it == '.' }
                  if (filtered.count { it == '.' } <= 1) goldGramInput = filtered
                },
                label = { Text("Berat Emas (gram)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("input_gold_grams"),
              )

              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                listOf("0.5", "1", "2", "5", "10", "25", "50", "100").forEach { preset ->
                  Surface(
                    onClick = { goldGramInput = preset },
                    shape = RoundedCornerShape(10.dp),
                    color = tokens.inputColor,
                    modifier = Modifier.height(40.dp),
                  ) {
                    Box(
                      contentAlignment = Alignment.Center,
                      modifier = Modifier.padding(horizontal = 12.dp),
                    ) {
                      Text("${preset}g", color = tokens.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                  }
                }
              }

              MarketPriceRow("Nilai Spot ($grams g)", Formatters.formatRp(totalSpotIdr), tokens.textPrimary)
              MarketPriceRow("Estimasi Harga Beli", Formatters.formatRp(totalRetailIdr), tokens.accent)

              DompetkuPrimaryButton(
                text = "Catat Beli Emas ke Dompetku",
                enabled = totalSpotIdr > 0.0,
                onClick = {
                  onRecordTransaction(
                    TransactionPrefill(
                      type = TransactionType.OUT,
                      amount = totalRetailIdr,
                      note = "Beli Emas ${goldGramInput}g (${selectedPurity.label})",
                    )
                  )
                },
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("btn_record_gold"),
              )
            }
          }
        }

        // Weight Breakdown Table
        item {
          DompetkuCard(title = "Daftar Harga Pecahan (${selectedPurity.label})") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              listOf(0.5, 1.0, 2.0, 5.0, 10.0, 25.0, 50.0, 100.0).forEach { w ->
                val wLabel = if (w < 1.0) "$w gram" else "${w.toInt()} gram"
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(text = "🪙 $wLabel", color = tokens.textPrimary, fontSize = 14.sp, modifier = Modifier.weight(1f))
                  Text(
                    text = Formatters.formatRp(w * retailEstPerGram),
                    color = tokens.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                  )
                }
              }
              Text(
                text = "*Harga fisik merupakan estimasi dari harga spot global (XAU/IDR) dengan penyesuaian spread ritel.",
                color = tokens.textMuted,
                fontSize = 11.sp,
              )
            }
          }
        }
      }
    } else {
      // Currency Converter & List
      val allCurrencies = buildList {
        add("IDR" to "🇮🇩 IDR (Rupiah)")
        marketState.rates.forEach { add(it.code to "${it.flag} ${it.code} (${it.name})") }
      }

      val amt = fxAmountInput.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
      fun rateInIdr(code: String): Double =
        if (code == "IDR") 1.0
        else marketState.rates.find { it.code == code }?.idrPerUnit ?: 0.0

      val fromIdr = rateInIdr(fromCurrency)
      val toIdr = rateInIdr(toCurrency)
      val converted = if (fromIdr > 0.0 && toIdr > 0.0) (amt * fromIdr) / toIdr else 0.0

      item {
        DompetkuCard(title = "🔄 Konverter Mata Uang") {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
              value = fxAmountInput,
              onValueChange = { raw ->
                val filtered = raw.filter { it.isDigit() || it == '.' }
                if (filtered.count { it == '.' } <= 1) fxAmountInput = filtered
              },
              label = { Text("Jumlah") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              shape = RoundedCornerShape(12.dp),
              colors = fieldColors,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("input_fx_amount"),
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              SelectorDropdown(
                label = "Dari",
                selectedLabel = fromCurrency,
                options = allCurrencies,
                onSelect = { fromCurrency = it },
                modifier = Modifier.weight(1f),
              )
              IconButton(
                onClick = {
                  val tmp = fromCurrency
                  fromCurrency = toCurrency
                  toCurrency = tmp
                },
              ) {
                Icon(
                  imageVector = Icons.Filled.SwapHoriz,
                  contentDescription = "Tukar mata uang",
                  tint = tokens.accent,
                )
              }
              SelectorDropdown(
                label = "Ke",
                selectedLabel = toCurrency,
                options = allCurrencies,
                onSelect = { toCurrency = it },
                modifier = Modifier.weight(1f),
              )
            }

            Column(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(tokens.inputColor)
                .padding(14.dp),
            ) {
              Text(
                text = "${Formatters.formatNumber(amt, if (amt % 1.0 == 0.0) 0 else 2)} $fromCurrency =",
                color = tokens.textMuted,
                fontSize = 13.sp,
              )
              val resText = if (toCurrency == "IDR") {
                Formatters.formatRp(converted)
              } else {
                "${Formatters.formatNumber(converted, 2)} $toCurrency"
              }
              Text(
                text = resText,
                color = tokens.accent,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 24.sp,
              )
            }

            if (toCurrency == "IDR" && converted > 0.0) {
              DompetkuGhostButton(
                text = "Catat hasil konversi ke Dompetku",
                onClick = {
                  onRecordTransaction(
                    TransactionPrefill(
                      type = TransactionType.IN,
                      amount = converted,
                      note = "Konversi $fxAmountInput $fromCurrency",
                    )
                  )
                },
                modifier = Modifier.fillMaxWidth(),
              )
            }
          }
        }
      }

      item {
        DompetkuCard(title = "Kurs Mata Uang ke Rupiah (IDR)") {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            marketState.rates.forEach { rate ->
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .clickable {
                    fromCurrency = rate.code
                    toCurrency = "IDR"
                  }
                  .padding(vertical = 6.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(text = rate.flag, fontSize = 24.sp)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = rate.code,
                    color = tokens.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                  )
                  Text(
                    text = rate.name,
                    color = tokens.textMuted,
                    fontSize = 12.sp,
                  )
                }
                Column(horizontalAlignment = Alignment.End) {
                  Text(
                    text = Formatters.formatRp(rate.idrPerUnit),
                    color = tokens.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                  )
                  Text(
                    text = String.format(Locale.US, "1 USD = %.2f %s", rate.unitPerUsd, rate.code),
                    color = tokens.textMuted,
                    fontSize = 11.sp,
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun MarketPriceRow(
  label: String,
  value: String,
  valueColor: Color,
) {
  val tokens = LocalDompetkuTokens.current
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(text = label, color = tokens.textMuted, fontSize = 14.sp, modifier = Modifier.weight(1f))
    Text(text = value, color = valueColor, fontWeight = FontWeight.Bold, fontSize = 15.sp)
  }
}
