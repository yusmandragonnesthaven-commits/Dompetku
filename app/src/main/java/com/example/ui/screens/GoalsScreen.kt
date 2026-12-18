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
import com.example.data.model.GoalItem
import com.example.ui.components.DompetkuCard
import com.example.ui.components.DompetkuPrimaryButton
import com.example.ui.components.PrivacyAmountText
import com.example.ui.components.ProgressMeterBar
import com.example.ui.theme.LocalDompetkuTokens
import com.example.ui.viewmodel.DompetkuUiState
import com.example.util.Formatters
import kotlin.math.roundToInt

@Composable
fun GoalsScreen(
  state: DompetkuUiState,
  onAddGoal: (name: String, target: Double) -> Unit,
  onDepositGoal: (GoalItem, Double) -> Unit,
  onDeleteGoal: (GoalItem) -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalDompetkuTokens.current
  val hide = state.prefs.hideBalance

  var newGoalName by remember { mutableStateOf("") }
  var newGoalTarget by remember { mutableStateOf("") }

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
    if (state.goals.isEmpty()) {
      item {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "Belum ada target tabungan",
            color = if (tokens.isWin7Aero) Color.White else tokens.textMuted,
            fontSize = 14.sp,
          )
        }
      }
    } else {
      items(state.goals, key = { it.id }) { goal ->
        var depositText by remember(goal.id) { mutableStateOf("") }
        val pct = ((goal.saved / goal.target) * 100.0).coerceIn(0.0, 100.0)
        DompetkuCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "🎯 ${goal.name}",
              color = tokens.textPrimary,
              fontWeight = FontWeight.Bold,
              fontSize = 16.sp,
              modifier = Modifier.weight(1f),
            )
            Text(
              text = "hapus",
              color = tokens.textMuted,
              fontSize = 13.sp,
              modifier = Modifier
                .clickable { onDeleteGoal(goal) }
                .padding(8.dp),
            )
          }

          PrivacyAmountText(
            text = "${Formatters.formatRp(goal.saved)} dari ${Formatters.formatRp(goal.target)} (${pct.roundToInt()}%)",
            hideBalance = hide,
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.textMuted,
          )

          Spacer(modifier = Modifier.height(8.dp))
          ProgressMeterBar(progress = (pct / 100.0).toFloat(), fillColor = tokens.accent)
          Spacer(modifier = Modifier.height(10.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            OutlinedTextField(
              value = depositText,
              onValueChange = { depositText = it.filter { ch -> ch.isDigit() } },
              placeholder = { Text("Setor (Rp)") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              shape = RoundedCornerShape(14.dp),
              colors = fieldColors,
              modifier = Modifier.weight(1f),
            )
            DompetkuPrimaryButton(
              text = "Setor",
              onClick = {
                val amt = depositText.toDoubleOrNull() ?: 0.0
                if (amt > 0.0) {
                  onDepositGoal(goal, amt)
                  depositText = ""
                }
              },
            )
          }
        }
      }
    }

    item {
      DompetkuCard(title = "Target baru") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = newGoalName,
              onValueChange = { newGoalName = it },
              placeholder = { Text("Nama target") },
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
              colors = fieldColors,
              modifier = Modifier
                .weight(1.2f)
                .testTag("input_goal_name"),
            )
            OutlinedTextField(
              value = newGoalTarget,
              onValueChange = { newGoalTarget = it.filter { ch -> ch.isDigit() } },
              placeholder = { Text("Nominal") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              shape = RoundedCornerShape(14.dp),
              colors = fieldColors,
              modifier = Modifier
                .weight(1f)
                .testTag("input_goal_target"),
            )
          }
          DompetkuPrimaryButton(
            text = "Tambah target",
            onClick = {
              val t = newGoalTarget.toDoubleOrNull() ?: 0.0
              if (newGoalName.isNotBlank() && t > 0.0) {
                onAddGoal(newGoalName, t)
                newGoalName = ""
                newGoalTarget = ""
              }
            },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("btn_add_goal"),
          )
        }
      }
    }
  }
}
