package com.chriisworkss.pesotrack.ui

import androidx.compose.foundation.*
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.clip
import com.chriisworkss.pesotrack.data.*
import com.chriisworkss.pesotrack.domain.*
import java.time.LocalDate
import java.time.YearMonth

internal fun Ledger.budgetsIn(month: YearMonth) = budgets.filter {
    it.startDay <= month.lastDay() && it.endDay >= month.firstDay()
}

@Composable fun Home(ledger: Ledger, month: YearMonth, onMonth: (YearMonth) -> Unit,
    add: (Kind) -> Unit, detail: (Entry) -> Unit, navigate: (String) -> Unit,
    hidden: Boolean, onVisibility: () -> Unit, setup: SetupActions?, newBudget: () -> Unit) {
    val today = LocalDate.now().toEpochDay()
    val balances = remember(ledger) { ledger.balances() }
    val entries = remember(ledger, month) { ledger.inMonth(month) }
    val totals = remember(entries) { totals(entries) }
    val recent = remember(ledger, month) {
        ledger.filtered(EntryFilter(from = month.firstDay(), to = month.lastDay())).take(5)
    }
    val byDay = remember(entries, month) { dailyExpenses(entries, month.firstDay(), month.lastDay()) }
    val categories = remember(entries) {
        entries.filter { it.kind == Kind.Expense }.groupBy(Entry::category)
            .map { (id, rows) -> id to rows.sumOf(Entry::amount) }.sortedByDescending { it.second }.take(4)
    }
    var showCategories by rememberSaveable { mutableStateOf(false) }
    val bills = ledger.bills.filter(Bill::active).sortedBy(Bill::nextDay).take(3)
    val goals = ledger.goals.filterNot(Goal::archived).take(3)
    val budget = ledger.budgetsIn(month).filter { it.category == null }
        .minByOrNull { if (today in it.startDay..it.endDay) 0L else kotlin.math.abs(it.startDay - today) }
    BalanceMask(hidden) {
        Page {
            item {
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    if (maxWidth >= 330.dp && LocalDensity.current.fontScale <= 1.25f) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("Overview", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
                            MonthPicker(month, onMonth)
                        }
                    } else MonthPicker(month, onMonth)
                }
            }
            item { BalanceHero(balances.values.sum(), totals, hidden, onVisibility) }
            item { QuickActions(add) }
            if (setup != null) item { SetupChecklist(ledger, setup) }
            item {
                Panel {
                    Section("Monthly budget") { TextButton({ navigate("Budgets") }) { Text("View budgets") } }
                    if (budget != null) {
                        val status = ledger.status(budget, today)
                        if (!hidden) Text(
                            if (status.overspent) "${pesos(-status.remaining)} over budget" else "${pesos(status.remaining)} left",
                            style = MaterialTheme.typography.titleLarge
                        )
                        BudgetProgress(status, hidden)
                        if (!hidden && status.daily > 0L) Text("${pesos(status.daily)} available per day",
                            style = MaterialTheme.typography.bodySmall)
                    } else {
                        Text("Set a spending limit for this month.", color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium)
                        TextButton(newBudget) { PIcon(PesoIcon.Plus); Spacer(Modifier.width(6.dp)); Text("Create budget") }
                    }
                }
            }
            item { Section("Recent transactions") { TextButton({ navigate("Transactions") }) { Text("View all") } } }
            if (recent.isEmpty()) item {
                Empty("No transactions this month", "Record an income, expense, or transfer.", PesoIcon.Ledger,
                    "Record expense") { add(Kind.Expense) }
            }
            items(recent, key = { "entry-${it.id}" }) { EntryTile(ledger, it) { detail(it) } }
            item {
                Panel {
                    Section("Spending trend") { TextButton({ navigate("Insights") }) { Text("View insights") } }
                    if (hidden) Text("Spending amounts hidden", style = MaterialTheme.typography.bodyMedium)
                    else if (totals.expense == 0L) Text("Your first expense will appear here.", style = MaterialTheme.typography.bodyMedium)
                    else {
                        TrendChart(byDay, expenseTone(), "Daily spending in ${monthLabel(month)}")
                        AxisLabels(dateLabel(month.firstDay()), dateLabel(month.lastDay()))
                        TextButton({ showCategories = !showCategories }) {
                            Text(if (showCategories) "Hide top categories" else "Show top categories")
                        }
                        AnimatedVisibility(showCategories) {
                            Column {
                                categories.forEach { (id, amount) ->
                                    val category = ledger.categories.find { it.id == id }
                                    Tile(category?.name ?: "Uncategorized", "Monthly expenses", pesos(amount),
                                        category?.icon(), category?.accent ?: Accent.Slate)
                                }
                            }
                        }
                    }
                }
            }
            item { Section("Wallets") { TextButton({ navigate("Wallets") }) { Text("Manage") } } }
            items(ledger.wallets.filter { !it.archived || balances[it.id] != 0L }, key = { "wallet-${it.id}" }) { wallet ->
                Tile(wallet.name, if (wallet.archived) "Archived" else wallet.type.name,
                    pesos(balances[wallet.id] ?: 0L), wallet.icon(), wallet.accent, chevron = true) {
                    navigate("wallet/${android.net.Uri.encode(wallet.id)}")
                }
            }
            item { Section("Upcoming bills") { TextButton({ navigate("Bills") }) { Text("View all") } } }
            if (bills.isEmpty()) item {
                Empty("No upcoming bills", "Scheduled payments will appear here.", PesoIcon.Receipt)
            }
            items(bills, key = { "bill-${it.id}" }) { bill ->
                val date = if (bill.nextDay < today) "Overdue · ${dateLabel(bill.nextDay)}" else "Due ${dateLabel(bill.nextDay)}"
                Tile(bill.name, date, pesos(bill.amount), PesoIcon.Receipt, Accent.Amber,
                    amountColor = if (bill.nextDay < today) warningTone() else Color.Unspecified) { navigate("Bills") }
            }
            item { Section("Savings goals") { TextButton({ navigate("Goals") }) { Text("Manage") } } }
            if (goals.isEmpty()) item {
                Empty("No savings goals", "Set a goal and follow your progress.", PesoIcon.Goal)
            }
            items(goals, key = { "goal-${it.id}" }) { goal ->
                val saved = ledger.saved(goal.id)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Tile(goal.name, "Target ${pesos(goal.target)}", pesos(saved), PesoIcon.Goal, Accent.Indigo, chevron = true) {
                        navigate("goal/${android.net.Uri.encode(goal.id)}")
                    }
                    if (!hidden) Meter((saved.toDouble() / goal.target).toFloat())
                }
            }
        }
    }
}

@Composable private fun BalanceHero(balance: Long, totals: FlowTotals, hidden: Boolean, onVisibility: () -> Unit) {
    val ink = Color(0xFFF0F7FD)
    val muted = Color(0xFFB8C9D6)
    Box(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.extraLarge)
        .background(Brush.linearGradient(listOf(Color(0xFF203042), Color(0xFF111C28))))
        .border(1.dp, Color(0xFF354859), MaterialTheme.shapes.extraLarge)) {
        Canvas(Modifier.matchParentSize()) {
            for (ring in 1..3) drawCircle(Color(0xFF8DE9C4).copy(alpha = .065f),
                radius = (24 + ring * 19).dp.toPx(), center = Offset(size.width - 22.dp.toPx(), 17.dp.toPx()),
                style = Stroke(1.dp.toPx()))
        }
        CompositionLocalProvider(LocalContentColor provides ink) {
            Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 5.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Total wallet balance", Modifier.weight(1f), color = muted, style = MaterialTheme.typography.labelLarge)
                    IconButton(onVisibility) {
                        PIcon(if (hidden) PesoIcon.EyeOff else PesoIcon.Eye, if (hidden) "Show balances" else "Hide balances",
                            Modifier.size(21.dp), muted)
                    }
                }
                animatedBalance(balance)
                Text("Net cash flow  ${pesos(totals.net)}", color = muted, style = MaterialTheme.typography.labelMedium)
                HorizontalDivider(Modifier.padding(vertical = 6.dp), color = Color(0xFF354859))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CashMetric("Income", totals.income, PesoIcon.Income, Color(0xFF34D399), Modifier.weight(1f))
                    CashMetric("Expenses", totals.expense, PesoIcon.Expense, Color(0xFFF87171), Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable private fun CashMetric(label: String, amount: Long, icon: PesoIcon, tone: Color, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            PIcon(icon, modifier = Modifier.size(16.dp), tint = tone)
            Text(label, color = Color(0xFFB8C9D6), style = MaterialTheme.typography.labelMedium)
        }
        Text(pesos(amount), color = tone, style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"))
    }
}

@Composable private fun QuickActions(add: (Kind) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Kind.entries.forEach { kind ->
            val label = if (kind == Kind.Transfer) "Transfer" else kind.name
            Column(Modifier.weight(1f).clip(MaterialTheme.shapes.medium)
                .clickable(role = Role.Button, onClick = { add(kind) })
                .padding(vertical = 7.dp, horizontal = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Symbol(kind.icon(), kind.tone(), box = 36)
                Text(label, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
