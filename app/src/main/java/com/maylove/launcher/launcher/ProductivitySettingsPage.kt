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

    fun setPopup(on: Boolean) {
        settings.updateNotificationPopup(on)
        com.maylove.launcher.notifications.PopupOverlayService.sync(context, on)
    }
    val overlayLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { setPopup(Settings.canDrawOverlays(context)) }

    fun openOverlayPermission() {
        if (Settings.canDrawOverlays(context)) setPopup(true)
        else runCatching {
            overlayLauncher.launch(
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
            )
        }
    }
    // Service tetap berjalan bila ditolak; izin ini hanya membuat notifikasinya terlihat.
    val postPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { openOverlayPermission() }

    fun enablePopup() {
        if (android.os.Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) postPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        else openOverlayPermission()
    }

    fun applyPendingNotificationFeature() {
        val feature = pendingNotificationFeature ?: return
        // Kosongkan dulu agar tidak diterapkan dua kali oleh observer dan ON_RESUME.
        pendingNotificationFeature = null
        when (feature) {
            "home" -> settings.updateHomeScreenNotifications(true)
            "media" -> settings.updateMediaPlayer(true)
            "summary" -> {
                settings.updateHomeScreenNotifications(true)
                settings.updateNotificationSummary(true)
            }
            "preview" -> {
                settings.updateHomeScreenNotifications(true)
                settings.updateNotificationPreview(true)
            }
            "popup" -> enablePopup()
        }
        LauncherNotificationListener.refreshFromHome()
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
                LauncherNotificationListener.ensureConnected(context.applicationContext)
                applyPendingNotificationFeature()
                notificationHelpStep = 0
            }
        }
        var notificationSettleJob: kotlinx.coroutines.Job? = null
        fun refreshNotificationAccessAfterReturn() {
            // OEM Settings apps may persist enabled_notification_listeners after
            // the launcher has already received ON_RESUME. Retry briefly rather
            // than leaving Compose with the stale "off" state.
            notificationSettleJob?.cancel()
            notificationSettleJob = scope.launch {
                val granted = NotificationAccess.settleGranted(
                    context.applicationContext,
                    attempts = 12,
                    delayMs = 300L
                )
                notificationAccessGranted = granted
                if (granted) {
                    LauncherNotificationListener.ensureConnected(context.applicationContext)
                    applyPendingNotificationFeature()
                    notificationHelpStep = 0
                }
            }
        }
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_START ||
                event == androidx.lifecycle.Lifecycle.Event.ON_RESUME
            ) {
                refreshAccessFlags()
                if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                    refreshNotificationAccessAfterReturn()
                }
            }
        }
        lifecycle.addObserver(observer)
        // Sebagian ROM menulis status izin setelah ON_RESUME (atau mengubahnya lewat jendela
        // mengambang tanpa ON_RESUME). Amati langsung setelannya agar tombol ikut berubah.
        val accessObserver = object : android.database.ContentObserver(
            android.os.Handler(android.os.Looper.getMainLooper())
        ) {
            override fun onChange(selfChange: Boolean) = refreshAccessFlags()
        }
        runCatching {
            context.contentResolver.registerContentObserver(
                Settings.Secure.getUriFor("enabled_notification_listeners"), false, accessObserver
            )
        }
        // Initial read in case the page was composed while already resumed.
        refreshAccessFlags()
        onDispose {
            lifecycle.removeObserver(observer)
            notificationSettleJob?.cancel()
            context.contentResolver.unregisterContentObserver(accessObserver)
        }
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
                // Fitur tertunda dipertahankan: observer menerapkannya bila izin terlambat terbaca.
                Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Notification Access belum diaktifkan"), Toast.LENGTH_LONG).show()
            }
            notificationHelpStep = 0
        }
        scope.launch {
            val granted = NotificationAccess.settleGranted(
                context.applicationContext,
                attempts = 12,
                delayMs = 300L
            )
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
        // Android 11+: langsung ke sakelar MaYlove, agar tidak tertukar dengan izin "Notifications".
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            val detail = Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).putExtra(
                Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
                android.content.ComponentName(context, LauncherNotificationListener::class.java).flattenToString()
            )
            if (runCatching { notificationSettingsLauncher.launch(detail) }.isSuccess) return
        }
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

                // Intro
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 18.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0x28FF9EC8), Color(0x1A8B5CF6), Color(0x18FF9EC8))
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Column {
                        Text(
                            "Cards on your Home screen",
                            color = SettingsText,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "Notifications need system access. Calendar, weather, and media are optional.",
                            color = SettingsMuted,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            modifier = Modifier.padding(top = 3.dp)
                        )
                    }
                }

                NavSectionLabel("NOTIFICATIONS")
                // Access grant — primary gate for everything below
                NavRow(
                    Icons.Outlined.Notifications,
                    "Notification Access",
                    if (notificationAccessGranted) {
                        "Granted · required for Home cards and badge dots"
                    } else {
                        "Not granted · tap to open the setup guide"
                    },
                    granted = notificationAccessGranted
                ) {
                    notificationAccessGranted = hasNotificationAccess()
                    if (requestNotificationAccess("home")) Unit
                    else openNotificationListenerSettings()
                }
                Spacer(Modifier.height(10.dp))
                NavCard {
                    ToggleRow(
                        Icons.Outlined.Notifications,
                        "Home Screen Notifications",
                        when {
                            !notificationAccessGranted ->
                                "Requires Notification Access · shows cards and app badge dots"
                            settings.homeScreenNotifications ->
                                "On · notification cards on Home and badge dots on apps"
                            else ->
                                "Off · no cards or badge dots on Home"
                        },
                        checked = settings.homeScreenNotifications && notificationAccessGranted,
                        enabled = true
                    ) { enabled ->
                        if (enabled && requestNotificationAccess("home")) {
                            settings.updateHomeScreenNotifications(false)
                        } else {
                            settings.updateHomeScreenNotifications(enabled)
                            if (!enabled) settings.updateNotificationSummary(false)
                            LauncherNotificationListener.refreshFromHome()
                        }
                    }
                    NavDivider()
                    ToggleRow(
                        Icons.Outlined.Notifications,
                        "Notification Summary",
                        when {
                            !notificationAccessGranted || !settings.homeScreenNotifications ->
                                "Needs Home Screen Notifications · total count on Home"
                            settings.notificationSummary ->
                                "On · total count; tap opens the busiest app"
                            else ->
                                "Off · no aggregate count row on Home"
                        },
                        checked = settings.notificationSummary &&
                            settings.homeScreenNotifications &&
                            notificationAccessGranted
                    ) { enabled ->
                        if (enabled && requestNotificationAccess("summary")) {
                            settings.updateNotificationSummary(false)
                        } else {
                            if (enabled) settings.updateHomeScreenNotifications(true)
                            settings.updateNotificationSummary(enabled)
                        }
                    }
                    NavDivider()
                    ToggleRow(
                        Icons.Outlined.Notifications,
                        "Notification previews",
                        when {
                            !settings.homeScreenNotifications || !notificationAccessGranted ->
                                "Needs Home Screen Notifications · title and body text"
                            settings.notificationPreview ->
                                "On · show title and message text on Home"
                            else ->
                                "Private mode · app name only, no message text"
                        },
                        checked = settings.notificationPreview &&
                            settings.homeScreenNotifications &&
                            notificationAccessGranted,
                        enabled = true
                    ) { on ->
                        if (!on || !requestNotificationAccess("preview")) {
                            if (on) settings.updateHomeScreenNotifications(true)
                            settings.updateNotificationPreview(on)
                            LauncherNotificationListener.refreshFromHome()
                        }
                    }
                    NavDivider()
                    ToggleRow(
                        Icons.Outlined.Notifications, "Notification popup",
                        "Show new notifications over any app (needs Notification Access and overlay permission)",
                        checked = settings.notificationPopup && notificationAccessGranted &&
                            Settings.canDrawOverlays(context)
                    ) { on ->
                        if (!on) setPopup(false)
                        else if (!requestNotificationAccess("popup")) enablePopup()
                    }
                }

                Spacer(Modifier.height(18.dp))
                NavSectionLabel("CALENDAR & WEATHER")
                NavCard {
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
                    NavDivider()
                    NavItem(
                        icon = Icons.Outlined.CalendarToday,
                        title = "Open Calendar",
                        subtitle = "Open the calendar app on this device",
                        onClick = { openCalendarApp() }
                    )
                    NavDivider()
                    ToggleRow(
                        Icons.Outlined.Cloud, "Weather Forecast",
                        "Home shortcut that opens a forecast in the browser (no location permission)",
                        checked = settings.weatherForecast
                    ) { settings.updateWeatherForecast(it) }
                }

                Spacer(Modifier.height(18.dp))
                NavSectionLabel("MEDIA")
                NavCard {
                    ToggleRow(
                        Icons.Outlined.PlayArrow, "Media Player",
                        if (notificationAccessGranted) {
                            "Now Playing card with play/pause controls"
                        } else {
                            "Requires Notification Access for the active session"
                        },
                        checked = settings.mediaPlayer && notificationAccessGranted
                    ) { enabled ->
                        if (enabled && requestNotificationAccess("media")) settings.updateMediaPlayer(false)
                        else settings.updateMediaPlayer(enabled)
                    }
                    NavDivider()
                    ToggleRow(
                        Icons.Outlined.MusicNote, "Music Apps",
                        "Music app shortcuts on Home when nothing is playing",
                        checked = settings.musicApps
                    ) { settings.updateMusicApps(it) }
                }
            }

            "privacy" -> {
                SubPageHeader("Permissions & privacy", sectionBack)
                NavSectionLabel("NOTIFICATIONS")
                NavRow(
                    Icons.Outlined.Notifications,
                    "Notification Access",
                    if (notificationAccessGranted) {
                        "Granted · required for Home notification cards"
                    } else {
                        "Not granted · tap to open the setup guide"
                    },
                    granted = notificationAccessGranted
                ) {
                    notificationAccessGranted = hasNotificationAccess()
                    if (requestNotificationAccess("home")) Unit
                    else openNotificationListenerSettings()
                }
                Spacer(Modifier.height(10.dp))
                NavCard {
                    ToggleRow(
                        Icons.Outlined.Notifications,
                        "Notification previews",
                        if (settings.notificationPreview) {
                            "Show title and message text on Home cards"
                        } else {
                            "Private mode · counts only, no message text"
                        },
                        checked = settings.notificationPreview,
                        onChange = {
                            settings.updateNotificationPreview(it)
                            LauncherNotificationListener.refreshFromHome()
                        }
                    )
                }
                Text(
                    "Manage Home cards and summary under Productivity → Home cards.",
                    color = SettingsMuted,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 8.dp, start = 4.dp, bottom = 4.dp)
                )

                Spacer(Modifier.height(12.dp))
                NavSectionLabel("DIGITAL WELLBEING")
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
                    onClick = onOpenHidden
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
                NavRow(Icons.Outlined.Widgets, "Manage Widgets", "Add, preview, and remove Android widgets", onClick = onOpenWidgets)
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

    val isId = settings.appLanguage == "id"
    val later = if (isId) "Nanti" else "Later"
    val privacyNote = if (isId) {
        "Perlindungan ini berasal dari Android. Izin hanya aktif jika Anda menyetujuinya."
    } else {
        "This protection comes from Android. Access is enabled only if you approve it."
    }
    val appInfoSteps = if (isId) {
        listOf(
            "Buka Info Aplikasi MaYlove Launcher.",
            "Ketuk menu ⋮, lalu pilih Izinkan setelan terbatas jika tersedia.",
            "Kembali ke sini untuk melanjutkan ke langkah 2."
        )
    } else {
        listOf(
            "Open App Info for MaYlove Launcher.",
            "Tap the ⋮ menu, then Allow restricted settings if it is shown.",
            "Come back here to continue to step 2."
        )
    }

    fun closeNotificationGuide() {
        notificationHelpStep = 0
        pendingNotificationFeature = null
    }
    fun closeUsageGuide() {
        usageHelpStep = 0
        pendingUsageFeature = null
    }

    if (notificationHelpStep == 1 || usageHelpStep == 1) {
        val forNotification = notificationHelpStep == 1
        PremiumGuideDialog(
            icon = if (forNotification) Icons.Outlined.Notifications else Icons.Outlined.Timer,
            step = 1,
            stepLabel = if (isId) "LANGKAH 1 DARI 2" else "STEP 1 OF 2",
            title = if (isId) "Izinkan setelan terbatas" else "Allow restricted settings",
            instructions = appInfoSteps,
            note = privacyNote,
            confirm = if (isId) "Buka Info Aplikasi" else "Open App Info",
            dismiss = later,
            onConfirm = {
                if (forNotification) {
                    notificationHelpStep = 0
                    openAppInfoForRestrictedSettings()
                } else {
                    usageHelpStep = 0
                    openUsageAppInfo()
                }
            },
            onDismiss = { if (forNotification) closeNotificationGuide() else closeUsageGuide() }
        )
    } else if (notificationHelpStep == 2) {
        PremiumGuideDialog(
            icon = Icons.Outlined.Notifications,
            step = 2,
            stepLabel = if (isId) "LANGKAH 2 DARI 2" else "STEP 2 OF 2",
            title = if (isId) "Akses Notifikasi" else "Notification Access",
            instructions = if (isId) {
                listOf("Di halaman yang terbuka, pilih MaYlove Launcher jika diminta.", "Aktifkan akses notifikasi, lalu setujui. Ini berbeda dari izin Notifications di Izin aplikasi.", "Kembali. Fitur yang dipilih aktif otomatis.")
            } else {
                listOf("On the screen that opens, select MaYlove Launcher if asked.", "Turn on notification access and approve. This is not the Notifications item under App permissions.", "Go back. The feature you chose turns on automatically.")
            },
            note = privacyNote,
            confirm = if (isId) "Buka Akses Notifikasi" else "Open Notification Access",
            dismiss = later,
            onConfirm = {
                notificationHelpStep = 0
                openNotificationListenerSettings()
            },
            onDismiss = { closeNotificationGuide() }
        )
    } else if (usageHelpStep == 2) {
        PremiumGuideDialog(
            icon = Icons.Outlined.Timer,
            step = 2,
            stepLabel = if (isId) "LANGKAH 2 DARI 2" else "STEP 2 OF 2",
            title = if (isId) "Akses Penggunaan" else "Usage Access",
            instructions = if (isId) {
                listOf("Pilih MaYlove Launcher.", "Aktifkan izin akses penggunaan.", "Kembali ke launcher.")
            } else {
                listOf("Select MaYlove Launcher.", "Turn on Permit usage access.", "Go back to the launcher.")
            },
            note = privacyNote,
            confirm = if (isId) "Buka Akses Penggunaan" else "Open Usage Access",
            dismiss = later,
            onConfirm = {
                usageHelpStep = 0
                openUsageSettings()
            },
            onDismiss = { closeUsageGuide() }
        )
    }
}
