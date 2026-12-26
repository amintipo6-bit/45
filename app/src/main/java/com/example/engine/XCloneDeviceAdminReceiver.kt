package com.example.engine

import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.example.MainActivity

/**
 * Enables optional root-free Android Managed Profile (Work Profile) creation via
 * DevicePolicyManager.ACTION_PROVISION_MANAGED_PROFILE on Android 12–15 and Infinix XOS.
 */
class XCloneDeviceAdminReceiver : DeviceAdminReceiver() {

    override fun onProfileProvisioningComplete(context: Context, intent: Intent) {
        super.onProfileProvisioningComplete(context, intent)
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager ?: return
        val admin = componentName(context)
        runCatching {
            dpm.setProfileName(admin, "X Clone Space")
            dpm.setProfileEnabled(admin)
        }
        val launch = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        runCatching { context.startActivity(launch) }
    }

    companion object {
        fun componentName(context: Context): ComponentName =
            ComponentName(context.applicationContext, XCloneDeviceAdminReceiver::class.java)
    }
}
