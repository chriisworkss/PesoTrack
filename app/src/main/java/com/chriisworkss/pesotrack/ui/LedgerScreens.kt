package com.chriisworkss.pesotrack.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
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

@Composable fun EntryTile(ledger: Ledger, entry: Entry, showDate: Boolean = false, onClick: () -> Unit) {
    val wallet = ledger.wallets.find { it.id == entry.wallet }?.name.orEmpty()
    val destination = ledger.wallets.find { it.id == entry.destination }?.name.orEmpty()
    val category = ledger.categories.find { it.id == entry.category }
    val detail = if (entry.kind == Kind.Transfer) "$wallet to $destination"
        else listOfNotNull(category?.name, wallet).joinToString(" · ")
    val value = pesos(entry.amount)
    val amount = if (value == "Hidden") value else when (entry.kind) {
        Kind.Income -> "+$value"
        Kind.Expense -> "−$value"
        Kind.Transfer -> value
    }
    Tile(entry.title, if (showDate) "${dateLabel(entry.day)} · $detail" else detail, amount, category?.icon() ?: entry.kind.icon(),
        category?.accent ?: Accent.Slate, amountColor = entry.kind.tone(), click = onClick)
}

@Composable fun Transactions(ledger: Ledger, wallet: String? = null, add: (() -> Unit)? = null, detail: (Entry) -> Unit) {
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
    val filters = listOf(kind != null, category != null, selectedWallet != wallet, start.isNotBlank(), end.isNotBlank(),
        order != EntryOrder.Newest).count { it }
    val groups = remember(rows, order) {
        val byDay = rows.groupBy(Entry::day)
        if (order == EntryOrder.Oldest) byDay.toSortedMap() else byDay.toSortedMap(compareByDescending { it })
    }
    Page {
        item {
            Field("Search transactions", query, { query = it }, icon = PesoIcon.Search)
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilledTonalButton({ filterOpen = !filterOpen }, contentPadding = PaddingValues(horizontal = 12.dp)) {
                    PIcon(PesoIcon.Filter, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (filterOpen) "Hide filters" else if (filters == 0) "Filters & sort" else "Filters ($filters)")
                }
                if (filters > 0) TextButton({
                    kind = null; category = null; selectedWallet = wallet; start = ""; end = ""; order = EntryOrder.Newest
                }) { Text("Reset") }
            }
        }
        item {
            AnimatedVisibility(filterOpen) {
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
                    val orderLabel: (EntryOrder) -> String = { if (it == EntryOrder.Largest) "Largest overall" else it.name }
                    Picker("Sort", orderLabel(order), EntryOrder.entries.map { it to orderLabel(it) }) { order = it }
                }
            }
        }
        dates.exceptionOrNull()?.message?.let { message -> item { ValidationMessage(message) } }
        if (rows.isEmpty() && dates.isSuccess) item {
            Empty("No matching transactions", "Add a transaction or adjust your search and filters.",
                PesoIcon.Ledger, "Add transaction", add)
        }
        if (order == EntryOrder.Largest) items(rows, key = { "entry-${it.id}" }) {
            EntryTile(ledger, it, showDate = true) { detail(it) }
        } else groups.forEach { (day, entries) ->
            item(key = "day-$day") {
                Text(java.time.LocalDate.ofEpochDay(day).format(java.time.format.DateTimeFormatter.ofPattern("EEEE, MMM d, yyyy")),
                    Modifier.semantics { heading() }.padding(top = 5.dp), style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                HorizontalDivider(Modifier.padding(top = 6.dp))
            }
            items(entries, key = { "entry-${it.id}" }) { EntryTile(ledger, it) { detail(it) } }
        }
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

@Composable private fun ValidationMessage(message: String) {
    Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.errorContainer) {
        Text(message, Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }.padding(10.dp),
            color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodyMedium)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun Form(title: String, close: () -> Unit, action: String = "Save",
    sheet: Boolean = false, submit: suspend () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val save: () -> Unit = {
        busy = true
        error = null
        scope.launch {
            try { submit(); close() }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (invalid: IllegalArgumentException) { error = invalid.message ?: "Check the fields and try again." }
            catch (_: Exception) { error = "Could not save changes. Try again." }
            finally { busy = false }
        }
    }
    val actions: @Composable RowScope.() -> Unit = {
        TextButton(close, enabled = !busy) { Text("Cancel") }
        Button(save, enabled = !busy) { Text(if (busy) "Working…" else action) }
    }
    if (sheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = { !busy })
        ModalBottomSheet(onDismissRequest = { if (!busy) close() }, sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface, sheetMaxWidth = 620.dp) {
            Column(Modifier.fillMaxWidth().imePadding().padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                .heightIn(max = 660.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
                error?.let { ValidationMessage(it) }
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, content = actions)
            }
        }
    } else AlertDialog(onDismissRequest = { if (!busy) close() }, title = { Text(title) }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            error?.let { ValidationMessage(it) }
            Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
        }
    }, confirmButton = { Row(content = actions) },
        properties = DialogProperties(dismissOnBackPress = !busy, dismissOnClickOutside = !busy))
}

@Composable private fun KindPicker(kind: Kind, select: (Kind) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Kind.entries.forEach { option ->
            val active = kind == option
            Surface(Modifier.weight(1f), shape = MaterialTheme.shapes.medium,
                color = if (active) option.tone().copy(alpha = .12f) else MaterialTheme.colorScheme.surfaceVariant,
                border = if (active) BorderStroke(1.dp, option.tone()) else null) {
                Column(Modifier.selectable(active, role = Role.RadioButton, onClick = { select(option) })
                    .padding(horizontal = 3.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    PIcon(option.icon(), modifier = Modifier.size(18.dp), tint = option.tone())
                    Text(option.name, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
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
    Form(if (existing == null) "Add transaction" else "Edit transaction", close, sheet = true, submit = {
        require(title.isNotBlank()) { "Enter a title." }
        repo.save(Entry(existing?.id ?: newId(), kind, parseMoney(amount.trimEnd('.')), title.trim(), wallet,
            destination.takeIf { kind == Kind.Transfer }, category.takeIf { kind != Kind.Transfer },
            parseDay(day), parseMinute(time), notes.trim()))
    }) {
        KindPicker(kind) { if (kind != it) { kind = it; category = "" } }
        AmountField("Amount (PHP)", amount) { amount = it }
        Field("Title", title, { title = it })
        Picker(if (kind == Kind.Transfer) "From wallet" else "Wallet", wallets.find { it.id == wallet }?.name ?: "Select wallet",
            wallets.map { it.id to it.name }, { id -> wallets.find { it.id == id }?.icon() }) { wallet = it; if (destination == it) destination = "" }
        if (kind == Kind.Transfer) {
            Picker("To wallet", wallets.find { it.id == destination }?.name ?: "Select wallet",
                wallets.filter { it.id != wallet }.map { it.id to it.name }, { id -> wallets.find { it.id == id }?.icon() }) { destination = it }
            if (wallets.size < 2) Text("Create another wallet in More → Wallets first.")
        } else Picker("Category", categories.find { it.id == category }?.name ?: "Select category",
            categories.map { it.id to it.name }, { id -> categories.find { it.id == id }?.icon() }) { category = it }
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
                    pesos(balances[wallet.id] ?: 0L), wallet.icon(), wallet.accent, chevron = true) { history(wallet) }
                Row {
                    TextButton({ history(wallet) }) { Text("History") }
                    TextButton({ edit(wallet) }) { Text("Edit wallet") }
                }
            }
        }
    }
}

@Composable fun WalletForm(ledger: Ledger, existing: Wallet?, repo: LedgerRepository, close: () -> Unit, onSaved: () -> Unit = {}) {
    var name by rememberSaveable { mutableStateOf(existing?.name.orEmpty()) }
    var type by rememberSaveable { mutableStateOf(existing?.type ?: WalletType.Cash) }
    var opening by rememberSaveable { mutableStateOf(existing?.let { decimal(it.opening) } ?: "0") }
    var accent by rememberSaveable { mutableStateOf(existing?.accent ?: Accent.Emerald) }
    var mark by rememberSaveable { mutableStateOf(existing?.mark ?: Mark.Circle) }
    var archived by rememberSaveable { mutableStateOf(existing?.archived ?: false) }
    Form(if (existing == null) "New wallet" else "Edit wallet", close, sheet = true, submit = {
        require(name.isNotBlank()) { "Enter a wallet name." }
        require(!archived || ledger.wallets.any { !it.archived && it.id != existing?.id }) { "Keep at least one active wallet." }
        require(!archived || ledger.bills.none { it.active && it.wallet == existing?.id }) {
            "Move or deactivate this wallet's scheduled payments before archiving."
        }
        repo.save(Wallet(existing?.id ?: newId(), name.trim(), type, parseMoney(opening.trimEnd('.'), signed = true), accent, mark, archived))
        onSaved()
    }) {
        Field("Name", name, { name = it })
        Picker("Wallet type", type.name, WalletType.entries.map { it to it.name }) { type = it }
        AmountField("Opening balance (PHP)", opening, signed = true) { opening = it }
        Picker("Color", accent.name, Accent.entries.map { it to it.name }) { accent = it }
        Picker("Icon", mark.iconLabel(true), Mark.entries.map { it to it.iconLabel(true) }, { if (it == Mark.Circle) type.icon() else it.icon() }) { mark = it }
        if (existing != null) SwitchRow("Archive wallet", archived) { archived = it }
    }
}

@Composable fun Categories(ledger: Ledger, edit: (Category) -> Unit) {
    Page {
        for (kind in listOf(Kind.Expense, Kind.Income)) {
            item { Section(kind.name + " categories") }
            items(ledger.categories.filter { it.kind == kind }, key = { it.id }) { category ->
                Tile(category.name, if (category.archived) "Archived" else "Category", icon = category.icon(),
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
    Form(if (existing == null) "New category" else "Edit category", close, sheet = true, submit = {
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
        Picker("Icon", mark.iconLabel(), Mark.entries.map { it to it.iconLabel() }, { it.icon() }) { mark = it }
        if (existing != null) SwitchRow("Archive category", archived) { archived = it }
    }
}
