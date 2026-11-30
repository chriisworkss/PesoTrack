package com.chriisworkss.pesotrack.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.*
import android.net.Uri
import androidx.navigation.navArgument
import com.chriisworkss.pesotrack.data.*
import com.chriisworkss.pesotrack.domain.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

private val tabs = linkedMapOf("Home" to Icons.Filled.Home, "Transactions" to Icons.AutoMirrored.Filled.List,
    "Budgets" to Icons.Filled.Star, "Insights" to Icons.Filled.Info, "More" to Icons.Filled.Menu)

@Composable fun PesoNavigation(vm: LedgerViewModel, settings: Settings, biometricAvailable: Boolean) {
    val ledger by vm.ledger.collectAsStateWithLifecycle()
    val failure by vm.failure.collectAsStateWithLifecycle()
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route ?: "Home"
    val snack = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var monthString by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }
    val month = YearMonth.parse(monthString)
    val changeMonth: (YearMonth) -> Unit = { monthString = it.toString() }
    var dialog by rememberSaveable { mutableStateOf("") }
    var selected by rememberSaveable { mutableStateOf("") }
    var draftKind by rememberSaveable { mutableStateOf(Kind.Expense) }

    fun message(text: String) { scope.launch { snack.showSnackbar(text) } }
    fun navigate(destination: String) {
        nav.navigate(destination) {
            launchSingleTop = true
            if (destination in tabs) {
                popUpTo(nav.graph.startDestinationId) { saveState = true }
                restoreState = true
            }
        }
    }
    fun open(type: String, id: String = "") { selected = id; dialog = type }
    fun close() { dialog = ""; selected = "" }
    fun add(kind: Kind) { draftKind = kind; open("entry") }
    fun detail(entry: Entry) = open("detail", entry.id)
    fun mutate(block: suspend () -> Unit) {
        scope.launch {
            try { block() }
            catch (c: CancellationException) { throw c }
            catch (_: Exception) { message("Could not save changes. Try again.") }
        }
    }

    val data = ledger
    if (data == null || failure) {
        Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.Center) {
            if (failure) FilledTonalButton(vm::load) { Text("Retry opening the ledger") } else CircularProgressIndicator()
        }
        return
    }
    val walletOnRoute = data.wallets.find { it.id == entry?.arguments?.getString("id") }
    val goalOnRoute = data.goals.find { it.id == entry?.arguments?.getString("id") }
    val title = when (route) {
        "Home" -> "PesoTrack"
        "Goals" -> "Savings goals"
        "Bills" -> "Bills & subscriptions"
        "Calendar" -> "Financial calendar"
        "Reports" -> "Reports & backup"
        "wallet/{id}" -> walletOnRoute?.name ?: "Wallet history"
        "goal/{id}" -> goalOnRoute?.name ?: "Savings goal"
        else -> route
    }
    val primaryAdd: (() -> Unit)? = when (route) {
        "Home", "Transactions" -> ({ add(Kind.Expense) })
        "Budgets" -> ({ open("budget") })
        "Wallets" -> ({ open("wallet") })
        "Categories" -> ({ open("category") })
        "Bills" -> ({ open("bill") })
        "Goals" -> ({ open("goal") })
        else -> null
    }
    val addLabel = when (route) {
        "Budgets" -> "New budget"
        "Wallets" -> "New wallet"
        "Categories" -> "New category"
        "Bills" -> "Schedule payment"
        "Goals" -> "New goal"
        else -> "Add transaction"
    }

    Scaffold(containerColor = MaterialTheme.colorScheme.background,
        topBar = { Header(title, if (route !in tabs) ({ nav.popBackStack(); Unit }) else null) },
        snackbarHost = { SnackbarHost(snack) },
        floatingActionButton = {
            if (primaryAdd != null) ExtendedFloatingActionButton(
                text = { Text(addLabel) }, icon = { Icon(Icons.Filled.Add, null) }, onClick = primaryAdd,
                modifier = Modifier.semantics { contentDescription = addLabel })
        }, bottomBar = {
            if (route in tabs) BoxWithConstraints {
                val labelSize = if (maxWidth < 360.dp) 9.sp else 11.sp
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                    tabs.forEach { (name, icon) ->
                        NavigationBarItem(route == name, { navigate(name) }, icon = { Icon(icon, null) },
                            label = { Text(name, fontSize = labelSize, letterSpacing = 0.sp,
                                maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false) })
                    }
                }
            }
        }) { padding ->
        NavHost(nav, "Home", Modifier.padding(padding).consumeWindowInsets(padding)) {
            composable("Home") { Home(data, month, changeMonth, ::add, ::detail, ::navigate) }
            composable("Transactions") { Transactions(data, detail = ::detail) }
            composable("Budgets") { Budgets(data, month, changeMonth) { open("budget", it.id) } }
            composable("Insights") { Insights(data, month, changeMonth) }
            composable("More") { More(::navigate) }
            composable("Wallets") { Wallets(data, { open("wallet", it.id) }, { navigate("wallet/${Uri.encode(it.id)}") }) }
            composable("Categories") { Categories(data) { open("category", it.id) } }
            composable("Goals") { Goals(data) { navigate("goal/${Uri.encode(it.id)}") } }
            composable("Bills") { Bills(data, { open("bill", it.id) }, { open("pay", it.id) }) }
            composable("Calendar") { FinanceCalendar(data, month, changeMonth, ::detail) }
            composable("Reports") { Reports(data, vm, month, changeMonth, ::message) }
            composable("Settings") { SettingsScreen(settings, vm, biometricAvailable, ::message) { open(if (it) "removepin" else "pin") } }
            composable("wallet/{id}", arguments = listOf(navArgument("id") { type = NavType.StringType })) { backStack ->
                val id = backStack.arguments?.getString("id")
                if (data.wallets.any { it.id == id }) Transactions(data, id, ::detail)
                else Page { item { Empty("Wallet unavailable", "This wallet is absent from the current ledger.") } }
            }
            composable("goal/{id}", arguments = listOf(navArgument("id") { type = NavType.StringType })) { backStack ->
                val goal = data.goals.find { it.id == backStack.arguments?.getString("id") }
                if (goal != null) GoalHistory(data, goal, { open("contribute", goal.id) },
                    { open("goal", goal.id) }, { open("contributionDelete", it.id) })
                else Page { item { Empty("Goal unavailable", "This goal is absent from the current ledger.") } }
            }
        }
    }
    key(dialog, selected) {
        val selectedEntry = data.entries.find { it.id == selected }
        when (dialog) {
            "entry" -> EntryForm(data, draftKind, selectedEntry, vm.repo, ::close)
            "detail" -> selectedEntry?.let { tx ->
                EntryDetail(data, tx, ::close, { open("entry", tx.id) }, delete = {
                    close()
                    mutate {
                        vm.repo.deleteEntry(tx.id)
                        if (snack.showSnackbar("Transaction deleted.", "Undo", duration = SnackbarDuration.Long) == SnackbarResult.ActionPerformed) {
                            vm.repo.save(tx)
                        }
                    }
                })
            }
            "wallet" -> WalletForm(data, data.wallets.find { it.id == selected }, vm.repo, ::close)
            "category" -> CategoryForm(data, data.categories.find { it.id == selected }, vm.repo, ::close)
            "budget" -> BudgetForm(data, month, data.budgets.find { it.id == selected }, vm.repo, ::close) {
                open("budgetDelete", it.id)
            }
            "budgetDelete" -> Form("Remove this budget?", ::close, "Remove", submit = { vm.repo.deleteBudget(selected) }) {
                Text("Recorded transactions will be kept.")
            }
            "goal" -> GoalForm(data.goals.find { it.id == selected }, vm.repo, ::close)
            "contribute" -> data.goals.find { it.id == selected }?.let { ContributionForm(it, vm.repo, ::close) }
            "contributionDelete" -> Form("Remove this contribution?", ::close, "Remove",
                submit = { vm.repo.deleteContribution(selected) }) { Text("Savings progress will update.") }
            "bill" -> BillForm(data, data.bills.find { it.id == selected }, vm.repo, ::close)
            "pay" -> data.bills.find { it.id == selected }?.let { bill ->
                var posted by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
                Form(if (bill.kind == Kind.Income) "Record income" else "Record payment", ::close, "Post transaction", submit = {
                    require(vm.repo.postBill(bill.id, bill.nextDay, parseDay(posted))) { "The scheduled payment has changed. Open it again." }
                }) {
                    Text("${bill.name} · ${pesos(bill.amount)}")
                    Field("Posted date (YYYY-MM-DD)", posted, { posted = it }, 10)
                }
            }
            "pin" -> PinForm(vm, settings, false, ::close)
            "removepin" -> PinForm(vm, settings, true, ::close)
        }
    }
}
