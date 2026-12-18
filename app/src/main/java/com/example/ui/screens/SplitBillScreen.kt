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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import com.example.data.model.SplitBillItem
import com.example.data.model.SplitMode
import com.example.data.model.SplitParticipant
import com.example.ui.components.DompetkuCard
import com.example.ui.components.DompetkuGhostButton
import com.example.ui.components.DompetkuPrimaryButton
import com.example.ui.components.PrivacyAmountText
import com.example.ui.components.tourTarget
import com.example.ui.theme.LocalDompetkuTokens
import com.example.ui.viewmodel.DompetkuUiState
import com.example.util.Formatters

private data class DraftParticipant(
  val name: String,
  val itemAmountText: String,
  val isMe: Boolean,
)

@Composable
fun SplitBillScreen(
  state: DompetkuUiState,
  onSaveSplitBill: (
    title: String,
    mode: SplitMode,
    participants: List<SplitParticipant>,
    createPiutangForFriends: Boolean,
  ) -> Unit,
  onDeleteSplitBill: (SplitBillItem) -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalDompetkuTokens.current
  val hide = state.prefs.hideBalance

  var title by remember { mutableStateOf("") }
  var mode by remember { mutableStateOf(SplitMode.EQUAL) }
  var totalText by remember { mutableStateOf("") }
  var createPiutang by remember { mutableStateOf(true) }

  val draftList = remember {
    mutableStateListOf(
      DraftParticipant(name = "Saya", itemAmountText = "", isMe = true),
      DraftParticipant(name = "Teman 1", itemAmountText = "", isMe = false),
    )
  }

  val equalTotal = totalText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
  val activeCount = draftList.count { it.name.isNotBlank() }.coerceAtLeast(1)
  val equalShare = equalTotal / activeCount
  val byItemTotal = draftList.sumOf { it.itemAmountText.toDoubleOrNull() ?: 0.0 }
  val effectiveTotal = if (mode == SplitMode.EQUAL) equalTotal else byItemTotal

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
    item {
      DompetkuCard(
        title = "🤝 Hitung Patungan",
        modifier = Modifier.tourTarget("split_form"),
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            placeholder = { Text("Nama acara / patungan (mis. Makan Malam)") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = fieldColors,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("input_split_title"),
          )

          // Mode switch: Bagi Rata vs Per Item
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(tokens.inputColor)
              .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            SplitMode.entries.forEach { m ->
              val active = mode == m
              Surface(
                onClick = { mode = m },
                shape = RoundedCornerShape(10.dp),
                color = if (active) tokens.accent else Color.Transparent,
                modifier = Modifier
                  .weight(1f)
                  .height(44.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Text(
                    text = m.label,
                    color = if (active) tokens.onAccent else tokens.textPrimary,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 13.sp,
                  )
                }
              }
            }
          }

          if (mode == SplitMode.EQUAL) {
            OutlinedTextField(
              value = totalText,
              onValueChange = { totalText = it.filter { ch -> ch.isDigit() } },
              label = { Text("Total Tagihan (Rp)") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              shape = RoundedCornerShape(12.dp),
              colors = fieldColors,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("input_split_total"),
            )
          }

          Text("Peserta (${draftList.size}):", color = tokens.textMuted, fontSize = 13.sp)

          draftList.forEachIndexed { idx, p ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              OutlinedTextField(
                value = p.name,
                onValueChange = { draftList[idx] = p.copy(name = it) },
                placeholder = { Text("Nama") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                modifier = Modifier.weight(1f),
              )

              if (mode == SplitMode.BY_ITEM) {
                OutlinedTextField(
                  value = p.itemAmountText,
                  onValueChange = { raw ->
                    draftList[idx] = p.copy(itemAmountText = raw.filter { ch -> ch.isDigit() })
                  },
                  placeholder = { Text("Rp") },
                  singleLine = true,
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                  shape = RoundedCornerShape(12.dp),
                  colors = fieldColors,
                  modifier = Modifier.width(110.dp),
                )
              } else {
                Text(
                  text = Formatters.formatRp(equalShare),
                  color = tokens.accent,
                  fontWeight = FontWeight.Bold,
                  fontSize = 13.sp,
                )
              }

              Surface(
                onClick = { draftList[idx] = p.copy(isMe = !p.isMe) },
                shape = RoundedCornerShape(10.dp),
                color = if (p.isMe) tokens.accent.copy(alpha = 0.2f) else tokens.inputColor,
                modifier = Modifier.height(44.dp),
              ) {
                Box(
                  contentAlignment = Alignment.Center,
                  modifier = Modifier.padding(horizontal = 8.dp),
                ) {
                  Text(
                    text = if (p.isMe) "Saya" else "Teman",
                    color = if (p.isMe) tokens.accent else tokens.textMuted,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                  )
                }
              }

              if (draftList.size > 2) {
                Text(
                  text = "✕",
                  color = tokens.expenseColor,
                  fontSize = 16.sp,
                  modifier = Modifier
                    .clickable { draftList.removeAt(idx) }
                    .padding(6.dp),
                )
              }
            }
          }

          DompetkuGhostButton(
            text = "+ Tambah peserta",
            onClick = {
              draftList.add(
                DraftParticipant(
                  name = "Teman ${draftList.size}",
                  itemAmountText = "",
                  isMe = false,
                )
              )
            },
            modifier = Modifier.fillMaxWidth(),
          )

          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
              .fillMaxWidth()
              .clickable { createPiutang = !createPiutang },
          ) {
            Checkbox(checked = createPiutang, onCheckedChange = { createPiutang = it })
            Text(
              text = "Bagian teman otomatis menjadi Piutang",
              color = tokens.textPrimary,
              fontSize = 13.sp,
            )
          }

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(tokens.inputColor)
              .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Total Patungan", color = tokens.textMuted, fontSize = 14.sp, modifier = Modifier.weight(1f))
            Text(
              text = Formatters.formatRp(effectiveTotal),
              color = tokens.accent,
              fontWeight = FontWeight.ExtraBold,
              fontSize = 18.sp,
            )
          }

          DompetkuPrimaryButton(
            text = "Simpan Patungan",
            enabled = effectiveTotal > 0.0,
            onClick = {
              val built = draftList.mapNotNull { d ->
                if (d.name.isBlank()) return@mapNotNull null
                val amt = if (mode == SplitMode.EQUAL) equalShare else (d.itemAmountText.toDoubleOrNull() ?: 0.0)
                if (amt <= 0.0) return@mapNotNull null
                SplitParticipant(name = d.name.trim(), amount = amt, isMe = d.isMe)
              }
              if (built.isNotEmpty()) {
                onSaveSplitBill(title, mode, built, createPiutang)
                title = ""
                totalText = ""
                draftList.clear()
                draftList.add(DraftParticipant("Saya", "", true))
                draftList.add(DraftParticipant("Teman 1", "", false))
              }
            },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("btn_save_split"),
          )
        }
      }
    }

    if (state.splitBills.isEmpty()) {
      item {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "Belum ada riwayat patungan",
            color = if (tokens.isWin7Aero) Color.White else tokens.textMuted,
            fontSize = 14.sp,
          )
        }
      }
    } else {
      items(state.splitBills, key = { it.id }) { split ->
        DompetkuCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "🧾 ${split.title}",
                color = tokens.textPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
              )
              Text(
                text = "${split.mode.label} · ${Formatters.formatShortDate(split.date)}",
                color = tokens.textMuted,
                fontSize = 12.sp,
              )
            }
            PrivacyAmountText(
              text = Formatters.formatRp(split.totalAmount),
              hideBalance = hide,
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = tokens.accent,
            )
          }

          Spacer(modifier = Modifier.height(8.dp))

          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            split.participants.forEach { p ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = if (p.isMe) "👤 ${p.name} (Saya)" else "👥 ${p.name}",
                  color = tokens.textPrimary,
                  fontSize = 13.sp,
                  modifier = Modifier.weight(1f),
                )
                if (!p.isMe && p.linkedDebtId != null) {
                  Text(
                    text = "Piutang · ",
                    color = tokens.incomeColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
                PrivacyAmountText(
                  text = Formatters.formatRp(p.amount),
                  hideBalance = hide,
                  style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                )
              }
            }
          }

          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Text(
              text = "hapus",
              color = tokens.textMuted,
              fontSize = 12.sp,
              modifier = Modifier
                .clickable { onDeleteSplitBill(split) }
                .padding(8.dp),
            )
          }
        }
      }
    }
  }
}
