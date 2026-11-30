package com.chriisworkss.pesotrack

import com.chriisworkss.pesotrack.data.*
import com.chriisworkss.pesotrack.domain.*
import org.junit.Assert.*
import org.junit.Test
import java.time.YearMonth

class FinanceTest {
    private val dec = YearMonth.of(2026, 12)
    private val start = dec.firstDay()
    private val ledger = initialLedger().copy(wallets = listOf(
        Wallet("cash", "Cash", WalletType.Cash, 10_000),
        Wallet("bank", "Bank", WalletType.Bank, 300)
    ))
    private fun entry(id: String, kind: Kind, amount: Long, day: Long = start) =
        Entry(id, kind, amount, id, "cash", if (kind == Kind.Transfer) "bank" else null, when (kind) {
            Kind.Income -> "income-0"
            Kind.Expense -> "expense-0"
            Kind.Transfer -> null
        }, day, 720)

    @Test fun parsesCentavosExactly() {
        assertEquals(100_005L, parseMoney("1000.05"))
        assertEquals(1L, parseMoney("0.01"))
        assertEquals(-450L, parseMoney("-4.50", signed = true))
        assertEquals("15.05", decimal(1505))
        assertEquals(0L, parseMoney("0", zero = true))
    }

    @Test fun rejectsInvalidAmountsAndDates() {
        listOf("0", "-1", "1.001", "2e3", "1,000", "NaN", "", "10000000000.01").forEach {
            assertThrows(IllegalArgumentException::class.java) { parseMoney(it) }
        }
        assertThrows(IllegalArgumentException::class.java) { parseDay("2025-02-29") }
        assertThrows(IllegalArgumentException::class.java) { parseMinute("24:01") }
    }

    @Test fun balancesAndTransfersReconcile() {
        val rows = listOf(entry("Salary", Kind.Income, 6_000), entry("Dinner", Kind.Expense, 2030),
            entry("Move", Kind.Transfer, 4_000))
        assertEquals(FlowTotals(6000, 2030), totals(rows))
        assertEquals(3970L, totals(rows).net)
        assertEquals(mapOf("cash" to 9_970L, "bank" to 4_300L), ledger.copy(entries = rows).balances())
    }

    @Test fun dateFiltersIncludeEndpointsAndDestinationWallets() {
        val rows = listOf(entry("Payday", Kind.Income, 100, start - 1), entry("Bus", Kind.Expense, 20),
            entry("Transfer", Kind.Transfer, 200, dec.lastDay()), entry("Groceries", Kind.Expense, 120, dec.lastDay() + 1))
        val data = ledger.copy(entries = rows)
        assertEquals(listOf("Bus", "Transfer"), data.inMonth(dec).map { it.id })
        assertEquals(listOf("Groceries"), data.inMonth(dec.plusMonths(1)).map { it.id })
        assertEquals(listOf("Transfer"), data.filtered(EntryFilter(wallet = "bank", from = start, to = dec.lastDay())).map { it.id })
        assertEquals(listOf("Bus", "Groceries"), data.filtered(EntryFilter(kind = Kind.Expense, order = EntryOrder.Oldest)).map { it.id })
        assertEquals(listOf("Bus", "Groceries"), data.filtered(EntryFilter(query = "food", order = EntryOrder.Oldest)).map { it.id })
    }

    @Test fun budgetChecksPeriodCategoryAndThresholds() {
        val data = ledger.copy(entries = listOf(entry("Bill", Kind.Expense, 8100), entry("Move", Kind.Transfer, 5000),
            entry("Prior", Kind.Expense, 900, start - 1)))
        val limit = Budget("limit", "expense-0", start, dec.lastDay(), 10_000)
        val status = data.status(limit, dec.lastDay())
        assertEquals(8100L, status.spent)
        assertEquals(1900L, status.daily)
        assertEquals("81", status.percent.toString())
        assertEquals("922337203685477580700", percentage(Long.MAX_VALUE, 1).toString())
        assertTrue(status.approaching)
        assertTrue(data.status(limit.copy(limit = 8000), start).overspent)
        assertTrue(data.status(limit.copy(limit = 0), start).overspent)
        assertNull(data.status(limit.copy(limit = 0), start).percent)
        assertEquals(0L, data.status(limit.copy(category = "expense-1"), start).spent)
        assertEquals(0L, data.status(limit, dec.lastDay() + 1).daily)
    }

    @Test fun contributionIsAnAllocation() {
        val data = ledger.copy(goals = listOf(Goal("g", "Trip", 9000, start + 10)),
            contributions = listOf(Contribution("c", "g", 3500, start)))
        assertEquals(3500L, data.saved("g"))
        assertEquals(ledger.balances(), data.balances())
        assertEquals(0L, totals(data.entries).expense)
    }

    @Test fun monthlyAndAnnualRecurrencePreserveCalendarAnchor() {
        val january = parseDay("2024-01-31")
        val february = nextOccurrence(january, january, Frequency.Monthly)
        assertEquals("2024-02-29", dayLabel(february))
        assertEquals("2024-03-31", dayLabel(nextOccurrence(january, february, Frequency.Monthly)))
        val prior = parseDay("2027-02-28")
        assertEquals("2028-02-29", dayLabel(nextOccurrence(february, prior, Frequency.Annually)))
        val bill = Bill("bill", "Due", Kind.Expense, 200, "cash", "expense-0", january, february,
            Frequency.Monthly, subscription = false, automatic = false)
        assertEquals(listOf("2024-03-31", "2024-04-30"), bill.dueDates(parseDay("2024-03-01"), parseDay("2024-04-30")).map(::dayLabel))
    }

    @Test fun weeklyProjectionStartsAtNextUnpaidOccurrence() {
        val bill = Bill("bill", "Due", Kind.Expense, 200, "cash", "expense-0", start, start + 7,
            Frequency.Weekly, subscription = false, automatic = true)
        assertEquals(listOf(start + 7, start + 14), bill.dueDates(start, start + 20))
        assertTrue(bill.copy(active = false).dueDates(start, start + 20).isEmpty())
    }

    @Test fun backupRoundTripsAndRejectsInvalidData() {
        val valid = ledger.copy(entries = listOf(entry("Expense", Kind.Expense, 500)))
        assertEquals(valid, BackupCodec.decode(BackupCodec.encode(valid)))
        assertThrows(IllegalArgumentException::class.java) { BackupCodec.decode("broken") }
        assertThrows(IllegalArgumentException::class.java) {
            BackupCodec.decode(BackupCodec.encode(valid).replace("\"version\": 1", "\"version\": 2"))
        }
        assertThrows(IllegalArgumentException::class.java) {
            validateLedger(valid.copy(entries = valid.entries.map { it.copy(wallet = "missing") }))
        }
        assertThrows(IllegalArgumentException::class.java) {
            validateLedger(valid.copy(wallets = valid.wallets + valid.wallets.first()))
        }
    }

    @Test fun csvEscapesQuotesAndSpreadsheetFormulas() {
        val row = entry("Coffee", Kind.Expense, 1250).copy(title = "=SUM(A1)", notes = "Coffee, \"iced\"\nExtra ice")
        val csv = transactionCsv(ledger.copy(entries = listOf(row)))
        assertTrue(csv.startsWith("Date,Time,Type,Amount (PHP)"))
        assertTrue(csv.contains("\"12.50\",\"'=SUM(A1)\""))
        assertTrue(csv.contains("\"Coffee, \"\"iced\"\"\nExtra ice\""))
        assertTrue(csv.endsWith("\r\n"))
    }
}
