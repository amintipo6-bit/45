package com.example

import android.app.Application
import android.os.Build
import android.webkit.WebView
import com.example.data.local.SettingsDataStore
import com.example.data.local.XCloneDatabase
import com.example.data.repository.CloneRepository
import com.example.engine.CloneNotificationHelper
import com.example.engine.ProfileManager
import com.example.engine.SlotRegistry

class AppContainer(application: Application) {
    val database: XCloneDatabase by lazy { XCloneDatabase.getInstance(application) }
    val settingsDataStore: SettingsDataStore by lazy { SettingsDataStore(application) }
    val notificationHelper: CloneNotificationHelper by lazy { CloneNotificationHelper(application) }
    val profileManager: ProfileManager by lazy { ProfileManager(application, notificationHelper) }
    val repository: CloneRepository by lazy {
        CloneRepository(
            context = application,
            cloneDao = database.cloneDao(),
            logDao = database.cloneLogDao(),
            profileManager = profileManager,
            notificationHelper = notificationHelper,
        )
    }
}

class XCloneApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        // Assign an OS-isolated WebView data directory suffix per secondary container process
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val processName = getProcessName()
            val slot = SlotRegistry.slotNumberFromProcessName(processName)
            if (slot != null) {
                runCatching {
                    WebView.setDataDirectorySuffix(SlotRegistry.suffixForSlot(slot))
                }
            }
        }
        container = AppContainer(this)
        if (SlotRegistry.slotNumberFromProcessName(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) getProcessName() else packageName,
            ) == null
        ) {
            container.notificationHelper.ensureSystemChannel()
        }
    }
}
