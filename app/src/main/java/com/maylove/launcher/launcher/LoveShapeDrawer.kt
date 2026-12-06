package com.maylove.launcher.launcher

import android.content.Context
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.maylove.launcher.apps.AppInfo
import com.maylove.launcher.settings.LauncherSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** Durasi satu siklus denyut (lub-dub + istirahat), ms. */
private const val HEART_CYCLE_MS = 1250

/**
 * Love Shape Interface — ikon aplikasi tersusun mengikuti bentuk hati.
 * Favorit di pusat; cahaya pink/merah; denyut jantung lembut.
 */
@Composable
internal fun LoveShapeDrawer(
    apps: List<AppInfo>,
    favoritePackages: Set<String>,
    settings: LauncherSettings,
    counts: Map<String, Int>,
    onLaunch: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onHide: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ordered = remember(apps, favoritePackages) {
        val favs = apps.filter { it.packageName in favoritePackages }
        val others = apps.filter { it.packageName !in favoritePackages }
        favs + others
    }
    val favCount = ordered.count { it.packageName in favoritePackages }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val widthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val heightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val side = min(widthPx, heightPx) * 0.92f
        val iconPx = iconSizeForCount(ordered.size, side)
        val iconDp = with(density) { iconPx.toDp() }

        val slots = remember(ordered.size, widthPx, heightPx, iconPx) {
            generateHeartSlots(
                count = ordered.size,
                centerFavoriteCount = favCount.coerceAtMost(ordered.size),
                width = widthPx,
                height = heightPx,
                iconSize = iconPx,
                margin = iconPx * 0.55f
            )
        }

        // Denyut jantung lub-dub: kontraksi cepat ganda + istirahat (siklus ~1,25 dtk).
        val pulse = rememberInfiniteTransition(label = "heart-pulse")
        val beat by pulse.animateFloat(
            initialValue = 1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = keyframes {
                    durationMillis = HEART_CYCLE_MS
                    // baseline
                    1.00f at 0
                    // LUB — detak kuat
                    1.055f at 90 using FastOutSlowInEasing
                    0.985f at 160 using FastOutSlowInEasing
                    // jeda singkat
                    1.00f at 200
                    // DUB — detak kedua, lebih lembut
                    1.032f at 280 using FastOutSlowInEasing
                    1.00f at 360 using FastOutSlowInEasing
                    // diastole / istirahat
                    1.00f at HEART_CYCLE_MS
                },
                repeatMode = RepeatMode.Restart
            ),
            label = "beat"
        )
        val glowPulse by pulse.animateFloat(
            initialValue = 0.45f,
            targetValue = 0.45f,
            animationSpec = infiniteRepeatable(
                animation = keyframes {
                    durationMillis = HEART_CYCLE_MS
                    0.45f at 0
                    0.95f at 90 using FastOutSlowInEasing
                    0.50f at 160
                    0.55f at 200
                    0.78f at 280 using FastOutSlowInEasing
                    0.45f at 360
                    0.45f at HEART_CYCLE_MS
                },
                repeatMode = RepeatMode.Restart
            ),
            label = "glow"
        )
        // Gelombang radial yang mekar setelah tiap detak.
        val wave by pulse.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(HEART_CYCLE_MS, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wave"
        )

        val pink = Color(0xFFFF8AB4)
        val deepRed = Color(0xFFE91E63)
        val accent = Color(settings.themeAccent)

        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = beat
                    scaleY = beat
                    transformOrigin = TransformOrigin(0.5f, 0.48f)
                }
                .drawBehind {
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.48f
                    val base = min(size.width, size.height) * 0.42f
                    // Gelombang 1 (setelah LUB)
                    val w1 = ((wave - 0.05f).coerceIn(0f, 0.45f) / 0.45f)
                    if (w1 > 0f && w1 < 1f) {
                        val rr = base * (0.55f + w1 * 0.85f)
                        drawCircle(
                            color = pink.copy(alpha = (1f - w1) * 0.22f * glowPulse),
                            radius = rr,
                            center = Offset(cx, cy)
                        )
                    }
                    // Gelombang 2 (setelah DUB)
                    val w2 = ((wave - 0.22f).coerceIn(0f, 0.45f) / 0.45f)
                    if (w2 > 0f && w2 < 1f) {
                        val rr = base * (0.50f + w2 * 0.75f)
                        drawCircle(
                            color = deepRed.copy(alpha = (1f - w2) * 0.16f * glowPulse),
                            radius = rr,
                            center = Offset(cx, cy)
                        )
                    }
                    // Halo merah muda luar
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                pink.copy(alpha = 0.24f * glowPulse),
                                deepRed.copy(alpha = 0.11f * glowPulse),
                                Color.Transparent
                            ),
                            center = Offset(cx, cy),
                            radius = base * 1.35f
                        ),
                        radius = base * 1.35f,
                        center = Offset(cx, cy)
                    )
                    // Inti cahaya merah
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                deepRed.copy(alpha = 0.30f * glowPulse),
                                pink.copy(alpha = 0.14f * glowPulse),
                                Color.Transparent
                            ),
                            center = Offset(cx, cy - base * 0.05f),
                            radius = base * 0.72f
                        ),
                        radius = base * 0.72f,
                        center = Offset(cx, cy - base * 0.05f)
                    )
                }
        ) {
            ordered.forEachIndexed { index, app ->
                val slot = slots.getOrNull(index) ?: return@forEachIndexed
                LoveAppIcon(
                    app = app,
                    isFavorite = app.packageName in favoritePackages,
                    settings = settings,
                    notificationCount = counts[app.packageName] ?: 0,
                    size = iconDp,
                    accent = accent,
                    onLaunch = { onLaunch(app.packageName) },
                    onToggleFavorite = { onToggleFavorite(app.packageName) },
                    onHide = { onHide(app.packageName) },
                    modifier = Modifier.offset {
                        IntOffset(
                            (slot.x - iconPx / 2f).roundToInt(),
                            (slot.y - iconPx / 2f).roundToInt()
                        )
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LoveAppIcon(
    app: AppInfo,
    isFavorite: Boolean,
    settings: LauncherSettings,
    notificationCount: Int,
    size: Dp,
    accent: Color,
    onLaunch: () -> Unit,
    onToggleFavorite: () -> Unit,
    onHide: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var menuOpen by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val icon by produceState<ImageBitmap?>(initialValue = null, app.packageName) {
        value = withContext(Dispatchers.IO) { IconCache.get(context, app.packageName) }
    }
    val shape = RoundedCornerShape(14.dp)

    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .fillMaxSize()
                .then(
                    if (isFavorite) {
                        Modifier.shadow(
                            10.dp,
                            shape,
                            clip = false,
                            ambientColor = Color(0xFFFF8AB4),
                            spotColor = Color(0xFFE91E63)
                        )
                    } else Modifier
                )
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x33FFFFFF), Color(0x14FFFFFF))
                    )
                )
                .border(
                    width = if (isFavorite) 1.4.dp else 0.7.dp,
                    brush = if (isFavorite) {
                        Brush.linearGradient(listOf(Color(0xFFFF8AB4), Color(0xFFE91E63)))
                    } else {
                        Brush.linearGradient(listOf(Color(0x40FFFFFF), Color(0x18FFFFFF)))
                    },
                    shape = shape
                )
                .combinedClickable(
                    interactionSource = interaction,
                    indication = null,
                    onClick = {
                        if (settings.allowHaptic) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onLaunch()
                    },
                    onLongClick = {
                        if (settings.allowHaptic) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        menuOpen = true
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            icon?.let { bmp ->
                Image(
                    bitmap = bmp,
                    contentDescription = app.label,
                    modifier = Modifier.size(size * 0.92f)
                )
            }
        }
        if (notificationCount > 0) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .size(9.dp)
                    .shadow(4.dp, CircleShape, clip = false, ambientColor = accent, spotColor = accent)
                    .clip(CircleShape)
                    .background(accent)
            )
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text(if (isFavorite) "Hapus dari favorit" else "Tambah ke favorit") },
                onClick = { menuOpen = false; onToggleFavorite() }
            )
            DropdownMenuItem(
                text = { Text("Sembunyikan dari daftar") },
                onClick = { menuOpen = false; onHide() }
            )
            DropdownMenuItem(
                text = { Text("Info aplikasi") },
                onClick = {
                    menuOpen = false
                    openAppInfo(context, app.packageName)
                }
            )
        }
    }
}

/** Buka halaman detail aplikasi sistem. */
private fun openAppInfo(context: Context, packageName: String) {
    try {
        context.startActivity(
            android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = android.net.Uri.parse("package:$packageName")
                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    } catch (_: Exception) {
    }
}

private fun iconSizeForCount(count: Int, sidePx: Float): Float {
    if (count <= 0) return sidePx * 0.12f
    // Perkiraan: hati mengisi ~0.55 area persegi; bagi slot secara kasar.
    val area = sidePx * sidePx * 0.52f
    val raw = sqrt(area / count.coerceAtLeast(1)) * 0.82f
    return raw.coerceIn(sidePx * 0.045f, sidePx * 0.14f)
}

/**
 * Titik slot di dalam bentuk hati.
 * Favorit mendapat slot terdekat ke pusat hati; sisanya mengisi cincin luar.
 */
internal fun generateHeartSlots(
    count: Int,
    centerFavoriteCount: Int,
    width: Float,
    height: Float,
    iconSize: Float,
    margin: Float
): List<Offset> {
    if (count <= 0) return emptyList()

    val cx = width * 0.5f
    val cy = height * 0.48f
    val scaleX = (width - margin * 2f) * 0.42f
    val scaleY = (height - margin * 2f) * 0.40f

    // Kandidat: cincin parametrik hati dari dalam → luar.
    val candidates = ArrayList<Offset>(count * 3)
    val rings = (6 + count / 8).coerceIn(6, 18)
    for (ring in 0 until rings) {
        val radius = (ring + 0.35f) / rings // 0..1
        val pointsOnRing = (6 + ring * 3).coerceAtLeast(6)
        for (i in 0 until pointsOnRing) {
            val t = (i.toFloat() / pointsOnRing) * (2f * PI.toFloat())
            val hp = heartNorm(t)
            // Sedikit rotasi per ring agar tidak sejajar kaku.
            val rot = ring * 0.11f
            val xr = hp.x * cos(rot) - hp.y * sin(rot)
            val yr = hp.x * sin(rot) + hp.y * cos(rot)
            candidates += Offset(cx + xr * scaleX * radius, cy + yr * scaleY * radius)
        }
    }
    // Titik pusat untuk favorit.
    candidates += Offset(cx, cy)
    candidates += Offset(cx, cy - iconSize * 0.35f)
    candidates += Offset(cx - iconSize * 0.4f, cy + iconSize * 0.15f)
    candidates += Offset(cx + iconSize * 0.4f, cy + iconSize * 0.15f)

    // Urutkan dari pusat ke luar.
    val sorted = candidates.distinctBy {
        // grid kasar agar tidak tumpang tindih ekstrem
        val gx = (it.x / (iconSize * 0.72f)).roundToInt()
        val gy = (it.y / (iconSize * 0.72f)).roundToInt()
        gx to gy
    }.sortedBy { hypot(it.x - cx, it.y - cy) }

    if (sorted.isEmpty()) return List(count) { Offset(cx, cy) }

    // Favorit: slot terdalam; non-favorit: sisanya berurutan keluar.
    val centerSlots = sorted.take(centerFavoriteCount.coerceAtLeast(0))
    val outerSlots = sorted.drop(centerFavoriteCount.coerceAtLeast(0))
    val result = ArrayList<Offset>(count)
    result.addAll(centerSlots)
    result.addAll(outerSlots)
    while (result.size < count) {
        // Cadangan: sebarkan di cincin luar.
        val t = (result.size.toFloat() / count) * (2f * PI.toFloat())
        val hp = heartNorm(t)
        result += Offset(cx + hp.x * scaleX * 0.92f, cy + hp.y * scaleY * 0.92f)
    }
    return result.take(count)
}

/** Hati parametrik dinormalisasi ke kisaran ~[-1, 1]. */
private fun heartNorm(t: Float): Offset {
    val s = sin(t.toDouble())
    val c = cos(t.toDouble())
    val x = 16.0 * s * s * s
    val y = -(13.0 * c - 5.0 * cos(2.0 * t) - 2.0 * cos(3.0 * t) - cos(4.0 * t))
    // Bounding kasar: x∈[-16,16], y∈[-17,12] → normalisasi.
    return Offset((x / 16.0).toFloat(), (y / 17.0).toFloat())
}
