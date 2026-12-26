package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.model.AppLanguage
import com.example.data.model.AppSettings
import com.example.data.model.ThemeMode
import com.example.ui.components.PinSetupDialog
import com.example.ui.components.SectionHeader
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun SettingsScreen(
    settings: AppSettings,
    notificationPermissionGranted: Boolean,
    isArabic: Boolean,
    onLanguageChange: (AppLanguage) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onGlobalNotificationsChange: (Boolean) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onCompactGridChange: (Boolean) -> Unit,
    onDefaultDesktopUaChange: (Boolean) -> Unit,
    onSetAppLockPin: (String?) -> Unit,
    onClearAllCaches: () -> Unit,
    onWipeAllClones: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showPinDialog by remember { mutableStateOf(false) }
    var showWipeDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            SectionHeader(
                title = if (isArabic) "الإعدادات والخصوصية" else "Settings & Privacy",
                subtitle = if (isArabic) {
                    "تحكم كامل في اللغة والمظهر والإشعارات والأداء"
                } else {
                    "Full control over language, theme, alerts & battery"
                },
            )
        }

        // Language & RTL
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (isArabic) "اللغة والاتجاه (RTL / LTR)" else "Language & Layout Direction",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = settings.language == AppLanguage.ARABIC,
                            onClick = { onLanguageChange(AppLanguage.ARABIC) },
                            label = { Text("العربية") },
                            modifier = Modifier.testTag("lang_ar_chip"),
                        )
                        FilterChip(
                            selected = settings.language == AppLanguage.ENGLISH,
                            onClick = { onLanguageChange(AppLanguage.ENGLISH) },
                            label = { Text("English") },
                            modifier = Modifier.testTag("lang_en_chip"),
                        )
                        FilterChip(
                            selected = settings.language == AppLanguage.SYSTEM,
                            onClick = { onLanguageChange(AppLanguage.SYSTEM) },
                            label = { Text(if (isArabic) "النظام" else "System") },
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (isArabic) "المظهر (Theme)" else "Appearance",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = settings.themeMode == ThemeMode.DARK,
                            onClick = { onThemeModeChange(ThemeMode.DARK) },
                            label = { Text(if (isArabic) "داكن" else "Dark") },
                            modifier = Modifier.testTag("theme_dark_chip"),
                        )
                        FilterChip(
                            selected = settings.themeMode == ThemeMode.LIGHT,
                            onClick = { onThemeModeChange(ThemeMode.LIGHT) },
                            label = { Text(if (isArabic) "فاتح" else "Light") },
                            modifier = Modifier.testTag("theme_light_chip"),
                        )
                        FilterChip(
                            selected = settings.themeMode == ThemeMode.SYSTEM,
                            onClick = { onThemeModeChange(ThemeMode.SYSTEM) },
                            label = { Text(if (isArabic) "تلقائي" else "System") },
                        )
                    }
                }
            }
        }

        // Display & Runtime defaults
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsToggleRow(
                        icon = Icons.Filled.GridView,
                        title = if (isArabic) "عرض الشبكة المضغوطة" else "Compact Grid Layout",
                        subtitle = if (isArabic) "عرض نسختين في كل صف بالصفحة الرئيسية" else "Show two clone cards per row on Home",
                        checked = settings.compactGrid,
                        onCheckedChange = onCompactGridChange,
                    )
                    HorizontalDivider()
                    SettingsToggleRow(
                        icon = Icons.Filled.DesktopWindows,
                        title = if (isArabic) "تفعيل وضع سطح المكتب افتراضياً" else "Default Desktop User-Agent",
                        subtitle = if (isArabic) "مفيد لخدمات WhatsApp Web وDiscord" else "Helpful for WhatsApp Web & Discord",
                        checked = settings.defaultDesktopUa,
                        onCheckedChange = onDefaultDesktopUaChange,
                    )
                }
            }
        }

        // Notifications & Battery Optimization (Infinix XOS Friendly)
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingsToggleRow(
                        icon = Icons.Filled.Notifications,
                        title = if (isArabic) "إشعارات النسخ المستقلة" else "Isolated Clone Notifications",
                        subtitle = if (notificationPermissionGranted) {
                            if (isArabic) "إذن الإشعارات مفعّل" else "System permission granted"
                        } else {
                            if (isArabic) "اضغط لمنح إذن الإشعارات" else "Permission needed for alerts"
                        },
                        checked = settings.globalNotificationsEnabled,
                        onCheckedChange = onGlobalNotificationsChange,
                    )
                    if (!notificationPermissionGranted) {
                        OutlinedButton(
                            onClick = onRequestNotificationPermission,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(if (isArabic) "منح إذن الإشعارات" else "Grant Notification Permission")
                        }
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
                                    )
                                }
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.BatteryChargingFull, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isArabic) "تحسين البطارية والأداء (XOS)" else "Battery Optimization (XOS Friendly)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = if (isArabic) {
                                    "استثنِ التطبيق لمنع نظام Infinix XOS من إيقاف النسخ في الخلفية"
                                } else {
                                    "Exempt X Clone Pro to prevent aggressive XOS background killing"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                            data = Uri.fromParts("package", context.packageName, null)
                                        },
                                    )
                                }
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = if (isArabic) "إدارة قنوات الإشعارات في إعدادات Android" else "Manage Channels in Android Settings",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }

        // Security & Privacy
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showPinDialog = true }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isArabic) "قفل تطبيق X Clone Pro برمز PIN" else "App Lock PIN",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = if (!settings.appLockPinHash.isNullOrBlank()) {
                                    if (isArabic) "مفعّل (مشفّر بـ SHA-256 محلياً)" else "Enabled (SHA-256 hashed locally)"
                                } else {
                                    if (isArabic) "غير مفعّل" else "Disabled"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    HorizontalDivider()

                    Row(verticalAlignment = Alignment.Top) {
                        Icon(Icons.Filled.PrivacyTip, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isArabic) "الخصوصية المطلقة (0% خوادم خارجية)" else "Strict Local Privacy (0% Cloud Telemetry)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (isArabic) {
                                    "لا يرسل التطبيق أي كلمات مرور أو ملفات أو بيانات استخدام إلى أي خادم خارجي. تم تعطيل النسخ السحابي التلقائي لمجلدات الجلسات لحماية حساباتك."
                                } else {
                                    "Zero passwords, cookies, or usage analytics leave your device. Auto Backup is explicitly disabled for all isolated sandbox directories."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onClearAllCaches,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isArabic) "تنظيف الكاش" else "Clear Cache", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { showWipeDialog = true },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                Icons.Filled.DeleteForever,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                if (isArabic) "مسح الكل" else "Wipe All",
                                color = MaterialTheme.colorScheme.error,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        // About & Build Info
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("X Clone Pro v${BuildConfig.VERSION_NAME}", fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = BuildConfig.APPLICATION_ID,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isArabic) {
                            "متوافق مع Android 12 و13 و14 و15 وواجهة Infinix XOS دون Root."
                        } else {
                            "Designed for Android 12, 13, 14, 15 & Infinix XOS without Root."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    if (showPinDialog) {
        PinSetupDialog(
            title = if (isArabic) "تعيين قفل التطبيق (4 أرقام)" else "Set App Lock PIN (4 digits)",
            hasExistingPin = !settings.appLockPinHash.isNullOrBlank(),
            isArabic = isArabic,
            onDismiss = { showPinDialog = false },
            onSave = { pin ->
                showPinDialog = false
                onSetAppLockPin(pin)
            },
        )
    }

    if (showWipeDialog) {
        AlertDialog(
            onDismissRequest = { showWipeDialog = false },
            title = { Text(if (isArabic) "مسح جميع النسخ والبيانات؟" else "Wipe All Clones & Data?") },
            text = {
                Text(
                    if (isArabic) {
                        "سيتم حذف جميع النسخ المنشأة ومسح ملفات الارتباط ومساحات التخزين المعزولة بالكامل. التطبيقات الأصلية على هاتفك لن تتأثر."
                    } else {
                        "Deletes all created clones and wipes every isolated sandbox directory. Your original apps remain untouched."
                    },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showWipeDialog = false
                    onWipeAllClones()
                }) {
                    Text(if (isArabic) "مسح نهائي" else "Wipe All", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showWipeDialog = false }) {
                    Text(if (isArabic) "إلغاء" else "Cancel")
                }
            },
        )
    }
}

@Composable
private fun SettingsToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
