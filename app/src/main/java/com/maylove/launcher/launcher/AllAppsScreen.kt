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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.runtime.derivedStateOf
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
import com.maylove.launcher.apps.groupRowsByLetter
import com.maylove.launcher.apps.headerIndexes
import com.maylove.launcher.settings.LauncherSettings
import kotlinx.coroutines.launch

/**
 * App drawer — Flower Petal Interface.
 * Ikon tersusun seperti kelopak bunga (favorit di ring dalam), tombol utama di tengah,
 * kelopak membuka saat disentuh, gradasi holografik cyan–magenta–gold–violet.
 * Indeks alfabet memfilter huruf; pencarian memakai daftar vertikal.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun AllAppsScreen(
    rows: List<ListRow>,
    hasApps: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    favorites: Set<String>,
    settings: LauncherSettings,
    counts: Map<String, Int>,
    focusSearch: Boolean,
    initialLetter: Char?,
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

    // Filter huruf: null = tampilkan semua huruf; non-null = hanya aplikasi huruf tersebut.
    // Dibuka dari Home dengan huruf → langsung terfilter. Ketuk huruf yang sama lagi → tampil semua.
    var letterFilter by remember { mutableStateOf<Char?>(initialLetter) }
    var initialHandled by remember { mutableStateOf(false) }
    LaunchedEffect(initialLetter) {
        if (!initialHandled) {
            letterFilter = initialLetter
            initialHandled = true
        }
    }
    // Saat pencarian aktif, filter huruf diabaikan.
    LaunchedEffect(searching) {
        if (searching) letterFilter = null
    }

    // Satu kali: buang Section, lalu indeks per huruf. Ganti filter = lookup O(1), tanpa scan ulang label.
    val baseRows = remember(rows, searching) {
        if (searching) rows else rows.filterNot { it is ListRow.Section }
    }
    val letterGroups = remember(baseRows) { groupRowsByLetter(baseRows) }
    val alphabet = remember(letterGroups) { letterGroups.keys.toList() }

    val listRows = remember(baseRows, letterGroups, letterFilter, searching) {
        when {
            searching || letterFilter == null -> baseRows
            else -> letterGroups[letterFilter].orEmpty()
        }
    }
    val indexes = remember(listRows) { headerIndexes(listRows) }
    val context = LocalContext.current
    val accent = Color(settings.themeAccent)
    // Latar All Apps: sama transparan dengan Home — wallpaper sistem terlihat.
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

    // Huruf aktif: filter yang dipilih, atau huruf yang sedang terlihat saat tampil semua.
    val headerPositions = remember(indexes) { indexes.entries.map { it.value to it.key }.sortedBy { it.first } }
    val visibleLetter by remember(headerPositions, listState) {
        derivedStateOf {
            val first = listState.firstVisibleItemIndex
            headerPositions.lastOrNull { it.first <= first }?.second ?: headerPositions.firstOrNull()?.second
        }
    }
    val currentLetter = letterFilter ?: visibleLetter

    // Fokus ke kolom pencarian dengan aman: BasicTextField baru ada di komposisi setelah
    // AnimatedVisibility terpasang, jadi tunggu satu frame dan jangan crash jika belum siap.
    suspend fun focusSearchField() {
        searchOpen = true
        letterFilter = null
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

    // Saat filter berubah, pastikan daftar di atas.
    LaunchedEffect(letterFilter, searching) {
        if (!searching) {
            listState.scrollToItem(0)
        }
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
                Column(Modifier.padding(start = 44.dp, top = 24.dp, end = 20.dp)) {
                    Text("Tidak ada hasil", color = Color(0x88FFFFFF))
                    if (settings.smartSearch) {
                        WebSearchRow(query, accent) { webSearch(context, query) }
                    }
                }
            } else if (listRows.isEmpty() && letterFilter != null) {
                Text(
                    "Tidak ada aplikasi untuk huruf $letterFilter",
                    color = Color(0x88FFFFFF),
                    modifier = Modifier.padding(start = 44.dp, top = 24.dp)
                )
            } else {
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    if (searching) {
                        // Mode pencarian: daftar vertikal agar hasil mudah dibaca.
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(
                                start = 40.dp,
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
                        // Flower Petal Interface: ikon sebagai kelopak, tombol utama di tengah.
                        val petalApps = remember(listRows) {
                            listRows.filterIsInstance<ListRow.Item>().map { it.app }
                        }
                        LoveShapeDrawer(
                            apps = petalApps,
                            favoritePackages = favorites,
                            settings = settings,
                            counts = counts,
                            onLaunch = onLaunch,
                            onToggleFavorite = onToggleFavorite,
                            onHide = onHide,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = 28.dp, end = 12.dp, bottom = 72.dp, top = 4.dp)
                        )
                    }

                    // Indeks alfabet KIRI — π di paling bawah membuka pengaturan
                    if (!searching && alphabet.isNotEmpty()) {
                        val indexLetters = remember(alphabet) { alphabet + SETTINGS_INDEX_CHAR }
                        AlphabetIndex(
                            letters = indexLetters,
                            highlight = currentLetter,
                            accent = Color(settings.themeAccent),
                            hapticEnabled = settings.allowHaptic,
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .fillMaxHeight(0.55f)
                                .padding(start = 2.dp, top = 8.dp, bottom = 8.dp)
                                .width(30.dp),
                            onSelect = { letter, _ ->
                                if (letter == SETTINGS_INDEX_CHAR) {
                                    onOpenSettings()
                                } else {
                                    letterFilter = if (letterFilter == letter) null else letter
                                }
                            }
                        )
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
