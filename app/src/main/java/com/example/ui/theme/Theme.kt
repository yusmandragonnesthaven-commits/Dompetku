package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import com.example.data.model.AppThemeId

@Composable
fun DompetkuTheme(
  themeId: AppThemeId = AppThemeId.PASTEL,
  customAccentHex: String = "",
  content: @Composable () -> Unit,
) {
  val systemDark = isSystemInDarkTheme()
  val tokens = remember(themeId, systemDark, customAccentHex) {
    buildDompetkuTokens(themeId, systemDark, customAccentHex)
  }

  val m3Scheme = if (tokens.isDark) {
    darkColorScheme(
      primary = tokens.accent,
      onPrimary = tokens.onAccent,
      secondary = tokens.incomeColor,
      tertiary = tokens.expenseColor,
      background = tokens.backgroundColor,
      surface = tokens.cardColor,
      onBackground = tokens.textPrimary,
      onSurface = tokens.textPrimary,
      onSurfaceVariant = tokens.textMuted,
      surfaceVariant = tokens.inputColor,
      error = tokens.expenseColor,
    )
  } else {
    lightColorScheme(
      primary = tokens.accent,
      onPrimary = tokens.onAccent,
      secondary = tokens.incomeColor,
      tertiary = tokens.expenseColor,
      background = tokens.backgroundColor,
      surface = tokens.cardColor,
      onBackground = tokens.textPrimary,
      onSurface = tokens.textPrimary,
      onSurfaceVariant = tokens.textMuted,
      surfaceVariant = tokens.inputColor,
      error = tokens.expenseColor,
    )
  }

  CompositionLocalProvider(LocalDompetkuTokens provides tokens) {
    MaterialTheme(
      colorScheme = m3Scheme,
      typography = DompetkuTypography,
      content = content,
    )
  }
}

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  DompetkuTheme(
    themeId = if (darkTheme) AppThemeId.AUTO else AppThemeId.PASTEL,
    content = content,
  )
}
