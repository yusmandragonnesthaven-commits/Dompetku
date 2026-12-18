package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.RecurringRule
import com.example.data.model.TransactionTemplate
import com.example.data.model.TrashItem
import com.example.data.model.WalletItem
import com.example.ui.components.DompetkuCard
import com.example.ui.components.DompetkuGhostButton
import com.example.ui.components.DompetkuPrimaryButton
import com.example.ui.components.tourTarget
import com.example.ui.theme.LocalDompetkuTokens
import com.example.ui.viewmodel.DompetkuUiState
import com.example.util.Formatters
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  state: DompetkuUiState,
  onSavePin: (currentPin: String, newPin: String, confirmPin: String) -> Unit,
  onRemovePin: (currentPin: String) -> Unit,
  onToggleBiometric: (Boolean) -> Unit,
  onToggleAutoBackup: (Boolean) -> Unit,
  onShareBackupIntent: suspend () -> Intent?,
  onRestoreAutoBackup: () -> Unit,
  onReplayTour: () -> Unit,
  onDeleteTemplate: (TransactionTemplate) -> Unit,
  onRestoreTrash: (TrashItem) -> Unit,
  onDeleteTrashForever: (String) -> Unit,
  onEmptyTrash: () -> Unit,
  onSetReminder: (String) -> Unit,
  onDisableReminder: () -> Unit,
  onTestNotification: () -> Unit,
  onDeleteRecurring: (RecurringRule) -> Unit,
  onAddWallet: (name: String, icon: String) -> Unit,
  onUpdateWallet: (WalletItem) -> Unit,
  onDeleteWallet: (WalletItem) -> Unit,
  onGenerateCsv: suspend () -> String,
  onGenerateBackupJson: suspend () -> String,
  onRestoreBackupJson: (String) -> Unit,
  onResetAll: (currentPin: String) -> Unit,
  onExitApp: () -> Unit,
  onShowToast: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalDompetkuTokens.current
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var pinCurrent by remember { mutableStateOf("") }
  var pinNew by remember { mutableStateOf("") }
  var pinConfirm by remember { mutableStateOf("") }
  var confirmEmptyTrash by remember { mutableStateOf(false) }
  var confirmReset by remember { mutableStateOf(false) }

  var remTimeInput by remember(state.prefs.reminderTime) {
    mutableStateOf(state.prefs.reminderTime.ifBlank { "20:00" })
  }

  val walletLogos = listOf("👛", "💵", "🏦", "💳", "📱", "🪙", "💰", "🏧", "🐷", "💎", "🧧", "🏠")
  var selectedWalletIcon by remember { mutableStateOf("👛") }
  var newWalletName by remember { mutableStateOf("") }

  val notifPermLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { granted ->
    if (granted) onTestNotification()
  }

  val csvExportLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("text/csv")
  ) { uri ->
    if (uri != null) {
      scope.launch {
        val csv = onGenerateCsv()
        context.contentResolver.openOutputStream(uri)?.use { it.write(csv.toByteArray()) }
        onShowToast("CSV berhasil disimpan")
      }
    }
  }

  val jsonBackupLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/json")
  ) { uri ->
    if (uri != null) {
      scope.launch {
        val json = onGenerateBackupJson()
        context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
        onShowToast("Cadangan JSON disimpan")
      }
    }
  }

  val jsonRestoreLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument()
  ) { uri ->
    if (uri != null) {
      scope.launch {
        val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText()
        if (raw != null) onRestoreBackupJson(raw)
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
  )

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 128.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Kunci PIN & Sidik Jari
    item {
      DompetkuCard(
        title = "Kunci PIN & Sidik Jari",
        modifier = Modifier.tourTarget("security_pin_card"),
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = if (state.prefs.hasPin) {
              "PIN aktif. Isi PIN saat ini untuk mengubah atau menghapus."
            } else {
              "PIN belum aktif."
            },
            color = tokens.textMuted,
            fontSize = 13.sp,
          )
          if (state.prefs.hasPin) {
            OutlinedTextField(
              value = pinCurrent,
              onValueChange = { pinCurrent = it.filter { ch -> ch.isDigit() }.take(6) },
              placeholder = { Text("PIN saat ini") },
              visualTransformation = PasswordVisualTransformation(),
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
              shape = RoundedCornerShape(12.dp),
              colors = fieldColors,
              modifier = Modifier.fillMaxWidth(),
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = pinNew,
              onValueChange = { pinNew = it.filter { ch -> ch.isDigit() }.take(6) },
              placeholder = { Text("PIN baru (4-6)") },
              visualTransformation = PasswordVisualTransformation(),
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
              shape = RoundedCornerShape(12.dp),
              colors = fieldColors,
              modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
              value = pinConfirm,
              onValueChange = { pinConfirm = it.filter { ch -> ch.isDigit() }.take(6) },
              placeholder = { Text("Ulangi PIN") },
              visualTransformation = PasswordVisualTransformation(),
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
              shape = RoundedCornerShape(12.dp),
              colors = fieldColors,
              modifier = Modifier.weight(1f),
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DompetkuPrimaryButton(
              text = "Simpan",
              onClick = {
                onSavePin(pinCurrent, pinNew, pinConfirm)
                pinCurrent = ""
                pinNew = ""
                pinConfirm = ""
              },
              modifier = Modifier.weight(1f),
            )
            DompetkuGhostButton(
              text = "Hapus PIN",
              onClick = {
                onRemovePin(pinCurrent)
                pinCurrent = ""
              },
              modifier = Modifier.weight(1f),
            )
          }
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "👆 Login sidik jari (alternatif PIN)",
                color = tokens.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = when {
                  !state.isBiometricSupported -> "Perangkat belum mendukung/mendaftarkan biometrik."
                  !state.prefs.hasPin -> "Atur PIN dulu sebagai cadangan sebelum mengaktifkan."
                  else -> "Buka aplikasi cepat dengan sidik jari. PIN tetap tersedia sebagai cadangan."
                },
                color = tokens.textMuted,
                fontSize = 12.sp,
              )
            }
            Switch(
              checked = state.prefs.biometricEnabled,
              onCheckedChange = onToggleBiometric,
              enabled = state.isBiometricSupported && state.prefs.hasPin,
              colors = SwitchDefaults.colors(
                checkedThumbColor = tokens.onAccent,
                checkedTrackColor = tokens.accent,
              ),
              modifier = Modifier.testTag("switch_biometric"),
            )
          }
          Text(
            text = "PIN disimpan terenkripsi (PBKDF2). Terkunci 30 detik+ setelah 5 kali salah, kunci otomatis saat aplikasi ditinggal atau diam 2 menit.",
            color = tokens.textMuted,
            fontSize = 12.sp,
          )
        }
      }
    }

    // Template transaksi
    item {
      DompetkuCard(title = "Template transaksi") {
        if (state.templates.isEmpty()) {
          Text("Kosong.", color = tokens.textMuted, fontSize = 13.sp)
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            state.templates.forEach { tpl ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "${tpl.icon} ${tpl.name} · ${Formatters.formatRp(tpl.amount)}",
                  color = tokens.textPrimary,
                  fontSize = 14.sp,
                  modifier = Modifier.weight(1f),
                )
                DompetkuGhostButton(text = "Hapus", onClick = { onDeleteTemplate(tpl) })
              }
            }
          }
        }
      }
    }

    // Tempat sampah
    item {
      val dateFmt = remember { SimpleDateFormat("dd/MM/yyyy", Locale("id", "ID")) }
      DompetkuCard(title = "Tempat sampah") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "Item terhapus disimpan 30 hari dan bisa dipulihkan.",
            color = tokens.textMuted,
            fontSize = 13.sp,
          )
          if (state.trashItems.isEmpty()) {
            Text("Sampah kosong.", color = tokens.textMuted, fontSize = 13.sp)
          } else {
            state.trashItems.forEach { item ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(item.displayLabel, color = tokens.textPrimary, fontSize = 14.sp)
                  Text(
                    dateFmt.format(Date(item.deletedAtMillis)),
                    color = tokens.textMuted,
                    fontSize = 12.sp,
                  )
                }
                DompetkuGhostButton(text = "Pulihkan", onClick = { onRestoreTrash(item) })
                DompetkuGhostButton(
                  text = "✕",
                  textColor = tokens.expenseColor,
                  onClick = { onDeleteTrashForever(item.id) },
                )
              }
            }
          }
          DompetkuGhostButton(
            text = if (confirmEmptyTrash) "Yakin? Tap sekali lagi" else "Kosongkan sampah",
            onClick = {
              if (state.trashItems.isEmpty()) return@DompetkuGhostButton
              if (!confirmEmptyTrash) {
                confirmEmptyTrash = true
              } else {
                confirmEmptyTrash = false
                onEmptyTrash()
              }
            },
          )
        }
      }
    }

    // Pengingat harian
    item {
      DompetkuCard(title = "Pengingat harian") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            OutlinedTextField(
              value = remTimeInput,
              onValueChange = { remTimeInput = it },
              placeholder = { Text("20:00") },
              singleLine = true,
              shape = RoundedCornerShape(12.dp),
              colors = fieldColors,
              modifier = Modifier.width(96.dp),
            )
            DompetkuPrimaryButton(
              text = "Aktifkan",
              onClick = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                  notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                onSetReminder(remTimeInput)
              },
              modifier = Modifier.weight(1f),
            )
            DompetkuGhostButton(text = "Matikan", onClick = onDisableReminder)
            DompetkuGhostButton(
              text = "Tes",
              onClick = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                  notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                  onTestNotification()
                }
              },
            )
          }
          Text(
            text = if (state.prefs.reminderTime.isNotEmpty()) {
              "Aktif setiap ${state.prefs.reminderTime}. Pengingat muncul saat aplikasi terbuka."
            } else {
              "Belum aktif."
            },
            color = tokens.textMuted,
            fontSize = 12.sp,
          )
        }
      }
    }

    // Transaksi berulang
    item {
      DompetkuCard(title = "Transaksi berulang") {
        if (state.recurringRules.isEmpty()) {
          Text(
            text = "Centang Ulangi tiap bulan saat mencatat transaksi.",
            color = tokens.textMuted,
            fontSize = 13.sp,
          )
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            state.recurringRules.forEach { rule ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "${rule.note.ifBlank { "Tanpa catatan" }} · ${Formatters.formatRp(rule.amount)} · tgl ${rule.day}",
                  color = tokens.textPrimary,
                  fontSize = 14.sp,
                  modifier = Modifier.weight(1f),
                )
                DompetkuGhostButton(text = "Hapus", onClick = { onDeleteRecurring(rule) })
              }
            }
          }
        }
      }
    }

    // Dompet manager
    item {
      DompetkuCard(title = "Dompet") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          state.wallets.forEach { w ->
            var wIcon by remember(w.id, w.icon) { mutableStateOf(w.icon) }
            var wName by remember(w.id, w.name) { mutableStateOf(w.name) }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              OutlinedTextField(
                value = wIcon,
                onValueChange = {
                  wIcon = it
                  onUpdateWallet(w.copy(icon = it.ifBlank { w.icon }))
                },
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(textAlign = TextAlign.Center),
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                modifier = Modifier.width(60.dp),
              )
              OutlinedTextField(
                value = wName,
                onValueChange = {
                  wName = it
                  if (it.isNotBlank()) onUpdateWallet(w.copy(name = it.trim()))
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                modifier = Modifier.weight(1f),
              )
              DompetkuGhostButton(text = "Hapus", onClick = { onDeleteWallet(w) })
            }
          }

          Text("Pilih logo dompet:", color = tokens.textMuted, fontSize = 13.sp)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            walletLogos.forEach { logo ->
              val selected = selectedWalletIcon == logo
              Box(
                modifier = Modifier
                  .size(48.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(tokens.inputColor)
                  .then(
                    if (selected) Modifier.border(2.5.dp, tokens.accent, RoundedCornerShape(12.dp))
                    else Modifier
                  )
                  .clickable { selectedWalletIcon = logo },
                contentAlignment = Alignment.Center,
              ) {
                Text(logo, fontSize = 22.sp)
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            OutlinedTextField(
              value = newWalletName,
              onValueChange = { newWalletName = it },
              placeholder = { Text("Nama dompet baru") },
              singleLine = true,
              shape = RoundedCornerShape(12.dp),
              colors = fieldColors,
              modifier = Modifier
                .weight(1f)
                .testTag("input_wallet_name"),
            )
            DompetkuPrimaryButton(
              text = "Tambah",
              onClick = {
                if (newWalletName.isNotBlank()) {
                  onAddWallet(newWalletName, selectedWalletIcon)
                  newWalletName = ""
                }
              },
              modifier = Modifier.testTag("btn_add_wallet"),
            )
          }
        }
      }
    }

    // Data Export / Auto-Backup / Share Sheet / Restore / Reset
    item {
      val backupFmt = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("id", "ID")) }
      DompetkuCard(title = "Data & Cadangan") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "☁️ Cadangan otomatis",
                color = tokens.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
              )
              val lastText = if (state.prefs.lastAutoBackupAt > 0L) {
                "Terakhir: ${backupFmt.format(Date(state.prefs.lastAutoBackupAt))}"
              } else {
                "Tersimpan otomatis secara lokal & siap disinkronkan Android Auto Backup (Google Drive)."
              }
              Text(text = lastText, color = tokens.textMuted, fontSize = 12.sp)
            }
            Switch(
              checked = state.prefs.autoBackupEnabled,
              onCheckedChange = onToggleAutoBackup,
              colors = SwitchDefaults.colors(
                checkedThumbColor = tokens.onAccent,
                checkedTrackColor = tokens.accent,
              ),
              modifier = Modifier.testTag("switch_auto_backup"),
            )
          }

          DompetkuPrimaryButton(
            text = "📤 Bagikan Cadangan JSON (Drive / Share Sheet)",
            onClick = {
              scope.launch {
                val intent = onShareBackupIntent()
                if (intent != null) {
                  context.startActivity(intent)
                } else {
                  onShowToast("Gagal menyiapkan file cadangan")
                }
              }
            },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("btn_share_backup"),
          )

          if (state.hasAutoBackup) {
            DompetkuGhostButton(
              text = "Pulihkan dari cadangan otomatis terakhir",
              onClick = onRestoreAutoBackup,
              modifier = Modifier.fillMaxWidth(),
            )
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DompetkuGhostButton(
              text = "Unduh CSV",
              onClick = { csvExportLauncher.launch("dompetku.csv") },
              modifier = Modifier.weight(1f),
            )
            DompetkuGhostButton(
              text = "Cadangan JSON",
              onClick = { jsonBackupLauncher.launch("dompetku-cadangan.json") },
              modifier = Modifier.weight(1f),
            )
          }
          DompetkuGhostButton(
            text = "Pulihkan dari cadangan (JSON)",
            onClick = { jsonRestoreLauncher.launch(arrayOf("application/json", "*/*")) },
            modifier = Modifier.fillMaxWidth(),
          )
          DompetkuGhostButton(
            text = if (confirmReset) "Yakin? Tap sekali lagi" else "Reset semua transaksi",
            textColor = tokens.expenseColor,
            onClick = {
              if (!confirmReset) {
                confirmReset = true
              } else {
                confirmReset = false
                onResetAll(pinCurrent)
                pinCurrent = ""
              }
            },
            modifier = Modifier.fillMaxWidth(),
          )
          Text(
            text = "Transaksi yang direset masuk tempat sampah. Jika PIN aktif, isi kolom PIN saat ini.",
            color = tokens.textMuted,
            fontSize = 12.sp,
          )
        }
      }
    }

    // About, Tour Replay & Exit
    item {
      DompetkuCard {
        Text("Dompetku", color = tokens.textPrimary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Text("Dikembangkan oleh yusmanfz", color = tokens.textMuted, fontSize = 13.sp)
        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          DompetkuGhostButton(
            text = "🧭 Ulangi panduan",
            onClick = onReplayTour,
            modifier = Modifier
              .weight(1f)
              .testTag("btn_replay_tour"),
          )
          DompetkuGhostButton(
            text = "Keluar aplikasi",
            onClick = onExitApp,
            modifier = Modifier.weight(1f),
          )
        }
      }
    }
  }
}
