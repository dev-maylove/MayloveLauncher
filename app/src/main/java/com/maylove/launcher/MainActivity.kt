package com.maylove.launcher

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
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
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
    private var packageReceiverRegistered = false
    private var widgetHostListening = false

    private var allApps by mutableStateOf<List<AppInfo>>(emptyList())
    private var hidden by mutableStateOf<Set<String>>(emptySet())
    private var favorites by mutableStateOf<List<String>>(emptyList())
    private var widgetIds by mutableStateOf<List<Int>>(emptyList())
    private var homeSignal by mutableIntStateOf(0)

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            IconCache.clear()
            refreshApps()
        }
    }

    private val bindWidgetResult = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val id = pendingWidgetId
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return@registerForActivityResult
        if (result.resultCode == Activity.RESULT_OK) configureOrCommit(id) else discardPendingWidget()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Home selalu gelap: ikon system bar putih di atas wallpaper.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        pendingWidgetId = savedInstanceState?.getInt(KEY_PENDING_WIDGET, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID

        widgetHost = LauncherWidgetHost(applicationContext)
        widgetStore = WidgetStore(applicationContext)
        settings = LauncherSettings(applicationContext)
        favorites = repository.loadFavorites()
        hidden = repository.loadHidden()
        widgetIds = widgetStore.load()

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
            LauncherTheme {
                ProvideAdaptiveMotion {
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
                            repository.moveFavorite(packageName, delta)
                            favorites = repository.loadFavorites()
                        },
                        onMoveApp = { packageName, delta ->
                            repository.moveApp(packageName, delta, visibleApps.map { it.packageName })
                            allApps = repository.loadApps()
                        }
                    )
                    }
                }
            }
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) IconCache.clear()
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
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        if (!packageReceiverRegistered) {
            ContextCompat.registerReceiver(this, packageReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
            packageReceiverRegistered = true
        }
        refreshApps()
        favorites = repository.loadFavorites()
        if (!widgetHostListening) {
            runCatching { widgetHost.startListening() }
                .onSuccess { widgetHostListening = true }
        }
    }

    override fun onStop() {
        if (packageReceiverRegistered) {
            runCatching { unregisterReceiver(packageReceiver) }
            packageReceiverRegistered = false
        }
        if (widgetHostListening) {
            runCatching { widgetHost.stopListening() }
            widgetHostListening = false
        }
        refreshJob?.cancel()
        refreshJob = null
        super.onStop()
    }

    private fun refreshApps() {
        refreshJob?.cancel()
        refreshJob = lifecycleScope.launch {
            allApps = withContext(Dispatchers.Default) { repository.loadApps() }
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
            bindWidgetResult.launch(intent)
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
            // API host menangani izin untuk activity konfigurasi yang tidak diekspor.
            widgetHost.startAppWidgetConfigureActivityForResult(this, id, 0, REQUEST_CONFIGURE_WIDGET, null)
        } catch (e: Exception) {
            discardPendingWidget()
        }
    }

    @Suppress("OVERRIDE_DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQUEST_CONFIGURE_WIDGET) return
        val id = pendingWidgetId
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return
        if (resultCode == Activity.RESULT_OK) commitWidget(id) else discardPendingWidget()
    }

    private fun commitWidget(id: Int) {
        if (!widgetStore.add(id)) {
            widgetHost.removeWidget(id)
            pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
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
        widgetHost.removeWidget(id)
        widgetStore.remove(id)
        widgetIds = widgetStore.load()
    }

    private companion object {
        const val REQUEST_CONFIGURE_WIDGET = 0x4D41
        const val KEY_PENDING_WIDGET = "pending_widget_id"
    }
}
