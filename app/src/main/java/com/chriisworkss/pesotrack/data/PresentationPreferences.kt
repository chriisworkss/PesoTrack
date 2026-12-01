package com.chriisworkss.pesotrack.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class Presentation(val setupVisible: Boolean, val walletSetUp: Boolean, val balanceHidden: Boolean)

class PresentationPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("presentation", Context.MODE_PRIVATE)
    private val eligible = if (prefs.contains("setup_eligible")) {
        prefs.getBoolean("setup_eligible", false)
    } else {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        (!context.getDatabasePath("pesotrack.db").exists() && info.firstInstallTime == info.lastUpdateTime)
            .also { prefs.edit().putBoolean("setup_eligible", it).apply() }
    }
    private val current = MutableStateFlow(
        Presentation(eligible && !prefs.getBoolean("setup_done", false),
            prefs.getBoolean("setup_wallet", false), prefs.getBoolean("balance_hidden", false))
    )
    val values = current.asStateFlow()

    fun finishSetup() {
        prefs.edit().putBoolean("setup_done", true).apply()
        current.value = current.value.copy(setupVisible = false)
    }

    fun completeWalletSetup() {
        prefs.edit().putBoolean("setup_wallet", true).apply()
        current.value = current.value.copy(walletSetUp = true)
    }

    fun toggleBalance() {
        val hidden = !current.value.balanceHidden
        prefs.edit().putBoolean("balance_hidden", hidden).apply()
        current.value = current.value.copy(balanceHidden = hidden)
    }
}
