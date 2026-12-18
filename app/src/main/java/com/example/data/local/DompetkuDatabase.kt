package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
  entities = [
    TransactionEntity::class,
    CategoryEntity::class,
    WalletEntity::class,
    GoalEntity::class,
    RecurringRuleEntity::class,
    TemplateEntity::class,
    DebtEntity::class,
    BillEntity::class,
    SplitBillEntity::class,
    TrashEntity::class,
  ],
  version = 2,
  exportSchema = false,
)
abstract class DompetkuDatabase : RoomDatabase() {
  abstract fun dao(): DompetkuDao

  companion object {
    @Volatile
    private var INSTANCE: DompetkuDatabase? = null

    val MIGRATION_1_2 = object : Migration(1, 2) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `debts` (
            `id` TEXT NOT NULL,
            `type` TEXT NOT NULL,
            `personName` TEXT NOT NULL,
            `title` TEXT NOT NULL,
            `totalAmount` REAL NOT NULL,
            `paidAmount` REAL NOT NULL,
            `dueDate` TEXT NOT NULL,
            `reminderEnabled` INTEGER NOT NULL,
            `createdAt` TEXT NOT NULL,
            `lastRemindedDate` TEXT NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `bills` (
            `id` TEXT NOT NULL,
            `name` TEXT NOT NULL,
            `amount` REAL NOT NULL,
            `dueDay` INTEGER NOT NULL,
            `categoryId` TEXT NOT NULL,
            `walletId` TEXT NOT NULL,
            `lastPaidMonth` TEXT NOT NULL,
            `notifiedH3Month` TEXT NOT NULL,
            `notifiedH1Month` TEXT NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `split_bills` (
            `id` TEXT NOT NULL,
            `title` TEXT NOT NULL,
            `totalAmount` REAL NOT NULL,
            `mode` TEXT NOT NULL,
            `date` TEXT NOT NULL,
            `participantsJson` TEXT NOT NULL,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
      }
    }

    fun defaultCategories(): List<CategoryEntity> = listOf(
      CategoryEntity(id = "c1", name = "Makan", icon = "🍜", budget = 0.0, sortOrder = 0),
      CategoryEntity(id = "c2", name = "Transport", icon = "🚗", budget = 0.0, sortOrder = 1),
      CategoryEntity(id = "c3", name = "Hiburan", icon = "🎬", budget = 0.0, sortOrder = 2),
      CategoryEntity(id = "c4", name = "Tagihan", icon = "🧾", budget = 0.0, sortOrder = 3),
    )

    fun getInstance(context: Context): DompetkuDatabase {
      return INSTANCE ?: synchronized(this) {
        val instance = Room.databaseBuilder(
          context.applicationContext,
          DompetkuDatabase::class.java,
          "dompetku_db",
        )
          .addMigrations(MIGRATION_1_2)
          .addCallback(
            object : Callback() {
              override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                CoroutineScope(Dispatchers.IO).launch {
                  getInstance(context).dao().upsertCategories(defaultCategories())
                }
              }
            }
          )
          .build()
        INSTANCE = instance
        instance
      }
    }
  }
}
