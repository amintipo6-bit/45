package com.example.data.repository

import android.content.Context
import android.content.Intent
import com.example.container.CloneContainerActivity
import com.example.data.local.CloneDao
import com.example.data.local.CloneEntity
import com.example.data.local.CloneLogDao
import com.example.data.local.CloneLogEntity
import com.example.data.model.CloneInstance
import com.example.data.model.DiagnosticReport
import com.example.data.model.DiscoveredApp
import com.example.data.model.EngineType
import com.example.data.model.SelfTestResult
import com.example.engine.CloneNotificationHelper
import com.example.engine.PinSecurity
import com.example.engine.ProfileManager
import com.example.engine.SlotRegistry
import com.example.engine.StorageInspector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class CloneRepository(
    private val context: Context,
    private val cloneDao: CloneDao,
    private val logDao: CloneLogDao,
    private val profileManager: ProfileManager,
    private val notificationHelper: CloneNotificationHelper,
) {
    val clonesFlow: Flow<List<CloneInstance>> =
        cloneDao.observeAll().map { list -> list.map { it.toDomain() } }

    val logsFlow: Flow<List<CloneLogEntity>> = logDao.observeRecent()

    suspend fun allocateFreeSlot(): Int? = withContext(Dispatchers.IO) {
        val used = cloneDao.getUsedSlots().toSet()
        (1..SlotRegistry.MAX_CONCURRENT_SLOTS).firstOrNull { it !in used }
    }

    suspend fun createClone(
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
        userProfileSerial: Long = 0L,
    ): Result<CloneInstance> = withContext(Dispatchers.IO) {
        runCatching {
            val slotNumber = if (engineType == EngineType.WEB_SANDBOX) {
                allocateFreeSlot() ?: error("ALL_SLOTS_FULL")
            } else {
                0
            }

            val id = UUID.randomUUID().toString()
            val sanitizedUrl = if (engineType == EngineType.WEB_SANDBOX) {
                normalizeHttpsUrl(targetUrl)
            } else {
                ""
            }

            val dir = SlotRegistry.cloneMetadataDir(context, id)
            dir.mkdirs()
            File(dir, "manifest.cfg").writeText(
                "id=$id\npackage=$packageName\nengine=${engineType.key}\nslot=$slotNumber\ncreated=${System.currentTimeMillis()}\n",
            )

            val instance = CloneInstance(
                id = id,
                packageName = packageName,
                sourceAppName = sourceAppName,
                displayName = displayName.trim().ifBlank { "$sourceAppName Clone" },
                engineType = engineType,
                slotNumber = slotNumber,
                targetUrl = sanitizedUrl,
                accentColorHex = accentColorHex,
                badgeSymbol = badgeSymbol.trim().ifBlank { sourceAppName.take(1).uppercase() },
                userProfileSerial = if (engineType == EngineType.MANAGED_PROFILE) {
                    userProfileSerial.takeIf { it > 0L } ?: (profileManager.getPrimarySecondaryProfileSerial() ?: 0L)
                } else {
                    0L
                },
                notificationsEnabled = notificationsEnabled,
                isPinned = false,
                pinHash = plainPin?.takeIf { it.length == 4 }?.let { PinSecurity.hashPin(it) },
                desktopUserAgent = desktopUserAgent,
                storageBytes = StorageInspector.cloneTotalBytes(context, id, slotNumber),
                launchCount = 0,
                lastLaunchedAt = 0L,
                createdAt = System.currentTimeMillis(),
                lastError = null,
            )

            cloneDao.upsert(CloneEntity.fromDomain(instance))
            notificationHelper.ensureCloneChannel(instance)
            log("INFO", id, "Created clone '${instance.displayName}' (${engineType.key}, slot #$slotNumber)")
            instance
        }
    }

    suspend fun launchClone(clone: CloneInstance, isArabic: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        val result = when (clone.engineType) {
            EngineType.WEB_SANDBOX -> runCatching {
                val slot = clone.slotNumber.coerceIn(1, SlotRegistry.MAX_CONCURRENT_SLOTS)
                val intent = Intent(context, SlotRegistry.activityClassForSlot(slot)).apply {
                    putExtra(CloneContainerActivity.EXTRA_CLONE_ID, clone.id)
                    putExtra(CloneContainerActivity.EXTRA_DISPLAY_NAME, clone.displayName)
                    putExtra(CloneContainerActivity.EXTRA_TARGET_URL, clone.targetUrl)
                    putExtra(CloneContainerActivity.EXTRA_SLOT_NUMBER, slot)
                    putExtra(CloneContainerActivity.EXTRA_ACCENT_COLOR, clone.accentColorHex)
                    putExtra(CloneContainerActivity.EXTRA_BADGE_SYMBOL, clone.badgeSymbol)
                    putExtra(CloneContainerActivity.EXTRA_PIN_HASH, clone.pinHash)
                    putExtra(CloneContainerActivity.EXTRA_DESKTOP_UA, clone.desktopUserAgent)
                    putExtra(CloneContainerActivity.EXTRA_IS_ARABIC, isArabic)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
            EngineType.MANAGED_PROFILE -> profileManager.launchInManagedProfile(clone.packageName, clone.userProfileSerial)
        }

        if (result.isSuccess) {
            cloneDao.markLaunched(clone.id, System.currentTimeMillis())
            log("INFO", clone.id, "Launched '${clone.displayName}' (${clone.engineType.key})")
        } else {
            val msg = result.exceptionOrNull()?.message ?: "Launch error"
            cloneDao.setError(clone.id, msg)
            log("ERROR", clone.id, "Launch failed for '${clone.displayName}': $msg")
        }
        result
    }

    suspend fun updateClone(clone: CloneInstance) = withContext(Dispatchers.IO) {
        cloneDao.upsert(CloneEntity.fromDomain(clone))
        notificationHelper.ensureCloneChannel(clone)
        log("INFO", clone.id, "Updated clone '${clone.displayName}'")
    }

    suspend fun setClonePin(clone: CloneInstance, plainPin: String?) = withContext(Dispatchers.IO) {
        val hash = plainPin?.takeIf { it.length == 4 }?.let { PinSecurity.hashPin(it) }
        cloneDao.upsert(CloneEntity.fromDomain(clone.copy(pinHash = hash)))
        log("INFO", clone.id, if (hash != null) "Enabled PIN lock on '${clone.displayName}'" else "Removed PIN lock on '${clone.displayName}'")
    }

    suspend fun deleteClone(clone: CloneInstance) = withContext(Dispatchers.IO) {
        StorageInspector.wipeCloneData(context, clone.id, clone.slotNumber)
        notificationHelper.deleteCloneChannel(clone.id)
        cloneDao.deleteById(clone.id)
        log("INFO", clone.id, "Deleted clone '${clone.displayName}' and wiped slot #${clone.slotNumber}")
    }

    suspend fun clearCloneCache(clone: CloneInstance): Long = withContext(Dispatchers.IO) {
        val freed = StorageInspector.wipeCloneCacheOnly(context, clone.slotNumber)
        val remaining = StorageInspector.cloneTotalBytes(context, clone.id, clone.slotNumber)
        cloneDao.updateStorage(clone.id, remaining)
        log("INFO", clone.id, "Cleared ${StorageInspector.formatBytes(freed)} cache for '${clone.displayName}'")
        freed
    }

    suspend fun clearAllCaches(): Long = withContext(Dispatchers.IO) {
        val all = cloneDao.getAllOnce()
        var totalFreed = 0L
        for (entity in all) {
            totalFreed += StorageInspector.wipeCloneCacheOnly(context, entity.slotNumber)
            val remaining = StorageInspector.cloneTotalBytes(context, entity.id, entity.slotNumber)
            cloneDao.updateStorage(entity.id, remaining)
        }
        log("INFO", null, "Cleared ${StorageInspector.formatBytes(totalFreed)} cache across ${all.size} clones")
        totalFreed
    }

    suspend fun wipeAllClones() = withContext(Dispatchers.IO) {
        val all = cloneDao.getAllOnce()
        for (entity in all) {
            StorageInspector.wipeCloneData(context, entity.id, entity.slotNumber)
            notificationHelper.deleteCloneChannel(entity.id)
        }
        cloneDao.deleteAll()
        log("WARN", null, "Wiped all clones and isolated directories")
    }

    suspend fun refreshStorageMetrics(): Long = withContext(Dispatchers.IO) {
        val all = cloneDao.getAllOnce()
        var total = 0L
        for (entity in all) {
            val bytes = StorageInspector.cloneTotalBytes(context, entity.id, entity.slotNumber)
            total += bytes
            if (bytes != entity.storageBytes) {
                cloneDao.updateStorage(entity.id, bytes)
            }
        }
        total
    }

    suspend fun discoverApps(): List<DiscoveredApp> = profileManager.discoverLaunchableApps()

    suspend fun buildDiagnostics(): DiagnosticReport = withContext(Dispatchers.IO) {
        val usedSlots = cloneDao.getUsedSlots().distinct().size
        val storage = refreshStorageMetrics()
        profileManager.buildDiagnosticReport(usedSlots, storage)
    }

    suspend fun runSelfTests(): List<SelfTestResult> {
        val results = profileManager.runSelfTests(cloneDao)
        val passCount = results.count { it.passed }
        log("INFO", null, "Self-test completed: $passCount/${results.size} passed")
        return results
    }

    suspend fun clearLogs() = withContext(Dispatchers.IO) {
        logDao.clear()
    }

    suspend fun log(level: String, cloneId: String?, message: String) {
        runCatching {
            logDao.insert(CloneLogEntity(level = level, cloneId = cloneId, message = message))
        }
    }

    private fun normalizeHttpsUrl(raw: String): String {
        val trimmed = raw.trim()
        require(trimmed.isNotBlank()) { "URL cannot be empty" }
        val normalized = when {
            trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            trimmed.startsWith("http://", ignoreCase = true) -> "https://" + trimmed.removePrefix("http://").removePrefix("HTTP://")
            else -> "https://$trimmed"
        }
        return normalized
    }
}
