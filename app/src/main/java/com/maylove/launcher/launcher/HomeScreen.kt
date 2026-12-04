package com.maylove.launcher.launcher

import android.text.format.DateFormat as AndroidDateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maylove.launcher.apps.AppInfo
import com.maylove.launcher.settings.LauncherSettings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.delay
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch

/**
 * Home minimalis: jam, pencarian cepat, hanya aplikasi favorit, dan indeks alfabet
 * di tepi kiri untuk membuka daftar aplikasi pada huruf yang dipilih.
 */
@Composable
internal fun HomeScreen(
    apps: List<AppInfo>,
    favoriteApps: List<AppInfo>,
    settings: LauncherSettings,
    counts: Map<String, Int>,
    onLaunch: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onMoveFavorite: (String, Int) -> Unit,
    onOpenAllApps: (focusSearch: Boolean) -> Unit,
    onOpenLetter: (Char) -> Unit,
    onOpenWidgets: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var activeLetter by remember { mutableStateOf<Char?>(null) }
    val openAllApps by rememberUpdatedState(onOpenAllApps)
    val openWidgets by rememberUpdatedState(onOpenWidgets)
    val openSettings by rememberUpdatedState(onOpenSettings)
    val nowMillis = rememberNowMillis()
    val locale = Locale.getDefault()
    val dateText = remember(nowMillis, locale) {
        val pattern = AndroidDateFormat.getBestDateTimePattern(locale, "EEEEdMMMM")
        SimpleDateFormat(pattern, locale).format(Date(nowMillis))
    }
    val timeText = AndroidDateFormat.getTimeFormat(context).format(Date(nowMillis))
    val end = settings.alignEnd
    val alphabet = remember(apps) {
        apps.mapNotNull { it.label.trim().firstOrNull()?.let { ch ->
            if (ch.isLetter()) ch.uppercaseChar() else '#'
        } }.distinct().sortedWith(compareBy { if (it == '#') Char.MAX_VALUE else it })
    }

    Box(
        Modifier.fillMaxSize()
            .background(Color(0x59000000))
            .pointerInput(Unit) {
                val threshold = 72.dp.toPx()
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
                            abs(dy) > abs(dx) && dy < -threshold -> openAllApps(false)
                            abs(dy) > abs(dx) && dy > threshold -> openAllApps(true)
                            abs(dx) > abs(dy) && dx < -threshold -> openWidgets()
                        }
                    }
                )
            }
            .pointerInput(Unit) {
                detectTapGestures(onLongPress = { openSettings() })
            }
    ) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .padding(start = 12.dp, end = 26.dp, top = 18.dp, bottom = 18.dp)
        ) {
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = if (end) Alignment.End else Alignment.Start
            ) {
                Text(dateText, color = Color(0xB3FFFFFF), fontSize = 14.sp)
                Text(
                    timeText,
                    color = Color.White,
                    fontSize = 58.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = (-1.8).sp
                )
            }

            Row(
                Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(18.dp))
                        .background(Color(0x24FFFFFF))
                        .clickable { onOpenAllApps(true) }
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text("Cari aplikasi", color = Color(0xCCFFFFFF), fontSize = 15.sp)
                }
                Text(
                    "Pengaturan",
                    color = Color(0xB3FFFFFF),
                    fontSize = 12.sp,
                    modifier = Modifier.clickable { onOpenSettings() }.padding(8.dp)
                )
            }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(start = 30.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp)
            ) {
                if (favoriteApps.isNotEmpty()) {
                    item(key = "favorites_title") {
                        Text(
                            "FAVORIT",
                            color = Color(0x99FFFFFF),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.4.sp,
                            modifier = Modifier.padding(top = 8.dp, bottom = 5.dp)
                        )
                    }
                    items(favoriteApps, key = { "fav_${it.packageName}" }) { app ->
                        AppEntry(
                            app = app,
                            isFavorite = true,
                            settings = settings,
                            notificationCount = counts[app.packageName] ?: 0,
                            large = true,
                            onLaunch = { onLaunch(app.packageName) },
                            onToggleFavorite = { onToggleFavorite(app.packageName) },
                            onMove = { delta -> onMoveFavorite(app.packageName, delta) }
                        )
                    }
                } else {
                    item(key = "empty_favorites") {
                        Text(
                            "Belum ada aplikasi favorit. Buka daftar aplikasi melalui pencarian, lalu tahan aplikasi untuk menambahkannya ke favorit.",
                            color = Color(0x99FFFFFF),
                            fontSize = 13.sp,
                            modifier = Modifier.padding(vertical = 14.dp)
                        )
                    }
                }
            }
        }

        // Indeks alfabet di tepi kiri. Mengetuk huruf membuka daftar aplikasi
        // langsung pada bagian huruf yang dipilih.
        if (alphabet.isNotEmpty()) {
            Column(
                Modifier.align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .padding(start = 5.dp, top = 92.dp, bottom = 92.dp)
                    .width(26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                alphabet.forEach { letter ->
                    val selected = activeLetter == letter
                    val scale by animateFloatAsState(
                        targetValue = if (selected) 1.28f else 1f,
                        animationSpec = spring(dampingRatio = 0.55f, stiffness = 500f),
                        label = "home-letter-scale"
                    )
                    val tint by animateColorAsState(
                        targetValue = if (selected) Color(0xFFFF9BCB) else Color(0xCCFFFFFF),
                        label = "home-letter-tint"
                    )
                    Box(
                        Modifier.weight(1f)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                activeLetter = letter
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                scope.launch {
                                    delay(110)
                                    onOpenLetter(letter)
                                    delay(220)
                                    activeLetter = null
                                }
                            }
                            .padding(vertical = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            letter.toString(),
                            color = tint,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.graphicsLayer(scaleX = scale, scaleY = scale)
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = activeLetter != null,
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 42.dp),
            enter = fadeIn() + scaleIn(initialScale = 0.72f),
            exit = fadeOut() + scaleOut(targetScale = 0.82f)
        ) {
            Box(
                Modifier.size(62.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xE62A202D)),
                contentAlignment = Alignment.Center
            ) {
                Text(activeLetter?.toString().orEmpty(), color = Color(0xFFFFB5D6), fontSize = 30.sp, fontWeight = FontWeight.Light)
            }
        }
    }
}

/** Waktu diperbarui tiap menit agar jam dan tanggal tidak membeku saat launcher terbuka. */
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
