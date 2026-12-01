package com.chriisworkss.pesotrack.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.chriisworkss.pesotrack.data.Ledger
import com.chriisworkss.pesotrack.data.initialLedger

data class SetupActions(val walletSaved: Boolean, val wallet: () -> Unit, val expense: () -> Unit,
    val budget: () -> Unit, val dismiss: () -> Unit)

@Composable fun SetupChecklist(ledger: Ledger, actions: SetupActions) {
    val walletReady = actions.walletSaved || ledger.wallets != initialLedger().wallets
    val entryReady = ledger.entries.isNotEmpty()
    val budgetReady = ledger.budgets.isNotEmpty()
    val completed = listOf(walletReady, entryReady, budgetReady).count { it }
    Panel {
        Section(if (completed == 3) "You're set up" else "Get started") {
            TextButton(actions.dismiss) { Text(if (completed == 3) "Done" else "Skip setup") }
        }
        Meter(completed / 3f)
        Text("$completed of 3 complete", style = MaterialTheme.typography.bodySmall)
        SetupRow("Set up your first wallet", "Name the wallet and enter its opening balance", walletReady,
            PesoIcon.Wallet, actions.wallet)
        SetupRow("Record your first transaction", "Add an expense or income", entryReady, PesoIcon.Ledger, actions.expense)
        SetupRow("Set a monthly budget", "Choose an overall or category limit", budgetReady, PesoIcon.Budget, actions.budget)
    }
}

@Composable private fun SetupRow(title: String, detail: String, done: Boolean, icon: PesoIcon, action: () -> Unit) {
    Tile(title, if (done) "Completed" else detail, icon = if (done) PesoIcon.Check else icon,
        accent = if (done) com.chriisworkss.pesotrack.data.Accent.Emerald else com.chriisworkss.pesotrack.data.Accent.Slate,
        chevron = !done, click = if (done) null else action)
}
