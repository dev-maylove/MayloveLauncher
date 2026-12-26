package com.maylove.launcher

import android.content.Intent

/**
 * Hanya uninstall sungguhan yang boleh membersihkan favorit, aplikasi tersembunyi,
 * dan urutan drawer. ADD/CHANGED/REPLACED hanya memerlukan refresh daftar aplikasi:
 * hasil query PackageManager saat perubahan paket tidak boleh menghapus data pengguna.
 */
internal fun shouldPruneAfterPackageBroadcast(action: String?, replacing: Boolean): Boolean =
    action == Intent.ACTION_PACKAGE_REMOVED && !replacing
