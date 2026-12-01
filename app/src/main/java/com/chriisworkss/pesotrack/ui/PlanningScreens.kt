package com.chriisworkss.pesotrack.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.chriisworkss.pesotrack.data.*
import com.chriisworkss.pesotrack.domain.*
import java.time.LocalDate
import java.time.YearMonth

@Composable fun Budgets(ledger: Ledger, month: YearMonth, change: (YearMonth) -> Unit,
    create: () -> Unit, edit: (Budget) -> Unit) {
    val now = LocalDate.now().toEpochDay()
    val budgets = remember(ledger.budgets, month) { ledger.budgetsIn(month).sortedBy(Budget::startDay) }
    val overall = budgets.filter { it.category == null }
    val current = overall.firstOrNull { now in it.startDay..it.endDay } ?: overall.firstOrNull()
    val priorMonth = month.minusMonths(1)
    val prior = totals(ledger.inMonth(priorMonth))
    val priorOverall = ledger.budgetsIn(priorMonth).firstOrNull { it.category == null }
    val spending = totals(ledger.inMonth(month)).expense
    Page {
        item { MonthPicker(month, change) }
        item {
            Panel {
                Section("Monthly overview")
                if (current == null) {
                    Text(pesos(spending), style = MaterialTheme.typography.headlineLarge)
                    Text("Spent in ${monthLabel(month)}", style = MaterialTheme.typography.bodySmall)
                    TextButton(create) { Text("Set an overall budget") }
                } else {
                    val status = ledger.status(current, now)
                    Text(if (status.overspent) "Over budget" else "Remaining budget",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
                    Text(pesos(kotlin.math.abs(status.remaining)), style = MaterialTheme.typography.headlineLarge,
                        color = if (status.overspent) expenseTone() else MaterialTheme.colorScheme.onSurface)
                    BudgetProgress(status)
                    if (status.daily > 0L) Text("${pesos(status.daily)} available per day", style = MaterialTheme.typography.bodySmall)
                    TextButton({ edit(current) }) { Text("Edit overall budget") }
                }
                HorizontalDivider()
                Text("Previous month spending  ${pesos(prior.expense)}", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                priorOverall?.let {
                    val status = ledger.status(it, priorMonth.lastDay())
                    Text("Previous overall limit  ${pesos(status.spent)} of ${pesos(status.limit)}",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        val other = budgets.filter { it.id != current?.id }
        item { Section("Budget limits") { TextButton(create) { Text("Add budget") } } }
        if (other.isEmpty()) item {
            Empty("No additional limits", "Give a category its own spending target.", PesoIcon.Budget,
                "Create a limit", create)
        }
        items(other, key = { it.id }) { budget ->
            val category = ledger.categories.find { it.id == budget.category }
            val status = remember(ledger, budget, now) { ledger.status(budget, now) }
            Panel {
                Tile(category?.name ?: "Overall spending",
                    "${dateLabel(budget.startDay)} to ${dateLabel(budget.endDay)}",
                    icon = category?.icon() ?: PesoIcon.Budget, accent = category?.accent ?: Accent.Indigo,
                    chevron = true) { edit(budget) }
                BudgetProgress(status)
                Text(if (status.overspent) "${pesos(-status.remaining)} over budget" else "${pesos(status.remaining)} left",
                    style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable fun BudgetForm(ledger: Ledger, month: YearMonth, existing: Budget?, repo: LedgerRepository, close: () -> Unit, remove: (Budget) -> Unit) {
    var category by rememberSaveable { mutableStateOf(existing?.category) }
    var limit by rememberSaveable { mutableStateOf(existing?.let { decimal(it.limit) }.orEmpty()) }
    var start by rememberSaveable { mutableStateOf(dayLabel(existing?.startDay ?: month.firstDay())) }
    var end by rememberSaveable { mutableStateOf(dayLabel(existing?.endDay ?: month.lastDay())) }
    var custom by rememberSaveable {
        mutableStateOf(existing != null && (existing.startDay != month.firstDay() || existing.endDay != month.lastDay()))
    }
    Form(if (existing == null) "New budget" else "Edit budget", close, sheet = true, submit = {
        repo.save(Budget(existing?.id ?: newId(), category, parseDay(start), parseDay(end), parseMoney(limit.trimEnd('.'), zero = true)))
    }) {
        Picker("Scope", ledger.categories.find { it.id == category }?.name ?: "Overall spending",
            listOf(null to "Overall spending") + ledger.categories.filter { it.kind == Kind.Expense && (!it.archived || it.id == category) }
                .map { it.id to it.name }) { category = it }
        AmountField("Limit (PHP)", limit) { limit = it }
        SwitchRow("Custom dates", custom) {
            custom = it
            if (!it) { start = dayLabel(month.firstDay()); end = dayLabel(month.lastDay()) }
        }
        androidx.compose.animation.AnimatedVisibility(custom) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Field("Start (YYYY-MM-DD)", start, { start = it }, 10)
                Field("End (YYYY-MM-DD)", end, { end = it }, 10)
            }
        }
        if (!custom) Text(monthLabel(month), style = MaterialTheme.typography.bodySmall)
        if (existing != null) TextButton({ remove(existing) }) { Text("Remove budget") }
    }
}

@Composable fun Goals(ledger: Ledger, open: (Goal) -> Unit) {
    Page {
        if (ledger.goals.isEmpty()) item { Empty("No savings goals", "Set a target and record allocations as you save.", PesoIcon.Goal) }
        items(ledger.goals.sortedBy { it.archived }, key = { it.id }) { goal ->
            val saved = ledger.saved(goal.id)
            Panel {
                Tile(goal.name, when {
                    goal.archived -> "Archived"
                    saved >= goal.target -> "Completed"
                    else -> "Due ${dayLabel(goal.dueDay)}"
                }, pesos(saved), PesoIcon.Goal, Accent.Indigo, chevron = true) { open(goal) }
                GoalProgress(goal, saved)
                TextButton({ open(goal) }, contentPadding = PaddingValues(horizontal = 0.dp)) { Text("View goal") }
            }
        }
    }
}

@Composable fun GoalProgress(goal: Goal, saved: Long) {
    Meter((saved.toDouble() / goal.target).toFloat(), incomeTone())
    Text("${percentage(saved, goal.target)}% saved · ${pesos((goal.target - saved).coerceAtLeast(0))} remaining")
}

@Composable fun GoalHistory(ledger: Ledger, goal: Goal, contribute: () -> Unit, edit: () -> Unit, remove: (Contribution) -> Unit) {
    val contributions = ledger.contributions.filter { it.goal == goal.id }.sortedByDescending { it.day }
    Page {
        item {
            Panel {
                Text("${pesos(ledger.saved(goal.id))} of ${pesos(goal.target)}", style = MaterialTheme.typography.headlineSmall)
                GoalProgress(goal, ledger.saved(goal.id))
                Text(if (goal.archived) "Archived" else "Target date · ${dayLabel(goal.dueDay)}")
                Text("Savings allocations leave your wallet balances and expenses unchanged.", style = MaterialTheme.typography.bodyMedium)
                Row {
                    if (!goal.archived) Button(contribute) { Text("Add contribution") }
                    TextButton(edit) { Text("Edit goal") }
                }
            }
        }
        item { Section("Contribution history") }
        if (contributions.isEmpty()) item { Empty("No contributions yet", "Record an allocation when you set money aside.") }
        items(contributions, key = { it.id }) { Tile(dayLabel(it.day), "Tap to manage", pesos(it.amount)) { remove(it) } }
    }
}

@Composable fun GoalForm(existing: Goal?, repo: LedgerRepository, close: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(existing?.name.orEmpty()) }
    var target by rememberSaveable { mutableStateOf(existing?.let { decimal(it.target) }.orEmpty()) }
    var date by rememberSaveable { mutableStateOf(existing?.let { dayLabel(it.dueDay) } ?: LocalDate.now().plusMonths(1).toString()) }
    var archived by rememberSaveable { mutableStateOf(existing?.archived ?: false) }
    Form(if (existing == null) "New savings goal" else "Edit savings goal", close, sheet = true, submit = {
        require(name.isNotBlank()) { "Enter a goal name." }
        repo.save(Goal(existing?.id ?: newId(), name.trim(), parseMoney(target.trimEnd('.')), parseDay(date), archived))
    }) {
        Field("Name", name, { name = it })
        AmountField("Target amount (PHP)", target) { target = it }
        Field("Target date (YYYY-MM-DD)", date, { date = it }, 10)
        if (existing != null) SwitchRow("Archive goal", archived) { archived = it }
    }
}

@Composable fun ContributionForm(goal: Goal, repo: LedgerRepository, close: () -> Unit) {
    var amount by rememberSaveable { mutableStateOf("") }
    var date by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    Form("Add contribution", close, sheet = true, submit = {
        repo.save(Contribution(newId(), goal.id, parseMoney(amount.trimEnd('.')), parseDay(date)))
    }) {
        AmountField("Amount (PHP)", amount) { amount = it }
        Field("Date (YYYY-MM-DD)", date, { date = it }, 10)
    }
}

@Composable fun Bills(ledger: Ledger, edit: (Bill) -> Unit, pay: (Bill) -> Unit) {
    val today = LocalDate.now().toEpochDay()
    val bills = ledger.bills.sortedWith(compareBy<Bill> { !it.active }.thenBy { it.nextDay })
    val payments = ledger.payments.sortedByDescending { it.postedDay }.take(50)
    Page {
        if (bills.isEmpty()) item { Empty("No scheduled payments", "Track bills, subscriptions, and recurring income.", PesoIcon.Receipt) }
        items(bills, key = { it.id }) { bill ->
            Panel {
                Text(bill.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("${pesos(bill.amount)} · ${if (bill.subscription) "Subscription" else bill.kind.name} · ${bill.frequency?.name ?: "One time"}")
                val state = when {
                    !bill.active && ledger.payments.any { it.bill == bill.id && it.dueDay == bill.nextDay } -> "Paid"
                    !bill.active -> "Inactive"
                    bill.nextDay < today -> "Overdue"
                    else -> "Unpaid"
                }
                Text("$state · ${dayLabel(bill.nextDay)}${if (bill.automatic) " · Auto-post" else ""}")
                Row {
                    if (bill.active) FilledTonalButton({ pay(bill) }) {
                        Text(if (bill.kind == Kind.Income) "Record received" else "Mark paid")
                    }
                    TextButton({ edit(bill) }) { Text("Edit") }
                }
            }
        }
        if (payments.isNotEmpty()) item { Section("Payment history") }
        items(payments, key = { it.id }) { p ->
            Tile(ledger.bills.find { it.id == p.bill }?.name.orEmpty(), "Due ${dayLabel(p.dueDay)} · posted ${dayLabel(p.postedDay)}")
        }
    }
}

@Composable fun BillForm(ledger: Ledger, bill: Bill?, repo: LedgerRepository, close: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(bill?.name.orEmpty()) }
    var kind by rememberSaveable { mutableStateOf(bill?.kind ?: Kind.Expense) }
    var amount by rememberSaveable { mutableStateOf(bill?.let { decimal(it.amount) }.orEmpty()) }
    var wallet by rememberSaveable { mutableStateOf(bill?.wallet ?: ledger.wallets.firstOrNull { !it.archived }?.id.orEmpty()) }
    var category by rememberSaveable { mutableStateOf(bill?.category.orEmpty()) }
    var next by rememberSaveable { mutableStateOf(bill?.let { dayLabel(it.nextDay) } ?: LocalDate.now().toString()) }
    var frequency by rememberSaveable { mutableStateOf(bill?.frequency) }
    var subscription by rememberSaveable { mutableStateOf(bill?.subscription ?: false) }
    var automatic by rememberSaveable { mutableStateOf(bill?.automatic ?: false) }
    var active by rememberSaveable { mutableStateOf(bill?.active ?: true) }
    val wallets = ledger.wallets.filter { !it.archived || it.id == bill?.wallet }
    val categories = ledger.categories.filter { it.kind == kind && (!it.archived || it.id == bill?.category) }
    Form(if (bill == null) "Schedule payment" else "Edit schedule", close, sheet = true, submit = {
        val date = parseDay(next)
        require(name.isNotBlank()) { "Enter a name." }
        require(!active || (wallets.any { it.id == wallet && !it.archived } && categories.any { it.id == category && !it.archived })) {
            "Active schedules require an active wallet and category."
        }
        require(!active || ledger.payments.none { it.bill == bill?.id && it.dueDay == date }) {
            "This occurrence was already posted. Choose a new due date."
        }
        val anchor = if (bill != null && bill.nextDay == date && bill.frequency == frequency) bill.firstDay else date
        repo.save(Bill(bill?.id ?: newId(), name.trim(), kind, parseMoney(amount.trimEnd('.')), wallet, category,
            anchor, date, frequency, subscription && kind == Kind.Expense, automatic, active))
    }) {
        Picker("Type", kind.name, listOf(Kind.Expense, Kind.Income).map { it to it.name }) { kind = it; category = "" }
        Field("Name", name, { name = it })
        AmountField("Amount (PHP)", amount) { amount = it }
        Picker("Wallet", wallets.find { it.id == wallet }?.name ?: "Select wallet", wallets.map { it.id to it.name }) { wallet = it }
        Picker("Category", categories.find { it.id == category }?.name ?: "Select category",
            categories.map { it.id to it.name }) { category = it }
        Field("Next due (YYYY-MM-DD)", next, { next = it }, 10)
        Picker("Repeat", frequency?.name ?: "One time", listOf(null to "One time") + Frequency.entries.map { it to it.name }) { frequency = it }
        if (kind == Kind.Expense) SwitchRow("Subscription", subscription) { subscription = it }
        SwitchRow("Automatically post when due", automatic) { automatic = it }
        if (bill != null) SwitchRow("Active schedule", active) { active = it }
    }
}
