package com.example.ui.navigation

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ListAlt
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.ListAlt
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.AppContainer
import com.example.R
import com.example.data.UserPreferences
import com.example.data.VoidingEntry
import com.example.notifications.ReminderScheduler
import com.example.ui.assistant.AssistantScreen
import com.example.ui.assistant.AssistantViewModel
import com.example.ui.catalog.CatalogScreen
import com.example.ui.components.EntryEditorDialog
import com.example.ui.dashboard.DashboardScreen
import com.example.ui.lock.LockScreen
import com.example.ui.profile.ProfileScreen
import com.example.ui.scanner.ScannerScreen
import com.example.ui.scanner.ScannerViewModel
import com.example.ui.stats.StatsScreen
import kotlinx.coroutines.launch

enum class UrosnapTab(
    val route: String,
    val labelRes: Int,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector
) {
    HOME("dashboard", R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home),
    CATALOG("catalog", R.string.nav_catalog, Icons.Rounded.ListAlt, Icons.Outlined.ListAlt),
    SCANNER("scanner", R.string.nav_scanner, Icons.Rounded.DocumentScanner, Icons.Rounded.DocumentScanner),
    STATS("stats", R.string.nav_stats, Icons.Rounded.BarChart, Icons.Outlined.BarChart),
    PROFILE("profile", R.string.nav_profile, Icons.Rounded.Person, Icons.Outlined.Person)
}

@Composable
fun UrosnapApp(
    container: AppContainer,
    prefs: UserPreferences,
    scannerViewModel: ScannerViewModel,
    assistantViewModel: AssistantViewModel,
    biometricAvailable: Boolean,
    onRequestBiometric: (onSuccess: () -> Unit) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val entries by container.mictionRepository.entries.collectAsStateWithLifecycle(initialValue = emptyList())
    val reminders by container.mictionRepository.reminders.collectAsStateWithLifecycle(initialValue = emptyList())

    var isUnlocked by remember(prefs.pinLockEnabled) { mutableStateOf(!prefs.pinLockEnabled) }
    var currentTab by remember { mutableStateOf(UrosnapTab.HOME) }
    var showAssistant by remember { mutableStateOf(false) }

    var editorOpen by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<VoidingEntry?>(null) }
    var entryToDelete by remember { mutableStateOf<VoidingEntry?>(null) }

    LaunchedEffect(prefs.demoSeededOnce) {
        container.mictionRepository.seedDemoDataIfFirstLaunch(prefs.demoSeededOnce)
    }

    fun showToast(msg: String) {
        scope.launch { snackbarHostState.showSnackbar(msg) }
    }

    if (prefs.pinLockEnabled && !isUnlocked) {
        LockScreen(
            pinSalt = prefs.pinSalt,
            pinHash = prefs.pinHash,
            biometricAvailable = biometricAvailable,
            onRequestBiometric = { onRequestBiometric { isUnlocked = true } },
            onUnlocked = { isUnlocked = true }
        )
        return
    }

    if (showAssistant) {
        AssistantScreen(
            viewModel = assistantViewModel,
            entries = entries,
            nightStartHour = prefs.nightStartHour,
            nightEndHour = prefs.nightEndHour,
            aiConsentGranted = prefs.aiConsentGranted,
            onGrantConsent = { scope.launch { container.preferencesRepository.setAiConsent(true) } },
            onBack = { showAssistant = false }
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 600.dp

        val mainContent: @Composable () -> Unit = {
            Crossfade(targetState = currentTab, label = "tab_crossfade") { tab ->
                when (tab) {
                    UrosnapTab.HOME -> DashboardScreen(
                        entries = entries,
                        nightStartHour = prefs.nightStartHour,
                        nightEndHour = prefs.nightEndHour,
                        onOpenScanner = { currentTab = UrosnapTab.SCANNER },
                        onOpenManualEntry = {
                            editingEntry = null
                            editorOpen = true
                        },
                        onOpenAssistant = { showAssistant = true },
                        onOpenCatalog = { currentTab = UrosnapTab.CATALOG },
                        onEditEntry = {
                            editingEntry = it
                            editorOpen = true
                        },
                        onDeleteEntry = { entryToDelete = it },
                        onClearDemo = {
                            scope.launch {
                                container.mictionRepository.deleteDemoEntries()
                                showToast("Données de démonstration effacées.")
                            }
                        }
                    )
                    UrosnapTab.CATALOG -> CatalogScreen(
                        entries = entries,
                        nightStartHour = prefs.nightStartHour,
                        nightEndHour = prefs.nightEndHour,
                        onAddManual = {
                            editingEntry = null
                            editorOpen = true
                        },
                        onEditEntry = {
                            editingEntry = it
                            editorOpen = true
                        },
                        onDeleteEntry = { entryToDelete = it }
                    )
                    UrosnapTab.SCANNER -> ScannerScreen(
                        viewModel = scannerViewModel,
                        aiConsentGranted = prefs.aiConsentGranted,
                        onGrantConsent = { scope.launch { container.preferencesRepository.setAiConsent(true) } },
                        onOpenManualEntry = {
                            editingEntry = null
                            editorOpen = true
                        },
                        onSavedSuccess = { count ->
                            showToast("$count mesure(s) ajoutée(s) au catalogue.")
                        }
                    )
                    UrosnapTab.STATS -> StatsScreen(
                        entries = entries,
                        nightStartHour = prefs.nightStartHour,
                        nightEndHour = prefs.nightEndHour,
                        onOpenAssistant = { showAssistant = true }
                    )
                    UrosnapTab.PROFILE -> ProfileScreen(
                        prefs = prefs,
                        entries = entries,
                        reminders = reminders,
                        onSavePatient = { n, d, doc ->
                            scope.launch { container.preferencesRepository.savePatientIdentity(n, d, doc) }
                        },
                        onSetThemeMode = { scope.launch { container.preferencesRepository.setThemeMode(it) } },
                        onSetTextScale = { scope.launch { container.preferencesRepository.setTextScale(it) } },
                        onSetNightHours = { s, e -> scope.launch { container.preferencesRepository.setNightHours(s, e) } },
                        onSetAiConsent = { scope.launch { container.preferencesRepository.setAiConsent(it) } },
                        onSetPin = { pin -> scope.launch { container.preferencesRepository.setPin(pin) } },
                        onDisablePin = { scope.launch { container.preferencesRepository.disablePin() } },
                        onAddReminder = { rule ->
                            scope.launch {
                                val id = container.mictionRepository.insertReminder(rule)
                                ReminderScheduler.schedule(context, rule.copy(id = id))
                            }
                        },
                        onToggleReminder = { rule, enabled ->
                            scope.launch {
                                val updated = rule.copy(enabled = enabled)
                                container.mictionRepository.updateReminder(updated)
                                ReminderScheduler.schedule(context, updated)
                            }
                        },
                        onDeleteReminder = { rule ->
                            scope.launch {
                                ReminderScheduler.cancel(context, rule.id)
                                container.mictionRepository.deleteReminder(rule.id)
                            }
                        },
                        onClearDemo = { scope.launch { container.mictionRepository.deleteDemoEntries() } },
                        onWipeAllData = {
                            scope.launch {
                                ReminderScheduler.cancelAll(context)
                                assistantViewModel.clearConversation()
                                container.mictionRepository.wipeAllPersonalData()
                            }
                        },
                        onNotify = ::showToast
                    )
                }
            }
        }

        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                    Spacer(modifier = Modifier.height(12.dp))
                    UrosnapTab.entries.forEach { tab ->
                        val selected = currentTab == tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { currentTab = tab },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
                                    contentDescription = stringResource(tab.labelRes)
                                )
                            },
                            label = { Text(stringResource(tab.labelRes)) },
                            modifier = Modifier.testTag("nav_${tab.route}")
                        )
                    }
                }
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    containerColor = MaterialTheme.colorScheme.background
                ) { padding ->
                    Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                        mainContent()
                    }
                }
            }
        } else {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        UrosnapTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            val isScanner = tab == UrosnapTab.SCANNER
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    if (isScanner) {
                                        Surface(
                                            shape = CircleShape,
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = tab.activeIcon,
                                                    contentDescription = stringResource(tab.labelRes),
                                                    tint = Color.White,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    }
                                },
                                label = { Text(stringResource(tab.labelRes), maxLines = 1) },
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                    }
                }
            ) { padding ->
                Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                    mainContent()
                }
            }
        }
    }

    if (editorOpen) {
        EntryEditorDialog(
            initialEntry = editingEntry,
            existingEntries = entries,
            onDismiss = {
                editorOpen = false
                editingEntry = null
            },
            onSave = { entry ->
                scope.launch {
                    if (entry.id == 0L) {
                        container.mictionRepository.insertEntry(entry)
                        showToast("Mesure enregistrée.")
                    } else {
                        container.mictionRepository.updateEntry(entry)
                        showToast("Mesure mise à jour.")
                    }
                    editorOpen = false
                    editingEntry = null
                }
            }
        )
    }

    entryToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { entryToDelete = null },
            title = { Text("Supprimer cette mesure ?") },
            text = { Text("Cette entrée sera supprimée définitivement de votre appareil.") },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            container.mictionRepository.deleteEntry(target.id)
                            showToast("Mesure supprimée.")
                        }
                        entryToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { entryToDelete = null }) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }
}
