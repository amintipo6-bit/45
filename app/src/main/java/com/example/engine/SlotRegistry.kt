package com.example.engine

import android.app.Activity
import android.content.Context
import com.example.container.CloneSlot1Activity
import com.example.container.CloneSlot2Activity
import com.example.container.CloneSlot3Activity
import com.example.container.CloneSlot4Activity
import com.example.container.CloneSlot5Activity
import com.example.container.CloneSlot6Activity
import com.example.container.CloneSlot7Activity
import com.example.container.CloneSlot8Activity
import java.io.File

object SlotRegistry {
    const val MAX_CONCURRENT_SLOTS = 8

    fun activityClassForSlot(slot: Int): Class<out Activity> = when (slot) {
        1 -> CloneSlot1Activity::class.java
        2 -> CloneSlot2Activity::class.java
        3 -> CloneSlot3Activity::class.java
        4 -> CloneSlot4Activity::class.java
        5 -> CloneSlot5Activity::class.java
        6 -> CloneSlot6Activity::class.java
        7 -> CloneSlot7Activity::class.java
        8 -> CloneSlot8Activity::class.java
        else -> CloneSlot1Activity::class.java
    }

    fun suffixForSlot(slot: Int): String = "xclone_slot_${slot.coerceIn(1, MAX_CONCURRENT_SLOTS)}"

    fun processSuffixForSlot(slot: Int): String = ":clone_slot_${slot.coerceIn(1, MAX_CONCURRENT_SLOTS)}"

    fun slotNumberFromProcessName(processName: String?): Int? {
        if (processName.isNullOrBlank()) return null
        val marker = ":clone_slot_"
        val idx = processName.indexOf(marker)
        if (idx < 0) return null
        return processName.substring(idx + marker.length).toIntOrNull()?.takeIf { it in 1..MAX_CONCURRENT_SLOTS }
    }

    fun cloneMetadataDir(context: Context, cloneId: String): File {
        return File(File(context.filesDir, "clones"), cloneId)
    }

    fun webViewDataDir(context: Context, slot: Int): File {
        val dataDir = context.applicationInfo.dataDir
        return File(dataDir, "app_webview_${suffixForSlot(slot)}")
    }
}
