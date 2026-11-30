package com.chriisworkss.pesotrack.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.chriisworkss.pesotrack.PesoApp
import com.chriisworkss.pesotrack.data.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.time.LocalDate

class LedgerViewModel(application: Application) : AndroidViewModel(application) {
    val app = application as PesoApp
    val repo = app.ledger
    private val _ledger = MutableStateFlow<Ledger?>(null)
    val ledger = _ledger.asStateFlow()
    private val _failure = MutableStateFlow(false)
    val failure = _failure.asStateFlow()
    private val pin = MutableStateFlow(app.pin.enabled)
    @OptIn(ExperimentalCoroutinesApi::class)
    val settings = pin.flatMapLatest { app.preferences.values(it) }.stateIn(viewModelScope,
        SharingStarted.Eagerly, Settings(pin = app.pin.enabled))
    private var collection: Job? = null

    init { load() }

    fun load() {
        collection?.cancel()
        collection = viewModelScope.launch {
            _failure.value = false
            try {
                repo.initialize()
                repo.postDue(LocalDate.now().toEpochDay())
                repo.changes.collect { _ledger.value = it }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _failure.value = true
            }
        }
    }

    suspend fun saveSettings(value: Settings) = app.preferences.save(value)
    suspend fun setPin(previous: String, next: String?) = withContext(Dispatchers.IO) {
        if (app.pin.enabled) require(app.pin.verify(previous)) { "The current PIN is incorrect." }
        if (next == null) {
            // Disable biometrics before clearing the verifier so a later PIN begins with explicit opt-in.
            app.preferences.save(app.preferences.values(true).first().copy(biometric = false))
            app.pin.clear()
        } else app.pin.set(next)
        pin.value = app.pin.enabled
    }
    suspend fun verifyPin(value: String) = withContext(Dispatchers.IO) { app.pin.verify(value) }
}
