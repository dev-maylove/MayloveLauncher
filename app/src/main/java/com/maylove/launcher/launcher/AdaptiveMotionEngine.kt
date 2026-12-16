package com.maylove.launcher.launcher

import android.app.ActivityManager
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay

/** Motion budget selected from live Android device conditions. */
data class AdaptiveMotionProfile(
    val tier: String,
    val durationScale: Float,
    val springStiffness: Float,
    val enableParallax: Boolean,
    val enable3d: Boolean,
    val maxTiltDegrees: Float,
    val iconScale: Float
)

val LocalAdaptiveMotion = compositionLocalOf {
    AdaptiveMotionProfile("balanced", 1f, 520f, true, true, 4f, 1f)
}

@Composable
fun ProvideAdaptiveMotion(content: @Composable () -> Unit) {
    val context = LocalContext.current.applicationContext
    var profile by remember { mutableStateOf(readMotionProfile(context)) }
    LaunchedEffect(context) {
        while (true) {
            val next = readMotionProfile(context)
            if (next != profile) profile = next
            delay(12_000L)
        }
    }
    CompositionLocalProvider(LocalAdaptiveMotion provides profile, content = content)
}

private fun readMotionProfile(context: Context): AdaptiveMotionProfile {
    val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    val memory = ActivityManager.MemoryInfo().also(activityManager::getMemoryInfo)
    val cores = Runtime.getRuntime().availableProcessors()
    val memoryClassMb = activityManager.memoryClass
    val lowRam = activityManager.isLowRamDevice || memoryClassMb <= 192 || memory.availMem < 450L * 1024L * 1024L
    val saver = powerManager.isPowerSaveMode
    val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val batteryLevel = batteryIntent?.let {
        val level = it.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = it.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        if (level >= 0 && scale > 0) (level * 100) / scale else 100
    } ?: 100
    val lowBattery = batteryLevel <= 15
    val thermal = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        powerManager.currentThermalStatus
    } else PowerManager.THERMAL_STATUS_NONE

    return when {
        saver || lowBattery || thermal >= PowerManager.THERMAL_STATUS_SEVERE || lowRam || cores <= 4 ->
            AdaptiveMotionProfile("efficient", 0.68f, 760f, false, false, 0f, 0.35f)
        thermal >= PowerManager.THERMAL_STATUS_MODERATE || memoryClassMb <= 256 || cores <= 6 ->
            AdaptiveMotionProfile("balanced", 0.82f, 640f, false, false, 0f, 0.60f)
        else -> AdaptiveMotionProfile("performance", 1f, 480f, true, true, 4f, 1f)
    }
}
