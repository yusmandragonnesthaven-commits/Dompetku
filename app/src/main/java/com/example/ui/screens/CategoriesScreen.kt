package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CategoryItem
import com.example.ui.components.DompetkuCard
import com.example.ui.components.DompetkuGhostButton
import com.example.ui.components.DompetkuPrimaryButton
import com.example.ui.theme.LocalDompetkuTokens
import com.example.ui.viewmodel.DompetkuUiState

@Composable
fun CategoriesScreen(
  state: DompetkuUiState,
  onAddCategory: (name: String, icon: String) -> Unit,
  onUpdateCategory: (CategoryItem) -> Unit,
  onDeleteCategory: (CategoryItem) -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalDompetkuTokens.current
  var newIcon by remember { mutableStateOf("") }
  var newName by remember { mutableStateOf("") }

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
      DompetkuCard(title = "Kategori pemasukan") {
        Text(
          text = "Gaji Bulanan 💼 dan Sampingan 🛠️ (tetap)",
          color = tokens.textMuted,
          fontSize = 14.sp,
        )
      }
    }

    item {
      DompetkuCard(title = "Kategori pengeluaran") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          if (state.categories.isEmpty()) {
            Text(
              text = "Belum ada kategori",
              color = tokens.textMuted,
              fontSize = 14.sp,
            )
          } else {
            state.categories.forEach { cat ->
              var iconVal by remember(cat.id, cat.icon) { mutableStateOf(cat.icon) }
              var nameVal by remember(cat.id, cat.name) { mutableStateOf(cat.name) }
              var budgetVal by remember(cat.id, cat.budget) {
                mutableStateOf(if (cat.budget > 0.0) cat.budget.toLong().toString() else "")
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                OutlinedTextField(
                  value = iconVal,
                  onValueChange = {
                    iconVal = it
                    onUpdateCategory(cat.copy(icon = it.ifBlank { cat.icon }))
                  },
                  singleLine = true,
                  textStyle = androidx.compose.ui.text.TextStyle(textAlign = TextAlign.Center, fontSize = 16.sp),
                  shape = RoundedCornerShape(12.dp),
                  colors = fieldColors,
                  modifier = Modifier.width(60.dp),
                )
                OutlinedTextField(
                  value = nameVal,
                  onValueChange = {
                    nameVal = it
                    if (it.isNotBlank()) onUpdateCategory(cat.copy(name = it.trim()))
                  },
                  singleLine = true,
                  shape = RoundedCornerShape(12.dp),
                  colors = fieldColors,
                  modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                  value = budgetVal,
                  onValueChange = { raw ->
                    val digits = raw.filter { it.isDigit() }
                    budgetVal = digits
                    onUpdateCategory(cat.copy(budget = digits.toDoubleOrNull() ?: 0.0))
                  },
                  placeholder = { Text("Anggaran", fontSize = 12.sp) },
                  singleLine = true,
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                  shape = RoundedCornerShape(12.dp),
                  colors = fieldColors,
                  modifier = Modifier.width(104.dp),
                )
                DompetkuGhostButton(
                  text = "Hapus",
                  onClick = { onDeleteCategory(cat) },
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(6.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            OutlinedTextField(
              value = newIcon,
              onValueChange = { newIcon = it },
              placeholder = { Text("🙂") },
              singleLine = true,
              textStyle = androidx.compose.ui.text.TextStyle(textAlign = TextAlign.Center, fontSize = 16.sp),
              shape = RoundedCornerShape(12.dp),
              colors = fieldColors,
              modifier = Modifier.width(60.dp),
            )
            OutlinedTextField(
              value = newName,
              onValueChange = { newName = it },
              placeholder = { Text("Nama kategori baru") },
              singleLine = true,
              shape = RoundedCornerShape(12.dp),
              colors = fieldColors,
              modifier = Modifier
                .weight(1f)
                .testTag("input_new_cat"),
            )
            DompetkuPrimaryButton(
              text = "Tambah",
              onClick = {
                if (newName.isNotBlank()) {
                  onAddCategory(newName, newIcon)
                  newName = ""
                  newIcon = ""
                }
              },
              modifier = Modifier.testTag("btn_add_cat"),
            )
          }
        }
      }
    }
  }
}
