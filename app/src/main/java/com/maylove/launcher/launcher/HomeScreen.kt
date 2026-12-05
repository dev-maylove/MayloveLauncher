package com.maylove.launcher.launcher

import android.text.format.DateFormat as AndroidDateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maylove.launcher.apps.AppInfo
import com.maylove.launcher.settings.LauncherSettings
import kotlinx.coroutines.delay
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
                            "Belum ada favorit.\nSentuh atau geser huruf di kiri untuk membuka daftar aplikasi,\nlalu tahan aplikasi → Tambah ke favorit.",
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

        // Indeks alfabet di TEPI KIRI. Geser untuk memilih huruf; lepas jari untuk membuka All Apps.
        if (alphabet.isNotEmpty()) {
            AlphabetIndex(
                letters = alphabet,
                hapticEnabled = settings.allowHaptic,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight(0.5f)
                    .padding(start = 2.dp, top = 8.dp, bottom = 8.dp)
                    .width(30.dp),
                onCommit = { letter -> onOpenLetter(letter) }
            )
        }

        Text(
            "Pengaturan",
            color = Color(0x55FFFFFF),
            fontSize = 11.sp,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 0.dp, end = 6.dp)
                .heightIn(min = 48.dp)
                .clickable { onOpenSettings() }
                .padding(horizontal = 12.dp, vertical = 14.dp)
        )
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
