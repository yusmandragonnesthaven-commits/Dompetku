package com.example.ui.components

import android.animation.ValueAnimator
import androidx.compose.animation.core.animateRectAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DompetkuRoute
import com.example.ui.theme.LocalDompetkuTokens

class TourCoordinator {
  val targets = mutableStateMapOf<String, Rect>()

  fun register(key: String, rect: Rect) {
    if (rect.width > 0f && rect.height > 0f) {
      targets[key] = rect
    }
  }
}

val LocalTourCoordinator = staticCompositionLocalOf<TourCoordinator?> { null }

@Composable
fun ProvideTourCoordinator(
  coordinator: TourCoordinator = remember { TourCoordinator() },
  content: @Composable () -> Unit,
) {
  CompositionLocalProvider(LocalTourCoordinator provides coordinator, content = content)
}

fun Modifier.tourTarget(key: String): Modifier = composed {
  val coordinator = LocalTourCoordinator.current
  if (coordinator == null) this
  else this.onGloballyPositioned { coords ->
    coordinator.register(key, coords.boundsInRoot())
  }
}

private data class TourStepSpec(
  val targetKey: String,
  val title: String,
  val description: String,
)

private val TOUR_STEPS = listOf(
  TourStepSpec(
    targetKey = "fab_add",
    title = "Catat Cepat dengan Tombol +",
    description = "Ketuk tombol tambah ini kapan saja untuk mencatat pemasukan, pengeluaran, atau transfer antar dompet.",
  ),
  TourStepSpec(
    targetKey = "hero_balance",
    title = "Saldo Bulan Ini",
    description = "Pantau sisa saldo bulanan beserta persentase pemakaian dan perbandingan dari bulan lalu di sini.",
  ),
  TourStepSpec(
    targetKey = "wallet_section",
    title = "Multi Dompet",
    description = "Kelola uang tunai, rekening bank, atau e-wallet secara terpisah dengan saldo otomatis.",
  ),
  TourStepSpec(
    targetKey = "budget_target",
    title = "Anggaran & Target Tabungan",
    description = "Tetapkan batas belanja tiap kategori dan pantau progres tabungan impianmu di kartu Anggaran & Target.",
  ),
  TourStepSpec(
    targetKey = "debt_summary",
    title = "Utang & Piutang",
    description = "Catat utang atau piutang lengkap dengan cicilan, status lunas, dan pengingat jatuh tempo.",
  ),
  TourStepSpec(
    targetKey = "split_form",
    title = "Patungan Bersama Teman",
    description = "Hitung patungan bagi rata atau per item—bagian teman otomatis masuk ke daftar Piutang.",
  ),
  TourStepSpec(
    targetKey = "bills_summary",
    title = "Tagihan Rutin Bulanan",
    description = "Dapatkan pengingat H-3 & H-1 sebelum jatuh tempo; tandai lunas untuk langsung mencatat pengeluaran.",
  ),
  TourStepSpec(
    targetKey = "btn_refresh_kurs",
    title = "Kurs Valas & Harga Emas",
    description = "Pantau harga emas 24K/22K/18K dan kurs mata uang asing ke Rupiah secara langsung.",
  ),
  TourStepSpec(
    targetKey = "security_pin_card",
    title = "Keamanan & Cadangan",
    description = "Amankan Dompetku dengan PIN terenkripsi, login sidik jari, serta cadangan otomatis dan Share Sheet.",
  ),
)

@Composable
fun OnboardingTourOverlay(
  tourStep: Int,
  coordinator: TourCoordinator,
  hasWallet: Boolean,
  hasPin: Boolean,
  onStartTour: () -> Unit,
  onNext: () -> Unit,
  onPrev: () -> Unit,
  onSkip: () -> Unit,
  onCreateFirstWallet: (name: String, icon: String) -> Unit,
  onSetupPin: (pin: String, confirm: String) -> Boolean,
  onFinishTo: (DompetkuRoute) -> Unit,
) {
  if (tourStep < 0) return
  val tokens = LocalDompetkuTokens.current
  val reduceMotion = remember { !ValueAnimator.areAnimatorsEnabled() }

  when (tourStep) {
    // Step 0: Welcome Screen
    0 -> {
      Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
      ) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
              onClick = {},
            )
        )
        DompetkuCard(
          modifier = Modifier
            .padding(24.dp)
            .widthIn(max = 420.dp)
            .testTag("tour_welcome_card"),
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text("👛", fontSize = 52.sp)
            Text(
              text = "Selamat datang di Dompetku!",
              color = tokens.textPrimary,
              fontWeight = FontWeight.ExtraBold,
              fontSize = 21.sp,
              textAlign = TextAlign.Center,
            )
            Text(
              text = "Yuk kenalan sebentar dengan fitur-fitur utama agar pencatatan keuanganmu makin rapi dan aman.",
              color = tokens.textMuted,
              fontSize = 14.sp,
              textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              DompetkuGhostButton(
                text = "Lewati",
                onClick = onSkip,
                modifier = Modifier
                  .weight(1f)
                  .testTag("btn_tour_skip_welcome"),
              )
              DompetkuPrimaryButton(
                text = "Mulai Tur",
                onClick = onStartTour,
                modifier = Modifier
                  .weight(1.5f)
                  .testTag("btn_tour_start"),
              )
            }
          }
        }
      }
    }

    // Steps 1..9: Spotlight Tour
    in 1..TOUR_STEPS.size -> {
      val spec = TOUR_STEPS[tourStep - 1]
      val density = LocalDensity.current
      val padPx = with(density) { 8.dp.toPx() }
      val rawRect = coordinator.targets[spec.targetKey]

      BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val screenW = with(density) { maxWidth.toPx() }
        val screenH = with(density) { maxHeight.toPx() }

        val targetRect = rawRect?.let {
          Rect(
            left = (it.left - padPx).coerceAtLeast(0f),
            top = (it.top - padPx).coerceAtLeast(0f),
            right = (it.right + padPx).coerceAtMost(screenW),
            bottom = (it.bottom + padPx).coerceAtMost(screenH),
          )
        } ?: Rect(screenW * 0.25f, screenH * 0.35f, screenW * 0.75f, screenH * 0.45f)

        val animatedRect by animateRectAsState(
          targetValue = targetRect,
          animationSpec = tween(durationMillis = if (reduceMotion) 0 else 280),
          label = "spotlightRect",
        )
        val drawRect = if (reduceMotion) targetRect else animatedRect

        Canvas(
          modifier = Modifier
            .fillMaxSize()
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
              onClick = {},
            )
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        ) {
          drawRect(color = Color.Black.copy(alpha = 0.74f))
          drawRoundRect(
            color = Color.Transparent,
            topLeft = Offset(drawRect.left, drawRect.top),
            size = Size(drawRect.width, drawRect.height),
            cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
            blendMode = BlendMode.Clear,
          )
          drawRoundRect(
            color = tokens.accent,
            topLeft = Offset(drawRect.left, drawRect.top),
            size = Size(drawRect.width, drawRect.height),
            cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
            style = Stroke(width = 3.dp.toPx()),
          )
        }

        val placeAtBottom = drawRect.center.y < screenH * 0.52f
        Box(
          modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 20.dp),
          contentAlignment = if (placeAtBottom) Alignment.BottomCenter else Alignment.TopCenter,
        ) {
          DompetkuCard(
            modifier = Modifier
              .widthIn(max = 460.dp)
              .testTag("tour_step_card"),
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "Langkah $tourStep dari ${TOUR_STEPS.size}",
                  color = tokens.accent,
                  fontWeight = FontWeight.Bold,
                  fontSize = 12.sp,
                  modifier = Modifier.weight(1f),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                  repeat(TOUR_STEPS.size) { idx ->
                    Box(
                      modifier = Modifier
                        .size(if (idx == tourStep - 1) 9.dp else 6.dp)
                        .clip(CircleShape)
                        .background(if (idx == tourStep - 1) tokens.accent else tokens.inputColor)
                    )
                  }
                }
              }

              Text(
                text = spec.title,
                color = tokens.textPrimary,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 17.sp,
              )
              Text(
                text = spec.description,
                color = tokens.textMuted,
                fontSize = 14.sp,
              )

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                DompetkuGhostButton(
                  text = "Lewati",
                  onClick = onSkip,
                  modifier = Modifier.testTag("btn_tour_skip"),
                )
                if (tourStep > 1) {
                  DompetkuGhostButton(
                    text = "Kembali",
                    onClick = onPrev,
                    modifier = Modifier.testTag("btn_tour_prev"),
                  )
                }
                DompetkuPrimaryButton(
                  text = if (tourStep == TOUR_STEPS.size) "Selesai" else "Lanjut",
                  onClick = onNext,
                  modifier = Modifier
                    .weight(1f)
                    .testTag("btn_tour_next"),
                )
              }
            }
          }
        }
      }
    }

    // Step 10: End of Tour (offer First Wallet & PIN setup)
    else -> {
      var showWalletBox by remember { mutableStateOf(false) }
      var showPinBox by remember { mutableStateOf(false) }
      var wName by remember { mutableStateOf("Dompet Utama") }
      var pin1 by remember { mutableStateOf("") }
      var pin2 by remember { mutableStateOf("") }

      val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = tokens.textPrimary,
        unfocusedTextColor = tokens.textPrimary,
        focusedContainerColor = tokens.inputColor,
        unfocusedContainerColor = tokens.inputColor,
        focusedBorderColor = tokens.accent,
        unfocusedBorderColor = tokens.cardBorderColor,
      )

      Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
      ) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
              onClick = {},
            )
        )
        DompetkuCard(
          modifier = Modifier
            .padding(20.dp)
            .widthIn(max = 440.dp)
            .testTag("tour_finish_card"),
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              text = "Siap mulai mencatat! 🎉",
              color = tokens.textPrimary,
              fontWeight = FontWeight.ExtraBold,
              fontSize = 20.sp,
            )
            Text(
              text = "Sebelum mulai, kamu bisa langsung buat dompet pertama dan atur PIN keamanan.",
              color = tokens.textMuted,
              fontSize = 14.sp,
            )

            if (!hasWallet) {
              if (!showWalletBox) {
                DompetkuGhostButton(
                  text = "👛 Buat Dompet Pertama",
                  onClick = { showWalletBox = true },
                  modifier = Modifier.fillMaxWidth(),
                )
              } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  OutlinedTextField(
                    value = wName,
                    onValueChange = { wName = it },
                    placeholder = { Text("Nama dompet") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier.weight(1f),
                  )
                  DompetkuPrimaryButton(
                    text = "Buat",
                    onClick = {
                      if (wName.isNotBlank()) {
                        onCreateFirstWallet(wName, "👛")
                        showWalletBox = false
                      }
                    },
                  )
                }
              }
            } else {
              Text("✅ Dompet sudah tersedia", color = tokens.incomeColor, fontSize = 13.sp)
            }

            if (!hasPin) {
              if (!showPinBox) {
                DompetkuGhostButton(
                  text = "🔒 Atur PIN Keamanan",
                  onClick = { showPinBox = true },
                  modifier = Modifier.fillMaxWidth(),
                )
              } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  OutlinedTextField(
                    value = pin1,
                    onValueChange = { pin1 = it.filter { c -> c.isDigit() }.take(6) },
                    placeholder = { Text("PIN (4-6)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier.weight(1f),
                  )
                  OutlinedTextField(
                    value = pin2,
                    onValueChange = { pin2 = it.filter { c -> c.isDigit() }.take(6) },
                    placeholder = { Text("Ulangi") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier.weight(1f),
                  )
                }
                DompetkuPrimaryButton(
                  text = "Simpan PIN",
                  onClick = {
                    if (onSetupPin(pin1, pin2)) {
                      showPinBox = false
                    }
                  },
                  modifier = Modifier.fillMaxWidth(),
                )
              }
            } else {
              Text("✅ PIN keamanan sudah aktif", color = tokens.incomeColor, fontSize = 13.sp)
            }

            Spacer(modifier = Modifier.height(4.dp))
            DompetkuPrimaryButton(
              text = "Mulai Pakai Dompetku",
              onClick = { onFinishTo(DompetkuRoute.HOME) },
              modifier = Modifier
                .fillMaxWidth()
                .testTag("btn_tour_done"),
            )
          }
        }
      }
    }
  }
}
