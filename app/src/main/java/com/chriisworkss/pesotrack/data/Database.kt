package com.chriisworkss.pesotrack.data

import android.content.Context
import androidx.room.*

@Dao
interface LedgerDao {
    @Query("SELECT * FROM wallets ORDER BY rowid") suspend fun wallets(): List<Wallet>
    @Upsert suspend fun save(value: Wallet)
    @Upsert suspend fun saveWalletList(values: List<Wallet>)
    @Query("DELETE FROM wallets") suspend fun clearWallet()
    @Query("SELECT * FROM categories ORDER BY rowid") suspend fun categories(): List<Category>
    @Upsert suspend fun save(value: Category)
    @Upsert suspend fun saveCategoryList(values: List<Category>)
    @Query("DELETE FROM categories") suspend fun clearCategory()
    @Query("SELECT * FROM entries ORDER BY rowid") suspend fun entries(): List<Entry>
    @Upsert suspend fun save(value: Entry)
    @Upsert suspend fun saveEntryList(values: List<Entry>)
    @Query("DELETE FROM entries") suspend fun clearEntry()
    @Query("SELECT * FROM budgets ORDER BY rowid") suspend fun budgets(): List<Budget>
    @Upsert suspend fun save(value: Budget)
    @Upsert suspend fun saveBudgetList(values: List<Budget>)
    @Query("DELETE FROM budgets") suspend fun clearBudget()
    @Query("SELECT * FROM goals ORDER BY rowid") suspend fun goals(): List<Goal>
    @Upsert suspend fun save(value: Goal)
    @Upsert suspend fun saveGoalList(values: List<Goal>)
    @Query("DELETE FROM goals") suspend fun clearGoal()
    @Query("SELECT * FROM contributions ORDER BY rowid") suspend fun contributions(): List<Contribution>
    @Upsert suspend fun save(value: Contribution)
    @Upsert suspend fun saveContributionList(values: List<Contribution>)
    @Query("DELETE FROM contributions") suspend fun clearContribution()
    @Query("SELECT * FROM bills ORDER BY rowid") suspend fun bills(): List<Bill>
    @Upsert suspend fun save(value: Bill)
    @Upsert suspend fun saveBillList(values: List<Bill>)
    @Query("DELETE FROM bills") suspend fun clearBill()
    @Query("SELECT * FROM payments ORDER BY rowid") suspend fun payments(): List<Payment>
    @Upsert suspend fun save(value: Payment)
    @Upsert suspend fun savePaymentList(values: List<Payment>)
    @Query("DELETE FROM payments") suspend fun clearPayment()
    @Query("SELECT * FROM bills WHERE id = :id") suspend fun bill(id: String): Bill?
    @Query("SELECT * FROM wallets WHERE id = :id") suspend fun wallet(id: String): Wallet?
    @Query("SELECT * FROM categories WHERE id = :id") suspend fun category(id: String): Category?
    @Query("SELECT EXISTS(SELECT 1 FROM payments WHERE id = :id)") suspend fun paid(id: String): Boolean
    @Query("DELETE FROM entries WHERE id = :id") suspend fun deleteEntry(id: String)
    @Query("DELETE FROM budgets WHERE id = :id") suspend fun deleteBudget(id: String)
    @Query("DELETE FROM contributions WHERE id = :id") suspend fun deleteContribution(id: String)
}

@Database(entities = [Wallet::class, Category::class, Entry::class, Budget::class, Goal::class,
    Contribution::class, Bill::class, Payment::class], version = 1, exportSchema = true)
abstract class PesoDatabase : RoomDatabase() {
    abstract fun ledgerDao(): LedgerDao
    companion object {
        fun open(context: Context, filename: String = "pesotrack.db"): PesoDatabase =
            Room.databaseBuilder(context, PesoDatabase::class.java, filename).build()
    }
}
