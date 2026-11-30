package com.chriisworkss.pesotrack.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import java.util.UUID

fun newId(): String = UUID.randomUUID().toString()

@Serializable enum class Kind { Income, Expense, Transfer }
@Serializable enum class WalletType { Cash, GCash, Maya, Bank, Savings, Other }
@Serializable enum class Accent { Emerald, Indigo, Amber, Rose, Slate }
@Serializable enum class Mark(val glyph: String) { Circle("●"), Diamond("◆"), Square("■"), Star("★") }
@Serializable enum class Frequency { Weekly, Monthly, Annually }

@Serializable
@Entity(tableName = "wallets")
data class Wallet(@PrimaryKey val id: String, val name: String, val type: WalletType,
    val opening: Long = 0, val accent: Accent = Accent.Emerald, val mark: Mark = Mark.Circle,
    val archived: Boolean = false)

@Serializable
@Entity(tableName = "categories")
data class Category(@PrimaryKey val id: String, val name: String, val kind: Kind,
    val accent: Accent = Accent.Indigo, val mark: Mark = Mark.Diamond, val archived: Boolean = false)

@Serializable
@Entity(tableName = "entries", indices = [Index("day"), Index("wallet"), Index("destination"), Index("category")])
data class Entry(@PrimaryKey val id: String, val kind: Kind, val amount: Long, val title: String,
    val wallet: String, val destination: String?, val category: String?, val day: Long,
    val minute: Int, val notes: String = "")

@Serializable
@Entity(tableName = "budgets", indices = [Index("startDay", "endDay")])
data class Budget(@PrimaryKey val id: String, val category: String?, val startDay: Long,
    val endDay: Long, val limit: Long)

@Serializable
@Entity(tableName = "goals")
data class Goal(@PrimaryKey val id: String, val name: String, val target: Long, val dueDay: Long,
    val archived: Boolean = false)

@Serializable
@Entity(tableName = "contributions", indices = [Index("goal")])
data class Contribution(@PrimaryKey val id: String, val goal: String, val amount: Long, val day: Long)

@Serializable
@Entity(tableName = "bills", indices = [Index("nextDay")])
data class Bill(@PrimaryKey val id: String, val name: String, val kind: Kind, val amount: Long,
    val wallet: String, val category: String, val firstDay: Long, val nextDay: Long,
    val frequency: Frequency?, val subscription: Boolean, val automatic: Boolean, val active: Boolean = true)

@Serializable
@Entity(tableName = "payments", indices = [Index("bill")])
data class Payment(@PrimaryKey val id: String, val bill: String, val dueDay: Long, val postedDay: Long)

@Serializable
data class Ledger(val wallets: List<Wallet> = emptyList(), val categories: List<Category> = emptyList(),
    val entries: List<Entry> = emptyList(), val budgets: List<Budget> = emptyList(),
    val goals: List<Goal> = emptyList(), val contributions: List<Contribution> = emptyList(),
    val bills: List<Bill> = emptyList(), val payments: List<Payment> = emptyList())

fun initialLedger(): Ledger {
    val expenses = listOf("Food and dining", "Groceries", "Transportation", "Utilities", "Mobile and internet",
        "Shopping", "Health", "Education", "Entertainment", "Housing", "Subscriptions", "Family", "Other")
    val income = listOf("Salary", "Allowance", "Freelance", "Business", "Gifts", "Other")
    return Ledger(
        wallets = listOf(Wallet("cash", "Cash", WalletType.Cash)),
        categories = expenses.mapIndexed { i, name -> Category("expense-$i", name, Kind.Expense, Accent.entries[i % Accent.entries.size]) } +
            income.mapIndexed { i, name -> Category("income-$i", name, Kind.Income, Accent.Emerald) }
    )
}
