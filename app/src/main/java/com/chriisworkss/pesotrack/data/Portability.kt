package com.chriisworkss.pesotrack.data

import android.content.ContentResolver
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.chriisworkss.pesotrack.domain.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.YearMonth

@Serializable
private data class Backup(val format: String, val version: Int, val ledger: Ledger)

object BackupCodec {
    const val MAX_BYTES = 20 * 1024 * 1024
    private val json = Json { encodeDefaults = true; prettyPrint = true }
    fun encode(ledger: Ledger): String = json.encodeToString(Backup("PesoTrack", 1, ledger))
    fun decode(text: String): Ledger {
        require(text.toByteArray().size <= MAX_BYTES) { "The backup exceeds the 20 MB import limit." }
        val envelope = runCatching { json.decodeFromString<Backup>(text) }.getOrElse {
            throw IllegalArgumentException("This file is not a valid PesoTrack backup.")
        }
        require(envelope.format == "PesoTrack" && envelope.version == 1) { "Unsupported backup format or version." }
        validateLedger(envelope.ledger)
        return envelope.ledger
    }
}

fun validateLedger(l: Ledger) {
    fun <T> ids(rows: List<T>, key: (T) -> String): Set<String> =
        rows.map(key).toSet().also { values ->
            require(values.size == rows.size && values.all { it.isNotBlank() && it.length <= 160 }) { "The backup contains invalid or duplicate IDs." }
        }
    val wallets = ids(l.wallets, Wallet::id)
    val categories = ids(l.categories, Category::id)
    val goals = ids(l.goals, Goal::id)
    val bills = ids(l.bills, Bill::id)
    ids(l.entries, Entry::id); ids(l.budgets, Budget::id); ids(l.contributions, Contribution::id); ids(l.payments, Payment::id)
    val categoryTypes = l.categories.associate { it.id to it.kind }
    val days = parseDay("1900-01-01")..parseDay("2200-12-31")
    fun String.goodName() = isNotBlank() && length <= 100
    fun Long.positive() = this in 1..MAX_AMOUNT
    require(wallets.isNotEmpty() && l.wallets.all { it.name.goodName() && it.opening in -MAX_AMOUNT..MAX_AMOUNT } &&
        l.categories.all { it.name.goodName() && it.kind != Kind.Transfer }) { "The backup contains invalid wallets or categories." }
    require(l.entries.all { e ->
        e.title.goodName() && e.notes.length <= 2000 && e.amount.positive() && e.day in days && e.minute in 0..1439 &&
            e.wallet in wallets && if (e.kind == Kind.Transfer) e.destination in wallets && e.destination != e.wallet && e.category == null
            else e.destination == null && categoryTypes[e.category] == e.kind
    }) { "The backup contains invalid transactions." }
    require(l.budgets.all { b -> b.startDay in days && b.endDay in days && b.startDay <= b.endDay &&
        b.limit in 0..MAX_AMOUNT && (b.category == null || b.category in categories && categoryTypes[b.category] == Kind.Expense) } &&
        l.budgets.groupBy { it.category }.values.all { rows ->
            rows.sortedBy { it.startDay }.zipWithNext().none { (a, b) -> a.endDay >= b.startDay }
        }) { "The backup contains invalid or overlapping budgets." }
    require(l.goals.all { it.name.goodName() && it.target.positive() && it.dueDay in days } &&
        l.contributions.all { it.goal in goals && it.amount.positive() && it.day in days }) { "The backup contains invalid savings goals." }
    require(l.bills.all { it.name.goodName() && it.amount.positive() && it.wallet in wallets && it.kind != Kind.Transfer &&
        categoryTypes[it.category] == it.kind && it.firstDay in days && it.nextDay in days && it.nextDay >= it.firstDay } &&
        l.payments.all { it.bill in bills && it.dueDay in days && it.postedDay in days && it.id == "bill:${it.bill}:${it.dueDay}" }) {
        "The backup contains invalid scheduled payments."
    }
}

fun transactionCsv(ledger: Ledger): String = buildString {
    fun cell(value: String): String {
        val prefix = if (value.trimStart().firstOrNull() in listOf('=', '+', '-', '@') ||
            value.firstOrNull() in listOf('\t', '\r', '\n')) "'" else ""
        return "\"${prefix + value.replace("\"", "\"\"")}\""
    }
    val wallets = ledger.wallets.associate { it.id to it.name }
    val categories = ledger.categories.associate { it.id to it.name }
    append("Date,Time,Type,Amount (PHP),Title,Wallet,Destination,Category,Notes\r\n")
    ledger.filtered(EntryFilter()).forEach { e ->
        append(listOf(dayLabel(e.day), minuteLabel(e.minute), e.kind.name, decimal(e.amount), e.title,
            wallets[e.wallet].orEmpty(), wallets[e.destination].orEmpty(), categories[e.category].orEmpty(),
            e.notes).joinToString(",") { cell(it) })
        append("\r\n")
    }
}

fun readBackup(resolver: ContentResolver, uri: Uri): Ledger {
    val bytes = resolver.openInputStream(uri)?.use { stream ->
        val buffer = ByteArray(8192)
        val output = java.io.ByteArrayOutputStream()
        while (true) {
            val count = stream.read(buffer)
            if (count < 0) break
            require(output.size() + count <= BackupCodec.MAX_BYTES) { "The backup exceeds the 20 MB import limit." }
            output.write(buffer, 0, count)
        }
        output.toByteArray()
    } ?: error("Could not open the selected file.")
    return BackupCodec.decode(bytes.toString(Charsets.UTF_8))
}

fun writeText(resolver: ContentResolver, uri: Uri, text: String) {
    requireNotNull(resolver.openOutputStream(uri, "wt")) { "Could not open the destination." }
        .bufferedWriter(Charsets.UTF_8).use { it.write(text) }
}

fun writeReport(resolver: ContentResolver, uri: Uri, ledger: Ledger, month: YearMonth) {
    val entries = ledger.inMonth(month)
    val totals = totals(entries)
    val names = ledger.categories.associate { it.id to it.name }
    val grouped = entries.filter { it.kind == Kind.Expense }.groupBy { it.category }
        .map { (id, rows) -> names[id].orEmpty() to rows.sumOf { it.amount } }.sortedByDescending { it.second }
    val lines = listOf("Income" to totals.income, "Expenses" to totals.expense, "Net cash flow" to totals.net) + grouped
    val pdf = PdfDocument()
    try {
        lines.chunked(25).forEachIndexed { index, rows ->
            val page = pdf.startPage(PdfDocument.PageInfo.Builder(595, 842, index + 1).create())
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            paint.color = 0xff10382c.toInt()
            paint.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            paint.textSize = 28f
            page.canvas.drawText("PesoTrack", 48f, 68f, paint)
            paint.textSize = 15f
            page.canvas.drawText("$month · Monthly financial summary", 48f, 100f, paint)
            paint.textSize = 13f
            rows.forEachIndexed { row, (label, amount) ->
                val y = 151f + 24f * row
                val amountLabel = money(amount, true)
                page.canvas.drawText(label.take(42), 48f, y, paint)
                paint.textAlign = Paint.Align.RIGHT
                page.canvas.drawText(amountLabel, 547f, y, paint)
                paint.textAlign = Paint.Align.LEFT
            }
            page.canvas.drawText("Page ${index + 1}", 48f, 794f, paint)
            pdf.finishPage(page)
        }
        requireNotNull(resolver.openOutputStream(uri, "wt")) { "Could not open the destination." }.use(pdf::writeTo)
    } finally {
        pdf.close()
    }
}
