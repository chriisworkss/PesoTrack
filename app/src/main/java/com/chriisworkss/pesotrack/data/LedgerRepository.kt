package com.chriisworkss.pesotrack.data

import androidx.room.withTransaction
import com.chriisworkss.pesotrack.domain.*
import kotlinx.coroutines.flow.map
import java.time.LocalDate

class LedgerRepository(private val db: PesoDatabase) {
    private val dao = db.ledgerDao()
    val changes = db.invalidationTracker.createFlow("wallets", "categories", "entries", "budgets",
        "goals", "contributions", "bills", "payments").map { snapshot() }

    suspend fun initialize() = db.withTransaction {
        if (dao.wallets().isEmpty()) {
            val defaults = initialLedger()
            dao.saveWalletList(defaults.wallets)
            dao.saveCategoryList(defaults.categories)
        }
    }

    suspend fun snapshot(): Ledger = db.withTransaction {
        Ledger(dao.wallets(), dao.categories(), dao.entries(), dao.budgets(), dao.goals(),
            dao.contributions(), dao.bills(), dao.payments())
    }

    suspend fun save(wallet: Wallet) = dao.save(wallet)
    suspend fun save(category: Category) = dao.save(category)
    suspend fun save(entry: Entry) = db.withTransaction {
        require(entry.amount in 1..MAX_AMOUNT && entry.title.isNotBlank() && entry.minute in 0..1439) { "Check amount, title and time." }
        require(dao.wallet(entry.wallet) != null) { "Select a wallet." }
        if (entry.kind == Kind.Transfer) {
            require(entry.destination != null && entry.destination != entry.wallet && dao.wallet(entry.destination) != null &&
                entry.category == null) { "Select two different wallets." }
        } else {
            require(entry.destination == null && entry.category?.let { dao.category(it)?.kind } == entry.kind) {
                "Select a category for this transaction type."
            }
        }
        dao.save(entry)
    }
    suspend fun save(budget: Budget) = db.withTransaction {
        require(budget.limit in 0..MAX_AMOUNT && budget.startDay <= budget.endDay) { "Check the budget period and amount." }
        require(budget.category == null || dao.category(budget.category)?.kind == Kind.Expense) { "Select an expense category." }
        require(dao.budgets().none { it.id != budget.id && it.category == budget.category &&
            it.startDay <= budget.endDay && budget.startDay <= it.endDay }) { "A budget already covers part of this period." }
        dao.save(budget)
    }
    suspend fun save(goal: Goal) = dao.save(goal)
    suspend fun save(contribution: Contribution) = dao.save(contribution)
    suspend fun save(bill: Bill) = db.withTransaction {
        require(bill.kind != Kind.Transfer && bill.amount in 1..MAX_AMOUNT && bill.name.isNotBlank() &&
            bill.firstDay <= bill.nextDay && dao.wallet(bill.wallet) != null &&
            dao.category(bill.category)?.kind == bill.kind) { "Check the bill details." }
        dao.save(bill)
    }
    suspend fun deleteEntry(id: String) = dao.deleteEntry(id)
    suspend fun deleteBudget(id: String) = dao.deleteBudget(id)
    suspend fun deleteContribution(id: String) = dao.deleteContribution(id)

    suspend fun postBill(id: String, expectedDay: Long, postedDay: Long, automatic: Boolean = false): Boolean =
        db.withTransaction {
            val bill = dao.bill(id) ?: return@withTransaction false
            if (!bill.active || bill.nextDay != expectedDay || (automatic && (!bill.automatic || expectedDay > postedDay))) {
                return@withTransaction false
            }
            val key = "bill:${bill.id}:$expectedDay"
            if (!dao.paid(key)) {
                dao.save(Entry(key, bill.kind, bill.amount, bill.name, bill.wallet, null, bill.category,
                    if (automatic) expectedDay else postedDay, 0))
                dao.save(Payment(key, bill.id, expectedDay, postedDay))
            }
            val next = bill.frequency?.let { nextOccurrence(bill.firstDay, expectedDay, it) }
            dao.save(bill.copy(nextDay = next ?: expectedDay, active = next != null))
            true
        }

    suspend fun postDue(today: Long) {
        for (bill in dao.bills().filter { it.active && it.automatic && it.nextDay <= today }) {
            val dates = bill.dueDates(bill.nextDay, today).take(366)
            for (day in dates) if (!postBill(bill.id, day, today, automatic = true)) break
        }
    }

    suspend fun restore(ledger: Ledger) = db.withTransaction {
        validateLedger(ledger)
        dao.clearPayment()
        dao.clearBill()
        dao.clearContribution()
        dao.clearGoal()
        dao.clearBudget()
        dao.clearEntry()
        dao.clearCategory()
        dao.clearWallet()
        dao.saveWalletList(ledger.wallets)
        dao.saveCategoryList(ledger.categories)
        dao.saveEntryList(ledger.entries)
        dao.saveBudgetList(ledger.budgets)
        dao.saveGoalList(ledger.goals)
        dao.saveContributionList(ledger.contributions)
        dao.saveBillList(ledger.bills)
        dao.savePaymentList(ledger.payments)
    }
}
