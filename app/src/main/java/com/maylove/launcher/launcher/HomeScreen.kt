package com.maylove.launcher.launcher

import android.text.format.DateFormat as AndroidDateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maylove.launcher.apps.AppInfo
import com.maylove.launcher.settings.LauncherSettings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.delay

/**
 * Home: jam di atas, daftar favorit berupa teks besar di bagian bawah (jangkauan ibu jari).
 * Geser atas = semua aplikasi, geser bawah = cari, geser kiri = widget, tekan lama = pengaturan.
 */
@Composable
internal fun HomeScreen(
    favoriteApps: List<AppInfo>,
    settings: LauncherSettings,
    counts: Map<String, Int>,
    onLaunch: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onMoveFavorite: (String, Int) -> Unit,
    onOpenAllApps: (focusSearch: Boolean) -> Unit,
    onOpenWidgets: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val openAllApps by rememberUpdatedState(onOpenAllApps)
    val openWidgets by rememberUpdatedState(onOpenWidgets)
    val openSettings by rememberUpdatedState(onOpenSettings)
    val nowMillis = rememberNowMillis()

    val locale = Locale.getDefault()
    val dateText = remember(nowMillis, locale) {
        val pattern = AndroidDateFormat.getBestDateTimePattern(locale, "EEEEdMMMM")
        SimpleDateFormat(pattern, locale).format(Date(nowMillis))
    }
    val timeText = AndroidDateFormat.getTimeFormat(context).format(Date(nowMillis))
    val end = settings.alignEnd

    Box(
        Modifier.fillMaxSize()
            .background(Color(0x66000000)) // scrim agar teks putih terbaca di wallpaper terang
            .pointerInput(Unit) { detectTapGestures(onLongPress = { openSettings() }) }
            .pointerInput(Unit) {
                val threshold = 64.dp.toPx()
                var dx = 0f
                var dy = 0f
                detectDragGestures(
                    onDragStart = { dx = 0f; dy = 0f },
                    onDrag = { change, drag ->
                        dx += drag.x
                        dy += drag.y
                        change.consume()
                    },
                    onDragEnd = {
                        when {
                            abs(dy) > abs(dx) && dy < -threshold -> openAllApps(false)
                            abs(dy) > abs(dx) && dy > threshold -> openAllApps(true)
                            abs(dx) > abs(dy) && dx < -threshold -> openWidgets()
                            else -> Unit
                        }
                    }
                )
            }
    ) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .padding(horizontal = 28.dp, vertical = 20.dp)
        ) {
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = if (end) Alignment.End else Alignment.Start
            ) {
                Text(dateText, color = Color(0xB3FFFFFF), fontSize = 14.sp)
                Text(timeText, color = Color.White, fontSize = 52.sp,
                    fontWeight = FontWeight.Light, letterSpacing = (-2).sp)
            }

            Box(
                Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = if (end) Alignment.BottomEnd else Alignment.BottomStart
            ) {
                if (favoriteApps.isEmpty()) {
                    Text(
                        "Belum ada favorit.\nBuka semua aplikasi, tahan sebuah aplikasi, lalu pilih “Tambah ke favorit”.",
                        color = Color(0xB3FFFFFF)
                    )
                } else {
                    Column(
                        Modifier.verticalScroll(rememberScrollState()),
                        horizontalAlignment = if (end) Alignment.End else Alignment.Start
                    ) {
                        favoriteApps.forEach { app ->
                            AppEntry(
                                app = app,
                                isFavorite = true,
                                settings = settings,
                                notificationCount = counts[app.packageName] ?: 0,
                                large = true,
                                onLaunch = { onLaunch(app.packageName) },
                                onToggleFavorite = { onToggleFavorite(app.packageName) },
                                onMove = { delta -> onMoveFavorite(app.packageName, delta) }
                            )
                        }
                    }
                }
            }

            Text(
                "Semua aplikasi  ⌃",
                color = Color(0x99FFFFFF),
                fontSize = 13.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally)
                    .clickable { onOpenAllApps(false) }
                    .padding(top = 16.dp, bottom = 4.dp, start = 24.dp, end = 24.dp)
            )
        }
    }
}

/** Waktu sekarang (ms) yang diperbarui setiap pergantian menit agar jam tidak membeku. */
@Composable
private fun rememberNowMillis(): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(60_000L - now % 60_000L)
        }
    }
    return now
}
