package com.chriisworkss.pesotrack

import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chriisworkss.pesotrack.data.Relock
import com.chriisworkss.pesotrack.ui.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {
    private lateinit var vm: LedgerViewModel
    private var locked by mutableStateOf(true)
    private var stoppedAt: Long? = null
    private val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG
    private fun supportsBiometric() = BiometricManager.from(this).canAuthenticate(authenticators) == BiometricManager.BIOMETRIC_SUCCESS

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        vm = ViewModelProvider(this)[LedgerViewModel::class.java]
        locked = vm.app.pin.enabled
        if (Build.VERSION.SDK_INT >= 33) setRecentsScreenshotEnabled(false)
        enableEdgeToEdge()
        setContent {
            val settings by vm.settings.collectAsStateWithLifecycle()
            SideEffect {
                if (settings.pin) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
            val session = rememberSaveableStateHolder()
            PesoTheme(settings) {
                val lightBars = MaterialTheme.colorScheme.background.luminance() > 0.5f
                SideEffect {
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = lightBars
                        isAppearanceLightNavigationBars = lightBars
                    }
                }
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    if (locked) Unlock(vm, settings.biometric && supportsBiometric(), { locked = false }, ::showBiometric)
                    else session.SaveableStateProvider("ledger") { PesoNavigation(vm, settings, supportsBiometric()) }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val delay = when (vm.settings.value.relock) {
            Relock.Immediate -> 0L
            Relock.OneMinute -> 60_000L
            Relock.FiveMinutes -> 300_000L
        }
        if (vm.app.pin.enabled && stoppedAt?.let { SystemClock.elapsedRealtime() - it >= delay } == true) locked = true
        stoppedAt = null
    }

    override fun onStop() {
        stoppedAt = SystemClock.elapsedRealtime()
        if (vm.app.pin.enabled && vm.settings.value.relock == Relock.Immediate) locked = true
        super.onStop()
    }

    private fun showBiometric(onSuccess: () -> Unit, onError: (String) -> Unit) {
        val prompt = BiometricPrompt(this, ContextCompat.getMainExecutor(this), object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onSuccess()
            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                if (errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON && errorCode != BiometricPrompt.ERROR_USER_CANCELED) {
                    onError("Biometric unlock unavailable. Enter your PIN.")
                }
            }
        })
        prompt.authenticate(BiometricPrompt.PromptInfo.Builder().setTitle("Unlock PesoTrack")
            .setAllowedAuthenticators(authenticators).setNegativeButtonText("Use PIN").build())
    }
}

@Composable private fun Unlock(vm: LedgerViewModel, biometric: Boolean, unlock: () -> Unit,
    prompt: (() -> Unit, (String) -> Unit) -> Unit) {
    val scope = rememberCoroutineScope()
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().safeDrawingPadding().imePadding().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(Modifier.widthIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("PesoTrack", style = MaterialTheme.typography.headlineLarge)
            Text("Unlock your ledger")
            PinField("PIN", pin) { pin = it }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(onClick = {
                busy = true
                scope.launch {
                    try {
                        if (vm.verifyPin(pin)) unlock() else error = "Incorrect PIN."
                    } catch (cancelled: CancellationException) { throw cancelled }
                    catch (invalid: IllegalArgumentException) { error = invalid.message }
                    catch (_: Exception) { error = "Could not unlock the ledger." }
                    finally { pin = ""; busy = false }
                }
            }, enabled = !busy && pin.isNotEmpty()) { Text("Unlock") }
            if (biometric) FilledTonalButton({ prompt(unlock) { error = it } }, enabled = !busy) { Text("Use biometric unlock") }
        }
    }
}
