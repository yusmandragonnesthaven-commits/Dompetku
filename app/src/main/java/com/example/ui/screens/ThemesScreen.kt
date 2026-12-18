package com.example.ui.screens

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppThemeId
import com.example.ui.components.DompetkuCard
import com.example.ui.components.DompetkuGhostButton
import com.example.ui.theme.AccentPresetHexes
import com.example.ui.theme.LocalDompetkuTokens
import com.example.ui.theme.parseHexColorOrNull
import com.example.ui.viewmodel.DompetkuUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemesScreen(
  state: DompetkuUiState,
  onSelectTheme: (AppThemeId) -> Unit,
  onSetAccent: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalDompetkuTokens.current
  var hexInput by remember(state.prefs.accentHex) {
    mutableStateOf(state.prefs.accentHex)
  }

  val swatchBrushes: Map<AppThemeId, Brush> = remember {
    mapOf(
      AppThemeId.IOS to Brush.verticalGradient(listOf(Color(0xFFF2F2F7), Color(0xFF007AFF))),
      AppThemeId.WIN7 to Brush.linearGradient(listOf(Color(0xFF1E5799), Color(0xFFA8D6F7))),
      AppThemeId.PASTEL to Brush.linearGradient(listOf(Color(0xFFE6E0FF), Color(0xFF7C5CF0))),
      AppThemeId.AUTO to Brush.horizontalGradient(listOf(Color(0xFFF1F3F9), Color(0xFF0F1220))),
      AppThemeId.GLASS to Brush.linearGradient(listOf(Color(0xFF3B2A8C), Color(0xFF19B5A5))),
      AppThemeId.CLAY to Brush.linearGradient(listOf(Color(0xFFE6EAF3), Color(0xFFD0D6E6))),
      AppThemeId.BENTO to Brush.linearGradient(listOf(Color(0xFF1A1A1F), Color(0xFFC6FF4D))),
      AppThemeId.AURORA to Brush.radialGradient(listOf(Color(0xFF12C2A0), Color(0xFFA24BFF), Color(0xFF060818))),
    )
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 128.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    items(AppThemeId.entries, key = { it.key }) { theme ->
      val active = state.themeId == theme
      DompetkuCard(
        onClick = { onSelectTheme(theme) },
        borderOverride = if (active) tokens.accent else null,
        modifier = Modifier.testTag("theme_card_${theme.key}"),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier = Modifier
              .size(54.dp)
              .clip(RoundedCornerShape(16.dp))
              .background(swatchBrushes[theme] ?: Brush.linearGradient(listOf(Color.Gray, Color.DarkGray)))
              .border(1.dp, Color(0x44888888), RoundedCornerShape(16.dp))
          )
          Spacer(modifier = Modifier.width(14.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = theme.title,
              color = tokens.textPrimary,
              fontWeight = FontWeight.Bold,
              fontSize = 16.sp,
            )
            Text(
              text = theme.subtitle,
              color = tokens.textMuted,
              fontSize = 13.sp,
            )
          }
          if (active) {
            Text("✓", color = tokens.accent, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
          }
        }
      }
    }

    item {
      DompetkuCard(title = "Warna aksen") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            AccentPresetHexes.forEach { hex ->
              val c = parseHexColorOrNull(hex) ?: tokens.accent
              val selected = state.prefs.accentHex.equals(hex, ignoreCase = true)
              Box(
                modifier = Modifier
                  .size(48.dp)
                  .clip(CircleShape)
                  .background(c)
                  .border(
                    width = if (selected) 3.dp else 1.dp,
                    color = if (selected) tokens.textPrimary else Color.White.copy(alpha = 0.6f),
                    shape = CircleShape,
                  )
                  .clickable {
                    hexInput = hex
                    onSetAccent(hex)
                  }
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            OutlinedTextField(
              value = hexInput,
              onValueChange = {
                hexInput = it
                if (parseHexColorOrNull(it) != null) onSetAccent(it)
              },
              placeholder = { Text("#6C5CE7") },
              singleLine = true,
              shape = RoundedCornerShape(12.dp),
              colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = tokens.textPrimary,
                unfocusedTextColor = tokens.textPrimary,
                focusedContainerColor = tokens.inputColor,
                unfocusedContainerColor = tokens.inputColor,
              ),
              modifier = Modifier.weight(1f),
            )
            DompetkuGhostButton(
              text = "Reset",
              onClick = {
                hexInput = ""
                onSetAccent("")
              },
            )
          }
        }
      }
    }
  }
}
