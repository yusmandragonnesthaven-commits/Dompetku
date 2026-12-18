package com.example.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BillItem
import com.example.ui.components.DompetkuCard
import com.example.ui.components.DompetkuGhostButton
import com.example.ui.components.DompetkuPrimaryButton
import com.example.ui.components.PrivacyAmountText
import com.example.ui.components.SelectorDropdown
import com.example.ui.components.tourTarget
import com.example.ui.theme.LocalDompetkuTokens
import com.example.ui.viewmodel.DompetkuUiState
import com.example.util.Formatters
import java.util.Calendar

@Composable
fun BillsScreen(
  state: DompetkuUiState,
  onAddBill: (name: String, amount: Double, dueDay: Int, categoryId: String, walletId: String) -> Unit,
  onMarkPaid: (BillItem) -> Unit,
  onUnmarkPaid: (BillItem) -> Unit,
  onDeleteBill: (BillItem) -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalDompetkuTokens.current
  val hide = state.prefs.hideBalance
  val curMonth = remember { Formatters.currentMonthKey() }
  val todayDay = remember { Calendar.getInstance().get(Calendar.DAY_OF_MONTH) }

  var billName by remember { mutableStateOf("") }
  var billAmount by remember { mutableStateOf("") }
  var billDueDay by remember { mutableStateOf("10") }
  var selectedCatId by remember(state.categories) {
    mutableStateOf(state.categories.find { it.id == "c4" }?.id ?: state.categories.firstOrNull()?.id ?: "c4")
  }
  var selectedWalletId by remember { mutableStateOf("") }

  val totalBills = remember(state.bills) { state.bills.sumOf { it.amount } }
  val paidTotal = remember(state.bills, curMonth) {
    state.bills.filter { it.lastPaidMonth == curMonth }.sumOf { it.amount }
  }
  val unpaidTotal = (totalBills - paidTotal).coerceAtLeast(0.0)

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
    // Summary strip
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .tourTarget("bills_summary"),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        DompetkuCard(modifier = Modifier.weight(1f)) {
          Text("Belum dibayar", color = tokens.textMuted, fontSize = 12.sp)
          Spacer(modifier = Modifier.height(4.dp))
          PrivacyAmountText(
            text = Formatters.formatRp(unpaidTotal),
            hideBalance = hide,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
            color = tokens.expenseColor,
          )
        }
        DompetkuCard(modifier = Modifier.weight(1f)) {
          Text("Sudah dibayar", color = tokens.textMuted, fontSize = 12.sp)
          Spacer(modifier = Modifier.height(4.dp))
          PrivacyAmountText(
            text = Formatters.formatRp(paidTotal),
            hideBalance = hide,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
            color = tokens.incomeColor,
          )
        }
      }
    }

    // Add new recurring bill
    item {
      DompetkuCard(title = "Tambah Tagihan Rutin") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = billName,
            onValueChange = { billName = it },
            placeholder = { Text("Nama tagihan (mis. Listrik, WiFi, Kos)") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = fieldColors,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("input_bill_name"),
          )

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = billAmount,
              onValueChange = { billAmount = it.filter { ch -> ch.isDigit() } },
              placeholder = { Text("Nominal (Rp)") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              shape = RoundedCornerShape(12.dp),
              colors = fieldColors,
              modifier = Modifier
                .weight(1.4f)
                .testTag("input_bill_amount"),
            )
            OutlinedTextField(
              value = billDueDay,
              onValueChange = { raw ->
                val digits = raw.filter { it.isDigit() }.take(2)
                billDueDay = digits
              },
              label = { Text("Tgl (1-28)") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              shape = RoundedCornerShape(12.dp),
              colors = fieldColors,
              modifier = Modifier.weight(0.8f),
            )
          }

          if (state.categories.isNotEmpty()) {
            SelectorDropdown(
              label = "Kategori pengeluaran",
              selectedLabel = state.categories.find { it.id == selectedCatId }
                ?.let { "${it.icon} ${it.name}" } ?: "Pilih kategori",
              options = state.categories.map { it.id to "${it.icon} ${it.name}" },
              onSelect = { selectedCatId = it },
            )
          }

          if (state.wallets.isNotEmpty()) {
            SelectorDropdown(
              label = "Dompet pembayar",
              selectedLabel = state.wallets.find { it.id == selectedWalletId }
                ?.let { "${it.icon} ${it.name}" } ?: "Tanpa dompet",
              options = listOf("" to "Tanpa dompet") + state.wallets.map { it.id to "${it.icon} ${it.name}" },
              onSelect = { selectedWalletId = it },
            )
          }

          DompetkuPrimaryButton(
            text = "Simpan Tagihan",
            onClick = {
              val amt = billAmount.toDoubleOrNull() ?: 0.0
              val day = (billDueDay.toIntOrNull() ?: 1).coerceIn(1, 28)
              if (billName.isNotBlank() && amt > 0.0) {
                onAddBill(billName, amt, day, selectedCatId, selectedWalletId)
                billName = ""
                billAmount = ""
              }
            },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("btn_add_bill"),
          )
          Text(
            text = "Notifikasi otomatis muncul H-3 dan H-1 sebelum tanggal jatuh tempo. Menandai sudah dibayar otomatis mencatat pengeluaran.",
            color = tokens.textMuted,
            fontSize = 12.sp,
          )
        }
      }
    }

    if (state.bills.isEmpty()) {
      item {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "Belum ada tagihan rutin",
            color = if (tokens.isWin7Aero) Color.White else tokens.textMuted,
            fontSize = 14.sp,
          )
        }
      }
    } else {
      items(state.bills, key = { it.id }) { bill ->
        val isPaid = bill.lastPaidMonth == curMonth
        val diffDays = bill.dueDay - todayDay
        val statusText = when {
          isPaid -> "Lunas bulan ini"
          diffDays < 0 -> "Terlewat ${-diffDays} hari"
          diffDays == 0 -> "Jatuh tempo hari ini!"
          diffDays <= 3 -> "H-$diffDays menuju jatuh tempo"
          else -> "Tanggal ${bill.dueDay} tiap bulan"
        }
        val statusColor = when {
          isPaid -> tokens.incomeColor
          diffDays <= 1 -> tokens.expenseColor
          diffDays <= 3 -> tokens.warningColor
          else -> tokens.textMuted
        }
        val catName = state.categories.find { it.id == bill.categoryId }?.let { "${it.icon} ${it.name}" } ?: "🧾 Tagihan"

        DompetkuCard(borderOverride = if (!isPaid && diffDays in 0..3) statusColor else null) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "🔔 ${bill.name}",
                color = tokens.textPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
              )
              Text(
                text = "$catName · Tgl ${bill.dueDay}",
                color = tokens.textMuted,
                fontSize = 12.sp,
              )
            }
            PrivacyAmountText(
              text = Formatters.formatRp(bill.amount),
              hideBalance = hide,
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = if (isPaid) tokens.incomeColor else tokens.textPrimary,
            )
          }

          Spacer(modifier = Modifier.height(6.dp))

          Surface(
            shape = RoundedCornerShape(10.dp),
            color = statusColor.copy(alpha = 0.16f),
          ) {
            Text(
              text = statusText,
              color = statusColor,
              fontWeight = FontWeight.Bold,
              fontSize = 12.sp,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }

          Spacer(modifier = Modifier.height(10.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (!isPaid) {
              DompetkuPrimaryButton(
                text = "Tandai sudah dibayar",
                onClick = { onMarkPaid(bill) },
                modifier = Modifier
                  .weight(1f)
                  .testTag("btn_pay_bill_${bill.id}"),
              )
            } else {
              DompetkuGhostButton(
                text = "Batal lunas",
                onClick = { onUnmarkPaid(bill) },
                modifier = Modifier.weight(1f),
              )
            }
            Text(
              text = "hapus",
              color = tokens.textMuted,
              fontSize = 13.sp,
              modifier = Modifier
                .clickable { onDeleteBill(bill) }
                .padding(horizontal = 10.dp, vertical = 8.dp),
            )
          }
        }
      }
    }
  }
}
