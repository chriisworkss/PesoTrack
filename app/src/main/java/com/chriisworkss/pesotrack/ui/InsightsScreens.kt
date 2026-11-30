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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.chriisworkss.pesotrack.data.*
import com.chriisworkss.pesotrack.domain.*
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs

@Composable fun Insights(ledger: Ledger, month: YearMonth, change: (YearMonth) -> Unit) {
    val monthEntries = remember(ledger, month) { ledger.inMonth(month) }
    val current = remember(monthEntries) { totals(monthEntries) }
    val prior = remember(ledger, month) { totals(ledger.inMonth(month.minusMonths(1))) }
    val spending = remember(monthEntries) { monthEntries.filter { it.kind == Kind.Expense } }
    val first = month.atDay(1).dayOfWeek.value
    val offset = if (LocalSettings.current.monday) first - 1 else first % 7
    var interval by rememberSaveable { mutableStateOf("Weekly") }
    val periods = remember(ledger, month, spending, interval, offset) {
        when (interval) {
            "Daily" -> spending.groupBy { it.day }.toSortedMap()
                .map { (day, rows) -> dayLabel(day) to rows.sumOf { it.amount } }
            "Monthly" -> (5L downTo 0L).map { delta ->
                val period = month.minusMonths(delta)
                monthLabel(period) to totals(ledger.inMonth(period)).expense
            }
            else -> spending.groupBy { ((it.day - month.firstDay()) + offset) / 7 + 1 }.toSortedMap()
                .map { (week, rows) -> "Week $week" to rows.sumOf { it.amount } }
        }
    }
    val categories = remember(spending, ledger.categories) {
        spending.groupBy { it.category }.map { (id, rows) ->
            (ledger.categories.find { it.id == id }?.name ?: "Uncategorized") to rows.sumOf { it.amount }
        }.sortedByDescending { it.second }
    }
    val balances = remember(ledger) { ledger.balances() }
    val budgets = ledger.budgets.filter { it.startDay <= month.lastDay() && it.endDay >= month.firstDay() }
    Page {
        item { MonthPicker(month, change) }
        item {
            Panel {
                Text("Income vs. expenses", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Bars(listOf("Income" to current.income, "Expenses" to current.expense))
                Text("Net cash flow  ${pesos(current.net)}", fontWeight = FontWeight.SemiBold)
                Text("${monthLabel(month.minusMonths(1))} · income ${pesos(prior.income)} · expenses ${pesos(prior.expense)}")
            }
        }
        item {
            Panel {
                Text("Spending trends", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Picker("Group by", interval, listOf("Daily", "Weekly", "Monthly").map { it to it }) { interval = it }
                if (periods.all { it.second == 0L }) Text("No expenses in this time range.")
                else Bars(periods)
            }
        }
        item {
            Panel {
                Text("Category distribution", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (categories.isEmpty()) Text("Expense categories appear after you record spending.")
                else {
                    Text("Highest expense · ${categories.first().first}", style = MaterialTheme.typography.labelLarge)
                    Bars(categories, current.expense)
                }
            }
        }
        item {
            Panel {
                Text("Wallet distribution", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Bars(ledger.wallets.map { it.name to (balances[it.id] ?: 0) })
            }
        }
        item { Section("Budget performance") }
        if (budgets.isEmpty()) item { Empty("No budgets for this month", "Create a budget to compare spending with your limits.") }
        items(budgets, key = { it.id }) { budget ->
            Panel {
                Text(ledger.categories.find { it.id == budget.category }?.name ?: "Overall spending")
                BudgetProgress(ledger.status(budget, LocalDate.now().toEpochDay()))
            }
        }
    }
}

@Composable private fun Bars(bars: List<Pair<String, Long>>, shareOf: Long? = null) {
    val max = (shareOf ?: bars.maxOfOrNull { abs(it.second) } ?: 0).coerceAtLeast(1)
    bars.forEach { (label, value) ->
        val ratio = (abs(value).toDouble() / max).toFloat().coerceIn(0f, 1f)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            Text(pesos(value), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        }
        Box(Modifier.fillMaxWidth().height(8.dp).background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(5.dp))) {
            Box(Modifier.fillMaxWidth(ratio).fillMaxHeight()
                .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(5.dp)))
        }
    }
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
        Text(if (activity) "•" else " ", style = MaterialTheme.typography.labelSmall)
    }
}
