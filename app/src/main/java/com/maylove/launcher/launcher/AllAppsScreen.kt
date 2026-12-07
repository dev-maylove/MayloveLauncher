package com.maylove.launcher.launcher

import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.heightIn
import android.widget.Toast
import android.net.Uri
import android.content.Intent
import android.content.Context
import android.content.ActivityNotFoundException
import android.app.SearchManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maylove.launcher.apps.ListRow
import com.maylove.launcher.apps.SectionKind
import com.maylove.launcher.settings.LauncherSettings
import kotlinx.coroutines.launch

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
    recentApps: List<com.maylove.launcher.apps.AppInfo> = emptyList(),
    hasApps: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    favorites: Set<String>,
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
    var editMode by remember { mutableStateOf(false) }

    // Pencarian mempertahankan hasil vertikal; tampilan utama memakai Recent + A-Z.
    val baseRows = remember(rows, searching) {
        if (searching) rows else rows.filterNot { it is ListRow.Section }
    }
    val listRows = baseRows
    // UsageRepository mengembalikan paling baru lebih dahulu; tampilkan paling baru di bawah.
    val recentAppsOldestFirst = remember(recentApps) { recentApps.asReversed() }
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

    Box(
        Modifier
            .fillMaxSize()
            .background(bgBrush)
            .background(scrim)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(Modifier.fillMaxSize()) {
            if (!searching) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (editMode) "Atur posisi aplikasi · Selesai" else "Semua aplikasi",
                        color = if (editMode) accent else Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .weight(1f)
                            .then(if (editMode) Modifier.clickable { editMode = false } else Modifier)
                    )
                }
            }
            AnimatedVisibility(
                visible = searchOpen || searching,
                enter = fadeIn(tween(160)) + scaleIn(initialScale = 0.96f, animationSpec = tween(180)),
                exit = fadeOut(tween(120))
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .padding(start = 28.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0x33FFFFFF))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Search,
                        contentDescription = null,
                        tint = Color(0xAAFFFFFF),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(color = Color.White, fontSize = 16.sp),
                        cursorBrush = SolidColor(Color.White),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(focusRequester),
                        decorationBox = { inner ->
                            Box {
                                if (query.isEmpty()) {
                                    Text("Cari aplikasi", color = Color(0x77FFFFFF), fontSize = 16.sp)
                                }
                                inner()
                            }
                        }
                    )
                    if (query.isNotEmpty() || searchOpen) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Tutup",
                            tint = Color(0xAAFFFFFF),
                            modifier = Modifier
                                .size(20.dp)
                                .clickable {
                                    onQueryChange("")
                                    searchOpen = false
                                    keyboard?.hide()
                                }
                        )
                    }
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
                        // Mode pencarian: daftar vertikal agar hasil mudah dibaca.
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(
                                start = 20.dp,
                                end = 20.dp,
                                top = 4.dp,
                                bottom = 88.dp
                            ),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(listRows, key = { it.key }) { row ->
                                when (row) {
                                    is ListRow.Section -> {
                                        if (row.kind == SectionKind.Results) {
                                            Text(
                                                "HASIL PENCARIAN",
                                                color = Color(0x88FFFFFF),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                letterSpacing = 1.2.sp,
                                                modifier = Modifier.padding(top = 12.dp, bottom = 6.dp)
                                            )
                                        }
                                    }
                                    is ListRow.Item -> {
                                        val pkg = row.app.packageName
                                        AppEntry(
                                            app = row.app,
                                            isFavorite = pkg in favorites,
                                            settings = settings,
                                            notificationCount = counts[pkg] ?: 0,
                                            large = false,
                                            onLaunch = { onLaunch(pkg) },
                                            onToggleFavorite = { onToggleFavorite(pkg) },
                                            onMove = { delta -> onMoveFavorite(pkg, delta) },
                                            onHide = { onHide(pkg) },
                                            showLabel = true
                                        )
                                    }
                                    else -> Unit
                                }
                            }
                            if (settings.smartSearch) {
                                item(key = "web_search") {
                                    WebSearchRow(query, accent) { webSearch(context, query) }
                                }
                            }
                        }
                    } else {
                        val petalApps = drawerApps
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
                                gridItems(petalApps, key = { it.packageName }) { app ->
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
                                            enableContextMenu = !editMode,
                                            iconSizeOverride = 44.dp
                                        )
                                    }
                                }
                            }
                        } else {
                            val alphabeticalRows = remember(rows) {
                                rows.filter { it is ListRow.Header || it is ListRow.Item }
                                    .sortedWith(compareBy<ListRow> {
                                        when (it) {
                                            is ListRow.Header -> it.letter.toString().lowercase()
                                            is ListRow.Item -> it.app.label.trim().lowercase()
                                            else -> ""
                                        }
                                    })
                            }
                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 96.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                if (recentApps.isNotEmpty()) {
                                    item(key = "recent_header") {
                                        Text(
                                            "RECENT",
                                            color = accent,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.4.sp,
                                            modifier = Modifier.padding(start = 2.dp, top = 8.dp, bottom = 8.dp)
                                        )
                                    }
                                    item(key = "recent_apps") {
                                        LazyRow(
                                            contentPadding = PaddingValues(end = 8.dp),
                                            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)
                                        ) {
                                            items(recentAppsOldestFirst, key = { "recent_${it.packageName}" }) { app ->
                                                Column(
                                                    Modifier.width(142.dp)
                                                        .clip(RoundedCornerShape(16.dp))
                                                        .background(Color(0x22FFFFFF))
                                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                                ) {
                                                    AppEntry(
                                                        app = app,
                                                        isFavorite = app.packageName in favorites,
                                                        settings = settings,
                                                        notificationCount = counts[app.packageName] ?: 0,
                                                        large = false,
                                                        onLaunch = { onLaunch(app.packageName) },
                                                        onToggleFavorite = { onToggleFavorite(app.packageName) },
                                                        onHide = { onHide(app.packageName) },
                                                        onLongPress = { editMode = true },
                                                        showLabel = true,
                                                        iconSizeOverride = 44.dp
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    item(key = "recent_divider") {
                                        androidx.compose.material3.HorizontalDivider(
                                            color = Color.White.copy(alpha = 0.16f),
                                            modifier = Modifier.padding(top = 14.dp, bottom = 12.dp)
                                        )
                                    }
                                }
                                item(key = "alphabetical_header") {
                                    Text(
                                        "ALPHABETICAL  ·  A–Z",
                                        color = accent,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.4.sp,
                                        modifier = Modifier.padding(start = 2.dp, top = 6.dp, bottom = 8.dp)
                                    )
                                }
                                items(alphabeticalRows, key = { "az_${it.key}" }) { row ->
                                    when (row) {
                                        is ListRow.Header -> Text(
                                            row.letter.toString(),
                                            color = accent,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(top = 14.dp, bottom = 4.dp, start = 2.dp)
                                        )
                                        is ListRow.Item -> AppEntry(
                                            app = row.app,
                                            isFavorite = row.app.packageName in favorites,
                                            settings = settings,
                                            notificationCount = counts[row.app.packageName] ?: 0,
                                            large = false,
                                            onLaunch = { onLaunch(row.app.packageName) },
                                            onToggleFavorite = { onToggleFavorite(row.app.packageName) },
                                            onHide = { onHide(row.app.packageName) },
                                            onLongPress = { editMode = true },
                                            showLabel = true,
                                            iconSizeOverride = 44.dp
                                        )
                                        else -> Unit
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { scope.launch { focusSearchField() } },
            containerColor = Color(0xFFE91E63),
            contentColor = Color.White,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 24.dp)
                .size(56.dp)
        ) {
            Icon(Icons.Default.Search, contentDescription = "Cari")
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