package com.example

import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.DompetkuRoute
import com.example.ui.components.ConfettiOverlay
import com.example.ui.components.DompetkuBackground
import com.example.ui.components.DompetkuFloatingBottomBar
import com.example.ui.components.DompetkuSideRail
import com.example.ui.components.DompetkuTopHeader
import com.example.ui.components.GoodbyeOverlay
import com.example.ui.components.MoreMenuBottomSheet
import com.example.ui.components.OnboardingTourOverlay
import com.example.ui.components.PinLockOverlay
import com.example.ui.components.ProvideTourCoordinator
import com.example.ui.components.ReceiptPreviewOverlay
import com.example.ui.components.TopToastBanner
import com.example.ui.components.TourCoordinator
import com.example.ui.components.TransactionFormSheet
import com.example.ui.screens.BillsScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.DebtScreen
import com.example.ui.screens.GoalsScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.KursEmasScreen
import com.example.ui.screens.RecapScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplitBillScreen
import com.example.ui.screens.ThemesScreen
import com.example.ui.theme.DompetkuTheme
import com.example.ui.viewmodel.DompetkuViewModel
import com.example.util.BiometricHelper

class MainActivity : FragmentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val vm: DompetkuViewModel = viewModel()
      DompetkuApp(viewModel = vm)
    }
  }
}

@Composable
fun DompetkuApp(viewModel: DompetkuViewModel) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val marketState by viewModel.kursEmasState.collectAsStateWithLifecycle()
  val lifecycleOwner = LocalLifecycleOwner.current
  val context = LocalContext.current
  val activity = context as? FragmentActivity
  val tourCoordinator = remember { TourCoordinator() }

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_STOP -> viewModel.onAppBackgrounded()
        Lifecycle.Event.ON_START -> viewModel.onAppForegrounded()
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  BackHandler(enabled = state.currentRoute != DompetkuRoute.HOME && !state.isLocked && !state.showGoodbye) {
    viewModel.navigateTo(DompetkuRoute.HOME)
  }

  DompetkuTheme(
    themeId = state.themeId,
    customAccentHex = state.prefs.accentHex,
  ) {
    ProvideTourCoordinator(tourCoordinator) {
    DompetkuBackground(
      modifier = Modifier.pointerInput(Unit) {
        awaitPointerEventScope {
          while (true) {
            awaitPointerEvent(PointerEventPass.Initial)
            viewModel.onUserInteraction()
          }
        }
      }
    ) {
      BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 840.dp

        Row(modifier = Modifier.fillMaxSize()) {
          if (isWideScreen) {
            DompetkuSideRail(
              currentRoute = state.currentRoute,
              onSelectRoute = viewModel::navigateTo,
              onOpenAddTx = { viewModel.openNewTransaction() },
            )
          }

          Box(
            modifier = Modifier
              .weight(1f)
              .fillMaxHeight(),
            contentAlignment = Alignment.TopCenter,
          ) {
            Column(
              modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            ) {
              DompetkuTopHeader(
                title = state.currentRoute.title,
                hideBalance = state.prefs.hideBalance,
                soundEnabled = state.prefs.soundEnabled,
                onLockClick = viewModel::lockNow,
                onToggleSound = viewModel::toggleSound,
                onTogglePrivacy = viewModel::togglePrivacy,
              )

              Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                Crossfade(
                  targetState = state.currentRoute,
                  animationSpec = tween(220),
                  label = "screenCrossfade",
                ) { route ->
                  when (route) {
                    DompetkuRoute.HOME -> HomeScreen(
                      state = state,
                      categoryOf = viewModel::categoryOf,
                      onNavigate = viewModel::navigateTo,
                      onApplyTemplate = viewModel::applyQuickTemplate,
                    )

                    DompetkuRoute.HISTORY -> HistoryScreen(
                      state = state,
                      categoryOf = viewModel::categoryOf,
                      onSearchChange = viewModel::setHistorySearch,
                      onTypeFilterChange = viewModel::setHistoryTypeFilter,
                      onWalletFilterChange = viewModel::setHistoryWalletFilter,
                      onCategoryFilterChange = viewModel::setHistoryCategoryFilter,
                      onEditTx = viewModel::openEditTransaction,
                      onDeleteTx = viewModel::deleteTransactionToTrash,
                      onPreviewReceipt = { viewModel.previewReceipt(it) },
                    )

                    DompetkuRoute.RECAP -> RecapScreen(
                      state = state,
                      categoryOf = viewModel::categoryOf,
                      onShiftMonth = viewModel::shiftRecapMonth,
                    )

                    DompetkuRoute.DEBTS -> DebtScreen(
                      state = state,
                      onAddDebt = viewModel::addDebt,
                      onPayInstallment = viewModel::payDebtInstallment,
                      onDeleteDebt = viewModel::deleteDebtToTrash,
                    )

                    DompetkuRoute.BILLS -> BillsScreen(
                      state = state,
                      onAddBill = viewModel::addBill,
                      onMarkPaid = viewModel::markBillPaid,
                      onUnmarkPaid = viewModel::unmarkBillPaid,
                      onDeleteBill = viewModel::deleteBillToTrash,
                    )

                    DompetkuRoute.SPLIT_BILL -> SplitBillScreen(
                      state = state,
                      onSaveSplitBill = viewModel::addSplitBill,
                      onDeleteSplitBill = viewModel::deleteSplitBillToTrash,
                    )

                    DompetkuRoute.KURS_EMAS -> KursEmasScreen(
                      marketState = marketState,
                      onRefresh = { viewModel.loadKursEmas(forceRefresh = true) },
                      onRecordTransaction = { prefill -> viewModel.openNewTransaction(prefill) },
                    )

                    DompetkuRoute.GOALS -> GoalsScreen(
                      state = state,
                      onAddGoal = viewModel::addGoal,
                      onDepositGoal = viewModel::depositGoal,
                      onDeleteGoal = viewModel::deleteGoalToTrash,
                    )

                    DompetkuRoute.CATEGORIES -> CategoriesScreen(
                      state = state,
                      onAddCategory = viewModel::addCategory,
                      onUpdateCategory = viewModel::updateCategory,
                      onDeleteCategory = viewModel::deleteCategoryToTrash,
                    )

                    DompetkuRoute.THEME -> ThemesScreen(
                      state = state,
                      onSelectTheme = viewModel::selectTheme,
                      onSetAccent = viewModel::setAccentColor,
                    )

                    DompetkuRoute.SETTINGS -> SettingsScreen(
                      state = state,
                      onSavePin = viewModel::saveNewPin,
                      onRemovePin = viewModel::removePin,
                      onToggleBiometric = viewModel::setBiometricEnabled,
                      onToggleAutoBackup = viewModel::setAutoBackupEnabled,
                      onShareBackupIntent = viewModel::buildShareBackupIntent,
                      onRestoreAutoBackup = viewModel::restoreFromAutoBackup,
                      onReplayTour = viewModel::replayTour,
                      onDeleteTemplate = viewModel::deleteTemplateToTrash,
                      onRestoreTrash = viewModel::restoreTrashItem,
                      onDeleteTrashForever = viewModel::deleteTrashPermanently,
                      onEmptyTrash = viewModel::emptyTrash,
                      onSetReminder = viewModel::setReminderTime,
                      onDisableReminder = viewModel::disableReminder,
                      onTestNotification = viewModel::testNotification,
                      onDeleteRecurring = viewModel::deleteRecurringToTrash,
                      onAddWallet = viewModel::addWallet,
                      onUpdateWallet = viewModel::updateWallet,
                      onDeleteWallet = viewModel::deleteWalletToTrash,
                      onGenerateCsv = viewModel::generateCsv,
                      onGenerateBackupJson = viewModel::generateBackupJson,
                      onRestoreBackupJson = viewModel::restoreFromJson,
                      onResetAll = viewModel::resetAllTransactions,
                      onExitApp = viewModel::exitApp,
                      onShowToast = { msg -> viewModel.showToast(msg) },
                    )
                  }
                }
              }
            }

            if (!isWideScreen) {
              DompetkuFloatingBottomBar(
                currentRoute = state.currentRoute,
                onSelectRoute = viewModel::navigateTo,
                onOpenMore = { viewModel.setMoreSheetVisible(true) },
                onOpenAddTx = { viewModel.openNewTransaction() },
                modifier = Modifier
                  .align(Alignment.BottomCenter)
                  .widthIn(max = 560.dp),
              )
            }
          }
        }

        if (state.showMoreSheet) {
          MoreMenuBottomSheet(
            currentRoute = state.currentRoute,
            onSelectRoute = viewModel::navigateTo,
            onLockApp = {
              viewModel.setMoreSheetVisible(false)
              viewModel.lockNow()
            },
            onExitApp = viewModel::exitApp,
            onDismiss = { viewModel.setMoreSheetVisible(false) },
          )
        }

        if (state.showTransactionSheet) {
          TransactionFormSheet(
            editingTx = state.editingTransaction,
            prefill = state.prefillTransaction,
            categories = state.categories,
            wallets = state.wallets,
            onCopyReceiptUri = viewModel::copyReceiptUri,
            onSave = viewModel::saveTransaction,
            onSaveAsTemplate = viewModel::saveAsTemplate,
            onDismiss = viewModel::closeTransactionSheet,
          )
        }

        ReceiptPreviewOverlay(
          path = state.previewReceiptPath,
          onDismiss = { viewModel.previewReceipt(null) },
        )

        ConfettiOverlay(trigger = state.confettiTrigger)

        TopToastBanner(
          toast = state.toast,
          onDismiss = viewModel::dismissToast,
          modifier = Modifier.align(Alignment.TopCenter),
        )

        if (!state.isLocked && !state.showGoodbye && state.tourStep >= 0) {
          OnboardingTourOverlay(
            tourStep = state.tourStep,
            coordinator = tourCoordinator,
            hasWallet = state.wallets.isNotEmpty(),
            hasPin = state.prefs.hasPin,
            onStartTour = viewModel::startTour,
            onNext = viewModel::nextTourStep,
            onPrev = viewModel::prevTourStep,
            onSkip = { viewModel.finishTour(DompetkuRoute.HOME) },
            onCreateFirstWallet = { name, icon -> viewModel.addWallet(name, icon) },
            onSetupPin = { pin, confirm -> viewModel.saveNewPin("", pin, confirm) },
            onFinishTo = viewModel::finishTour,
          )
        }

        if (state.showGoodbye) {
          GoodbyeOverlay(onReopen = viewModel::reopenFromGoodbye)
        }

        if (state.isLocked) {
          val biometricReady = state.prefs.biometricEnabled && state.isBiometricSupported && activity != null
          PinLockOverlay(
            errorText = state.lockError,
            lockRemainingSeconds = state.lockRemainingSeconds,
            biometricAvailable = biometricReady,
            onBiometricRequest = {
              if (activity != null) {
                BiometricHelper.authenticate(
                  activity = activity,
                  onSuccess = viewModel::unlockWithBiometric,
                  onFallbackPin = {},
                  onError = { msg -> viewModel.showToast(msg) },
                )
              }
            },
            onUnlockAttempt = viewModel::tryUnlock,
          )
        }
      }
    }
    }
  }
}
