package com.example.engine

import android.content.Context
import java.io.File
import java.util.Locale

object StorageInspector {

    fun directorySizeBytes(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        if (dir.isFile) return dir.length()
        return runCatching {
            dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        }.getOrDefault(0L)
    }

    fun cloneTotalBytes(context: Context, cloneId: String, slotNumber: Int): Long {
        val metaSize = directorySizeBytes(SlotRegistry.cloneMetadataDir(context, cloneId))
        val webSize = if (slotNumber > 0) {
            directorySizeBytes(SlotRegistry.webViewDataDir(context, slotNumber))
        } else {
            0L
        }
        return metaSize + webSize
    }

    fun wipeDirectory(dir: File?): Boolean {
        if (dir == null || !dir.exists()) return true
        return runCatching { dir.deleteRecursively() }.getOrDefault(false)
    }

    fun wipeCloneData(context: Context, cloneId: String, slotNumber: Int): Boolean {
        val metaOk = wipeDirectory(SlotRegistry.cloneMetadataDir(context, cloneId))
        val webOk = if (slotNumber > 0) {
            wipeDirectory(SlotRegistry.webViewDataDir(context, slotNumber))
        } else {
            true
        }
        return metaOk && webOk
    }

    fun wipeCloneCacheOnly(context: Context, slotNumber: Int): Long {
        if (slotNumber <= 0) return 0L
        val webDir = SlotRegistry.webViewDataDir(context, slotNumber)
        if (!webDir.exists()) return 0L
        var freed = 0L
        val cacheTargets = listOf(
            File(webDir, "Default/Cache"),
            File(webDir, "Default/Code Cache"),
            File(webDir, "Default/GPUCache"),
            File(webDir, "Cache"),
        )
        for (target in cacheTargets) {
            if (target.exists()) {
                freed += directorySizeBytes(target)
                wipeDirectory(target)
            }
        }
        return freed
    }

    fun formatBytes(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb)
        val gb = mb / 1024.0
        return String.format(Locale.US, "%.2f GB", gb)
    }
}
