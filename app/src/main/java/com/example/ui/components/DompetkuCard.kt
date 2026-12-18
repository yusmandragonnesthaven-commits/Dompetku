package com.example.ui.components

import android.os.Build
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalDompetkuTokens

@Composable
fun DompetkuBackground(
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val tokens = LocalDompetkuTokens.current
  Box(
    modifier = modifier
      .fillMaxSize()
      .then(
        if (tokens.backgroundBrush != null) {
          Modifier.background(tokens.backgroundBrush)
        } else {
          Modifier.background(tokens.backgroundColor)
        }
      )
  ) {
    if (tokens.isAurora) {
      val transition = rememberInfiniteTransition(label = "aurora")
      val shift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
          animation = tween(durationMillis = 16000, easing = LinearEasing),
          repeatMode = RepeatMode.Reverse,
        ),
        label = "auroraShift",
      )
      Canvas(modifier = Modifier.fillMaxSize()) {
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(Color(0xAA12C2A0), Color.Transparent),
            center = Offset(size.width * (0.15f + shift * 0.15f), size.height * 0.12f),
            radius = size.width * 0.7f,
          ),
          center = Offset(size.width * (0.15f + shift * 0.15f), size.height * 0.12f),
          radius = size.width * 0.7f,
        )
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(Color(0xAAA24BFF), Color.Transparent),
            center = Offset(size.width * (0.88f - shift * 0.12f), size.height * 0.24f),
            radius = size.width * 0.65f,
          ),
          center = Offset(size.width * (0.88f - shift * 0.12f), size.height * 0.24f),
          radius = size.width * 0.65f,
        )
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(Color(0x88FF4F8B), Color.Transparent),
            center = Offset(size.width * 0.5f, size.height * (0.95f - shift * 0.1f)),
            radius = size.width * 0.75f,
          ),
          center = Offset(size.width * 0.5f, size.height * (0.95f - shift * 0.1f)),
          radius = size.width * 0.75f,
        )
      }
    }
    content()
  }
}

@Composable
fun DompetkuCard(
  modifier: Modifier = Modifier,
  title: String? = null,
  overrideBackgroundColor: Color? = null,
  overrideBrush: Brush? = null,
  borderOverride: Color? = null,
  onClick: (() -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  val tokens = LocalDompetkuTokens.current
  val shape = RoundedCornerShape(tokens.cardRadius)

  val shadowModifier = if (tokens.isClay) {
    Modifier.shadow(
      elevation = 10.dp,
      shape = shape,
      ambientColor = tokens.clayShadowColor,
      spotColor = tokens.clayShadowColor,
    )
  } else if (!tokens.isIos && tokens.themeId.key != "bento") {
    Modifier.shadow(
      elevation = 4.dp,
      shape = shape,
      ambientColor = Color.Black.copy(alpha = 0.08f),
      spotColor = Color.Black.copy(alpha = 0.12f),
    )
  } else {
    Modifier
  }

  val bgColor = overrideBackgroundColor ?: tokens.cardColor
  val borderColor = borderOverride ?: tokens.cardBorderColor

  Box(
    modifier = modifier
      .then(shadowModifier)
      .clip(shape)
      .then(
        if (overrideBrush != null) Modifier.background(overrideBrush)
        else Modifier.background(bgColor)
      )
      .then(
        if (tokens.cardBorderWidth > 0.dp && overrideBrush == null) {
          Modifier.border(BorderStroke(tokens.cardBorderWidth, borderColor), shape)
        } else Modifier
      )
      .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      if (title != null) {
        if (tokens.isWin7Aero) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .background(
                Brush.verticalGradient(listOf(Color(0xFFF7FBFF), Color(0xFFC9DDF2)))
              )
              .padding(horizontal = 14.dp, vertical = 8.dp)
          ) {
            Text(
              text = title,
              color = Color(0xFF1B2E47),
              fontSize = 13.sp,
              fontWeight = FontWeight.Medium,
            )
          }
          HorizontalDivider(color = Color(0xFF8AA6C9), thickness = 1.dp)
          Column(
            modifier = Modifier.padding(16.dp),
            content = content,
          )
        } else {
          Column(modifier = Modifier.padding(16.dp)) {
            Text(
              text = title,
              style = MaterialTheme.typography.titleMedium,
              color = tokens.textPrimary,
            )
            Spacer(modifier = Modifier.height(10.dp))
            content()
          }
        }
      } else {
        Column(
          modifier = Modifier.padding(16.dp),
          content = content,
        )
      }
    }
  }
}

@Composable
fun DompetkuPrimaryButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
) {
  val tokens = LocalDompetkuTokens.current
  val shape = RoundedCornerShape(if (tokens.isWin7Aero) 4.dp else if (tokens.isIos) 10.dp else 14.dp)
  Button(
    onClick = onClick,
    enabled = enabled,
    shape = shape,
    colors = ButtonDefaults.buttonColors(
      containerColor = tokens.accent,
      contentColor = tokens.onAccent,
    ),
    modifier = modifier.height(48.dp),
  ) {
    Text(text = text, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
  }
}

@Composable
fun DompetkuGhostButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  textColor: Color? = null,
) {
  val tokens = LocalDompetkuTokens.current
  val shape = RoundedCornerShape(if (tokens.isWin7Aero) 4.dp else if (tokens.isIos) 10.dp else 12.dp)
  Surface(
    onClick = onClick,
    shape = shape,
    color = tokens.inputColor,
    border = if (tokens.isWin7Aero) BorderStroke(1.dp, Color(0xFF707C8C)) else null,
    modifier = modifier.height(48.dp),
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier.padding(horizontal = 14.dp),
    ) {
      Text(
        text = text,
        color = textColor ?: tokens.textPrimary,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun PrivacyAmountText(
  text: String,
  hideBalance: Boolean,
  style: TextStyle = MaterialTheme.typography.titleMedium,
  color: Color = LocalDompetkuTokens.current.textPrimary,
  modifier: Modifier = Modifier,
) {
  val displayText = if (hideBalance && Build.VERSION.SDK_INT < Build.VERSION_CODES.S) "Rp••••••" else text
  Text(
    text = displayText,
    style = style,
    color = color,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis,
    modifier = modifier.then(
      if (hideBalance && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur(9.dp)
      } else Modifier
    ),
  )
}

@Composable
fun ProgressMeterBar(
  progress: Float,
  fillColor: Color,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalDompetkuTokens.current
  val clamped = progress.coerceIn(0f, 1f)
  val radius = if (tokens.isWin7Aero) 3.dp else 9.dp
  Box(
    modifier = modifier
      .fillMaxWidth()
      .height(10.dp)
      .clip(RoundedCornerShape(radius))
      .background(tokens.inputColor)
      .then(
        if (tokens.isWin7Aero) Modifier.border(1.dp, Color(0xFF8E9BB0), RoundedCornerShape(radius))
        else Modifier
      )
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth(clamped)
        .height(10.dp)
        .clip(RoundedCornerShape(radius))
        .background(fillColor)
    )
  }
}
