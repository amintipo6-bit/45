package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.AppLanguage
import com.example.data.model.EngineType
import com.example.data.model.MainTab
import com.example.data.model.ThemeMode
import com.example.ui.MainViewModel
import com.example.ui.UiEvent
import com.example.ui.components.AppPinLockScreen
import com.example.ui.components.CreateCloneSheet
import com.example.ui.components.EditCloneSheet
import com.example.ui.screens.AppsCatalogScreen
import com.example.ui.screens.ClonesHomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SystemDiagnosticsScreen
import com.example.ui.theme.XCloneProTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MainViewModel = viewModel()
            XCloneProApp(viewModel = viewModel)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun XCloneProApp(viewModel: MainViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val clones by viewModel.clones.collectAsStateWithLifecycle()
    val logs by viewModel.logs.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val isArabic = viewModel.isArabicActive(settings)
    val darkTheme = when (settings.themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        viewModel.refreshNotificationPermission()
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(
                        if (isArabic) event.messageAr else event.messageEn,
                    )
                }
                is UiEvent.StartIntent -> {
                    runCatching { context.startActivity(event.intent) }
                        .onFailure {
                            snackbarHostState.showSnackbar(
                                if (isArabic) "هذا الإجراء غير مدعوم على جهازك الحالي" else "Action is not supported on this device",
                            )
                        }
                }
            }
        }
    }

    // Back gesture returns from secondary tabs to Home (Clones)
    if (uiState.currentTab != MainTab.CLONES) {
        BackHandler { viewModel.selectTab(MainTab.CLONES) }
    }

    XCloneProTheme(darkTheme = darkTheme) {
        CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
            if (!uiState.isAppUnlocked) {
                AppPinLockScreen(
                    isArabic = isArabic,
                    onVerify = { viewModel.unlockApp(it) },
                )
            } else {
                val usedSlots = remember(clones) {
                    clones.count { it.engineType == EngineType.WEB_SANDBOX && it.slotNumber > 0 }
                }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp

                    Row(modifier = Modifier.fillMaxSize()) {
                        if (useRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            ) {
                                Spacer(modifier = Modifier.padding(top = 12.dp))
                                MainTab.entries.forEach { tab ->
                                    val selected = uiState.currentTab == tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(tab) },
                                        icon = {
                                            Icon(
                                                imageVector = tabIcon(tab, selected),
                                                contentDescription = tabLabel(tab, isArabic),
                                            )
                                        },
                                        label = { Text(tabLabel(tab, isArabic), maxLines = 1) },
                                        modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                                    )
                                }
                            }
                        }

                        Scaffold(
                            modifier = Modifier.weight(1f),
                            containerColor = MaterialTheme.colorScheme.background,
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            topBar = {
                                CenterAlignedTopAppBar(
                                    title = {
                                        Text(
                                            text = "X Clone Pro",
                                            fontWeight = FontWeight.Bold,
                                        )
                                    },
                                    actions = {
                                        IconButton(
                                            onClick = {
                                                viewModel.setLanguage(
                                                    if (isArabic) AppLanguage.ENGLISH else AppLanguage.ARABIC,
                                                )
                                            },
                                            modifier = Modifier.testTag("quick_lang_toggle"),
                                        ) {
                                            Text(
                                                text = if (isArabic) "EN" else "AR",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    },
                                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                                        containerColor = MaterialTheme.colorScheme.background,
                                    ),
                                )
                            },
                            floatingActionButton = {
                                if (uiState.currentTab == MainTab.CLONES) {
                                    ExtendedFloatingActionButton(
                                        onClick = { viewModel.selectTab(MainTab.APPS) },
                                        icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                                        text = { Text(if (isArabic) "استنساخ تطبيق" else "Clone App") },
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.testTag("fab_clone_app"),
                                    )
                                }
                            },
                            bottomBar = {
                                if (!useRail) {
                                    NavigationBar(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                        windowInsets = WindowInsets.navigationBars,
                                    ) {
                                        MainTab.entries.forEach { tab ->
                                            val selected = uiState.currentTab == tab
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = { viewModel.selectTab(tab) },
                                                icon = {
                                                    Icon(
                                                        imageVector = tabIcon(tab, selected),
                                                        contentDescription = tabLabel(tab, isArabic),
                                                        modifier = Modifier.size(22.dp),
                                                    )
                                                },
                                                label = { Text(tabLabel(tab, isArabic), maxLines = 1) },
                                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                                            )
                                        }
                                    }
                                }
                            },
                        ) { innerPadding ->
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                val contentMod = Modifier
                                    .widthIn(max = 720.dp)
                                    .fillMaxSize()

                                when (uiState.currentTab) {
                                    MainTab.CLONES -> ClonesHomeScreen(
                                        clones = clones,
                                        diagnostics = uiState.diagnostics,
                                        filter = uiState.homeFilter,
                                        searchQuery = uiState.clonesSearchQuery,
                                        compactGrid = settings.compactGrid,
                                        isArabic = isArabic,
                                        onFilterChange = viewModel::setHomeFilter,
                                        onSearchChange = viewModel::setClonesSearch,
                                        onLaunchClone = viewModel::launchClone,
                                        onEditClone = viewModel::openEditSheet,
                                        onExploreApps = { viewModel.selectTab(MainTab.APPS) },
                                        onOpenSystem = { viewModel.selectTab(MainTab.SYSTEM) },
                                        modifier = contentMod,
                                    )
                                    MainTab.APPS -> AppsCatalogScreen(
                                        discoveredApps = uiState.discoveredApps,
                                        isLoading = uiState.isLoadingApps,
                                        filter = uiState.appsFilter,
                                        searchQuery = uiState.appsSearchQuery,
                                        showSystemApps = uiState.showSystemApps,
                                        isArabic = isArabic,
                                        onFilterChange = viewModel::setAppsFilter,
                                        onSearchChange = viewModel::setAppsSearch,
                                        onToggleSystemApps = viewModel::toggleShowSystemApps,
                                        onRefresh = viewModel::refreshApps,
                                        onRequestClone = viewModel::openCreateDialog,
                                        modifier = contentMod,
                                    )
                                    MainTab.SYSTEM -> SystemDiagnosticsScreen(
                                        diagnostics = uiState.diagnostics,
                                        isLoadingDiagnostics = uiState.isLoadingDiagnostics,
                                        selfTestResults = uiState.selfTestResults,
                                        isRunningSelfTests = uiState.isRunningSelfTests,
                                        logs = logs,
                                        isArabic = isArabic,
                                        onRefreshDiagnostics = viewModel::refreshDiagnostics,
                                        onRunSelfTests = viewModel::runSelfTests,
                                        onSetupManagedProfile = viewModel::launchManagedProfileSetup,
                                        onClearLogs = viewModel::clearLogs,
                                        modifier = contentMod,
                                    )
                                    MainTab.SETTINGS -> SettingsScreen(
                                        settings = settings,
                                        notificationPermissionGranted = uiState.notificationPermissionGranted,
                                        isArabic = isArabic,
                                        onLanguageChange = viewModel::setLanguage,
                                        onThemeModeChange = viewModel::setThemeMode,
                                        onGlobalNotificationsChange = viewModel::setGlobalNotifications,
                                        onRequestNotificationPermission = {
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            }
                                        },
                                        onCompactGridChange = viewModel::setCompactGrid,
                                        onDefaultDesktopUaChange = viewModel::setDefaultDesktopUa,
                                        onSetAppLockPin = viewModel::setAppLockPin,
                                        onClearAllCaches = viewModel::clearAllCaches,
                                        onWipeAllClones = viewModel::wipeAllClones,
                                        modifier = contentMod,
                                    )
                                }
                            }
                        }
                    }
                }

                uiState.pendingCreateRequest?.let { req ->
                    CreateCloneSheet(
                        request = req,
                        usedSlotsCount = usedSlots,
                        hasManagedProfile = uiState.diagnostics?.hasManagedProfile == true,
                        defaultDesktopUa = settings.defaultDesktopUa,
                        isArabic = isArabic,
                        onDismiss = viewModel::dismissCreateDialog,
                        onConfirm = { name, engine, url, color, symbol, notifOn, desktopUa, pin ->
                            viewModel.createClone(
                                packageName = req.packageName,
                                sourceAppName = req.sourceAppName,
                                displayName = name,
                                engineType = engine,
                                targetUrl = url,
                                accentColorHex = color,
                                badgeSymbol = symbol,
                                notificationsEnabled = notifOn,
                                desktopUserAgent = desktopUa,
                                plainPin = pin,
                            )
                        },
                    )
                }

                uiState.editingClone?.let { clone ->
                    EditCloneSheet(
                        clone = clone,
                        isArabic = isArabic,
                        onDismiss = viewModel::dismissEditSheet,
                        onLaunch = { viewModel.launchClone(clone) },
                        onSave = viewModel::updateClone,
                        onTogglePin = { viewModel.togglePinClone(clone) },
                        onUpdateLockPin = { pin -> viewModel.setClonePin(clone, pin) },
                        onSendTestAlert = { viewModel.sendTestNotification(clone) },
                        onClearCache = { viewModel.clearCloneCache(clone) },
                        onDelete = { viewModel.deleteClone(clone) },
                    )
                }
            }
        }
    }
}

private fun tabIcon(tab: MainTab, selected: Boolean) = when (tab) {
    MainTab.CLONES -> if (selected) Icons.Filled.ContentCopy else Icons.Outlined.ContentCopy
    MainTab.APPS -> if (selected) Icons.Filled.Apps else Icons.Outlined.Apps
    MainTab.SYSTEM -> if (selected) Icons.Filled.Memory else Icons.Outlined.Memory
    MainTab.SETTINGS -> if (selected) Icons.Filled.Settings else Icons.Outlined.Settings
}

private fun tabLabel(tab: MainTab, isArabic: Boolean) = when (tab) {
    MainTab.CLONES -> if (isArabic) "النسخ" else "Clones"
    MainTab.APPS -> if (isArabic) "التطبيقات" else "Apps"
    MainTab.SYSTEM -> if (isArabic) "النظام" else "System"
    MainTab.SETTINGS -> if (isArabic) "الإعدادات" else "Settings"
}
