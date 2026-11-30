package com.chriisworkss.pesotrack

import android.content.Context
import android.content.ContextWrapper
import androidx.core.net.toUri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.chriisworkss.pesotrack.data.*
import com.chriisworkss.pesotrack.domain.*
import com.chriisworkss.pesotrack.security.PinVault
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.YearMonth

@RunWith(AndroidJUnit4::class)
class LedgerInstrumentedTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val day = parseDay("2026-12-01")
    private fun tx(id: String = "sample", amount: Long = 1099) =
        Entry(id, Kind.Expense, amount, "Lunch", "cash", null, "expense-0", day, 720)

    private fun runDatabase(work: suspend (LedgerRepository) -> Unit) = runBlocking {
        val filename = "test-${newId()}.db"
        val db = PesoDatabase.open(context, filename)
        try {
            val repository = LedgerRepository(db)
            repository.initialize()
            work(repository)
        } finally {
            db.close()
            context.deleteDatabase(filename)
        }
        Unit
    }

    @Test fun transactionCrudAndWalletBalance() = runDatabase { repo ->
        repo.save(Wallet("bank", "Bank", WalletType.Bank, opening = 5000))
        repo.save(tx())
        assertEquals(-1099L, repo.snapshot().balances()["cash"])
        repo.save(tx(amount = 1250))
        val transfer = Entry("move", Kind.Transfer, 250, "Move", "bank", "cash", null, day, 722)
        repo.save(transfer)
        assertEquals(mapOf("cash" to -1000L, "bank" to 4750L), repo.snapshot().balances())
        repo.deleteEntry("sample")
        assertEquals(0L, totals(repo.snapshot().entries).expense)
        assertEquals(listOf(transfer), repo.snapshot().entries)
    }

    @Test fun persistenceSurvivesClosingAndReopeningDatabase() = runBlocking {
        val filename = "test-${newId()}.db"
        try {
            val writer = PesoDatabase.open(context, filename)
            try { LedgerRepository(writer).apply { initialize(); save(tx()) } }
            finally { writer.close() }
            val reader = PesoDatabase.open(context, filename)
            try { assertEquals(listOf(tx()), LedgerRepository(reader).snapshot().entries) }
            finally { reader.close() }
        } finally { context.deleteDatabase(filename) }
        Unit
    }

    @Test fun concurrentPaymentIsPostedOnce() = runDatabase { repo ->
        val bill = Bill("rent", "Rent", Kind.Expense, 750_000, "cash", "expense-11", day, day,
            Frequency.Monthly, subscription = false, automatic = true)
        repo.save(bill)
        kotlinx.coroutines.coroutineScope {
            List(6) { async { repo.postBill(bill.id, day, day) } }.awaitAll().let { results ->
                assertEquals(1, results.count { it })
            }
        }
        repo.postDue(day)
        val recorded = repo.snapshot()
        assertEquals(1, recorded.entries.size)
        assertEquals(1, recorded.payments.size)
        assertEquals("2027-01-01", dayLabel(recorded.bills.single().nextDay))
        repo.deleteEntry(recorded.entries.single().id)
        assertFalse(repo.postBill(bill.id, day, day))
    }

    @Test fun validBackupReplacesLedgerAndInvalidBackupLeavesItIntact() = runDatabase { repo ->
        repo.save(tx())
        val original = repo.snapshot()
        try {
            repo.restore(original.copy(entries = listOf(tx().copy(category = "bad"))))
            fail("Invalid backup was accepted")
        } catch (_: IllegalArgumentException) {
            assertEquals(original, repo.snapshot())
        }
        repo.restore(BackupCodec.decode(BackupCodec.encode(original.copy(entries = listOf(tx("restored", 93))))))
        assertEquals(listOf(tx("restored", 93)), repo.snapshot().entries)
    }

    @Test fun fileExportsProduceReadableBackupAndPdf() = runDatabase { repo ->
        repo.save(tx())
        val data = repo.snapshot()
        val backup = File.createTempFile("backup-", ".json", context.cacheDir)
        val pdf = File.createTempFile("report-", ".pdf", context.cacheDir)
        try {
            writeText(context.contentResolver, backup.toUri(), BackupCodec.encode(data))
            assertEquals(data, readBackup(context.contentResolver, backup.toUri()))
            writeReport(context.contentResolver, pdf.toUri(), data, YearMonth.of(2026, 12))
            assertEquals("%PDF-", pdf.inputStream().use { ByteArray(5).also { header -> assertEquals(5, it.read(header)) }.decodeToString() })
        } finally {
            backup.delete()
            pdf.delete()
        }
    }

    @Test fun pinVerifierUsesKeystoreAndClears() {
        val isolated = object : ContextWrapper(context) {
            override fun getSharedPreferences(name: String, mode: Int) =
                super.getSharedPreferences("fixture-$name", mode)
        }
        val vault = PinVault(isolated)
        try {
            vault.set("193426")
            assertTrue(vault.enabled)
            assertFalse(vault.verify("000000"))
            assertTrue(vault.verify("193426"))
            assertFalse(isolated.getSharedPreferences("pin_verifier", Context.MODE_PRIVATE).all.values.contains("193426"))
        } finally { vault.clear() }
        assertFalse(vault.enabled)
    }
}
