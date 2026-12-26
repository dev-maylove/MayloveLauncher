package com.maylove.launcher.diagnostics

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.Debug
import android.os.Process
import android.os.SystemClock
import com.maylove.launcher.BuildConfig
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Diagnostik crash lokal. Tidak ada data yang dikirim ke mana pun; isinya hanya ikut ke email
 * "Report a bug" bila pengguna sendiri yang menekannya.
 *
 *  - Exception tak tertangani: stack trace + kondisi memori + lama proses hidup disimpan ke berkas
 *    (crash setelah pemakaian lama hampir selalu terlihat dari uptime dan heap di sini).
 *  - Proses yang dimatikan sistem (kehabisan memori, ANR, native crash) tidak menghasilkan stack
 *    trace; alasannya dibaca dari ApplicationExitInfo (Android 11+).
 */
object CrashDiagnostics {
    private const val DIR = "diagnostics"
    private const val LAST_CRASH = "last-crash.txt"
    private const val MAX_CHARS = 6_000

    /** Pasang handler. Dipanggil dari Application.onCreate; handler lama tetap dipanggil. */
    fun install(context: Context) {
        val app = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                writeCrash(app, thread, error)
            } catch (_: Throwable) {
                // Menulis laporan tidak boleh menutupi crash aslinya.
            }
            previous?.uncaughtException(thread, error)
        }
    }

    /** Teks diagnostik untuk dilampirkan ke laporan bug; kosong bila tidak ada yang layak dilaporkan. */
    fun report(context: Context): String {
        val parts = mutableListOf<String>()
        try {
            val file = File(File(context.filesDir, DIR), LAST_CRASH)
            if (file.isFile) parts += "Last crash:\n" + file.readText().take(MAX_CHARS)
        } catch (_: Exception) { }
        val exits = recentExits(context)
        if (exits.isNotEmpty()) parts += "Recent process exits:\n" + exits.joinToString("\n")
        return parts.joinToString("\n\n").take(MAX_CHARS * 2)
    }

    private fun recentExits(context: Context): List<String> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return emptyList()
        return try {
            val manager = context.getSystemService(ActivityManager::class.java) ?: return emptyList()
            manager.getHistoricalProcessExitReasons(context.packageName, 0, 6)
                // Keluar normal (diri sendiri / diminta pengguna) tidak berguna untuk diagnosis.
                .filter { it.reason != 1 && it.reason != 10 && it.reason != 11 && it.reason != 15 && it.reason != 16 }
                .map {
                    "${formatTime(it.timestamp)} | ${exitReasonName(it.reason)} | " +
                        "pss=${it.pss / 1024}MB rss=${it.rss / 1024}MB | ${it.description.orEmpty()}"
                }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writeCrash(context: Context, thread: Thread, error: Throwable) {
        val runtime = Runtime.getRuntime()
        val mb = 1024L * 1024L
        val report = formatCrashReport(
            time = formatTime(System.currentTimeMillis()),
            thread = thread.name,
            version = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
            device = "${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            uptimeMinutes = (SystemClock.elapsedRealtime() - Process.getStartElapsedRealtime()) / 60_000L,
            heapUsedMb = (runtime.totalMemory() - runtime.freeMemory()) / mb,
            heapMaxMb = runtime.maxMemory() / mb,
            nativeHeapMb = Debug.getNativeHeapAllocatedSize() / mb,
            stackTrace = stackTraceOf(error),
            maxChars = MAX_CHARS
        )
        val dir = File(context.filesDir, DIR).apply { mkdirs() }
        File(dir, LAST_CRASH).writeText(report)
    }

    private fun stackTraceOf(error: Throwable): String {
        val writer = StringWriter()
        PrintWriter(writer).use { error.printStackTrace(it) }
        return writer.toString()
    }

    private fun formatTime(millis: Long): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(millis))
}

/** Nama alasan ApplicationExitInfo.REASON_* (angka dipakai langsung agar bisa diuji di JVM). */
internal fun exitReasonName(reason: Int): String = when (reason) {
    0 -> "UNKNOWN"
    1 -> "EXIT_SELF"
    2 -> "SIGNALED"
    3 -> "LOW_MEMORY"
    4 -> "CRASH"
    5 -> "CRASH_NATIVE"
    6 -> "ANR"
    7 -> "INITIALIZATION_FAILURE"
    8 -> "PERMISSION_CHANGE"
    9 -> "EXCESSIVE_RESOURCE_USAGE"
    10 -> "USER_REQUESTED"
    11 -> "USER_STOPPED"
    12 -> "DEPENDENCY_DIED"
    13 -> "OTHER"
    14 -> "FREEZER"
    15 -> "PACKAGE_STATE_CHANGE"
    16 -> "PACKAGE_UPDATED"
    else -> "REASON_$reason"
}

/** Format laporan crash; dipisah dari I/O agar bisa diuji. Stack trace dipotong, header selalu utuh. */
internal fun formatCrashReport(
    time: String,
    thread: String,
    version: String,
    device: String,
    uptimeMinutes: Long,
    heapUsedMb: Long,
    heapMaxMb: Long,
    nativeHeapMb: Long,
    stackTrace: String,
    maxChars: Int
): String {
    val header = buildString {
        appendLine("Time: $time")
        appendLine("App: $version")
        appendLine("Device: $device")
        appendLine("Thread: $thread")
        appendLine("Process uptime: ${uptimeMinutes} min")
        appendLine("Java heap: ${heapUsedMb} / ${heapMaxMb} MB, native heap: ${nativeHeapMb} MB")
        appendLine()
    }
    val room = (maxChars - header.length).coerceAtLeast(0)
    return header + stackTrace.take(room)
}
