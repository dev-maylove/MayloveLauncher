package com.maylove.launcher.launcher

import androidx.compose.runtime.rememberUpdatedState
import android.text.format.DateFormat as AndroidDateFormat
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.material.icons.Icons
import com.maylove.launcher.ui.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.maylove.launcher.R
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maylove.launcher.apps.AppInfo
import com.maylove.launcher.settings.LauncherSettings
import com.maylove.launcher.notifications.HomeNotification
import com.maylove.launcher.system.QuickLock
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Home: sapaan + jam bergulir + tanggal, lalu blok informasi opsional.
 * Favorit dikelola di App Drawer; Home tetap berfokus pada jam dan informasi ringkas.
 */
@Composable
internal fun HomeScreen(
    apps: List<AppInfo>,
    favoriteApps: List<AppInfo>,
    usage: Map<String, Long>,
    settings: LauncherSettings,
    counts: Map<String, Int>,
    notifications: List<HomeNotification>,
    onOpenNotification: (String) -> Unit,
    onDismissNotification: (String) -> Unit,
    onLaunch: (String) -> Unit,
    onOpenAllApps: () -> Unit,
    onOpenSettings: () -> Unit = {}
) {
    val context = LocalContext.current
    val now = rememberNowMillis()
    val timeText = remember(now) {
        AndroidDateFormat.format(
            if (AndroidDateFormat.is24HourFormat(context)) "HH:mm" else "h:mm",
            now
        ).toString()
    }
    val battery = rememberBatteryPercent(settings.showBatteryPercent, now)
    val dateText = remember(now, battery, settings.appLanguage) {
        val date = SimpleDateFormat("EEEE, d MMMM", Locale.forLanguageTag(settings.appLanguage)).format(Date(now))
        if (battery != null) "$date  \u00B7  $battery%" else date
    }
    val greeting = when (Calendar.getInstance().apply { timeInMillis = now }.get(Calendar.HOUR_OF_DAY)) {
        in 4..10 -> stringResource(R.string.greeting_morning)
        in 11..14 -> stringResource(R.string.greeting_afternoon)
        in 15..17 -> stringResource(R.string.greeting_evening)
        else -> stringResource(R.string.greeting_night)
    }
    val localizedGreeting = com.maylove.launcher.ui.translateUiText(greeting, settings.appLanguage)
    val greetingWithOwner = remember(localizedGreeting, settings.ownerName) {
        if (settings.ownerName.isBlank()) localizedGreeting
        else "$localizedGreeting, ${settings.ownerName}"
    }
    // Theme color transitions scale with AdaptiveMotion: reduced/efficient snap or
    // use a short fade so low-end / battery-saver devices avoid 3 concurrent color
    // animations at 420 ms (each invalidates full-screen drawWithCache every frame).
    val motion = LocalAdaptiveMotion.current
    val themeAnimMs = when (motion.tier) {
        "reduced" -> 0
        "efficient" -> 100
        "balanced" -> 200
        else -> (260 * motion.durationScale).toInt().coerceIn(160, 280)
    }
    val colorTween = tween<Color>(durationMillis = themeAnimMs, easing = FastOutSlowInEasing)
    val accent by animateColorAsState(
        Color(settings.themeAccent), colorTween, label = "home-theme-accent"
    )
    val alignEnd = settings.alignEnd

    // Soft cross-fade when applying a theme so Home does not hard-cut colors.
    val themeTopWash by animateColorAsState(
        Color(settings.themeTop).copy(alpha = settings.themeDim),
        colorTween,
        label = "home-theme-top"
    )
    val themeBottomWash by animateColorAsState(
        Color(settings.themeBottom).copy(alpha = settings.themeDim),
        colorTween,
        label = "home-theme-bottom"
    )
    // Scrim is static — remember once. Theme wash brush is built inside drawWithCache
    // from the animated colors so we do not allocate a new Brush on every composition.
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
        delay(if (motion.tier == "reduced" || motion.tier == "efficient") 400 else 900)
        entering = false
    }

    val dateStyle = remember {
        TextStyle(shadow = Shadow(Color(0x55000000), Offset(0f, 2f), 8f))
    }

    val favoritePackages = remember(favoriteApps) { favoriteApps.mapTo(HashSet()) { it.packageName } }
    val latestOpenAllApps by rememberUpdatedState(onOpenAllApps)
    val latestOpenSettings by rememberUpdatedState(onOpenSettings)

    Box(
        Modifier
            .fillMaxSize()
            .testTag("home-gesture-surface")
            .semantics {
                contentDescription = "Home. Swipe up for apps. Swipe down for settings. Double-tap or long-press for apps."
            }
            // Dipasang pada induk: area daftar tidak lagi menelan gestur, sedangkan
            // ikon, tombol, dan widget tetap diutamakan karena mengonsumsi sentuhannya sendiri.
            .pointerInput(settings.quickLock) {
                detectTapGestures(
                    onDoubleTap = {
                        if (!(settings.quickLock && QuickLock.lock(context))) latestOpenAllApps()
                    },
                    // Jalan cadangan ke drawer bila tombol bunga dimatikan.
                    onLongPress = { latestOpenAllApps() }
                )
            }
            .pointerInput(Unit) {
                var totalDrag = 0f
                detectVerticalDragGestures(
                    onDragStart = { totalDrag = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        totalDrag += dragAmount
                    },
                    onDragEnd = {
                        // Swipe up (negative Y) → apps; swipe down (positive Y) → settings.
                        when {
                            totalDrag < -80f -> latestOpenAllApps()
                            totalDrag > 80f -> latestOpenSettings()
                        }
                    }
                )
            }
    ) {
        // Wallpaper bawaan MaYLove: ditanam di APK, sehingga langsung tampil pada instalasi baru.
        LauncherWallpaperBackground(settings, Modifier.fillMaxSize())
        // Satu pass background (theme wash + scrim) — hindari 2× full-screen overdraw.
        // Brush dibuat di dalam cache keys (warna animasi) agar alokasi mengikuti frame
        // animasi, bukan setiap recomposition di luar draw scope.
        Box(
            Modifier
                .fillMaxSize()
                .drawWithCache {
                    val wash = Brush.verticalGradient(listOf(themeTopWash, themeBottomWash))
                    onDrawBehind {
                        drawRect(wash)
                        drawRect(scrim)
                    }
                }
        )

        // Konten utama Home
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Posisikan kelompok widget di tengah secara horizontal dan turun dari status bar,
            // pada ruang kosong tepat di atas simbol love pada wallpaper.
            Spacer(Modifier.height(48.dp))

            Column(
                Modifier
                    .fillMaxWidth()
                    .entrance(entering, 0),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = greetingWithOwner.uppercase(),
                    color = accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 2.sp
                )
                AnimatedClock(
                    text = timeText,
                    modifier = Modifier.padding(top = 3.dp),
                    fontSize = 76.sp
                )
                Text(
                    text = dateText,
                    color = Color(0xCCFFFFFF),
                    fontSize = 17.sp,
                    letterSpacing = 0.3.sp,
                    style = dateStyle,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            Spacer(Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .fadingEdges(),
                contentPadding = PaddingValues(top = 0.dp, bottom = 104.dp)
            ) {
                item(key = "extras") {
                    HomeExtras(
                        settings = settings,
                        apps = apps,
                        favoritePackages = favoritePackages,
                        counts = counts,
                        notifications = notifications,
                        onOpenNotification = onOpenNotification,
                        onDismissNotification = onDismissNotification,
                        usage = usage,
                        now = now,
                        onLaunch = onLaunch,
                        modifier = Modifier
                            .animateItem()
                            .entrance(entering, 1)
                            .padding(bottom = 10.dp)
                    )
                }
            }
        }

        // Tombol bunga opsional; pengaturan MaYlove Button harus benar-benar mengontrol visibilitasnya.
        if (settings.mayloveButton) {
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
}

@Composable
private fun rememberNowMillis(): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val launcherStarted = LocalLauncherStarted.current
    LaunchedEffect(launcherStarted) {
        if (!launcherStarted) return@LaunchedEffect
        while (true) {
            now = System.currentTimeMillis()
            delay(60_000L - now % 60_000L)
        }
    }
    return now
}
