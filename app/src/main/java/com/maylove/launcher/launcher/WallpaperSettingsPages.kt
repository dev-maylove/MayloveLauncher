package com.maylove.launcher.launcher

import android.content.ComponentName
import android.content.Intent
import android.app.WallpaperManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.material3.Button
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.maylove.launcher.settings.LauncherSettings
import com.maylove.launcher.ui.Text
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal data class WallpaperCategory(val name: String, val colors: List<Color>, val style: String)

@Composable
internal fun WallpaperPickerPage(settings: LauncherSettings, onBack: () -> Unit) {
    val context = LocalContext.current
    var pendingUri by remember { mutableStateOf<String?>(null) }
    var previewIndex by remember { mutableStateOf<Int?>(null) }
    var previewPhoto by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun releaseWallpaper(old: String?) {
        WallpaperImageStore.releasePersistableGrant(context, old)
        WallpaperImageStore.deletePrivateCopy(context, old)
    }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) { pendingUri = uri.toString(); previewPhoto = true }
    }
    val categories = remember {
        listOf(
            WallpaperCategory("Aurora", listOf(Color(0xFF120C2C), Color(0xFF542C91)), "Aurora · Premium"),
            WallpaperCategory("Ocean", listOf(Color(0xFF071B32), Color(0xFF00A6A6)), "Ocean · Premium"),
            WallpaperCategory("Rose", listOf(Color(0xFF2B0A1E), Color(0xFFE45B91)), "Rose · Premium"),
            WallpaperCategory("Graphite", listOf(Color(0xFF101820), Color(0xFF536878)), "Graphite · Minimal"),
            WallpaperCategory("Amber", listOf(Color(0xFF25120B), Color(0xFFC17A3A)), "Amber · Warm"),
            WallpaperCategory("Blue Hour", listOf(Color(0xFF07152C), Color(0xFF4169E1)), "Blue Hour · Night"),
            WallpaperCategory("Forest", listOf(Color(0xFF0A251C), Color(0xFF62A878)), "Forest · Nature"),
            WallpaperCategory("Lavender", listOf(Color(0xFF1B1238), Color(0xFFB18CFF)), "Lavender · Dream"),
            WallpaperCategory("Desert", listOf(Color(0xFF29130B), Color(0xFFEA9B54)), "Desert · Warm"),
            WallpaperCategory("Midnight", listOf(Color(0xFF080D20), Color(0xFF263D7A)), "Midnight · Dark"),
            WallpaperCategory("Candy", listOf(Color(0xFF320D35), Color(0xFFFF77B7)), "Candy · Pastel"),
            WallpaperCategory("Glacier", listOf(Color(0xFF061C29), Color(0xFF4DD0E1)), "Glacier · Cool"),
            WallpaperCategory("Monochrome", listOf(Color(0xFF171717), Color(0xFF777777)), "Monochrome · Minimal"),
            WallpaperCategory("Gold", listOf(Color(0xFF281C0A), Color(0xFFD5B76A)), "Gold · Luxury"),
            WallpaperCategory("Indigo", listOf(Color(0xFF0D1830), Color(0xFF6574CD)), "Indigo · Modern"),
            WallpaperCategory("Velvet", listOf(Color(0xFF1A0C26), Color(0xFF734B6D)), "Velvet · Premium")
        )
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp).verticalScroll(rememberScrollState())) {
        SubPageHeader("Wallpaper Studio", onBack)
        Text("Pilih gaya, lihat preview, lalu terapkan. Semua pilihan tersimpan di perangkat.",
            color = SettingsMuted, fontSize = 12.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(SettingsCard)
            .clickable {
                val liveIntent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
                    putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                        ComponentName(context, MayLoveLiveWallpaperService::class.java))
                }
                runCatching { context.startActivity(liveIntent) }.onFailure {
                    Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Preview live wallpaper tidak tersedia di perangkat ini"), Toast.LENGTH_SHORT).show()
                }
            }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.PlayArrow, null, tint = SettingsAccent, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Live wallpaper Android", color = SettingsText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text("Aurora bergerak · buka preview sistem Android", color = SettingsMuted, fontSize = 11.sp)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = SettingsMuted)
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(SettingsCard)
            .clickable { photoPicker.launch(arrayOf("image/*")) }.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Image, null, tint = SettingsAccent, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Pilih foto dari galeri", color = SettingsText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text("Gunakan gambar pribadi", color = SettingsMuted, fontSize = 11.sp)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = SettingsMuted)
        }
        Spacer(Modifier.height(18.dp))
        Text("Koleksi MaYLove Premium", color = SettingsText, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Text("16 gaya visual · gradient artistik · animasi opsional", color = SettingsMuted, fontSize = 11.sp)
        Spacer(Modifier.height(12.dp))
        // Kisi biasa: tingginya mengikuti isi di semua ukuran layar (halaman sudah bisa digulir).
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            categories.withIndex().chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEach { (index, cat) ->
                        Column(Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(SettingsCard)
                            .clickable { previewIndex = index; previewPhoto = false }) {
                            Box(Modifier.fillMaxWidth().aspectRatio(1.28f).background(Brush.verticalGradient(cat.colors))) {
                                Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color.White.copy(alpha=.20f), Color.Transparent))))
                                Text("PREVIEW", color = Color.White.copy(alpha=.75f), fontSize = 9.sp,
                                    modifier = Modifier.align(Alignment.TopEnd).padding(9.dp))
                            }
                            Text(cat.name, color = SettingsText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(start=11.dp, top=8.dp))
                            Text(cat.style, color = SettingsMuted, fontSize = 10.sp,
                                modifier = Modifier.padding(start=11.dp, bottom=10.dp))
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Text("Personalisasi wallpaper", color = SettingsText, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Text("Blur  ${settings.wallpaperBlur.toInt()} dp", color = SettingsMuted, fontSize = 12.sp)
        Slider(value = settings.wallpaperBlur, onValueChange = settings::updateWallpaperBlur, valueRange = 0f..24f)
        Text("Kecerahan  ${(settings.wallpaperBrightness * 100).toInt()}%", color = SettingsMuted, fontSize = 12.sp)
        Slider(value = settings.wallpaperBrightness, onValueChange = settings::updateWallpaperBrightness, valueRange = .35f..1.5f)
        Text("Transparansi ikon  ${(settings.iconOpacity * 100).toInt()}%", color = SettingsMuted, fontSize = 12.sp)
        Slider(value = settings.iconOpacity, onValueChange = settings::updateIconOpacity, valueRange = .25f..1f)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            SettingsSwitchRow("Ikon tema", "Warnai ikon aplikasi yang mendukung monochrome dengan warna tema", settings.themedIcons, settings::updateThemedIcons)
        }
        SettingsSwitchRow("Animasi wallpaper", "Gerakan cahaya lembut di latar launcher", settings.wallpaperMotion, settings::updateWallpaperMotion)
        SettingsSwitchRow("Parallax sensor", "Latar mengikuti kemiringan perangkat", settings.wallpaperParallax, settings::updateWallpaperParallax)
        SettingsSwitchRow(
            "Kurangi gerakan",
            "Matikan parallax/animasi berat untuk perangkat lemah atau preferensi aksesibilitas",
            settings.reduceMotion,
            settings::updateReduceMotion
        )
        if (settings.customWallpaperUri != null || settings.wallpaperPreset >= 0) {
            Text("Kembalikan wallpaper bawaan", color = SettingsAccent, modifier = Modifier.clickable {
                releaseWallpaper(settings.customWallpaperUri)
                settings.updateWallpaperUri(null); settings.updateWallpaperPreset(-1)
                WallpaperImageStore.cleanupOrphanedPrivateCopies(context.applicationContext, null)
            }.padding(vertical=14.dp))
        }
        Spacer(Modifier.height(24.dp))
    }

    pendingUri?.takeIf { previewPhoto }?.let { photoUri ->
        WallpaperPhotoEditorDialog(
            uriText = photoUri,
            onDismiss = { previewPhoto = false; pendingUri = null },
            onApply = { scale, offsetX, offsetY, viewport ->
                val previous = settings.customWallpaperUri
                previewPhoto = false
                pendingUri = null
                scope.launch {
                    val stored = withContext(Dispatchers.IO) {
                        WallpaperImageStore.persistCropped(
                            context.applicationContext, Uri.parse(photoUri), scale,
                            offsetX, offsetY, viewport.width, viewport.height
                        )
                    }?.toString()
                    if (stored != null) {
                        // updateWallpaperUri() already selects the custom-photo mode and
                        // persists preset=-1. Calling updateWallpaperPreset(-1) here would
                        // clear the just-saved URI and silently restore the default artwork.
                        settings.updateWallpaperUri(stored)
                        if (previous != stored) releaseWallpaper(previous)
                        WallpaperImageStore.cleanupOrphanedPrivateCopies(
                            context.applicationContext,
                            stored
                        )
                    }
                    Toast.makeText(context, com.maylove.launcher.ui.localizedUiText(
                        if (stored != null) "Wallpaper diterapkan" else "Gagal memakai foto ini"
                    ), Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    previewIndex?.takeIf { !previewPhoto }?.let { rawIndex ->
        val index = rawIndex.coerceIn(categories.indices)
        val cat = categories[index]
        WallpaperPresetPreviewDialog(
            category = cat,
            onDismiss = { previewIndex = null },
            onApply = {
                previewIndex = null
                val previous = settings.customWallpaperUri
                settings.updateWallpaperUri(null)
                settings.updateWallpaperPreset(index)
                releaseWallpaper(previous)
                Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Wallpaper diterapkan"), Toast.LENGTH_SHORT).show()
            }
        )
    }

}

@Composable
private fun WallpaperPresetPreviewDialog(
    category: WallpaperCategory,
    onDismiss: () -> Unit,
    onApply: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogView = LocalView.current
        DisposableEffect(dialogView) {
            val window = (dialogView.parent as? DialogWindowProvider)?.window
            val controller = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
            controller?.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller?.hide(WindowInsetsCompat.Type.systemBars())
            onDispose { controller?.show(WindowInsetsCompat.Type.systemBars()) }
        }
        androidx.activity.compose.BackHandler(enabled = true, onBack = onDismiss)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(category.colors))) {
            Box(
                Modifier.fillMaxSize().background(
                    Brush.radialGradient(
                        listOf(Color.White.copy(alpha = .24f), Color.Transparent),
                        radius = 1100f
                    )
                )
            )
            // Simulated home-screen content makes the preview representative of the launcher.
            Column(
                Modifier.fillMaxSize().padding(horizontal = 30.dp).statusBarsPadding()
                    .padding(top = 42.dp, bottom = 26.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    ToolbarIcon(Icons.AutoMirrored.Filled.ArrowBack, "Kembali", onClick = onDismiss)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Preview wallpaper", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                        Text(category.name, color = Color.White.copy(alpha = .78f), fontSize = 12.sp)
                    }
                }
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
                    Text("9:41", color = Color.White, fontSize = 48.sp, fontWeight = FontWeight.Light)
                    Text("Kamis, 17 Desember", color = Color.White.copy(alpha = .8f), fontSize = 13.sp)
                    Spacer(Modifier.height(42.dp))
                    listOf("WhatsApp", "Chrome", "Kamera", "Musik").forEach { app ->
                        Text(app, color = Color.White.copy(alpha = .9f), fontSize = 18.sp,
                            modifier = Modifier.padding(vertical = 9.dp))
                    }
                }
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("MaYlove Launcher", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(20.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        androidx.compose.material3.OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = .7f))
                        ) { Text("Batal", color = Color.White) }
                        androidx.compose.material3.Button(
                            onClick = onApply,
                            modifier = Modifier.weight(1f),
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                containerColor = Color.White, contentColor = Color(0xFF24133A)
                            )
                        ) { Text("Terapkan") }
                    }
                }
            }
        }
    }
}

@Composable
private fun WallpaperPhotoEditorDialog(
    uriText: String,
    onDismiss: () -> Unit,
    onApply: (Float, Float, Float, IntSize) -> Unit
) {
    val context = LocalContext.current
    // Keep loading and decode failure distinct: a broken/provider-revoked URI must
    // not leave the editor showing an endless "Loading photo…" state.
    val bitmapResult by androidx.compose.runtime.produceState<Result<android.graphics.Bitmap?>?>(null, uriText) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                // EXIF-aware decode keeps editor orientation consistent with final crop.
                val uri = Uri.parse(uriText)
                val (reqW, reqH) = WallpaperImageStore.screenRequestSize(context, qualityFactor = WallpaperImageStore.homeWallpaperQualityFactor(context))
                WallpaperImageStore.decodeOrientedBitmap(
                    context,
                    uri,
                    maxEdge = maxOf(reqW, reqH)
                )
            }
        }
    }
    val bitmap = bitmapResult?.getOrNull()
    var scale by remember(uriText) { mutableStateOf(1f) }
    var offsetX by remember(uriText) { mutableStateOf(0f) }
    var offsetY by remember(uriText) { mutableStateOf(0f) }
    var viewport by remember(uriText) { mutableStateOf(IntSize.Zero) }
    val gestureState = rememberTransformableState { zoom, pan, _ ->
        val nextScale = (scale * zoom).coerceIn(1f, 5f)
        scale = nextScale
        val maxX = viewport.width * (nextScale - 1f) / 2f
        val maxY = viewport.height * (nextScale - 1f) / 2f
        offsetX = (offsetX + pan.x).coerceIn(-maxX, maxX)
        offsetY = (offsetY + pan.y).coerceIn(-maxY, maxY)
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(
        usePlatformDefaultWidth = false,
        decorFitsSystemWindows = false
    )) {
        val dialogView = LocalView.current
        DisposableEffect(dialogView) {
            val window = (dialogView.parent as? DialogWindowProvider)?.window
            val controller = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
            controller?.systemBarsBehavior =
                androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller?.hide(WindowInsetsCompat.Type.systemBars())
            onDispose { controller?.show(WindowInsetsCompat.Type.systemBars()) }
        }
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            val loaded = bitmap
            if (loaded != null) {
                Image(
                    bitmap = loaded.asImageBitmap(), contentDescription = "Atur posisi wallpaper",
                    contentScale = ContentScale.Crop,
                    filterQuality = androidx.compose.ui.graphics.FilterQuality.High,
                    modifier = Modifier.fillMaxSize()
                        .onSizeChanged { viewport = it }
                        // Gestur harus di luar graphicsLayer: di dalamnya geseran ikut dibagi
                        // skala, sehingga foto makin lambat mengikuti jari saat di-zoom.
                        .transformable(gestureState)
                        .graphicsLayer {
                            scaleX = scale; scaleY = scale
                            translationX = offsetX; translationY = offsetY
                        }
                )
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        if (bitmapResult == null) "Memuat foto…" else "Tidak dapat memuat foto",
                        color = Color.White
                    )
                }
            }
            // Soft scrims keep controls readable without shrinking the wallpaper preview.
            Box(Modifier.fillMaxWidth().height(150.dp).align(Alignment.TopCenter)
                .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha=.62f), Color.Transparent))))
            Box(Modifier.fillMaxWidth().height(190.dp).align(Alignment.BottomCenter)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha=.78f)))))
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal=18.dp, vertical=12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                ToolbarIcon(Icons.AutoMirrored.Filled.ArrowBack, "Kembali", onClick = onDismiss)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Atur wallpaper", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                    Text("Geser untuk memindahkan · cubit untuk zoom", color = Color.White.copy(alpha=.8f), fontSize = 11.sp)
                }
                TextButton(onClick = { scale = 1f; offsetX = 0f; offsetY = 0f }) {
                    Text("Reset", color = Color.White)
                }
            }
            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Zoom ${(scale * 100).toInt()}%", color = Color.White, fontSize = 12.sp)
                Slider(
                    value = scale,
                    onValueChange = { value ->
                        // Batasi offset ke ruang geser skala baru; tanpa ini zoom-out lewat slider
                        // meninggalkan gambar di luar bingkai dan hasil crop punya tepi hitam.
                        scale = value
                        val maxX = viewport.width * (value - 1f) / 2f
                        val maxY = viewport.height * (value - 1f) / 2f
                        offsetX = offsetX.coerceIn(-maxX, maxX)
                        offsetY = offsetY.coerceIn(-maxY, maxY)
                    },
                    valueRange = 1f..5f
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Batal", color = Color.White, fontSize = 16.sp)
                    }
                    androidx.compose.material3.Button(
                        onClick = { if (loaded != null && viewport.width > 0 && viewport.height > 0) onApply(scale, offsetX, offsetY, viewport) },
                        enabled = loaded != null && viewport.width > 0 && viewport.height > 0,
                        modifier = Modifier.weight(1f)
                    ) { Text("Terapkan", fontSize = 16.sp) }
                }
            }
        }
    }
}

@Composable
internal fun SettingsSwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical=6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = SettingsText, fontSize = 14.sp)
            Text(subtitle, color = SettingsMuted, fontSize = 11.sp)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
