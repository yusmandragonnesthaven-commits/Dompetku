package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DebtItem
import com.example.data.model.DebtStatus
import com.example.data.model.DebtType
import com.example.ui.components.DompetkuCard
import com.example.ui.components.DompetkuGhostButton
import com.example.ui.components.DompetkuPrimaryButton
import com.example.ui.components.PrivacyAmountText
import com.example.ui.components.ProgressMeterBar
import com.example.ui.components.SelectorDropdown
import com.example.ui.components.tourTarget
import com.example.ui.theme.LocalDompetkuTokens
import com.example.ui.viewmodel.DompetkuUiState
import com.example.util.Formatters
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtScreen(
  state: DompetkuUiState,
  onAddDebt: (
    type: DebtType,
    personName: String,
    title: String,
    totalAmount: Double,
    dueDate: String,
    reminderEnabled: Boolean,
  ) -> Unit,
  onPayInstallment: (
    debt: DebtItem,
    amount: Double,
    recordAsTransaction: Boolean,
    walletId: String,
  ) -> Unit,
  onDeleteDebt: (DebtItem) -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalDompetkuTokens.current
  val hide = state.prefs.hideBalance
  val todayStr = remember { Formatters.today() }

  var filterTab by remember { mutableStateOf("all") } // all, utang, piutang, lunas
  var newType by remember { mutableStateOf(DebtType.UTANG) }
  var personName by remember { mutableStateOf("") }
  var title by remember { mutableStateOf("") }
  var nominalText by remember { mutableStateOf("") }
  var dueDate by remember { mutableStateOf(todayStr) }
  var reminderEnabled by remember { mutableStateOf(true) }
  var showDuePicker by remember { mutableStateOf(false) }

  val totalUtang = remember(state.debts) {
    state.debts.filter { it.type == DebtType.UTANG }.sumOf { it.remainingAmount }
  }
  val totalPiutang = remember(state.debts) {
    state.debts.filter { it.type == DebtType.PIUTANG }.sumOf { it.remainingAmount }
  }

  val filteredDebts = remember(state.debts, filterTab) {
    when (filterTab) {
      "utang" -> state.debts.filter { it.type == DebtType.UTANG && it.status != DebtStatus.LUNAS }
      "piutang" -> state.debts.filter { it.type == DebtType.PIUTANG && it.status != DebtStatus.LUNAS }
      "lunas" -> state.debts.filter { it.status == DebtStatus.LUNAS }
      else -> state.debts
    }
  }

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
    // Summary cards
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .tourTarget("debt_summary"),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        DompetkuCard(modifier = Modifier.weight(1f)) {
          Text("Total Utang", color = tokens.textMuted, fontSize = 12.sp)
          Spacer(modifier = Modifier.height(4.dp))
          PrivacyAmountText(
            text = Formatters.formatRp(totalUtang),
            hideBalance = hide,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
            color = tokens.expenseColor,
          )
        }
        DompetkuCard(modifier = Modifier.weight(1f)) {
          Text("Total Piutang", color = tokens.textMuted, fontSize = 12.sp)
          Spacer(modifier = Modifier.height(4.dp))
          PrivacyAmountText(
            text = Formatters.formatRp(totalPiutang),
            hideBalance = hide,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
            color = tokens.incomeColor,
          )
        }
      }
    }

    // Filter chips
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(14.dp))
          .background(tokens.inputColor)
          .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        val tabs = listOf(
          "all" to "Semua",
          "utang" to "Utang",
          "piutang" to "Piutang",
          "lunas" to "Lunas",
        )
        tabs.forEach { (key, label) ->
          val active = filterTab == key
          Surface(
            onClick = { filterTab = key },
            shape = RoundedCornerShape(10.dp),
            color = if (active) tokens.accent else Color.Transparent,
            modifier = Modifier
              .weight(1f)
              .height(44.dp),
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
    }

    // Add new Utang / Piutang form
    item {
      DompetkuCard(title = "Catat Utang / Piutang") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(tokens.inputColor)
              .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            DebtType.entries.forEach { dt ->
              val active = newType == dt
              Surface(
                onClick = { newType = dt },
                shape = RoundedCornerShape(10.dp),
                color = if (active) tokens.accent else Color.Transparent,
                modifier = Modifier
                  .weight(1f)
                  .height(44.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Text(
                    text = if (dt == DebtType.UTANG) "Saya Berutang" else "Teman Berutang (Piutang)",
                    color = if (active) tokens.onAccent else tokens.textPrimary,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 12.sp,
                  )
                }
              }
            }
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = personName,
              onValueChange = { personName = it },
              placeholder = { Text("Nama pihak") },
              singleLine = true,
              shape = RoundedCornerShape(12.dp),
              colors = fieldColors,
              modifier = Modifier
                .weight(1f)
                .testTag("input_debt_person"),
            )
            OutlinedTextField(
              value = nominalText,
              onValueChange = { nominalText = it.filter { ch -> ch.isDigit() } },
              placeholder = { Text("Nominal (Rp)") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              shape = RoundedCornerShape(12.dp),
              colors = fieldColors,
              modifier = Modifier
                .weight(1f)
                .testTag("input_debt_amount"),
            )
          }

          OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            placeholder = { Text("Keterangan (mis. Pinjam modal / makan)") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth(),
          )

          Surface(
            onClick = { showDuePicker = true },
            shape = RoundedCornerShape(12.dp),
            color = tokens.inputColor,
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("📅 Jatuh tempo", color = tokens.textMuted, fontSize = 13.sp)
              Spacer(modifier = Modifier.weight(1f))
              Text(
                text = if (dueDate.isNotBlank()) "${Formatters.formatShortDate(dueDate)} ($dueDate)" else "Pilih tanggal",
                color = tokens.textPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
              )
            }
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
              .fillMaxWidth()
              .clickable { reminderEnabled = !reminderEnabled },
          ) {
            Checkbox(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
            Text("Aktifkan pengingat jatuh tempo", color = tokens.textPrimary, fontSize = 13.sp)
          }

          DompetkuPrimaryButton(
            text = "Simpan ${newType.label}",
            onClick = {
              val amt = nominalText.toDoubleOrNull() ?: 0.0
              if (personName.isNotBlank() && amt > 0.0) {
                onAddDebt(newType, personName, title, amt, dueDate, reminderEnabled)
                personName = ""
                title = ""
                nominalText = ""
              }
            },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("btn_add_debt"),
          )
        }
      }
    }

    if (filteredDebts.isEmpty()) {
      item {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "Belum ada catatan utang atau piutang",
            color = if (tokens.isWin7Aero) Color.White else tokens.textMuted,
            fontSize = 14.sp,
          )
        }
      }
    } else {
      items(filteredDebts, key = { it.id }) { debt ->
        var cicilInput by remember(debt.id) { mutableStateOf("") }
        var recordTx by remember(debt.id) { mutableStateOf(true) }
        var selectedWallet by remember(debt.id) { mutableStateOf("") }

        val progress = if (debt.totalAmount > 0.0) (debt.paidAmount / debt.totalAmount).toFloat() else 0f
        val accentColor = if (debt.type == DebtType.UTANG) tokens.expenseColor else tokens.incomeColor
        val isOverdue = debt.status != DebtStatus.LUNAS &&
          debt.dueDate.isNotBlank() &&
          debt.dueDate <= todayStr

        DompetkuCard(borderOverride = if (isOverdue) tokens.expenseColor else null) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "${if (debt.type == DebtType.UTANG) "💸" else "🤝"} ${debt.personName} · ${debt.type.label}",
                color = tokens.textPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
              )
              Text(
                text = debt.title,
                color = tokens.textMuted,
                fontSize = 13.sp,
              )
            }
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = when (debt.status) {
                DebtStatus.LUNAS -> tokens.incomeColor.copy(alpha = 0.18f)
                DebtStatus.CICILAN -> tokens.warningColor.copy(alpha = 0.2f)
                DebtStatus.BELUM_LUNAS -> accentColor.copy(alpha = 0.18f)
              },
            ) {
              Text(
                text = debt.status.label,
                color = when (debt.status) {
                  DebtStatus.LUNAS -> tokens.incomeColor
                  DebtStatus.CICILAN -> tokens.warningColor
                  DebtStatus.BELUM_LUNAS -> accentColor
                },
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
          }

          Spacer(modifier = Modifier.height(6.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            PrivacyAmountText(
              text = "Sisa: ${Formatters.formatRp(debt.remainingAmount)}",
              hideBalance = hide,
              style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
              color = if (debt.status == DebtStatus.LUNAS) tokens.incomeColor else accentColor,
              modifier = Modifier.weight(1f),
            )
            PrivacyAmountText(
              text = "Total: ${Formatters.formatRp(debt.totalAmount)}",
              hideBalance = hide,
              style = MaterialTheme.typography.labelMedium,
              color = tokens.textMuted,
            )
          }

          Spacer(modifier = Modifier.height(6.dp))
          ProgressMeterBar(progress = progress, fillColor = accentColor)

          if (debt.dueDate.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = if (isOverdue) {
                "⏰ Jatuh tempo ${Formatters.formatShortDate(debt.dueDate)} (Sudah/Hari ini)"
              } else {
                "📅 Jatuh tempo: ${Formatters.formatShortDate(debt.dueDate)}"
              },
              color = if (isOverdue) tokens.expenseColor else tokens.textMuted,
              fontSize = 12.sp,
            )
          }

          if (debt.status != DebtStatus.LUNAS) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              OutlinedTextField(
                value = cicilInput,
                onValueChange = { cicilInput = it.filter { ch -> ch.isDigit() } },
                placeholder = { Text("Cicil (Rp)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                modifier = Modifier.weight(1f),
              )
              DompetkuPrimaryButton(
                text = "Bayar",
                onClick = {
                  val amt = cicilInput.toDoubleOrNull() ?: 0.0
                  if (amt > 0.0) {
                    onPayInstallment(debt, amt, recordTx, selectedWallet)
                    cicilInput = ""
                  }
                },
              )
              DompetkuGhostButton(
                text = "Lunas",
                onClick = {
                  onPayInstallment(debt, debt.remainingAmount, recordTx, selectedWallet)
                },
              )
            }

            if (state.wallets.isNotEmpty() && recordTx) {
              Spacer(modifier = Modifier.height(6.dp))
              SelectorDropdown(
                label = "Dompet pencatatan",
                selectedLabel = state.wallets.find { it.id == selectedWallet }
                  ?.let { "${it.icon} ${it.name}" } ?: "Tanpa dompet",
                options = listOf("" to "Tanpa dompet") + state.wallets.map { it.id to "${it.icon} ${it.name}" },
                onSelect = { selectedWallet = it },
              )
            }

            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier
                .fillMaxWidth()
                .clickable { recordTx = !recordTx },
            ) {
              Checkbox(checked = recordTx, onCheckedChange = { recordTx = it })
              Text(
                text = if (debt.type == DebtType.UTANG) "Catat sebagai pengeluaran" else "Catat sebagai pemasukan",
                color = tokens.textMuted,
                fontSize = 12.sp,
              )
              Spacer(modifier = Modifier.weight(1f))
              Text(
                text = "hapus",
                color = tokens.textMuted,
                fontSize = 12.sp,
                modifier = Modifier
                  .clickable { onDeleteDebt(debt) }
                  .padding(8.dp),
              )
            }
          } else {
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
              Text(
                text = "hapus",
                color = tokens.textMuted,
                fontSize = 12.sp,
                modifier = Modifier
                  .clickable { onDeleteDebt(debt) }
                  .padding(8.dp),
              )
            }
          }
        }
      }
    }
  }

  if (showDuePicker) {
    val pickerState = rememberDatePickerState()
    DatePickerDialog(
      onDismissRequest = { showDuePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            pickerState.selectedDateMillis?.let { millis ->
              val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
              }
              dueDate = sdf.format(Date(millis))
            }
            showDuePicker = false
          }
        ) { Text("Pilih") }
      },
      dismissButton = {
        TextButton(onClick = { showDuePicker = false }) { Text("Batal") }
      },
    ) {
      DatePicker(state = pickerState)
    }
  }
}
