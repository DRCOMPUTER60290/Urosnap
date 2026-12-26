package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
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

class MainActivity : FragmentActivity() {

    private lateinit var container: AppContainer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        container = AppContainer(applicationContext)

        setContent {
            val prefs by container.preferencesRepository.preferences
                .collectAsStateWithLifecycle(initialValue = UserPreferences())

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
                    onRequestBiometric = { onSuccess ->
                        BiometricHelper.authenticate(
                            activity = this,
                            title = "Déverrouiller Urosnap",
                            subtitle = "Confirmez votre identité pour accéder à votre suivi",
                            negativeButtonText = "Utiliser le code PIN",
                            onSuccess = onSuccess,
                            onError = {}
                        )
                    }
                )
            }
        }
    }
}
