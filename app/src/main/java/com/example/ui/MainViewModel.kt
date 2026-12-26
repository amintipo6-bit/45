package com.example.ui

import android.app.Application
import android.content.Intent
import android.content.res.Configuration
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.XCloneApplication
import com.example.data.local.CloneLogEntity
import com.example.data.model.AppLanguage
import com.example.data.model.AppSettings
import com.example.data.model.AppsFilter
import com.example.data.model.CloneInstance
import com.example.data.model.DiagnosticReport
import com.example.data.model.DiscoveredApp
import com.example.data.model.EngineType
import com.example.data.model.HomeFilter
import com.example.data.model.MainTab
import com.example.data.model.SelfTestResult
import com.example.data.model.ThemeMode
import com.example.engine.PinSecurity
import com.example.engine.SlotRegistry
import com.example.engine.StorageInspector
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CreateCloneRequest(
    val packageName: String,
    val sourceAppName: String,
    val defaultUrl: String,
    val defaultAccentHex: Long,
    val defaultSymbol: String,
    val suggestedEngine: EngineType,
    val allowWebSandbox: Boolean = true,
    val desktopPreferred: Boolean = false,
    val isCustomWebApp: Boolean = false,
)

data class MainUiState(
    val currentTab: MainTab = MainTab.CLONES,
    val homeFilter: HomeFilter = HomeFilter.ALL,
    val appsFilter: AppsFilter = AppsFilter.ALL,
    val appsSearchQuery: String = "",
    val clonesSearchQuery: String = "",
    val showSystemApps: Boolean = false,
    val discoveredApps: List<DiscoveredApp> = emptyList(),
    val isLoadingApps: Boolean = false,
    val diagnostics: DiagnosticReport? = null,
    val isLoadingDiagnostics: Boolean = false,
    val selfTestResults: List<SelfTestResult> = emptyList(),
    val isRunningSelfTests: Boolean = false,
    val pendingCreateRequest: CreateCloneRequest? = null,
    val editingClone: CloneInstance? = null,
    val isAppUnlocked: Boolean = true,
    val notificationPermissionGranted: Boolean = false,
)

sealed interface UiEvent {
    data class ShowMessage(val messageAr: String, val messageEn: String) : UiEvent
    data class StartIntent(val intent: Intent) : UiEvent
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as XCloneApplication).container
    private val repository = container.repository
    private val settingsStore = container.settingsDataStore
    private val notificationHelper = container.notificationHelper
    private val profileManager = container.profileManager

    val settings: StateFlow<AppSettings> = settingsStore.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = AppSettings(),
    )

    val clones: StateFlow<List<CloneInstance>> = repository.clonesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val logs: StateFlow<List<CloneLogEntity>> = repository.logsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    private val _uiState = MutableStateFlow(
        MainUiState(
            notificationPermissionGranted = notificationHelper.canPostNotifications(),
        ),
    )
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    private var lockChecked = false

    init {
        viewModelScope.launch {
            settings.collect { current ->
                if (!lockChecked) {
                    lockChecked = true
                    if (!current.appLockPinHash.isNullOrBlank()) {
                        _uiState.update { it.copy(isAppUnlocked = false) }
                    }
                }
            }
        }
        refreshApps()
        refreshDiagnostics()
    }

    fun isArabicActive(appSettings: AppSettings): Boolean {
        return when (appSettings.language) {
            AppLanguage.ARABIC -> true
            AppLanguage.ENGLISH -> false
            AppLanguage.SYSTEM -> {
                val cfg: Configuration = getApplication<Application>().resources.configuration
                val lang = cfg.locales.get(0)?.language ?: "ar"
                lang.startsWith("ar", ignoreCase = true)
            }
        }
    }

    fun selectTab(tab: MainTab) {
        _uiState.update { it.copy(currentTab = tab) }
        if (tab == MainTab.SYSTEM) refreshDiagnostics()
    }

    fun setHomeFilter(filter: HomeFilter) {
        _uiState.update { it.copy(homeFilter = filter) }
    }

    fun setAppsFilter(filter: AppsFilter) {
        _uiState.update { it.copy(appsFilter = filter) }
    }

    fun setAppsSearch(query: String) {
        _uiState.update { it.copy(appsSearchQuery = query) }
    }

    fun setClonesSearch(query: String) {
        _uiState.update { it.copy(clonesSearchQuery = query) }
    }

    fun toggleShowSystemApps() {
        _uiState.update { it.copy(showSystemApps = !it.showSystemApps) }
    }

    fun openCreateDialog(request: CreateCloneRequest) {
        _uiState.update { it.copy(pendingCreateRequest = request) }
    }

    fun dismissCreateDialog() {
        _uiState.update { it.copy(pendingCreateRequest = null) }
    }

    fun openEditSheet(clone: CloneInstance) {
        _uiState.update { it.copy(editingClone = clone) }
    }

    fun dismissEditSheet() {
        _uiState.update { it.copy(editingClone = null) }
    }

    fun refreshNotificationPermission() {
        val allowed = notificationHelper.canPostNotifications()
        _uiState.update { it.copy(notificationPermissionGranted = allowed) }
    }

    fun unlockApp(pin: String): Boolean {
        val ok = PinSecurity.verifyPin(pin, settings.value.appLockPinHash)
        if (ok) _uiState.update { it.copy(isAppUnlocked = true) }
        return ok
    }

    fun refreshApps() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingApps = true) }
            val apps = runCatching { repository.discoverApps() }.getOrDefault(emptyList())
            _uiState.update { it.copy(discoveredApps = apps, isLoadingApps = false) }
        }
    }

    fun refreshDiagnostics() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingDiagnostics = true) }
            val report = runCatching { repository.buildDiagnostics() }.getOrNull()
            _uiState.update {
                it.copy(
                    diagnostics = report,
                    isLoadingDiagnostics = false,
                    notificationPermissionGranted = notificationHelper.canPostNotifications(),
                )
            }
        }
    }

    fun runSelfTests() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRunningSelfTests = true) }
            val results = repository.runSelfTests()
            _uiState.update { it.copy(selfTestResults = results, isRunningSelfTests = false) }
            val passed = results.count { it.passed }
            _events.emit(
                UiEvent.ShowMessage(
                    messageAr = "اكتمل فحص العزل: نجح $passed من ${results.size}",
                    messageEn = "Self-test finished: $passed/${results.size} passed",
                ),
            )
        }
    }

    fun createClone(
        packageName: String,
        sourceAppName: String,
        displayName: String,
        engineType: EngineType,
        targetUrl: String,
        accentColorHex: Long,
        badgeSymbol: String,
        notificationsEnabled: Boolean,
        desktopUserAgent: Boolean,
        plainPin: String?,
    ) {
        viewModelScope.launch {
            val result = repository.createClone(
                packageName = packageName,
                sourceAppName = sourceAppName,
                displayName = displayName,
                engineType = engineType,
                targetUrl = targetUrl,
                accentColorHex = accentColorHex,
                badgeSymbol = badgeSymbol,
                notificationsEnabled = notificationsEnabled,
                desktopUserAgent = desktopUserAgent,
                plainPin = plainPin,
            )
            result.onSuccess { created ->
                _uiState.update { it.copy(pendingCreateRequest = null, currentTab = MainTab.CLONES) }
                refreshDiagnostics()
                _events.emit(
                    UiEvent.ShowMessage(
                        messageAr = if (created.slotNumber > 0) {
                            "تم إنشاء «${created.displayName}» في المساحة المعزولة #${created.slotNumber}"
                        } else {
                            "تم ربط «${created.displayName}» بملف العمل"
                        },
                        messageEn = if (created.slotNumber > 0) {
                            "Created '${created.displayName}' in isolated slot #${created.slotNumber}"
                        } else {
                            "Linked '${created.displayName}' to Work Profile"
                        },
                    ),
                )
            }.onFailure { err ->
                if (err.message == "ALL_SLOTS_FULL") {
                    _events.emit(
                        UiEvent.ShowMessage(
                            messageAr = "جميع المساحات المتزامنة (${SlotRegistry.MAX_CONCURRENT_SLOTS}) مستخدمة. احذف نسخة غير لازمة لتحرير مساحة.",
                            messageEn = "All ${SlotRegistry.MAX_CONCURRENT_SLOTS} concurrent isolated slots are full. Delete a clone to free a slot.",
                        ),
                    )
                } else {
                    _events.emit(
                        UiEvent.ShowMessage(
                            messageAr = "تعذر إنشاء النسخة: ${err.message}",
                            messageEn = "Failed to create clone: ${err.message}",
                        ),
                    )
                }
            }
        }
    }

    fun launchClone(clone: CloneInstance) {
        viewModelScope.launch {
            val isAr = isArabicActive(settings.value)
            val result = repository.launchClone(clone, isAr)
            result.onFailure { err ->
                _events.emit(
                    UiEvent.ShowMessage(
                        messageAr = "تعذر تشغيل النسخة: ${err.message}",
                        messageEn = "Could not launch clone: ${err.message}",
                    ),
                )
            }
        }
    }

    fun updateClone(updated: CloneInstance) {
        viewModelScope.launch {
            repository.updateClone(updated)
            _uiState.update { it.copy(editingClone = updated) }
            _events.emit(
                UiEvent.ShowMessage(
                    messageAr = "تم تحديث إعدادات «${updated.displayName}»",
                    messageEn = "Updated '${updated.displayName}'",
                ),
            )
        }
    }

    fun togglePinClone(clone: CloneInstance) {
        viewModelScope.launch {
            val updated = clone.copy(isPinned = !clone.isPinned)
            repository.updateClone(updated)
            if (_uiState.value.editingClone?.id == clone.id) {
                _uiState.update { it.copy(editingClone = updated) }
            }
        }
    }

    fun setClonePin(clone: CloneInstance, plainPin: String?) {
        viewModelScope.launch {
            repository.setClonePin(clone, plainPin)
            _uiState.update { it.copy(editingClone = null) }
            _events.emit(
                UiEvent.ShowMessage(
                    messageAr = if (plainPin.isNullOrBlank()) "تم إلغاء قفل النسخة" else "تم تفعيل رمز القفل للنسخة",
                    messageEn = if (plainPin.isNullOrBlank()) "Clone PIN removed" else "Clone PIN lock enabled",
                ),
            )
        }
    }

    fun sendTestNotification(clone: CloneInstance) {
        viewModelScope.launch {
            if (!settings.value.globalNotificationsEnabled || !clone.notificationsEnabled) {
                _events.emit(
                    UiEvent.ShowMessage(
                        messageAr = "إشعارات هذه النسخة متوقفة حالياً",
                        messageEn = "Notifications are currently disabled for this clone",
                    ),
                )
                return@launch
            }
            val isAr = isArabicActive(settings.value)
            val sent = notificationHelper.sendCloneAlert(
                clone = clone,
                title = clone.displayName,
                body = if (isAr) {
                    "إشعار تجريبي مستقل — اضغط لفتح هذه المساحة مباشرة"
                } else {
                    "Isolated test alert — tap to launch this clone directly"
                },
                isArabic = isAr,
            )
            _events.emit(
                UiEvent.ShowMessage(
                    messageAr = if (sent) "تم إرسال إشعار مستقل بنجاح" else "يرجى منح إذن الإشعارات أولاً",
                    messageEn = if (sent) "Isolated notification sent" else "Please grant notification permission first",
                ),
            )
        }
    }

    fun clearCloneCache(clone: CloneInstance) {
        viewModelScope.launch {
            val freed = repository.clearCloneCache(clone)
            refreshDiagnostics()
            _events.emit(
                UiEvent.ShowMessage(
                    messageAr = "تم تحرير ${StorageInspector.formatBytes(freed)} من الذاكرة المؤقتة",
                    messageEn = "Freed ${StorageInspector.formatBytes(freed)} of cache",
                ),
            )
        }
    }

    fun deleteClone(clone: CloneInstance) {
        viewModelScope.launch {
            repository.deleteClone(clone)
            _uiState.update { it.copy(editingClone = null) }
            refreshDiagnostics()
            _events.emit(
                UiEvent.ShowMessage(
                    messageAr = "تم حذف «${clone.displayName}» ومسح بياناتها بالكامل",
                    messageEn = "Deleted '${clone.displayName}' and wiped isolated data",
                ),
            )
        }
    }

    fun clearAllCaches() {
        viewModelScope.launch {
            val freed = repository.clearAllCaches()
            refreshDiagnostics()
            _events.emit(
                UiEvent.ShowMessage(
                    messageAr = "تم تنظيف ${StorageInspector.formatBytes(freed)} من جميع المساحات",
                    messageEn = "Cleared ${StorageInspector.formatBytes(freed)} across all sandboxes",
                ),
            )
        }
    }

    fun wipeAllClones() {
        viewModelScope.launch {
            repository.wipeAllClones()
            refreshDiagnostics()
            _events.emit(
                UiEvent.ShowMessage(
                    messageAr = "تم مسح جميع النسخ والبيانات المعزولة",
                    messageEn = "All clones and isolated storage wiped",
                ),
            )
        }
    }

    fun clearLogs() {
        viewModelScope.launch {
            repository.clearLogs()
        }
    }

    fun launchManagedProfileSetup() {
        viewModelScope.launch {
            val intent = profileManager.buildProvisionManagedProfileIntent()
            if (intent != null) {
                _events.emit(UiEvent.StartIntent(intent))
            } else {
                _events.emit(
                    UiEvent.ShowMessage(
                        messageAr = "هذا الجهاز لا يدعم إنشاء ملف العمل (Managed Profile)",
                        messageEn = "This device does not advertise Android Managed Profile support",
                    ),
                )
            }
        }
    }

    fun launchOriginalApp(packageName: String) {
        viewModelScope.launch {
            if (!profileManager.launchOriginalApp(packageName)) {
                _events.emit(
                    UiEvent.ShowMessage(
                        messageAr = "تعذر فتح التطبيق الأصلي على هذا الجهاز",
                        messageEn = "Original app is not installed on this device",
                    ),
                )
            }
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { settingsStore.setLanguage(language) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsStore.setThemeMode(mode) }
    }

    fun setGlobalNotifications(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setGlobalNotifications(enabled) }
    }

    fun setCompactGrid(compact: Boolean) {
        viewModelScope.launch { settingsStore.setCompactGrid(compact) }
    }

    fun setDefaultDesktopUa(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setDefaultDesktopUa(enabled) }
    }

    fun setAppLockPin(plainPin: String?) {
        viewModelScope.launch {
            val hash = plainPin?.takeIf { it.length == 4 }?.let { PinSecurity.hashPin(it) }
            settingsStore.setAppLockPinHash(hash)
            _uiState.update { it.copy(isAppUnlocked = true) }
            _events.emit(
                UiEvent.ShowMessage(
                    messageAr = if (hash != null) "تم تفعيل قفل التطبيق" else "تم تعطيل قفل التطبيق",
                    messageEn = if (hash != null) "App lock enabled" else "App lock disabled",
                ),
            )
        }
    }
}
