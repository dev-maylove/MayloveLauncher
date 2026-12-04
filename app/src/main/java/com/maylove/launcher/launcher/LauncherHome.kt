package com.maylove.launcher.launcher

import android.appwidget.AppWidgetProviderInfo
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import com.maylove.launcher.apps.AppInfo
import com.maylove.launcher.apps.buildRows
import com.maylove.launcher.apps.orderedFavorites
import com.maylove.launcher.notifications.NotificationCounts
import com.maylove.launcher.settings.LauncherSettings
import com.maylove.launcher.widgets.LauncherWidgetHost

private enum class Screen { Home, AllApps, Widgets, Settings }

/** Router layar: Home, Semua aplikasi, Widget, Pengaturan. */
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
    onMoveFavorite: (String, Int) -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    var screen by rememberSaveable { mutableStateOf(Screen.Home) }
    var query by rememberSaveable { mutableStateOf("") }
    var showWidgetPicker by rememberSaveable { mutableStateOf(false) }
    var focusSearch by remember { mutableStateOf(false) }
    var pendingLetter by remember { mutableStateOf<Char?>(null) }
    val listState = rememberLazyListState()
    val counts by NotificationCounts.counts.collectAsState()

    val favoriteSet = remember(favorites) { favorites.toSet() }
    val favoriteApps = remember(apps, favorites) { orderedFavorites(apps, favorites) }
    // Semua aplikasi A–Z (favorit tetap ikut di daftar ini).
    val rows = remember(apps, query) { buildRows(apps, emptySet(), query) }

    fun goHome() {
        screen = Screen.Home
        query = ""
        showWidgetPicker = false
        focusManager.clearFocus()
    }

    // Tombol Home ditekan saat launcher sudah terbuka: kembali ke home.
    LaunchedEffect(homeSignal) {
        if (homeSignal > 0) {
            goHome()
            listState.scrollToItem(0)
        }
    }

    // Selalu dicegat agar tombol Back tidak menutup activity Home.
    BackHandler {
        when {
            showWidgetPicker -> showWidgetPicker = false
            screen == Screen.AllApps && query.isNotEmpty() -> query = ""
            screen != Screen.Home -> goHome()
            else -> Unit
        }
    }

    when (screen) {
        Screen.Home -> HomeScreen(
            apps = apps,
            favoriteApps = favoriteApps,
            settings = settings,
            counts = counts,
            onLaunch = { launchApp(context, it) },
            onToggleFavorite = onToggleFavorite,
            onMoveFavorite = onMoveFavorite,
            onOpenAllApps = { withSearch ->
                pendingLetter = null
                focusSearch = withSearch
                screen = Screen.AllApps
            },
            onOpenLetter = { letter ->
                pendingLetter = letter
                focusSearch = false
                screen = Screen.AllApps
            },
            onOpenWidgets = { screen = Screen.Widgets },
            onOpenSettings = { screen = Screen.Settings }
        )

        Screen.AllApps -> AllAppsScreen(
            rows = rows,
            hasApps = apps.isNotEmpty(),
            query = query,
            onQueryChange = { query = it },
            favorites = favoriteSet,
            settings = settings,
            counts = counts,
            focusSearch = focusSearch,
            initialLetter = pendingLetter,
            listState = listState,
            onLaunch = { launchApp(context, it) },
            onToggleFavorite = onToggleFavorite,
            onMoveFavorite = onMoveFavorite
        )

        Screen.Widgets -> {
            WidgetScreen(
                host = widgetHost,
                ids = widgetIds,
                onBack = { goHome() },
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

        Screen.Settings -> SettingsScreen(settings = settings, onBack = { goHome() })
    }
}
