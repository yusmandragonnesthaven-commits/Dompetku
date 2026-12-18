package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transactions")
data class TransactionEntity(
  @PrimaryKey val id: String,
  val type: String,
  val categoryId: String,
  val amount: Double,
  val note: String,
  val date: String,
  val walletId: String,
  val toWalletId: String,
  val receiptPath: String?,
)

@Entity(tableName = "categories")
data class CategoryEntity(
  @PrimaryKey val id: String,
  val name: String,
  val icon: String,
  val budget: Double,
  val sortOrder: Int = 0,
)

@Entity(tableName = "wallets")
data class WalletEntity(
  @PrimaryKey val id: String,
  val name: String,
  val icon: String,
  val sortOrder: Int = 0,
)

@Entity(tableName = "goals")
data class GoalEntity(
  @PrimaryKey val id: String,
  val name: String,
  val target: Double,
  val saved: Double,
)

@Entity(tableName = "recurring_rules")
data class RecurringRuleEntity(
  @PrimaryKey val id: String,
  val type: String,
  val categoryId: String,
  val amount: Double,
  val note: String,
  val day: Int,
  val walletId: String,
  val lastProcessedMonth: String = "",
)

@Entity(tableName = "templates")
data class TemplateEntity(
  @PrimaryKey val id: String,
  val name: String,
  val icon: String,
  val type: String,
  val categoryId: String,
  val amount: Double,
  val walletId: String,
)

@Entity(tableName = "debts")
data class DebtEntity(
  @PrimaryKey val id: String,
  val type: String,
  val personName: String,
  val title: String,
  val totalAmount: Double,
  val paidAmount: Double,
  val dueDate: String,
  val reminderEnabled: Boolean,
  val createdAt: String,
  val lastRemindedDate: String = "",
)

@Entity(tableName = "bills")
data class BillEntity(
  @PrimaryKey val id: String,
  val name: String,
  val amount: Double,
  val dueDay: Int,
  val categoryId: String,
  val walletId: String,
  val lastPaidMonth: String = "",
  val notifiedH3Month: String = "",
  val notifiedH1Month: String = "",
)

@Entity(tableName = "split_bills")
data class SplitBillEntity(
  @PrimaryKey val id: String,
  val title: String,
  val totalAmount: Double,
  val mode: String,
  val date: String,
  val participantsJson: String,
)

@Entity(tableName = "trash")
data class TrashEntity(
  @PrimaryKey val id: String,
  val kind: String,
  val payloadJson: String,
  val displayLabel: String,
  val deletedAtMillis: Long,
)
