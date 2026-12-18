package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CategoryItem
import com.example.ui.theme.ChartPalette
import com.example.ui.theme.LocalDompetkuTokens
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

data class MonthBarEntry(
  val label: String,
  val value: Double,
  val isCurrent: Boolean,
)

@Composable
fun SixMonthBarChart(
  entries: List<MonthBarEntry>,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalDompetkuTokens.current
  val anim = remember(entries) { Animatable(0f) }
  LaunchedEffect(entries) {
    anim.snapTo(0f)
    anim.animateTo(1f, animationSpec = tween(700, easing = FastOutSlowInEasing))
  }

  val maxVal = max(entries.maxOfOrNull { it.value } ?: 1.0, 1.0)

  Canvas(
    modifier = modifier
      .fillMaxWidth()
      .height(165.dp)
  ) {
    if (entries.isEmpty()) return@Canvas
    val slotWidth = size.width / entries.size
    val barWidth = (slotWidth * 0.56f).coerceAtMost(38.dp.toPx())
    val topPadding = 22.dp.toPx()
    val bottomPadding = 26.dp.toPx()
    val chartHeight = (size.height - topPadding - bottomPadding).coerceAtLeast(20f)

    val valuePaint = android.graphics.Paint().apply {
      isAntiAlias = true
      textAlign = android.graphics.Paint.Align.CENTER
      textSize = 10.sp.toPx()
      color = tokens.textPrimary.toArgb()
    }
    val labelPaint = android.graphics.Paint().apply {
      isAntiAlias = true
      textAlign = android.graphics.Paint.Align.CENTER
      textSize = 11.sp.toPx()
      color = tokens.textMuted.toArgb()
    }

    entries.forEachIndexed { idx, entry ->
      val ratio = (entry.value / maxVal).toFloat().coerceIn(0f, 1f)
      val barH = ratio * chartHeight * anim.value
      val x = idx * slotWidth + (slotWidth - barWidth) / 2f
      val y = topPadding + (chartHeight - barH)
      val color = if (entry.isCurrent) tokens.accent else tokens.expenseColor.copy(alpha = 0.6f)

      if (barH > 1f) {
        drawRoundRect(
          color = color,
          topLeft = Offset(x, y),
          size = Size(barWidth, barH),
          cornerRadius = CornerRadius(9.dp.toPx(), 9.dp.toPx()),
        )
      }

      if (entry.value > 0.0) {
        val labelVal = "${(entry.value / 1000.0).roundToInt()}rb"
        drawContext.canvas.nativeCanvas.drawText(
          labelVal,
          x + barWidth / 2f,
          y - 6.dp.toPx(),
          valuePaint,
        )
      }

      drawContext.canvas.nativeCanvas.drawText(
        entry.label,
        x + barWidth / 2f,
        size.height - 6.dp.toPx(),
        labelPaint,
      )
    }
  }
}

data class CategorySlice(
  val category: CategoryItem,
  val amount: Double,
  val color: Color,
)

@Composable
fun CategoryDonutChart(
  slices: List<CategorySlice>,
  totalExpense: Double,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalDompetkuTokens.current
  if (slices.isEmpty() || totalExpense <= 0.0) {
    Box(
      modifier = modifier
        .fillMaxWidth()
        .padding(vertical = 20.dp),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = "Belum ada pengeluaran bulan ini",
        color = tokens.textMuted,
        fontSize = 14.sp,
      )
    }
    return
  }

  val anim = remember(slices) { Animatable(0f) }
  LaunchedEffect(slices) {
    anim.snapTo(0f)
    anim.animateTo(1f, animationSpec = tween(850, easing = FastOutSlowInEasing))
  }

  Row(
    modifier = modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Canvas(modifier = Modifier.size(124.dp)) {
      val strokeWidth = 22.dp.toPx()
      val diameter = size.minDimension - strokeWidth
      val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
      val arcSize = Size(diameter, diameter)

      var startAngle = -90f
      slices.forEach { slice ->
        val sweep = ((slice.amount / totalExpense) * 360.0).toFloat() * anim.value
        drawArc(
          color = slice.color,
          startAngle = startAngle,
          sweepAngle = sweep,
          useCenter = false,
          topLeft = topLeft,
          size = arcSize,
          style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
        )
        startAngle += sweep
      }
    }

    Column(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      slices.forEach { slice ->
        val pct = ((slice.amount / totalExpense) * 100.0).roundToInt()
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Box(
            modifier = Modifier
              .size(10.dp)
              .clip(RoundedCornerShape(3.dp))
              .background(slice.color)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "${slice.category.icon} ${slice.category.name}",
            color = tokens.textPrimary,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          Text(
            text = "$pct%",
            color = tokens.textPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
          )
        }
      }
    }
  }
}

@Composable
fun DailyExpenseBarChart(
  dailyAmounts: List<Double>,
  highestDayIndex: Int,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalDompetkuTokens.current
  val anim = remember(dailyAmounts) { Animatable(0f) }
  LaunchedEffect(dailyAmounts) {
    anim.snapTo(0f)
    anim.animateTo(1f, animationSpec = tween(700, easing = FastOutSlowInEasing))
  }
  val maxVal = max(dailyAmounts.maxOrNull() ?: 1.0, 1.0)

  Canvas(
    modifier = modifier
      .fillMaxWidth()
      .height(92.dp)
  ) {
    if (dailyAmounts.isEmpty()) return@Canvas
    val slotW = size.width / dailyAmounts.size
    val barW = (slotW - 2.dp.toPx()).coerceAtLeast(2.dp.toPx())
    val maxH = size.height - 10.dp.toPx()

    dailyAmounts.forEachIndexed { idx, amt ->
      val rawH = ((amt / maxVal).toFloat() * maxH) * anim.value
      val h = max(rawH, 2.dp.toPx())
      val color = if (idx == highestDayIndex && amt > 0.0) {
        tokens.expenseColor
      } else {
        tokens.accent.copy(alpha = if (amt > 0.0) 1f else 0.25f)
      }
      drawRoundRect(
        color = color,
        topLeft = Offset(idx * slotW, size.height - h - 4.dp.toPx()),
        size = Size(barW, h),
        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
      )
    }
  }
}

private data class ConfettiParticle(
  val vx: Float,
  val vy0: Float,
  val size: Float,
  val rotSpeed: Float,
  val color: Color,
)

@Composable
fun ConfettiOverlay(
  trigger: Int,
  modifier: Modifier = Modifier,
) {
  if (trigger <= 0) return
  val progress = remember(trigger) { Animatable(0f) }
  val particles = remember(trigger) {
    List(90) {
      ConfettiParticle(
        vx = (Random.nextFloat() - 0.5f) * 900f,
        vy0 = -Random.nextFloat() * 1100f - 250f,
        size = 10f + Random.nextFloat() * 12f,
        rotSpeed = (Random.nextFloat() - 0.5f) * 720f,
        color = ChartPalette[it % ChartPalette.size],
      )
    }
  }

  LaunchedEffect(trigger) {
    progress.snapTo(0f)
    progress.animateTo(1f, animationSpec = tween(durationMillis = 1800, easing = LinearEasing))
  }

  if (progress.value < 0.99f) {
    Canvas(modifier = modifier.fillMaxSize()) {
      val t = progress.value * 1.8f
      val gravity = 1500f
      val originX = size.width / 2f
      val originY = size.height * 0.6f
      val alpha = (1f - progress.value).coerceIn(0f, 1f)
      particles.forEach { p ->
        val x = originX + p.vx * t
        val y = originY + p.vy0 * t + 0.5f * gravity * t * t
        val angle = p.rotSpeed * t
        rotate(degrees = angle, pivot = Offset(x, y)) {
          drawRect(
            color = p.color.copy(alpha = alpha),
            topLeft = Offset(x - p.size / 2f, y - p.size * 0.3f),
            size = Size(p.size, p.size * 0.6f),
          )
        }
      }
    }
  }
}
