package com.maylove.launcher.usage

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import android.os.Process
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
    fun weekly(): Map<String, Long> = aggregate(System.currentTimeMillis() - 7L * DAY_MS)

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
        } catch (_: SecurityException) {
            emptyList()
        }
    }

    /** Total waktu layar-aplikasi hari ini (ms), tanpa launcher ini sendiri. */
    fun todayTotalMs(): Long {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        return aggregate(cal.timeInMillis).values.sum()
    }

    private fun aggregate(from: Long): Map<String, Long> {
        if (!hasAccess()) return emptyMap()
        val manager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return emptyMap()
        return try {
            manager.queryAndAggregateUsageStats(from, System.currentTimeMillis())
                .filterKeys { it != context.packageName }
                .mapValues { it.value.totalTimeInForeground }
                .filterValues { it > 0L }
        } catch (_: SecurityException) {
            emptyMap()
        }
    }

    private companion object {
        const val DAY_MS = 24L * 60L * 60L * 1000L
    }
}
