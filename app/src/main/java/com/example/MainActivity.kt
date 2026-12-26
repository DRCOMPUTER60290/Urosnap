package com.example

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.data.UserPreferences
import com.example.security.BiometricHelper
import com.example.ui.assistant.AssistantViewModel
import com.example.ui.navigation.UrosnapApp
import com.example.ui.scanner.ScannerViewModel
import com.example.ui.theme.UrosnapTheme

class MainActivity : AppCompatActivity() {

    private lateinit var container: AppContainer
    private val pendingQuickAdd = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        pendingQuickAdd.value = intent?.action == ACTION_QUICK_ADD

        enableEdgeToEdge()
        container = AppContainer(applicationContext)

        setContent {
            val prefsState by container.preferencesRepository.preferences
                .collectAsStateWithLifecycle(initialValue = null)
            val prefs = prefsState ?: UserPreferences()

            LaunchedEffect(prefs.pinLockEnabled, prefs.hideInRecents) {
                if (prefs.pinLockEnabled && prefs.hideInRecents) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            LaunchedEffect(prefsState?.appLanguage) {
                val lang = prefsState?.appLanguage ?: return@LaunchedEffect
                val targetLocales = LocaleListCompat.forLanguageTags(lang)
                if (AppCompatDelegate.getApplicationLocales().toLanguageTags() != targetLocales.toLanguageTags()) {
                    AppCompatDelegate.setApplicationLocales(targetLocales)
                }
            }

            val scannerViewModel: ScannerViewModel = viewModel(
                factory = object : ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : ViewModel> create(modelClass: Class<T>): T =
                        ScannerViewModel(container.geminiAiService, container.mictionRepository) as T
                }
            )
            val assistantViewModel: AssistantViewModel = viewModel(
                factory = object : ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : ViewModel> create(modelClass: Class<T>): T =
                        AssistantViewModel(container.geminiAiService) as T
                }
            )

            UrosnapTheme(
                themeMode = prefs.themeMode,
                textScale = prefs.textScale
            ) {
                UrosnapApp(
                    container = container,
                    prefs = prefs,
                    scannerViewModel = scannerViewModel,
                    assistantViewModel = assistantViewModel,
                    biometricAvailable = BiometricHelper.isAvailable(this),
                    openQuickAdd = pendingQuickAdd.value,
                    onQuickAddHandled = { pendingQuickAdd.value = false },
                    onRequestBiometric = { onSuccess ->
                        BiometricHelper.authenticate(
                            activity = this,
                            title = getString(R.string.lock_biometric_title),
                            subtitle = getString(R.string.lock_biometric_subtitle),
                            negativeButtonText = getString(R.string.lock_use_pin),
                            onSuccess = onSuccess,
                            onError = {}
                        )
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.action == ACTION_QUICK_ADD) {
            pendingQuickAdd.value = true
        }
    }

    companion object {
        const val ACTION_QUICK_ADD = "com.example.ACTION_QUICK_ADD"
    }
}
