package com.maylove.launcher.launcher

import android.app.ActivityOptions
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import com.maylove.launcher.apps.AppInfo
import com.maylove.launcher.apps.buildRows
import com.maylove.launcher.apps.orderedFavorites
import com.maylove.launcher.apps.sectionLetter
import com.maylove.launcher.notifications.NotificationCounts
import com.maylove.launcher.settings.LauncherSettings
import com.maylove.launcher.widgets.LauncherWidgetHost

private enum class Screen { Home, AllApps, Widgets, Settings }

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
    onMoveFavorite: (String, Int) -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    var screen by rememberSaveable { mutableStateOf(Screen.Home) }
    var widgetReturnScreen by rememberSaveable { mutableStateOf(Screen.Home) }
    var query by rememberSaveable { mutableStateOf("") }
    var showWidgetPicker by rememberSaveable { mutableStateOf(false) }
    var focusSearch by remember { mutableStateOf(false) }
    var pendingLetter by remember { mutableStateOf<Char?>(null) }
    val listState = rememberLazyListState()
    val counts by NotificationCounts.counts.collectAsState()

    val favoriteSet = remember(favorites) { favorites.toSet() }
    val favoriteApps = remember(apps, favorites) { orderedFavorites(apps, favorites) }
    val rows = remember(apps, query) { buildRows(apps, emptySet(), query) }
    val alphabet = remember(apps) {
        apps.map { sectionLetter(it.label) }.distinct().sortedWith(
            compareBy { if (it == '#') Char.MAX_VALUE else it }
        )
    }

    fun goHome() {
        screen = Screen.Home
        query = ""
        showWidgetPicker = false
        focusSearch = false
        pendingLetter = null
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
            pendingLetter = null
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

    ProvideAdaptiveMotion {
    val motion = LocalAdaptiveMotion.current
    AnimatedContent(
        targetState = screen,
        modifier = Modifier.fillMaxSize(),
        transitionSpec = {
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
                    (fadeIn(tween((220 * motion.durationScale).toInt().coerceAtLeast(90))) + slideInVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = motion.springStiffness
                        ),
                        initialOffsetY = { it / 8 }
                    ) + scaleIn(
                        initialScale = 0.97f,
                        animationSpec = tween((240 * motion.durationScale).toInt().coerceAtLeast(100))
                    )) togetherWith (
                        fadeOut(tween((160 * motion.durationScale).toInt().coerceAtLeast(80))) + scaleOut(targetScale = 0.98f, animationSpec = tween((160 * motion.durationScale).toInt().coerceAtLeast(80)))
                    )
                }
                // AllApps → Home: turun + fade
                initialState == Screen.AllApps && targetState == Screen.Home -> {
                    (fadeIn(tween((200 * motion.durationScale).toInt().coerceAtLeast(90))) + scaleIn(initialScale = 0.98f, animationSpec = tween((220 * motion.durationScale).toInt().coerceAtLeast(90)))) togetherWith (
                        fadeOut(tween((180 * motion.durationScale).toInt().coerceAtLeast(80))) + slideOutVertically(
                            animationSpec = tween((200 * motion.durationScale).toInt().coerceAtLeast(90)),
                            targetOffsetY = { it / 10 }
                        ) + scaleOut(targetScale = 0.97f, animationSpec = tween((180 * motion.durationScale).toInt().coerceAtLeast(80)))
                    )
                }
                // Settings / Widgets: geser horizontal
                forward -> {
                    (slideInHorizontally(
                        animationSpec = spring(stiffness = motion.springStiffness),
                        initialOffsetX = { it / 5 }
                    ) + fadeIn(tween((220 * motion.durationScale).toInt().coerceAtLeast(90)))) togetherWith (
                        slideOutHorizontally(
                            animationSpec = tween((180 * motion.durationScale).toInt().coerceAtLeast(80)),
                            targetOffsetX = { -it / 8 }
                        ) + fadeOut(tween((160 * motion.durationScale).toInt().coerceAtLeast(80)))
                    )
                }
                backward -> {
                    (slideInHorizontally(
                        animationSpec = spring(stiffness = motion.springStiffness),
                        initialOffsetX = { -it / 5 }
                    ) + fadeIn(tween((220 * motion.durationScale).toInt().coerceAtLeast(90)))) togetherWith (
                        slideOutHorizontally(
                            animationSpec = tween((180 * motion.durationScale).toInt().coerceAtLeast(80)),
                            targetOffsetX = { it / 8 }
                        ) + fadeOut(tween((160 * motion.durationScale).toInt().coerceAtLeast(80)))
                    )
                }
                else -> fadeIn(tween((200 * motion.durationScale).toInt().coerceAtLeast(90))) togetherWith fadeOut(tween((160 * motion.durationScale).toInt().coerceAtLeast(80)))
            }.using(SizeTransform(clip = false))
        },
        label = "launcher-screen"
    ) { current ->
        when (current) {
            Screen.Home -> HomeScreen(
                favoriteApps = favoriteApps,
                alphabet = alphabet,
                settings = settings,
                counts = counts,
                onLaunch = { launchApp(context, it) },
                onToggleFavorite = onToggleFavorite,
                onMoveFavorite = onMoveFavorite,
                onOpenAllApps = {
                    pendingLetter = null
                    focusSearch = false
                    screen = Screen.AllApps
                },
                onOpenLetter = { letter ->
                    pendingLetter = letter
                    focusSearch = false
                    screen = Screen.AllApps
                },
                onOpenSettings = { screen = Screen.Settings },
                onSearch = {
                    pendingLetter = null
                    focusSearch = true
                    screen = Screen.AllApps
                }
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
                onMoveFavorite = onMoveFavorite,
                onBack = { goHome() }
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
                settings = settings,
                onBack = { goHome() },
                onOpenWidgets = {
                    widgetReturnScreen = Screen.Settings
                    screen = Screen.Widgets
                }
            )
        }
    }
    }
}

internal fun launchApp(context: Context, packageName: String) {
    try {
        val launch = context.packageManager.getLaunchIntentForPackage(packageName)
        if (launch == null) {
            Toast.makeText(context, "Aplikasi tidak dapat dibuka", Toast.LENGTH_SHORT).show()
            return
        }
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(
            launch,
            ActivityOptions.makeCustomAnimation(
                context,
                com.maylove.launcher.R.anim.app_open_enter,
                com.maylove.launcher.R.anim.app_open_exit
            ).toBundle()
        )
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "Aplikasi sudah tidak tersedia", Toast.LENGTH_SHORT).show()
    } catch (_: SecurityException) {
        Toast.makeText(context, "Tidak diizinkan membuka aplikasi ini", Toast.LENGTH_SHORT).show()
    }
}
