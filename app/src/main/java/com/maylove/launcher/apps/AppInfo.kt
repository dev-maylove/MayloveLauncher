package com.maylove.launcher.apps

data class AppInfo(
    val label: String,
    val packageName: String,
    val isSystemApp: Boolean,
    /** Activity launcher; dipakai untuk memuat ikon spesifik activity. */
    val activityName: String? = null
)
