package com.chriisworkss.pesotrack.ui

import androidx.compose.foundation.layout.*
import android.net.Uri
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.chriisworkss.pesotrack.data.*
import com.chriisworkss.pesotrack.domain.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

@Composable fun Home(ledger: Ledger, month: YearMonth, onMonth: (YearMonth) -> Unit,
    add: (Kind) -> Unit, detail: (Entry) -> Unit, navigate: (String) -> Unit) {
    val balances = remember(ledger) { ledger.balances() }
    val entries = remember(ledger, month) { ledger.inMonth(month) }
    val cash = remember(entries) { totals(entries) }
    val current = LocalDate.now().toEpochDay()
    val budget = ledger.budgets.firstOrNull { it.category == null &&
        maxOf(month.firstDay(), it.startDay) <= minOf(month.lastDay(), it.endDay) &&
        (YearMonth.now() != month || current in it.startDay..it.endDay)
    }
    val recent = remember(ledger, month) { ledger.filtered(EntryFilter(from = month.firstDay(), to = month.lastDay())).take(5) }
    val spending = remember(entries) { entries.filter { it.kind == Kind.Expense }.groupBy { it.category }
        .mapValues { (_, values) -> values.sumOf { it.amount } }.entries.sortedByDescending { it.value }.take(4) }
    val upcoming = ledger.bills.filter { it.active }.sortedBy { it.nextDay }.take(3)
    val goals = ledger.goals.filter { !it.archived }.take(3)
    Page {
        item { MonthPicker(month, onMonth) }
        item {
            Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = Color(0xFF10382C), contentColor = Color(0xFFF2FBF4))) {
                Column(Modifier.padding(21.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Total wallet balance", color = Color(0xFFB8DCCE), style = MaterialTheme.typography.labelLarge)
                    Text(pesos(balances.values.sum()), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                    HorizontalDivider(color = Color(0xFF396457))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text("Income", color = Color(0xFFB8DCCE), style = MaterialTheme.typography.labelMedium)
                            Text(pesos(cash.income), color = Color(0xFFAAF1C9), fontWeight = FontWeight.SemiBold)
                        }
                        Column(Modifier.weight(1f)) {
                            Text("Expenses", color = Color(0xFFB8DCCE), style = MaterialTheme.typography.labelMedium)
                            Text(pesos(cash.expense), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Kind.entries.forEach { kind ->
                    FilledTonalButton({ add(kind) }, Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 3.dp)) {
                        Text(kind.name)
                    }
                }
            }
        }
        item {
            Panel {
                Text("Net cash flow", style = MaterialTheme.typography.labelLarge)
                Text(pesos(cash.net), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                if (budget == null) {
                    TextButton({ navigate("Budgets") }, contentPadding = PaddingValues(horizontal = 0.dp)) { Text("Set a spending budget") }
                } else {
                    val status = ledger.status(budget, current)
                    BudgetProgress(status)
                    Text("${pesos(status.remaining)} remaining · ${pesos(status.daily)} per day")
                }
            }
        }
        item { Section("Recent transactions") { TextButton({ navigate("Transactions") }) { Text("View all") } } }
        if (recent.isEmpty()) item { Empty("No transactions this month", "Add an income, expense, or transfer to start your ledger.") }
        items(recent, key = { it.id }) { EntryTile(ledger, it) { detail(it) } }
        if (spending.isNotEmpty()) {
            item { Section("Top spending categories") }
            items(spending) { (id, amount) ->
                val category = ledger.categories.find { it.id == id }
                Tile(category?.name ?: "Uncategorized", "Monthly expenses", pesos(amount),
                    category?.mark?.glyph.orEmpty(), category?.accent ?: Accent.Emerald)
            }
        }
        item { Section("Wallet balances") { TextButton({ navigate("Wallets") }) { Text("Manage") } } }
        items(ledger.wallets.filter { !it.archived || (balances[it.id] ?: 0) != 0L }, key = { it.id }) {
            Tile(it.name, if (it.archived) "Archived" else it.type.name, pesos(balances[it.id] ?: 0L), it.mark.glyph, it.accent) {
                navigate("wallet/${Uri.encode(it.id)}")
            }
        }
        item { Section("Upcoming bills") { TextButton({ navigate("Bills") }) { Text("View all") } } }
        if (upcoming.isEmpty()) item { Empty("You're up to date", "Unpaid bills and scheduled income will appear here.") }
        items(upcoming, key = { it.id }) { Tile(it.name, dayLabel(it.nextDay), pesos(it.amount)) { navigate("Bills") } }
        item { Section("Savings goals") { TextButton({ navigate("Goals") }) { Text("Manage") } } }
        if (goals.isEmpty()) item { Empty("Make room for a goal", "Track money you have set aside.") }
        items(goals, key = { it.id }) { goal ->
            Panel {
                val saved = ledger.saved(goal.id)
                Text(goal.name, fontWeight = FontWeight.SemiBold)
                Text("${pesos(saved)} of ${pesos(goal.target)}")
                LinearProgressIndicator(progress = { (saved.toDouble() / goal.target).toFloat().coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable fun EntryTile(ledger: Ledger, entry: Entry, onClick: () -> Unit) {
    val wallet = ledger.wallets.find { it.id == entry.wallet }?.name.orEmpty()
    val destination = ledger.wallets.find { it.id == entry.destination }?.name.orEmpty()
    val category = ledger.categories.find { it.id == entry.category }
    val subtitle = if (entry.kind == Kind.Transfer) "$wallet → $destination" else listOfNotNull(category?.name, wallet).joinToString(" · ")
    val amount = when (entry.kind) {
        Kind.Income -> "+${pesos(entry.amount)}"
        Kind.Expense -> "−${pesos(entry.amount)}"
        Kind.Transfer -> pesos(entry.amount)
    }
    Tile(entry.title, "${dayLabel(entry.day)} · $subtitle", amount,
        if (entry.kind == Kind.Transfer) "↔" else category?.mark?.glyph ?: "●", category?.accent ?: Accent.Slate, onClick)
}

@Composable fun Transactions(ledger: Ledger, wallet: String? = null, detail: (Entry) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var filterOpen by rememberSaveable { mutableStateOf(false) }
    var kind by rememberSaveable { mutableStateOf<Kind?>(null) }
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedWallet by rememberSaveable(wallet) { mutableStateOf(wallet) }
    var start by rememberSaveable { mutableStateOf("") }
    var end by rememberSaveable { mutableStateOf("") }
    var order by rememberSaveable { mutableStateOf(EntryOrder.Newest) }
    val dates = remember(start, end) {
        runCatching {
            val from = start.takeIf(String::isNotBlank)?.let(::parseDay)
            val to = end.takeIf(String::isNotBlank)?.let(::parseDay)
            require(from == null || to == null || from <= to) { "The start date must precede the end date." }
            from to to
        }
    }
    val rows = remember(ledger, query, kind, category, selectedWallet, dates, order) {
        dates.getOrNull()?.let { (from, to) -> ledger.filtered(EntryFilter(query, kind, selectedWallet, category, from, to, order)) }.orEmpty()
    }
    Page {
        item { Field("Search transactions", query, { query = it }) }
        item {
            Row {
                FilledTonalButton({ filterOpen = !filterOpen }) { Text(if (filterOpen) "Hide filters" else "Filters & sort") }
                TextButton({ kind = null; category = null; selectedWallet = wallet; start = ""; end = ""; order = EntryOrder.Newest }) {
                    Text("Reset filters")
                }
            }
        }
        if (filterOpen) item {
            Panel {
                Picker("Type", kind?.name ?: "All types", listOf(null to "All types") + Kind.entries.map { it to it.name }) {
                    kind = it; category = null
                }
                if (wallet == null) Picker("Wallet", ledger.wallets.find { it.id == selectedWallet }?.name ?: "All wallets",
                    listOf(null to "All wallets") + ledger.wallets.map { it.id to it.name }) { selectedWallet = it }
                Picker("Category", ledger.categories.find { it.id == category }?.name ?: "All categories",
                    listOf(null to "All categories") + ledger.categories.filter { kind == null || it.kind == kind }
                        .map { it.id to "${it.name} · ${it.kind.name}" }) { category = it }
                Field("From (YYYY-MM-DD)", start, { start = it }, 10)
                Field("Through (YYYY-MM-DD)", end, { end = it }, 10)
                Picker("Sort", order.name, EntryOrder.entries.map { it to it.name }) { order = it }
            }
        }
        dates.exceptionOrNull()?.message?.let { message -> item { Text(message, color = MaterialTheme.colorScheme.error) } }
        if (rows.isEmpty() && dates.isSuccess) item { Empty("No matching transactions", "Add a transaction or adjust the search and filters.") }
        items(rows, key = { it.id }) { EntryTile(ledger, it) { detail(it) } }
    }
}

@Composable fun EntryDetail(ledger: Ledger, entry: Entry, close: () -> Unit, edit: () -> Unit, delete: () -> Unit) {
    var confirm by rememberSaveable { mutableStateOf(false) }
    AlertDialog(onDismissRequest = close, title = { Text(if (confirm) "Delete transaction?" else entry.title) }, text = {
        if (confirm) Text("This transaction will be removed and wallet balances will update.")
        else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(pesos(entry.amount), style = MaterialTheme.typography.headlineMedium)
            Text("${entry.kind.name} · ${dayLabel(entry.day)} at ${minuteLabel(entry.minute)}")
            Text(ledger.wallets.find { it.id == entry.wallet }?.name.orEmpty())
            entry.destination?.let { id -> Text("To ${ledger.wallets.find { it.id == id }?.name.orEmpty()}") }
            entry.category?.let { id -> Text(ledger.categories.find { it.id == id }?.name.orEmpty()) }
            if (entry.notes.isNotBlank()) Text(entry.notes)
        }
    }, confirmButton = {
        TextButton(if (confirm) delete else edit) { Text(if (confirm) "Delete" else "Edit") }
    }, dismissButton = {
        Row {
            if (!confirm) TextButton({ confirm = true }) { Text("Delete") }
            TextButton(if (confirm) ({ confirm = false }) else close) { Text(if (confirm) "Cancel" else "Close") }
        }
    })
}

@Composable fun Form(title: String, close: () -> Unit, action: String = "Save",
    submit: suspend () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(onDismissRequest = { if (!busy) close() }, title = { Text(title) }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            androidx.compose.foundation.lazy.LazyColumn(Modifier.heightIn(max = 440.dp)) {
                item { Column(verticalArrangement = Arrangement.spacedBy(8.dp), content = content) }
            }
        }
    }, confirmButton = {
        Button(onClick = {
            busy = true
            error = null
            scope.launch {
                try { submit(); close() }
                catch (cancelled: CancellationException) { throw cancelled }
                catch (invalid: IllegalArgumentException) { error = invalid.message ?: "Check the fields and try again." }
                catch (_: Exception) { error = "Could not save changes. Try again." }
                finally { busy = false }
            }
        }, enabled = !busy) { Text(if (busy) "Working…" else action) }
    }, dismissButton = { TextButton(close, enabled = !busy) { Text("Cancel") } },
        properties = DialogProperties(dismissOnBackPress = !busy, dismissOnClickOutside = !busy))
}

@Composable fun EntryForm(ledger: Ledger, initialKind: Kind, existing: Entry?, repo: LedgerRepository, close: () -> Unit) {
    var kind by rememberSaveable { mutableStateOf(existing?.kind ?: initialKind) }
    var title by rememberSaveable { mutableStateOf(existing?.title.orEmpty()) }
    var amount by rememberSaveable { mutableStateOf(existing?.let { decimal(it.amount) }.orEmpty()) }
    val activeWallets = ledger.wallets.filter { !it.archived }
    var wallet by rememberSaveable { mutableStateOf(existing?.wallet ?: activeWallets.firstOrNull()?.id.orEmpty()) }
    var destination by rememberSaveable { mutableStateOf(existing?.destination.orEmpty()) }
    var category by rememberSaveable { mutableStateOf(existing?.category.orEmpty()) }
    var day by rememberSaveable { mutableStateOf(existing?.let { dayLabel(it.day) } ?: LocalDate.now().toString()) }
    var time by rememberSaveable { mutableStateOf(existing?.let { minuteLabel(it.minute) } ?: LocalTime.now().withSecond(0).withNano(0).toString()) }
    var notes by rememberSaveable { mutableStateOf(existing?.notes.orEmpty()) }
    val wallets = ledger.wallets.filter { !it.archived || it.id == existing?.wallet || it.id == existing?.destination }
    val categories = ledger.categories.filter { it.kind == kind && (!it.archived || it.id == existing?.category) }
    Form(if (existing == null) "Add transaction" else "Edit transaction", close, submit = {
        require(title.isNotBlank()) { "Enter a title." }
        repo.save(Entry(existing?.id ?: newId(), kind, parseMoney(amount), title.trim(), wallet,
            destination.takeIf { kind == Kind.Transfer }, category.takeIf { kind != Kind.Transfer },
            parseDay(day), parseMinute(time), notes.trim()))
    }) {
        Picker("Type", kind.name, Kind.entries.map { it to it.name }) { kind = it; category = "" }
        Field("Title", title, { title = it })
        Field("Amount (PHP)", amount, { amount = it }, 16, KeyboardType.Decimal)
        Picker(if (kind == Kind.Transfer) "From wallet" else "Wallet", wallets.find { it.id == wallet }?.name ?: "Select wallet",
            wallets.map { it.id to it.name }) { wallet = it; if (destination == it) destination = "" }
        if (kind == Kind.Transfer) {
            Picker("To wallet", wallets.find { it.id == destination }?.name ?: "Select wallet",
                wallets.filter { it.id != wallet }.map { it.id to it.name }) { destination = it }
            if (wallets.size < 2) Text("Create another wallet in More → Wallets first.")
        } else Picker("Category", categories.find { it.id == category }?.name ?: "Select category",
            categories.map { it.id to it.name }) { category = it }
        Field("Date (YYYY-MM-DD)", day, { day = it }, 10)
        Field("Time (HH:MM)", time, { time = it }, 5)
        Field("Notes (optional)", notes, { notes = it }, 2000, multiline = true)
    }
}

@Composable fun Wallets(ledger: Ledger, edit: (Wallet) -> Unit, history: (Wallet) -> Unit) {
    val balances = remember(ledger) { ledger.balances() }
    Page {
        item { Panel { Text("Combined balance"); Text(pesos(balances.values.sum()), style = MaterialTheme.typography.headlineMedium) } }
        items(ledger.wallets, key = { it.id }) { wallet ->
            Panel {
                Tile(wallet.name, if (wallet.archived) "Archived · ${wallet.type.name}" else wallet.type.name,
                    pesos(balances[wallet.id] ?: 0L), wallet.mark.glyph, wallet.accent) { history(wallet) }
                Row {
                    TextButton({ history(wallet) }) { Text("History") }
                    TextButton({ edit(wallet) }) { Text("Edit wallet") }
                }
            }
        }
    }
}

@Composable fun WalletForm(ledger: Ledger, existing: Wallet?, repo: LedgerRepository, close: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(existing?.name.orEmpty()) }
    var type by rememberSaveable { mutableStateOf(existing?.type ?: WalletType.Cash) }
    var opening by rememberSaveable { mutableStateOf(existing?.let { decimal(it.opening) } ?: "0") }
    var accent by rememberSaveable { mutableStateOf(existing?.accent ?: Accent.Emerald) }
    var mark by rememberSaveable { mutableStateOf(existing?.mark ?: Mark.Circle) }
    var archived by rememberSaveable { mutableStateOf(existing?.archived ?: false) }
    Form(if (existing == null) "New wallet" else "Edit wallet", close, submit = {
        require(name.isNotBlank()) { "Enter a wallet name." }
        require(!archived || ledger.wallets.any { !it.archived && it.id != existing?.id }) { "Keep at least one active wallet." }
        require(!archived || ledger.bills.none { it.active && it.wallet == existing?.id }) {
            "Move or deactivate this wallet's scheduled payments before archiving."
        }
        repo.save(Wallet(existing?.id ?: newId(), name.trim(), type, parseMoney(opening, signed = true), accent, mark, archived))
    }) {
        Field("Name", name, { name = it })
        Picker("Wallet type", type.name, WalletType.entries.map { it to it.name }) { type = it }
        Field("Opening balance (PHP)", opening, { opening = it }, 16)
        Picker("Color", accent.name, Accent.entries.map { it to it.name }) { accent = it }
        Picker("Icon", "${mark.glyph} ${mark.name}", Mark.entries.map { it to "${it.glyph} ${it.name}" }) { mark = it }
        if (existing != null) SwitchRow("Archive wallet", archived) { archived = it }
    }
}

@Composable fun Categories(ledger: Ledger, edit: (Category) -> Unit) {
    Page {
        for (kind in listOf(Kind.Expense, Kind.Income)) {
            item { Section(kind.name + " categories") }
            items(ledger.categories.filter { it.kind == kind }, key = { it.id }) { category ->
                Tile(category.name, if (category.archived) "Archived" else "Category", glyph = category.mark.glyph,
                    accent = category.accent) { edit(category) }
            }
        }
    }
}

@Composable fun CategoryForm(ledger: Ledger, existing: Category?, repo: LedgerRepository, close: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(existing?.name.orEmpty()) }
    var kind by rememberSaveable { mutableStateOf(existing?.kind ?: Kind.Expense) }
    var accent by rememberSaveable { mutableStateOf(existing?.accent ?: Accent.Indigo) }
    var mark by rememberSaveable { mutableStateOf(existing?.mark ?: Mark.Diamond) }
    var archived by rememberSaveable { mutableStateOf(existing?.archived ?: false) }
    Form(if (existing == null) "New category" else "Edit category", close, submit = {
        require(name.isNotBlank()) { "Enter a category name." }
        require(ledger.categories.none { it.kind == kind && it.id != existing?.id && it.name.equals(name.trim(), true) }) {
            "A category with this name already exists."
        }
        require(!archived || ledger.bills.none { it.active && it.category == existing?.id }) {
            "Move or deactivate this category's scheduled payments before archiving."
        }
        repo.save(Category(existing?.id ?: newId(), name.trim(), kind, accent, mark, archived))
    }) {
        Field("Name", name, { name = it })
        if (existing == null) Picker("Type", kind.name, listOf(Kind.Expense, Kind.Income).map { it to it.name }) { kind = it }
        Picker("Color", accent.name, Accent.entries.map { it to it.name }) { accent = it }
        Picker("Icon", "${mark.glyph} ${mark.name}", Mark.entries.map { it to "${it.glyph} ${it.name}" }) { mark = it }
        if (existing != null) SwitchRow("Archive category", archived) { archived = it }
    }
}
