package com.maylove.launcher.system

import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent

/** Receiver minimal agar launcher bisa mengunci layar (kebijakan force-lock saja). */
class LockAdminReceiver : DeviceAdminReceiver()

object QuickLock {
    private fun component(context: Context) = ComponentName(context, LockAdminReceiver::class.java)

    private fun manager(context: Context): DevicePolicyManager =
        context.getSystemService(DevicePolicyManager::class.java)
            ?: error("DevicePolicyManager unavailable")

    fun isAdminActive(context: Context): Boolean = manager(context).isAdminActive(component(context))

    /** Mengunci layar. Mengembalikan false jika izin admin belum diberikan. */
    fun lock(context: Context): Boolean {
        if (!isAdminActive(context)) return false
        return try {
            manager(context).lockNow()
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun requestAdminIntent(context: Context): Intent =
        Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
            .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, component(context))
            .putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                com.maylove.launcher.ui.localizedUiText("Diperlukan hanya untuk mengunci layar dengan ketuk dua kali di Home. Tidak ada data yang diakses.")
            )

    fun removeAdmin(context: Context) {
        try {
            manager(context).removeActiveAdmin(component(context))
        } catch (_: Exception) {
        }
    }
}
