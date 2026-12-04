package com.maylove.launcher.launcher

import android.text.format.DateFormat as AndroidDateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maylove.launcher.apps.AppInfo
import com.maylove.launcher.settings.LauncherSettings
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Home: jam + favorit (ikon+nama) di kanan konten, indeks alfabet di KIRI.
 */
@Composable
internal fun HomeScreen(
    favoriteApps: List<AppInfo>,
    alphabet: List<Char>,
    settings: LauncherSettings,
    counts: Map<String, Int>,
    onLaunch: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onMoveFavorite: (String, Int) -> Unit,
    onOpenAllApps: () -> Unit,
    onOpenLetter: (Char) -> Unit,
    onOpenSettings: () -> Unit,
    onSearch: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val now = rememberNowMillis()
    val timeText = remember(now) {
        AndroidDateFormat.format(
            if (AndroidDateFormat.is24HourFormat(context)) "HH:mm" else "h:mm",
            now
        ).toString()
    }
    val dateText = remember(now) {
        SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(now))
    }
    var activeLetter by remember { mutableStateOf<Char?>(null) }

    Box(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .background(Color(0x22000000))
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = { onOpenAllApps() })
            }
    ) {
        // Konten utama — padding kiri lebih besar agar tidak bentrok indeks
        Column(
            Modifier
                .fillMaxSize()
                .padding(start = 40.dp, end = 24.dp, top = 8.dp)
        ) {
            Text(
                text = timeText,
                color = Color.White,
                fontSize = 56.sp,
                fontWeight = FontWeight.Light,
                letterSpacing = (-1).sp
            )
            Text(
                text = dateText,
                color = Color(0xCCFFFFFF),
                fontSize = 15.sp,
                fontWeight = FontWeight.Normal,
                modifier = Modifier.padding(top = 2.dp, bottom = 18.dp)
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (favoriteApps.isEmpty()) {
                    item(key = "empty") {
                        Text(
                            "Belum ada favorit.\nKetuk huruf di kiri untuk membuka daftar aplikasi,\nlalu tahan aplikasi → Tambah ke favorit.",
                            color = Color(0x99FFFFFF),
                            fontSize = 14.sp,
                            modifier = Modifier
                                .padding(top = 20.dp)
                                .clickable { onOpenAllApps() }
                        )
                    }
                } else {
                    items(favoriteApps, key = { it.packageName }) { app ->
                        AppEntry(
                            app = app,
                            isFavorite = true,
                            settings = settings,
                            notificationCount = counts[app.packageName] ?: 0,
                            large = true,
                            forceShowIcon = true,
                            onLaunch = { onLaunch(app.packageName) },
                            onToggleFavorite = { onToggleFavorite(app.packageName) },
                            onMove = { delta -> onMoveFavorite(app.packageName, delta) }
                        )
                    }
                }
            }
        }

        // Indeks alfabet di TEPI KIRI
        if (alphabet.isNotEmpty()) {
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
                    scope.launch {
                        delay(70)
                        onOpenLetter(letter)
                        delay(220)
                        activeLetter = null
                    }
                }
            )
        }

        // Bubble huruf di sebelah indeks (kanan dari rail kiri)
        AnimatedVisibility(
            visible = activeLetter != null,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 36.dp),
            enter = fadeIn(tween(90)) + scaleIn(initialScale = 0.55f, animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )),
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

        Text(
            "Pengaturan",
            color = Color(0x55FFFFFF),
            fontSize = 11.sp,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 4.dp, end = 10.dp)
                .clickable { onOpenSettings() }
                .padding(8.dp)
        )
    }
}

@Composable
internal fun AlphabetRail(
    letters: List<Char>,
    activeLetter: Char?,
    modifier: Modifier = Modifier,
    onLetter: (Char) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Column(
        modifier = modifier.pointerInput(letters) {
            detectVerticalDragGestures(
                onDragStart = { offset ->
                    if (letters.isEmpty()) return@detectVerticalDragGestures
                    val idx = ((offset.y / size.height) * letters.size)
                        .toInt()
                        .coerceIn(0, letters.lastIndex)
                    onLetter(letters[idx])
                },
                onVerticalDrag = { change, _ ->
                    change.consume()
                    if (letters.isEmpty()) return@detectVerticalDragGestures
                    val y = change.position.y
                    val idx = ((y / size.height) * letters.size)
                        .toInt()
                        .coerceIn(0, letters.lastIndex)
                    onLetter(letters[idx])
                }
            )
        },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            "★",
            color = Color(0x88FFFFFF),
            fontSize = 9.sp,
            modifier = Modifier.padding(bottom = 1.dp)
        )
        letters.forEach { letter ->
            val selected = activeLetter == letter
            val scale by animateFloatAsState(
                targetValue = if (selected) 1.4f else 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "rail-scale"
            )
            val tint by animateColorAsState(
                targetValue = if (selected) Color(0xFFFF8AB4) else Color(0xCCFFFFFF),
                animationSpec = tween(120),
                label = "rail-tint"
            )
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onLetter(letter)
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    letter.toString(),
                    color = tint,
                    fontSize = 10.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    modifier = Modifier.graphicsLayer(scaleX = scale, scaleY = scale)
                )
            }
        }
    }
}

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
