package com.maylove.launcher.launcher

import androidx.compose.runtime.key
import com.maylove.launcher.ui.translateUiText
import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.provider.CalendarContract
import android.text.format.DateFormat
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import com.maylove.launcher.ui.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.maylove.launcher.apps.AppInfo
import com.maylove.launcher.apps.RecentAppsStore
import com.maylove.launcher.media.NowPlaying
import com.maylove.launcher.notifications.HomeNotification
import com.maylove.launcher.settings.LauncherSettings
import com.maylove.launcher.usage.UsageRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Date

internal data class AgendaEvent(val title: String, val begin: Long, val allDay: Boolean)

/** Acara kalender berikutnya dalam 24 jam. Butuh izin READ_CALENDAR; tanpa izin mengembalikan null. */
internal fun loadNextEvent(context: Context, now: Long): AgendaEvent? {
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED) {
        return null
    }
    return try {
        val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(builder, now)
        ContentUris.appendId(builder, now + 24L * 60L * 60L * 1000L)
        val projection = arrayOf(
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.ALL_DAY
        )
        context.contentResolver.query(
            builder.build(), projection, null, null, "${CalendarContract.Instances.BEGIN} ASC"
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                AgendaEvent(
                    title = cursor.getString(0)?.takeIf { it.isNotBlank() }
                        ?: com.maylove.launcher.ui.localizedUiText("(Tanpa judul)"),
                    begin = cursor.getLong(1),
                    allDay = cursor.getInt(2) == 1
                )
            } else null
        }
    } catch (_: SecurityException) {
        null
    } catch (_: Exception) {
        null
    }
}

/** Persentase baterai saat ini, atau null jika dimatikan/tidak tersedia. [tick] memicu pembacaan ulang. */
@Composable
internal fun rememberBatteryPercent(enabled: Boolean, tick: Long): Int? {
    val context = LocalContext.current
    return remember(enabled, tick) {
        if (!enabled) null
        else {
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            if (level >= 0 && scale > 0) level * 100 / scale else null
        }
    }
}

/** Aplikasi musik yang terpasang (kategori APP_MUSIC), maksimal [limit]. */
@Suppress("DEPRECATION")
private fun musicApps(context: Context, apps: List<AppInfo>, limit: Int): List<AppInfo> {
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MUSIC)
    val packages = try {
        context.packageManager.queryIntentActivities(intent, 0).map { it.activityInfo.packageName }.toSet()
    } catch (_: Exception) {
        emptySet()
    }
    return apps.filter { it.packageName in packages }.take(limit.coerceAtLeast(0))
}

/** PackageManager dijalankan di dispatcher I/O, bukan saat komposisi UI di main thread. */
@Composable
private fun rememberMusicApps(apps: List<AppInfo>, limit: Int): List<AppInfo> {
    val context = LocalContext.current.applicationContext
    val music by produceState(initialValue = emptyList<AppInfo>(), apps, limit, context) {
        value = withContext(Dispatchers.IO) { musicApps(context, apps, limit) }
    }
    return music
}

private fun formatDuration(ms: Long): String {
    val minutes = ms / 60_000L
    val h = minutes / 60
    val m = minutes % 60
    return if (h > 0) "${h}j ${m}m" else "${m}m"
}

/**
 * Blok informasi opsional di bawah jam. Setiap bagian hanya tampil jika pengaturannya aktif
 * (dan izin/akses yang dibutuhkan sudah diberikan pengguna).
 */
@Composable
internal fun HomeExtras(
    settings: LauncherSettings,
    apps: List<AppInfo>,
    favoritePackages: Set<String>,
    counts: Map<String, Int>,
    notifications: List<HomeNotification>,
    onOpenNotification: (String) -> Unit,
    onDismissNotification: (String) -> Unit,
    usage: Map<String, Long>,
    now: Long,
    onLaunch: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val accent = Color(settings.themeAccent)
    val end = settings.alignEnd
    val textAlign = if (end) TextAlign.End else TextAlign.Start
    val rowArrangement = if (end) Arrangement.End else Arrangement.Start

    Column(
        modifier
            .fillMaxWidth()
            .animateContentSize(),
        horizontalAlignment = if (end) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // --- Kalender ---
        if (settings.calendarPreview) {
            // Dibaca ulang tiap menit bersama jam; query ringan, dijalankan di IO.
            var event by remember { mutableStateOf<AgendaEvent?>(null) }
            LaunchedEffect(now / 60_000L) {
                event = withContext(Dispatchers.IO) { loadNextEvent(context, now) }
            }
            event?.let { e ->
                val timeText = if (e.allDay) "Seharian" else DateFormat.getTimeFormat(context).format(Date(e.begin))
                Text(
                    text = translateUiText(timeText, settings.appLanguage) + "  \u00B7  " +
                        if (e.title == "(Tanpa judul)") translateUiText(e.title, settings.appLanguage) else e.title,
                    translate = false,
                    color = Color(0xDDFFFFFF),
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = textAlign,
                    modifier = Modifier
                        .entrance(true, 0)
                        .fillMaxWidth()
                        .clickable {
                            try {
                                context.startActivity(
                                    Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            } catch (_: Exception) {
                            }
                        }
                )
            }
        }

        // --- Media player ---
        val playing by NowPlaying.info.collectAsState()
        if (settings.mediaPlayer) {
            playing?.let { info ->
                Row(
                    Modifier
                        .entrance(true, 0)
                        .fillMaxWidth()
                        .glass(RoundedCornerShape(20.dp))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Batang bergerak hanya saat diputar; saat jeda tidak ada animasi yang berjalan.
                    if (info.playing) EqualizerBars(accent, Modifier.padding(end = 12.dp))
                    Column(
                        Modifier
                            .weight(1f)
                            .clickable { onLaunch(info.packageName) }
                    ) {
                        Text(translate = false, text = info.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (info.artist.isNotBlank()) {
                            Text(translate = false, text = info.artist, color = Color(0xAAFFFFFF), fontSize = 12.sp,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    MediaButton("\u23EE") { NowPlaying.previous() }
                    MediaButton(if (info.playing) "\u23F8" else "\u25B6", accent) { NowPlaying.togglePlay() }
                    MediaButton("\u23ED") { NowPlaying.next() }
                }
            }
        }

        // --- Cuaca (privacy-first: tidak meminta izin lokasi; ketuk membuka prakiraan di peramban) ---
        if (settings.weatherForecast) {
            val weatherLabel = com.maylove.launcher.ui.localizedUiText("Weather Forecast")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0x55301840))
                    .clickable {
                        runCatching {
                            context.startActivity(
                                android.content.Intent(
                                    android.content.Intent.ACTION_VIEW,
                                    android.net.Uri.parse("https://www.google.com/search?q=weather")
                                ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = rowArrangement,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "☁  $weatherLabel",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = textAlign,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Text(
                    text = com.maylove.launcher.ui.localizedUiText("Open"),
                    color = accent,
                    fontSize = 12.sp
                )
            }
        }

        // --- Aplikasi musik (saat tidak ada lagu diputar) ---
        if (settings.musicApps && !(settings.mediaPlayer && playing != null)) {
            val music = rememberMusicApps(apps, 4)
            if (music.isNotEmpty()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = rowArrangement) {
                    music.forEach { app ->
                        Chip(app.label, accent, Modifier.weight(1f, fill = false)) { onLaunch(app.packageName) }
                        Spacer(Modifier.width(8.dp))
                    }
                }
            }
        }

        // --- Notifikasi langsung dari semua aplikasi ---
        if (notifications.isNotEmpty()) {
            // Blok ini bukan lazy; ratusan notifikasi aktif akan membuat ratusan kartu kaca sekaligus.
            notifications.take(MAX_HOME_NOTIFICATIONS).forEach { notification ->
                key(notification.key) {
                var dragDistance = 0f
                Column(
                    Modifier
                        .fillMaxWidth()
                        .glass(RoundedCornerShape(18.dp))
                        .pointerInput(notification.key) {
                            detectHorizontalDragGestures(
                                onDragStart = { dragDistance = 0f },
                                onDragCancel = { dragDistance = 0f },
                                onHorizontalDrag = { _, amount -> dragDistance += amount },
                                onDragEnd = {
                                    if (kotlin.math.abs(dragDistance) > 55f) onDismissNotification(notification.key)
                                    dragDistance = 0f
                                }
                            )
                        }
                        .clickable { onOpenNotification(notification.key) }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(translate = false, text = notification.appName, color = accent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(translate = false, text = notification.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (notification.message.isNotBlank()) {
                        Text(translate = false, text = notification.message, color = Color(0xCCFFFFFF), fontSize = 12.sp,
                            maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
                }
            }
        }

        // --- Ringkasan jumlah notifikasi (opsional) ---
        if (settings.notificationSummary) {
            val total = counts.values.sum()
            if (total > 0) {
                val top = counts.maxByOrNull { it.value }?.key
                Text(
                    text = if (settings.appLanguage == "id") {
                        "$total notifikasi dari ${counts.size} aplikasi"
                    } else {
                        "$total ${if (total == 1) "notification" else "notifications"} from ${counts.size} ${if (counts.size == 1) "app" else "apps"}"
                    },
                    color = accent,
                    fontSize = 13.sp,
                    textAlign = textAlign,
                    modifier = Modifier
                        .entrance(true, 0)
                        .fillMaxWidth()
                        .clickable { top?.let(onLaunch) }
                )
            }
        }

        // --- Usage Breaker ---
        if (settings.usageBreaker) {
            var today by remember { mutableLongStateOf(0L) }
            // Penutupan diingat untuk hari itu saja, juga setelah pindah layar.
            val uiPrefs = remember { context.getSharedPreferences("launcher_ui", Context.MODE_PRIVATE) }
            val day = remember(now) {
                java.util.Calendar.getInstance().run {
                    timeInMillis = now
                    get(java.util.Calendar.YEAR) * 1000 + get(java.util.Calendar.DAY_OF_YEAR)
                }
            }
            var dismissedDay by remember { mutableStateOf(uiPrefs.getInt("break_dismissed_day", 0)) }
            LaunchedEffect(now / 600_000L) {
                today = withContext(Dispatchers.IO) { UsageRepository(context).todayTotalMs() }
            }
            if (dismissedDay != day && today >= BREAK_THRESHOLD_MS) {
                Text(
                    text = "Hari ini kamu sudah memakai aplikasi ${formatDuration(today)}. Istirahat sejenak? (ketuk untuk tutup)",
                    color = Color(0xFFFFD180),
                    fontSize = 13.sp,
                    textAlign = textAlign,
                    modifier = Modifier
                        .entrance(true, 0)
                        .fillMaxWidth()
                        .glass(RoundedCornerShape(14.dp))
                        .clickable {
                            dismissedDay = day
                            uiPrefs.edit().putInt("break_dismissed_day", day).apply()
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        // --- Saran aplikasi yang sering dipakai ---
        // Utama: UsageStats (7 hari). Cadangan: riwayat peluncuran dari launcher sendiri
        // agar saran tetap muncul meski akses Usage belum diberikan.
        if (settings.suggestOftenUsed) {
            val recent = remember(now / 60_000L) {
                RecentAppsStore(context).load()
            }
            val suggested = remember(apps, usage, favoritePackages, recent) {
                val byPackage = apps.associateBy { it.packageName }
                val fromUsage = if (usage.isNotEmpty()) {
                    apps.filter { it.packageName !in favoritePackages && (usage[it.packageName] ?: 0L) > 0L }
                        .sortedByDescending { usage[it.packageName] ?: 0L }
                } else emptyList()
                if (fromUsage.isNotEmpty()) {
                    fromUsage.take(3)
                } else {
                    recent.asSequence()
                        .filter { it !in favoritePackages }
                        .mapNotNull { byPackage[it] }
                        .distinctBy { it.packageName }
                        .take(3)
                        .toList()
                }
            }
            if (suggested.isNotEmpty()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = rowArrangement) {
                    suggested.forEach { app ->
                        Chip(app.label, accent, Modifier.weight(1f, fill = false)) { onLaunch(app.packageName) }
                        Spacer(Modifier.width(8.dp))
                    }
                }
            }
        }
    }
}

/** Jumlah kartu notifikasi maksimum di Home (sisanya tetap terhitung di ringkasan). */
private const val MAX_HOME_NOTIFICATIONS = 8

/** Batas pemakaian harian sebelum Usage Breaker menyarankan istirahat. */
private const val BREAK_THRESHOLD_MS = 2L * 60L * 60L * 1000L

@Composable
private fun Chip(label: String, accent: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Text(
        text = label,
        translate = false,
        color = Color.White,
        fontSize = 12.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .entrance(true, 0)
            .glass(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    )
}

@Composable
private fun MediaButton(symbol: String, tint: Color = Color.White, onClick: () -> Unit) {
    Text(
        text = symbol,
        color = tint,
        fontSize = 18.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .heightIn(min = 40.dp)
            .width(40.dp)
            .clickable(onClick = onClick)
            .padding(top = 8.dp)
    )
}
