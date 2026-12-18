package com.example.data.model

enum class TransactionType(val key: String, val label: String) {
  OUT("out", "Pengeluaran"),
  IN("in", "Pemasukan"),
  TF("tf", "Transfer");

  companion object {
    fun fromKey(key: String): TransactionType =
      entries.firstOrNull { it.key == key } ?: OUT
  }
}

data class CategoryItem(
  val id: String,
  val name: String,
  val icon: String,
  val budget: Double = 0.0,
)

val INCOME_CATEGORIES = listOf(
  CategoryItem(id = "gaji", name = "Gaji Bulanan", icon = "💼"),
  CategoryItem(id = "side", name = "Sampingan", icon = "🛠️"),
)

data class WalletItem(
  val id: String,
  val name: String,
  val icon: String,
)

data class TransactionItem(
  val id: String,
  val type: TransactionType,
  val categoryId: String,
  val amount: Double,
  val note: String,
  val date: String, // yyyy-MM-dd
  val walletId: String = "",
  val toWalletId: String = "",
  val receiptPath: String? = null,
)

data class GoalItem(
  val id: String,
  val name: String,
  val target: Double,
  val saved: Double,
)

data class RecurringRule(
  val id: String,
  val type: TransactionType,
  val categoryId: String,
  val amount: Double,
  val note: String,
  val day: Int,
  val walletId: String = "",
)

data class TransactionTemplate(
  val id: String,
  val name: String,
  val icon: String,
  val type: TransactionType,
  val categoryId: String,
  val amount: Double,
  val walletId: String = "",
)

enum class DebtType(val key: String, val label: String) {
  UTANG("utang", "Utang"),
  PIUTANG("piutang", "Piutang");

  companion object {
    fun fromKey(key: String): DebtType =
      entries.firstOrNull { it.key == key } ?: UTANG
  }
}

enum class DebtStatus(val label: String) {
  BELUM_LUNAS("Belum Lunas"),
  CICILAN("Cicilan"),
  LUNAS("Lunas"),
}

data class DebtItem(
  val id: String,
  val type: DebtType,
  val personName: String,
  val title: String,
  val totalAmount: Double,
  val paidAmount: Double = 0.0,
  val dueDate: String = "",
  val reminderEnabled: Boolean = true,
  val createdAt: String = "",
  val lastRemindedDate: String = "",
) {
  val remainingAmount: Double get() = (totalAmount - paidAmount).coerceAtLeast(0.0)
  val status: DebtStatus
    get() = when {
      paidAmount >= totalAmount && totalAmount > 0.0 -> DebtStatus.LUNAS
      paidAmount > 0.0 -> DebtStatus.CICILAN
      else -> DebtStatus.BELUM_LUNAS
    }
}

data class BillItem(
  val id: String,
  val name: String,
  val amount: Double,
  val dueDay: Int, // 1..28
  val categoryId: String = "c4",
  val walletId: String = "",
  val lastPaidMonth: String = "",
  val notifiedH3Month: String = "",
  val notifiedH1Month: String = "",
)

enum class SplitMode(val key: String, val label: String) {
  EQUAL("equal", "Bagi Rata"),
  BY_ITEM("item", "Per Item");

  companion object {
    fun fromKey(key: String): SplitMode =
      entries.firstOrNull { it.key == key } ?: EQUAL
  }
}

data class SplitParticipant(
  val name: String,
  val amount: Double,
  val isMe: Boolean = false,
  val settled: Boolean = false,
  val linkedDebtId: String? = null,
)

data class SplitBillItem(
  val id: String,
  val title: String,
  val totalAmount: Double,
  val mode: SplitMode,
  val date: String,
  val participants: List<SplitParticipant>,
)

enum class TrashKind(val key: String, val label: String) {
  TX("tx", "Transaksi"),
  CAT("cat", "Kategori"),
  GOAL("goal", "Target"),
  REC("rec", "Berulang"),
  WALLET("wallet", "Dompet"),
  TPL("tpl", "Template"),
  DEBT("debt", "Utang/Piutang"),
  BILL("bill", "Tagihan"),
  SPLIT("split", "Patungan");

  companion object {
    fun fromKey(key: String): TrashKind =
      entries.firstOrNull { it.key == key } ?: TX
  }
}

data class TrashItem(
  val id: String,
  val kind: TrashKind,
  val payloadJson: String,
  val displayLabel: String,
  val deletedAtMillis: Long,
)

enum class AppThemeId(
  val key: String,
  val title: String,
  val subtitle: String,
) {
  IOS("ios", "iPhone (iOS)", "Bersih, font sistem, tab bar rata"),
  WIN7("win7", "Windows 7 Aero", "Kaca biru, jendela, taskbar"),
  PASTEL("pastel", "Pastel Cerah", "Ungu lembut, ramah dan segar"),
  AUTO("auto", "Otomatis", "Terang atau gelap mengikuti HP"),
  GLASS("glass", "Glassmorphism", "Kaca buram di atas gradasi warna"),
  CLAY("clay", "Claymorphism", "Lembut, timbul seperti tanah liat"),
  BENTO("bento", "Bento Grid", "Gelap, rapi, aksen hijau lemon"),
  AURORA("aurora", "Gradient Aurora", "Cahaya utara di langit malam");

  companion object {
    fun fromKey(key: String): AppThemeId =
      entries.firstOrNull { it.key == key } ?: PASTEL
  }
}

enum class DompetkuRoute(val route: String, val title: String) {
  HOME("home", "Beranda"),
  HISTORY("hist", "Riwayat"),
  RECAP("rec", "Rekap"),
  DEBTS("debts", "Utang & Piutang"),
  BILLS("bills", "Tagihan Rutin"),
  SPLIT_BILL("split", "Patungan"),
  KURS_EMAS("kurs", "Kurs & Emas"),
  GOALS("goals", "Target"),
  CATEGORIES("cats", "Kategori"),
  THEME("theme", "Tema"),
  SETTINGS("set", "Pengaturan");
}
