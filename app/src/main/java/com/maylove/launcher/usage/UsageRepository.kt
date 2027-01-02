package com.maylove.launcher.usage

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import android.os.Process
import android.os.SystemClock
import java.util.Calendar

/** Statistik pemakaian aplikasi (butuh akses "Usage access" dari pengguna). Data tidak disimpan. */
class UsageRepository(private val context: Context) {

    fun hasAccess(): Boolean {
        val ops = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        } else {
            @Suppress("DEPRECATION")
            ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    /** Total waktu di latar depan (ms) per paket selama 7 hari terakhir. */
    fun weekly(): Map<String, Long> {
        val cached = weeklyCache
        val now = SystemClock.elapsedRealtime()
        if (cached != null && now - weeklyCacheAt < CACHE_TTL_MS) return cached
        val result = aggregate(System.currentTimeMillis() - 7L * DAY_MS)
        // Jangan cache map kosong: pengguna bisa memberi izin Usage Access dan kembali < TTL.
        if (result.isNotEmpty()) {
            weeklyCache = result
            weeklyCacheAt = now
        }
        return result
    }

    /** Paket aplikasi yang terakhir digunakan, paling baru lebih dahulu. */
    fun recentlyUsed(limit: Int = 12): List<String> {
        if (!hasAccess()) return emptyList()
        val manager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return emptyList()
        return try {
            manager.queryAndAggregateUsageStats(
                System.currentTimeMillis() - 30L * DAY_MS,
                System.currentTimeMillis()
            ).asSequence()
                .filter { (packageName, stats) -> packageName != context.packageName && stats.lastTimeUsed > 0L }
                .sortedByDescending { it.value.lastTimeUsed }
                .take(limit.coerceAtLeast(0))
                .map { it.key }
                .toList()
        } catch (_: RuntimeException) {
            emptyList()
        }
    }

    /** Total waktu layar-aplikasi hari ini (ms), tanpa launcher ini sendiri. */
    fun todayTotalMs(): Long {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val dayStart = cal.timeInMillis
        val now = SystemClock.elapsedRealtime()
        if (todayCacheDayStart == dayStart && now - todayCacheAt < CACHE_TTL_MS) {
            return todayCacheValue
        }
        val total = aggregate(dayStart).values.sum()
        // Jangan cache nol: izin Usage bisa saja baru diberikan sesaat kemudian.
        if (total > 0L) {
            todayCacheDayStart = dayStart
            todayCacheAt = now
            todayCacheValue = total
        }
        return total
    }

    private fun aggregate(from: Long): Map<String, Long> {
        if (!hasAccess()) return emptyMap()
        val manager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return emptyMap()
        return try {
            manager.queryAndAggregateUsageStats(from, System.currentTimeMillis())
                .filterKeys { it != context.packageName }
                .mapValues { it.value.totalTimeInForeground }
                .filterValues { it > 0L }
        } catch (_: RuntimeException) {
            emptyMap()
        }
    }

    private companion object {
        const val DAY_MS = 24L * 60L * 60L * 1000L
        /** Selaras dengan USAGE_TTL_MS di LauncherHome; hindari query binder berulang antar layar. */
        const val CACHE_TTL_MS = 30_000L

        @Volatile private var weeklyCache: Map<String, Long>? = null
        @Volatile private var weeklyCacheAt: Long = 0L
        @Volatile private var todayCacheDayStart: Long = -1L
        @Volatile private var todayCacheAt: Long = 0L
        @Volatile private var todayCacheValue: Long = 0L
    }
}
