package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DompetkuDao {
  @Query("SELECT * FROM transactions ORDER BY date DESC, id DESC")
  fun observeTransactions(): Flow<List<TransactionEntity>>

  @Query("SELECT * FROM transactions ORDER BY date DESC, id DESC")
  suspend fun getAllTransactions(): List<TransactionEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertTransaction(tx: TransactionEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertTransactions(items: List<TransactionEntity>)

  @Query("DELETE FROM transactions WHERE id = :id")
  suspend fun deleteTransaction(id: String)

  @Query("DELETE FROM transactions")
  suspend fun clearTransactions()

  @Query("SELECT * FROM categories ORDER BY sortOrder ASC, id ASC")
  fun observeCategories(): Flow<List<CategoryEntity>>

  @Query("SELECT * FROM categories ORDER BY sortOrder ASC, id ASC")
  suspend fun getAllCategories(): List<CategoryEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCategory(cat: CategoryEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCategories(items: List<CategoryEntity>)

  @Query("DELETE FROM categories WHERE id = :id")
  suspend fun deleteCategory(id: String)

  @Query("DELETE FROM categories")
  suspend fun clearCategories()

  @Query("SELECT * FROM wallets ORDER BY sortOrder ASC, id ASC")
  fun observeWallets(): Flow<List<WalletEntity>>

  @Query("SELECT * FROM wallets ORDER BY sortOrder ASC, id ASC")
  suspend fun getAllWallets(): List<WalletEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertWallet(wallet: WalletEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertWallets(items: List<WalletEntity>)

  @Query("DELETE FROM wallets WHERE id = :id")
  suspend fun deleteWallet(id: String)

  @Query("DELETE FROM wallets")
  suspend fun clearWallets()

  @Query("SELECT * FROM goals ORDER BY id ASC")
  fun observeGoals(): Flow<List<GoalEntity>>

  @Query("SELECT * FROM goals ORDER BY id ASC")
  suspend fun getAllGoals(): List<GoalEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertGoal(goal: GoalEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertGoals(items: List<GoalEntity>)

  @Query("DELETE FROM goals WHERE id = :id")
  suspend fun deleteGoal(id: String)

  @Query("DELETE FROM goals")
  suspend fun clearGoals()

  @Query("SELECT * FROM recurring_rules ORDER BY day ASC")
  fun observeRecurringRules(): Flow<List<RecurringRuleEntity>>

  @Query("SELECT * FROM recurring_rules ORDER BY day ASC")
  suspend fun getAllRecurringRules(): List<RecurringRuleEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertRecurringRule(rule: RecurringRuleEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertRecurringRules(items: List<RecurringRuleEntity>)

  @Query("DELETE FROM recurring_rules WHERE id = :id")
  suspend fun deleteRecurringRule(id: String)

  @Query("DELETE FROM recurring_rules")
  suspend fun clearRecurringRules()

  @Query("SELECT * FROM templates ORDER BY id ASC")
  fun observeTemplates(): Flow<List<TemplateEntity>>

  @Query("SELECT * FROM templates ORDER BY id ASC")
  suspend fun getAllTemplates(): List<TemplateEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertTemplate(tpl: TemplateEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertTemplates(items: List<TemplateEntity>)

  @Query("DELETE FROM templates WHERE id = :id")
  suspend fun deleteTemplate(id: String)

  @Query("DELETE FROM templates")
  suspend fun clearTemplates()

  // Phase 2: Debts, Bills, Split Bills
  @Query("SELECT * FROM debts ORDER BY dueDate ASC, id DESC")
  fun observeDebts(): Flow<List<DebtEntity>>

  @Query("SELECT * FROM debts ORDER BY dueDate ASC, id DESC")
  suspend fun getAllDebts(): List<DebtEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertDebt(debt: DebtEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertDebts(items: List<DebtEntity>)

  @Query("DELETE FROM debts WHERE id = :id")
  suspend fun deleteDebt(id: String)

  @Query("DELETE FROM debts")
  suspend fun clearDebts()

  @Query("SELECT * FROM bills ORDER BY dueDay ASC, id ASC")
  fun observeBills(): Flow<List<BillEntity>>

  @Query("SELECT * FROM bills ORDER BY dueDay ASC, id ASC")
  suspend fun getAllBills(): List<BillEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertBill(bill: BillEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertBills(items: List<BillEntity>)

  @Query("DELETE FROM bills WHERE id = :id")
  suspend fun deleteBill(id: String)

  @Query("DELETE FROM bills")
  suspend fun clearBills()

  @Query("SELECT * FROM split_bills ORDER BY date DESC, id DESC")
  fun observeSplitBills(): Flow<List<SplitBillEntity>>

  @Query("SELECT * FROM split_bills ORDER BY date DESC, id DESC")
  suspend fun getAllSplitBills(): List<SplitBillEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSplitBill(split: SplitBillEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertSplitBills(items: List<SplitBillEntity>)

  @Query("DELETE FROM split_bills WHERE id = :id")
  suspend fun deleteSplitBill(id: String)

  @Query("DELETE FROM split_bills")
  suspend fun clearSplitBills()

  @Query("SELECT * FROM trash ORDER BY deletedAtMillis DESC")
  fun observeTrash(): Flow<List<TrashEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertTrash(item: TrashEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertTrashList(items: List<TrashEntity>)

  @Query("DELETE FROM trash WHERE id = :id")
  suspend fun deleteTrash(id: String)

  @Query("DELETE FROM trash WHERE deletedAtMillis < :cutoffMillis")
  suspend fun purgeExpiredTrash(cutoffMillis: Long)

  @Query("DELETE FROM trash")
  suspend fun clearTrash()
}
