package com.example.data.repository

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.local.BillEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.DebtEntity
import com.example.data.local.DompetkuDao
import com.example.data.local.DompetkuDatabase
import com.example.data.local.GoalEntity
import com.example.data.local.PreferencesManager
import com.example.data.local.RecurringRuleEntity
import com.example.data.local.SplitBillEntity
import com.example.data.local.TemplateEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.TrashEntity
import com.example.data.local.WalletEntity
import com.example.data.model.BillItem
import com.example.data.model.CategoryItem
import com.example.data.model.DebtItem
import com.example.data.model.DebtType
import com.example.data.model.GoalItem
import com.example.data.model.INCOME_CATEGORIES
import com.example.data.model.RecurringRule
import com.example.data.model.SplitBillItem
import com.example.data.model.SplitMode
import com.example.data.model.SplitParticipant
import com.example.data.model.TransactionItem
import com.example.data.model.TransactionTemplate
import com.example.data.model.TransactionType
import com.example.data.model.TrashItem
import com.example.data.model.TrashKind
import com.example.data.model.WalletItem
import com.example.util.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar
import java.util.UUID

class DompetkuRepository(
  private val context: Context,
  private val dao: DompetkuDao,
  private val prefs: PreferencesManager,
) {
  val transactions: Flow<List<TransactionItem>> = dao.observeTransactions().map { list ->
    list.map { it.toDomain() }
  }

  val categories: Flow<List<CategoryItem>> = dao.observeCategories().map { list ->
    list.map { it.toDomain() }
  }

  val wallets: Flow<List<WalletItem>> = dao.observeWallets().map { list ->
    list.map { it.toDomain() }
  }

  val goals: Flow<List<GoalItem>> = dao.observeGoals().map { list ->
    list.map { it.toDomain() }
  }

  val recurringRules: Flow<List<RecurringRule>> = dao.observeRecurringRules().map { list ->
    list.map { it.toDomain() }
  }

  val templates: Flow<List<TransactionTemplate>> = dao.observeTemplates().map { list ->
    list.map { it.toDomain() }
  }

  val debts: Flow<List<DebtItem>> = dao.observeDebts().map { list ->
    list.map { it.toDomain() }
  }

  val bills: Flow<List<BillItem>> = dao.observeBills().map { list ->
    list.map { it.toDomain() }
  }

  val splitBills: Flow<List<SplitBillItem>> = dao.observeSplitBills().map { list ->
    list.map { it.toDomain() }
  }

  val trashItems: Flow<List<TrashItem>> = dao.observeTrash().map { list ->
    list.map { it.toDomain() }
  }

  suspend fun purgeExpiredTrash() {
    val thirtyDaysMillis = 30L * 24L * 60L * 60L * 1000L
    dao.purgeExpiredTrash(System.currentTimeMillis() - thirtyDaysMillis)
  }

  suspend fun processRecurringRules(): List<TransactionItem> {
    val curMonth = Formatters.currentMonthKey()
    val todayDay = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
    val created = mutableListOf<TransactionItem>()
    val rules = dao.getAllRecurringRules()
    for (rule in rules) {
      if (rule.lastProcessedMonth != curMonth && todayDay >= rule.day) {
        val txId = "t${System.currentTimeMillis()}_${rule.id}"
        val date = "$curMonth-${rule.day.toString().padStart(2, '0')}"
        val entity = TransactionEntity(
          id = txId,
          type = rule.type,
          categoryId = rule.categoryId,
          amount = rule.amount,
          note = rule.note,
          date = date,
          walletId = rule.walletId,
          toWalletId = "",
          receiptPath = null,
        )
        dao.upsertTransaction(entity)
        dao.upsertRecurringRule(rule.copy(lastProcessedMonth = curMonth))
        created.add(entity.toDomain())
      }
    }
    return created
  }

  suspend fun checkBillAlerts(): List<Pair<String, String>> {
    val curMonth = Formatters.currentMonthKey()
    val todayDay = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
    val alerts = mutableListOf<Pair<String, String>>()
    val allBills = dao.getAllBills()
    for (b in allBills) {
      if (b.lastPaidMonth == curMonth) continue
      val diff = b.dueDay - todayDay
      if (diff == 3 && b.notifiedH3Month != curMonth) {
        alerts.add("Tagihan H-3" to "${b.name} (${Formatters.formatRp(b.amount)}) jatuh tempo tgl ${b.dueDay}")
        dao.upsertBill(b.copy(notifiedH3Month = curMonth))
      } else if (diff == 1 && b.notifiedH1Month != curMonth) {
        alerts.add("Tagihan H-1" to "${b.name} (${Formatters.formatRp(b.amount)}) jatuh tempo besok!")
        dao.upsertBill(b.copy(notifiedH1Month = curMonth))
      }
    }
    return alerts
  }

  suspend fun checkDebtAlerts(): List<Pair<String, String>> {
    val todayStr = Formatters.today()
    val alerts = mutableListOf<Pair<String, String>>()
    val allDebts = dao.getAllDebts()
    for (d in allDebts) {
      if (!d.reminderEnabled || d.paidAmount >= d.totalAmount || d.dueDate.isBlank()) continue
      if (d.dueDate <= todayStr && d.lastRemindedDate != todayStr) {
        val rem = (d.totalAmount - d.paidAmount).coerceAtLeast(0.0)
        val prefix = if (d.type == DebtType.UTANG.key) "Pengingat Utang" else "Pengingat Piutang"
        alerts.add(prefix to "${d.personName} (${d.title}): sisa ${Formatters.formatRp(rem)}")
        dao.upsertDebt(d.copy(lastRemindedDate = todayStr))
      }
    }
    return alerts
  }

  suspend fun saveTransaction(tx: TransactionItem) {
    dao.upsertTransaction(tx.toEntity())
    maybeAutoBackup()
  }

  suspend fun addRecurringRule(rule: RecurringRule, processedMonth: String) {
    dao.upsertRecurringRule(rule.toEntity(processedMonth))
    maybeAutoBackup()
  }

  suspend fun saveCategory(cat: CategoryItem, sortOrder: Int = 99) {
    dao.upsertCategory(cat.toEntity(sortOrder))
    maybeAutoBackup()
  }

  suspend fun saveWallet(wallet: WalletItem, sortOrder: Int = 99) {
    dao.upsertWallet(wallet.toEntity(sortOrder))
    maybeAutoBackup()
  }

  suspend fun saveGoal(goal: GoalItem) {
    dao.upsertGoal(goal.toEntity())
    maybeAutoBackup()
  }

  suspend fun saveTemplate(tpl: TransactionTemplate) {
    dao.upsertTemplate(tpl.toEntity())
    maybeAutoBackup()
  }

  suspend fun saveDebt(debt: DebtItem) {
    dao.upsertDebt(debt.toEntity())
    maybeAutoBackup()
  }

  suspend fun saveBill(bill: BillItem) {
    dao.upsertBill(bill.toEntity())
    maybeAutoBackup()
  }

  suspend fun saveSplitBill(split: SplitBillItem) {
    dao.upsertSplitBill(split.toEntity())
    maybeAutoBackup()
  }

  suspend fun moveTransactionToTrash(tx: TransactionItem, catName: String): String {
    val payload = tx.toJson().toString()
    val label = "Transaksi: ${tx.note.ifBlank { catName }} ${Formatters.formatRp(tx.amount)}"
    val tid = "x${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
    dao.upsertTrash(TrashEntity(tid, TrashKind.TX.key, payload, label, System.currentTimeMillis()))
    dao.deleteTransaction(tx.id)
    maybeAutoBackup()
    return tid
  }

  suspend fun moveCategoryToTrash(cat: CategoryItem): String {
    val payload = cat.toJson().toString()
    val label = "Kategori: ${cat.name}"
    val tid = "x${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
    dao.upsertTrash(TrashEntity(tid, TrashKind.CAT.key, payload, label, System.currentTimeMillis()))
    dao.deleteCategory(cat.id)
    maybeAutoBackup()
    return tid
  }

  suspend fun moveGoalToTrash(goal: GoalItem): String {
    val payload = goal.toJson().toString()
    val label = "Target: ${goal.name} ${Formatters.formatRp(goal.target)}"
    val tid = "x${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
    dao.upsertTrash(TrashEntity(tid, TrashKind.GOAL.key, payload, label, System.currentTimeMillis()))
    dao.deleteGoal(goal.id)
    maybeAutoBackup()
    return tid
  }

  suspend fun moveRecurringToTrash(rule: RecurringRule): String {
    val payload = rule.toJson().toString()
    val label = "Berulang: ${rule.note.ifBlank { "Transaksi" }} ${Formatters.formatRp(rule.amount)}"
    val tid = "x${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
    dao.upsertTrash(TrashEntity(tid, TrashKind.REC.key, payload, label, System.currentTimeMillis()))
    dao.deleteRecurringRule(rule.id)
    maybeAutoBackup()
    return tid
  }

  suspend fun moveWalletToTrash(wallet: WalletItem): String {
    val payload = wallet.toJson().toString()
    val label = "Dompet: ${wallet.name}"
    val tid = "x${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
    dao.upsertTrash(TrashEntity(tid, TrashKind.WALLET.key, payload, label, System.currentTimeMillis()))
    dao.deleteWallet(wallet.id)
    maybeAutoBackup()
    return tid
  }

  suspend fun moveTemplateToTrash(tpl: TransactionTemplate): String {
    val payload = tpl.toJson().toString()
    val label = "Template: ${tpl.name} ${Formatters.formatRp(tpl.amount)}"
    val tid = "x${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
    dao.upsertTrash(TrashEntity(tid, TrashKind.TPL.key, payload, label, System.currentTimeMillis()))
    dao.deleteTemplate(tpl.id)
    maybeAutoBackup()
    return tid
  }

  suspend fun moveDebtToTrash(debt: DebtItem): String {
    val payload = debt.toJson().toString()
    val label = "${debt.type.label}: ${debt.personName} ${Formatters.formatRp(debt.totalAmount)}"
    val tid = "x${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
    dao.upsertTrash(TrashEntity(tid, TrashKind.DEBT.key, payload, label, System.currentTimeMillis()))
    dao.deleteDebt(debt.id)
    maybeAutoBackup()
    return tid
  }

  suspend fun moveBillToTrash(bill: BillItem): String {
    val payload = bill.toJson().toString()
    val label = "Tagihan: ${bill.name} ${Formatters.formatRp(bill.amount)}"
    val tid = "x${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
    dao.upsertTrash(TrashEntity(tid, TrashKind.BILL.key, payload, label, System.currentTimeMillis()))
    dao.deleteBill(bill.id)
    maybeAutoBackup()
    return tid
  }

  suspend fun moveSplitBillToTrash(split: SplitBillItem): String {
    val payload = split.toJson().toString()
    val label = "Patungan: ${split.title} ${Formatters.formatRp(split.totalAmount)}"
    val tid = "x${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
    dao.upsertTrash(TrashEntity(tid, TrashKind.SPLIT.key, payload, label, System.currentTimeMillis()))
    dao.deleteSplitBill(split.id)
    maybeAutoBackup()
    return tid
  }

  suspend fun restoreFromTrash(trashItem: TrashItem) {
    val obj = JSONObject(trashItem.payloadJson)
    when (trashItem.kind) {
      TrashKind.TX -> dao.upsertTransaction(txFromJson(obj).toEntity())
      TrashKind.CAT -> dao.upsertCategory(catFromJson(obj).toEntity())
      TrashKind.GOAL -> dao.upsertGoal(goalFromJson(obj).toEntity())
      TrashKind.REC -> dao.upsertRecurringRule(recFromJson(obj).toEntity(obj.optString("lastProcessedMonth", "")))
      TrashKind.WALLET -> dao.upsertWallet(walletFromJson(obj).toEntity())
      TrashKind.TPL -> dao.upsertTemplate(tplFromJson(obj).toEntity())
      TrashKind.DEBT -> dao.upsertDebt(debtFromJson(obj).toEntity())
      TrashKind.BILL -> dao.upsertBill(billFromJson(obj).toEntity())
      TrashKind.SPLIT -> dao.upsertSplitBill(splitFromJson(obj).toEntity())
    }
    dao.deleteTrash(trashItem.id)
    maybeAutoBackup()
  }

  suspend fun deleteTrashPermanently(trashId: String) {
    dao.deleteTrash(trashId)
  }

  suspend fun emptyTrash() {
    dao.clearTrash()
  }

  suspend fun undoQuickTransaction(txId: String) {
    dao.deleteTransaction(txId)
    maybeAutoBackup()
  }

  suspend fun resetAllTransactionsToTrash() {
    val allTx = dao.getAllTransactions()
    val now = System.currentTimeMillis()
    val trashed = allTx.mapIndexed { idx, t ->
      val dom = t.toDomain()
      TrashEntity(
        id = "x${now}_rst_$idx",
        kind = TrashKind.TX.key,
        payloadJson = dom.toJson().toString(),
        displayLabel = "Transaksi: ${dom.note.ifBlank { dom.categoryId }} ${Formatters.formatRp(dom.amount)}",
        deletedAtMillis = now,
      )
    }
    if (trashed.isNotEmpty()) dao.upsertTrashList(trashed)
    dao.clearTransactions()
    dao.getAllCategories().forEach { dao.upsertCategory(it.copy(budget = 0.0)) }
    dao.clearGoals()
    dao.clearRecurringRules()
    maybeAutoBackup()
  }

  suspend fun copyReceiptImageToInternal(uri: Uri): String? = withContext(Dispatchers.IO) {
    try {
      val dir = File(context.filesDir, "receipts").apply { mkdirs() }
      val outFile = File(dir, "rcp_${System.currentTimeMillis()}.jpg")
      context.contentResolver.openInputStream(uri)?.use { input ->
        FileOutputStream(outFile).use { output ->
          input.copyTo(output)
        }
      }
      outFile.absolutePath
    } catch (_: Exception) {
      null
    }
  }

  suspend fun exportCsv(): String = withContext(Dispatchers.IO) {
    val txs = dao.getAllTransactions().sortedBy { it.date }
    val cats = dao.getAllCategories().associateBy { it.id }
    val wallets = dao.getAllWallets().associateBy { it.id }
    val sb = StringBuilder("Tanggal,Jenis,Kategori,Dompet,Jumlah,Catatan\n")
    txs.forEach { t ->
      val catName = when (t.type) {
        "tf" -> "Transfer"
        "in" -> INCOME_CATEGORIES.find { it.id == t.categoryId }?.name ?: "Lainnya"
        else -> cats[t.categoryId]?.name ?: "Lainnya"
      }
      val wName = wallets[t.walletId]?.name ?: ""
      val escapedNote = t.note.replace("\"", "\"\"")
      sb.append("${t.date},${t.type},$catName,$wName,${t.amount.toLong()},\"$escapedNote\"\n")
    }
    sb.toString()
  }

  suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
    val curPrefs = prefs.getCurrent()
    val cats = dao.getAllCategories()
    val budJson = JSONObject()
    cats.filter { it.budget > 0 }.forEach { budJson.put(it.id, it.budget) }

    JSONObject().apply {
      put("version", 2)
      put("tx", JSONArray().apply {
        dao.getAllTransactions().forEach { put(it.toDomain().toJson()) }
      })
      put("cats", JSONArray().apply {
        cats.forEach { put(it.toDomain().toJson()) }
      })
      put("wallets", JSONArray().apply {
        dao.getAllWallets().forEach { put(it.toDomain().toJson()) }
      })
      put("bud", budJson)
      put("goals", JSONArray().apply {
        dao.getAllGoals().forEach { put(it.toDomain().toJson()) }
      })
      put("rec", JSONArray().apply {
        dao.getAllRecurringRules().forEach { put(it.toDomain().toJson()) }
      })
      put("tpl", JSONArray().apply {
        dao.getAllTemplates().forEach { put(it.toDomain().toJson()) }
      })
      put("debts", JSONArray().apply {
        dao.getAllDebts().forEach { put(it.toDomain().toJson()) }
      })
      put("bills", JSONArray().apply {
        dao.getAllBills().forEach { put(it.toDomain().toJson()) }
      })
      put("splits", JSONArray().apply {
        dao.getAllSplitBills().forEach { put(it.toDomain().toJson()) }
      })
      put("theme", curPrefs.themeKey)
      put("acc", curPrefs.accentHex)
      put("hide", curPrefs.hideBalance)
      put("snd", curPrefs.soundEnabled)
      if (curPrefs.reminderTime.isNotEmpty()) put("rem", curPrefs.reminderTime)
    }.toString(2)
  }

  // Phase 1: Automatic local JSON snapshot + Share Sheet file creation
  suspend fun maybeAutoBackup(force: Boolean = false) = withContext(Dispatchers.IO) {
    try {
      val cur = prefs.getCurrent()
      if (!force && !cur.autoBackupEnabled) return@withContext
      val dir = File(context.filesDir, "backups").apply { mkdirs() }
      val file = File(dir, AUTO_BACKUP_FILENAME)
      file.writeText(exportBackupJson())
      prefs.setLastAutoBackupAt(System.currentTimeMillis())
    } catch (_: Exception) {
    }
  }

  fun hasAutoBackupFile(): Boolean {
    val file = File(File(context.filesDir, "backups"), AUTO_BACKUP_FILENAME)
    return file.exists() && file.length() > 0L
  }

  suspend fun restoreAutoBackup(): Boolean = withContext(Dispatchers.IO) {
    val file = File(File(context.filesDir, "backups"), AUTO_BACKUP_FILENAME)
    if (!file.exists()) return@withContext false
    restoreBackupJson(file.readText())
  }

  suspend fun buildShareBackupIntent(): Intent? = withContext(Dispatchers.IO) {
    try {
      val dir = File(context.filesDir, "backups").apply { mkdirs() }
      val file = File(dir, "dompetku-cadangan.json")
      file.writeText(exportBackupJson())
      val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file,
      )
      val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "application/json"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "Cadangan Data Dompetku")
        putExtra(Intent.EXTRA_TEXT, "File cadangan JSON aplikasi pencatat keuangan Dompetku.")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
      Intent.createChooser(sendIntent, "Simpan ke Google Drive / Bagikan Cadangan")
    } catch (_: Exception) {
      null
    }
  }

  suspend fun restoreBackupJson(rawJson: String): Boolean = withContext(Dispatchers.IO) {
    try {
      val root = JSONObject(rawJson)
      val txArr = root.optJSONArray("tx") ?: return@withContext false

      val txs = buildList {
        for (i in 0 until txArr.length()) {
          add(txFromJson(txArr.getJSONObject(i)).toEntity())
        }
      }

      val budObj = root.optJSONObject("bud")
      val catsArr = root.optJSONArray("cats")
      val cats = if (catsArr != null) {
        buildList {
          for (i in 0 until catsArr.length()) {
            val c = catFromJson(catsArr.getJSONObject(i))
            val budget = if (c.budget > 0) c.budget else (budObj?.optDouble(c.id, 0.0) ?: 0.0)
            add(c.copy(budget = budget).toEntity(i))
          }
        }
      } else DompetkuDatabase.defaultCategories()

      val walletsArr = root.optJSONArray("wallets")
      val wallets = if (walletsArr != null) {
        buildList {
          for (i in 0 until walletsArr.length()) {
            add(walletFromJson(walletsArr.getJSONObject(i)).toEntity(i))
          }
        }
      } else emptyList()

      val goalsArr = root.optJSONArray("goals")
      val goals = if (goalsArr != null) {
        buildList {
          for (i in 0 until goalsArr.length()) {
            add(goalFromJson(goalsArr.getJSONObject(i)).toEntity())
          }
        }
      } else emptyList()

      val recArr = root.optJSONArray("rec")
      val recs = if (recArr != null) {
        buildList {
          for (i in 0 until recArr.length()) {
            add(recFromJson(recArr.getJSONObject(i)).toEntity(""))
          }
        }
      } else emptyList()

      val tplArr = root.optJSONArray("tpl")
      val tpls = if (tplArr != null) {
        buildList {
          for (i in 0 until tplArr.length()) {
            add(tplFromJson(tplArr.getJSONObject(i)).toEntity())
          }
        }
      } else emptyList()

      // Backward-compatible migration for v2 fields
      val debtsArr = root.optJSONArray("debts")
      val debts = if (debtsArr != null) {
        buildList {
          for (i in 0 until debtsArr.length()) {
            add(debtFromJson(debtsArr.getJSONObject(i)).toEntity())
          }
        }
      } else emptyList()

      val billsArr = root.optJSONArray("bills")
      val bills = if (billsArr != null) {
        buildList {
          for (i in 0 until billsArr.length()) {
            add(billFromJson(billsArr.getJSONObject(i)).toEntity())
          }
        }
      } else emptyList()

      val splitsArr = root.optJSONArray("splits")
      val splits = if (splitsArr != null) {
        buildList {
          for (i in 0 until splitsArr.length()) {
            add(splitFromJson(splitsArr.getJSONObject(i)).toEntity())
          }
        }
      } else emptyList()

      dao.clearTransactions()
      dao.upsertTransactions(txs)
      dao.clearCategories()
      dao.upsertCategories(cats)
      dao.clearWallets()
      dao.upsertWallets(wallets)
      dao.clearGoals()
      dao.upsertGoals(goals)
      dao.clearRecurringRules()
      dao.upsertRecurringRules(recs)
      dao.clearTemplates()
      dao.upsertTemplates(tpls)
      dao.clearDebts()
      dao.upsertDebts(debts)
      dao.clearBills()
      dao.upsertBills(bills)
      dao.clearSplitBills()
      dao.upsertSplitBills(splits)

      root.optString("theme", "").takeIf { it.isNotEmpty() }?.let { prefs.setTheme(it) }
      prefs.setAccentHex(root.optString("acc", ""))
      if (root.has("hide")) prefs.setHideBalance(root.optBoolean("hide", false))
      if (root.has("snd")) prefs.setSoundEnabled(root.optBoolean("snd", true))
      if (root.has("rem")) prefs.setReminderTime(root.optString("rem", ""))
      true
    } catch (_: Exception) {
      false
    }
  }

  // Entity <-> Domain Mappers
  private fun TransactionEntity.toDomain() = TransactionItem(
    id = id,
    type = TransactionType.fromKey(type),
    categoryId = categoryId,
    amount = amount,
    note = note,
    date = date,
    walletId = walletId,
    toWalletId = toWalletId,
    receiptPath = receiptPath,
  )

  private fun TransactionItem.toEntity() = TransactionEntity(
    id = id,
    type = type.key,
    categoryId = categoryId,
    amount = amount,
    note = note,
    date = date,
    walletId = walletId,
    toWalletId = toWalletId,
    receiptPath = receiptPath,
  )

  private fun CategoryEntity.toDomain() = CategoryItem(id = id, name = name, icon = icon, budget = budget)
  private fun CategoryItem.toEntity(sortOrder: Int = 99) =
    CategoryEntity(id = id, name = name, icon = icon, budget = budget, sortOrder = sortOrder)

  private fun WalletEntity.toDomain() = WalletItem(id = id, name = name, icon = icon)
  private fun WalletItem.toEntity(sortOrder: Int = 99) =
    WalletEntity(id = id, name = name, icon = icon, sortOrder = sortOrder)

  private fun GoalEntity.toDomain() = GoalItem(id = id, name = name, target = target, saved = saved)
  private fun GoalItem.toEntity() = GoalEntity(id = id, name = name, target = target, saved = saved)

  private fun RecurringRuleEntity.toDomain() = RecurringRule(
    id = id,
    type = TransactionType.fromKey(type),
    categoryId = categoryId,
    amount = amount,
    note = note,
    day = day,
    walletId = walletId,
  )

  private fun RecurringRule.toEntity(lastProcessedMonth: String) = RecurringRuleEntity(
    id = id,
    type = type.key,
    categoryId = categoryId,
    amount = amount,
    note = note,
    day = day,
    walletId = walletId,
    lastProcessedMonth = lastProcessedMonth,
  )

  private fun TemplateEntity.toDomain() = TransactionTemplate(
    id = id,
    name = name,
    icon = icon,
    type = TransactionType.fromKey(type),
    categoryId = categoryId,
    amount = amount,
    walletId = walletId,
  )

  private fun TransactionTemplate.toEntity() = TemplateEntity(
    id = id,
    name = name,
    icon = icon,
    type = type.key,
    categoryId = categoryId,
    amount = amount,
    walletId = walletId,
  )

  private fun DebtEntity.toDomain() = DebtItem(
    id = id,
    type = DebtType.fromKey(type),
    personName = personName,
    title = title,
    totalAmount = totalAmount,
    paidAmount = paidAmount,
    dueDate = dueDate,
    reminderEnabled = reminderEnabled,
    createdAt = createdAt,
    lastRemindedDate = lastRemindedDate,
  )

  private fun DebtItem.toEntity() = DebtEntity(
    id = id,
    type = type.key,
    personName = personName,
    title = title,
    totalAmount = totalAmount,
    paidAmount = paidAmount,
    dueDate = dueDate,
    reminderEnabled = reminderEnabled,
    createdAt = createdAt,
    lastRemindedDate = lastRemindedDate,
  )

  private fun BillEntity.toDomain() = BillItem(
    id = id,
    name = name,
    amount = amount,
    dueDay = dueDay,
    categoryId = categoryId,
    walletId = walletId,
    lastPaidMonth = lastPaidMonth,
    notifiedH3Month = notifiedH3Month,
    notifiedH1Month = notifiedH1Month,
  )

  private fun BillItem.toEntity() = BillEntity(
    id = id,
    name = name,
    amount = amount,
    dueDay = dueDay,
    categoryId = categoryId,
    walletId = walletId,
    lastPaidMonth = lastPaidMonth,
    notifiedH3Month = notifiedH3Month,
    notifiedH1Month = notifiedH1Month,
  )

  private fun SplitBillEntity.toDomain(): SplitBillItem {
    val arr = try { JSONArray(participantsJson) } catch (_: Exception) { JSONArray() }
    val list = buildList {
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        add(
          SplitParticipant(
            name = o.optString("name", "Teman"),
            amount = o.optDouble("amount", 0.0),
            isMe = o.optBoolean("isMe", false),
            settled = o.optBoolean("settled", false),
            linkedDebtId = o.optString("linkedDebtId", "").takeIf { it.isNotEmpty() },
          )
        )
      }
    }
    return SplitBillItem(
      id = id,
      title = title,
      totalAmount = totalAmount,
      mode = SplitMode.fromKey(mode),
      date = date,
      participants = list,
    )
  }

  private fun SplitBillItem.toEntity(): SplitBillEntity {
    val arr = JSONArray()
    participants.forEach { p ->
      arr.put(
        JSONObject().apply {
          put("name", p.name)
          put("amount", p.amount)
          put("isMe", p.isMe)
          put("settled", p.settled)
          p.linkedDebtId?.let { put("linkedDebtId", it) }
        }
      )
    }
    return SplitBillEntity(
      id = id,
      title = title,
      totalAmount = totalAmount,
      mode = mode.key,
      date = date,
      participantsJson = arr.toString(),
    )
  }

  private fun TrashEntity.toDomain() = TrashItem(
    id = id,
    kind = TrashKind.fromKey(kind),
    payloadJson = payloadJson,
    displayLabel = displayLabel,
    deletedAtMillis = deletedAtMillis,
  )

  // JSON Serialization
  private fun TransactionItem.toJson() = JSONObject().apply {
    put("id", id)
    put("type", type.key)
    put("cat", categoryId)
    put("amt", amount)
    put("note", note)
    put("date", date)
    put("w", walletId)
    put("w2", toWalletId)
    receiptPath?.let { put("img", it) }
  }

  private fun txFromJson(o: JSONObject) = TransactionItem(
    id = o.optString("id", "t${System.currentTimeMillis()}"),
    type = TransactionType.fromKey(o.optString("type", "out")),
    categoryId = o.optString("cat", o.optString("categoryId", "")),
    amount = o.optDouble("amt", o.optDouble("amount", 0.0)),
    note = o.optString("note", ""),
    date = o.optString("date", Formatters.today()),
    walletId = o.optString("w", o.optString("walletId", "")),
    toWalletId = o.optString("w2", o.optString("toWalletId", "")),
    receiptPath = o.optString("img", "").takeIf { it.isNotEmpty() },
  )

  private fun CategoryItem.toJson() = JSONObject().apply {
    put("id", id)
    put("name", name)
    put("icon", icon)
    put("budget", budget)
  }

  private fun catFromJson(o: JSONObject) = CategoryItem(
    id = o.optString("id", "c${System.currentTimeMillis()}"),
    name = o.optString("name", "Kategori"),
    icon = o.optString("icon", "📦"),
    budget = o.optDouble("budget", 0.0),
  )

  private fun WalletItem.toJson() = JSONObject().apply {
    put("id", id)
    put("name", name)
    put("icon", icon)
  }

  private fun walletFromJson(o: JSONObject) = WalletItem(
    id = o.optString("id", "w${System.currentTimeMillis()}"),
    name = o.optString("name", "Dompet"),
    icon = o.optString("icon", "👛"),
  )

  private fun GoalItem.toJson() = JSONObject().apply {
    put("id", id)
    put("name", name)
    put("target", target)
    put("saved", saved)
  }

  private fun goalFromJson(o: JSONObject) = GoalItem(
    id = o.optString("id", "g${System.currentTimeMillis()}"),
    name = o.optString("name", "Target"),
    target = o.optDouble("target", 0.0),
    saved = o.optDouble("saved", 0.0),
  )

  private fun RecurringRule.toJson() = JSONObject().apply {
    put("id", id)
    put("type", type.key)
    put("cat", categoryId)
    put("amt", amount)
    put("note", note)
    put("day", day)
    put("w", walletId)
  }

  private fun recFromJson(o: JSONObject) = RecurringRule(
    id = o.optString("id", "r${System.currentTimeMillis()}"),
    type = TransactionType.fromKey(o.optString("type", "out")),
    categoryId = o.optString("cat", o.optString("categoryId", "")),
    amount = o.optDouble("amt", o.optDouble("amount", 0.0)),
    note = o.optString("note", ""),
    day = o.optInt("day", 1).coerceIn(1, 28),
    walletId = o.optString("w", o.optString("walletId", "")),
  )

  private fun TransactionTemplate.toJson() = JSONObject().apply {
    put("id", id)
    put("name", name)
    put("icon", icon)
    put("type", type.key)
    put("cat", categoryId)
    put("amt", amount)
    put("w", walletId)
  }

  private fun tplFromJson(o: JSONObject) = TransactionTemplate(
    id = o.optString("id", "p${System.currentTimeMillis()}"),
    name = o.optString("name", "Template"),
    icon = o.optString("icon", "📦"),
    type = TransactionType.fromKey(o.optString("type", "out")),
    categoryId = o.optString("cat", o.optString("categoryId", "")),
    amount = o.optDouble("amt", o.optDouble("amount", 0.0)),
    walletId = o.optString("w", o.optString("walletId", "")),
  )

  private fun DebtItem.toJson() = JSONObject().apply {
    put("id", id)
    put("type", type.key)
    put("personName", personName)
    put("title", title)
    put("totalAmount", totalAmount)
    put("paidAmount", paidAmount)
    put("dueDate", dueDate)
    put("reminderEnabled", reminderEnabled)
    put("createdAt", createdAt)
    put("lastRemindedDate", lastRemindedDate)
  }

  private fun debtFromJson(o: JSONObject) = DebtItem(
    id = o.optString("id", "d${System.currentTimeMillis()}"),
    type = DebtType.fromKey(o.optString("type", "utang")),
    personName = o.optString("personName", "Teman"),
    title = o.optString("title", ""),
    totalAmount = o.optDouble("totalAmount", 0.0),
    paidAmount = o.optDouble("paidAmount", 0.0),
    dueDate = o.optString("dueDate", ""),
    reminderEnabled = o.optBoolean("reminderEnabled", true),
    createdAt = o.optString("createdAt", Formatters.today()),
    lastRemindedDate = o.optString("lastRemindedDate", ""),
  )

  private fun BillItem.toJson() = JSONObject().apply {
    put("id", id)
    put("name", name)
    put("amount", amount)
    put("dueDay", dueDay)
    put("categoryId", categoryId)
    put("walletId", walletId)
    put("lastPaidMonth", lastPaidMonth)
    put("notifiedH3Month", notifiedH3Month)
    put("notifiedH1Month", notifiedH1Month)
  }

  private fun billFromJson(o: JSONObject) = BillItem(
    id = o.optString("id", "b${System.currentTimeMillis()}"),
    name = o.optString("name", "Tagihan"),
    amount = o.optDouble("amount", 0.0),
    dueDay = o.optInt("dueDay", 1).coerceIn(1, 28),
    categoryId = o.optString("categoryId", "c4"),
    walletId = o.optString("walletId", ""),
    lastPaidMonth = o.optString("lastPaidMonth", ""),
    notifiedH3Month = o.optString("notifiedH3Month", ""),
    notifiedH1Month = o.optString("notifiedH1Month", ""),
  )

  private fun SplitBillItem.toJson() = JSONObject().apply {
    put("id", id)
    put("title", title)
    put("totalAmount", totalAmount)
    put("mode", mode.key)
    put("date", date)
    val arr = JSONArray()
    participants.forEach { p ->
      arr.put(
        JSONObject().apply {
          put("name", p.name)
          put("amount", p.amount)
          put("isMe", p.isMe)
          put("settled", p.settled)
          p.linkedDebtId?.let { put("linkedDebtId", it) }
        }
      )
    }
    put("participants", arr)
  }

  private fun splitFromJson(o: JSONObject): SplitBillItem {
    val arr = o.optJSONArray("participants") ?: JSONArray()
    val list = buildList {
      for (i in 0 until arr.length()) {
        val p = arr.getJSONObject(i)
        add(
          SplitParticipant(
            name = p.optString("name", "Teman"),
            amount = p.optDouble("amount", 0.0),
            isMe = p.optBoolean("isMe", false),
            settled = p.optBoolean("settled", false),
            linkedDebtId = p.optString("linkedDebtId", "").takeIf { it.isNotEmpty() },
          )
        )
      }
    }
    return SplitBillItem(
      id = o.optString("id", "sp${System.currentTimeMillis()}"),
      title = o.optString("title", "Patungan"),
      totalAmount = o.optDouble("totalAmount", 0.0),
      mode = SplitMode.fromKey(o.optString("mode", "equal")),
      date = o.optString("date", Formatters.today()),
      participants = list,
    )
  }

  companion object {
    const val AUTO_BACKUP_FILENAME = "dompetku-auto-backup.json"
  }
}
