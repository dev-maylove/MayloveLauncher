package com.maylove.launcher.launcher
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput

import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.maylove.launcher.R
import androidx.compose.foundation.layout.heightIn
import android.widget.Toast
import android.net.Uri
import android.content.Intent
import android.content.Context
import android.content.ActivityNotFoundException
import android.app.SearchManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import com.maylove.launcher.ui.GradientTextBrush
import com.maylove.launcher.ui.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maylove.launcher.apps.ListRow
import com.maylove.launcher.apps.SectionKind
import com.maylove.launcher.settings.LauncherSettings
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

/**
 * App drawer — Flower Petal Interface.
 * Ikon tersusun seperti kelopak bunga (semua aplikasi, favorit di ring dalam),
 * tombol bunga di bawah tengah, kelopak mekar saat disentuh, gradasi holografik.
 * Pencarian memakai daftar vertikal.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun AllAppsScreen(
    rows: List<ListRow>,
    drawerApps: List<com.maylove.launcher.apps.AppInfo>,
    hasApps: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    favorites: Set<String>,
    favoriteOrder: List<String>,
    settings: LauncherSettings,
    counts: Map<String, Int>,
    focusSearch: Boolean,
    initialLetter: Char? = null,
    listState: LazyListState,
    onLaunch: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onMoveFavorite: (String, Int) -> Unit,
    onMoveApp: (String, Int) -> Unit,
    onHide: (String) -> Unit = {},
    onBack: () -> Unit = {},
    onOpenSettings: () -> Unit = {}
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    val scope = rememberCoroutineScope()
    val searching = query.isNotBlank()
    var searchOpen by remember { mutableStateOf(false) }
    val editMode = false // App Drawer tidak lagi memakai tombol Edit.

    // Tanpa indeks alfabet: flower selalu menampilkan SEMUA aplikasi.
    // Mode pencarian tetap memakai daftar vertikal.
    val baseRows = remember(rows, searching) {
        if (searching) rows else rows.filterNot { it is ListRow.Section }
    }
    val listRows = baseRows
    val context = LocalContext.current
    val accent = Color(settings.themeAccent)
    val bgBrush = remember(settings.themeTop, settings.themeBottom, settings.themeDim) {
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

    suspend fun focusSearchField() {
        searchOpen = true
        withFrameNanos { }
        withFrameNanos { }
        try {
            focusRequester.requestFocus()
            keyboard?.show()
        } catch (_: IllegalStateException) {
            // Belum terpasang; pengguna tetap bisa mengetuk kolom pencarian.
        }
    }

    LaunchedEffect(focusSearch) {
        if (focusSearch) focusSearchField()
    }

    Box(Modifier.fillMaxSize()) {
        // Wallpaper default yang sama dengan Home untuk transisi launcher yang konsisten.
        LauncherWallpaperBackground(settings, Modifier.fillMaxSize())
        Box(
            Modifier
                .fillMaxSize()
                .background(bgBrush)
                .background(scrim)
        )
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            if (!searchOpen && !searching) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Favorit",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    // Kontrol Home dipindahkan ke App Drawer dan hanya tampil setelah bunga dibuka.
                    Box(
                        Modifier.size(44.dp).clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                            .clickable { scope.launch { focusSearchField() } },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Search, contentDescription = "Cari aplikasi", tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Box(
                        Modifier.size(44.dp).clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                            .clickable(onClick = onOpenSettings),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.Settings, contentDescription = "Pengaturan", tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                }
            }
            AnimatedVisibility(
                visible = searchOpen || searching,
                enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.96f, animationSpec = tween(200)),
                exit = fadeOut(tween(140))
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .glassPill()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Search,
                        contentDescription = null,
                        tint = Color(0xFFBFE4FF),
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(brush = GradientTextBrush, fontSize = 16.sp),
                        cursorBrush = SolidColor(Color.White),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                        modifier = Modifier.weight(1f).focusRequester(focusRequester),
                        decorationBox = { inner ->
                            Box {
                                if (query.isEmpty()) Text("Cari aplikasi...", color = Color(0xB3FFFFFF), fontSize = 16.sp)
                                inner()
                            }
                        }
                    )
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Tutup pencarian",
                        tint = Color(0xFFBFE4FF),
                        modifier = Modifier.size(22.dp).clickable {
                            onQueryChange("")
                            searchOpen = false
                            keyboard?.hide()
                        }
                    )
                }
            }

            if (!hasApps) {
                Text(
                    "Tidak ada aplikasi",
                    color = Color(0x88FFFFFF),
                    modifier = Modifier.padding(start = 44.dp, top = 24.dp)
                )
            } else if (listRows.isEmpty() && searching) {
                Column(Modifier.padding(start = 24.dp, top = 24.dp, end = 20.dp)) {
                    Text("Tidak ada hasil", color = Color(0x88FFFFFF))
                    if (settings.smartSearch) {
                        WebSearchRow(query, accent) { webSearch(context, query) }
                    }
                }
            } else {
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    if (searching) {
                        // Motif bunga tetap menjadi lapisan latar; tile aplikasi hanya hasil pencarian.
                        Box(Modifier.fillMaxSize()) {
                            LoveShapeDrawer(
                                apps = emptyList(),
                                favoritePackages = emptySet(),
                                settings = settings,
                                counts = emptyMap(),
                                onLaunch = {},
                                onToggleFavorite = {},
                                onHide = {},
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        // Mode pencarian: hanya ikon yang cocok ditampilkan sebagai grid.
                        val searchGridState = rememberLazyGridState()
                        LazyVerticalGrid(
                            state = searchGridState,
                            columns = GridCells.Adaptive(minSize = 84.dp),
                            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 88.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            listRows.forEach { row ->
                                when (row) {
                                    is ListRow.Section -> {
                                        if (row.kind == SectionKind.Results) {
                                            item(
                                                key = row.key,
                                                span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }
                                            ) {
                                                Text(
                                                    "HASIL PENCARIAN",
                                                    color = Color(0x88FFFFFF),
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    letterSpacing = 1.2.sp,
                                                    modifier = Modifier.padding(start = 6.dp, top = 12.dp, bottom = 6.dp)
                                                )
                                            }
                                        }
                                    }
                                    is ListRow.Item -> {
                                        val pkg = row.app.packageName
                                        item(key = row.key) {
                                            Box(
                                                Modifier.fillMaxWidth().padding(vertical = 15.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                FlowerAppIcon(
                                                    app = row.app,
                                                    isFavorite = pkg in favorites,
                                                    settings = settings,
                                                    notificationCount = counts[pkg] ?: 0,
                                                    size = 58.dp,
                                                    accent = accent,
                                                    allowShadow = false,
                                                    onLaunch = { onLaunch(pkg) },
                                                    onToggleFavorite = { onToggleFavorite(pkg) },
                                                    onHide = { onHide(pkg) }
                                                )
                                            }
                                        }
                                    }
                                    else -> Unit
                                }
                            }
                            if (settings.smartSearch) {
                                item(
                                    key = "web_search",
                                    span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }
                                ) {
                                    WebSearchRow(query, accent) { webSearch(context, query) }
                                }
                            }
                        }
                    } else {
                        // Favorit dipindahkan dari Home ke App Drawer.
                        // Tampilan normal hanya menampilkan aplikasi favorit; pencarian
                        // di atas tetap menampilkan semua aplikasi yang cocok.
                        val petalApps = if (editMode) drawerApps
                            else drawerApps.filter { it.packageName in favorites }
                        if (editMode) {
                            val gridState = rememberLazyGridState()
                            var draggedPackage by remember { mutableStateOf<String?>(null) }
                            var dragPointer by remember { mutableStateOf(Offset.Zero) }
                            val latestApps by rememberUpdatedState(petalApps)
                            val latestMoveApp by rememberUpdatedState(onMoveApp)
                            LazyVerticalGrid(
                                state = gridState,
                                columns = GridCells.Adaptive(minSize = 104.dp),
                                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 90.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                item(key = "drag_hint", span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                                    Text(
                                        "Tekan lama ikon, lalu seret untuk mengatur posisi",
                                        color = Color(0x99FFFFFF), fontSize = 11.sp,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                    )
                                }
                                gridItems(petalApps, key = { app -> app.packageName }) { app ->
                                    val isDragging = draggedPackage == app.packageName
                                    Column(
                                        Modifier
                                            .padding(5.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(if (isDragging) accent.copy(alpha = 0.30f) else Color(0x22FFFFFF))
                                            .zIndex(if (isDragging) 1f else 0f)
                                            .graphicsLayer {
                                                if (isDragging) {
                                                    val item = gridState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == app.packageName }
                                                    if (item != null) {
                                                        translationX = dragPointer.x - (item.offset.x + item.size.width / 2f)
                                                        translationY = dragPointer.y - (item.offset.y + item.size.height / 2f)
                                                    }
                                                    scaleX = 1.06f
                                                    scaleY = 1.06f
                                                    shadowElevation = 18.dp.toPx()
                                                } else {
                                                    translationX = 0f
                                                    translationY = 0f
                                                    scaleX = 1f
                                                    scaleY = 1f
                                                    shadowElevation = 0f
                                                }
                                            }
                                            .pointerInput(app.packageName) {
                                                detectDragGesturesAfterLongPress(
                                                    onDragStart = { _ ->
                                                        draggedPackage = app.packageName
                                                        val item = gridState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == app.packageName }
                                                        dragPointer = if (item != null) Offset(
                                                            item.offset.x + item.size.width / 2f,
                                                            item.offset.y + item.size.height / 2f
                                                        ) else Offset.Zero
                                                    },
                                                    onDrag = { change, amount ->
                                                        change.consume()
                                                        dragPointer += amount
                                                        val target = gridState.layoutInfo.visibleItemsInfo.firstOrNull { info ->
                                                            dragPointer.x >= info.offset.x && dragPointer.x <= info.offset.x + info.size.width &&
                                                                dragPointer.y >= info.offset.y && dragPointer.y <= info.offset.y + info.size.height
                                                        }
                                                        val from = latestApps.indexOfFirst { it.packageName == app.packageName }
                                                        val to = target?.let { info -> latestApps.indexOfFirst { it.packageName == info.key } } ?: -1
                                                        if (from >= 0 && to >= 0 && from != to) {
                                                            latestMoveApp(app.packageName, to - from)
                                                        }
                                                    },
                                                    onDragEnd = {
                                                        draggedPackage = null
                                                        dragPointer = Offset.Zero
                                                    },
                                                    onDragCancel = {
                                                        draggedPackage = null
                                                        dragPointer = Offset.Zero
                                                    }
                                                )
                                            }
                                            .padding(8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        AppEntry(
                                            app = app,
                                            isFavorite = app.packageName in favorites,
                                            settings = settings,
                                            notificationCount = counts[app.packageName] ?: 0,
                                            large = false,
                                            onLaunch = { if (!editMode) onLaunch(app.packageName) },
                                            onToggleFavorite = { onToggleFavorite(app.packageName) },
                                            onMove = { delta -> onMoveFavorite(app.packageName, delta) },
                                            onHide = { onHide(app.packageName) },
                                            showLabel = true,
                                            forceShowIcon = true,
                                            enableContextMenu = !editMode
                                        )
                                    }
                                }
                            }
                        } else {
                        // Tampilan awal: pertahankan tombol kelopak dan garis kipas,
                        // tetapi jangan tampilkan tile aplikasi sebelum pencarian.
                        LoveShapeDrawer(
                            apps = petalApps,
                            favoritePackages = favorites,
                            favoriteOrder = favoriteOrder,
                            settings = settings,
                            counts = counts,
                            onLaunch = onLaunch,
                            onToggleFavorite = onToggleFavorite,
                            onHide = onHide,
                            onMoveFavorite = onMoveFavorite,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (petalApps.isEmpty()) {
                            // Petunjuk saat belum ada favorit: satu-satunya cara menambah favorit adalah lewat pencarian.
                            Text(
                                "Belum ada favorit.\nCari aplikasi, tekan lama ikonnya, lalu pilih “Tambah ke favorit”.",
                                color = Color(0xB3FFFFFF),
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(start = 32.dp, end = 32.dp, top = 72.dp)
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
private fun WebSearchRow(query: String, accent: Color, onClick: () -> Unit) {
    Text(
        text = "Cari \u201c${query.trim()}\u201d di web",
        color = accent,
        fontSize = 15.sp,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(top = 14.dp)
    )
}

/** Membuka pencarian web di peramban/aplikasi pencarian pilihan pengguna. */
internal fun webSearch(context: Context, query: String) {
    val q = query.trim()
    if (q.isEmpty()) return
    val search = Intent(Intent.ACTION_WEB_SEARCH)
        .putExtra(SearchManager.QUERY, q)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(search)
    } catch (_: ActivityNotFoundException) {
        try {
            val view = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=" + Uri.encode(q)))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(view)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "Tidak ada peramban untuk mencari", Toast.LENGTH_SHORT).show()
        }
    }
}
