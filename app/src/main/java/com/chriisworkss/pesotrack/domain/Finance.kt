package com.chriisworkss.pesotrack.domain

import com.chriisworkss.pesotrack.data.*
import java.math.BigDecimal
import java.math.BigInteger
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.util.Currency
import java.util.Locale

const val MAX_AMOUNT = 1_000_000_000_000L
private val amountPattern = Regex("""[+-]?\d{1,11}(\.\d{1,2})?""")
fun parseMoney(raw: String, signed: Boolean = false, zero: Boolean = false): Long {
    val value = raw.trim()
    require(amountPattern.matches(value)) { "Enter a peso amount with up to two decimal places." }
    val cents = BigDecimal(value).movePointRight(2).longValueExact()
    require(cents in (if (signed) -MAX_AMOUNT else if (zero) 0L else 1L)..MAX_AMOUNT) {
        "Enter an amount within the supported range."
    }
    return cents
}
fun decimal(cents: Long): String = BigDecimal.valueOf(cents, 2).toPlainString()
fun money(cents: Long, showCode: Boolean = false): String {
    val locale = Locale.forLanguageTag("en-PH")
    val amount = BigDecimal.valueOf(cents, 2)
    return if (showCode) "PHP ${NumberFormat.getNumberInstance(locale).apply {
        minimumFractionDigits = 2; maximumFractionDigits = 2
    }.format(amount)}"
    else NumberFormat.getCurrencyInstance(locale).apply { currency = Currency.getInstance("PHP") }.format(amount)
}

data class FlowTotals(val income: Long, val expense: Long) { val net get() = income - expense }
fun totals(entries: Iterable<Entry>): FlowTotals = FlowTotals(
    entries.filter { it.kind == Kind.Income }.sumOf { it.amount },
    entries.filter { it.kind == Kind.Expense }.sumOf { it.amount }
)
fun Ledger.balances(): Map<String, Long> {
    val balances = wallets.associate { it.id to it.opening }.toMutableMap()
    entries.forEach { entry ->
        if (entry.kind == Kind.Income) balances.computeIfPresent(entry.wallet) { _, value -> value + entry.amount }
        else balances.computeIfPresent(entry.wallet) { _, value -> value - entry.amount }
        if (entry.kind == Kind.Transfer) entry.destination?.let { destination ->
            balances.computeIfPresent(destination) { _, value -> value + entry.amount }
        }
    }
    return balances
}
fun YearMonth.firstDay(): Long = atDay(1).toEpochDay()
fun YearMonth.lastDay(): Long = atEndOfMonth().toEpochDay()
fun Ledger.inMonth(month: YearMonth) = entries.filter { it.day in month.firstDay()..month.lastDay() }

fun percentage(value: Long, total: Long): BigInteger =
    BigInteger.valueOf(value).multiply(BigInteger.valueOf(100)).divide(BigInteger.valueOf(total))

data class BudgetStatus(val spent: Long, val limit: Long, val remaining: Long, val daily: Long) {
    val progress get() = if (limit == 0L) { if (spent == 0L) 0f else 1f } else (spent.toDouble() / limit).toFloat()
    val percent get() = if (limit == 0L) null else percentage(spent, limit)
    val overspent get() = remaining < 0
    val approaching get() = limit > 0 && spent >= limit - limit / 5 && !overspent
}
fun Ledger.status(budget: Budget, today: Long): BudgetStatus {
    val spent = entries.asSequence().filter { it.kind == Kind.Expense && it.day in budget.startDay..budget.endDay &&
        (budget.category == null || it.category == budget.category) }.sumOf { it.amount }
    val remaining = budget.limit - spent
    val days = budget.endDay - maxOf(today, budget.startDay) + 1
    return BudgetStatus(spent, budget.limit, remaining, if (days > 0) remaining.coerceAtLeast(0) / days else 0)
}
fun Ledger.saved(goal: String) = contributions.filter { it.goal == goal }.sumOf { it.amount }

fun nextOccurrence(anchor: Long, current: Long, frequency: Frequency): Long {
    val first = LocalDate.ofEpochDay(anchor)
    val date = LocalDate.ofEpochDay(current)
    return when (frequency) {
        Frequency.Weekly -> date.plusWeeks(1)
        Frequency.Monthly -> first.plusMonths(ChronoUnit.MONTHS.between(YearMonth.from(first), YearMonth.from(date)) + 1)
        Frequency.Annually -> first.plusYears((date.year - first.year + 1).toLong())
    }.toEpochDay()
}
fun Bill.dueDates(from: Long, through: Long): List<Long> {
    if (!active || nextDay > through) return emptyList()
    if (frequency == null) return listOf(nextDay).filter { it >= from }
    val anchor = LocalDate.ofEpochDay(firstDay)
    val lower = LocalDate.ofEpochDay(maxOf(from, nextDay))
    val jump = when (frequency) {
        Frequency.Weekly -> (lower.toEpochDay() - firstDay) / 7
        Frequency.Monthly -> ChronoUnit.MONTHS.between(YearMonth.from(anchor), YearMonth.from(lower))
        Frequency.Annually -> (lower.year - anchor.year).toLong()
    }.coerceAtLeast(0)
    val start = when (frequency) {
        Frequency.Weekly -> anchor.plusWeeks(jump)
        Frequency.Monthly -> anchor.plusMonths(jump)
        Frequency.Annually -> anchor.plusYears(jump)
    }.toEpochDay()
    return generateSequence(start) { nextOccurrence(firstDay, it, frequency) }
        .takeWhile { it <= through }.filter { it >= maxOf(from, nextDay) }.toList()
}

data class EntryFilter(val query: String = "", val kind: Kind? = null, val wallet: String? = null,
    val category: String? = null, val from: Long? = null, val to: Long? = null, val order: EntryOrder = EntryOrder.Newest)
enum class EntryOrder { Newest, Oldest, Largest }
fun Ledger.filtered(filter: EntryFilter): List<Entry> {
    val categoriesById = categories.associate { it.id to it.name }
    val result = entries.filter {
        (filter.kind == null || it.kind == filter.kind) &&
            (filter.wallet == null || it.wallet == filter.wallet || it.destination == filter.wallet) &&
            (filter.category == null || it.category == filter.category) &&
            (filter.from == null || it.day >= filter.from) && (filter.to == null || it.day <= filter.to) &&
            listOf(it.title, it.notes, categoriesById[it.category].orEmpty()).any { text -> text.contains(filter.query, true) }
    }
    val date = compareBy<Entry> { it.day }.thenBy { it.minute }.thenBy { it.id }
    return when (filter.order) {
        EntryOrder.Newest -> result.sortedWith(date.reversed())
        EntryOrder.Oldest -> result.sortedWith(date)
        EntryOrder.Largest -> result.sortedWith(compareByDescending<Entry> { it.amount }.then(date.reversed()))
    }
}

fun parseDay(raw: String): Long {
    val date = runCatching { LocalDate.parse(raw.trim()) }.getOrElse {
        throw IllegalArgumentException("Use a date in YYYY-MM-DD format.")
    }
    require(date.year in 1900..2200) { "Use a date between 1900 and 2200." }
    return date.toEpochDay()
}
fun dayLabel(day: Long): String = LocalDate.ofEpochDay(day).toString()
fun parseMinute(raw: String): Int {
    val time = runCatching { java.time.LocalTime.parse(raw.trim()) }.getOrNull()
    require(time != null && raw.trim().length == 5) { "Use a time in HH:MM format." }
    return time.hour * 60 + time.minute
}
fun minuteLabel(minute: Int): String = "%02d:%02d".format(Locale.ROOT, minute / 60, minute % 60)
