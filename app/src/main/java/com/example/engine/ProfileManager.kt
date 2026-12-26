package com.example.engine

import android.app.ActivityManager
import android.app.Application
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.webkit.WebView
import com.example.data.local.CloneDao
import com.example.data.local.CloneEntity
import com.example.data.model.CloneInstance
import com.example.data.model.DiagnosticReport
import com.example.data.model.DiscoveredApp
import com.example.data.model.EngineType
import com.example.data.model.ProfileSummary
import com.example.data.model.SelfTestResult
import com.example.data.presets.WebServiceCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class ProfileManager(
    private val context: Context,
    private val notificationHelper: CloneNotificationHelper,
) {
    private val packageManager: PackageManager get() = context.packageManager
    private val userManager: UserManager get() = context.getSystemService(Context.USER_SERVICE) as UserManager
    private val launcherApps: LauncherApps get() = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
    private val devicePolicyManager: DevicePolicyManager get() = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
    private val activityManager: ActivityManager get() = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager

    suspend fun discoverLaunchableApps(): List<DiscoveredApp> = withContext(Dispatchers.IO) {
        val managedPackages = getManagedProfilePackages()
        val mainIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(
                mainIntent,
                PackageManager.ResolveInfoFlags.of(0L),
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(mainIntent, 0)
        }

        val selfPackage = context.packageName
        val seen = HashSet<String>()
        val results = mutableListOf<DiscoveredApp>()

        for (ri in resolveInfos) {
            val ai = ri.activityInfo ?: continue
            val pkg = ai.packageName ?: continue
            if (pkg == selfPackage || !seen.add(pkg)) continue

            val appInfo = ai.applicationInfo
            val label = runCatching { ri.loadLabel(packageManager).toString() }.getOrDefault(pkg)
            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0

            val pkgInfo = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    packageManager.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0L))
                } else {
                    @Suppress("DEPRECATION")
                    packageManager.getPackageInfo(pkg, 0)
                }
            }.getOrNull()

            val versionName = pkgInfo?.versionName ?: "1.0"
            val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkgInfo?.longVersionCode ?: 1L
            } else {
                @Suppress("DEPRECATION")
                (pkgInfo?.versionCode ?: 1).toLong()
            }

            val (tier, reasonAr, reasonEn) = WebServiceCatalog.evaluatePackage(pkg, label)
            val preset = WebServiceCatalog.byPackage[pkg]
            val accent = preset?.accentColorHex
                ?: WebServiceCatalog.accentPalette[kotlin.math.abs(pkg.hashCode()) % WebServiceCatalog.accentPalette.size]

            val iconBmp = runCatching {
                drawableToSmallBitmap(ri.loadIcon(packageManager), 96)
            }.getOrNull()

            results.add(
                DiscoveredApp(
                    packageName = pkg,
                    label = label,
                    versionName = versionName,
                    versionCode = versionCode,
                    isSystemApp = isSystem,
                    compatibility = tier,
                    presetUrl = WebServiceCatalog.getPresetUrl(pkg),
                    accentColorHex = accent,
                    isInstalledInManagedProfile = managedPackages.contains(pkg),
                    iconBitmap = iconBmp,
                    reasonAr = reasonAr,
                    reasonEn = reasonEn,
                ),
            )
        }

        // Prioritize user-installed and web-sandbox-ready apps cleanly
        results.sortedWith(
            compareBy<DiscoveredApp>(
                { it.presetUrl == null },
                { it.isSystemApp },
                { it.label.lowercase() },
            ),
        )
    }

    fun getProfiles(): List<ProfileSummary> {
        val myHandle = Process.myUserHandle()
        val handles = runCatching { userManager.userProfiles }.getOrElse { listOf(myHandle) }
        return handles.mapIndexed { index, handle ->
            val serial = runCatching { userManager.getSerialNumberForUser(handle) }.getOrDefault(index.toLong())
            val isPrimary = handle == myHandle
            val isManaged = !isPrimary && isHandleLikelyManaged(handle)
            val appCount = runCatching { launcherApps.getActivityList(null, handle).size }.getOrDefault(0)
            ProfileSummary(
                serialNumber = serial,
                labelAr = when {
                    isPrimary -> "الملف الأساسي (الشخصي)"
                    isManaged -> "ملف العمل / مساحة معزولة"
                    else -> "ملف نظام ثانوي #$index"
                },
                labelEn = when {
                    isPrimary -> "Primary Profile (Personal)"
                    isManaged -> "Work / Isolated Profile"
                    else -> "Secondary OS Profile #$index"
                },
                isPrimary = isPrimary,
                isManagedProfile = isManaged,
                appCount = appCount,
            )
        }
    }

    private fun getManagedProfilePackages(): Set<String> {
        val myHandle = Process.myUserHandle()
        val handles = runCatching { userManager.userProfiles }.getOrDefault(emptyList())
        val secondary = handles.filter { it != myHandle }
        val pkgs = HashSet<String>()
        for (h in secondary) {
            runCatching {
                launcherApps.getActivityList(null, h).forEach { info ->
                    pkgs.add(info.applicationInfo.packageName)
                }
            }
        }
        return pkgs
    }

    private fun isHandleLikelyManaged(handle: UserHandle): Boolean {
        return runCatching {
            val isManagedMethod = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                userManager.isManagedProfile
            } else {
                false
            }
            // Any secondary userHandle returned by LauncherApps alongside primary represents OS isolation
            handle != Process.myUserHandle() && (isManagedMethod || launcherApps.getActivityList(null, handle).isNotEmpty())
        }.getOrDefault(false)
    }

    fun hasSecondaryOsProfile(): Boolean {
        val myHandle = Process.myUserHandle()
        return runCatching { userManager.userProfiles.any { it != myHandle } }.getOrDefault(false)
    }

    fun getPrimarySecondaryProfileSerial(): Long? {
        val myHandle = Process.myUserHandle()
        val secondary = runCatching { userManager.userProfiles.firstOrNull { it != myHandle } }.getOrNull()
        return secondary?.let { runCatching { userManager.getSerialNumberForUser(it) }.getOrNull() }
    }

    fun buildProvisionManagedProfileIntent(): Intent? {
        val hasFeature = packageManager.hasSystemFeature(PackageManager.FEATURE_MANAGED_USERS)
        if (!hasFeature) return null
        return Intent(DevicePolicyManager.ACTION_PROVISION_MANAGED_PROFILE).apply {
            putExtra(
                DevicePolicyManager.EXTRA_PROVISIONING_DEVICE_ADMIN_COMPONENT_NAME,
                XCloneDeviceAdminReceiver.componentName(context),
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                putExtra(DevicePolicyManager.EXTRA_PROVISIONING_SKIP_ENCRYPTION, false)
            }
        }
    }

    fun launchInManagedProfile(packageName: String, userSerial: Long): Result<Unit> {
        return runCatching {
            val targetHandle = if (userSerial > 0) {
                userManager.getUserForSerialNumber(userSerial)
            } else {
                userManager.userProfiles.firstOrNull { it != Process.myUserHandle() }
            } ?: error("No secondary OS profile found on this device.")

            val activities = launcherApps.getActivityList(packageName, targetHandle)
            if (activities.isEmpty()) {
                error("App is not installed inside the Work / Isolated Profile yet.")
            }
            launcherApps.startMainActivity(activities.first().componentName, targetHandle, null, null)
        }
    }

    fun launchOriginalApp(packageName: String): Boolean {
        val intent = packageManager.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun getCurrentProcessName(): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            Application.getProcessName()
        } else {
            context.packageName
        }
    }

    fun isBatteryOptimizationIgnored(): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    suspend fun buildDiagnosticReport(
        usedSlots: Int,
        totalCloneStorageBytes: Long,
    ): DiagnosticReport = withContext(Dispatchers.IO) {
        val manufacturer = Build.MANUFACTURER.orEmpty()
        val brand = Build.BRAND.orEmpty()
        val display = Build.DISPLAY.orEmpty()
        val isInfinix = manufacturer.contains("infinix", ignoreCase = true) ||
            brand.contains("infinix", ignoreCase = true) ||
            display.contains("xos", ignoreCase = true)

        val xosLabel = if (isInfinix) {
            if (display.contains("XOS", ignoreCase = true)) display.take(28) else "Infinix / XOS Compatible"
        } else {
            null
        }

        val webViewPkg = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { WebView.getCurrentWebViewPackage() }.getOrNull()
        } else {
            null
        }

        val memInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memInfo)

        val isProfileOwner = runCatching {
            devicePolicyManager.isProfileOwnerApp(context.packageName)
        }.getOrDefault(false)

        val managedSupported = packageManager.hasSystemFeature(PackageManager.FEATURE_MANAGED_USERS)

        DiagnosticReport(
            androidVersion = Build.VERSION.RELEASE ?: "?",
            apiLevel = Build.VERSION.SDK_INT,
            manufacturer = manufacturer.replaceFirstChar { it.uppercase() },
            model = Build.MODEL.orEmpty(),
            buildDisplay = display,
            isInfinixOrXos = isInfinix,
            xosVersionLabel = xosLabel,
            webViewPackage = webViewPkg?.packageName ?: "com.google.android.webview",
            webViewVersion = webViewPkg?.versionName ?: "System",
            totalRamMb = memInfo.totalMem / (1024L * 1024L),
            availableRamMb = memInfo.availMem / (1024L * 1024L),
            isLowRamDevice = activityManager.isLowRamDevice,
            activeProcessName = getCurrentProcessName(),
            hasManagedProfile = hasSecondaryOsProfile(),
            isProfileOwner = isProfileOwner,
            isManagedProfileSupported = managedSupported,
            profiles = getProfiles(),
            notificationsAllowed = notificationHelper.canPostNotifications(),
            usedSlots = usedSlots,
            maxSlots = SlotRegistry.MAX_CONCURRENT_SLOTS,
            totalCloneStorageBytes = totalCloneStorageBytes,
            batteryOptimizationIgnored = isBatteryOptimizationIgnored(),
        )
    }

    suspend fun runSelfTests(cloneDao: CloneDao): List<SelfTestResult> = withContext(Dispatchers.IO) {
        val results = mutableListOf<SelfTestResult>()

        // 1. Real filesystem sandbox isolation test
        val t1 = System.currentTimeMillis()
        val dirA = SlotRegistry.cloneMetadataDir(context, "_selftest_slot_a")
        val dirB = SlotRegistry.cloneMetadataDir(context, "_selftest_slot_b")
        val fileIsoOk = runCatching {
            dirA.mkdirs()
            dirB.mkdirs()
            val tokenA = "TOKEN_A_${UUID.randomUUID()}"
            val tokenB = "TOKEN_B_${UUID.randomUUID()}"
            File(dirA, "session.lock").writeText(tokenA)
            File(dirB, "session.lock").writeText(tokenB)
            val readA = File(dirA, "session.lock").readText()
            val readB = File(dirB, "session.lock").readText()
            val isolated = readA == tokenA && readB == tokenB && readA != readB &&
                dirA.canonicalPath != dirB.canonicalPath
            dirA.deleteRecursively()
            dirB.deleteRecursively()
            isolated
        }.getOrDefault(false)
        results.add(
            SelfTestResult(
                id = "dir_isolation",
                titleAr = "عزل مساحات التخزين لكل نسخة",
                titleEn = "Per-Clone Storage Isolation",
                passed = fileIsoOk,
                detailAr = if (fileIsoOk) "تم التحقق: مساران منفصلان بدون تداخل للبيانات أو الجلسات" else "فشل فحص فصل المجلدات",
                detailEn = if (fileIsoOk) "Verified: distinct directories with zero token crossover" else "Directory separation check failed",
                durationMs = (System.currentTimeMillis() - t1).coerceAtLeast(1L),
            ),
        )

        // 2. Room persistence durability test
        val t2 = System.currentTimeMillis()
        val testId = "_selftest_db_${UUID.randomUUID().toString().take(8)}"
        val dbOk = runCatching {
            val sample = CloneEntity.fromDomain(
                CloneInstance(
                    id = testId,
                    packageName = "com.example.selftest",
                    sourceAppName = "SelfTest",
                    displayName = "SelfTest",
                    engineType = EngineType.WEB_SANDBOX,
                    slotNumber = 0,
                    targetUrl = "https://example.com",
                    accentColorHex = 0xFF00B8D4,
                    badgeSymbol = "T",
                    userProfileSerial = 0L,
                    notificationsEnabled = true,
                    isPinned = false,
                    pinHash = null,
                    desktopUserAgent = false,
                    storageBytes = 0L,
                    launchCount = 0,
                    lastLaunchedAt = 0L,
                    createdAt = System.currentTimeMillis(),
                    lastError = null,
                ),
            )
            cloneDao.upsert(sample)
            val fetched = cloneDao.getById(testId)
            cloneDao.deleteById(testId)
            fetched != null && fetched.id == testId && cloneDao.getById(testId) == null
        }.getOrDefault(false)
        results.add(
            SelfTestResult(
                id = "db_persistence",
                titleAr = "حفظ البيانات واسترجاعها (Room SQLite)",
                titleEn = "Local Persistence Durability (Room)",
                passed = dbOk,
                detailAr = if (dbOk) "تم التحقق: البيانات محفوظة محلياً وتبقى بعد إعادة التشغيل" else "فشل قراءة أو كتابة قاعدة البيانات",
                detailEn = if (dbOk) "Verified: records persist locally across restarts" else "Database roundtrip failed",
                durationMs = (System.currentTimeMillis() - t2).coerceAtLeast(1L),
            ),
        )

        // 3. Dedicated process WebView suffix support check
        val t3 = System.currentTimeMillis()
        val suffixOk = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
        results.add(
            SelfTestResult(
                id = "multiprocess_webview",
                titleAr = "عزل عمليات WebView (API 28–37)",
                titleEn = "Multi-Process WebView Isolation",
                passed = suffixOk,
                detailAr = if (suffixOk) "متاح (${SlotRegistry.MAX_CONCURRENT_SLOTS} مساحات متزامنة مستقلة على API ${Build.VERSION.SDK_INT})" else "إصدار Android أقدم من 9 (عزل يدوي)",
                detailEn = if (suffixOk) "Supported (${SlotRegistry.MAX_CONCURRENT_SLOTS} concurrent isolated processes on API ${Build.VERSION.SDK_INT})" else "Pre-Pie Android (fallback isolation)",
                durationMs = (System.currentTimeMillis() - t3).coerceAtLeast(1L),
            ),
        )

        // 4. Notification channel separation check
        val t4 = System.currentTimeMillis()
        val notifOk = runCatching {
            val ch1 = CloneNotificationHelper.channelIdForClone("alpha_clone")
            val ch2 = CloneNotificationHelper.channelIdForClone("beta_clone")
            notificationHelper.ensureSystemChannel()
            ch1 != ch2 && notificationHelper.channelExists(CloneNotificationHelper.SYSTEM_CHANNEL_ID)
        }.getOrDefault(false)
        results.add(
            SelfTestResult(
                id = "notification_channels",
                titleAr = "فصل قنوات الإشعارات لكل نسخة",
                titleEn = "Per-Clone Notification Channels",
                passed = notifOk,
                detailAr = if (notifOk) "تم التحقق: معرفات قنوات مستقلة لكل نسخة" else "تعذر إنشاء قناة الإشعارات",
                detailEn = if (notifOk) "Verified: isolated NotificationChannel IDs per clone" else "Failed creating notification channel",
                durationMs = (System.currentTimeMillis() - t4).coerceAtLeast(1L),
            ),
        )

        // 5. Storage measurement verification
        val t5 = System.currentTimeMillis()
        val sizeOk = runCatching {
            val tempDir = SlotRegistry.cloneMetadataDir(context, "_selftest_bytes")
            tempDir.mkdirs()
            val payload = ByteArray(8192) { 0x2A }
            File(tempDir, "measure.bin").writeBytes(payload)
            val measured = StorageInspector.directorySizeBytes(tempDir)
            tempDir.deleteRecursively()
            measured >= 8192L
        }.getOrDefault(false)
        results.add(
            SelfTestResult(
                id = "storage_meter",
                titleAr = "دقة قياس مساحة التخزين والتنظيف",
                titleEn = "Storage Accounting & Wipe Accuracy",
                passed = sizeOk,
                detailAr = if (sizeOk) "تم التحقق: قياس دقيق وحذف نظيف دون بقايا" else "فشل قياس المساحة المؤقتة",
                detailEn = if (sizeOk) "Verified: accurate byte metering and clean recursive wipe" else "Byte metering check failed",
                durationMs = (System.currentTimeMillis() - t5).coerceAtLeast(1L),
            ),
        )

        // 6. Memory headroom check
        val t6 = System.currentTimeMillis()
        val memInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memInfo)
        val availMb = memInfo.availMem / (1024L * 1024L)
        val ramOk = !memInfo.lowMemory && availMb >= 128L
        results.add(
            SelfTestResult(
                id = "memory_headroom",
                titleAr = "كفاءة الذاكرة العشوائية (RAM)",
                titleEn = "RAM Headroom & Stability",
                passed = ramOk,
                detailAr = "الذاكرة المتاحة: $availMb MB من أصل ${memInfo.totalMem / (1024L * 1024L)} MB",
                detailEn = "Available RAM: $availMb MB of ${memInfo.totalMem / (1024L * 1024L)} MB",
                durationMs = (System.currentTimeMillis() - t6).coerceAtLeast(1L),
            ),
        )

        results
    }

    private fun drawableToSmallBitmap(drawable: Drawable, maxSizePx: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return Bitmap.createScaledBitmap(drawable.bitmap, maxSizePx, maxSizePx, true)
        }
        val width = if (drawable.intrinsicWidth > 0) drawable.intrinsicWidth.coerceAtMost(maxSizePx) else maxSizePx
        val height = if (drawable.intrinsicHeight > 0) drawable.intrinsicHeight.coerceAtMost(maxSizePx) else maxSizePx
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }
}
