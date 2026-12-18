package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.AppThemeId

@Immutable
data class DompetkuTokens(
  val themeId: AppThemeId,
  val isDark: Boolean,
  val isWin7Aero: Boolean,
  val isAurora: Boolean,
  val isClay: Boolean,
  val isIos: Boolean,
  val backgroundColor: Color,
  val backgroundBrush: Brush?,
  val cardColor: Color,
  val cardBorderColor: Color,
  val cardBorderWidth: Dp,
  val cardRadius: Dp,
  val sheetColor: Color,
  val inputColor: Color,
  val textPrimary: Color,
  val textMuted: Color,
  val accent: Color,
  val onAccent: Color,
  val incomeColor: Color,
  val expenseColor: Color,
  val warningColor: Color,
  val heroBrush: Brush?,
  val heroTextColor: Color,
  val incomeCardColor: Color?,
  val expenseCardColor: Color?,
  val headerTextColor: Color,
  val bottomBarColor: Color,
  val fabBrush: Brush,
  val fabBorderColor: Color,
  val clayHighlightColor: Color,
  val clayShadowColor: Color,
)

val LocalDompetkuTokens = staticCompositionLocalOf {
  buildDompetkuTokens(AppThemeId.PASTEL, isSystemDark = false, customAccentHex = "")
}

fun parseHexColorOrNull(hex: String): Color? {
  val clean = hex.trim().removePrefix("#")
  if (clean.length != 6 && clean.length != 8) return null
  return try {
    val parsed = clean.toLong(16)
    if (clean.length == 6) Color(0xFF000000L or parsed) else Color(parsed)
  } catch (_: Exception) {
    null
  }
}

fun buildDompetkuTokens(
  themeId: AppThemeId,
  isSystemDark: Boolean,
  customAccentHex: String,
): DompetkuTokens {
  val customAccent = parseHexColorOrNull(customAccentHex)

  val base = when (themeId) {
    AppThemeId.PASTEL -> DompetkuTokens(
      themeId = themeId,
      isDark = false,
      isWin7Aero = false,
      isAurora = false,
      isClay = false,
      isIos = false,
      backgroundColor = Color(0xFFE6E0FF),
      backgroundBrush = Brush.linearGradient(
        listOf(Color(0xFFE6E0FF), Color(0xFFF6E8FF), Color(0xFFE3F0FF))
      ),
      cardColor = Color(0xD6FFFFFF),
      cardBorderColor = Color(0xF5FFFFFF),
      cardBorderWidth = 1.dp,
      cardRadius = 24.dp,
      sheetColor = Color(0xFFF5F1FF),
      inputColor = Color(0x187C5CF0),
      textPrimary = Color(0xFF2A2350),
      textMuted = Color(0xFF7A73A3),
      accent = Color(0xFF7C5CF0),
      onAccent = Color.White,
      incomeColor = Color(0xFF1FA97A),
      expenseColor = Color(0xFFE5486F),
      warningColor = Color(0xFFFFB020),
      heroBrush = Brush.linearGradient(listOf(Color(0xFF9A76FF), Color(0xFF5B3FD1))),
      heroTextColor = Color.White,
      incomeCardColor = Color(0xFFDCF6EA),
      expenseCardColor = Color(0xFFFFE2EA),
      headerTextColor = Color(0xFF2A2350),
      bottomBarColor = Color(0xEBFFFFFF),
      fabBrush = Brush.linearGradient(listOf(Color(0xFFA283FF), Color(0xFF6A45E8))),
      fabBorderColor = Color.White,
      clayHighlightColor = Color.Transparent,
      clayShadowColor = Color.Transparent,
    )

    AppThemeId.IOS -> DompetkuTokens(
      themeId = themeId,
      isDark = false,
      isWin7Aero = false,
      isAurora = false,
      isClay = false,
      isIos = true,
      backgroundColor = Color(0xFFF2F2F7),
      backgroundBrush = null,
      cardColor = Color.White,
      cardBorderColor = Color(0x2E3C3C43),
      cardBorderWidth = 0.75.dp,
      cardRadius = 14.dp,
      sheetColor = Color(0xFFF2F2F7),
      inputColor = Color(0xFFE9E9EE),
      textPrimary = Color.Black,
      textMuted = Color(0xFF8A8A8E),
      accent = Color(0xFF007AFF),
      onAccent = Color.White,
      incomeColor = Color(0xFF34C759),
      expenseColor = Color(0xFFFF3B30),
      warningColor = Color(0xFFFF9500),
      heroBrush = null,
      heroTextColor = Color.Black,
      incomeCardColor = null,
      expenseCardColor = null,
      headerTextColor = Color.Black,
      bottomBarColor = Color(0xF2F9F9F9),
      fabBrush = Brush.linearGradient(listOf(Color(0xFF3395FF), Color(0xFF007AFF))),
      fabBorderColor = Color.White,
      clayHighlightColor = Color.Transparent,
      clayShadowColor = Color.Transparent,
    )

    AppThemeId.WIN7 -> DompetkuTokens(
      themeId = themeId,
      isDark = false,
      isWin7Aero = true,
      isAurora = false,
      isClay = false,
      isIos = false,
      backgroundColor = Color(0xFF1E5799),
      backgroundBrush = Brush.linearGradient(
        listOf(Color(0xFF1E5799), Color(0xFF3A8EE0), Color(0xFFA8D6F7))
      ),
      cardColor = Color(0xDFECF4FF),
      cardBorderColor = Color(0xFF5B7EA8),
      cardBorderWidth = 1.dp,
      cardRadius = 8.dp,
      sheetColor = Color(0xFFE9F1FB),
      inputColor = Color.White,
      textPrimary = Color(0xFF10243D),
      textMuted = Color(0xFF4A6283),
      accent = Color(0xFF2F7BD6),
      onAccent = Color.White,
      incomeColor = Color(0xFF1C8A3A),
      expenseColor = Color(0xFFC42B1C),
      warningColor = Color(0xFFD98200),
      heroBrush = null,
      heroTextColor = Color(0xFF10243D),
      incomeCardColor = null,
      expenseCardColor = null,
      headerTextColor = Color.White,
      bottomBarColor = Color(0xEA1E5096),
      fabBrush = Brush.radialGradient(
        listOf(Color(0xFFC9ECFF), Color(0xFF2F7BD6), Color(0xFF0B3D8A))
      ),
      fabBorderColor = Color(0xD9FFFFFF),
      clayHighlightColor = Color.Transparent,
      clayShadowColor = Color.Transparent,
    )

    AppThemeId.AUTO -> if (isSystemDark) {
      DompetkuTokens(
        themeId = themeId,
        isDark = true,
        isWin7Aero = false,
        isAurora = false,
        isClay = false,
        isIos = false,
        backgroundColor = Color(0xFF0F1220),
        backgroundBrush = null,
        cardColor = Color(0xFF1A1F33),
        cardBorderColor = Color(0xFF2A3150),
        cardBorderWidth = 1.dp,
        cardRadius = 20.dp,
        sheetColor = Color(0xFF1A1F33),
        inputColor = Color(0xFF242A44),
        textPrimary = Color(0xFFEEF0FA),
        textMuted = Color(0xFF8F97B8),
        accent = Color(0xFF4F6BFF),
        onAccent = Color.White,
        incomeColor = Color(0xFF4FE0A8),
        expenseColor = Color(0xFFFF7D9D),
        warningColor = Color(0xFFFFB020),
        heroBrush = null,
        heroTextColor = Color(0xFFEEF0FA),
        incomeCardColor = null,
        expenseCardColor = null,
        headerTextColor = Color(0xFFEEF0FA),
        bottomBarColor = Color(0xF01A1F33),
        fabBrush = Brush.linearGradient(listOf(Color(0xFF6B83FF), Color(0xFF4F6BFF))),
        fabBorderColor = Color(0xFF1A1F33),
        clayHighlightColor = Color.Transparent,
        clayShadowColor = Color.Transparent,
      )
    } else {
      DompetkuTokens(
        themeId = themeId,
        isDark = false,
        isWin7Aero = false,
        isAurora = false,
        isClay = false,
        isIos = false,
        backgroundColor = Color(0xFFF1F3F9),
        backgroundBrush = null,
        cardColor = Color.White,
        cardBorderColor = Color(0xFFE1E5EF),
        cardBorderWidth = 1.dp,
        cardRadius = 20.dp,
        sheetColor = Color.White,
        inputColor = Color(0xFFEEF1F8),
        textPrimary = Color(0xFF1D2236),
        textMuted = Color(0xFF6A7290),
        accent = Color(0xFF4F6BFF),
        onAccent = Color.White,
        incomeColor = Color(0xFF13986A),
        expenseColor = Color(0xFFD93F66),
        warningColor = Color(0xFFFFB020),
        heroBrush = null,
        heroTextColor = Color(0xFF1D2236),
        incomeCardColor = null,
        expenseCardColor = null,
        headerTextColor = Color(0xFF1D2236),
        bottomBarColor = Color(0xF5FFFFFF),
        fabBrush = Brush.linearGradient(listOf(Color(0xFF6B83FF), Color(0xFF4F6BFF))),
        fabBorderColor = Color.White,
        clayHighlightColor = Color.Transparent,
        clayShadowColor = Color.Transparent,
      )
    }

    AppThemeId.GLASS -> DompetkuTokens(
      themeId = themeId,
      isDark = true,
      isWin7Aero = false,
      isAurora = false,
      isClay = false,
      isIos = false,
      backgroundColor = Color(0xFF2843A6),
      backgroundBrush = Brush.linearGradient(
        listOf(Color(0xFF3B2A8C), Color(0xFF1F6FD1), Color(0xFF19B5A5))
      ),
      cardColor = Color(0x28FFFFFF),
      cardBorderColor = Color(0x47FFFFFF),
      cardBorderWidth = 1.dp,
      cardRadius = 22.dp,
      sheetColor = Color(0xF0283282),
      inputColor = Color(0x28FFFFFF),
      textPrimary = Color.White,
      textMuted = Color(0xB8FFFFFF),
      accent = Color(0xFFFFD86B),
      onAccent = Color(0xFF111111),
      incomeColor = Color(0xFF7DFFB3),
      expenseColor = Color(0xFFFF9BB0),
      warningColor = Color(0xFFFFD86B),
      heroBrush = null,
      heroTextColor = Color.White,
      incomeCardColor = null,
      expenseCardColor = null,
      headerTextColor = Color.White,
      bottomBarColor = Color(0xE0253A92),
      fabBrush = Brush.linearGradient(listOf(Color(0xFFFFE591), Color(0xFFFFC947))),
      fabBorderColor = Color(0x88FFFFFF),
      clayHighlightColor = Color.Transparent,
      clayShadowColor = Color.Transparent,
    )

    AppThemeId.CLAY -> DompetkuTokens(
      themeId = themeId,
      isDark = false,
      isWin7Aero = false,
      isAurora = false,
      isClay = true,
      isIos = false,
      backgroundColor = Color(0xFFE6EAF3),
      backgroundBrush = null,
      cardColor = Color(0xFFECEFF7),
      cardBorderColor = Color.White,
      cardBorderWidth = 1.5.dp,
      cardRadius = 28.dp,
      sheetColor = Color(0xFFECEFF7),
      inputColor = Color(0xFFDFE4F0),
      textPrimary = Color(0xFF2D3350),
      textMuted = Color(0xFF6C7392),
      accent = Color(0xFF6C5CE7),
      onAccent = Color.White,
      incomeColor = Color(0xFF1A9C6B),
      expenseColor = Color(0xFFD6456B),
      warningColor = Color(0xFFE69500),
      heroBrush = null,
      heroTextColor = Color(0xFF2D3350),
      incomeCardColor = null,
      expenseCardColor = null,
      headerTextColor = Color(0xFF2D3350),
      bottomBarColor = Color(0xFFECEFF7),
      fabBrush = Brush.linearGradient(listOf(Color(0xFF8375F2), Color(0xFF6C5CE7))),
      fabBorderColor = Color.White,
      clayHighlightColor = Color.White,
      clayShadowColor = Color(0xFFC4C9D8),
    )

    AppThemeId.BENTO -> DompetkuTokens(
      themeId = themeId,
      isDark = true,
      isWin7Aero = false,
      isAurora = false,
      isClay = false,
      isIos = false,
      backgroundColor = Color(0xFF0E0E11),
      backgroundBrush = null,
      cardColor = Color(0xFF1A1A1F),
      cardBorderColor = Color(0xFF2B2B33),
      cardBorderWidth = 1.dp,
      cardRadius = 18.dp,
      sheetColor = Color(0xFF1A1A1F),
      inputColor = Color(0xFF26262D),
      textPrimary = Color(0xFFF2F2F5),
      textMuted = Color(0xFF8D8D9A),
      accent = Color(0xFFC6FF4D),
      onAccent = Color(0xFF111111),
      incomeColor = Color(0xFFC6FF4D),
      expenseColor = Color(0xFFFF7A59),
      warningColor = Color(0xFFFFB020),
      heroBrush = null,
      heroTextColor = Color(0xFFF2F2F5),
      incomeCardColor = null,
      expenseCardColor = null,
      headerTextColor = Color(0xFFF2F2F5),
      bottomBarColor = Color(0xF51A1A1F),
      fabBrush = Brush.linearGradient(listOf(Color(0xFFD7FF7A), Color(0xFFC6FF4D))),
      fabBorderColor = Color(0xFF2B2B33),
      clayHighlightColor = Color.Transparent,
      clayShadowColor = Color.Transparent,
    )

    AppThemeId.AURORA -> DompetkuTokens(
      themeId = themeId,
      isDark = true,
      isWin7Aero = false,
      isAurora = true,
      isClay = false,
      isIos = false,
      backgroundColor = Color(0xFF060818),
      backgroundBrush = null,
      cardColor = Color(0x990A0E28),
      cardBorderColor = Color(0x388CFFE6),
      cardBorderWidth = 1.dp,
      cardRadius = 20.dp,
      sheetColor = Color(0xF2080C24),
      inputColor = Color(0x18FFFFFF),
      textPrimary = Color(0xFFEAFFFA),
      textMuted = Color(0xFF8FB9B3),
      accent = Color(0xFF5CFFD9),
      onAccent = Color(0xFF111111),
      incomeColor = Color(0xFF5CFFD9),
      expenseColor = Color(0xFFFF7AB6),
      warningColor = Color(0xFFFFD166),
      heroBrush = null,
      heroTextColor = Color(0xFFEAFFFA),
      incomeCardColor = null,
      expenseCardColor = null,
      headerTextColor = Color(0xFFEAFFFA),
      bottomBarColor = Color(0xE80A0E28),
      fabBrush = Brush.linearGradient(listOf(Color(0xFF5CFFD9), Color(0xFF12C2A0))),
      fabBorderColor = Color(0x668CFFE6),
      clayHighlightColor = Color.Transparent,
      clayShadowColor = Color.Transparent,
    )
  }

  return if (customAccent != null) {
    val onAcc = if (customAccent.luminance() > 0.55f) Color(0xFF111111) else Color.White
    base.copy(
      accent = customAccent,
      onAccent = onAcc,
      fabBrush = Brush.linearGradient(listOf(customAccent.copy(alpha = 0.85f), customAccent)),
    )
  } else base
}
