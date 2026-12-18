package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DompetkuRoute
import com.example.ui.theme.LocalDompetkuTokens
import com.example.util.Formatters

@Composable
fun DompetkuTopHeader(
  title: String,
  hideBalance: Boolean,
  soundEnabled: Boolean,
  onLockClick: () -> Unit,
  onToggleSound: () -> Unit,
  onTogglePrivacy: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalDompetkuTokens.current
  val currentMonth = remember { Formatters.monthName(Formatters.currentMonthKey()) }

  Row(
    modifier = modifier
      .fillMaxWidth()
      .statusBarsPadding()
      .padding(horizontal = 14.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = title,
      fontSize = if (tokens.isIos) 26.sp else 20.sp,
      fontWeight = FontWeight.Bold,
      color = tokens.headerTextColor,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f),
    )

    HeaderActionIconButton(
      onClick = onLockClick,
      contentDescription = "Kunci aplikasi",
      testTag = "btn_lock",
    ) {
      Icon(
        imageVector = Icons.Filled.Lock,
        contentDescription = null,
        tint = tokens.textPrimary,
        modifier = Modifier.size(19.dp),
      )
    }

    Spacer(modifier = Modifier.width(6.dp))

    HeaderActionIconButton(
      onClick = onToggleSound,
      contentDescription = if (soundEnabled) "Matikan efek suara" else "Aktifkan efek suara",
      testTag = "btn_sound",
    ) {
      Icon(
        imageVector = if (soundEnabled) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
        contentDescription = null,
        tint = tokens.textPrimary,
        modifier = Modifier.size(19.dp),
      )
    }

    Spacer(modifier = Modifier.width(6.dp))

    HeaderActionIconButton(
      onClick = onTogglePrivacy,
      contentDescription = if (hideBalance) "Tampilkan saldo" else "Sembunyikan saldo",
      testTag = "btn_privacy",
    ) {
      Icon(
        imageVector = if (hideBalance) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
        contentDescription = null,
        tint = tokens.textPrimary,
        modifier = Modifier.size(19.dp),
      )
    }

    Spacer(modifier = Modifier.width(8.dp))

    Text(
      text = currentMonth,
      color = if (tokens.isWin7Aero) Color.White.copy(alpha = 0.92f) else tokens.textMuted,
      fontSize = 12.sp,
      fontWeight = FontWeight.Medium,
      maxLines = 1,
    )
  }
}

@Composable
private fun HeaderActionIconButton(
  onClick: () -> Unit,
  contentDescription: String,
  testTag: String,
  content: @Composable () -> Unit,
) {
  val tokens = LocalDompetkuTokens.current
  val shape = RoundedCornerShape(if (tokens.isWin7Aero) 4.dp else 12.dp)
  IconButton(
    onClick = onClick,
    modifier = Modifier.testTag(testTag),
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier
        .size(38.dp)
        .clip(shape)
        .background(if (tokens.isWin7Aero) Color(0xD9F6F9FD) else tokens.inputColor)
        .then(
          if (tokens.isWin7Aero) Modifier.border(1.dp, Color(0xFF707C8C), shape) else Modifier
        ),
    ) {
      content()
    }
  }
}

@Composable
fun DompetkuFloatingBottomBar(
  currentRoute: DompetkuRoute,
  onSelectRoute: (DompetkuRoute) -> Unit,
  onOpenMore: () -> Unit,
  onOpenAddTx: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalDompetkuTokens.current
  val isMenuActive = currentRoute in listOf(
    DompetkuRoute.DEBTS,
    DompetkuRoute.BILLS,
    DompetkuRoute.SPLIT_BILL,
    DompetkuRoute.KURS_EMAS,
    DompetkuRoute.GOALS,
    DompetkuRoute.CATEGORIES,
    DompetkuRoute.THEME,
    DompetkuRoute.SETTINGS,
  )
  val isDocked = tokens.isIos || tokens.isWin7Aero
  val barShape = if (isDocked) RoundedCornerShape(0.dp) else RoundedCornerShape(28.dp)

  Box(
    modifier = modifier
      .fillMaxWidth()
      .navigationBarsPadding()
      .then(
        if (isDocked) Modifier else Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
      ),
    contentAlignment = Alignment.BottomCenter,
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .then(if (isDocked) Modifier else Modifier.padding(top = 18.dp)),
      contentAlignment = Alignment.BottomCenter,
    ) {
      Surface(
        shape = barShape,
        color = tokens.bottomBarColor,
        border = BorderStroke(
          width = if (tokens.isIos) 0.5.dp else 1.dp,
          color = if (tokens.isWin7Aero) Color(0xFFA9CDF0) else tokens.cardBorderColor,
        ),
        shadowElevation = if (isDocked) 0.dp else 10.dp,
        modifier = Modifier
          .fillMaxWidth()
          .height(66.dp),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          // Menu button
          Box(
            modifier = Modifier
              .weight(1f)
              .fillMaxHeight()
              .padding(vertical = 4.dp)
              .clip(if (tokens.isWin7Aero) CircleShape else RoundedCornerShape(18.dp))
              .background(
                if (tokens.isWin7Aero) {
                  Brush.radialGradient(listOf(Color(0xFFD6F5C8), Color(0xFF3AA535), Color(0xFF14591A)))
                } else {
                  Brush.linearGradient(listOf(Color(0xFF8A63F5), Color(0xFF4F6BFF)))
                }
              )
              .clickable(onClick = onOpenMore)
              .testTag("nav_more"),
            contentAlignment = Alignment.Center,
          ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Icon(
                imageVector = Icons.Filled.Apps,
                contentDescription = "Menu lainnya",
                tint = Color.White,
                modifier = Modifier.size(19.dp),
              )
              Text(
                text = if (isMenuActive) "Menu •" else "Menu",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
              )
            }
          }

          BottomNavItem(
            label = "Beranda",
            icon = Icons.Filled.Home,
            selected = currentRoute == DompetkuRoute.HOME,
            onClick = { onSelectRoute(DompetkuRoute.HOME) },
            testTag = "nav_home",
            modifier = Modifier.weight(1f),
          )

          Spacer(modifier = Modifier.width(74.dp))

          BottomNavItem(
            label = "Riwayat",
            icon = Icons.Filled.ReceiptLong,
            selected = currentRoute == DompetkuRoute.HISTORY,
            onClick = { onSelectRoute(DompetkuRoute.HISTORY) },
            testTag = "nav_history",
            modifier = Modifier.weight(1f),
          )

          BottomNavItem(
            label = "Rekap",
            icon = Icons.Filled.BarChart,
            selected = currentRoute == DompetkuRoute.RECAP,
            onClick = { onSelectRoute(DompetkuRoute.RECAP) },
            testTag = "nav_recap",
            modifier = Modifier.weight(1f),
          )
        }
      }

      // Elevated Center "+" FAB
      Box(
        modifier = Modifier
          .align(Alignment.TopCenter)
          .offset(y = if (isDocked) (-18).dp else (-18).dp)
          .tourTarget("fab_add")
          .size(62.dp)
          .shadow(10.dp, CircleShape)
          .clip(CircleShape)
          .background(tokens.fabBrush)
          .border(3.dp, tokens.fabBorderColor, CircleShape)
          .clickable(onClick = onOpenAddTx)
          .testTag("fab_add_tx"),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Filled.Add,
          contentDescription = "Tambah transaksi",
          tint = if (tokens.themeId.key in listOf("glass", "bento", "aurora")) Color(0xFF111111) else Color.White,
          modifier = Modifier.size(30.dp),
        )
      }
    }
  }
}

@Composable
private fun BottomNavItem(
  label: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  selected: Boolean,
  onClick: () -> Unit,
  testTag: String,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalDompetkuTokens.current
  val activeColor = if (tokens.isWin7Aero) Color.White else tokens.accent
  val inactiveColor = if (tokens.isWin7Aero) Color.White.copy(alpha = 0.8f) else tokens.textMuted

  Column(
    modifier = modifier
      .fillMaxHeight()
      .clip(RoundedCornerShape(14.dp))
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = onClick,
      )
      .testTag(testTag),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = label,
      tint = if (selected) activeColor else inactiveColor,
      modifier = Modifier.size(if (selected) 23.dp else 20.dp),
    )
    Text(
      text = label,
      color = if (selected) activeColor else inactiveColor,
      fontSize = 11.sp,
      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
      maxLines = 1,
    )
  }
}

@Composable
fun DompetkuSideRail(
  currentRoute: DompetkuRoute,
  onSelectRoute: (DompetkuRoute) -> Unit,
  onOpenAddTx: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalDompetkuTokens.current
  NavigationRail(
    modifier = modifier.fillMaxHeight(),
    containerColor = tokens.bottomBarColor,
    header = {
      Spacer(modifier = Modifier.height(12.dp))
      Box(
        modifier = Modifier
          .size(52.dp)
          .clip(CircleShape)
          .background(tokens.fabBrush)
          .clickable(onClick = onOpenAddTx)
          .testTag("rail_fab_add_tx"),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Filled.Add,
          contentDescription = "Tambah transaksi",
          tint = Color.White,
        )
      }
    },
  ) {
    val railItems = listOf(
      Triple(DompetkuRoute.HOME, "Beranda", "🏠"),
      Triple(DompetkuRoute.HISTORY, "Riwayat", "🧾"),
      Triple(DompetkuRoute.RECAP, "Rekap", "📊"),
      Triple(DompetkuRoute.DEBTS, "Utang", "💸"),
      Triple(DompetkuRoute.BILLS, "Tagihan", "🔔"),
      Triple(DompetkuRoute.SPLIT_BILL, "Patungan", "🤝"),
      Triple(DompetkuRoute.KURS_EMAS, "Kurs & Emas", "🪙"),
      Triple(DompetkuRoute.GOALS, "Target", "🎯"),
      Triple(DompetkuRoute.CATEGORIES, "Kategori", "🏷️"),
      Triple(DompetkuRoute.THEME, "Tema", "🎨"),
      Triple(DompetkuRoute.SETTINGS, "Atur", "⚙️"),
    )
    railItems.forEach { (route, label, emoji) ->
      NavigationRailItem(
        selected = currentRoute == route,
        onClick = { onSelectRoute(route) },
        icon = { Text(text = emoji, fontSize = 18.sp) },
        label = { Text(text = label, fontSize = 11.sp, maxLines = 1) },
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreMenuBottomSheet(
  currentRoute: DompetkuRoute,
  onSelectRoute: (DompetkuRoute) -> Unit,
  onLockApp: () -> Unit,
  onExitApp: () -> Unit,
  onDismiss: () -> Unit,
) {
  val tokens = LocalDompetkuTokens.current
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = tokens.sheetColor,
    contentColor = tokens.textPrimary,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp)
        .padding(bottom = 24.dp),
    ) {
      Text(
        text = "Money Diary · Menu",
        color = tokens.textMuted,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
      )

      val menuEntries = listOf(
        DompetkuRoute.HOME to "🏠 Beranda",
        DompetkuRoute.HISTORY to "🧾 Riwayat transaksi",
        DompetkuRoute.RECAP to "📊 Rekap bulanan",
        DompetkuRoute.DEBTS to "💸 Utang & Piutang",
        DompetkuRoute.BILLS to "🔔 Tagihan rutin",
        DompetkuRoute.SPLIT_BILL to "🤝 Patungan",
        DompetkuRoute.KURS_EMAS to "🪙 Kurs & Emas",
        DompetkuRoute.GOALS to "🎯 Target tabungan",
        DompetkuRoute.CATEGORIES to "🏷️ Kategori dan anggaran",
        DompetkuRoute.THEME to "🎨 Tema tampilan",
        DompetkuRoute.SETTINGS to "⚙️ Pengaturan",
      )

      menuEntries.forEach { (route, label) ->
        val selected = currentRoute == route
        Surface(
          onClick = { onSelectRoute(route) },
          shape = RoundedCornerShape(14.dp),
          color = if (selected) tokens.inputColor else Color.Transparent,
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("menu_${route.route}"),
        ) {
          Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier.padding(horizontal = 12.dp),
          ) {
            Text(
              text = label,
              color = if (selected) tokens.accent else tokens.textPrimary,
              fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
              fontSize = 15.sp,
            )
          }
        }
      }

      HorizontalDivider(color = tokens.inputColor, modifier = Modifier.padding(vertical = 8.dp))

      Surface(
        onClick = onLockApp,
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("menu_lock"),
      ) {
        Box(
          contentAlignment = Alignment.CenterStart,
          modifier = Modifier.padding(horizontal = 12.dp),
        ) {
          Text(text = "🔒 Kunci aplikasi", color = tokens.textPrimary, fontSize = 15.sp)
        }
      }

      Surface(
        onClick = onExitApp,
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("menu_exit"),
      ) {
        Box(
          contentAlignment = Alignment.CenterStart,
          modifier = Modifier.padding(horizontal = 12.dp),
        ) {
          Text(text = "⏻ Keluar", color = tokens.expenseColor, fontSize = 15.sp)
        }
      }
    }
  }
}
