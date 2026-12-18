package com.maylove.launcher

import com.maylove.launcher.launcher.WallpaperCache
import android.app.Activity
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.os.Bundle
import android.content.ComponentCallbacks2
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import com.maylove.launcher.ui.LocalAppLanguage
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.lifecycle.lifecycleScope
import com.maylove.launcher.apps.AppInfo
import com.maylove.launcher.apps.AppRepository
import com.maylove.launcher.launcher.IconCache
import com.maylove.launcher.launcher.ThemedIconStyle
import com.maylove.launcher.launcher.TileArt
import com.maylove.launcher.launcher.LauncherHome
import com.maylove.launcher.launcher.ProvideAdaptiveMotion
import com.maylove.launcher.settings.LauncherSettings
import com.maylove.launcher.ui.LauncherTheme
import com.maylove.launcher.widgets.LauncherWidgetHost
import com.maylove.launcher.widgets.WidgetStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private lateinit var widgetHost: LauncherWidgetHost
    private lateinit var widgetStore: WidgetStore
    private lateinit var settings: LauncherSettings
    private val repository by lazy { AppRepository(applicationContext) }

    private var pendingWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    private var refreshJob: Job? = null
    private var prunePending = false

    private var allApps by mutableStateOf<List<AppInfo>>(emptyList())
    private var hidden by mutableStateOf<Set<String>>(emptySet())
    private var favorites by mutableStateOf<List<String>>(emptyList())
    private var widgetIds by mutableStateOf<List<Int>>(emptyList())
    private var homeSignal by mutableIntStateOf(0)

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            IconCache.clear()
            val replacing = intent?.getBooleanExtra(Intent.EXTRA_REPLACING, false) == true
            // Saat update aplikasi, Android mengirim PACKAGE_REMOVED sementara.
            // Jangan hapus favorit/hidden/order sampai proses penggantian selesai.
            refreshApps(
                pruneUninstalled = shouldPruneAfterPackageBroadcast(intent?.action, replacing)
            )
        }
    }

    private val bindWidgetResult = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val id = pendingWidgetId
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return@registerForActivityResult
        if (result.resultCode == Activity.RESULT_OK) configureOrCommit(id) else discardPendingWidget()
    }

    /** Replaces deprecated onActivityResult for app-widget configure flows. */
    private val configureWidgetResult = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val id = pendingWidgetId
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return@registerForActivityResult
        if (result.resultCode == Activity.RESULT_OK) commitWidget(id) else discardPendingWidget()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Home selalu gelap: ikon system bar putih di atas wallpaper.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        pendingWidgetId = savedInstanceState?.getInt(KEY_PENDING_WIDGET, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID

        widgetHost = LauncherWidgetHost(applicationContext)
        widgetStore = WidgetStore(applicationContext)
        settings = LauncherSettings(applicationContext)
        favorites = repository.loadFavorites()
        hidden = repository.loadHidden()
        widgetIds = widgetStore.load()

        // Terdaftar selama Activity hidup: uninstall/update saat launcher di belakang tetap tertangkap.
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(this, packageReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)

        setContent {
            // Rotasi Home mengikuti pengaturan (default: terkunci potret).
            val rotate = settings.allowHomeRotation
            LaunchedEffect(rotate) {
                requestedOrientation = if (rotate) {
                    ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                } else {
                    ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                }
            }
            // Ikon tema: layer monochrome diwarnai aksen tema (Android 13+).
            LaunchedEffect(settings.themedIcons, settings.themeAccent) {
                val accent = settings.themeAccent or 0xFF000000.toInt()
                IconCache.setThemedStyle(
                    if (settings.themedIcons) ThemedIconStyle(
                        background = ColorUtils.blendARGB(0xFF0B0B12.toInt(), accent, 0.18f),
                        foreground = ColorUtils.blendARGB(accent, Color.WHITE, 0.25f)
                    ) else null
                )
            }
            val visibleApps = remember(allApps, hidden) { allApps.filter { it.packageName !in hidden } }
            val hiddenApps = remember(allApps, hidden) { allApps.filter { it.packageName in hidden } }
            CompositionLocalProvider(LocalAppLanguage provides settings.appLanguage) {
            ProvideAdaptiveMotion(settings = settings) {
            LauncherTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = ComposeColor.Transparent) {
                    LauncherHome(
                        apps = visibleApps,
                        hiddenApps = hiddenApps,
                        onHideApp = { packageName ->
                            repository.setHidden(packageName, true)
                            hidden = repository.loadHidden()
                        },
                        onUnhideApp = { packageName ->
                            repository.setHidden(packageName, false)
                            hidden = repository.loadHidden()
                        },
                        favorites = favorites,
                        widgetIds = widgetIds,
                        widgetHost = widgetHost,
                        homeSignal = homeSignal,
                        settings = settings,
                        onAddWidget = { provider -> addWidget(provider) },
                        onRemoveWidget = { id -> removeWidget(id) },
                        onToggleFavorite = { packageName ->
                            repository.toggleFavorite(packageName)
                            favorites = repository.loadFavorites()
                        },
                        onMoveFavorite = { packageName, delta ->
                            repository.moveFavorite(packageName, delta, visibleApps.mapTo(HashSet()) { it.packageName })
                            favorites = repository.loadFavorites()
                        }
                    )
                }
            }
            }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_PENDING_WIDGET, pendingWidgetId)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Tombol Home ditekan: kembali ke layar utama.
        if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME)) {
            homeSignal++
        }
    }

    override fun onStart() {
        super.onStart()
        // Device Admin can be revoked from Android Settings while the launcher is stopped.
        // Keep the stored toggle truthful so double-tap never appears configured but cannot lock.
        if (settings.quickLock && !com.maylove.launcher.system.QuickLock.isAdminActive(this)) {
            settings.updateQuickLock(false)
        }
        // Reconcile special/runtime permissions even when the user returns directly to Home
        // without reopening Productivity settings after changing Android Settings.
        if (!com.maylove.launcher.usage.UsageRepository(applicationContext).hasAccess()) {
            if (settings.usageBreaker) settings.updateUsageBreaker(false)
            if (settings.sortByUsage) settings.updateSortByUsage(false)
        }
        if (settings.calendarPreview &&
            checkSelfPermission(android.Manifest.permission.READ_CALENDAR) !=
                android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            settings.updateCalendarPreview(false)
        }
        refreshApps()
        favorites = repository.loadFavorites()
        hidden = repository.loadHidden()
        widgetIds = widgetStore.load()
        widgetHost.startListening()
    }

    override fun onStop() {
        widgetHost.stopListening()
        super.onStop()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        when {
            // Saat launcher tidak terlihat, lepaskan bitmap wallpaper besar dan artwork tile.
            // Cache ikon kecil (maks. 3 MiB) tetap dipertahankan agar kembali ke Home cepat.
            level == ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN -> {
                WallpaperCache.clear()
                TileArt.clear()
            }
            level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> {
                WallpaperCache.clear()
                IconCache.clear()
                TileArt.clear()
            }
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        WallpaperCache.clear()
        IconCache.clear()
        TileArt.clear()
    }

    override fun onDestroy() {
        refreshJob?.cancel()
        refreshJob = null
        try {
            unregisterReceiver(packageReceiver)
        } catch (_: IllegalArgumentException) {
            // Receiver belum terdaftar.
        }
        super.onDestroy()
    }

    private fun refreshApps(pruneUninstalled: Boolean = false) {
        // Refresh berikutnya boleh membatalkan job ini, tetapi permintaan prune tidak boleh hilang.
        prunePending = prunePending || pruneUninstalled
        refreshJob?.cancel()
        refreshJob = lifecycleScope.launch {
            // PackageManager query adalah binder/I/O work; jangan jalankan di main thread.
            // Jika query gagal, pertahankan daftar lama dan jangan prune data pengguna.
            val apps = runCatching {
                withContext(Dispatchers.IO) { repository.loadApps() }
            }.getOrElse { return@launch }
            if (prunePending && apps.isNotEmpty()) {
                // Daftar kosong akibat kegagalan/keadaan sementara tidak boleh menghapus
                // favorit dan aplikasi tersembunyi milik pengguna.
                val updated = withContext(Dispatchers.IO) {
                    val installedPackages = apps.mapTo(HashSet()) { it.packageName }
                    repository.pruneUninstalled(installedPackages)
                    com.maylove.launcher.apps.AppFolderStore(applicationContext)
                        .pruneUninstalled(installedPackages)
                    repository.loadFavorites() to repository.loadHidden()
                }
                prunePending = false
                favorites = updated.first
                hidden = updated.second
            }
            allApps = apps
        }
    }

    // ---- Widget: alokasi ID -> bind (izin) -> konfigurasi (opsional) -> simpan ----

    private fun addWidget(provider: AppWidgetProviderInfo) {
        discardPendingWidget()
        val id = widgetHost.allocateWidgetId()
        pendingWidgetId = id
        if (widgetHost.bindIfAllowed(this, id, provider.provider)) {
            configureOrCommit(id)
        } else {
            val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider.provider)
            }
            try {
                bindWidgetResult.launch(intent)
            } catch (_: Exception) {
                discardPendingWidget()
                Toast.makeText(this, com.maylove.launcher.ui.localizedUiText("Widget gagal disimpan. Silakan coba lagi."), Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun configureOrCommit(id: Int) {
        val info = AppWidgetManager.getInstance(this).getAppWidgetInfo(id)
        if (info == null) {
            discardPendingWidget()
            return
        }
        if (info.configure == null) {
            commitWidget(id)
            return
        }
        try {
            // Activity Result API (no deprecated onActivityResult). Host still manages
            // bind permissions; we launch the configure component directly.
            val configure = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                component = info.configure
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            }
            configureWidgetResult.launch(configure)
        } catch (_: Exception) {
            discardPendingWidget()
        }
    }

    private fun commitWidget(id: Int) {
        if (!widgetStore.add(id)) {
            widgetHost.removeWidget(id)
            pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
            Toast.makeText(this, com.maylove.launcher.ui.localizedUiText("Widget gagal disimpan. Silakan coba lagi."), Toast.LENGTH_LONG).show()
            return
        }
        widgetIds = widgetStore.load()
        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    }

    private fun discardPendingWidget() {
        val id = pendingWidgetId
        if (id != AppWidgetManager.INVALID_APPWIDGET_ID) widgetHost.removeWidget(id)
        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    }

    private fun removeWidget(id: Int) {
        if (!widgetStore.remove(id)) {
            Toast.makeText(this, com.maylove.launcher.ui.localizedUiText("Perubahan widget gagal disimpan."), Toast.LENGTH_LONG).show()
            return
        }
        widgetHost.removeWidget(id)
        widgetIds = widgetStore.load()
    }

    private companion object {
        const val KEY_PENDING_WIDGET = "pending_widget_id"
    }
}
