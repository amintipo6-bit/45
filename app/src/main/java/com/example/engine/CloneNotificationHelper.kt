package com.example.engine

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.container.CloneContainerActivity
import com.example.data.model.CloneInstance
import com.example.data.model.EngineType

class CloneNotificationHelper(private val context: Context) {

    private val manager: NotificationManager
        get() = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    companion object {
        const val SYSTEM_CHANNEL_ID = "xclone_system_channel"
        fun channelIdForClone(cloneId: String): String = "xclone_inst_${cloneId.take(24)}"
    }

    fun ensureSystemChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                SYSTEM_CHANNEL_ID,
                context.getString(R.string.notif_channel_system),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.notif_channel_system_desc)
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun ensureCloneChannel(clone: CloneInstance) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val id = channelIdForClone(clone.id)
            val channelName = if (clone.slotNumber > 0) {
                "${clone.displayName} (#${clone.slotNumber})"
            } else {
                clone.displayName
            }
            val channel = NotificationChannel(
                id,
                channelName,
                if (clone.notificationsEnabled) NotificationManager.IMPORTANCE_HIGH else NotificationManager.IMPORTANCE_NONE,
            ).apply {
                description = "Isolated notifications for ${clone.displayName}"
                enableLights(true)
                lightColor = clone.accentColorHex.toInt()
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun deleteCloneChannel(cloneId: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { manager.deleteNotificationChannel(channelIdForClone(cloneId)) }
        }
    }

    fun canPostNotifications(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            manager.areNotificationsEnabled()
        }
    }

    fun sendCloneAlert(
        clone: CloneInstance,
        title: String,
        body: String,
        isArabic: Boolean,
    ): Boolean {
        if (!canPostNotifications()) return false
        ensureCloneChannel(clone)

        val channelId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            channelIdForClone(clone.id)
        } else {
            SYSTEM_CHANNEL_ID
        }

        val launchIntent = if (clone.engineType == EngineType.WEB_SANDBOX && clone.slotNumber > 0) {
            Intent(context, SlotRegistry.activityClassForSlot(clone.slotNumber)).apply {
                putExtra(CloneContainerActivity.EXTRA_CLONE_ID, clone.id)
                putExtra(CloneContainerActivity.EXTRA_DISPLAY_NAME, clone.displayName)
                putExtra(CloneContainerActivity.EXTRA_TARGET_URL, clone.targetUrl)
                putExtra(CloneContainerActivity.EXTRA_SLOT_NUMBER, clone.slotNumber)
                putExtra(CloneContainerActivity.EXTRA_ACCENT_COLOR, clone.accentColorHex)
                putExtra(CloneContainerActivity.EXTRA_BADGE_SYMBOL, clone.badgeSymbol)
                putExtra(CloneContainerActivity.EXTRA_PIN_HASH, clone.pinHash)
                putExtra(CloneContainerActivity.EXTRA_DESKTOP_UA, clone.desktopUserAgent)
                putExtra(CloneContainerActivity.EXTRA_IS_ARABIC, isArabic)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
        } else {
            context.packageManager.getLaunchIntentForPackage(context.packageName)
        }

        val pendingIntent = launchIntent?.let {
            PendingIntent.getActivity(
                context,
                clone.id.hashCode(),
                it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        val slotBadge = if (clone.slotNumber > 0) {
            if (isArabic) "مساحة معزولة #${clone.slotNumber}" else "Isolated Slot #${clone.slotNumber}"
        } else {
            if (isArabic) "ملف العمل" else "Managed Profile"
        }

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setSubText(slotBadge)
            .setColor(clone.accentColorHex.toInt())
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .apply { if (pendingIntent != null) setContentIntent(pendingIntent) }
            .build()

        return runCatching {
            manager.notify(clone.id.hashCode(), notification)
            true
        }.getOrDefault(false)
    }

    fun channelExists(channelId: String): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.getNotificationChannel(channelId) != null
        } else {
            true
        }
    }
}
