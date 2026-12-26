package com.maylove.launcher.launcher

import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import com.maylove.launcher.settings.toShareText
import com.maylove.launcher.settings.parseShareText
import com.maylove.launcher.settings.ThemeSpec
import com.maylove.launcher.settings.ReadyThemes
import com.maylove.launcher.settings.DEFAULT_TOP
import com.maylove.launcher.settings.DEFAULT_DIM
import com.maylove.launcher.settings.DEFAULT_BOTTOM
import com.maylove.launcher.settings.AccentChoices
import com.maylove.launcher.usage.UsageRepository
import com.maylove.launcher.system.QuickLock
import com.maylove.launcher.backup.BackupManager
import com.maylove.launcher.apps.AppInfo
import androidx.compose.ui.graphics.toArgb
import androidx.compose.runtime.rememberCoroutineScope
import androidx.core.content.ContextCompat
import androidx.core.app.NotificationManagerCompat
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import android.content.pm.PackageManager
import android.Manifest
import android.content.Intent
import android.net.Uri
import android.content.ComponentName
import android.app.WallpaperManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material3.Icon
import android.graphics.BitmapFactory
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.material3.TextButton
import androidx.compose.material3.Slider
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import com.maylove.launcher.ui.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maylove.launcher.BuildConfig
import com.maylove.launcher.settings.LauncherSettings
import com.maylove.launcher.ui.LegalDocuments
import com.maylove.launcher.notifications.LauncherNotificationListener
import com.maylove.launcher.notifications.NotificationAccess
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun ProductivityPage(
    settings: LauncherSettings,
    hiddenCount: Int,
    onBack: () -> Unit,
    onOpenWidgets: () -> Unit,
    onOpenHidden: () -> Unit
) {
    val context = LocalContext.current

    val calendarPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) settings.updateCalendarPreview(true)
        else Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Izin kalender diperlukan untuk menampilkan agenda"), Toast.LENGTH_SHORT).show()
    }
    val lockAdmin = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (QuickLock.isAdminActive(context)) settings.updateQuickLock(true)
        else Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Izin admin tidak diberikan, Quick Lock tidak aktif"), Toast.LENGTH_SHORT).show()
    }

    // Notification Listener is special access, not a runtime permission. Android may
    // block it as a restricted setting for sideloaded apps. Guide the user through
    // App Info first, then the system Notification Access screen; never bypass either gate.
    fun hasNotificationAccess(): Boolean = NotificationAccess.isGranted(context)

    var notificationAccessGranted by remember { mutableStateOf(hasNotificationAccess()) }
    var notificationHelpStep by rememberSaveable { mutableStateOf(0) } // 0=closed, 1=App Info, 2=Notification Access
    var pendingNotificationFeature by rememberSaveable { mutableStateOf<String?>(null) }

    // Usage Stats is a special app-op. On newer Android releases, sideloaded apps
    // may need Restricted Settings enabled from App Info before the switch is usable.
    var usageAccessGranted by remember { mutableStateOf(UsageRepository(context).hasAccess()) }
    var usageHelpStep by rememberSaveable { mutableStateOf(0) } // 0=closed, 1=App Info, 2=Usage Access
    var pendingUsageFeature by rememberSaveable { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun applyPendingUsageFeature() {
        when (pendingUsageFeature) {
            "breaker" -> settings.updateUsageBreaker(true)
            "suggest" -> settings.updateSuggestOftenUsed(true)
            "sort" -> settings.updateSortByUsage(true)
        }
        pendingUsageFeature = null
    }

    fun applyPendingNotificationFeature() {
        when (pendingNotificationFeature) {
            "home" -> settings.updateHomeScreenNotifications(true)
            "media" -> settings.updateMediaPlayer(true)
            "summary" -> {
                settings.updateHomeScreenNotifications(true)
                settings.updateNotificationSummary(true)
            }
        }
        pendingNotificationFeature = null
    }

    // Segarkan status bila akses diubah dari luar, lalu kembali ke halaman ini.
    // ON_START + ON_RESUME covers OEM Settings that pause rather than stop this activity.
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    androidx.compose.runtime.DisposableEffect(lifecycle) {
        fun refreshAccessFlags() {
            notificationAccessGranted = hasNotificationAccess()
            usageAccessGranted = UsageRepository(context).hasAccess()
            // Device Admin may be revoked externally while this settings page is open.
            if (settings.quickLock && !QuickLock.isAdminActive(context)) {
                settings.updateQuickLock(false)
            }
            val calendarGranted = ContextCompat.checkSelfPermission(
                context, Manifest.permission.READ_CALENDAR
            ) == PackageManager.PERMISSION_GRANTED
            if (settings.calendarPreview && !calendarGranted) {
                settings.updateCalendarPreview(false)
            }
            if (!usageAccessGranted) {
                if (settings.usageBreaker) settings.updateUsageBreaker(false)
                // Usage-based sorting has no meaningful fallback; never leave a dead toggle enabled.
                if (settings.sortByUsage) settings.updateSortByUsage(false)
            } else if (pendingUsageFeature != null) {
                // Returning from Android's special-access screen can trigger ON_RESUME before
                // the Activity Result callback on some OEMs. Apply the requested feature once.
                applyPendingUsageFeature()
                usageHelpStep = 0
            }
            // Notification Summary uses the same Home notification-count feed.
            // Reconcile legacy/inconsistent preferences rather than showing an enabled dead feature.
            if (settings.notificationSummary && !settings.homeScreenNotifications) {
                settings.updateNotificationSummary(false)
            }
            if (notificationAccessGranted) {
                applyPendingNotificationFeature()
                notificationHelpStep = 0
            }
        }
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_START ||
                event == androidx.lifecycle.Lifecycle.Event.ON_RESUME
            ) {
                refreshAccessFlags()
            }
        }
        lifecycle.addObserver(observer)
        // Initial read in case the page was composed while already resumed.
        refreshAccessFlags()
        onDispose { lifecycle.removeObserver(observer) }
    }

    val appInfoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        notificationAccessGranted = hasNotificationAccess()
        if (notificationAccessGranted) {
            applyPendingNotificationFeature()
            notificationHelpStep = 0
        } else {
            // Returning from App Info means the user can now continue to the
            // Notification Access screen (and enable Restricted Settings if shown).
            notificationHelpStep = 2
        }
    }
    val notificationSettingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        // Some OEMs write the enabled_notification_listeners setting a moment after the Settings UI closes.
        fun settle(granted: Boolean) {
            notificationAccessGranted = granted
            if (granted) {
                applyPendingNotificationFeature()
                Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Notification Access aktif"), Toast.LENGTH_SHORT).show()
            } else {
                pendingNotificationFeature = null
                Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Notification Access belum diaktifkan"), Toast.LENGTH_LONG).show()
            }
            notificationHelpStep = 0
        }
        scope.launch {
            val granted = NotificationAccess.settleGranted(context.applicationContext)
            settle(granted)
        }
    }

    fun requestNotificationAccess(feature: String? = null): Boolean {
        notificationAccessGranted = hasNotificationAccess()
        if (notificationAccessGranted) return false
        pendingNotificationFeature = feature
        // Restricted Settings confirmation was introduced in Android 13.
        // Older Android versions should go straight to Notification Access.
        notificationHelpStep = if (android.os.Build.VERSION.SDK_INT >= 33) 1 else 2
        return true
    }

    fun openAppInfoForRestrictedSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
        }
        try {
            appInfoLauncher.launch(intent)
        } catch (_: Exception) {
            Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Tidak dapat membuka Info Aplikasi"), Toast.LENGTH_LONG).show()
        }
    }

    fun openNotificationListenerSettings() {
        try {
            notificationSettingsLauncher.launch(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        } catch (_: Exception) {
            Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Pengaturan akses notifikasi tidak tersedia di perangkat ini"), Toast.LENGTH_LONG).show()
        }
    }

    val usageAppInfoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        usageAccessGranted = UsageRepository(context).hasAccess()
        if (!usageAccessGranted) usageHelpStep = 2
        else {
            applyPendingUsageFeature()
            usageHelpStep = 0
        }
    }
    val usageSettingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        usageAccessGranted = UsageRepository(context).hasAccess()
        usageHelpStep = 0
        if (usageAccessGranted) {
            applyPendingUsageFeature()
        } else {
            pendingUsageFeature = null
        }
        Toast.makeText(
            context,
            com.maylove.launcher.ui.localizedUiText(
                if (usageAccessGranted) "Usage access aktif" else "Usage access belum diaktifkan"
            ),
            Toast.LENGTH_SHORT
        ).show()
    }

    fun needUsageAccess(feature: String): Boolean {
        usageAccessGranted = UsageRepository(context).hasAccess()
        if (!usageAccessGranted) {
            pendingUsageFeature = feature
            // Android 10–12 do not expose the Android 13+ Restricted Settings gate.
            usageHelpStep = if (android.os.Build.VERSION.SDK_INT >= 33) 1 else 2
        }
        return !usageAccessGranted
    }

    fun openUsageAppInfo() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
        }
        runCatching { usageAppInfoLauncher.launch(intent) }.onFailure {
            pendingUsageFeature = null
            usageHelpStep = 0
            Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Tidak dapat membuka Info Aplikasi"), Toast.LENGTH_LONG).show()
        }
    }

    fun openUsageSettings() {
        runCatching { usageSettingsLauncher.launch(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }.onFailure {
            pendingUsageFeature = null
            usageHelpStep = 0
            Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Pengaturan Usage access tidak tersedia"), Toast.LENGTH_LONG).show()
        }
    }

    fun openCalendarApp() {
        try {
            context.startActivity(
                Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (_: Exception) {
            Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Tidak ada aplikasi kalender yang tersedia"), Toast.LENGTH_SHORT).show()
        }
    }

    // Hub + sub-pages live in one composable so notification/usage permission state is shared.
    var section by rememberSaveable { mutableStateOf("hub") }
    val sectionBack: () -> Unit = { section = "hub" }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp)
            .padding(bottom = 28.dp)
    ) {
        when (section) {
            "hub" -> {
                SubPageHeader("Productivity", onBack)
                Text(
                    "Home cards, permissions, and organization",
                    color = SettingsMuted,
                    fontSize = 13.sp,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(bottom = 20.dp)
                )
                NavCard {
                    NavItem(
                        icon = Icons.Outlined.Home,
                        title = "Home cards",
                        subtitle = "Notifications, calendar, weather, and media",
                        onClick = { section = "home" }
                    )
                    NavDivider()
                    NavItem(
                        icon = Icons.Outlined.Notifications,
                        title = "Permissions & privacy",
                        subtitle = "Access grants, previews, and wellbeing",
                        onClick = { section = "privacy" }
                    )
                    NavDivider()
                    NavItem(
                        icon = Icons.Outlined.Apps,
                        title = "Organization & search",
                        subtitle = "Hidden apps, suggestions, and smart search",
                        onClick = { section = "organize" }
                    )
                    NavDivider()
                    NavItem(
                        icon = Icons.Outlined.Lock,
                        title = "Gestures & extras",
                        subtitle = "Shortcuts, widgets, battery, and haptics",
                        onClick = { section = "gestures" }
                    )
                }
            }

            "home" -> {
                SubPageHeader("Home cards", sectionBack)
                SectionHeader("Notifications")
                NavRow(
                    Icons.Outlined.Notifications,
                    "Notification Access",
                    if (notificationAccessGranted) "Granted · system access is on" else "Not granted · tap for setup guide"
                ) {
                    notificationAccessGranted = hasNotificationAccess()
                    if (requestNotificationAccess()) Unit
                    else openNotificationListenerSettings()
                }
                ToggleRow(
                    Icons.Outlined.Notifications, "Home Screen Notifications",
                    "Badge dots on apps with notifications (requires Notification Access)",
                    checked = settings.homeScreenNotifications && notificationAccessGranted
                ) { enabled ->
                    if (enabled && requestNotificationAccess("home")) {
                        settings.updateHomeScreenNotifications(false)
                    } else {
                        settings.updateHomeScreenNotifications(enabled)
                        if (!enabled) settings.updateNotificationSummary(false)
                    }
                }
                ToggleRow(
                    Icons.Outlined.Notifications, "Notification Summary",
                    "Show total counts on Home; tap to open the busiest app",
                    checked = settings.notificationSummary && settings.homeScreenNotifications && notificationAccessGranted
                ) { enabled ->
                    if (enabled && requestNotificationAccess("summary")) {
                        settings.updateNotificationSummary(false)
                    } else {
                        if (enabled) settings.updateHomeScreenNotifications(true)
                        settings.updateNotificationSummary(enabled)
                    }
                }
                ToggleRow(
                    Icons.Outlined.Notifications,
                    "Show notification previews",
                    if (settings.notificationPreview) {
                        "Show title and body text on Home"
                    } else {
                        "Private mode: counts only, no message text"
                    },
                    checked = settings.notificationPreview,
                    onChange = {
                        settings.updateNotificationPreview(it)
                        LauncherNotificationListener.refreshFromHome()
                    }
                )

                SectionHeader("Calendar & weather")
                ToggleRow(
                    Icons.Outlined.CalendarToday, "Calendar Preview",
                    "Next calendar event under the clock",
                    checked = settings.calendarPreview
                ) { on ->
                    if (!on) settings.updateCalendarPreview(false)
                    else if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED) {
                        settings.updateCalendarPreview(true)
                    } else calendarPermission.launch(Manifest.permission.READ_CALENDAR)
                }
                NavRow(Icons.Outlined.CalendarToday, "Open Calendar", "Open the calendar app on this device") { openCalendarApp() }
                ToggleRow(
                    Icons.Outlined.Cloud, "Weather Forecast",
                    "Home shortcut that opens a weather forecast in the browser (no location permission)",
                    checked = settings.weatherForecast
                ) { settings.updateWeatherForecast(it) }

                SectionHeader("Media")
                ToggleRow(
                    Icons.Outlined.PlayArrow, "Media Player",
                    "Now Playing card with play/pause (requires Notification Access)",
                    checked = settings.mediaPlayer && notificationAccessGranted
                ) { enabled ->
                    if (enabled && requestNotificationAccess("media")) settings.updateMediaPlayer(false)
                    else settings.updateMediaPlayer(enabled)
                }
                ToggleRow(
                    Icons.Outlined.MusicNote, "Music Apps",
                    "Music app shortcuts on Home when nothing is playing",
                    checked = settings.musicApps
                ) { settings.updateMusicApps(it) }
            }

            "privacy" -> {
                SubPageHeader("Permissions & privacy", sectionBack)
                SectionHeader("Notification Access")
                NavRow(
                    Icons.Outlined.Notifications,
                    "Notification Access",
                    if (notificationAccessGranted) "Granted · system access is on" else "Not granted · tap for setup guide"
                ) {
                    notificationAccessGranted = hasNotificationAccess()
                    if (requestNotificationAccess()) Unit
                    else openNotificationListenerSettings()
                }
                ToggleRow(
                    Icons.Outlined.Notifications,
                    "Show notification previews",
                    if (settings.notificationPreview) {
                        "Show title and body text on Home"
                    } else {
                        "Private mode: counts only, no message text"
                    },
                    checked = settings.notificationPreview,
                    onChange = {
                        settings.updateNotificationPreview(it)
                        LauncherNotificationListener.refreshFromHome()
                    }
                )

                SectionHeader("Digital Wellbeing")
                ToggleRow(
                    Icons.Outlined.Timer, "Usage Breaker",
                    "Rest reminder after about 2 hours of app use today (requires Usage access)",
                    checked = settings.usageBreaker
                ) { enabled ->
                    if (enabled) {
                        if (!needUsageAccess("breaker")) settings.updateUsageBreaker(true)
                    } else {
                        pendingUsageFeature = null
                        settings.updateUsageBreaker(false)
                    }
                }
            }

            "organize" -> {
                SubPageHeader("Organization & search", sectionBack)
                SectionHeader("App Organization")
                NavRow(
                    Icons.Outlined.VisibilityOff, "Hide Apps",
                    if (hiddenCount == 0) "Hide apps from Home and All Apps" else "$hiddenCount apps hidden",
                    onOpenHidden
                )
                ToggleRow(
                    Icons.Outlined.StarOutline, "Suggest Often-Used Apps",
                    "Show up to 3 frequent apps; Usage access improves ranking",
                    checked = settings.suggestOftenUsed
                ) { enabled ->
                    settings.updateSuggestOftenUsed(enabled)
                }
                ToggleRow(
                    Icons.Outlined.Timer, "Sort App List by Usage",
                    "Within each letter, most-used apps appear first (requires Usage access)",
                    checked = settings.sortByUsage
                ) { enabled ->
                    if (enabled) {
                        if (!needUsageAccess("sort")) settings.updateSortByUsage(true)
                    } else {
                        pendingUsageFeature = null
                        settings.updateSortByUsage(false)
                    }
                }

                SectionHeader("Smart Search")
                ToggleRow(
                    Icons.Outlined.Search, "Smart Search",
                    "Show “Search the web” in app search results",
                    checked = settings.smartSearch
                ) { settings.updateSmartSearch(it) }
            }

            "gestures" -> {
                SubPageHeader("Gestures & extras", sectionBack)
                SectionHeader("Shortcuts & Gestures")
                ToggleRow(
                    Icons.Outlined.Apps, "MaYlove Button",
                    "Floating Home button that opens All Apps",
                    checked = settings.mayloveButton
                ) { settings.updateMayloveButton(it) }
                ToggleRow(
                    Icons.Outlined.Lock, "Quick Lock",
                    "Double-tap Home to lock the screen (requires device admin)",
                    checked = settings.quickLock
                ) { on ->
                    if (!on) {
                        settings.updateQuickLock(false)
                        QuickLock.removeAdmin(context)
                    } else if (QuickLock.isAdminActive(context)) {
                        settings.updateQuickLock(true)
                    } else {
                        lockAdmin.launch(QuickLock.requestAdminIntent(context))
                    }
                }

                SectionHeader("Home extras")
                NavRow(Icons.Outlined.Widgets, "Manage Widgets", "Add, preview, and remove Android widgets", onOpenWidgets)
                ToggleRow(
                    Icons.Outlined.BatteryStd, "Show Battery Percentage",
                    "Show battery percent next to the date",
                    checked = settings.showBatteryPercent
                ) { settings.updateShowBatteryPercent(it) }
                ToggleRow(
                    Icons.Outlined.ScreenRotation, "Allow Home Screen Rotation",
                    "When off, Home stays locked in portrait",
                    checked = settings.allowHomeRotation
                ) { settings.updateAllowHomeRotation(it) }
                ToggleRow(
                    Icons.Outlined.Vibration, "Allow Haptic Feedback",
                    "Light vibration when selecting letters and launching apps",
                    checked = settings.allowHaptic
                ) { settings.updateAllowHaptic(it) }
            }
        }
        Spacer(Modifier.height(16.dp))
    }

    if (notificationHelpStep == 1) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = {
                notificationHelpStep = 0
                pendingNotificationFeature = null
            },
            containerColor = SettingsCard,
            title = { Text("Langkah 1 dari 2 · Info Aplikasi", color = SettingsText) },
            text = {
                Text(
                    "Android dapat membatasi Notification Access untuk aplikasi yang dipasang dari luar toko aplikasi. " +
                        "Buka Info Aplikasi MaYlove Launcher. Jika menu ⋮ menampilkan Allow restricted settings, pilih menu tersebut. " +
                        "Setelah kembali ke launcher, lanjutkan ke langkah kedua. Perlindungan Android ini tidak dapat dilewati oleh aplikasi.",
                    color = SettingsMuted,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    notificationHelpStep = 0
                    openAppInfoForRestrictedSettings()
                }) { Text("Buka Info Aplikasi", color = SettingsAccent) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = {
                    notificationHelpStep = 0
                    pendingNotificationFeature = null
                }) { Text("Nanti", color = SettingsMuted) }
            }
        )
    }

    if (usageHelpStep == 1) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = {
                usageHelpStep = 0
                pendingUsageFeature = null
            },
            containerColor = SettingsCard,
            title = { Text("Langkah 1 dari 2 · Izinkan Pengaturan", color = SettingsText) },
            text = {
                Text(
                    "Pada Android versi baru, akses Usage access dapat diblokir sebagai Restricted Setting untuk aplikasi yang dipasang dari luar toko aplikasi. Buka Info Aplikasi MaYlove Launcher, ketuk menu ⋮, lalu pilih Allow restricted settings jika tersedia. Setelah kembali, lanjutkan ke langkah kedua. Jangan aktifkan izin ini jika Anda tidak mempercayai sumber APK.",
                    color = SettingsMuted, fontSize = 14.sp
                )
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    usageHelpStep = 0
                    openUsageAppInfo()
                }) { Text("Buka Info Aplikasi", color = SettingsAccent) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = {
                    usageHelpStep = 0
                    pendingUsageFeature = null
                }) {
                    Text("Nanti", color = SettingsMuted)
                }
            }
        )
    }

    if (usageHelpStep == 2) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = {
                usageHelpStep = 0
                pendingUsageFeature = null
            },
            containerColor = SettingsCard,
            title = { Text("Langkah 2 dari 2 · Usage Access", color = SettingsText) },
            text = {
                Text(
                    "Di halaman Usage access, pilih MaYlove Launcher lalu aktifkan Permit usage access. Kembali ke launcher; status izin akan diperiksa ulang otomatis. Android tetap meminta persetujuan Anda dan aplikasi tidak dapat mengaktifkannya sendiri.",
                    color = SettingsMuted, fontSize = 14.sp
                )
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    usageHelpStep = 0
                    openUsageSettings()
                }) { Text("Buka Usage Access", color = SettingsAccent) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = {
                    usageHelpStep = 0
                    pendingUsageFeature = null
                }) {
                    Text("Nanti", color = SettingsMuted)
                }
            }
        )
    }

    if (notificationHelpStep == 2) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = {
                notificationHelpStep = 0
                pendingNotificationFeature = null
            },
            containerColor = SettingsCard,
            title = { Text("Langkah 2 dari 2 · Akses Notifikasi", color = SettingsText) },
            text = {
                Text(
                    "Sekarang buka Notification Access, lalu aktifkan MaYlove Launcher dan setujui konfirmasi Android. " +
                        "Fitur yang tadi dipilih akan diaktifkan otomatis setelah akses terdeteksi. Jika belum aktif, periksa kembali pengaturan ini.",
                    color = SettingsMuted,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    notificationHelpStep = 0
                    openNotificationListenerSettings()
                }) { Text("Buka Akses Notifikasi", color = SettingsAccent) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = {
                    notificationHelpStep = 0
                    pendingNotificationFeature = null
                }) { Text("Nanti", color = SettingsMuted) }
            }
        )
    }

}
