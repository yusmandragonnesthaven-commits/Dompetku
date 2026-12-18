package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CategoryItem
import com.example.data.model.DebtStatus
import com.example.data.model.DebtType
import com.example.data.model.DompetkuRoute
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionTemplate
import com.example.data.model.TransactionType
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.CategorySlice
import com.example.ui.components.DompetkuCard
import com.example.ui.components.DompetkuGhostButton
import com.example.ui.components.DompetkuPrimaryButton
import com.example.ui.components.MonthBarEntry
import com.example.ui.components.PrivacyAmountText
import com.example.ui.components.ProgressMeterBar
import com.example.ui.components.SixMonthBarChart
import com.example.ui.components.tourTarget
import com.example.ui.theme.ChartPalette
import com.example.ui.theme.LocalDompetkuTokens
import com.example.ui.viewmodel.DompetkuUiState
import com.example.util.Formatters
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
  state: DompetkuUiState,
  categoryOf: (TransactionItem) -> CategoryItem,
  onNavigate: (DompetkuRoute) -> Unit,
  onApplyTemplate: (TransactionTemplate) -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalDompetkuTokens.current
  val hide = state.prefs.hideBalance

  val curMonth = remember { Formatters.currentMonthKey() }
  val prevMonth = remember { Formatters.monthsBack(2).first() }
  val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }

  val monthTx = remember(state.transactions, curMonth) {
    state.transactions.filter { Formatters.monthKeyOf(it.date) == curMonth }
  }
  val income = remember(monthTx) {
    monthTx.filter { it.type == TransactionType.IN }.sumOf { it.amount }
  }
  val expense = remember(monthTx) {
    monthTx.filter { it.type == TransactionType.OUT }.sumOf { it.amount }
  }
  val prevExpense = remember(state.transactions, prevMonth) {
    state.transactions
      .filter { it.type == TransactionType.OUT && Formatters.monthKeyOf(it.date) == prevMonth }
      .sumOf { it.amount }
  }
  val balance = income - expense

  val animBalance by animateFloatAsState(
    targetValue = balance.toFloat(),
    animationSpec = tween(650),
    label = "balAnim",
  )

  val balanceSubText = buildString {
    if (income > 0.0) {
      append("Terpakai ${((expense / income) * 100.0).roundToInt()}% dari pemasukan")
    } else {
      append("Belum ada pemasukan bulan ini")
    }
    if (prevExpense > 0.0) {
      val diffPct = abs(((expense - prevExpense) / prevExpense) * 100.0).roundToInt()
      val dir = if (expense >= prevExpense) "naik" else "turun"
      append(" · Pengeluaran $dir $diffPct% dari bulan lalu")
    }
  }

  val dayOfMonth = remember { Calendar.getInstance().get(Calendar.DAY_OF_MONTH).coerceAtLeast(1) }
  val daysInCurMonth = remember(curMonth) { Formatters.daysInMonth(curMonth) }
  val dailyAvg = expense / dayOfMonth
  val projected = dailyAvg * daysInCurMonth
  val savingsRate = if (income > 0.0) (((income - expense) / income) * 100.0).roundToInt() else 0
  val biggestOut = remember(monthTx) {
    monthTx.filter { it.type == TransactionType.OUT }.maxByOrNull { it.amount }
  }

  val sixMonths = remember { Formatters.monthsBack(6) }
  val barEntries = remember(state.transactions, sixMonths) {
    sixMonths.mapIndexed { idx, mk ->
      val total = state.transactions
        .filter { it.type == TransactionType.OUT && Formatters.monthKeyOf(it.date) == mk }
        .sumOf { it.amount }
      MonthBarEntry(
        label = Formatters.shortMonthName(mk),
        value = total,
        isCurrent = idx == sixMonths.lastIndex,
      )
    }
  }

  val donutSlices = remember(monthTx, state.categories) {
    val grouped = monthTx
      .filter { it.type == TransactionType.OUT }
      .groupBy { it.categoryId }
      .mapValues { (_, list) -> list.sumOf { it.amount } }
      .entries
      .sortedByDescending { it.value }
    grouped.mapIndexed { idx, (catId, amt) ->
      val cat = state.categories.find { it.id == catId } ?: CategoryItem("other", "Lainnya", "📦")
      CategorySlice(category = cat, amount = amt, color = ChartPalette[idx % ChartPalette.size])
    }
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 128.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Greeting
    item {
      Column(modifier = Modifier.padding(horizontal = 4.dp)) {
        Text(
          text = "Money Diary",
          fontSize = 24.sp,
          fontWeight = FontWeight.ExtraBold,
          color = tokens.headerTextColor,
        )
        Text(
          text = "${Formatters.greetingForHour(hour)} · Catat, atur, wujudkan impian",
          fontSize = 13.sp,
          color = if (tokens.isWin7Aero) Color.White.copy(alpha = 0.88f) else tokens.textMuted,
        )
      }
    }

    // 4x2 Shortcut Grid (#desk)
    item {
      val shortcuts = listOf(
        Triple("🎯", "Target", DompetkuRoute.GOALS),
        Triple("💸", "Utang", DompetkuRoute.DEBTS),
        Triple("🔔", "Tagihan", DompetkuRoute.BILLS),
        Triple("🤝", "Patungan", DompetkuRoute.SPLIT_BILL),
        Triple("🪙", "Kurs & Emas", DompetkuRoute.KURS_EMAS),
        Triple("🏷️", "Kategori", DompetkuRoute.CATEGORIES),
        Triple("🎨", "Tema", DompetkuRoute.THEME),
        Triple("⚙️", "Pengaturan", DompetkuRoute.SETTINGS),
      )
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        shortcuts.chunked(4).forEach { rowItems ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            rowItems.forEach { (emoji, label, route) ->
              Column(
                modifier = Modifier
                  .weight(1f)
                  .clip(RoundedCornerShape(14.dp))
                  .clickable { onNavigate(route) }
                  .padding(vertical = 8.dp, horizontal = 2.dp)
                  .testTag("shortcut_${route.route}_$label"),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Text(text = emoji, fontSize = 28.sp)
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                  text = label,
                  fontSize = 12.sp,
                  color = if (tokens.isWin7Aero) Color.White else tokens.textPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }
    }

    // Hero Balance Card
    item {
      DompetkuCard(
        overrideBrush = tokens.heroBrush,
        modifier = Modifier.tourTarget("hero_balance"),
      ) {
        Box(modifier = Modifier.fillMaxWidth()) {
          if (tokens.heroBrush != null) {
            Text(
              text = "👛",
              fontSize = 54.sp,
              modifier = Modifier
                .align(Alignment.TopEnd)
                .alpha(0.32f),
            )
          }
          Column(modifier = Modifier.fillMaxWidth()) {
            Text(
              text = "Saldo bulan ini",
              color = if (tokens.heroBrush != null) Color.White.copy(alpha = 0.88f) else tokens.textMuted,
              fontSize = 13.sp,
            )
            Spacer(modifier = Modifier.height(4.dp))
            PrivacyAmountText(
              text = Formatters.formatRp(animBalance.toDouble()),
              hideBalance = hide,
              style = MaterialTheme.typography.displayMedium.copy(fontSize = 32.sp),
              color = tokens.heroTextColor,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = balanceSubText,
              color = if (tokens.heroBrush != null) Color.White.copy(alpha = 0.88f) else tokens.textMuted,
              fontSize = 12.sp,
            )
          }
        }
      }
    }

    // Income / Expense 2-column Row
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        DompetkuCard(
          overrideBackgroundColor = tokens.incomeCardColor,
          modifier = Modifier.weight(1f),
        ) {
          Text(text = "Pemasukan", color = tokens.textMuted, fontSize = 13.sp)
          Spacer(modifier = Modifier.height(4.dp))
          PrivacyAmountText(
            text = Formatters.formatRp(income),
            hideBalance = hide,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
            color = tokens.incomeColor,
          )
        }
        DompetkuCard(
          overrideBackgroundColor = tokens.expenseCardColor,
          modifier = Modifier.weight(1f),
        ) {
          Text(text = "Pengeluaran", color = tokens.textMuted, fontSize = 13.sp)
          Spacer(modifier = Modifier.height(4.dp))
          PrivacyAmountText(
            text = Formatters.formatRp(expense),
            hideBalance = hide,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
            color = tokens.expenseColor,
          )
        }
      }
    }

    // Phase 2: Utang & Piutang + Tagihan Rutin Summary on Beranda
    item {
      val totalUtang = remember(state.debts) {
        state.debts.filter { it.type == DebtType.UTANG && it.status != DebtStatus.LUNAS }
          .sumOf { it.remainingAmount }
      }
      val totalPiutang = remember(state.debts) {
        state.debts.filter { it.type == DebtType.PIUTANG && it.status != DebtStatus.LUNAS }
          .sumOf { it.remainingAmount }
      }
      val unpaidBills = remember(state.bills, curMonth) {
        state.bills.filter { it.lastPaidMonth != curMonth }
      }

      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DompetkuCard(
          title = "💸 Utang & Piutang",
          modifier = Modifier
            .clickable { onNavigate(DompetkuRoute.DEBTS) }
            .testTag("home_debt_summary_card"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Total Utang", color = tokens.textMuted, fontSize = 12.sp)
              PrivacyAmountText(
                text = Formatters.formatRp(totalUtang),
                hideBalance = hide,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = tokens.expenseColor,
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text("Total Piutang", color = tokens.textMuted, fontSize = 12.sp)
              PrivacyAmountText(
                text = Formatters.formatRp(totalPiutang),
                hideBalance = hide,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = tokens.incomeColor,
              )
            }
            DompetkuGhostButton(
              text = "Kelola",
              onClick = { onNavigate(DompetkuRoute.DEBTS) },
            )
          }
        }

        if (state.bills.isNotEmpty()) {
          DompetkuCard(
            title = "🔔 Tagihan Rutin Bulan Ini",
            modifier = Modifier
              .clickable { onNavigate(DompetkuRoute.BILLS) }
              .testTag("home_bills_summary_card"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = if (unpaidBills.isEmpty()) "Semua tagihan bulan ini sudah dibayar"
                  else "${unpaidBills.size} tagihan belum dibayar",
                  color = tokens.textPrimary,
                  fontSize = 14.sp,
                  fontWeight = FontWeight.SemiBold,
                )
                if (unpaidBills.isNotEmpty()) {
                  PrivacyAmountText(
                    text = "Total: ${Formatters.formatRp(unpaidBills.sumOf { it.amount })}",
                    hideBalance = hide,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.expenseColor,
                  )
                }
              }
              DompetkuGhostButton(
                text = "Buka",
                onClick = { onNavigate(DompetkuRoute.BILLS) },
              )
            }
          }
        }
      }
    }

    // Quick Templates
    item {
      DompetkuCard(title = "⚡ Catat cepat") {
        if (state.templates.isEmpty()) {
          Text(
            text = "Belum ada template. Isi form transaksi lalu ketuk \"Simpan sebagai template\".",
            color = tokens.textMuted,
            fontSize = 13.sp,
          )
        } else {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            state.templates.forEach { tpl ->
              Surface(
                onClick = { onApplyTemplate(tpl) },
                shape = RoundedCornerShape(12.dp),
                color = tokens.inputColor,
                modifier = Modifier.height(48.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.padding(horizontal = 12.dp),
                ) {
                  Text(text = "${tpl.icon} ${tpl.name}", color = tokens.textPrimary, fontSize = 13.sp)
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = Formatters.formatRp(tpl.amount),
                    color = if (tpl.type == TransactionType.IN) tokens.incomeColor else tokens.expenseColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                  )
                }
              }
            }
          }
        }
      }
    }

    // Ringkasan Stats
    item {
      DompetkuCard(title = "Ringkasan") {
        StatRow("Rata-rata harian", Formatters.formatRp(dailyAvg), hide, tokens.expenseColor)
        StatRow("Proyeksi akhir bulan", Formatters.formatRp(projected), hide, tokens.expenseColor)
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Tingkat tabungan", color = tokens.textPrimary, fontSize = 14.sp, modifier = Modifier.weight(1f))
          Text("$savingsRate%", color = tokens.textPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
        val bigText = biggestOut?.let { "${it.note.ifBlank { categoryOf(it).name }} ${Formatters.formatRp(it.amount)}" } ?: "-"
        StatRow("Pengeluaran terbesar", bigText, hide, tokens.textPrimary)
      }
    }

    // Wallets
    item {
      DompetkuCard(
        title = "Dompet",
        modifier = Modifier.tourTarget("wallet_section"),
      ) {
        if (state.wallets.isEmpty()) {
          Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text("Belum ada dompet.", color = tokens.textMuted, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(8.dp))
            DompetkuPrimaryButton(
              text = "+ Tambah dompet",
              onClick = { onNavigate(DompetkuRoute.SETTINGS) },
            )
          }
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            state.wallets.forEach { w ->
              val wBal = state.transactions.sumOf { tx ->
                when (tx.type) {
                  TransactionType.IN -> if (tx.walletId == w.id) tx.amount else 0.0
                  TransactionType.OUT -> if (tx.walletId == w.id) -tx.amount else 0.0
                  TransactionType.TF -> {
                    var delta = 0.0
                    if (tx.walletId == w.id) delta -= tx.amount
                    if (tx.toWalletId == w.id) delta += tx.amount
                    delta
                  }
                }
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("${w.icon} ${w.name}", color = tokens.textPrimary, fontSize = 15.sp, modifier = Modifier.weight(1f))
                PrivacyAmountText(
                  text = Formatters.formatRp(wBal),
                  hideBalance = hide,
                  style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                )
              }
            }
          }
        }
      }
    }

    // Budgets & Savings Target
    item {
      val budgetedCats = state.categories.filter { it.budget > 0.0 }
      DompetkuCard(
        title = "Anggaran & Target",
        modifier = Modifier.tourTarget("budget_target"),
      ) {
        if (state.goals.isNotEmpty()) {
          val reachedGoals = state.goals.count { it.saved >= it.target }
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "🎯 ${state.goals.size} target tabungan ($reachedGoals tercapai)",
              color = tokens.textPrimary,
              fontSize = 13.sp,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.weight(1f),
            )
            DompetkuGhostButton(
              text = "Lihat",
              onClick = { onNavigate(DompetkuRoute.GOALS) },
            )
          }
        }
        if (budgetedCats.isEmpty()) {
          Text(
            text = "Isi anggaran di menu Kategori",
            color = tokens.textMuted,
            fontSize = 14.sp,
            modifier = Modifier.padding(vertical = 8.dp),
          )
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            budgetedCats.forEach { cat ->
              val spent = monthTx
                .filter { it.type == TransactionType.OUT && it.categoryId == cat.id }
                .sumOf { it.amount }
              val pct = (spent / cat.budget) * 100.0
              val barColor = when {
                pct >= 100.0 -> tokens.expenseColor
                pct >= 80.0 -> tokens.warningColor
                else -> tokens.incomeColor
              }
              Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text("${cat.icon} ${cat.name}", color = tokens.textPrimary, fontSize = 14.sp, modifier = Modifier.weight(1f))
                  PrivacyAmountText(
                    text = "${Formatters.formatRp(spent)} / ${Formatters.formatRp(cat.budget)}",
                    hideBalance = hide,
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.textMuted,
                  )
                }
                ProgressMeterBar(progress = (pct / 100.0).toFloat(), fillColor = barColor)
                if (pct >= 100.0) {
                  Text("Anggaran terlewati", color = tokens.expenseColor, fontSize = 12.sp)
                } else if (pct >= 80.0) {
                  Text("Hampir habis (${pct.roundToInt()}%)", color = tokens.textMuted, fontSize = 12.sp)
                }
              }
            }
          }
        }
      }
    }

    // 6-Month Bar Chart
    item {
      DompetkuCard(title = "Pengeluaran 6 bulan terakhir") {
        SixMonthBarChart(entries = barEntries)
      }
    }

    // Donut Chart
    item {
      DompetkuCard(title = "Pengeluaran per kategori bulan ini") {
        CategoryDonutChart(slices = donutSlices, totalExpense = expense)
      }
    }

    // Motivation Card
    item {
      DompetkuCard {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Text(text = "👍", fontSize = 38.sp)
          Column {
            Text(
              text = "Semangat terus!",
              color = tokens.textPrimary,
              fontWeight = FontWeight.Bold,
              fontSize = 16.sp,
            )
            Text(
              text = "Kelola keuanganmu dengan bijak 😊",
              color = tokens.textMuted,
              fontSize = 13.sp,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun StatRow(
  label: String,
  value: String,
  hideBalance: Boolean,
  valueColor: Color,
) {
  val tokens = LocalDompetkuTokens.current
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      color = tokens.textPrimary,
      fontSize = 14.sp,
      modifier = Modifier.weight(1f),
    )
    PrivacyAmountText(
      text = value,
      hideBalance = hideBalance,
      style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
      color = valueColor,
    )
  }
}
