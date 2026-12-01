package com.chriisworkss.pesotrack.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.chriisworkss.pesotrack.BuildConfig
import com.chriisworkss.pesotrack.data.*
import com.chriisworkss.pesotrack.domain.*
import kotlinx.coroutines.*
import java.time.YearMonth

private data class Destination(val route: String, val title: String, val detail: String, val icon: PesoIcon)

@Composable fun More(navigate: (String) -> Unit) {
    Page {
        item { Section("Manage your money") }
        item {
            MoreGroup(listOf(
                Destination("Wallets", "Wallets", "Balances and history", PesoIcon.Wallet),
                Destination("Categories", "Categories", "Income and expense labels", PesoIcon.Tag),
                Destination("Goals", "Savings goals", "Targets and contributions", PesoIcon.Goal),
                Destination("Bills", "Bills & subscriptions", "Payments and schedules", PesoIcon.Repeat),
                Destination("Calendar", "Financial calendar", "Activity by day", PesoIcon.Calendar)
            ), navigate)
        }
        item { Section("Preferences & data") }
        item {
            MoreGroup(listOf(
                Destination("Reports", "Reports & backup", "Export or restore your ledger", PesoIcon.Receipt),
                Destination("Settings", "Settings", "Appearance, privacy, and reminders", PesoIcon.Settings)
            ), navigate)
        }
    }
}

@Composable private fun MoreGroup(rows: List<Destination>, navigate: (String) -> Unit) {
    val theme = MaterialTheme.colorScheme
    Surface(shape = MaterialTheme.shapes.large, color = theme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, theme.outlineVariant)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 3.dp)) {
            rows.forEachIndexed { index, row ->
                if (index > 0) HorizontalDivider(Modifier.padding(start = 52.dp), color = theme.outlineVariant)
                Tile(row.title, row.detail, icon = row.icon, chevron = true) { navigate(row.route) }
            }
        }
    }
}

@Composable fun SettingsScreen(settings: Settings, vm: LedgerViewModel, biometricAvailable: Boolean,
    message: (String) -> Unit, pinForm: (Boolean) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    fun save(value: Settings) {
        scope.launch {
            try { vm.saveSettings(value) }
            catch (c: CancellationException) { throw c }
            catch (_: Exception) { message("Could not save settings.") }
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) save(settings.copy(reminders = true)) else message("Notification permission was declined.")
    }
    Page {
        item {
            Panel {
                Section("Appearance")
                Picker("Theme", settings.theme.name, ThemeMode.entries.map { it to it.name }) { save(settings.copy(theme = it)) }
                Picker("Currency format", if (settings.code) "PHP" else "₱", listOf(false to "₱", true to "PHP")) {
                    save(settings.copy(code = it))
                }
                Picker("First day of week", if (settings.monday) "Monday" else "Sunday",
                    listOf(true to "Monday", false to "Sunday")) { save(settings.copy(monday = it)) }
            }
        }
        item {
            Panel {
                Section("Notifications")
                SwitchRow("Payment reminders", settings.reminders) { enabled ->
                    if (enabled && Build.VERSION.SDK_INT >= 33 &&
                        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                        permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else save(settings.copy(reminders = enabled))
                }
                Text("Android may delay reminders. Notifications show a generic message on the lock screen.")
            }
        }
        item {
            Panel {
                Section("App lock")
                Text(if (settings.pin) "PIN enabled" else "Set a PIN to lock your ledger between sessions.")
                Row {
                    Button({ pinForm(false) }) { Text(if (settings.pin) "Change PIN" else "Set PIN") }
                    if (settings.pin) TextButton({ pinForm(true) }) { Text("Remove PIN") }
                }
                if (settings.pin) {
                    Picker("Relock after backgrounding", relockLabel(settings.relock),
                        Relock.entries.map { it to relockLabel(it) }) { save(settings.copy(relock = it)) }
                    if (biometricAvailable || settings.biometric) {
                        SwitchRow("Allow biometric unlock", settings.biometric) { save(settings.copy(biometric = it)) }
                    } else Text("Enroll a supported biometric in Android settings to enable biometric unlock.")
                }
            }
        }
        item {
            Panel {
                Section("About PesoTrack")
                Text("Version ${BuildConfig.VERSION_NAME}")
                Text("PesoTrack keeps your ledger on this device. Exports go to the location you choose. " +
                    "The app lock protects access through the app interface. The Room database and exported files are unencrypted.")
                TextButton({
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, "https://github.com/chriisworkss/PesoTrack".toUri())) }
                        .onFailure { message("No app can open the repository link.") }
                }) { Text("View GitHub repository") }
            }
        }
    }
}

private fun relockLabel(value: Relock) = when (value) {
    Relock.Immediate -> "Immediately"
    Relock.OneMinute -> "1 minute"
    Relock.FiveMinutes -> "5 minutes"
}

@Composable fun PinField(label: String, value: String, edit: (String) -> Unit) {
    OutlinedTextField(value, { edit(it.filter(Char::isDigit).take(12)) }, Modifier.fillMaxWidth(),
        label = { Text(label) }, singleLine = true, visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword))
}

@Composable fun PinForm(vm: LedgerViewModel, settings: Settings, remove: Boolean, close: () -> Unit) {
    var old by remember { mutableStateOf("") }
    var next by remember { mutableStateOf("") }
    var repeat by remember { mutableStateOf("") }
    Form(if (remove) "Remove app PIN" else if (settings.pin) "Change app PIN" else "Set app PIN", close, submit = {
        require(remove || (next == repeat && next.isNotBlank())) { "Enter matching PINs." }
        vm.setPin(old, if (remove) null else next)
    }) {
        if (settings.pin) PinField("Current PIN", old) { old = it }
        if (!remove) {
            Text("Use 6–12 digits. Keep your PIN somewhere safe. There is no online recovery.")
            PinField("New PIN", next) { next = it }
            PinField("Repeat PIN", repeat) { repeat = it }
        }
    }
}

@Composable fun Reports(ledger: Ledger, vm: LedgerViewModel, month: YearMonth, change: (YearMonth) -> Unit, message: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    val resolver = LocalContext.current.contentResolver
    var restore by remember { mutableStateOf<Ledger?>(null) }
    var busy by remember { mutableStateOf(false) }
    val cash = remember(ledger, month) { totals(ledger.inMonth(month)) }
    fun export(success: String, block: suspend () -> Unit) {
        busy = true
        scope.launch {
            try {
                withContext(Dispatchers.IO) { block() }
                message(success)
            } catch (c: CancellationException) { throw c }
            catch (invalid: IllegalArgumentException) { message(invalid.message ?: "Invalid file.") }
            catch (_: Exception) { message("Could not complete the file operation.") }
            finally { busy = false }
        }
    }
    val csv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) export("CSV exported.") { writeText(resolver, uri, transactionCsv(vm.repo.snapshot())) }
    }
    val pdf = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null) export("PDF saved.") { writeReport(resolver, uri, vm.repo.snapshot(), month) }
    }
    val backup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) export("Backup saved.") {
            val text = BackupCodec.encode(vm.repo.snapshot())
            require(text.toByteArray().size <= BackupCodec.MAX_BYTES) { "This backup exceeds the 20 MB restore limit." }
            writeText(resolver, uri, text)
        }
    }
    val importBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            busy = true
            scope.launch {
                try { restore = withContext(Dispatchers.IO) { readBackup(resolver, uri) } }
                catch (c: CancellationException) { throw c }
                catch (invalid: IllegalArgumentException) { message(invalid.message ?: "Invalid backup.") }
                catch (_: Exception) { message("Could not read the selected backup.") }
                finally { busy = false }
            }
        }
    }
    Page {
        item { MonthPicker(month, change) }
        item {
            Panel {
                Section("Monthly summary")
                listOf("Income" to cash.income, "Expenses" to cash.expense, "Net cash flow" to cash.net).forEach { (label, amount) ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(label); Text(pesos(amount)) }
                }
                FilledTonalButton({ pdf.launch("PesoTrack-$month.pdf") }, enabled = !busy) { Text("Export monthly PDF") }
            }
        }
        item {
            Panel {
                Section("Your data")
                Text("Exports and backups contain financial records. Choose a location you trust.")
                OutlinedButton({ csv.launch("PesoTrack-transactions.csv") }, enabled = !busy) { Text("Export all transactions as CSV") }
                OutlinedButton({ backup.launch("PesoTrack-backup.pesotrack") }, enabled = !busy) { Text("Create backup") }
                OutlinedButton({ importBackup.launch(arrayOf("*/*")) }, enabled = !busy) { Text("Restore backup") }
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            }
        }
    }
    restore?.let { pending ->
        Form("Replace the current ledger?", { restore = null }, "Replace data", submit = {
            vm.repo.restore(pending)
            message("Backup restored.")
        }) {
            Text("The selected backup contains ${pending.entries.size} transactions and ${pending.wallets.size} wallets. " +
                "Restoring it replaces your existing financial records. App lock and preferences stay in place.")
        }
    }
}
