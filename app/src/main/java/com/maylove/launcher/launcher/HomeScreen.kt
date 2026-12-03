package com.maylove.launcher.launcher

import android.text.format.DateFormat as AndroidDateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maylove.launcher.apps.AppInfo
import com.maylove.launcher.apps.sectionLetter
import com.maylove.launcher.settings.LauncherSettings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.delay

/**
 * Home bergaya launcher minimalis: jam, pencarian cepat, favorit, lalu daftar aplikasi
 * alfabetis dalam satu alur gulir. Tidak menggunakan aset atau kode dari Niagara.
 */
@Composable
internal fun HomeScreen(
    apps: List<AppInfo>,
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
    val favoritePackages = remember(favoriteApps) { favoriteApps.mapTo(mutableSetOf()) { it.packageName } }
    val remainingApps = remember(apps, favoritePackages) {
        apps.filterNot { it.packageName in favoritePackages }
    }
    val groups = remember(remainingApps) {
        remainingApps.groupBy { sectionLetter(it.label) }
            .toSortedMap(compareBy { if (it == '#') Char.MAX_VALUE else it })
    }

    Box(
        Modifier.fillMaxSize()
            .background(Color(0x59000000))
            .pointerInput(Unit) {
                val threshold = 72.dp.toPx()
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
                        }
                    }
                )
            }
            .pointerInput(Unit) {
                detectTapGestures(onLongPress = { openSettings() })
            }
    ) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .padding(horizontal = 26.dp, vertical = 18.dp)
        ) {
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = if (end) Alignment.End else Alignment.Start
            ) {
                Text(dateText, color = Color(0xB3FFFFFF), fontSize = 14.sp)
                Text(
                    timeText,
                    color = Color.White,
                    fontSize = 58.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = (-1.8).sp
                )
            }

            Row(
                Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(18.dp))
                        .background(Color(0x24FFFFFF))
                        .clickable { onOpenAllApps(true) }
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text("Cari aplikasi", color = Color(0xCCFFFFFF), fontSize = 15.sp)
                }
                Text(
                    "Pengaturan",
                    color = Color(0xB3FFFFFF),
                    fontSize = 12.sp,
                    modifier = Modifier.clickable { onOpenSettings() }.padding(8.dp)
                )
            }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(0.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp)
            ) {
                if (favoriteApps.isNotEmpty()) {
                    item(key = "favorites_title") {
                        Text(
                            "FAVORIT",
                            color = Color(0x99FFFFFF),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.4.sp,
                            modifier = Modifier.padding(top = 8.dp, bottom = 5.dp)
                        )
                    }
                    items(favoriteApps, key = { "fav_${it.packageName}" }) { app ->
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
                } else {
                    item(key = "empty_favorites") {
                        Text(
                            "Tahan nama aplikasi untuk menambahkannya ke favorit.",
                            color = Color(0x99FFFFFF),
                            fontSize = 13.sp,
                            modifier = Modifier.padding(vertical = 14.dp)
                        )
                    }
                }

                item(key = "apps_title") {
                    Row(
                        Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "APLIKASI",
                            color = Color(0x99FFFFFF),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.4.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            "A–Z",
                            color = Color(0x88FFFFFF),
                            fontSize = 11.sp,
                            modifier = Modifier.clickable { onOpenAllApps(false) }.padding(6.dp)
                        )
                    }
                }

                if (groups.isEmpty()) {
                    item(key = "no_apps") {
                        Text("Belum ada aplikasi yang tersedia.", color = Color(0x99FFFFFF), fontSize = 14.sp)
                    }
                } else {
                    groups.forEach { (letter, entries) ->
                        item(key = "letter_$letter") {
                            Text(
                                letter.toString(),
                                color = Color(0x99FFFFFF),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(top = 12.dp, bottom = 2.dp, start = 4.dp)
                            )
                        }
                        items(entries, key = { "app_${it.packageName}" }) { app ->
                            AppEntry(
                                app = app,
                                isFavorite = false,
                                settings = settings,
                                notificationCount = counts[app.packageName] ?: 0,
                                large = false,
                                onLaunch = { onLaunch(app.packageName) },
                                onToggleFavorite = { onToggleFavorite(app.packageName) }
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Waktu diperbarui tiap menit agar jam dan tanggal tidak membeku saat launcher terbuka. */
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
