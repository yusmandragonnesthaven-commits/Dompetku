package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.CategoryItem
import com.example.data.model.INCOME_CATEGORIES
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionType
import com.example.data.model.WalletItem
import com.example.ui.theme.LocalDompetkuTokens
import com.example.ui.viewmodel.TransactionPrefill
import com.example.util.Formatters
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionFormSheet(
  editingTx: TransactionItem?,
  prefill: TransactionPrefill?,
  categories: List<CategoryItem>,
  wallets: List<WalletItem>,
  onCopyReceiptUri: suspend (Uri) -> String?,
  onSave: (
    existingId: String?,
    type: TransactionType,
    amount: Double,
    categoryId: String,
    walletId: String,
    toWalletId: String,
    note: String,
    date: String,
    receiptPath: String?,
    repeatMonthly: Boolean,
  ) -> Unit,
  onSaveAsTemplate: (
    type: TransactionType,
    amount: Double,
    categoryId: String,
    walletId: String,
    note: String,
  ) -> Unit,
  onDismiss: () -> Unit,
) {
  val tokens = LocalDompetkuTokens.current
  val scope = rememberCoroutineScope()
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  var txType by remember(editingTx, prefill) {
    mutableStateOf(editingTx?.type ?: prefill?.type ?: TransactionType.OUT)
  }
  var amountText by remember(editingTx, prefill) {
    val initAmt = editingTx?.amount ?: prefill?.amount
    mutableStateOf(
      if (initAmt != null && initAmt > 0) initAmt.toLong().toString() else ""
    )
  }
  val availableCats = if (txType == TransactionType.IN) INCOME_CATEGORIES else categories
  var selectedCatId by remember(editingTx, txType, categories) {
    val initial = editingTx?.categoryId?.takeIf { id -> availableCats.any { it.id == id } }
      ?: availableCats.firstOrNull()?.id.orEmpty()
    mutableStateOf(initial)
  }
  LaunchedEffect(txType, categories) {
    val list = if (txType == TransactionType.IN) INCOME_CATEGORIES else categories
    if (list.none { it.id == selectedCatId }) {
      selectedCatId = list.firstOrNull()?.id.orEmpty()
    }
  }

  var walletId by remember(editingTx, wallets) {
    mutableStateOf(editingTx?.walletId ?: "")
  }
  var toWalletId by remember(editingTx, wallets) {
    mutableStateOf(
      editingTx?.toWalletId?.takeIf { it.isNotEmpty() }
        ?: wallets.getOrNull(1)?.id
        ?: wallets.firstOrNull()?.id
        ?: ""
    )
  }
  var noteText by remember(editingTx, prefill) {
    mutableStateOf(editingTx?.note ?: prefill?.note ?: "")
  }
  var dateText by remember(editingTx) {
    mutableStateOf(editingTx?.date ?: Formatters.today())
  }
  var repeatMonthly by remember(editingTx) { mutableStateOf(false) }
  var receiptPath by remember(editingTx) { mutableStateOf(editingTx?.receiptPath) }
  var errorMsg by remember { mutableStateOf("") }
  var showDatePicker by remember { mutableStateOf(false) }

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri ->
    if (uri != null) {
      scope.launch {
        val copied = onCopyReceiptUri(uri)
        if (copied != null) receiptPath = copied
      }
    }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = tokens.sheetColor,
    contentColor = tokens.textPrimary,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 18.dp)
        .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = if (editingTx != null) "Edit transaksi" else "Catat transaksi",
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
        color = tokens.textPrimary,
      )

      // Segmented type selector
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(14.dp))
          .background(tokens.inputColor)
          .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        TransactionType.entries.forEach { t ->
          val active = txType == t
          Surface(
            onClick = { txType = t; errorMsg = "" },
            shape = RoundedCornerShape(10.dp),
            color = if (active) tokens.accent else tokens.inputColor.copy(alpha = 0f),
            modifier = Modifier
              .weight(1f)
              .height(44.dp)
              .testTag("seg_${t.key}"),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Text(
                text = t.label,
                color = if (active) tokens.onAccent else tokens.textPrimary,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                fontSize = 13.sp,
              )
            }
          }
        }
      }

      val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = tokens.textPrimary,
        unfocusedTextColor = tokens.textPrimary,
        focusedContainerColor = tokens.inputColor,
        unfocusedContainerColor = tokens.inputColor,
        focusedBorderColor = tokens.accent,
        unfocusedBorderColor = tokens.cardBorderColor,
        focusedLabelColor = tokens.accent,
        unfocusedLabelColor = tokens.textMuted,
      )

      OutlinedTextField(
        value = amountText,
        onValueChange = { raw ->
          amountText = raw.filter { it.isDigit() }
          errorMsg = ""
        },
        label = { Text("Jumlah (Rp)") },
        singleLine = true,
        textStyle = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.ExtraBold),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        shape = RoundedCornerShape(14.dp),
        colors = fieldColors,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("input_amount"),
      )

      if (txType != TransactionType.TF) {
        SelectorDropdown(
          label = "Kategori",
          selectedLabel = availableCats.find { it.id == selectedCatId }
            ?.let { "${it.icon} ${it.name}" } ?: "Pilih kategori",
          options = availableCats.map { it.id to "${it.icon} ${it.name}" },
          onSelect = { selectedCatId = it },
        )
      }

      SelectorDropdown(
        label = if (txType == TransactionType.TF) "Dari dompet" else "Dompet",
        selectedLabel = wallets.find { it.id == walletId }
          ?.let { "${it.icon} ${it.name}" } ?: "Tanpa dompet",
        options = listOf("" to "Tanpa dompet") + wallets.map { it.id to "${it.icon} ${it.name}" },
        onSelect = { walletId = it },
      )

      if (txType == TransactionType.TF) {
        SelectorDropdown(
          label = "Ke dompet",
          selectedLabel = wallets.find { it.id == toWalletId }
            ?.let { "${it.icon} ${it.name}" } ?: "Pilih dompet tujuan",
          options = wallets.map { it.id to "${it.icon} ${it.name}" },
          onSelect = { toWalletId = it },
        )
      }

      OutlinedTextField(
        value = noteText,
        onValueChange = { noteText = it },
        label = { Text("Catatan (opsional)") },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = fieldColors,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("input_note"),
      )

      Surface(
        onClick = { showDatePicker = true },
        shape = RoundedCornerShape(14.dp),
        color = tokens.inputColor,
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("📅 Tanggal", color = tokens.textMuted, fontSize = 14.sp)
          Spacer(modifier = Modifier.weight(1f))
          Text(
            text = "${Formatters.formatShortDate(dateText)} ($dateText)",
            color = tokens.textPrimary,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
          )
        }
      }

      if (editingTx == null && txType != TransactionType.TF) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier
            .fillMaxWidth()
            .clickable { repeatMonthly = !repeatMonthly },
        ) {
          Checkbox(checked = repeatMonthly, onCheckedChange = { repeatMonthly = it })
          Text("Ulangi tiap bulan", color = tokens.textPrimary, fontSize = 14.sp)
        }
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        DompetkuGhostButton(
          text = "📎 Foto struk",
          onClick = {
            photoPickerLauncher.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
          },
          modifier = Modifier.weight(1f),
        )
        if (receiptPath != null) {
          AsyncImage(
            model = File(receiptPath!!),
            contentDescription = "Pratinjau foto struk",
            contentScale = ContentScale.Crop,
            modifier = Modifier
              .size(48.dp)
              .clip(RoundedCornerShape(10.dp)),
          )
          DompetkuGhostButton(
            text = "Hapus foto",
            onClick = { receiptPath = null },
          )
        }
      }

      DompetkuGhostButton(
        text = "⚡ Simpan sebagai template",
        onClick = {
          val amt = amountText.toDoubleOrNull() ?: 0.0
          onSaveAsTemplate(txType, amt, selectedCatId, walletId, noteText)
        },
        modifier = Modifier.fillMaxWidth(),
      )

      if (errorMsg.isNotEmpty()) {
        Text(text = errorMsg, color = tokens.expenseColor, fontSize = 13.sp)
      }

      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        DompetkuGhostButton(
          text = "Batal",
          onClick = onDismiss,
          modifier = Modifier.weight(1f),
        )
        DompetkuPrimaryButton(
          text = "Simpan",
          onClick = {
            val amt = amountText.toDoubleOrNull() ?: 0.0
            if (amt <= 0.0) {
              errorMsg = "Isi jumlah lebih dari 0"
              return@DompetkuPrimaryButton
            }
            if (txType != TransactionType.TF && selectedCatId.isEmpty()) {
              errorMsg = "Tambahkan kategori pengeluaran dulu di menu Kategori"
              return@DompetkuPrimaryButton
            }
            if (txType == TransactionType.TF && (walletId.isEmpty() || walletId == toWalletId)) {
              errorMsg = "Pilih dua dompet berbeda"
              return@DompetkuPrimaryButton
            }
            onSave(
              editingTx?.id,
              txType,
              amt,
              selectedCatId,
              walletId,
              toWalletId,
              noteText,
              dateText,
              receiptPath,
              repeatMonthly,
            )
          },
          modifier = Modifier
            .weight(2f)
            .testTag("btn_save_tx"),
        )
      }
    }
  }

  if (showDatePicker) {
    val pickerState = rememberDatePickerState()
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            pickerState.selectedDateMillis?.let { millis ->
              val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
              }
              dateText = sdf.format(Date(millis))
            }
            showDatePicker = false
          }
        ) { Text("Pilih") }
      },
      dismissButton = {
        TextButton(onClick = { showDatePicker = false }) { Text("Batal") }
      },
    ) {
      DatePicker(state = pickerState)
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectorDropdown(
  label: String,
  selectedLabel: String,
  options: List<Pair<String, String>>,
  onSelect: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalDompetkuTokens.current
  var expanded by remember { mutableStateOf(false) }

  ExposedDropdownMenuBox(
    expanded = expanded,
    onExpandedChange = { expanded = !expanded },
    modifier = modifier.fillMaxWidth(),
  ) {
    OutlinedTextField(
      value = selectedLabel,
      onValueChange = {},
      readOnly = true,
      label = { Text(label) },
      trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
      shape = RoundedCornerShape(14.dp),
      colors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = tokens.textPrimary,
        unfocusedTextColor = tokens.textPrimary,
        focusedContainerColor = tokens.inputColor,
        unfocusedContainerColor = tokens.inputColor,
        focusedBorderColor = tokens.accent,
        unfocusedBorderColor = tokens.cardBorderColor,
        focusedLabelColor = tokens.accent,
        unfocusedLabelColor = tokens.textMuted,
      ),
      modifier = Modifier
        .fillMaxWidth()
        .menuAnchor(),
    )
    ExposedDropdownMenu(
      expanded = expanded,
      onDismissRequest = { expanded = false },
    ) {
      options.forEach { (id, text) ->
        DropdownMenuItem(
          text = { Text(text) },
          onClick = {
            onSelect(id)
            expanded = false
          },
        )
      }
    }
  }
}
