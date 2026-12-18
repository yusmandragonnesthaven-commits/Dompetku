package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CategoryItem
import com.example.data.model.INCOME_CATEGORIES
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import com.example.ui.components.DompetkuCard
import com.example.ui.components.PrivacyAmountText
import com.example.ui.components.SelectorDropdown
import com.example.ui.theme.LocalDompetkuTokens
import com.example.ui.viewmodel.DompetkuUiState
import com.example.util.Formatters

@Composable
fun HistoryScreen(
  state: DompetkuUiState,
  categoryOf: (TransactionItem) -> CategoryItem,
  onSearchChange: (String) -> Unit,
  onTypeFilterChange: (String) -> Unit,
  onWalletFilterChange: (String) -> Unit,
  onCategoryFilterChange: (String) -> Unit,
  onEditTx: (TransactionItem) -> Unit,
  onDeleteTx: (TransactionItem) -> Unit,
  onPreviewReceipt: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalDompetkuTokens.current
  val months = remember { Formatters.monthsBack(6) }
  val pagerState = rememberPagerState(initialPage = months.lastIndex, pageCount = { months.size })
  val hide = state.prefs.hideBalance

  Column(
    modifier = modifier
      .fillMaxSize()
      .padding(horizontal = 14.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    // Segmented Filter Chips (Semua, Pemasukan, Pengeluaran, Transfer)
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(14.dp))
        .background(tokens.inputColor)
        .padding(4.dp),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      val chips = listOf(
        "" to "Semua",
        "in" to "Masuk",
        "out" to "Keluar",
        "tf" to "Transfer",
      )
      chips.forEach { (key, label) ->
        val active = state.historyTypeFilter == key
        Surface(
          onClick = { onTypeFilterChange(key) },
          shape = RoundedCornerShape(10.dp),
          color = if (active) tokens.accent else Color.Transparent,
          modifier = Modifier
            .weight(1f)
            .height(44.dp)
            .testTag("filter_chip_$key"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = label,
              color = if (active) tokens.onAccent else tokens.textPrimary,
              fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
              fontSize = 12.sp,
            )
          }
        }
      }
    }

    OutlinedTextField(
      value = state.historySearchQuery,
      onValueChange = onSearchChange,
      placeholder = { Text("Cari catatan, kategori, nominal") },
      leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
      singleLine = true,
      shape = RoundedCornerShape(14.dp),
      colors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = tokens.textPrimary,
        unfocusedTextColor = tokens.textPrimary,
        focusedContainerColor = tokens.inputColor,
        unfocusedContainerColor = tokens.inputColor,
        focusedBorderColor = tokens.accent,
        unfocusedBorderColor = tokens.cardBorderColor,
      ),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("input_search_history"),
    )

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      SelectorDropdown(
        label = "Dompet",
        selectedLabel = state.wallets.find { it.id == state.historyWalletFilter }
          ?.let { "${it.icon} ${it.name}" } ?: "Semua dompet",
        options = listOf("" to "Semua dompet") + state.wallets.map { it.id to "${it.icon} ${it.name}" },
        onSelect = onWalletFilterChange,
        modifier = Modifier.weight(1f),
      )
      val allCats = INCOME_CATEGORIES + state.categories
      SelectorDropdown(
        label = "Kategori",
        selectedLabel = allCats.find { it.id == state.historyCategoryFilter }
          ?.let { "${it.icon} ${it.name}" } ?: "Semua kategori",
        options = listOf("" to "Semua kategori") + allCats.map { it.id to "${it.icon} ${it.name}" },
        onSelect = onCategoryFilterChange,
        modifier = Modifier.weight(1f),
      )
    }

    Text(
      text = "Geser untuk ganti bulan. Ketuk catatan untuk mengedit.",
      color = if (tokens.isWin7Aero) Color.White.copy(alpha = 0.88f) else tokens.textMuted,
      fontSize = 12.sp,
      modifier = Modifier.padding(horizontal = 4.dp),
    )

    HorizontalPager(
      state = pagerState,
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f),
    ) { page ->
      val monthKey = months[page]
      val q = state.historySearchQuery.trim().lowercase()
      val filtered = remember(
        state.transactions,
        monthKey,
        state.historyTypeFilter,
        state.historyWalletFilter,
        state.historyCategoryFilter,
        q,
      ) {
        state.transactions.filter { tx ->
          Formatters.monthKeyOf(tx.date) == monthKey &&
            (state.historyTypeFilter.isEmpty() || tx.type.key == state.historyTypeFilter) &&
            (state.historyWalletFilter.isEmpty() ||
              tx.walletId == state.historyWalletFilter ||
              tx.toWalletId == state.historyWalletFilter) &&
            (state.historyCategoryFilter.isEmpty() || tx.categoryId == state.historyCategoryFilter) &&
            (q.isEmpty() ||
              "${tx.note} ${categoryOf(tx).name} ${tx.amount.toLong()}".lowercase().contains(q))
        }.sortedWith(compareByDescending<TransactionItem> { it.date }.thenByDescending { it.id })
      }

      val sumIn = filtered.filter { it.type == TransactionType.IN }.sumOf { it.amount }
      val sumOut = filtered.filter { it.type == TransactionType.OUT }.sumOf { it.amount }

      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        item {
          DompetkuCard(title = Formatters.monthName(monthKey)) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
              PrivacyAmountText(
                text = "+${Formatters.formatRp(sumIn)}",
                hideBalance = hide,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = tokens.incomeColor,
              )
              PrivacyAmountText(
                text = "-${Formatters.formatRp(sumOut)}",
                hideBalance = hide,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = tokens.expenseColor,
              )
            }
          }
        }

        if (filtered.isEmpty()) {
          item {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 36.dp),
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
          items(filtered.size, key = { filtered[it].id }) { idx ->
            val tx = filtered[idx]
            val cat = categoryOf(tx)
            val showHeader = idx == 0 || filtered[idx - 1].date != tx.date
            val dotBorderColor = when (tx.type) {
              TransactionType.IN -> tokens.incomeColor
              TransactionType.OUT -> tokens.expenseColor
              TransactionType.TF -> tokens.accent
            }

            Column {
              if (showHeader) {
                Text(
                  text = Formatters.formatDateGroupHeader(tx.date).uppercase(),
                  color = if (tokens.isWin7Aero) Color.White else tokens.textMuted,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold,
                  letterSpacing = 0.6.sp,
                  modifier = Modifier.padding(start = 10.dp, top = 4.dp, bottom = 6.dp),
                )
              }

              // Path-style Timeline item
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Box(
                  modifier = Modifier
                    .width(44.dp)
                    .fillMaxHeight(),
                  contentAlignment = Alignment.Center,
                ) {
                  Canvas(modifier = Modifier.fillMaxSize()) {
                    drawLine(
                      brush = Brush.verticalGradient(listOf(tokens.accent, tokens.expenseColor)),
                      start = Offset(size.width / 2f, 0f),
                      end = Offset(size.width / 2f, size.height),
                      strokeWidth = 3.dp.toPx(),
                    )
                  }
                  Box(
                    modifier = Modifier
                      .size(34.dp)
                      .clip(CircleShape)
                      .background(tokens.sheetColor)
                      .border(2.5.dp, dotBorderColor, CircleShape),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(text = cat.icon, fontSize = 15.sp)
                  }
                }

                Spacer(modifier = Modifier.width(6.dp))

                DompetkuCard(
                  onClick = { onEditTx(tx) },
                  borderOverride = dotBorderColor.copy(alpha = 0.7f),
                  modifier = Modifier
                    .weight(1f)
                    .testTag("tx_card_${tx.id}"),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = tx.note.ifBlank { cat.name },
                        color = tokens.textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        text = "${cat.name} · ${Formatters.formatShortDate(tx.date)}",
                        color = tokens.textMuted,
                        fontSize = 12.sp,
                      )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                      val prefix = when (tx.type) {
                        TransactionType.IN -> "+"
                        TransactionType.OUT -> "-"
                        TransactionType.TF -> ""
                      }
                      val amtColor = when (tx.type) {
                        TransactionType.IN -> tokens.incomeColor
                        TransactionType.OUT -> tokens.expenseColor
                        TransactionType.TF -> tokens.accent
                      }
                      PrivacyAmountText(
                        text = "$prefix${Formatters.formatRp(tx.amount)}",
                        hideBalance = hide,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                        color = amtColor,
                      )

                      Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!tx.receiptPath.isNullOrBlank()) {
                          Box(
                            modifier = Modifier
                              .clickable { onPreviewReceipt(tx.receiptPath) }
                              .padding(horizontal = 6.dp, vertical = 4.dp),
                          ) {
                            Text("📎", fontSize = 13.sp)
                          }
                        }
                        Box(
                          modifier = Modifier
                            .clickable { onDeleteTx(tx) }
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        ) {
                          Text("hapus", color = tokens.textMuted, fontSize = 12.sp)
                        }
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
