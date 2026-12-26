package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.CloneLogEntity
import com.example.data.model.DiagnosticReport
import com.example.data.model.SelfTestResult
import com.example.engine.StorageInspector
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SystemDiagnosticsScreen(
    diagnostics: DiagnosticReport?,
    isLoadingDiagnostics: Boolean,
    selfTestResults: List<SelfTestResult>,
    isRunningSelfTests: Boolean,
    logs: List<CloneLogEntity>,
    isArabic: Boolean,
    onRefreshDiagnostics: () -> Unit,
    onRunSelfTests: () -> Unit,
    onSetupManagedProfile: () -> Unit,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            SectionHeader(
                title = if (isArabic) "فحص النظام والهندسة المعمارية" else "System & Isolation Architecture",
                subtitle = if (isArabic) {
                    "تقرير حقيقي لبيئة Android الحالية دون أي اعتماد على خدمات XOS"
                } else {
                    "Live Android runtime diagnostics — zero XOS private API dependencies"
                },
                trailing = {
                    IconButton(onClick = onRefreshDiagnostics) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh")
                    }
                },
            )
        }

        // Device & OS Snapshot
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (isLoadingDiagnostics && diagnostics == null) {
                        Box(modifier = Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    } else if (diagnostics != null) {
                        DiagnosticRow(
                            label = if (isArabic) "نظام التشغيل" else "OS Version",
                            value = "Android ${diagnostics.androidVersion} (API ${diagnostics.apiLevel})",
                        )
                        DiagnosticRow(
                            label = if (isArabic) "الجهاز" else "Device",
                            value = "${diagnostics.manufacturer} ${diagnostics.model}".trim(),
                        )
                        DiagnosticRow(
                            label = if (isArabic) "بيئة Infinix / XOS" else "Infinix / XOS",
                            value = if (diagnostics.isInfinixOrXos) {
                                diagnostics.xosVersionLabel ?: "Detected"
                            } else {
                                if (isArabic) "جهاز Android قياسي (متوافق)" else "Standard Android (Compatible)"
                            },
                        )
                        DiagnosticRow(
                            label = if (isArabic) "محرك WebView" else "WebView Engine",
                            value = "v${diagnostics.webViewVersion}",
                        )
                        DiagnosticRow(
                            label = if (isArabic) "الذاكرة العشوائية (RAM)" else "RAM Headroom",
                            value = "${diagnostics.availableRamMb} / ${diagnostics.totalRamMb} MB",
                        )
                        DiagnosticRow(
                            label = if (isArabic) "المساحات المتزامنة" else "Active Process Slots",
                            value = "${diagnostics.usedSlots} / ${diagnostics.maxSlots}",
                        )
                        DiagnosticRow(
                            label = if (isArabic) "تخزين النسخ الفعلي" else "Isolated Storage Used",
                            value = StorageInspector.formatBytes(diagnostics.totalCloneStorageBytes),
                        )
                        DiagnosticRow(
                            label = if (isArabic) "ملفات المستخدم (OS Profiles)" else "OS User Profiles",
                            value = "${diagnostics.profiles.size}",
                        )
                    }
                }
            }
        }

        // Real Android Managed Profile Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AdminPanelSettings,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isArabic) "ملف العمل المعزول (Managed Profile)" else "Android Managed Profile",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (diagnostics?.hasManagedProfile == true) {
                                    if (isArabic) "نشط على الجهاز — جاهز لتشغيل حساب ثانٍ أصلي" else "Active on device — native dual-account ready"
                                } else {
                                    if (isArabic) "عزل رسمي من نواة Android دون Root" else "Official kernel-level isolation — no Root"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (diagnostics?.hasManagedProfile == true) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (isArabic) {
                            "ينشئ نظام Android مساحة مستخدم منفصلة تماماً لتثبيت نسخة ثانية من التطبيقات الأصلية (مثل واتساب، الألعاب، والتطبيقات البنكية) دون أي حقن برمجي أو خطر حظر."
                        } else {
                            "Provisions an official secondary Android user profile with kernel-isolated storage for native apps (WhatsApp, games, banking) without hooking or ban risks."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    if (diagnostics?.profiles?.isNotEmpty() == true) {
                        Spacer(modifier = Modifier.height(10.dp))
                        diagnostics.profiles.forEach { profile ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (isArabic) profile.labelAr else profile.labelEn,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                StatusPill(
                                    text = "${profile.appCount} ${if (isArabic) "تطبيق" else "apps"}",
                                    color = if (profile.isPrimary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onSetupManagedProfile,
                        enabled = diagnostics?.isManagedProfileSupported != false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("setup_managed_profile_btn"),
                    ) {
                        Icon(Icons.Filled.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (diagnostics?.hasManagedProfile == true) {
                                if (isArabic) "إعادة فحص أو إدارة ملف العمل" else "Verify / Configure Managed Profile"
                            } else {
                                if (isArabic) "إنشاء ملف عمل معزول (Android 15)" else "Provision Managed Profile"
                            },
                        )
                    }
                }
            }
        }

        // Built-in Real On-Device Self-Test Runner
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isArabic) "اختبار العزل والاستقرار الذاتي" else "On-Device Isolation Self-Tests",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (isArabic) {
                                    "يتحقق فعلياً من فصل المجلدات وRoom والقنوات والذاكرة"
                                } else {
                                    "Actively verifies directory isolation, Room, channels & RAM"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (isRunningSelfTests) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onRunSelfTests,
                        enabled = !isRunningSelfTests,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("run_selftests_btn"),
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isArabic) "تشغيل الفحص الآن (6 اختبارات)" else "Run Verification Suite (6 Tests)")
                    }

                    if (selfTestResults.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider()
                        Spacer(modifier = Modifier.height(8.dp))
                        selfTestResults.forEach { result ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Icon(
                                    imageVector = if (result.passed) Icons.Filled.CheckCircle else Icons.Filled.Error,
                                    contentDescription = null,
                                    tint = if (result.passed) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp).padding(top = 2.dp),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isArabic) result.titleAr else result.titleEn,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = "${if (isArabic) result.detailAr else result.detailEn} (${result.durationMs}ms)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Honest Compatibility Matrix
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isArabic) "مصفوفة التوافق والقيود الواقعية (Android 15)" else "Compatibility & Android 15 Limits",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    CompatibilityBullet(
                        icon = Icons.Filled.VerifiedUser,
                        color = MaterialTheme.colorScheme.tertiary,
                        title = if (isArabic) "مساحات الويب المعزولة (:clone_slot_1..8)" else "Isolated Web Sandboxes (:clone_slot_1..8)",
                        body = if (isArabic) {
                            "عزل فعلي لكل عملية مع مجلد كوكيز وبيانات منفصل وبطاقة مستقلة في قائمة المهام (Recents). مثالية لواتساب ويب وتيليجرام وإنستغرام وفيسبوك وجيميل."
                        } else {
                            "True per-process OS isolation with separate cookie directories & Recents task cards. Ideal for WhatsApp Web, Telegram, Instagram, Facebook & Gmail."
                        },
                    )
                    CompatibilityBullet(
                        icon = Icons.Filled.Info,
                        color = MaterialTheme.colorScheme.primary,
                        title = if (isArabic) "ملف العمل (Managed Profile)" else "Android Managed Profile",
                        body = if (isArabic) {
                            "يعزل التطبيقات الأصلية على مستوى نواة Android (حساب ثانٍ إضافي). يسمح النظام بملف عمل واحد لكل جهاز دون Root."
                        } else {
                            "Kernel-isolated native app cloning (1 extra OS profile per device, zero Root required)."
                        },
                    )
                    CompatibilityBullet(
                        icon = Icons.Filled.Warning,
                        color = Color(0xFFF59E0B),
                        title = if (isArabic) "ما لا نعد به (بشفافية تقنية)" else "Explicit Technical Boundaries",
                        body = if (isArabic) {
                            "يمنع Android 14/15 تحميل ملفات DEX قابلة للتعديل (DCL) ويحظر الواجهات المخفية. لذلك لا نستخدم محركات حقن غير مستقرة تعرض حسابات البنوك والألعاب للحظر أو الانهيار."
                        } else {
                            "Android 14/15 enforces read-only DEX (DCL) and blocks hidden APIs. We intentionally avoid unstable hooking sandboxes that crash or ban banking and game accounts."
                        },
                    )
                }
            }
        }

        // Diagnostic Logs Header
        item {
            SectionHeader(
                title = if (isArabic) "سجل العمليات والأخطاء (${logs.size})" else "Runtime Event Log (${logs.size})",
                trailing = {
                    if (logs.isNotEmpty()) {
                        TextButton(onClick = onClearLogs) {
                            Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isArabic) "مسح السجل" else "Clear")
                        }
                    }
                },
            )
        }

        if (logs.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = if (isArabic) "لا توجد أحداث مسجلة بعد." else "No runtime events recorded yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        } else {
            items(logs.take(30), key = { it.id }) { log ->
                LogRow(log = log)
            }
        }
    }
}

@Composable
private fun DiagnosticRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun CompatibilityBullet(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    title: String,
    body: String,
) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun LogRow(log: CloneLogEntity) {
    val formatter = SimpleDateFormat("HH:mm:ss", Locale.US)
    val badgeColor = when (log.level) {
        "ERROR" -> MaterialTheme.colorScheme.error
        "WARN" -> Color(0xFFF59E0B)
        else -> MaterialTheme.colorScheme.tertiary
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.Top,
        ) {
            StatusPill(text = log.level, color = badgeColor)
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = log.message,
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    text = formatter.format(Date(log.timestamp)),
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFamily,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
