package com.maylove.launcher.launcher

import android.app.SearchManager
import androidx.activity.compose.BackHandler
import androidx.compose.ui.zIndex
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.layout.layout
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maylove.launcher.apps.SHOW_ALL_QUERY
import com.maylove.launcher.apps.AppFolderStore
import com.maylove.launcher.apps.ListRow
import com.maylove.launcher.apps.SectionKind
import com.maylove.launcher.settings.LauncherSettings
import com.maylove.launcher.ui.GradientTextBrush
import com.maylove.launcher.ui.Text
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    listState: LazyListState,
    onLaunch: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onMoveFavorite: (String, Int) -> Unit,
    onHide: (String) -> Unit = {},
    onBack: () -> Unit = {},
    onOpenSettings: () -> Unit = {}
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    val scope = rememberCoroutineScope()
    val searching = query.isNotBlank()
    var searchOpen by remember { mutableStateOf(false) }

    // Mode pencarian memakai grid hasil; di luar itu flower menampilkan favorit.
    val baseRows = remember(rows, searching) {
        if (searching) rows else rows.filterNot { it is ListRow.Section }
    }
    val listRows = baseRows
    val context = LocalContext.current.applicationContext
    var folderStore by remember { mutableStateOf<AppFolderStore?>(null) }
    var folders by remember { mutableStateOf<List<AppFolderStore.Folder>>(emptyList()) }
    var openFolderId by remember { mutableStateOf<String?>(null) }
    var pendingAddPackage by remember { mutableStateOf<String?>(null) }
    var pendingRenameFolderId by remember { mutableStateOf<String?>(null) }
    var renameDraft by remember { mutableStateOf("") }
    var folderMenuId by remember { mutableStateOf<String?>(null) }

    // DataStore migration/read must never block Compose composition on the main thread.
    LaunchedEffect(context) {
        val initialized = withContext(Dispatchers.IO) { AppFolderStore(context) }
        val initialFolders = withContext(Dispatchers.IO) { initialized.listFolders() }
        folderStore = initialized
        folders = initialFolders
    }
    // Daftar aplikasi berubah (mis. uninstall → folder di-prune di MainActivity): muat ulang folder
    // agar jumlah/isi folder yang tampil tidak basi.
    LaunchedEffect(drawerApps, folderStore) {
        val store = folderStore ?: return@LaunchedEffect
        folders = withContext(Dispatchers.IO) { store.listFolders() }
    }
    fun refreshFolders() {
        val store = folderStore ?: return
        scope.launch {
            val updated = withContext(Dispatchers.IO) { store.listFolders() }
            folders = updated
        }
    }
    fun requestAddToFolder(packageName: String) {
        pendingAddPackage = packageName
        refreshFolders()
    }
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

    // Back menutup folder yang terbuka sebelum keluar dari drawer.
    BackHandler(enabled = openFolderId != null && !searchOpen && !searching) {
        openFolderId = null
    }

    // Back pertama menutup pencarian, bukan langsung kembali ke Home.
    BackHandler(enabled = searchOpen || searching) {
        onQueryChange("")
        searchOpen = false
        keyboard?.hide()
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
                    // zIndex: kanvas drawer digeser ke atas dan tidak boleh menutupi tombol.
                    Modifier.fillMaxWidth().zIndex(1f).padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Spacer(Modifier.weight(1f))
                    // Tombol memakai material kaca dan warna ikon yang sama dengan kotak pencarian.
                    Box(
                        Modifier.size(44.dp).clip(RoundedCornerShape(16.dp))
                            .glassPill()
                            .clickable { scope.launch { focusSearchField() } },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = com.maylove.launcher.ui.localizedUiText("Cari aplikasi"),
                            tint = Color(0xFFBFE4FF),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Box(
                        Modifier.size(44.dp).clip(RoundedCornerShape(16.dp))
                            .glassPill()
                            .clickable(onClick = onOpenSettings),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Outlined.Settings,
                            contentDescription = com.maylove.launcher.ui.localizedUiText("Pengaturan"),
                            tint = Color(0xFFBFE4FF),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
            AnimatedVisibility(
                visible = searchOpen || searching,
                // Tanpa zIndex, potret drawer (digambar belakangan) menutupi kotak pencarian.
                modifier = Modifier.zIndex(1f),
                enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.96f, animationSpec = tween(200)),
                exit = fadeOut(tween(140))
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        // Alas gelap agar teks tetap terbaca di atas potret.
                        .background(Color(0x99100820), RoundedCornerShape(50))
                        .glassPillOutline()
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
                        contentDescription = com.maylove.launcher.ui.localizedUiText("Tutup pencarian"),
                        tint = Color(0xFFBFE4FF),
                        modifier = Modifier.size(22.dp).clickable {
                            onQueryChange("")
                            searchOpen = false
                            keyboard?.hide()
                        }
                    )
                }
            }

            if (!searchOpen && !searching && folders.isNotEmpty()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .zIndex(1f)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    folders.forEach { folder ->
                        val selected = openFolderId == folder.id
                        Box(Modifier.padding(end = 8.dp)) {
                            Text(
                                // Hanya hitung yang benar-benar tampil (tanpa aplikasi tersembunyi).
                                text = folder.name + " (${drawerApps.count { it.packageName in folder.packages }})",
                                translate = false,
                                color = if (selected) Color.White else Color(0xCCFFFFFF),
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (selected) accent.copy(alpha = 0.55f) else Color(0x55301840))
                                    .clickable {
                                        openFolderId = if (selected) null else folder.id
                                    }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                            // Long-press opens rename/delete via combined clickable replacement:
                        }
                        Text(
                            text = "⋮",
                            color = Color(0xFFBFE4FF),
                            fontSize = 14.sp,
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .clip(CircleShape)
                                .clickable { folderMenuId = folder.id }
                                .padding(horizontal = 6.dp, vertical = 6.dp)
                        )
                    }
                    Text(
                        text = "+",
                        color = Color(0xFFBFE4FF),
                        fontSize = 16.sp,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0x55301840))
                            .clickable {
                                val store = folderStore ?: return@clickable
                                scope.launch {
                                    val created = withContext(Dispatchers.IO) {
                                        store.createFolder(com.maylove.launcher.ui.localizedUiText("New folder"))
                                    }
                                    folders = withContext(Dispatchers.IO) { store.listFolders() }
                                    openFolderId = created.id
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            val activeFolder = folders.firstOrNull { it.id == openFolderId }
            if (activeFolder != null && !searching) {
                val folderApps = drawerApps.filter { it.packageName in activeFolder.packages }
                Column(
                    Modifier
                        .fillMaxWidth()
                        // Kanvas bunga digeser ke atas 84dp; panel harus tetap di depannya.
                        .zIndex(1f)
                        // Folder berisi banyak aplikasi harus bisa digulir, tidak terpotong.
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = activeFolder.name,
                        translate = false,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp
                    )
                    if (folderApps.isEmpty()) {
                        Text(
                            text = com.maylove.launcher.ui.localizedUiText("Empty folder"),
                            color = Color(0x88FFFFFF),
                            fontSize = 13.sp,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    } else {
                        folderApps.forEach { app ->
                            AppEntry(
                                app = app,
                                isFavorite = app.packageName in favorites,
                                settings = settings,
                                notificationCount = counts[app.packageName] ?: 0,
                                large = false,
                                onLaunch = { onLaunch(app.packageName) },
                                onToggleFavorite = { onToggleFavorite(app.packageName) },
                                onHide = {
                                    // Hide means hide from the entire drawer, not merely remove from this folder.
                                    onHide(app.packageName)
                                    folderStore?.let { store ->
                                        scope.launch {
                                            withContext(Dispatchers.IO) { store.removeFromFolder(activeFolder.id, app.packageName) }
                                            folders = withContext(Dispatchers.IO) { store.listFolders() }
                                        }
                                    }
                                },
                                onAddToFolder = {
                                    folderStore?.let { store ->
                                        scope.launch {
                                            withContext(Dispatchers.IO) { store.removeFromFolder(activeFolder.id, app.packageName) }
                                            folders = withContext(Dispatchers.IO) { store.listFolders() }
                                        }
                                    }
                                },
                                addToFolderLabel = com.maylove.launcher.ui.localizedUiText("Remove from folder"),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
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
                                // Samakan tinggi/posisi kanvas potret dengan mode drawer normal.
                                // Tanpa overlap ini, area di atas kolom hasil memotong bagian kepala foto.
                                modifier = Modifier
                                    .fillMaxSize()
                                    .layout { measurable, constraints ->
                                        val overlap = 84.dp.roundToPx()
                                        val expandedHeight = if (constraints.maxHeight != androidx.compose.ui.unit.Constraints.Infinity) {
                                            constraints.maxHeight + overlap
                                        } else constraints.maxHeight
                                        val childConstraints = if (expandedHeight != androidx.compose.ui.unit.Constraints.Infinity) {
                                            constraints.copy(minHeight = expandedHeight, maxHeight = expandedHeight)
                                        } else constraints
                                        val placeable = measurable.measure(childConstraints)
                                        layout(constraints.maxWidth, constraints.maxHeight) {
                                            placeable.place(0, -overlap)
                                        }
                                    }
                            )
                        }
                        // Mode pencarian: hanya ikon yang cocok ditampilkan sebagai grid.
                        val searchGridState = rememberLazyGridState()
                        LaunchedEffect(query) { searchGridState.scrollToItem(0) }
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
                                                    text = if (query.trim() != SHOW_ALL_QUERY) "HASIL PENCARIAN"
                                                        else if (settings.appLanguage == "id") "SEMUA APLIKASI"
                                                        else "ALL APPS",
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
                                                    onHide = { onHide(pkg) },
                                                    onAddToFolder = { requestAddToFolder(pkg) }
                                                )
                                            }
                                        }
                                    }
                                    else -> Unit
                                }
                            }
                            if (settings.smartSearch && query.trim() != SHOW_ALL_QUERY) {
                                item(
                                    key = "web_search",
                                    span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }
                                ) {
                                    WebSearchRow(query, accent) { webSearch(context, query) }
                                }
                            }
                        }
                    } else {
                        // Favorit di App Drawer (flower). Pencarian di atas menampilkan semua aplikasi yang cocok.
                        // Di-remember: daftar baru tiap recomposition membuat LoveShapeDrawer (composable
                        // terberat) ikut recompose setiap kali state lain (folder, dialog) berubah.
                        val petalApps = remember(drawerApps, favorites) {
                            drawerApps.filter { it.packageName in favorites }
                        }
                        LoveShapeDrawer(
                            apps = petalApps,
                            favoritePackages = favorites,
                            favoriteOrder = favoriteOrder,
                            settings = settings,
                            counts = counts,
                            onLaunch = onLaunch,
                            onToggleFavorite = onToggleFavorite,
                            onHide = onHide,
                            onAddToFolder = { requestAddToFolder(it) },
                            onMoveFavorite = onMoveFavorite,
                            // Extend the Favorites canvas behind the search field while
                            // keeping its bottom edge fixed, so the portrait fills the top gap.
                            modifier = Modifier
                                .fillMaxSize()
                                .layout { measurable, constraints ->
                                    val overlap = 84.dp.roundToPx()
                                    val expandedHeight = if (constraints.maxHeight != androidx.compose.ui.unit.Constraints.Infinity) {
                                        constraints.maxHeight + overlap
                                    } else constraints.maxHeight
                                    val childConstraints = if (expandedHeight != androidx.compose.ui.unit.Constraints.Infinity) {
                                        constraints.copy(minHeight = expandedHeight, maxHeight = expandedHeight)
                                    } else constraints
                                    val placeable = measurable.measure(childConstraints)
                                    layout(constraints.maxWidth, constraints.maxHeight) {
                                        placeable.place(0, -overlap)
                                    }
                                }
                        )
                        if (petalApps.isEmpty()) {
                            // Petunjuk saat belum ada favorit: tambah lewat pencarian + tekan lama.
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


    folderMenuId?.let { fid ->
        val folder = folders.firstOrNull { it.id == fid }
        if (folder == null) {
            folderMenuId = null
        } else {
            AlertDialog(
                onDismissRequest = { folderMenuId = null },
                title = { Text(folder.name, translate = false) },
                text = {
                    Column {
                        Text(
                            com.maylove.launcher.ui.localizedUiText("Rename folder"),
                            color = Color.White,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    pendingRenameFolderId = folder.id
                                    renameDraft = folder.name
                                    folderMenuId = null
                                }
                                .padding(vertical = 10.dp)
                        )
                        Text(
                            com.maylove.launcher.ui.localizedUiText("Delete folder"),
                            color = Color(0xFFFF8A80),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val store = folderStore ?: return@clickable
                                    scope.launch {
                                        withContext(Dispatchers.IO) { store.deleteFolder(folder.id) }
                                        if (openFolderId == folder.id) openFolderId = null
                                        folders = withContext(Dispatchers.IO) { store.listFolders() }
                                        folderMenuId = null
                                    }
                                }
                                .padding(vertical = 10.dp)
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { folderMenuId = null }) {
                        Text(com.maylove.launcher.ui.localizedUiText("Back"))
                    }
                }
            )
        }
    }

    pendingRenameFolderId?.let { fid ->
        AlertDialog(
            onDismissRequest = { pendingRenameFolderId = null },
            title = { Text(com.maylove.launcher.ui.localizedUiText("Folder name")) },
            text = {
                BasicTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it.take(32) },
                    singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 16.sp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0x55301840), RoundedCornerShape(12.dp))
                        .padding(12.dp)
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val store = folderStore ?: return@TextButton
                        val name = renameDraft
                        scope.launch {
                            withContext(Dispatchers.IO) { store.renameFolder(fid, name) }
                            folders = withContext(Dispatchers.IO) { store.listFolders() }
                            pendingRenameFolderId = null
                        }
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { pendingRenameFolderId = null }) {
                    Text(com.maylove.launcher.ui.localizedUiText("Back"))
                }
            }
        )
    }

    // Folder picker: long-press → Tambah ke folder from flower or search grid.
    pendingAddPackage?.let { pkg ->
        val appLabel = drawerApps.firstOrNull { it.packageName == pkg }?.label ?: pkg
        AlertDialog(
            onDismissRequest = { pendingAddPackage = null },
            title = { Text(com.maylove.launcher.ui.localizedUiText("Add to folder")) },
            text = {
                Column {
                    Text(
                        text = appLabel,
                        translate = false,
                        color = Color(0xCCFFFFFF),
                        fontSize = 13.sp,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                    if (folders.isEmpty()) {
                        Text(
                            com.maylove.launcher.ui.localizedUiText("Empty folder"),
                            color = Color(0x99FFFFFF),
                            fontSize = 13.sp
                        )
                    } else {
                        folders.forEach { folder ->
                            Text(
                                text = folder.name,
                                translate = false,
                                color = Color.White,
                                fontSize = 15.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val store = folderStore ?: return@clickable
                                        scope.launch {
                                            withContext(Dispatchers.IO) { store.addToFolder(folder.id, pkg) }
                                            folders = withContext(Dispatchers.IO) { store.listFolders() }
                                            pendingAddPackage = null
                                            openFolderId = folder.id
                                            Toast.makeText(
                                                context,
                                                com.maylove.launcher.ui.localizedUiText("Added to folder"),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                    .padding(vertical = 10.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val store = folderStore ?: return@TextButton
                        scope.launch {
                            val created = withContext(Dispatchers.IO) {
                                store.createFolder(
                                    com.maylove.launcher.ui.localizedUiText("New folder"),
                                    listOf(pkg)
                                )
                            }
                            folders = withContext(Dispatchers.IO) { store.listFolders() }
                            pendingAddPackage = null
                            openFolderId = created.id
                        }
                    }
                ) {
                    Text(com.maylove.launcher.ui.localizedUiText("New folder"))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingAddPackage = null }) {
                    Text(com.maylove.launcher.ui.localizedUiText("Back"))
                }
            }
        )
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
            Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Tidak ada peramban untuk mencari"), Toast.LENGTH_SHORT).show()
        }
    }
}
