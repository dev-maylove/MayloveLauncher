package com.maylove.launcher

import android.content.Intent

/**
 * PACKAGE_REMOVED juga dikirim saat aplikasi sedang diperbarui. Data launcher
 * baru boleh dibersihkan setelah uninstall sungguhan, bukan saat replacement.
 */
internal fun shouldPruneAfterPackageBroadcast(action: String?, replacing: Boolean): Boolean =
    when (action) {
        Intent.ACTION_PACKAGE_REMOVED -> !replacing
        Intent.ACTION_PACKAGE_ADDED,
        Intent.ACTION_PACKAGE_CHANGED,
        Intent.ACTION_PACKAGE_REPLACED -> true
        else -> false
    }
