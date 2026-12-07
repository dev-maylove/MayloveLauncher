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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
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
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ArrowDownward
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
                        if (editMode) "Atur posisi aplikasi" else "Semua aplikasi",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    androidx.compose.material3.TextButton(onClick = { editMode = !editMode }) {
                        Icon(if (editMode) Icons.Default.Check else Icons.Default.Edit, contentDescription = null, tint = accent)
                        Spacer(Modifier.width(6.dp))
                        Text(if (editMode) "Selesai" else "Edit", color = accent)
                    }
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
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = 104.dp),
                                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 90.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                gridItems(petalApps, key = { it.packageName }) { app ->
                                    val index = petalApps.indexOfFirst { it.packageName == app.packageName }
                                    Column(
                                        Modifier.padding(5.dp).clip(RoundedCornerShape(16.dp))
                                            .background(Color(0x22FFFFFF)).padding(8.dp),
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
                                            forceShowIcon = true
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            androidx.compose.material3.IconButton(
                                                onClick = { onMoveApp(app.packageName, -1) },
                                                enabled = index > 0
                                            ) { Icon(Icons.Default.ArrowUpward, contentDescription = "Pindah ke atas", tint = if (index > 0) accent else Color(0x55FFFFFF)) }
                                            androidx.compose.material3.IconButton(
                                                onClick = { onMoveApp(app.packageName, 1) },
                                                enabled = index < petalApps.lastIndex
                                            ) { Icon(Icons.Default.ArrowDownward, contentDescription = "Pindah ke bawah", tint = if (index < petalApps.lastIndex) accent else Color(0x55FFFFFF)) }
                                        }
                                    }
                                }
                            }
                        } else {
                            LoveShapeDrawer(
                                apps = petalApps,
                                favoritePackages = favorites,
                                settings = settings,
                                counts = counts,
                                onLaunch = onLaunch,
                                onToggleFavorite = onToggleFavorite,
                                onHide = onHide,
                                modifier = Modifier.fillMaxSize().padding(start = 12.dp, end = 12.dp, bottom = 72.dp, top = 4.dp)
                            )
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
