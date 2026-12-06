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

/** Durasi satu siklus efek salju lembut, ms. */
private const val SNOW_CYCLE_MS = 2800

/**
 * Love Shape Interface — ikon aplikasi tersusun mengikuti bentuk hati yang jelas.
 * Favorit di pusat/lobus; cahaya lembut; efek denyut diganti partikel salju halus.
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
        val side = min(widthPx, heightPx) * 0.94f
        val iconPx = iconSizeForCount(ordered.size, side)
        val iconDp = with(density) { iconPx.toDp() }

        val slots = remember(ordered.size, widthPx, heightPx, iconPx) {
            generateHeartSlots(
                count = ordered.size,
                centerFavoriteCount = favCount.coerceAtMost(ordered.size),
                width = widthPx,
                height = heightPx,
                iconSize = iconPx,
                margin = iconPx * 0.48f
            )
        }

        // Efek salju lembut: partikel jatuh pelan + kilau opacity, bukan denyut jantung kuat.
        val snow = rememberInfiniteTransition(label = "snow-pulse")
        val snowPhase by snow.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(SNOW_CYCLE_MS, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "snowPhase"
        )
        val softGlow by snow.animateFloat(
            initialValue = 0.55f,
            targetValue = 0.55f,
            animationSpec = infiniteRepeatable(
                animation = keyframes {
                    durationMillis = SNOW_CYCLE_MS
                    0.55f at 0
                    0.85f at (SNOW_CYCLE_MS * 0.35f).toInt() using FastOutSlowInEasing
                    0.60f at (SNOW_CYCLE_MS * 0.55f).toInt()
                    0.90f at (SNOW_CYCLE_MS * 0.78f).toInt() using FastOutSlowInEasing
                    0.55f at SNOW_CYCLE_MS
                },
                repeatMode = RepeatMode.Restart
            ),
            label = "softGlow"
        )
        // Scale sangat lembut agar tidak "detak jantung" lagi.
        val gentleScale by snow.animateFloat(
            initialValue = 1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = keyframes {
                    durationMillis = SNOW_CYCLE_MS
                    1.00f at 0
                    1.012f at (SNOW_CYCLE_MS * 0.4f).toInt() using FastOutSlowInEasing
                    1.00f at (SNOW_CYCLE_MS * 0.7f).toInt()
                    1.00f at SNOW_CYCLE_MS
                },
                repeatMode = RepeatMode.Restart
            ),
            label = "gentleScale"
        )

        val pink = Color(0xFFFF8AB4)
        val softWhite = Color(0xFFF0F7FF)
        val iceBlue = Color(0xFFB8D4FF)
        val accent = Color(settings.themeAccent)

        // Seed partikel salju (deterministik per ukuran layar)
        val flakes = remember(widthPx, heightPx) {
            val n = 22
            List(n) { i ->
                val seed = (i * 9973 + 13) % 10000
                SnowFlake(
                    baseX = ((seed % 1000) / 1000f),
                    baseY = ((seed / 1000 % 1000) / 1000f),
                    size = 1.6f + (seed % 7) * 0.55f,
                    speed = 0.18f + (seed % 5) * 0.04f,
                    drift = ((seed % 11) - 5) * 0.012f,
                    phase = (seed % 100) / 100f
                )
            }
        }

        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = gentleScale
                    scaleY = gentleScale
                    transformOrigin = TransformOrigin(0.5f, 0.46f)
                }
                .drawBehind {
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.46f
                    val base = min(size.width, size.height) * 0.48f

                    // Halo lembut putih-biru (nuansa salju) + sedikit pink love
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                softWhite.copy(alpha = 0.22f * softGlow),
                                iceBlue.copy(alpha = 0.12f * softGlow),
                                pink.copy(alpha = 0.08f * softGlow),
                                Color.Transparent
                            ),
                            center = Offset(cx, cy),
                            radius = base * 1.45f
                        ),
                        radius = base * 1.45f,
                        center = Offset(cx, cy)
                    )
                    // Inti lembut
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                softWhite.copy(alpha = 0.18f * softGlow),
                                pink.copy(alpha = 0.10f * softGlow),
                                Color.Transparent
                            ),
                            center = Offset(cx, cy - base * 0.06f),
                            radius = base * 0.68f
                        ),
                        radius = base * 0.68f,
                        center = Offset(cx, cy - base * 0.06f)
                    )

                    // Partikel salju jatuh pelan di sekitar bentuk hati
                    flakes.forEach { flake ->
                        val localPhase = (snowPhase + flake.phase) % 1f
                        val fy = (flake.baseY + localPhase * flake.speed * 1.6f) % 1.15f
                        val fx = flake.baseX + sin((localPhase * 2f * PI + flake.phase).toDouble()).toFloat() * flake.drift * 3.5f
                        // Hanya gambar di sekitar area hati (mengurangi noise di tepi layar)
                        val px = cx + (fx - 0.5f) * base * 2.1f
                        val py = cy - base * 0.75f + fy * base * 1.9f
                        val alpha = when {
                            fy < 0.08f -> fy / 0.08f
                            fy > 0.92f -> (1.15f - fy) / 0.23f
                            else -> 0.55f + 0.35f * softGlow
                        }.coerceIn(0f, 0.85f)
                        if (alpha > 0.02f) {
                            val r = flake.size * (0.85f + 0.25f * softGlow)
                            // titik salju utama
                            drawCircle(
                                color = softWhite.copy(alpha = alpha * 0.9f),
                                radius = r,
                                center = Offset(px, py)
                            )
                            // kilau kecil
                            drawCircle(
                                color = iceBlue.copy(alpha = alpha * 0.45f),
                                radius = r * 0.45f,
                                center = Offset(px - r * 0.2f, py - r * 0.15f)
                            )
                        }
                    }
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

private data class SnowFlake(
    val baseX: Float,
    val baseY: Float,
    val size: Float,
    val speed: Float,
    val drift: Float,
    val phase: Float
)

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
    // Hati mengisi ~0.48–0.55 area; ikon sedikit lebih besar agar siluet hati terbaca.
    val area = sidePx * sidePx * 0.48f
    val raw = sqrt(area / count.coerceAtLeast(1)) * 0.88f
    return raw.coerceIn(sidePx * 0.052f, sidePx * 0.145f)
}

/**
 * Titik slot mengikuti siluet hati yang jelas.
 * - Jumlah kecil (≤14): ikon diletakkan di outline hati agar bentuk "love" langsung terlihat.
 * - Jumlah sedang/besar: outline + isi interior, favorit di dekat pusat/lobus atas.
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
    val cy = height * 0.46f
    // Skala lebih besar agar hati memenuhi area tengah dengan jelas.
    val scaleX = (width - margin * 2f) * 0.48f
    val scaleY = (height - margin * 2f) * 0.46f

    val minDist = iconSize * 0.92f
    val result = ArrayList<Offset>(count)

    fun canPlace(p: Offset): Boolean {
        for (existing in result) {
            if (hypot(p.x - existing.x, p.y - existing.y) < minDist) return false
        }
        return true
    }

    // 1) Outline utama — prioritas tinggi agar bentuk hati selalu terbaca.
    val outlineCount = when {
        count <= 6 -> count
        count <= 14 -> (count * 0.85f).roundToInt().coerceAtLeast(count - 2)
        else -> (count * 0.55f).roundToInt().coerceIn(10, 22)
    }
    val outlinePoints = ArrayList<Offset>(outlineCount + 4)
    for (i in 0 until outlineCount) {
        // Sampling non-uniform sedikit lebih padat di lobus atas & ujung bawah.
        val t = (i.toFloat() / outlineCount) * (2f * PI.toFloat())
        val hp = heartNorm(t)
        // Radius outline ~0.88–1.0
        val r = 0.90f + 0.08f * sin(t * 2f)
        outlinePoints += Offset(cx + hp.x * scaleX * r, cy + hp.y * scaleY * r)
    }
    // Tambah sedikit titik di ujung lobus & titik bawah agar siluet tajam.
    listOf(0.15f, 0.85f, 1.55f, 4.70f).forEach { t ->
        val hp = heartNorm(t)
        outlinePoints += Offset(cx + hp.x * scaleX * 0.96f, cy + hp.y * scaleY * 0.96f)
    }

    // Urutkan outline dari atas ke bawah lalu kiri-kanan agar distribusi merata.
    outlinePoints.sortWith(compareBy({ it.y }, { it.x }))
    for (p in outlinePoints) {
        if (result.size >= count) break
        if (canPlace(p)) result += p
    }

    // 2) Interior rings (dari luar ke dalam) untuk sisa slot.
    if (result.size < count) {
        val rings = 5
        for (ring in rings downTo 1) {
            val radius = ring / (rings + 0.6f) // 0.15 .. ~0.85
            val pointsOnRing = (8 + (rings - ring) * 3).coerceAtLeast(8)
            val ringPts = ArrayList<Offset>(pointsOnRing)
            for (i in 0 until pointsOnRing) {
                val t = (i.toFloat() / pointsOnRing) * (2f * PI.toFloat()) + ring * 0.17f
                val hp = heartNorm(t)
                ringPts += Offset(cx + hp.x * scaleX * radius, cy + hp.y * scaleY * radius)
            }
            // Acak ringan urutan agar tidak selalu mengisi sisi yang sama dulu.
            ringPts.shuffle()
            for (p in ringPts) {
                if (result.size >= count) break
                if (canPlace(p)) result += p
            }
            if (result.size >= count) break
        }
    }

    // 3) Titik pusat / favorit (jika masih kosong atau untuk memastikan ada di tengah).
    val centerCandidates = listOf(
        Offset(cx, cy),
        Offset(cx, cy - iconSize * 0.38f),
        Offset(cx - iconSize * 0.42f, cy + iconSize * 0.12f),
        Offset(cx + iconSize * 0.42f, cy + iconSize * 0.12f),
        Offset(cx, cy + iconSize * 0.28f)
    )
    for (p in centerCandidates) {
        if (result.size >= count) break
        if (canPlace(p)) result += p
    }

    // 4) Cadangan jika masih kurang (seharusnya jarang).
    var guard = 0
    while (result.size < count && guard < count * 3) {
        val t = (result.size + guard).toFloat() * 0.618033988f * (2f * PI.toFloat())
        val hp = heartNorm(t)
        val r = 0.55f + (guard % 5) * 0.08f
        val p = Offset(cx + hp.x * scaleX * r, cy + hp.y * scaleY * r)
        if (canPlace(p)) result += p
        guard++
    }

    // Favorit diletakkan di slot terdekat pusat (swap).
    if (centerFavoriteCount > 0 && result.isNotEmpty()) {
        val sortedByCenter = result.withIndex().sortedBy { hypot(it.value.x - cx, it.value.y - cy) }
        val reordered = ArrayList<Offset>(result.size)
        // Ambil slot terdekat untuk favorit
        val used = BooleanArray(result.size)
        for (i in 0 until centerFavoriteCount.coerceAtMost(result.size)) {
            val idx = sortedByCenter[i].index
            reordered += result[idx]
            used[idx] = true
        }
        for (i in result.indices) {
            if (!used[i]) reordered += result[i]
        }
        return reordered.take(count)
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
