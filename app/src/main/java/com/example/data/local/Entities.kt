package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.CloneInstance
import com.example.data.model.EngineType

@Entity(tableName = "clones")
data class CloneEntity(
    @PrimaryKey val id: String,
    val packageName: String,
    val sourceAppName: String,
    val displayName: String,
    val engineType: String,
    val slotNumber: Int,
    val targetUrl: String,
    val accentColorHex: Long,
    val badgeSymbol: String,
    val userProfileSerial: Long,
    val notificationsEnabled: Boolean,
    val isPinned: Boolean,
    val pinHash: String?,
    val desktopUserAgent: Boolean,
    val storageBytes: Long,
    val launchCount: Int,
    val lastLaunchedAt: Long,
    val createdAt: Long,
    val lastError: String?,
) {
    fun toDomain(): CloneInstance = CloneInstance(
        id = id,
        packageName = packageName,
        sourceAppName = sourceAppName,
        displayName = displayName,
        engineType = runCatching { EngineType.valueOf(engineType) }.getOrDefault(EngineType.WEB_SANDBOX),
        slotNumber = slotNumber,
        targetUrl = targetUrl,
        accentColorHex = accentColorHex,
        badgeSymbol = badgeSymbol,
        userProfileSerial = userProfileSerial,
        notificationsEnabled = notificationsEnabled,
        isPinned = isPinned,
        pinHash = pinHash,
        desktopUserAgent = desktopUserAgent,
        storageBytes = storageBytes,
        launchCount = launchCount,
        lastLaunchedAt = lastLaunchedAt,
        createdAt = createdAt,
        lastError = lastError,
    )

    companion object {
        fun fromDomain(instance: CloneInstance): CloneEntity = CloneEntity(
            id = instance.id,
            packageName = instance.packageName,
            sourceAppName = instance.sourceAppName,
            displayName = instance.displayName,
            engineType = instance.engineType.key,
            slotNumber = instance.slotNumber,
            targetUrl = instance.targetUrl,
            accentColorHex = instance.accentColorHex,
            badgeSymbol = instance.badgeSymbol,
            userProfileSerial = instance.userProfileSerial,
            notificationsEnabled = instance.notificationsEnabled,
            isPinned = instance.isPinned,
            pinHash = instance.pinHash,
            desktopUserAgent = instance.desktopUserAgent,
            storageBytes = instance.storageBytes,
            launchCount = instance.launchCount,
            lastLaunchedAt = instance.lastLaunchedAt,
            createdAt = instance.createdAt,
            lastError = instance.lastError,
        )
    }
}

@Entity(tableName = "clone_logs")
data class CloneLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val level: String, // INFO, WARN, ERROR
    val cloneId: String?,
    val message: String,
)
