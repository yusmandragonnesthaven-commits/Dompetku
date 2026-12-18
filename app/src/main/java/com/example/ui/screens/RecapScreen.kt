package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CategoryItem
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import com.example.ui.components.DailyExpenseBarChart
import com.example.ui.components.DompetkuCard
import com.example.ui.components.DompetkuGhostButton
import com.example.ui.components.PrivacyAmountText
import com.example.ui.components.ProgressMeterBar
import com.example.ui.theme.LocalDompetkuTokens
import com.example.ui.viewmodel.DompetkuUiState
import com.example.util.Formatters
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun RecapScreen(
  state: DompetkuUiState,
  categoryOf: (TransactionItem) -> CategoryItem,
  onShiftMonth: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalDompetkuTokens.current
  val k = state.recapMonthKey
  val hide = state.prefs.hideBalance

  val monthTx = remember(state.transactions, k) {
    state.transactions.filter { Formatters.monthKeyOf(it.date) == k }
  }
  val prevK = remember(k) { Formatters.shiftMonth(k, -1) }
  val prevOut = remember(state.transactions, prevK) {
    state.transactions
      .filter { it.type == TransactionType.OUT && Formatters.monthKeyOf(it.date) == prevK }
      .sumOf { it.amount }
  }

  val inc = remember(monthTx) { monthTx.filter { it.type == TransactionType.IN }.sumOf { it.amount } }
  val out = remember(monthTx) { monthTx.filter { it.type == TransactionType.OUT }.sumOf { it.amount } }
  val diff = inc - out
  val sv = if (inc > 0.0) (((inc - out) / inc) * 100.0).roundToInt() else 0

  val daysInMonth = remember(k) { Formatters.daysInMonth(k) }
  val dailyTotals = remember(monthTx, daysInMonth) {
    val arr = MutableList(daysInMonth) { 0.0 }
    monthTx.filter { it.type == TransactionType.OUT }.forEach { tx ->
      val dayIdx = ((tx.date.drop(8).toIntOrNull() ?: 1) - 1).coerceIn(0, daysInMonth - 1)
      arr[dayIdx] += tx.amount
    }
    arr
  }
  val maxDaily = dailyTotals.maxOrNull() ?: 0.0
  val busiestDayIdx = if (maxDaily > 0.0) dailyTotals.indexOfFirst { it == maxDaily } else 0

  val topCategories = remember(monthTx, state.categories) {
    monthTx
      .filter { it.type == TransactionType.OUT }
      .groupBy { it.categoryId }
      .mapValues { (_, list) -> list.sumOf { it.amount } }
      .entries
      .sortedByDescending { it.value }
      .take(3)
  }

  val biggestTx = remember(monthTx) {
    monthTx.filter { it.type == TransactionType.OUT }.maxByOrNull { it.amount }
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 128.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        DompetkuGhostButton(text = "◀", onClick = { onShiftMonth(-1) })
        Text(
          text = Formatters.monthName(k),
          color = if (tokens.isWin7Aero) Color.White else tokens.textPrimary,
          fontWeight = FontWeight.Bold,
          fontSize = 18.sp,
          modifier = Modifier.weight(1f),
          textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        DompetkuGhostButton(text = "▶", onClick = { onShiftMonth(1) })
      }
    }

    if (monthTx.isEmpty()) {
      item {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 40.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "Belum ada catatan di bulan ini",
            color = if (tokens.isWin7Aero) Color.White else tokens.textMuted,
            fontSize = 14.sp,
          )
        }
      }
    } else {
      item {
        DompetkuCard {
          Text("Sisa bulan ini", color = tokens.textMuted, fontSize = 13.sp)
          Spacer(modifier = Modifier.height(4.dp))
          PrivacyAmountText(
            text = Formatters.formatRp(diff),
            hideBalance = hide,
            style = MaterialTheme.typography.displayMedium.copy(fontSize = 30.sp),
            color = if (diff >= 0) tokens.incomeColor else tokens.expenseColor,
          )
          Spacer(modifier = Modifier.height(4.dp))
          val sub = buildString {
            if (inc > 0.0) {
              append(if (sv >= 0) "Kamu menabung $sv% dari pemasukan 🎉" else "Pengeluaran melebihi pemasukan ⚠️")
            }
            if (prevOut > 0.0) {
              val pct = abs(((out - prevOut) / prevOut) * 100.0).roundToInt()
              val dir = if (out >= prevOut) "naik" else "turun"
              if (isNotEmpty()) append(" · ")
              append("Pengeluaran $dir $pct% dari bulan lalu")
            }
          }
          if (sub.isNotEmpty()) {
            Text(text = sub, color = tokens.textMuted, fontSize = 12.sp)
          }
        }
      }

      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          DompetkuCard(modifier = Modifier.weight(1f)) {
            Text("Masuk", color = tokens.textMuted, fontSize = 13.sp)
            Spacer(modifier = Modifier.height(4.dp))
            PrivacyAmountText(
              text = Formatters.formatRp(inc),
              hideBalance = hide,
              style = MaterialTheme.typography.titleLarge,
              color = tokens.incomeColor,
            )
          }
          DompetkuCard(modifier = Modifier.weight(1f)) {
            Text("Keluar", color = tokens.textMuted, fontSize = 13.sp)
            Spacer(modifier = Modifier.height(4.dp))
            PrivacyAmountText(
              text = Formatters.formatRp(out),
              hideBalance = hide,
              style = MaterialTheme.typography.titleLarge,
              color = tokens.expenseColor,
            )
          }
        }
      }

      item {
        DompetkuCard(title = "Pengeluaran harian") {
          DailyExpenseBarChart(dailyAmounts = dailyTotals, highestDayIndex = busiestDayIdx)
          if (out > 0.0) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = "Hari paling boros: tanggal ${busiestDayIdx + 1} (${Formatters.formatRp(dailyTotals[busiestDayIdx])})",
              color = tokens.textMuted,
              fontSize = 12.sp,
            )
          }
        }
      }

      item {
        val medals = listOf("🥇", "🥈", "🥉")
        DompetkuCard(title = "Top kategori") {
          if (topCategories.isEmpty()) {
            Text("Belum ada pengeluaran", color = tokens.textMuted, fontSize = 13.sp)
          } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              topCategories.forEachIndexed { idx, (catId, amt) ->
                val cat = state.categories.find { it.id == catId } ?: CategoryItem("other", "Lainnya", "📦")
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = "${medals.getOrElse(idx) { "•" }} ${cat.icon} ${cat.name}",
                      color = tokens.textPrimary,
                      fontSize = 14.sp,
                      modifier = Modifier.weight(1f),
                    )
                    PrivacyAmountText(
                      text = Formatters.formatRp(amt),
                      hideBalance = hide,
                      style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                    )
                  }
                  ProgressMeterBar(
                    progress = if (out > 0.0) (amt / out).toFloat() else 0f,
                    fillColor = tokens.accent,
                  )
                }
              }
            }
          }
          if (biggestTx != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = "Terbesar: ${biggestTx.note.ifBlank { categoryOf(biggestTx).name }} ${Formatters.formatRp(biggestTx.amount)}",
              color = tokens.textMuted,
              fontSize = 12.sp,
            )
          }
        }
      }
    }
  }
}
