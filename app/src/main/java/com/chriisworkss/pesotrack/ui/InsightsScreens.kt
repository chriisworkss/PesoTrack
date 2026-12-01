package com.chriisworkss.pesotrack.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.chriisworkss.pesotrack.data.*
import com.chriisworkss.pesotrack.domain.*
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs

private enum class InsightRange(val label: String) {
    Month("Selected month"), Last30("Last 30 days"), Quarter("Last 3 months"), HalfYear("Last 6 months"), Custom("Custom dates")
}
private enum class InsightGrouping { Daily, Weekly, Monthly }

@Composable fun Insights(ledger: Ledger, month: YearMonth, change: (YearMonth) -> Unit) {
    var mode by rememberSaveable { mutableStateOf(InsightRange.Month) }
    var grouping by rememberSaveable { mutableStateOf(InsightGrouping.Weekly) }
    var showDates by rememberSaveable { mutableStateOf(false) }
    var customFrom by rememberSaveable { mutableLongStateOf(month.firstDay()) }
    var customThrough by rememberSaveable { mutableLongStateOf(month.lastDay()) }
    val today = LocalDate.now()
    val days = when (mode) {
        InsightRange.Month -> month.firstDay()..month.lastDay()
        InsightRange.Last30 -> today.minusDays(29).toEpochDay()..today.toEpochDay()
        InsightRange.Quarter -> YearMonth.from(today).minusMonths(2).firstDay()..today.toEpochDay()
        InsightRange.HalfYear -> YearMonth.from(today).minusMonths(5).firstDay()..today.toEpochDay()
        InsightRange.Custom -> customFrom..customThrough
    }
    val entries = remember(ledger.entries, days) { ledger.entries.filter { it.day in days } }
    val summary = remember(entries) { totals(entries) }
    val comparison = remember(ledger.entries, days) {
        val previous = (days.first - (days.last - days.first + 1)) until days.first
        totals(ledger.entries.filter { it.day in previous })
    }
    val monday = LocalSettings.current.monday
    val spending = remember(entries, days, grouping, monday) {
        when (grouping) {
            InsightGrouping.Daily -> dailyExpenses(entries, days.first, days.last)
            InsightGrouping.Weekly -> (days.first..days.last).zip(dailyExpenses(entries, days.first, days.last))
                .groupBy { (day, _) ->
                    val value = LocalDate.ofEpochDay(day).dayOfWeek.value
                    day - if (monday) value - 1 else value % 7
                }.values.map { week -> week.sumOf { it.second } }
            InsightGrouping.Monthly -> (days.first..days.last).zip(dailyExpenses(entries, days.first, days.last))
                .groupBy { YearMonth.from(LocalDate.ofEpochDay(it.first)) }.values.map { rows -> rows.sumOf { it.second } }
        }
    }
    val categories = remember(entries, ledger.categories) {
        entries.filter { it.kind == Kind.Expense }.groupBy(Entry::category).map { (id, rows) ->
            (ledger.categories.find { it.id == id }?.name ?: "Uncategorized") to rows.sumOf(Entry::amount)
        }.sortedByDescending { it.second }
    }
    val balances = remember(ledger) { ledger.balances() }
    val budgets = ledger.budgets.filter { it.startDay <= days.last && it.endDay >= days.first }
    val palette = listOf(incomeTone(), Color(0xFF769FE7), Color(0xFFA689D7), warningTone(), expenseTone(), Color(0xFF52B2BA))
    Page {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Picker("Date range", mode.label, InsightRange.entries.map { it to it.label }) {
                    if (it == InsightRange.Custom) showDates = true else mode = it
                }
                if (mode == InsightRange.Month) MonthPicker(month, change)
                else Text("${dayLabel(days.first)} to ${dayLabel(days.last)}", style = MaterialTheme.typography.bodyMedium)
            }
        }
        item {
            Panel {
                Section("Income vs. expenses")
                val max = maxOf(summary.income, summary.expense, 1L)
                ChartValue("Income", summary.income, max, incomeTone())
                ChartValue("Expenses", summary.expense, max, expenseTone())
                HorizontalDivider()
                Text("${pesos(summary.net)} net cash flow", style = MaterialTheme.typography.titleMedium)
                Text("Prior period: ${pesos(comparison.income)} in · ${pesos(comparison.expense)} out",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            Panel {
                Section("Spending trends")
                Picker("Group by", grouping.name, InsightGrouping.entries.map { it to it.name }) { grouping = it }
                if (summary.expense == 0L) Text("No expenses in this date range.", style = MaterialTheme.typography.bodyMedium)
                else {
                    TrendChart(spending, expenseTone(), "${grouping.name} spending trend")
                    AxisLabels(dateLabel(days.first), dateLabel(days.last))
                }
            }
        }
        item {
            if (categories.isEmpty()) Empty("No category spending", "Record an expense to see the breakdown.", PesoIcon.Chart)
            else Panel {
                Section("Spending by category")
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    DonutChart(categories.map { it.second }, palette, "Category spending distribution")
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Spent", style = MaterialTheme.typography.labelMedium)
                        Text(pesos(summary.expense), style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.widthIn(max = 108.dp))
                    }
                }
                categories.forEachIndexed { index, (name, amount) ->
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.size(9.dp).background(palette[index % palette.size], RoundedCornerShape(2.dp)))
                        Text(name, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        Text(pesos(amount), style = MaterialTheme.typography.labelLarge)
                        Text("${percentage(amount, summary.expense)}%", style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        item {
            Panel {
                Section("Wallet balances")
                val max = balances.values.maxOfOrNull { abs(it) }?.coerceAtLeast(1) ?: 1L
                ledger.wallets.forEach { ChartValue(it.name, balances[it.id] ?: 0L, max, it.accent.swatch()) }
            }
        }
        item { Section("Budget performance") }
        if (budgets.isEmpty()) item { Empty("No budgets in this period", "Create a budget to compare it with your spending.", PesoIcon.Budget) }
        items(budgets, key = { it.id }) {
            Panel {
                Text(ledger.categories.find { category -> category.id == it.category }?.name ?: "Overall spending")
                BudgetProgress(ledger.status(it, today.toEpochDay()))
            }
        }
    }
    if (showDates) {
        var from by rememberSaveable { mutableStateOf(dayLabel(days.first)) }
        var through by rememberSaveable { mutableStateOf(dayLabel(days.last)) }
        Form("Custom insight dates", { showDates = false }, "Apply dates", submit = {
            val start = parseDay(from)
            val end = parseDay(through)
            require(end >= start) { "End date must be on or after the start date." }
            require(end - start <= 365) { "Choose a range of 366 days or fewer." }
            customFrom = start
            customThrough = end
            mode = InsightRange.Custom
        }) {
            Field("From (YYYY-MM-DD)", from, { from = it }, 10)
            Field("Through (YYYY-MM-DD)", through, { through = it }, 10)
        }
    }
}

@Composable private fun ChartValue(label: String, amount: Long, max: Long, tone: Color) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Text(pesos(amount), style = MaterialTheme.typography.labelLarge)
    }
    Meter((abs(amount).toDouble() / max).toFloat(), tone)
}

@Composable fun FinanceCalendar(ledger: Ledger, month: YearMonth, change: (YearMonth) -> Unit, detail: (Entry) -> Unit) {
    val monday = LocalSettings.current.monday
    val weekday = month.atDay(1).dayOfWeek.value
    val offset = if (monday) weekday - 1 else weekday % 7
    val today = LocalDate.now()
    var selected by rememberSaveable(month.toString()) { mutableLongStateOf(if (YearMonth.from(today) == month) today.toEpochDay() else month.firstDay()) }
    val entriesByDay = remember(ledger, month) { ledger.inMonth(month).groupBy { it.day } }
    val billsByDay = remember(ledger.bills, month) {
        ledger.bills.flatMap { bill -> bill.dueDates(month.firstDay(), month.lastDay()).map { it to bill } }
            .groupBy({ it.first }, { it.second })
    }
    val paymentsByDay = remember(ledger.payments) { ledger.payments.groupBy { it.dueDay } }
    val dates = List<Int?>(offset) { null } + (1..month.lengthOfMonth()).toList()
    val weeks = dates.chunked(7).map { it + List(7 - it.size) { null } }
    val entries = entriesByDay[selected].orEmpty().sortedByDescending { it.minute }
    val bills = billsByDay[selected].orEmpty()
    val payments = paymentsByDay[selected].orEmpty()
    Page {
        item { MonthPicker(month, change) }
        item {
            Panel {
                Row(Modifier.fillMaxWidth()) {
                    (if (monday) "MTWTFSS" else "SMTWTFS").forEach {
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { Text(it.toString()) }
                    }
                }
                weeks.forEach { week ->
                    Row(Modifier.fillMaxWidth()) {
                        week.forEach { day ->
                            if (day == null) Spacer(Modifier.weight(1f))
                            else {
                                val epoch = month.atDay(day).toEpochDay()
                                val activity = epoch in entriesByDay || epoch in billsByDay || epoch in paymentsByDay
                                val label = dayLabel(epoch) + if (activity) ", has activity" else ""
                                val modifier = Modifier.weight(1f).heightIn(min = 49.dp).semantics { contentDescription = label }
                                if (epoch == selected) FilledTonalButton({ selected = epoch }, modifier, contentPadding = PaddingValues(0.dp)) {
                                    DateCell(day, activity)
                                } else TextButton({ selected = epoch }, modifier, contentPadding = PaddingValues(0.dp)) {
                                    DateCell(day, activity)
                                }
                            }
                        }
                    }
                }
            }
        }
        item { Section(dayLabel(selected)) }
        item { Panel { Text("Daily expenses"); Text(pesos(totals(entries).expense), style = MaterialTheme.typography.titleLarge) } }
        if (entries.isEmpty() && bills.isEmpty() && payments.isEmpty()) {
            item { Empty("No activity on this date", "Select another day to review transactions and scheduled payments.") }
        }
        items(entries, key = { it.id }) { EntryTile(ledger, it) { detail(it) } }
        items(bills, key = { "due-${it.id}" }) { Tile(it.name, "Scheduled · ${it.frequency?.name ?: "One time"}", pesos(it.amount)) }
        items(payments, key = { "paid-${it.id}" }) { p ->
            Tile(ledger.bills.find { it.id == p.bill }?.name.orEmpty(), "Posted ${dayLabel(p.postedDay)}")
        }
    }
}

@Composable private fun DateCell(day: Int, activity: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(day.toString(), style = MaterialTheme.typography.labelLarge)
        Box(Modifier.size(4.dp).background(if (activity) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent, androidx.compose.foundation.shape.CircleShape))
    }
}
