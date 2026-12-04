package com.maylove.launcher.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maylove.launcher.apps.ListRow
import com.maylove.launcher.apps.SectionKind
import com.maylove.launcher.apps.headerIndexes
import com.maylove.launcher.settings.LauncherSettings
import kotlinx.coroutines.launch

/** Semua aplikasi A–Z: pencarian di atas, slider huruf di tepi kanan dengan gelembung huruf. */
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
    onMoveFavorite: (String, Int) -> Unit
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val searching = query.isNotBlank()

    // Saat tidak mencari, judul bagian (Favorites/Apps) tidak diperlukan.
    val listRows = remember(rows, searching) {
        if (searching) rows else rows.filterNot { it is ListRow.Section }
    }
    val indexes = remember(listRows) { headerIndexes(listRows) }
    val firstMatch = remember(listRows) { listRows.firstNotNullOfOrNull { (it as? ListRow.Item)?.app } }
    var activeLetter by remember { mutableStateOf<Char?>(null) }

    LaunchedEffect(focusSearch) {
        if (focusSearch) {
            focusRequester.requestFocus()
            keyboard?.show()
        }
    }

    LaunchedEffect(initialLetter, indexes) {
        if (initialLetter != null && !searching) {
            indexes[initialLetter]?.let { index -> listState.scrollToItem(index) }
        }
    }

    Box(Modifier.fillMaxSize().background(Color(0xE6101412))) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(start = 28.dp, end = 12.dp, top = 16.dp)
        ) {
            // Search bar
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(end = 16.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0x22FFFFFF))
                    .padding(horizontal = 16.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Search,
                    contentDescription = null,
                    tint = Color(0xB3FFFFFF),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(12.dp))
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier.weight(1f).focusRequester(focusRequester),
                    singleLine = true,
                    textStyle = androidx.compose.material3.MaterialTheme.typography.bodyLarge
                        .copy(color = Color.White),
                    cursorBrush = SolidColor(Color.White),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {
                        if (searching) firstMatch?.let { onLaunch(it.packageName) }
                    }),
                    decorationBox = { inner ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (query.isEmpty()) {
                                Text("Cari aplikasi", color = Color(0x88FFFFFF), fontSize = 16.sp)
                            }
                            inner()
                        }
                    }
                )
                if (query.isNotEmpty()) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Hapus pencarian",
                        modifier = Modifier
                            .size(20.dp)
                            .clickable { onQueryChange("") },
                        tint = Color(0xB3FFFFFF)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(Modifier.weight(1f).fillMaxWidth()) {
                if (listRows.isEmpty()) {
                    Text(
                        if (hasApps) "Tidak ada aplikasi yang cocok." else "Memuat aplikasi…",
                        color = Color(0x88FFFFFF),
                        fontSize = 15.sp,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 32.dp)
                    ) {
                        listRows.forEach { row ->
                            when (row) {
                                is ListRow.Section -> item(key = row.key) {
                                    Text(
                                        if (row.kind == SectionKind.Results) "HASIL PENCARIAN" else "",
                                        color = Color(0x88FFFFFF),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        letterSpacing = 0.8.sp,
                                        modifier = Modifier.padding(top = 14.dp, bottom = 6.dp)
                                    )
                                }
                                is ListRow.Header -> item(key = row.key) {
                                    Text(
                                        row.letter.toString(),
                                        color = Color(0x99FFFFFF),
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(
                                            top = 16.dp,
                                            bottom = 4.dp,
                                            start = 2.dp
                                        )
                                    )
                                }
                                is ListRow.Item -> item(key = row.key) {
                                    val pkg = row.app.packageName
                                    AppEntry(
                                        app = row.app,
                                        isFavorite = pkg in favorites,
                                        settings = settings,
                                        notificationCount = counts[pkg] ?: 0,
                                        large = false,
                                        onLaunch = { onLaunch(pkg) },
                                        onToggleFavorite = { onToggleFavorite(pkg) },
                                        onMove = { delta -> onMoveFavorite(pkg, delta) }
                                    )
                                }
                            }
                        }
                    }

                    if (!searching && indexes.isNotEmpty()) {
                        AlphabetSlider(
                            letters = indexes.keys.toList(),
                            onActive = { letter ->
                                if (letter != activeLetter) {
                                    activeLetter = letter
                                    if (letter != null) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        indexes[letter]?.let { index ->
                                            scope.launch { listState.scrollToItem(index) }
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }

        // Gelembung huruf besar saat menggeser indeks alfabet
        activeLetter?.let { letter ->
            Box(
                Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 56.dp)
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(Color(0xDD315C55)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    letter.toString(),
                    color = Color.White,
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Light
                )
            }
        }
    }
}

/**
 * Slider huruf: sentuh atau seret di sepanjang kolom untuk melompat ke huruf.
 * [onActive] dipanggil dengan huruf yang disentuh, dan null saat jari diangkat.
 */
@Composable
private fun AlphabetSlider(letters: List<Char>, onActive: (Char?) -> Unit) {
    var heightPx by remember { mutableStateOf(1) }
    fun letterAt(y: Float): Char {
        val index = (y / heightPx * letters.size).toInt().coerceIn(0, letters.size - 1)
        return letters[index]
    }
    Column(
        Modifier
            .fillMaxHeight()
            .width(34.dp)
            .onSizeChanged { heightPx = it.height.coerceAtLeast(1) }
            .pointerInput(letters) {
                detectTapGestures(onPress = { offset ->
                    onActive(letterAt(offset.y))
                    tryAwaitRelease()
                    onActive(null)
                })
            }
            .pointerInput(letters) {
                detectDragGestures(
                    onDragStart = { offset -> onActive(letterAt(offset.y)) },
                    onDrag = { change, _ ->
                        change.consume()
                        onActive(letterAt(change.position.y))
                    },
                    onDragEnd = { onActive(null) },
                    onDragCancel = { onActive(null) }
                )
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        letters.forEach { letter ->
            Box(
                Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    letter.toString(),
                    fontSize = 11.sp,
                    color = Color(0xCCFFFFFF),
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
