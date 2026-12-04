package com.maylove.launcher.launcher

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maylove.launcher.apps.ListRow
import com.maylove.launcher.apps.SectionKind
import com.maylove.launcher.apps.headerIndexes
import com.maylove.launcher.settings.LauncherSettings
import kotlinx.coroutines.launch

/**
 * Semua aplikasi A–Z.
 * Indeks alfabet di KIRI; FAB search kanan bawah.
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
    onBack: () -> Unit = {}
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val searching = query.isNotBlank()
    var searchOpen by remember { mutableStateOf(false) }

    val listRows = remember(rows, searching) {
        if (searching) rows else rows.filterNot { it is ListRow.Section }
    }
    val indexes = remember(listRows) { headerIndexes(listRows) }
    val alphabet = remember(indexes) { indexes.keys.toList() }
    var activeLetter by remember { mutableStateOf<Char?>(null) }

    LaunchedEffect(focusSearch) {
        if (focusSearch) {
            searchOpen = true
            focusRequester.requestFocus()
            keyboard?.show()
        }
    }

    LaunchedEffect(initialLetter, indexes) {
        if (initialLetter != null && !searching) {
            indexes[initialLetter]?.let { index ->
                listState.animateScrollToItem(index)
                activeLetter = initialLetter
                kotlinx.coroutines.delay(280)
                activeLetter = null
            }
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xCC0A0E0C))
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
                Text(
                    "Tidak ada hasil",
                    color = Color(0x88FFFFFF),
                    modifier = Modifier.padding(start = 44.dp, top = 24.dp)
                )
            } else {
                Box(Modifier.weight(1f).fillMaxWidth()) {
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
                                    val title = when (row.kind) {
                                        SectionKind.Results -> "HASIL PENCARIAN"
                                        SectionKind.Favorites -> "FAVORIT"
                                        SectionKind.Apps -> ""
                                    }
                                    if (title.isNotEmpty()) {
                                        Text(
                                            title,
                                            color = Color(0x88FFFFFF),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            letterSpacing = 1.2.sp,
                                            modifier = Modifier.padding(top = 12.dp, bottom = 6.dp)
                                        )
                                    }
                                }
                                is ListRow.Header -> {
                                    Text(
                                        row.letter.toString(),
                                        color = Color(0x99FFFFFF),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(top = 14.dp, bottom = 4.dp)
                                    )
                                }
                                is ListRow.Item -> {
                                    val pkg = row.app.packageName
                                    AppEntry(
                                        app = row.app,
                                        isFavorite = pkg in favorites,
                                        settings = settings,
                                        notificationCount = counts[pkg] ?: 0,
                                        large = false,
                                        forceShowIcon = true,
                                        onLaunch = { onLaunch(pkg) },
                                        onToggleFavorite = { onToggleFavorite(pkg) },
                                        onMove = { delta -> onMoveFavorite(pkg, delta) }
                                    )
                                }
                            }
                        }
                    }

                    // Indeks alfabet KIRI
                    if (!searching && alphabet.isNotEmpty()) {
                        AlphabetRail(
                            letters = alphabet,
                            activeLetter = activeLetter,
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .fillMaxHeight(0.5f)
                                .padding(start = 2.dp, top = 8.dp, bottom = 8.dp)
                                .width(28.dp),
                            onLetter = { letter ->
                                activeLetter = letter
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                indexes[letter]?.let { idx ->
                                    scope.launch {
                                        listState.animateScrollToItem(idx)
                                        kotlinx.coroutines.delay(400)
                                        if (activeLetter == letter) activeLetter = null
                                    }
                                }
                            }
                        )
                    }

                    // Bubble huruf di sebelah rail kiri
                    this@Column.AnimatedVisibility(
                        visible = activeLetter != null && !searching,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 36.dp),
                        enter = fadeIn(tween(90)) + scaleIn(
                            initialScale = 0.55f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            )
                        ),
                        exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.75f)
                    ) {
                        Box(
                            Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(Color(0xE6E91E63)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                activeLetter?.toString().orEmpty(),
                                color = Color.White,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                searchOpen = true
                scope.launch {
                    kotlinx.coroutines.delay(50)
                    focusRequester.requestFocus()
                    keyboard?.show()
                }
            },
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
