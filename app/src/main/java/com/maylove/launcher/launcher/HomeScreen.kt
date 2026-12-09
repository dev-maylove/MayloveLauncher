package com.maylove.launcher.launcher

import android.text.format.DateFormat as AndroidDateFormat
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import com.maylove.launcher.ui.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.maylove.launcher.R
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maylove.launcher.apps.AppInfo
import com.maylove.launcher.settings.LauncherSettings
import com.maylove.launcher.system.QuickLock
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Home: sapaan + jam bergulir + tanggal, lalu blok info opsional dan favorit (ikon + nama).
 * Entrance bertahap saat Home tampil; item favorit berpindah dengan animasi.
 */
@Composable
internal fun HomeScreen(
    apps: List<AppInfo>,
    favoriteApps: List<AppInfo>,
    usage: Map<String, Long>,
    settings: LauncherSettings,
    counts: Map<String, Int>,
    onLaunch: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onMoveFavorite: (String, Int) -> Unit,
    onHide: (String) -> Unit,
    onOpenAllApps: () -> Unit,
    onOpenSettings: () -> Unit,
    onSearch: () -> Unit
) {
    val context = LocalContext.current
    val currentOpenAllApps by rememberUpdatedState(onOpenAllApps)
    val currentSettings by rememberUpdatedState(settings)
    val now = rememberNowMillis()
    val timeText = remember(now) {
        AndroidDateFormat.format(
            if (AndroidDateFormat.is24HourFormat(context)) "HH:mm" else "h:mm",
            now
        ).toString()
    }
    val battery = rememberBatteryPercent(settings.showBatteryPercent, now)
    val dateText = remember(now, battery) {
        val date = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date(now))
        if (battery != null) "$date  \u00B7  $battery%" else date
    }
    val greeting = remember(now / 60_000L) {
        greetingFor(Calendar.getInstance().apply { timeInMillis = now }.get(Calendar.HOUR_OF_DAY))
    }
    val accent = Color(settings.themeAccent)
    val alignEnd = settings.alignEnd

    // Latar Home: gradien tema (redup bisa diatur) + scrim lembut di atas/bawah agar jam dan
    // daftar tetap terbaca di atas wallpaper terang. Digambar di belakang system bar juga.
    val homeBrush = remember(settings.themeTop, settings.themeBottom, settings.themeDim) {
        Brush.verticalGradient(
            listOf(
                Color(settings.themeTop).copy(alpha = settings.themeDim),
                Color(settings.themeBottom).copy(alpha = settings.themeDim)
            )
        )
    }
    val scrim = remember {
        Brush.verticalGradient(
            0f to Color(0x59000000),
            0.30f to Color.Transparent,
            0.70f to Color.Transparent,
            1f to Color(0x66000000)
        )
    }

    // Entrance hanya untuk tampilan pertama; setelah itu item yang tergulir masuk tidak beranimasi ulang.
    var entering by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        delay(1100)
        entering = false
    }

    val dateStyle = remember {
        TextStyle(shadow = Shadow(Color(0x55000000), Offset(0f, 2f), 8f))
    }

    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = {
                    // Quick Lock mengganti aksi ketuk-dua-kali, tetapi hanya jika izin admin sudah diberikan.
                    if (!(currentSettings.quickLock && QuickLock.lock(context))) currentOpenAllApps()
                })
            }
    ) {
        // Wallpaper bawaan MaYLove: ditanam di APK, sehingga langsung tampil pada instalasi baru.
        LauncherWallpaperBackground(settings, Modifier.fillMaxSize())
        // Scrim tema menjaga keterbacaan teks tanpa menutupi artwork wallpaper.
        Box(
            Modifier
                .fillMaxSize()
                .background(homeBrush)
                .background(scrim)
        )

        // Konten utama Home
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp),
            horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.End
            ) {
                HomeIconButton(Icons.Outlined.Search, "Cari", onSearch)
                HomeIconButton(Icons.Outlined.Settings, "Pengaturan", onOpenSettings)
            }

            Column(
                Modifier.entrance(entering, 0),
                horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start
            ) {
                Text(
                    text = greeting.uppercase(),
                    color = accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 2.sp
                )
                AnimatedClock(text = timeText, modifier = Modifier.padding(top = 2.dp))
                Text(
                    text = dateText,
                    color = Color(0xCCFFFFFF),
                    fontSize = 14.sp,
                    letterSpacing = 0.3.sp,
                    style = dateStyle,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            Spacer(Modifier.height(14.dp))

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .fadingEdges(),
                contentPadding = PaddingValues(top = 8.dp, bottom = 104.dp)
            ) {
                item(key = "extras") {
                    HomeExtras(
                        settings = settings,
                        apps = apps,
                        favoritePackages = favoriteApps.map { it.packageName }.toSet(),
                        counts = counts,
                        usage = usage,
                        now = now,
                        onLaunch = onLaunch,
                        modifier = Modifier
                            .animateItem()
                            .entrance(entering, 1)
                            .padding(bottom = 10.dp)
                    )
                }
                if (favoriteApps.isEmpty()) {
                    item(key = "empty") {
                        EmptyFavorites(
                            accent = accent,
                            onClick = onOpenAllApps,
                            modifier = Modifier
                                .animateItem()
                                .entrance(entering, 2)
                        )
                    }
                } else {
                    // Favorit ditampilkan sebagai grid yang terpusat. Setiap sel memiliki
                    // lebar sama, sehingga ikon dan label tidak terdorong atau terpotong di tepi.
                    favoriteApps.chunked(4).forEachIndexed { rowIndex, rowApps ->
                        item(key = "favorite-row-$rowIndex") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 7.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                rowApps.forEachIndexed { columnIndex, app ->
                                    HomeAppTile(
                                        app = app,
                                        notificationCount = counts[app.packageName] ?: 0,
                                        onLaunch = { onLaunch(app.packageName) },
                                        onRemoveFavorite = { onToggleFavorite(app.packageName) },
                                        onMove = { delta -> onMoveFavorite(app.packageName, delta) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .entrance(entering, rowIndex * 4 + columnIndex + 2),
                                        iconOpacity = settings.iconOpacity
                                    )
                                }
                                repeat(4 - rowApps.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
        }

        // Tombol bunga selalu tampil — membuka Flower Petal (semua aplikasi)
        MayloveButton(
            accent = accent,
            onClick = onOpenAllApps,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
        )
    }
}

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
