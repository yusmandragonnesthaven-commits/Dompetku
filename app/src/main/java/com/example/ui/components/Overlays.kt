package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.theme.LocalDompetkuTokens
import com.example.ui.viewmodel.ToastBannerState
import java.io.File

@Composable
fun PinLockOverlay(
  errorText: String,
  lockRemainingSeconds: Int,
  biometricAvailable: Boolean,
  onBiometricRequest: () -> Unit,
  onUnlockAttempt: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalDompetkuTokens.current
  var pinInput by remember { mutableStateOf("") }
  val isCoolingDown = lockRemainingSeconds > 0

  androidx.compose.runtime.LaunchedEffect(biometricAvailable) {
    if (biometricAvailable && !isCoolingDown) {
      onBiometricRequest()
    }
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(Color(0xFF0B0B12))
      .padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(14.dp),
      modifier = Modifier.width(260.dp),
    ) {
      Text(text = "🔒", fontSize = 48.sp)
      Text(
        text = "Masukkan PIN",
        color = Color.White,
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
      )
      OutlinedTextField(
        value = pinInput,
        onValueChange = { raw ->
          val digits = raw.filter { it.isDigit() }.take(6)
          pinInput = digits
        },
        visualTransformation = PasswordVisualTransformation(),
        singleLine = true,
        textStyle = TextStyle(
          color = Color.White,
          fontSize = 22.sp,
          textAlign = TextAlign.Center,
        ),
        keyboardOptions = KeyboardOptions(
          keyboardType = KeyboardType.NumberPassword,
          imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(
          onDone = {
            if (!isCoolingDown) {
              onUnlockAttempt(pinInput)
              pinInput = ""
            }
          }
        ),
        colors = OutlinedTextFieldDefaults.colors(
          focusedTextColor = Color.White,
          unfocusedTextColor = Color.White,
          focusedBorderColor = tokens.accent,
          unfocusedBorderColor = Color(0x44FFFFFF),
          focusedContainerColor = Color(0x22FFFFFF),
          unfocusedContainerColor = Color(0x22FFFFFF),
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("lock_pin_input"),
      )

      val msg = if (isCoolingDown) {
        "Terlalu banyak percobaan. Coba lagi dalam $lockRemainingSeconds detik"
      } else errorText

      Text(
        text = msg,
        color = Color(0xFFFF9BB0),
        fontSize = 13.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier.height(36.dp),
      )

      DompetkuPrimaryButton(
        text = "Buka",
        enabled = !isCoolingDown,
        onClick = {
          onUnlockAttempt(pinInput)
          pinInput = ""
        },
        modifier = Modifier
          .fillMaxWidth()
          .testTag("lock_unlock_btn"),
      )

      if (biometricAvailable && !isCoolingDown) {
        DompetkuGhostButton(
          text = "👆 Buka dengan Sidik Jari",
          onClick = onBiometricRequest,
          textColor = Color.White,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("lock_biometric_btn"),
        )
      }
    }
  }
}

@Composable
fun GoodbyeOverlay(
  onReopen: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .fillMaxSize()
      .background(Color(0xFF0B0B12))
      .padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(text = "👋", fontSize = 54.sp)
      Text(
        text = "Sampai jumpa!",
        color = Color.White,
        fontSize = 24.sp,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = "Data kamu tersimpan di perangkat ini.",
        color = Color.White.copy(alpha = 0.72f),
        fontSize = 15.sp,
      )
      Text(
        text = "Dompetku oleh yusmanfz",
        color = Color.White.copy(alpha = 0.5f),
        fontSize = 13.sp,
      )
      Spacer(modifier = Modifier.height(8.dp))
      DompetkuPrimaryButton(
        text = "Buka lagi",
        onClick = onReopen,
        modifier = Modifier.testTag("btn_reopen"),
      )
    }
  }
}

@Composable
fun ReceiptPreviewOverlay(
  path: String?,
  onDismiss: () -> Unit,
) {
  if (path == null) return
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color.Black.copy(alpha = 0.88f))
      .clickable(onClick = onDismiss)
      .padding(20.dp),
    contentAlignment = Alignment.Center,
  ) {
    AsyncImage(
      model = File(path),
      contentDescription = "Foto struk",
      contentScale = ContentScale.Fit,
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(16.dp)),
    )
  }
}

@Composable
fun TopToastBanner(
  toast: ToastBannerState?,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalDompetkuTokens.current
  AnimatedVisibility(
    visible = toast != null,
    enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
    exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
    modifier = modifier
      .fillMaxWidth()
      .statusBarsPadding()
      .padding(horizontal = 12.dp, vertical = 10.dp),
  ) {
    if (toast != null) {
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = tokens.sheetColor,
        shadowElevation = 8.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, tokens.cardBorderColor),
        modifier = Modifier
          .fillMaxWidth()
          .clickable(onClick = onDismiss),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = toast.message,
            color = tokens.textPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f),
          )
          if (toast.undoLabel != null && toast.onUndo != null) {
            Surface(
              onClick = {
                toast.onUndo.invoke()
                onDismiss()
              },
              shape = RoundedCornerShape(12.dp),
              color = tokens.accent,
              modifier = Modifier.height(38.dp),
            ) {
              Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 12.dp),
              ) {
                Text(
                  text = toast.undoLabel,
                  color = tokens.onAccent,
                  fontWeight = FontWeight.Bold,
                  fontSize = 13.sp,
                )
              }
            }
          }
        }
      }
    }
  }
}
