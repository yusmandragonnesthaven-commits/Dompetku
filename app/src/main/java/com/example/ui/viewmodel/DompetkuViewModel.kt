package com.example.ui.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppPreferences
import com.example.data.local.DompetkuDatabase
import com.example.data.local.PreferencesManager
import com.example.data.model.AppThemeId
import com.example.data.model.BillItem
import com.example.data.model.CategoryItem
import com.example.data.model.DebtItem
import com.example.data.model.DebtType
import com.example.data.model.DompetkuRoute
import com.example.data.model.GoalItem
import com.example.data.model.INCOME_CATEGORIES
import com.example.data.model.KursEmasState
import com.example.data.model.RecurringRule
import com.example.data.model.SplitBillItem
import com.example.data.model.SplitMode
import com.example.data.model.SplitParticipant
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionTemplate
import com.example.data.model.TransactionType
import com.example.data.model.TrashItem
import com.example.data.model.WalletItem
import com.example.data.remote.MarketApiService
import com.example.data.repository.DompetkuRepository
import com.example.data.repository.MarketRepository
import com.example.util.BiometricHelper
import com.example.util.Formatters
import com.example.util.NotificationHelper
import com.example.util.PinCrypto
import com.example.util.SoundEffects
import com.example.util.SoundKind
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

data class ToastBannerState(
  val id: Long = System.currentTimeMillis(),
  val message: String,
  val undoLabel: String? = null,
  val onUndo: (() -> Unit)? = null,
)

data class TransactionPrefill(
  val type: TransactionType = TransactionType.OUT,
  val amount: Double? = null,
  val note: String = "",
)

private data class DomainBundle(
  val transactions: List<TransactionItem> = emptyList(),
  val categories: List<CategoryItem> = emptyList(),
  val wallets: List<WalletItem> = emptyList(),
  val goals: List<GoalItem> = emptyList(),
  val recurringRules: List<RecurringRule> = emptyList(),
  val templates: List<TransactionTemplate> = emptyList(),
  val debts: List<DebtItem> = emptyList(),
  val bills: List<BillItem> = emptyList(),
  val splitBills: List<SplitBillItem> = emptyList(),
  val trashItems: List<TrashItem> = emptyList(),
)

private data class ChromeBundle(
  val currentRoute: DompetkuRoute = DompetkuRoute.HOME,
  val isLocked: Boolean = false,
  val lockError: String = "",
  val lockRemainingSeconds: Int = 0,
  val showGoodbye: Boolean = false,
  val toast: ToastBannerState? = null,
  val confettiTrigger: Int = 0,
  val editingTransaction: TransactionItem? = null,
  val prefillTransaction: TransactionPrefill? = null,
  val showTransactionSheet: Boolean = false,
  val previewReceiptPath: String? = null,
  val showMoreSheet: Boolean = false,
  val historySearchQuery: String = "",
  val historyTypeFilter: String = "",
  val historyWalletFilter: String = "",
  val historyCategoryFilter: String = "",
  val recapMonthKey: String = Formatters.currentMonthKey(),
  val tourStep: Int = -1,
)

data class DompetkuUiState(
  val currentRoute: DompetkuRoute = DompetkuRoute.HOME,
  val transactions: List<TransactionItem> = emptyList(),
  val categories: List<CategoryItem> = emptyList(),
  val wallets: List<WalletItem> = emptyList(),
  val goals: List<GoalItem> = emptyList(),
  val recurringRules: List<RecurringRule> = emptyList(),
  val templates: List<TransactionTemplate> = emptyList(),
  val debts: List<DebtItem> = emptyList(),
  val bills: List<BillItem> = emptyList(),
  val splitBills: List<SplitBillItem> = emptyList(),
  val trashItems: List<TrashItem> = emptyList(),
  val prefs: AppPreferences = AppPreferences(),
  val themeId: AppThemeId = AppThemeId.PASTEL,
  val isLocked: Boolean = false,
  val lockError: String = "",
  val lockRemainingSeconds: Int = 0,
  val showGoodbye: Boolean = false,
  val toast: ToastBannerState? = null,
  val confettiTrigger: Int = 0,
  val editingTransaction: TransactionItem? = null,
  val prefillTransaction: TransactionPrefill? = null,
  val showTransactionSheet: Boolean = false,
  val previewReceiptPath: String? = null,
  val showMoreSheet: Boolean = false,
  val historySearchQuery: String = "",
  val historyTypeFilter: String = "",
  val historyWalletFilter: String = "",
  val historyCategoryFilter: String = "",
  val recapMonthKey: String = Formatters.currentMonthKey(),
  val tourStep: Int = -1,
  val isBiometricSupported: Boolean = false,
  val hasAutoBackup: Boolean = false,
)

class DompetkuViewModel(application: Application) : AndroidViewModel(application) {
  private val db = DompetkuDatabase.getInstance(application)
  private val prefsManager = PreferencesManager(application)
  private val repository = DompetkuRepository(application, db.dao(), prefsManager)
  private val marketRepository = MarketRepository(MarketApiService.create(), prefsManager)

  private val _currentRoute = MutableStateFlow(DompetkuRoute.HOME)
  private val _isLocked = MutableStateFlow(false)
  private val _lockError = MutableStateFlow("")
  private val _lockRemainingSeconds = MutableStateFlow(0)
  private val _showGoodbye = MutableStateFlow(false)
  private val _toast = MutableStateFlow<ToastBannerState?>(null)
  private val _confettiTrigger = MutableStateFlow(0)
  private val _editingTx = MutableStateFlow<TransactionItem?>(null)
  private val _prefillTx = MutableStateFlow<TransactionPrefill?>(null)
  private val _showTxSheet = MutableStateFlow(false)
  private val _previewReceiptPath = MutableStateFlow<String?>(null)
  private val _showMoreSheet = MutableStateFlow(false)
  private val _historyQuery = MutableStateFlow("")
  private val _historyType = MutableStateFlow("")
  private val _historyWallet = MutableStateFlow("")
  private val _historyCat = MutableStateFlow("")
  private val _recapMonthKey = MutableStateFlow(Formatters.currentMonthKey())
  private val _tourStep = MutableStateFlow(-1)
  private val _hasAutoBackup = MutableStateFlow(repository.hasAutoBackupFile())

  private val _kursEmasState = MutableStateFlow(KursEmasState(isLoading = true))
  val kursEmasState: StateFlow<KursEmasState> = _kursEmasState.asStateFlow()

  private var lastInteractionMillis = System.currentTimeMillis()
  private var backgroundedAtMillis = 0L
  private val biometricSupported = BiometricHelper.isAvailable(application)

  private val domainFlow = combine(
    repository.transactions,
    repository.categories,
    repository.wallets,
    repository.goals,
    repository.recurringRules,
    repository.templates,
    repository.debts,
    repository.bills,
    repository.splitBills,
    repository.trashItems,
  ) { arr ->
    @Suppress("UNCHECKED_CAST")
    DomainBundle(
      transactions = arr[0] as List<TransactionItem>,
      categories = arr[1] as List<CategoryItem>,
      wallets = arr[2] as List<WalletItem>,
      goals = arr[3] as List<GoalItem>,
      recurringRules = arr[4] as List<RecurringRule>,
      templates = arr[5] as List<TransactionTemplate>,
      debts = arr[6] as List<DebtItem>,
      bills = arr[7] as List<BillItem>,
      splitBills = arr[8] as List<SplitBillItem>,
      trashItems = arr[9] as List<TrashItem>,
    )
  }

  private val chromePart1 = combine(
    _currentRoute,
    _isLocked,
    _lockError,
    _lockRemainingSeconds,
    _showGoodbye,
    _toast,
    _confettiTrigger,
    _editingTx,
    _prefillTx,
    _showTxSheet,
  ) { arr ->
    ChromeBundle(
      currentRoute = arr[0] as DompetkuRoute,
      isLocked = arr[1] as Boolean,
      lockError = arr[2] as String,
      lockRemainingSeconds = arr[3] as Int,
      showGoodbye = arr[4] as Boolean,
      toast = arr[5] as ToastBannerState?,
      confettiTrigger = arr[6] as Int,
      editingTransaction = arr[7] as TransactionItem?,
      prefillTransaction = arr[8] as TransactionPrefill?,
      showTransactionSheet = arr[9] as Boolean,
    )
  }

  private val chromeFlow = combine(
    chromePart1,
    _previewReceiptPath,
    _showMoreSheet,
    _historyQuery,
    _historyType,
    _historyWallet,
    _historyCat,
    _recapMonthKey,
    _tourStep,
  ) { arr ->
    val base = arr[0] as ChromeBundle
    base.copy(
      previewReceiptPath = arr[1] as String?,
      showMoreSheet = arr[2] as Boolean,
      historySearchQuery = arr[3] as String,
      historyTypeFilter = arr[4] as String,
      historyWalletFilter = arr[5] as String,
      historyCategoryFilter = arr[6] as String,
      recapMonthKey = arr[7] as String,
      tourStep = arr[8] as Int,
    )
  }

  val uiState: StateFlow<DompetkuUiState> = combine(
    domainFlow,
    chromeFlow,
    prefsManager.preferencesFlow,
    _hasAutoBackup,
  ) { domain, chrome, prefs, hasAuto ->
    DompetkuUiState(
      currentRoute = chrome.currentRoute,
      transactions = domain.transactions,
      categories = domain.categories,
      wallets = domain.wallets,
      goals = domain.goals,
      recurringRules = domain.recurringRules,
      templates = domain.templates,
      debts = domain.debts,
      bills = domain.bills,
      splitBills = domain.splitBills,
      trashItems = domain.trashItems,
      prefs = prefs,
      themeId = AppThemeId.fromKey(prefs.themeKey),
      isLocked = chrome.isLocked,
      lockError = chrome.lockError,
      lockRemainingSeconds = chrome.lockRemainingSeconds,
      showGoodbye = chrome.showGoodbye,
      toast = chrome.toast,
      confettiTrigger = chrome.confettiTrigger,
      editingTransaction = chrome.editingTransaction,
      prefillTransaction = chrome.prefillTransaction,
      showTransactionSheet = chrome.showTransactionSheet,
      previewReceiptPath = chrome.previewReceiptPath,
      showMoreSheet = chrome.showMoreSheet,
      historySearchQuery = chrome.historySearchQuery,
      historyTypeFilter = chrome.historyTypeFilter,
      historyWalletFilter = chrome.historyWalletFilter,
      historyCategoryFilter = chrome.historyCategoryFilter,
      recapMonthKey = chrome.recapMonthKey,
      tourStep = chrome.tourStep,
      isBiometricSupported = biometricSupported,
      hasAutoBackup = hasAuto,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = DompetkuUiState(isBiometricSupported = biometricSupported),
  )

  init {
    NotificationHelper.ensureChannel(application)
    viewModelScope.launch {
      val curPrefs = prefsManager.getCurrent()
      if (curPrefs.hasPin) {
        lockApp()
      } else if (!curPrefs.tourDone) {
        _tourStep.value = 0
      }

      repository.purgeExpiredTrash()

      val createdRec = repository.processRecurringRules()
      createdRec.forEach { tx ->
        val msg = "${tx.note.ifBlank { "Transaksi" }} ${Formatters.formatRp(tx.amount)} dicatat"
        showToast("Transaksi berulang: $msg")
        NotificationHelper.notify(getApplication(), "Transaksi berulang", msg)
      }

      val billAlerts = repository.checkBillAlerts()
      billAlerts.forEach { (title, body) ->
        showToast("$title: $body")
        NotificationHelper.notify(getApplication(), title, body)
      }

      val debtAlerts = repository.checkDebtAlerts()
      debtAlerts.forEach { (title, body) ->
        showToast("$title: $body")
        NotificationHelper.notify(getApplication(), title, body)
      }

      if (curPrefs.autoBackupEnabled && !repository.hasAutoBackupFile()) {
        repository.maybeAutoBackup(force = true)
        _hasAutoBackup.value = repository.hasAutoBackupFile()
      }
    }
    startIdleAndReminderLoop()
    loadKursEmas(forceRefresh = true)
  }

  private fun startIdleAndReminderLoop() {
    viewModelScope.launch {
      while (true) {
        delay(5_000L)
        val curPrefs = prefsManager.getCurrent()
        if (curPrefs.hasPin && !_isLocked.value) {
          if (System.currentTimeMillis() - lastInteractionMillis > 120_000L) {
            lockApp()
          }
        }
        if (curPrefs.reminderTime.isNotEmpty()) {
          val cal = Calendar.getInstance()
          val hm = "%02d:%02d".format(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
          val todayStr = Formatters.today()
          if (hm == curPrefs.reminderTime && curPrefs.reminderLastDate != todayStr) {
            prefsManager.setReminderLastDate(todayStr)
            val msg = "Sudah catat pengeluaran hari ini?"
            showToast("Pengingat: $msg")
            NotificationHelper.notify(getApplication(), "Pengingat", msg)
          }
        }
      }
    }
  }

  fun onUserInteraction() {
    lastInteractionMillis = System.currentTimeMillis()
  }

  fun onAppBackgrounded() {
    backgroundedAtMillis = System.currentTimeMillis()
  }

  fun onAppForegrounded() {
    viewModelScope.launch {
      val curPrefs = prefsManager.getCurrent()
      if (curPrefs.hasPin && backgroundedAtMillis > 0L &&
        System.currentTimeMillis() - backgroundedAtMillis > 30_000L
      ) {
        lockApp()
      }
      backgroundedAtMillis = 0L
    }
  }

  fun navigateTo(route: DompetkuRoute) {
    onUserInteraction()
    _currentRoute.value = route
    _showMoreSheet.value = false
    playSound(SoundKind.TAP)
    if (route == DompetkuRoute.KURS_EMAS && _kursEmasState.value.rates.isEmpty()) {
      loadKursEmas(forceRefresh = true)
    }
  }

  fun setMoreSheetVisible(visible: Boolean) {
    onUserInteraction()
    _showMoreSheet.value = visible
  }

  fun togglePrivacy() {
    onUserInteraction()
    viewModelScope.launch {
      val next = !uiState.value.prefs.hideBalance
      prefsManager.setHideBalance(next)
      playSound(SoundKind.TAP)
    }
  }

  fun toggleSound() {
    onUserInteraction()
    viewModelScope.launch {
      val next = !uiState.value.prefs.soundEnabled
      prefsManager.setSoundEnabled(next)
      SoundEffects.play(SoundKind.OK, next)
    }
  }

  fun openNewTransaction(prefill: TransactionPrefill? = null) {
    onUserInteraction()
    _editingTx.value = null
    _prefillTx.value = prefill
    _showTxSheet.value = true
    playSound(SoundKind.TAP)
  }

  fun openEditTransaction(tx: TransactionItem) {
    onUserInteraction()
    _editingTx.value = tx
    _prefillTx.value = null
    _showTxSheet.value = true
  }

  fun closeTransactionSheet() {
    _showTxSheet.value = false
    _editingTx.value = null
    _prefillTx.value = null
  }

  fun previewReceipt(path: String?) {
    _previewReceiptPath.value = path
  }

  suspend fun copyReceiptUri(uri: Uri): String? = repository.copyReceiptImageToInternal(uri)

  fun saveTransaction(
    existingId: String?,
    type: TransactionType,
    amount: Double,
    categoryId: String,
    walletId: String,
    toWalletId: String,
    note: String,
    date: String,
    receiptPath: String?,
    repeatMonthly: Boolean,
  ) {
    onUserInteraction()
    viewModelScope.launch {
      val tx = TransactionItem(
        id = existingId ?: "t${System.currentTimeMillis()}",
        type = type,
        categoryId = if (type == TransactionType.TF) "" else categoryId,
        amount = amount,
        note = note.trim(),
        date = date.ifBlank { Formatters.today() },
        walletId = walletId,
        toWalletId = if (type == TransactionType.TF) toWalletId else "",
        receiptPath = receiptPath,
      )
      repository.saveTransaction(tx)
      _hasAutoBackup.value = repository.hasAutoBackupFile()

      if (existingId == null && repeatMonthly && type != TransactionType.TF) {
        val day = (tx.date.drop(8).toIntOrNull() ?: 1).coerceIn(1, 28)
        val rule = RecurringRule(
          id = "r${System.currentTimeMillis()}",
          type = type,
          categoryId = categoryId,
          amount = amount,
          note = tx.note,
          day = day,
          walletId = walletId,
        )
        repository.addRecurringRule(rule, Formatters.monthKeyOf(tx.date))
      }

      playSound(if (type == TransactionType.IN) SoundKind.IN else SoundKind.OUT)
      if (existingId != null) {
        showToast("Perubahan disimpan")
      } else {
        checkBudgetAlerts(tx)
      }
      closeTransactionSheet()
    }
  }

  fun saveAsTemplate(
    type: TransactionType,
    amount: Double,
    categoryId: String,
    walletId: String,
    note: String,
  ) {
    onUserInteraction()
    if (type == TransactionType.TF || amount <= 0.0) {
      showToast("Template untuk pemasukan atau pengeluaran. Isi jumlah dulu.")
      return
    }
    viewModelScope.launch {
      val cat = (if (type == TransactionType.IN) INCOME_CATEGORIES else uiState.value.categories)
        .find { it.id == categoryId } ?: CategoryItem("other", "Transaksi", "📦")
      val tpl = TransactionTemplate(
        id = "p${System.currentTimeMillis()}",
        name = note.trim().ifBlank { cat.name },
        icon = cat.icon,
        type = type,
        categoryId = categoryId,
        amount = amount,
        walletId = walletId,
      )
      repository.saveTemplate(tpl)
      playSound(SoundKind.OK)
      showToast("Template disimpan")
    }
  }

  fun applyQuickTemplate(tpl: TransactionTemplate) {
    onUserInteraction()
    viewModelScope.launch {
      val id = "t${System.currentTimeMillis()}"
      val tx = TransactionItem(
        id = id,
        type = tpl.type,
        categoryId = tpl.categoryId,
        amount = tpl.amount,
        note = tpl.name,
        date = Formatters.today(),
        walletId = tpl.walletId,
      )
      repository.saveTransaction(tx)
      playSound(if (tpl.type == TransactionType.IN) SoundKind.IN else SoundKind.OUT)
      checkBudgetAlerts(tx)
      showToast("Dicatat: ${tpl.name} ${Formatters.formatRp(tpl.amount)}", "Urungkan") {
        viewModelScope.launch { repository.undoQuickTransaction(id) }
      }
    }
  }

  private fun checkBudgetAlerts(tx: TransactionItem) {
    if (tx.type != TransactionType.OUT) return
    val cat = uiState.value.categories.find { it.id == tx.categoryId } ?: return
    if (cat.budget <= 0.0) return
    val month = Formatters.monthKeyOf(tx.date)
    val spentBefore = uiState.value.transactions
      .filter { it.type == TransactionType.OUT && it.categoryId == tx.categoryId && Formatters.monthKeyOf(it.date) == month }
      .sumOf { it.amount }
    val spentNow = spentBefore + tx.amount
    val prevRatio = spentBefore / cat.budget
    val nowRatio = spentNow / cat.budget
    if (prevRatio < 1.0 && nowRatio >= 1.0) {
      val msg = "${cat.name} sudah ${Formatters.formatRp(spentNow)} dari ${Formatters.formatRp(cat.budget)}"
      showToast("Anggaran terlewati: $msg")
      NotificationHelper.notify(getApplication(), "Anggaran terlewati", msg)
    } else if (prevRatio < 0.8 && nowRatio >= 0.8) {
      val pct = ((nowRatio * 100).toInt())
      val msg = "${cat.name} sudah $pct%"
      showToast("Anggaran hampir habis: $msg")
      NotificationHelper.notify(getApplication(), "Anggaran hampir habis", msg)
    }
  }

  // History filters & recap month
  fun setHistorySearch(q: String) { _historyQuery.value = q }
  fun setHistoryTypeFilter(t: String) { _historyType.value = t }
  fun setHistoryWalletFilter(w: String) { _historyWallet.value = w }
  fun setHistoryCategoryFilter(c: String) { _historyCat.value = c }
  fun shiftRecapMonth(delta: Int) {
    _recapMonthKey.value = Formatters.shiftMonth(_recapMonthKey.value, delta)
    playSound(SoundKind.TAP)
  }

  // Categories & Budgets
  fun addCategory(name: String, icon: String) {
    val cleanName = name.trim()
    if (cleanName.isEmpty()) return
    viewModelScope.launch {
      repository.saveCategory(
        CategoryItem(
          id = "c${System.currentTimeMillis()}",
          name = cleanName,
          icon = icon.trim().ifBlank { "📦" },
          budget = 0.0,
        ),
        sortOrder = uiState.value.categories.size + 10,
      )
      playSound(SoundKind.OK)
    }
  }

  fun updateCategory(cat: CategoryItem) {
    viewModelScope.launch {
      val idx = uiState.value.categories.indexOfFirst { it.id == cat.id }.coerceAtLeast(0)
      repository.saveCategory(cat, sortOrder = idx)
    }
  }

  // Wallets
  fun addWallet(name: String, icon: String) {
    val cleanName = name.trim()
    if (cleanName.isEmpty()) return
    viewModelScope.launch {
      repository.saveWallet(
        WalletItem(
          id = "w${System.currentTimeMillis()}",
          name = cleanName,
          icon = icon.trim().ifBlank { "👛" },
        ),
        sortOrder = uiState.value.wallets.size + 10,
      )
      playSound(SoundKind.OK)
      showToast("Dompet \"$cleanName\" ditambahkan")
    }
  }

  fun updateWallet(wallet: WalletItem) {
    viewModelScope.launch {
      val idx = uiState.value.wallets.indexOfFirst { it.id == wallet.id }.coerceAtLeast(0)
      repository.saveWallet(wallet, sortOrder = idx)
    }
  }

  // Goals
  fun addGoal(name: String, target: Double) {
    val cleanName = name.trim()
    if (cleanName.isEmpty() || target <= 0.0) return
    viewModelScope.launch {
      repository.saveGoal(
        GoalItem(
          id = "g${System.currentTimeMillis()}",
          name = cleanName,
          target = target,
          saved = 0.0,
        )
      )
      playSound(SoundKind.OK)
    }
  }

  fun depositGoal(goal: GoalItem, amount: Double) {
    if (amount <= 0.0) return
    viewModelScope.launch {
      val wasReached = goal.saved >= goal.target
      val updated = goal.copy(saved = goal.saved + amount)
      repository.saveGoal(updated)
      if (!wasReached && updated.saved >= updated.target) {
        _confettiTrigger.value += 1
        playSound(SoundKind.IN)
        showToast("Target tercapai: ${goal.name} 🎉")
        NotificationHelper.notify(getApplication(), "Target tercapai", goal.name)
      } else {
        playSound(SoundKind.OK)
      }
    }
  }

  // Phase 2.1: Utang & Piutang
  fun addDebt(
    type: DebtType,
    personName: String,
    title: String,
    totalAmount: Double,
    dueDate: String,
    reminderEnabled: Boolean,
  ) {
    val cleanPerson = personName.trim()
    if (cleanPerson.isEmpty() || totalAmount <= 0.0) return
    viewModelScope.launch {
      repository.saveDebt(
        DebtItem(
          id = "d${System.currentTimeMillis()}",
          type = type,
          personName = cleanPerson,
          title = title.trim().ifBlank { type.label },
          totalAmount = totalAmount,
          paidAmount = 0.0,
          dueDate = dueDate.trim(),
          reminderEnabled = reminderEnabled,
          createdAt = Formatters.today(),
        )
      )
      playSound(SoundKind.OK)
      showToast("${type.label} dicatat")
    }
  }

  fun payDebtInstallment(
    debt: DebtItem,
    amount: Double,
    recordAsTransaction: Boolean,
    walletId: String = "",
  ) {
    if (amount <= 0.0) return
    viewModelScope.launch {
      val applied = amount.coerceAtMost(debt.remainingAmount).takeIf { it > 0 } ?: amount
      val nextPaid = (debt.paidAmount + applied).coerceAtMost(debt.totalAmount)
      val updated = debt.copy(paidAmount = nextPaid)
      repository.saveDebt(updated)

      if (recordAsTransaction) {
        val txType = if (debt.type == DebtType.UTANG) TransactionType.OUT else TransactionType.IN
        val catId = if (txType == TransactionType.IN) "side" else (uiState.value.categories.firstOrNull()?.id ?: "c4")
        val prefix = if (debt.type == DebtType.UTANG) "Bayar utang ke" else "Terima piutang dari"
        repository.saveTransaction(
          TransactionItem(
            id = "t${System.currentTimeMillis()}",
            type = txType,
            categoryId = catId,
            amount = applied,
            note = "$prefix ${debt.personName} (${debt.title})",
            date = Formatters.today(),
            walletId = walletId,
          )
        )
      }

      if (updated.paidAmount >= updated.totalAmount) {
        playSound(SoundKind.IN)
        showToast("${debt.type.label} ${debt.personName} lunas! 🎉")
      } else {
        playSound(SoundKind.OK)
        showToast("Cicilan ${Formatters.formatRp(applied)} dicatat")
      }
    }
  }

  fun deleteDebtToTrash(debt: DebtItem) {
    viewModelScope.launch {
      val tid = repository.moveDebtToTrash(debt)
      playSound(SoundKind.DEL)
      showToast("${debt.type.label} dihapus", "Urungkan") { restoreTrashById(tid) }
    }
  }

  // Phase 2.2: Tagihan Rutin
  fun addBill(
    name: String,
    amount: Double,
    dueDay: Int,
    categoryId: String,
    walletId: String,
  ) {
    val cleanName = name.trim()
    if (cleanName.isEmpty() || amount <= 0.0) return
    viewModelScope.launch {
      repository.saveBill(
        BillItem(
          id = "b${System.currentTimeMillis()}",
          name = cleanName,
          amount = amount,
          dueDay = dueDay.coerceIn(1, 28),
          categoryId = categoryId.ifBlank { uiState.value.categories.firstOrNull()?.id ?: "c4" },
          walletId = walletId,
        )
      )
      playSound(SoundKind.OK)
      showToast("Tagihan \"$cleanName\" ditambahkan")
    }
  }

  fun markBillPaid(bill: BillItem) {
    val curMonth = Formatters.currentMonthKey()
    if (bill.lastPaidMonth == curMonth) return
    viewModelScope.launch {
      repository.saveBill(bill.copy(lastPaidMonth = curMonth))
      val tx = TransactionItem(
        id = "t${System.currentTimeMillis()}",
        type = TransactionType.OUT,
        categoryId = bill.categoryId.ifBlank { uiState.value.categories.firstOrNull()?.id ?: "c4" },
        amount = bill.amount,
        note = "Tagihan: ${bill.name}",
        date = Formatters.today(),
        walletId = bill.walletId,
      )
      repository.saveTransaction(tx)
      playSound(SoundKind.OUT)
      checkBudgetAlerts(tx)
      showToast("${bill.name} dibayar & otomatis dicatat ke pengeluaran")
    }
  }

  fun unmarkBillPaid(bill: BillItem) {
    viewModelScope.launch {
      repository.saveBill(bill.copy(lastPaidMonth = ""))
      showToast("Status tagihan diubah ke belum dibayar")
    }
  }

  fun deleteBillToTrash(bill: BillItem) {
    viewModelScope.launch {
      val tid = repository.moveBillToTrash(bill)
      playSound(SoundKind.DEL)
      showToast("Tagihan dihapus", "Urungkan") { restoreTrashById(tid) }
    }
  }

  // Phase 2.3: Patungan (Split Bill)
  fun addSplitBill(
    title: String,
    mode: SplitMode,
    participants: List<SplitParticipant>,
    createPiutangForFriends: Boolean,
  ) {
    val cleanTitle = title.trim().ifBlank { "Patungan" }
    val validParticipants = participants.filter { it.name.isNotBlank() && it.amount > 0.0 }
    if (validParticipants.isEmpty()) return

    val totalAmount = validParticipants.sumOf { it.amount }
    val todayStr = Formatters.today()

    viewModelScope.launch {
      val finalParticipants = mutableListOf<SplitParticipant>()
      var createdDebtCount = 0

      validParticipants.forEachIndexed { idx, p ->
        if (createPiutangForFriends && !p.isMe) {
          val debtId = "d${System.currentTimeMillis()}_$idx"
          repository.saveDebt(
            DebtItem(
              id = debtId,
              type = DebtType.PIUTANG,
              personName = p.name.trim(),
              title = "Patungan: $cleanTitle",
              totalAmount = p.amount,
              paidAmount = 0.0,
              dueDate = todayStr,
              reminderEnabled = true,
              createdAt = todayStr,
            )
          )
          createdDebtCount++
          finalParticipants.add(p.copy(linkedDebtId = debtId))
        } else {
          finalParticipants.add(p)
        }
      }

      repository.saveSplitBill(
        SplitBillItem(
          id = "sp${System.currentTimeMillis()}",
          title = cleanTitle,
          totalAmount = totalAmount,
          mode = mode,
          date = todayStr,
          participants = finalParticipants,
        )
      )

      playSound(SoundKind.OK)
      val msg = if (createdDebtCount > 0) {
        "Patungan disimpan & $createdDebtCount bagian teman masuk Piutang"
      } else {
        "Patungan disimpan"
      }
      showToast(msg)
    }
  }

  fun deleteSplitBillToTrash(split: SplitBillItem) {
    viewModelScope.launch {
      val tid = repository.moveSplitBillToTrash(split)
      playSound(SoundKind.DEL)
      showToast("Patungan dihapus", "Urungkan") { restoreTrashById(tid) }
    }
  }

  // Trash actions
  fun deleteTransactionToTrash(tx: TransactionItem) {
    viewModelScope.launch {
      val catName = categoryOf(tx).name
      val tid = repository.moveTransactionToTrash(tx, catName)
      playSound(SoundKind.DEL)
      showToast("Transaksi dihapus", "Urungkan") { restoreTrashById(tid) }
    }
  }

  fun deleteCategoryToTrash(cat: CategoryItem) {
    viewModelScope.launch {
      val tid = repository.moveCategoryToTrash(cat)
      playSound(SoundKind.DEL)
      showToast("Kategori dihapus", "Urungkan") { restoreTrashById(tid) }
    }
  }

  fun deleteGoalToTrash(goal: GoalItem) {
    viewModelScope.launch {
      val tid = repository.moveGoalToTrash(goal)
      playSound(SoundKind.DEL)
      showToast("Target dihapus", "Urungkan") { restoreTrashById(tid) }
    }
  }

  fun deleteRecurringToTrash(rule: RecurringRule) {
    viewModelScope.launch {
      val tid = repository.moveRecurringToTrash(rule)
      playSound(SoundKind.DEL)
      showToast("Berulang dihapus", "Urungkan") { restoreTrashById(tid) }
    }
  }

  fun deleteWalletToTrash(wallet: WalletItem) {
    viewModelScope.launch {
      val tid = repository.moveWalletToTrash(wallet)
      playSound(SoundKind.DEL)
      showToast("Dompet dihapus", "Urungkan") { restoreTrashById(tid) }
    }
  }

  fun deleteTemplateToTrash(tpl: TransactionTemplate) {
    viewModelScope.launch {
      val tid = repository.moveTemplateToTrash(tpl)
      playSound(SoundKind.DEL)
      showToast("Template dihapus", "Urungkan") { restoreTrashById(tid) }
    }
  }

  fun restoreTrashItem(item: TrashItem) {
    viewModelScope.launch {
      repository.restoreFromTrash(item)
      playSound(SoundKind.OK)
      showToast("Dipulihkan")
    }
  }

  private fun restoreTrashById(tid: String) {
    viewModelScope.launch {
      val item = uiState.value.trashItems.find { it.id == tid } ?: return@launch
      repository.restoreFromTrash(item)
      playSound(SoundKind.OK)
      showToast("Dipulihkan")
    }
  }

  fun deleteTrashPermanently(id: String) {
    viewModelScope.launch { repository.deleteTrashPermanently(id) }
  }

  fun emptyTrash() {
    viewModelScope.launch {
      repository.emptyTrash()
      showToast("Tempat sampah dikosongkan")
    }
  }

  // Themes
  fun selectTheme(themeId: AppThemeId) {
    onUserInteraction()
    viewModelScope.launch {
      prefsManager.setTheme(themeId.key)
      playSound(SoundKind.TAP)
    }
  }

  fun setAccentColor(hex: String) {
    onUserInteraction()
    viewModelScope.launch { prefsManager.setAccentHex(hex) }
  }

  // PIN & Biometric Security (Phase 1)
  fun lockNow() {
    onUserInteraction()
    if (uiState.value.prefs.hasPin) {
      lockApp()
    } else {
      showToast("Aktifkan PIN dulu di Pengaturan")
    }
  }

  private fun lockApp() {
    _isLocked.value = true
    _lockError.value = ""
    startLockCountdownIfNeeded()
  }

  private fun startLockCountdownIfNeeded() {
    viewModelScope.launch {
      while (_isLocked.value) {
        val until = prefsManager.getCurrent().pinLockedUntil
        val rem = ((until - System.currentTimeMillis() + 999L) / 1000L).toInt().coerceAtLeast(0)
        _lockRemainingSeconds.value = rem
        if (rem <= 0) break
        delay(1_000L)
      }
    }
  }

  fun unlockWithBiometric() {
    viewModelScope.launch {
      prefsManager.setPinLockout(0, 0L)
      _isLocked.value = false
      _lockError.value = ""
      _lockRemainingSeconds.value = 0
      lastInteractionMillis = System.currentTimeMillis()
      playSound(SoundKind.OK)
      val cur = prefsManager.getCurrent()
      if (!cur.tourDone && _tourStep.value < 0) {
        _tourStep.value = 0
      }
    }
  }

  fun tryUnlock(pin: String) {
    viewModelScope.launch {
      val curPrefs = prefsManager.getCurrent()
      if (System.currentTimeMillis() < curPrefs.pinLockedUntil) {
        startLockCountdownIfNeeded()
        return@launch
      }
      if (PinCrypto.verifyPin(pin, curPrefs.pinSalt, curPrefs.pinHash)) {
        prefsManager.setPinLockout(0, 0L)
        _isLocked.value = false
        _lockError.value = ""
        _lockRemainingSeconds.value = 0
        lastInteractionMillis = System.currentTimeMillis()
        playSound(SoundKind.OK)
        if (!curPrefs.tourDone && _tourStep.value < 0) {
          _tourStep.value = 0
        }
      } else {
        val nextFail = curPrefs.pinFailCount + 1
        val lockedUntil = if (nextFail >= 5) {
          val exp = (nextFail - 5).coerceAtMost(6)
          System.currentTimeMillis() + 30_000L * (1L shl exp)
        } else 0L
        prefsManager.setPinLockout(nextFail, lockedUntil)
        if (lockedUntil > System.currentTimeMillis()) {
          _lockError.value = ""
          startLockCountdownIfNeeded()
        } else {
          _lockError.value = "PIN salah. Sisa percobaan: ${5 - nextFail}"
        }
      }
    }
  }

  fun saveNewPin(currentPin: String, newPin: String, confirmPin: String): Boolean {
    val curPrefs = uiState.value.prefs
    if (curPrefs.hasPin && !PinCrypto.verifyPin(currentPin, curPrefs.pinSalt, curPrefs.pinHash)) {
      showToast("PIN saat ini salah")
      return false
    }
    if (!Regex("^\\d{4,6}$").matches(newPin)) {
      showToast("PIN harus 4 sampai 6 angka")
      return false
    }
    if (newPin != confirmPin) {
      showToast("Ulangi PIN tidak sama")
      return false
    }
    viewModelScope.launch {
      val secret = PinCrypto.createPin(newPin)
      prefsManager.setPin(secret.saltHex, secret.hashHex)
      playSound(SoundKind.OK)
      showToast("PIN disimpan")
    }
    return true
  }

  fun removePin(currentPin: String) {
    viewModelScope.launch {
      val curPrefs = prefsManager.getCurrent()
      if (!curPrefs.hasPin) {
        showToast("PIN belum aktif")
        return@launch
      }
      if (!PinCrypto.verifyPin(currentPin, curPrefs.pinSalt, curPrefs.pinHash)) {
        showToast("Isi PIN saat ini dengan benar")
        return@launch
      }
      prefsManager.clearPin()
      playSound(SoundKind.OK)
      showToast("PIN dihapus")
    }
  }

  fun setBiometricEnabled(enabled: Boolean) {
    viewModelScope.launch {
      val cur = prefsManager.getCurrent()
      if (enabled && !cur.hasPin) {
        showToast("Atur PIN dulu sebagai cadangan sebelum mengaktifkan sidik jari")
        return@launch
      }
      if (enabled && !biometricSupported) {
        showToast("Sidik jari / biometrik belum tersedia di perangkat ini")
        return@launch
      }
      prefsManager.setBiometricEnabled(enabled)
      playSound(SoundKind.OK)
      showToast(if (enabled) "Login sidik jari diaktifkan" else "Login sidik jari dimatikan")
    }
  }

  // Auto-backup & Share Sheet (Phase 1)
  fun setAutoBackupEnabled(enabled: Boolean) {
    viewModelScope.launch {
      prefsManager.setAutoBackupEnabled(enabled)
      if (enabled) {
        repository.maybeAutoBackup(force = true)
        _hasAutoBackup.value = repository.hasAutoBackupFile()
        showToast("Cadangan otomatis diaktifkan")
      } else {
        showToast("Cadangan otomatis dimatikan")
      }
    }
  }

  suspend fun buildShareBackupIntent(): Intent? = repository.buildShareBackupIntent()

  fun restoreFromAutoBackup() {
    viewModelScope.launch {
      val ok = repository.restoreAutoBackup()
      if (ok) {
        playSound(SoundKind.OK)
        showToast("Data dipulihkan dari cadangan otomatis")
      } else {
        showToast("Belum ada file cadangan otomatis")
      }
    }
  }

  // Reminders
  fun setReminderTime(time: String) {
    viewModelScope.launch {
      if (time.isBlank()) {
        showToast("Pilih jam dulu")
        return@launch
      }
      prefsManager.setReminderTime(time)
      playSound(SoundKind.OK)
      showToast("Pengingat harian diaktifkan pukul $time")
    }
  }

  fun disableReminder() {
    viewModelScope.launch {
      prefsManager.setReminderTime("")
      showToast("Pengingat harian dimatikan")
    }
  }

  fun testNotification() {
    NotificationHelper.notify(getApplication(), "Dompetku", "Notifikasi berfungsi")
    showToast("Dompetku: Notifikasi berfungsi")
  }

  // Backup / Export / Reset
  suspend fun generateCsv(): String = repository.exportCsv()
  suspend fun generateBackupJson(): String = repository.exportBackupJson()

  fun restoreFromJson(raw: String) {
    viewModelScope.launch {
      val ok = repository.restoreBackupJson(raw)
      if (ok) {
        repository.maybeAutoBackup()
        _hasAutoBackup.value = repository.hasAutoBackupFile()
        playSound(SoundKind.OK)
        showToast("Data dipulihkan")
      } else {
        showToast("File cadangan tidak valid")
      }
    }
  }

  fun resetAllTransactions(currentPin: String) {
    viewModelScope.launch {
      val curPrefs = prefsManager.getCurrent()
      if (curPrefs.hasPin && !PinCrypto.verifyPin(currentPin, curPrefs.pinSalt, curPrefs.pinHash)) {
        showToast("Isi PIN saat ini dengan benar untuk reset")
        return@launch
      }
      repository.resetAllTransactionsToTrash()
      playSound(SoundKind.DEL)
      showToast("Transaksi direset. Bisa dipulihkan dari tempat sampah.")
    }
  }

  fun exitApp() {
    _showMoreSheet.value = false
    _showGoodbye.value = true
  }

  fun reopenFromGoodbye() {
    _showGoodbye.value = false
    if (uiState.value.prefs.hasPin) {
      lockApp()
    }
  }

  // Phase 3: Onboarding Tour
  // 0 = Welcome, 1..9 = Spotlight steps, 10 = Finish card, -1 = Closed
  fun startTour() {
    _currentRoute.value = DompetkuRoute.HOME
    _showMoreSheet.value = false
    _tourStep.value = 1
    playSound(SoundKind.TAP)
  }

  fun replayTour() {
    onUserInteraction()
    _currentRoute.value = DompetkuRoute.HOME
    _showMoreSheet.value = false
    _tourStep.value = 0
    playSound(SoundKind.TAP)
    viewModelScope.launch {
      prefsManager.setTourDone(false)
    }
  }

  fun nextTourStep() {
    val cur = _tourStep.value
    val next = when {
      cur < 0 -> return
      cur >= 10 -> {
        finishTour()
        return
      }
      else -> cur + 1
    }
    syncRouteForTourStep(next)
    _tourStep.value = next
    playSound(SoundKind.TAP)
  }

  fun prevTourStep() {
    val cur = _tourStep.value
    if (cur <= 1) {
      _currentRoute.value = DompetkuRoute.HOME
      _tourStep.value = 0
      return
    }
    val prev = cur - 1
    syncRouteForTourStep(prev)
    _tourStep.value = prev
    playSound(SoundKind.TAP)
  }

  fun finishTour(navigateTo: DompetkuRoute = DompetkuRoute.HOME) {
    _tourStep.value = -1
    _currentRoute.value = navigateTo
    playSound(SoundKind.OK)
    viewModelScope.launch {
      prefsManager.setTourDone(true)
    }
  }

  private fun syncRouteForTourStep(step: Int) {
    val targetRoute = when (step) {
      1, 2, 3, 4 -> DompetkuRoute.HOME
      5 -> DompetkuRoute.DEBTS
      6 -> DompetkuRoute.SPLIT_BILL
      7 -> DompetkuRoute.BILLS
      8 -> DompetkuRoute.KURS_EMAS
      9 -> DompetkuRoute.SETTINGS
      else -> DompetkuRoute.HOME
    }
    _currentRoute.value = targetRoute
  }

  // Kurs & Emas
  fun loadKursEmas(forceRefresh: Boolean = true) {
    viewModelScope.launch {
      _kursEmasState.value = _kursEmasState.value.copy(isLoading = true, errorMessage = null)
      val result = marketRepository.fetchLatest(forceRefresh = forceRefresh)
      _kursEmasState.value = result
    }
  }

  fun categoryOf(tx: TransactionItem): CategoryItem {
    if (tx.type == TransactionType.TF) return CategoryItem("tf", "Transfer", "🔁")
    val list = if (tx.type == TransactionType.IN) INCOME_CATEGORIES else uiState.value.categories
    return list.find { it.id == tx.categoryId } ?: CategoryItem("other", "Lainnya", "📦")
  }

  fun showToast(message: String, undoLabel: String? = null, onUndo: (() -> Unit)? = null) {
    val toastId = System.currentTimeMillis()
    _toast.value = ToastBannerState(id = toastId, message = message, undoLabel = undoLabel, onUndo = onUndo)
    viewModelScope.launch {
      delay(if (onUndo != null) 6000L else 3500L)
      if (_toast.value?.id == toastId) {
        _toast.value = null
      }
    }
  }

  fun dismissToast() {
    _toast.value = null
  }

  private fun playSound(kind: SoundKind) {
    SoundEffects.play(kind, uiState.value.prefs.soundEnabled)
  }
}
