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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.maylove.launcher.settings.LauncherSettings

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

/** True only while the launcher Activity is started; long-running UI animations pause in background. */
val LocalLauncherStarted = compositionLocalOf { true }

@Composable
fun ProvideAdaptiveMotion(
    settings: LauncherSettings,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current.applicationContext
    // Start conservatively; the first system profile is loaded off the main thread below.
    var profile by remember { mutableStateOf(AdaptiveMotionProfile("efficient", 0.68f, 760f, false, false, 0f, 0.35f)) }
    val lifecycleOwner = LocalLifecycleOwner.current
    var launcherStarted by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }
    val scope = rememberCoroutineScope()

    // User preference changes must take effect immediately, not after the 30-second
    // device-condition polling interval.
    LaunchedEffect(settings.reduceMotion) {
        profile = withContext(Dispatchers.Default) {
            readMotionProfile(context, settings.reduceMotion)
        }
    }
    DisposableEffect(context, lifecycleOwner, scope) {
        var refreshJob: Job? = null
        fun startMonitoring() {
            if (refreshJob?.isActive == true) return
            refreshJob = scope.launch {
                while (isActive) {
                    val next = withContext(Dispatchers.Default) { readMotionProfile(context, settings.reduceMotion) }
                    if (next != profile) profile = next
                    // Tidak perlu polling agresif: perubahan mode hemat daya/thermal
                    // tetap terdeteksi, tetapi pekerjaan berhenti saat Activity tidak terlihat.
                    delay(30_000L)
                }
            }
        }
        fun stopMonitoring() {
            refreshJob?.cancel()
            refreshJob = null
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    launcherStarted = true
                    startMonitoring()
                }
                Lifecycle.Event.ON_STOP -> {
                    launcherStarted = false
                    stopMonitoring()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) startMonitoring()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            stopMonitoring()
        }
    }
    CompositionLocalProvider(
        LocalAdaptiveMotion provides profile,
        LocalLauncherStarted provides launcherStarted,
        content = content
    )
}

private fun readMotionProfile(context: Context, reduceMotion: Boolean): AdaptiveMotionProfile {
    if (reduceMotion) {
        return AdaptiveMotionProfile("reduced", 0.55f, 900f, false, false, 0f, 0.30f)
    }
    val activityManager = context.getSystemService(ActivityManager::class.java)
        ?: return AdaptiveMotionProfile("efficient", 0.68f, 760f, false, false, 0f, 0.35f)
    val powerManager = context.getSystemService(PowerManager::class.java)
        ?: return AdaptiveMotionProfile("efficient", 0.68f, 760f, false, false, 0f, 0.35f)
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

    return resolveAdaptiveMotionProfile(
        reduceMotion = reduceMotion,
        lowRamDevice = lowRam,
        memoryClassMb = memoryClassMb,
        availableMemoryBytes = memory.availMem,
        availableProcessors = cores,
        powerSaveMode = saver,
        lowBattery = lowBattery,
        severeThermal = thermal >= PowerManager.THERMAL_STATUS_SEVERE,
        moderateThermal = thermal >= PowerManager.THERMAL_STATUS_MODERATE
    )
}

/** Pure policy function so low-memory / power tiers can be verified with local unit tests. */
internal fun resolveAdaptiveMotionProfile(
    reduceMotion: Boolean,
    lowRamDevice: Boolean,
    memoryClassMb: Int,
    availableMemoryBytes: Long,
    availableProcessors: Int,
    powerSaveMode: Boolean,
    lowBattery: Boolean,
    severeThermal: Boolean,
    moderateThermal: Boolean
): AdaptiveMotionProfile = when {
    reduceMotion -> AdaptiveMotionProfile("reduced", 0.55f, 900f, false, false, 0f, 0.30f)
    powerSaveMode || lowBattery || severeThermal || lowRamDevice ||
        memoryClassMb <= 192 || availableMemoryBytes < 450L * 1024L * 1024L || availableProcessors <= 4 ->
        AdaptiveMotionProfile("efficient", 0.68f, 760f, false, false, 0f, 0.35f)
    moderateThermal || memoryClassMb <= 256 || availableProcessors <= 6 ->
        AdaptiveMotionProfile("balanced", 0.82f, 640f, false, false, 0f, 0.60f)
    else -> AdaptiveMotionProfile("performance", 1f, 480f, true, true, 4f, 1f)
}
