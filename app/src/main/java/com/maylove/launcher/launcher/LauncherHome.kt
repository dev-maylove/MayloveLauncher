package com.maylove.launcher.launcher

import com.maylove.launcher.apps.RecentAppsStore
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import com.maylove.launcher.usage.UsageRepository
import androidx.compose.runtime.produceState
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.os.SystemClock
import android.app.Activity
import android.content.Intent
import android.content.ActivityNotFoundException
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import com.maylove.launcher.apps.AppInfo
import com.maylove.launcher.apps.buildRows
import com.maylove.launcher.apps.orderedFavorites

import com.maylove.launcher.notifications.NotificationCounts
import com.maylove.launcher.notifications.HomeNotifications
import com.maylove.launcher.notifications.LauncherNotificationListener
import com.maylove.launcher.settings.LauncherSettings
import com.maylove.launcher.widgets.LauncherWidgetHost
import com.maylove.launcher.ui.LegalDocuments

private enum class Screen { Home, AllApps, Widgets, Settings }

/** Usia maksimum statistik pemakaian sebelum dimuat ulang saat berpindah layar. */
private const val USAGE_TTL_MS = 30_000L

/** Router layar dengan animasi transisi. */
@Composable
fun LauncherHome(
    apps: List<AppInfo>,
    favorites: List<String>,
    widgetIds: List<Int>,
    widgetHost: LauncherWidgetHost,
    homeSignal: Int,
    settings: LauncherSettings,
    onAddWidget: (AppWidgetProviderInfo) -> Unit,
    onRemoveWidget: (Int) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onMoveFavorite: (String, Int) -> Unit,
    hiddenApps: List<AppInfo>,
    onHideApp: (String) -> Unit,
    onUnhideApp: (String) -> Unit
) {
    val context = LocalContext.current
    val motion = LocalAdaptiveMotion.current
    var showFirstRunTerms by rememberSaveable { mutableStateOf(!settings.termsAccepted) }
    val focusManager = LocalFocusManager.current
    var screen by rememberSaveable { mutableStateOf(Screen.Home) }
    var widgetReturnScreen by rememberSaveable { mutableStateOf(Screen.Home) }
    var settingsReturnScreen by rememberSaveable { mutableStateOf(Screen.Home) }
    val settingsPage = rememberSaveable { mutableStateOf(SettingsPage.Main) }
    var query by rememberSaveable { mutableStateOf("") }
    var showWidgetPicker by rememberSaveable { mutableStateOf(false) }
    var focusSearch by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val rawCounts by NotificationCounts.counts.collectAsState()
    val rawNotifications by HomeNotifications.items.collectAsState()
    // Feed notifikasi mengikuti pengaturan Home Screen Notifications.
    val counts = if (settings.homeScreenNotifications) rawCounts else emptyMap()
    val notifications = if (settings.homeScreenNotifications) rawNotifications else emptyList()

    // Statistik pemakaian 7 hari, dipakai untuk urutan, saran, dan hanya jika aksesnya diberikan.
    // Activity launcher tiap paket (dari daftar aplikasi) untuk launchApp().
    val launchActivities = remember(apps) { apps.associate { it.packageName to it.activityName } }
    val needsUsage = settings.sortByUsage || settings.suggestOftenUsed
    // queryAndAggregateUsageStats(7 hari) adalah panggilan binder yang berat. Jangan mengulangnya
    // pada setiap perpindahan layar: cukup segarkan bila data sudah lebih tua dari USAGE_TTL_MS.
    val lastUsageLoad = remember { longArrayOf(0L) }
    val usage by produceState(emptyMap<String, Long>(), needsUsage, screen, homeSignal) {
        if (!needsUsage) {
            value = emptyMap()
            lastUsageLoad[0] = 0L
            return@produceState
        }
        val nowMs = SystemClock.elapsedRealtime()
        // Hasil kosong (mis. akses Usage belum diberikan) tidak di-cache: pengguna bisa memberi akses
        // lalu kembali ke Home dalam hitungan detik, dan datanya harus langsung dimuat.
        if (value.isNotEmpty() && lastUsageLoad[0] != 0L && nowMs - lastUsageLoad[0] < USAGE_TTL_MS) {
            return@produceState
        }
        value = withContext(Dispatchers.IO) { UsageRepository(context).weekly() }
        lastUsageLoad[0] = SystemClock.elapsedRealtime()
    }
    val orderedApps = remember(apps, usage, settings.sortByUsage) {
        // sortedByDescending stabil: di dalam tiap huruf, yang paling sering dipakai tampil lebih dulu.
        if (settings.sortByUsage && usage.isNotEmpty()) apps.sortedByDescending { usage[it.packageName] ?: 0L } else apps
    }

    val favoriteSet = remember(favorites) { favorites.toSet() }
    val favoriteApps = remember(apps, favorites) { orderedFavorites(apps, favorites) }
    val rows = remember(orderedApps, query) { buildRows(orderedApps, emptySet(), query) }
    fun goHome() {
        screen = Screen.Home
        query = ""
        showWidgetPicker = false
        focusSearch = false
        focusManager.clearFocus()
    }

    LaunchedEffect(homeSignal) {
        if (homeSignal > 0) {
            goHome()
            listState.scrollToItem(0)
        }
    }

    LaunchedEffect(screen) {
        if (screen != Screen.AllApps) {
            focusSearch = false
        }
    }

    BackHandler {
        when {
            showWidgetPicker -> showWidgetPicker = false
            screen == Screen.AllApps && query.isNotEmpty() -> query = ""
            screen == Screen.Widgets -> screen = widgetReturnScreen
            screen != Screen.Home -> goHome()
            else -> Unit
        }
    }

    AnimatedContent(
        targetState = screen,
        modifier = Modifier.fillMaxSize(),
        transitionSpec = {
            if (motion.tier == "efficient" || motion.tier == "reduced") {
                // Avoid scale/slide work on constrained devices; a short fade is cheaper and stable.
                fadeIn(tween(100)) togetherWith fadeOut(tween(80))
            } else {
            val forward = when {
                initialState == Screen.Home && targetState == Screen.AllApps -> true
                initialState == Screen.Home && targetState == Screen.Settings -> true
                initialState == Screen.Home && targetState == Screen.Widgets -> true
                initialState == Screen.AllApps && targetState == Screen.Settings -> true
                else -> false
            }
            val backward = targetState == Screen.Home && initialState != Screen.Home

            when {
                // Home → AllApps: daftar naik dari bawah + fade
                initialState == Screen.Home && targetState == Screen.AllApps -> {
                    (fadeIn(tween(220)) + slideInVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        initialOffsetY = { it / 8 }
                    ) + scaleIn(
                        initialScale = 0.97f,
                        animationSpec = tween(240)
                    )) togetherWith (
                        fadeOut(tween(160)) + scaleOut(targetScale = 0.98f, animationSpec = tween(160))
                    )
                }
                // AllApps → Home: turun + fade
                initialState == Screen.AllApps && targetState == Screen.Home -> {
                    (fadeIn(tween(200)) + scaleIn(initialScale = 0.98f, animationSpec = tween(220))) togetherWith (
                        fadeOut(tween(180)) + slideOutVertically(
                            animationSpec = tween(200),
                            targetOffsetY = { it / 10 }
                        ) + scaleOut(targetScale = 0.97f, animationSpec = tween(180))
                    )
                }
                // Settings / Widgets: geser horizontal
                forward -> {
                    (slideInHorizontally(
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        initialOffsetX = { it / 5 }
                    ) + fadeIn(tween(220))) togetherWith (
                        slideOutHorizontally(
                            animationSpec = tween(180),
                            targetOffsetX = { -it / 8 }
                        ) + fadeOut(tween(160))
                    )
                }
                backward -> {
                    (slideInHorizontally(
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        initialOffsetX = { -it / 5 }
                    ) + fadeIn(tween(220))) togetherWith (
                        slideOutHorizontally(
                            animationSpec = tween(180),
                            targetOffsetX = { it / 8 }
                        ) + fadeOut(tween(160))
                    )
                }
                else -> fadeIn(tween(200)) togetherWith fadeOut(tween(160))
            }.using(SizeTransform(clip = false))
            }
        },
        label = "launcher-screen"
    ) { current ->
        when (current) {
            Screen.Home -> HomeScreen(
                apps = apps,
                favoriteApps = favoriteApps,
                usage = usage,
                settings = settings,
                counts = counts,
                notifications = notifications,
                onOpenNotification = LauncherNotificationListener::openFromHome,
                onDismissNotification = LauncherNotificationListener::dismissFromHome,
                onLaunch = { launchApp(context, it, launchActivities[it]) },
                onOpenAllApps = {
                    focusSearch = false
                    query = ""
                    screen = Screen.AllApps
                },
                onOpenSettings = {
                    // Tanpa ini nilai lama (AllApps) terbawa dan Back keluar ke drawer.
                    settingsReturnScreen = Screen.Home
                    settingsPage.value = SettingsPage.Main
                    screen = Screen.Settings
                }
            )

            Screen.AllApps -> AllAppsScreen(
                rows = rows,
                // Drawer mengikuti urutan manual dari repository; sortir pemakaian
                // hanya memengaruhi susunan Home/rekomendasi.
                drawerApps = apps,
                hasApps = apps.isNotEmpty(),
                query = query,
                onQueryChange = { query = it },
                favorites = favoriteSet,
                favoriteOrder = favorites,
                settings = settings,
                counts = counts,
                focusSearch = focusSearch,
                listState = listState,
                onLaunch = { launchApp(context, it, launchActivities[it]) },
                onToggleFavorite = onToggleFavorite,
                onMoveFavorite = onMoveFavorite,
                onHide = onHideApp,
                onBack = { goHome() },
                onOpenSettings = {
                    settingsReturnScreen = Screen.AllApps
                    settingsPage.value = SettingsPage.Main
                    screen = Screen.Settings
                }
            )

            Screen.Widgets -> {
                WidgetScreen(
                    host = widgetHost,
                    ids = widgetIds,
                    onBack = { screen = widgetReturnScreen },
                    onAdd = { showWidgetPicker = true },
                    onRemove = onRemoveWidget
                )
                if (showWidgetPicker) {
                    WidgetPickerDialog(
                        onDismiss = { showWidgetPicker = false },
                        onPick = { provider ->
                            showWidgetPicker = false
                            onAddWidget(provider)
                        }
                    )
                }
            }

            Screen.Settings -> SettingsScreen(
                pageState = settingsPage,
                settings = settings,
                hiddenApps = hiddenApps,
                onUnhideApp = onUnhideApp,
                onBack = {
                    screen = settingsReturnScreen
                    query = ""
                    focusManager.clearFocus()
                },
                onOpenWidgets = {
                    widgetReturnScreen = Screen.Settings
                    screen = Screen.Widgets
                }
            )
        }
    }

    if (showFirstRunTerms) {
        FirstRunTermsDialog(
            language = settings.appLanguage,
            onAccept = {
                settings.acceptCurrentTerms()
                showFirstRunTerms = false
            },
            onDecline = { (context as? Activity)?.finish() }
        )
    }
}

@Composable
private fun FirstRunTermsDialog(
    language: String,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    var checked by rememberSaveable { mutableStateOf(false) }
    val isId = language == "id"
    AlertDialog(
        onDismissRequest = { /* Consent is required before entering the launcher. */ },
        title = {
            Column {
                Text(
                    if (isId) "Selamat datang di MaYlove" else "Welcome to MaYlove",
                    color = Color(0xFFB9A0FF),
                    fontSize = 23.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    if (isId) "Syarat & Ketentuan" else "Terms & Conditions",
                    color = Color(0xFFEDE5FF),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        },
        text = {
            Column(Modifier.fillMaxWidth()) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        LegalDocuments.terms(language),
                        color = Color(0xFFC4B6D9),
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                }
                Spacer(Modifier.height(12.dp))
                androidx.compose.foundation.layout.Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = checked, onCheckedChange = { checked = it })
                    Text(
                        if (isId) "Saya telah membaca dan menyetujui Syarat & Ketentuan." else "I have read and agree to the Terms & Conditions.",
                        color = Color(0xFFEDE5FF),
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onAccept, enabled = checked) {
                Text(
                    if (isId) "Setuju & Lanjutkan" else "Agree & Continue",
                    color = if (checked) Color(0xFFB9A0FF) else Color(0xFF766B83)
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDecline) {
                Text(if (isId) "Tolak & Keluar" else "Decline & Exit", color = Color(0xFFE5A5C4))
            }
        },
        containerColor = Color(0xFF160D25),
        titleContentColor = Color(0xFFEDE5FF),
        textContentColor = Color(0xFFC4B6D9)
    )
}

/**
 * Membuka aplikasi. Bila [activityName] diketahui (dari daftar aplikasi), activity itulah yang dibuka
 * agar konsisten dengan label/ikon yang tampil; paket dengan beberapa activity launcher tidak lagi
 * membuka activity lain hasil getLaunchIntentForPackage. Jatuh ke cara lama bila komponen itu
 * tidak bisa dipakai.
 */
internal fun launchApp(context: Context, packageName: String, activityName: String? = null) {
    try {
        val explicit = activityName?.takeIf { it.isNotBlank() }?.let {
            Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .setComponent(ComponentName(packageName, it))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        }
        if (explicit != null) {
            try {
                context.startActivity(explicit)
                RecentAppsStore(context).record(packageName)
                return
            } catch (_: ActivityNotFoundException) {
                // Komponen hilang/nonaktif: coba intent peluncuran bawaan paket.
            } catch (_: SecurityException) {
                // Activity tidak diekspor: coba intent peluncuran bawaan paket.
            }
        }
        val launch = context.packageManager.getLaunchIntentForPackage(packageName)
        if (launch == null) {
            Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Aplikasi tidak dapat dibuka"), Toast.LENGTH_SHORT).show()
            return
        }
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(launch)
        // Riwayat lokal untuk saran aplikasi di Home.
        RecentAppsStore(context).record(packageName)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Aplikasi sudah tidak tersedia"), Toast.LENGTH_SHORT).show()
    } catch (_: SecurityException) {
        Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Tidak diizinkan membuka aplikasi ini"), Toast.LENGTH_SHORT).show()
    }
}
