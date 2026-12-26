package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import com.example.data.model.AppSettings
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.xCloneDataStore: DataStore<Preferences> by preferencesDataStore(name = "xclone_prefs")

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val GLOBAL_NOTIFICATIONS = booleanPreferencesKey("global_notifications")
        val APP_LOCK_PIN_HASH = stringPreferencesKey("app_lock_pin_hash")
        val COMPACT_GRID = booleanPreferencesKey("compact_grid")
        val DEFAULT_DESKTOP_UA = booleanPreferencesKey("default_desktop_ua")
    }

    val settingsFlow: Flow<AppSettings> = context.xCloneDataStore.data.map { prefs ->
        val langCode = prefs[Keys.LANGUAGE] ?: AppLanguage.ARABIC.code
        val themeCode = prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.code
        AppSettings(
            language = AppLanguage.entries.firstOrNull { it.code == langCode } ?: AppLanguage.ARABIC,
            themeMode = ThemeMode.entries.firstOrNull { it.code == themeCode } ?: ThemeMode.DARK,
            globalNotificationsEnabled = prefs[Keys.GLOBAL_NOTIFICATIONS] ?: true,
            appLockPinHash = prefs[Keys.APP_LOCK_PIN_HASH]?.takeIf { it.isNotBlank() },
            compactGrid = prefs[Keys.COMPACT_GRID] ?: false,
            defaultDesktopUa = prefs[Keys.DEFAULT_DESKTOP_UA] ?: false,
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.xCloneDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setThemeMode(themeMode: ThemeMode) {
        context.xCloneDataStore.edit { it[Keys.THEME_MODE] = themeMode.code }
    }

    suspend fun setGlobalNotifications(enabled: Boolean) {
        context.xCloneDataStore.edit { it[Keys.GLOBAL_NOTIFICATIONS] = enabled }
    }

    suspend fun setAppLockPinHash(hash: String?) {
        context.xCloneDataStore.edit { prefs ->
            if (hash.isNullOrBlank()) prefs.remove(Keys.APP_LOCK_PIN_HASH)
            else prefs[Keys.APP_LOCK_PIN_HASH] = hash
        }
    }

    suspend fun setCompactGrid(compact: Boolean) {
        context.xCloneDataStore.edit { it[Keys.COMPACT_GRID] = compact }
    }

    suspend fun setDefaultDesktopUa(enabled: Boolean) {
        context.xCloneDataStore.edit { it[Keys.DEFAULT_DESKTOP_UA] = enabled }
    }
}
