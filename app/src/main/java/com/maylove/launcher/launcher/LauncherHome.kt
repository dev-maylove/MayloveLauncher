package com.maylove.launcher.launcher

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.format.DateFormat as AndroidDateFormat
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.maylove.launcher.apps.AppInfo
import com.maylove.launcher.apps.ListRow
import com.maylove.launcher.apps.SectionKind
import com.maylove.launcher.apps.buildRows
import com.maylove.launcher.apps.headerIndexes
import com.maylove.launcher.widgets.LauncherWidgetHost
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class Screen { Home, Widgets, Settings }

@OptIn(ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)
@Composable
fun LauncherHome(
    apps: List<AppInfo>,
    favorites: Set<String>,
    widgetIds: List<Int>,
    widgetHost: LauncherWidgetHost,
    homeSignal: Int,
    onAddWidget: (AppWidgetProviderInfo) -> Unit,
    onRemoveWidget: (Int) -> Unit,
    onToggleFavorite: (String) -> Unit
) {
    val focusManager = LocalFocusManager.current
    var query by rememberSaveable { mutableStateOf("") }
    var screen by rememberSaveable { mutableStateOf(Screen.Home) }
    var showWidgetPicker by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val rows = remember(apps, favorites, query) { buildRows(apps, favorites, query) }

    // Tombol Home ditekan saat launcher sudah terbuka: reset ke kondisi awal.
    LaunchedEffect(homeSignal) {
        if (homeSignal > 0) {
            screen = Screen.Home
            showWidgetPicker = false
            query = ""
            focusManager.clearFocus()
            listState.scrollToItem(0)
        }
    }

    // Selalu dicegat agar tombol Back tidak menutup activity Home.
    BackHandler {
        when {
            showWidgetPicker -> showWidgetPicker = false
            screen != Screen.Home -> screen = Screen.Home
            query.isNotEmpty() -> {
                query = ""
                focusManager.clearFocus()
            }
            else -> Unit
        }
    }

    when (screen) {
        Screen.Settings -> SettingsScreen(onBack = { screen = Screen.Home })

        Screen.Widgets -> {
            WidgetScreen(
                host = widgetHost,
                ids = widgetIds,
                onBack = { screen = Screen.Home },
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

        Screen.Home -> HomeContent(
            rows = rows,
            hasApps = apps.isNotEmpty(),
            query = query,
            onQueryChange = { query = it },
            listState = listState,
            onOpenWidgets = { screen = Screen.Widgets },
            onOpenSettings = { screen = Screen.Settings },
            onToggleFavorite = onToggleFavorite
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)
@Composable
private fun HomeContent(
    rows: List<ListRow>,
    hasApps: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    listState: LazyListState,
    onOpenWidgets: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleFavorite: (String) -> Unit
) {
    val context = LocalContext.current
    val keyboard = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }
    val openWidgets by rememberUpdatedState(onOpenWidgets)
    val nowMillis = rememberNowMillis()

    val locale = Locale.getDefault()
    val dateText = remember(nowMillis, locale) {
        val pattern = AndroidDateFormat.getBestDateTimePattern(locale, "EEEEdMMMM")
        SimpleDateFormat(pattern, locale).format(Date(nowMillis))
    }
    val timeText = AndroidDateFormat.getTimeFormat(context).format(Date(nowMillis))

    val indexes = remember(rows) { headerIndexes(rows) }
    val firstMatch = remember(rows) { rows.firstNotNullOfOrNull { (it as? ListRow.Item)?.app } }

    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
            .statusBarsPadding().navigationBarsPadding().imePadding()
            .padding(horizontal = 24.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(top = 20.dp)
                .pointerInput(Unit) {
                    val horizontalThreshold = 64.dp.toPx()
                    val verticalThreshold = 56.dp.toPx()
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
                                dx < -horizontalThreshold && abs(dx) > abs(dy) -> openWidgets()
                                dy > verticalThreshold && abs(dy) > abs(dx) -> {
                                    focusRequester.requestFocus()
                                    keyboard?.show()
                                }
                                else -> Unit
                            }
                        }
                    )
                },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(dateText, style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary)
                Text(timeText, fontSize = 48.sp, fontWeight = FontWeight.Light, letterSpacing = (-2).sp)
                Text("Geser kiri: widget • Geser turun: cari",
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
            }
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Default.Settings, contentDescription = "Pengaturan")
            }
        }

        Spacer(Modifier.height(22.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
            Spacer(Modifier.width(12.dp))
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.weight(1f).focusRequester(focusRequester),
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    if (query.isNotBlank()) firstMatch?.let { launchApp(context, it.packageName) }
                }),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) Text("Cari aplikasi", color = MaterialTheme.colorScheme.secondary)
                        inner()
                    }
                }
            )
            if (query.isNotEmpty()) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Hapus pencarian",
                    modifier = Modifier.size(20.dp).clickable { onQueryChange("") },
                    tint = MaterialTheme.colorScheme.secondary
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(Modifier.weight(1f).fillMaxWidth()) {
            if (rows.isEmpty()) {
                Text(
                    if (hasApps) "Tidak ada aplikasi yang cocok." else "Memuat aplikasi…",
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(vertical = 20.dp)
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 28.dp)
                ) {
                    rows.forEach { row ->
                        when (row) {
                            is ListRow.Section -> item(key = row.key) { SectionTitle(row.kind) }
                            is ListRow.Header -> stickyHeader(key = row.key) { LetterHeader(row.letter) }
                            is ListRow.Item -> item(key = row.key) {
                                AppRow(
                                    app = row.app,
                                    favorite = row.favorite,
                                    onLaunch = { launchApp(context, row.app.packageName) },
                                    onFavorite = { onToggleFavorite(row.app.packageName) }
                                )
                            }
                        }
                    }
                }
                if (query.isBlank() && indexes.isNotEmpty()) {
                    AlphabetIndex(letters = indexes.keys.toList()) { letter ->
                        indexes[letter]?.let { index -> scope.launch { listState.scrollToItem(index) } }
                    }
                }
            }
        }

        Text(
            "Ketuk: buka • Tahan atau ★: favorit",
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(vertical = 8.dp),
            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary
        )
    }
}

/** Waktu sekarang (ms) yang diperbarui setiap pergantian menit agar jam tidak membeku. */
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

@Composable
private fun SectionTitle(kind: SectionKind) {
    val title = when (kind) {
        SectionKind.Favorites -> "FAVORIT"
        SectionKind.Apps -> "APLIKASI"
        SectionKind.Results -> "HASIL PENCARIAN"
    }
    Text(
        title,
        modifier = Modifier.padding(top = 18.dp, bottom = 8.dp),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.secondary
    )
}

@Composable
private fun LetterHeader(letter: Char) {
    Text(
        letter.toString(),
        modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background)
            .padding(top = 10.dp, bottom = 4.dp),
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold
    )
}

@Composable
private fun AlphabetIndex(letters: List<Char>, onSelect: (Char) -> Unit) {
    Column(
        Modifier.fillMaxHeight().width(28.dp).padding(start = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        letters.forEach { letter ->
            Box(
                Modifier.weight(1f).fillMaxWidth().clickable { onSelect(letter) },
                contentAlignment = Alignment.Center
            ) {
                Text(letter.toString(), fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun WidgetPickerDialog(onDismiss: () -> Unit, onPick: (AppWidgetProviderInfo) -> Unit) {
    val context = LocalContext.current
    val providers = remember {
        AppWidgetManager.getInstance(context).installedProviders
            .sortedBy { it.loadLabel(context.packageManager).toString().lowercase() }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pilih widget") },
        text = {
            if (providers.isEmpty()) {
                Text("Tidak ada widget yang tersedia.")
            } else {
                LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    items(providers, key = { it.provider.flattenToString() }) { provider ->
                        Column(
                            Modifier.fillMaxWidth().clickable { onPick(provider) }.padding(vertical = 12.dp)
                        ) {
                            Text(provider.loadLabel(context.packageManager).toString(),
                                style = MaterialTheme.typography.titleMedium)
                            Text(provider.provider.packageName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary)
                        }
                        HorizontalDivider()
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Tutup") } }
    )
}

@Composable
private fun WidgetScreen(
    host: LauncherWidgetHost,
    ids: List<Int>,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onRemove: (Int) -> Unit
) {
    val context = LocalContext.current
    val manager = remember { AppWidgetManager.getInstance(context) }
    // 20dp padding layar + 12dp padding kartu di kedua sisi.
    val widthDp = LocalConfiguration.current.screenWidthDp - 64
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
            }
            Text("Widget", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            TextButton(onClick = onAdd) { Text("Tambah") }
        }
        Text("Gunakan tombol kembali untuk kembali ke daftar aplikasi.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
        Spacer(Modifier.height(12.dp))
        if (ids.isEmpty()) {
            Text("Belum ada widget. Tekan Tambah untuk memilih widget dari aplikasi yang terpasang.",
                color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(top = 20.dp))
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(ids, key = { it }) { id ->
                    // info bernilai null bila aplikasi penyedia sedang diperbarui/dihapus;
                    // widget tetap ditampilkan sebagai placeholder agar bisa dihapus manual.
                    val info = manager.getAppWidgetInfo(id)
                    Card(shape = RoundedCornerShape(20.dp)) {
                        Column(Modifier.fillMaxWidth().padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    info?.loadLabel(context.packageManager)?.toString() ?: "Widget tidak tersedia",
                                    Modifier.weight(1f), style = MaterialTheme.typography.titleSmall
                                )
                                TextButton(onClick = { onRemove(id) }) { Text("Hapus") }
                            }
                            if (info != null) {
                                val density = context.resources.displayMetrics.density
                                val minHeightDp = maxOf((info.minHeight / density).toInt(), 90)
                                AndroidView(
                                    factory = { ctx -> host.createView(ctx, id, info) },
                                    update = { view ->
                                        view.updateAppWidgetSize(Bundle(), widthDp, minHeightDp, widthDp, 420)
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 90.dp, max = 420.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppRow(app: AppInfo, favorite: Boolean, onLaunch: () -> Unit, onFavorite: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            // Tanpa onDoubleClick: handler dua-ketuk menunda setiap ketukan tunggal ~300 ms.
            .combinedClickable(
                onClick = onLaunch,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onFavorite()
                }
            )
            .padding(vertical = 10.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(38.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Text(app.label.take(1).uppercase(), fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary)
        }
        Text(app.label, Modifier.weight(1f).padding(start = 14.dp), style = MaterialTheme.typography.bodyLarge)
        IconButton(onClick = onFavorite) {
            Icon(
                if (favorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                contentDescription = if (favorite) "Hapus favorit" else "Tambah favorit",
                tint = if (favorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
            )
        }
    }
}

private fun launchApp(context: Context, packageName: String) {
    val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "Tidak dapat membuka aplikasi.", Toast.LENGTH_SHORT).show()
    } catch (e: SecurityException) {
        Toast.makeText(context, "Tidak dapat membuka aplikasi.", Toast.LENGTH_SHORT).show()
    }
}
