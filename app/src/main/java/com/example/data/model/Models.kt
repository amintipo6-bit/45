package com.example.data.model

import android.graphics.Bitmap
import androidx.compose.runtime.Immutable

enum class EngineType(val key: String) {
    WEB_SANDBOX("WEB_SANDBOX"),
    MANAGED_PROFILE("MANAGED_PROFILE"),
}

enum class CompatibilityTier {
    WEB_SANDBOX_AND_PROFILE,
    PROFILE_RECOMMENDED,
    RESTRICTED_PROTECTED,
}

enum class AppLanguage(val code: String) {
    ARABIC("ar"),
    ENGLISH("en"),
    SYSTEM("system"),
}

enum class ThemeMode(val code: String) {
    SYSTEM("system"),
    DARK("dark"),
    LIGHT("light"),
}

enum class HomeFilter {
    ALL,
    WEB_SANDBOX,
    MANAGED_PROFILE,
    PINNED,
}

enum class AppsFilter {
    ALL,
    WEB_READY,
    PROFILE_ONLY,
    RESTRICTED,
}

enum class MainTab {
    CLONES,
    APPS,
    SYSTEM,
    SETTINGS,
}

@Immutable
data class CloneInstance(
    val id: String,
    val packageName: String,
    val sourceAppName: String,
    val displayName: String,
    val engineType: EngineType,
    val slotNumber: Int, // 1..8 for dedicated OS process WEB_SANDBOX; 0 for MANAGED_PROFILE
    val targetUrl: String,
    val accentColorHex: Long,
    val badgeSymbol: String, // e.g., "1", "2", "W", "P"
    val userProfileSerial: Long, // Android UserManager serial for MANAGED_PROFILE
    val notificationsEnabled: Boolean,
    val isPinned: Boolean,
    val pinHash: String?, // Optional per-clone SHA-256 PIN lock
    val desktopUserAgent: Boolean,
    val storageBytes: Long,
    val launchCount: Int,
    val lastLaunchedAt: Long,
    val createdAt: Long,
    val lastError: String?,
)

@Immutable
data class DiscoveredApp(
    val packageName: String,
    val label: String,
    val versionName: String,
    val versionCode: Long,
    val isSystemApp: Boolean,
    val compatibility: CompatibilityTier,
    val presetUrl: String?,
    val accentColorHex: Long,
    val isInstalledInManagedProfile: Boolean,
    val iconBitmap: Bitmap? = null,
    val reasonAr: String,
    val reasonEn: String,
)

@Immutable
data class WebServicePreset(
    val id: String,
    val packageName: String,
    val nameEn: String,
    val nameAr: String,
    val url: String,
    val accentColorHex: Long,
    val symbol: String,
    val desktopPreferred: Boolean = false,
)

@Immutable
data class ProfileSummary(
    val serialNumber: Long,
    val labelAr: String,
    val labelEn: String,
    val isPrimary: Boolean,
    val isManagedProfile: Boolean,
    val appCount: Int,
)

@Immutable
data class DiagnosticReport(
    val androidVersion: String,
    val apiLevel: Int,
    val manufacturer: String,
    val model: String,
    val buildDisplay: String,
    val isInfinixOrXos: Boolean,
    val xosVersionLabel: String?,
    val webViewPackage: String,
    val webViewVersion: String,
    val totalRamMb: Long,
    val availableRamMb: Long,
    val isLowRamDevice: Boolean,
    val activeProcessName: String,
    val hasManagedProfile: Boolean,
    val isProfileOwner: Boolean,
    val isManagedProfileSupported: Boolean,
    val profiles: List<ProfileSummary>,
    val notificationsAllowed: Boolean,
    val usedSlots: Int,
    val maxSlots: Int,
    val totalCloneStorageBytes: Long,
    val batteryOptimizationIgnored: Boolean,
)

@Immutable
data class SelfTestResult(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val passed: Boolean,
    val detailAr: String,
    val detailEn: String,
    val durationMs: Long,
)

@Immutable
data class AppSettings(
    val language: AppLanguage = AppLanguage.ARABIC,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val globalNotificationsEnabled: Boolean = true,
    val appLockPinHash: String? = null,
    val compactGrid: Boolean = false,
    val defaultDesktopUa: Boolean = false,
)
