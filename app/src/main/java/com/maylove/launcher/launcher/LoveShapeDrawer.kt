package com.maylove.launcher.launcher

import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import com.maylove.launcher.ui.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius

import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maylove.launcher.apps.AppInfo
import com.maylove.launcher.settings.LauncherSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import androidx.compose.animation.core.animate
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.runtime.mutableFloatStateOf
import kotlinx.coroutines.Job
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** Easing global timeline — linear agar stagger kiri→kanan terbaca jelas. */
private val BloomTimelineEasing = CubicBezierEasing(0.25f, 0.1f, 0.25f, 1f)

/** Easing default menutup kelopak. */
private val BloomCloseEasing = CubicBezierEasing(0.55f, 0.05f, 0.75f, 0.25f)

/** 0=Gentle, 1=Bouncy, 2=Snappy, 3=Dramatic */
private fun petalOpenEasing(style: Int) = when (style) {
    0 -> FastOutSlowInEasing
    2 -> CubicBezierEasing(0.2f, 0f, 0f, 1f)
    3 -> CubicBezierEasing(0.15f, 1.25f, 0.25f, 1f)
    else -> BloomTimelineEasing
}

private fun petalCloseEasing(style: Int) = when (style) {
    0 -> FastOutSlowInEasing
    2 -> CubicBezierEasing(0.4f, 0f, 1f, 1f)
    3 -> CubicBezierEasing(0.6f, 0.05f, 0.8f, 0.2f)
    else -> BloomCloseEasing
}

private fun petalFoldDegrees(style: Int) = when (style) {
    0 -> 12f
    2 -> 18f
    3 -> 36f
    else -> 24f
}

/** Smoothstep 0..1 */
private fun smoothstep(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    return x * x * (3f - 2f * x)
}

/**
 * Premium per-petal curve: cepat di awal, soft settle + slight overshoot pada scale.
 * Mengembalikan progress posisi 0..1 (tanpa overshoot).
 */
private fun premiumReveal(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    // Approx ease-out cubic
    val inv = 1f - x
    return 1f - inv * inv * inv
}

/** Scale dengan micro-overshoot di akhir (premium pop). */
private fun premiumScale(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    return when {
        x < 0.75f -> {
            val u = x / 0.75f
            0.08f + 0.97f * (u * u * (3f - 2f * u))
        }
        else -> {
            // 0.75→1.0: subtle 1.025 → 1.0 settle for a refined, restrained finish.
            val u = (x - 0.75f) / 0.25f
            1.025f - 0.025f * smoothstep(u)
        }
    }
}

// Holographic palette — constant, no alloc per frame
private val HoloCyan = Color(0xFF5CE1FF)
private val HoloMagenta = Color(0xFFFF5CE1)
private val HoloGold = Color(0xFFFFD56A)
private val HoloViolet = Color(0xFFB794FF)
private val HoloSoftWhite = Color(0xFFF5FBFF)
private val HoloCoreDark = Color(0xFF1A0A2E)



/**
 * Flower Petal Interface — GPU-optimized.
 *
 * Optimisasi utama:
 * - Transform kelopak hanya di [graphicsLayer] (translation/scale/alpha/rotation)
 *   → invalidasi layer, bukan recomposition + layout tiap frame.
 * - [bloomProgress]/[bloomRipple] dibaca di draw/layer phase, bukan body composable.
 * - Infinite shimmer hanya aktif di tier performance; balanced/efficient lebih hemat.
 * - Shadow dibatasi (favorit + center, atau dimatikan di efficient).
 * - Sparkle count & efek disesuaikan [LocalAdaptiveMotion].
 * - Brush/warna statis di-cache; [drawWithCache] untuk bagian yang jarang berubah.
 */
@Composable
internal fun LoveShapeDrawer(
    apps: List<AppInfo>,
    favoritePackages: Set<String>,
    favoriteOrder: List<String> = emptyList(),
    settings: LauncherSettings,
    counts: Map<String, Int>,
    onLaunch: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onHide: (String) -> Unit,
    onMoveFavorite: (String, Int) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val ordered = remember(apps, favoritePackages, favoriteOrder) {
        val orderIndex = favoriteOrder.withIndex().associate { it.value to it.index }
        val favs = apps.filter { it.packageName in favoritePackages }
            .sortedBy { orderIndex[it.packageName] ?: Int.MAX_VALUE }
        val others = apps.filter { it.packageName !in favoritePackages }
        favs + others
    }
    val favCount = ordered.count { it.packageName in favoritePackages }
    val latestOrdered by rememberUpdatedState(ordered)
    val latestMoveFavorite by rememberUpdatedState(onMoveFavorite)

    val motion = LocalAdaptiveMotion.current
    val isEfficient = motion.tier == "efficient"
    val isPerformance = motion.tier == "performance"
    // Gabungan profil perangkat + preferensi pengguna (petalSpeed >1 = lebih cepat)
    val userSpeed = settings.petalSpeed.coerceIn(0.5f, 1.6f)
    val durationScale = (motion.durationScale.coerceIn(0.5f, 1.2f) / userSpeed).coerceIn(0.35f, 1.8f)
    val closeEasing = remember(settings.petalStyle) { petalCloseEasing(settings.petalStyle) }
    val foldDegrees = if (settings.petalFold) petalFoldDegrees(settings.petalStyle) else 0f
    // Stagger kiri→kanan: minimal 0.7 agar selalu sequential; setting memperhalus/memperkuat
    val staggerAmount = settings.petalStagger.coerceIn(0f, 1f).let { if (it < 0.15f) 0.75f else it.coerceAtLeast(0.55f) }
    val enableRipple = settings.petalRipple && !isEfficient
    val enableSwayUser = settings.petalSway

    // ── Bloom state (Animatable → dibaca di layer/draw, minim recomposition) ──
    var bloomed by remember { mutableStateOf(false) }
    val bloomProgress = remember { Animatable(0f) }
    val bloomRipple = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    // Durasi lebih panjang agar cascade kiri→kanan terasa premium
    fun openDurationMs(): Int = (1280 * durationScale).toInt().coerceIn(480, 2200)
    fun closeDurationMs(): Int = (420 * durationScale).toInt().coerceIn(180, 700)
    fun rippleDurationMs(): Int = (900 * durationScale).toInt().coerceIn(280, 1400)

    LaunchedEffect(durationScale, settings.petalStyle, settings.petalAutoBloom, staggerAmount) {
        if (!settings.petalAutoBloom) {
            bloomProgress.snapTo(1f)
            bloomRipple.snapTo(0f)
            bloomed = true
            return@LaunchedEffect
        }
        bloomProgress.snapTo(0f)
        bloomRipple.snapTo(0f)
        val openMs = openDurationMs()
        val rippleMs = rippleDurationMs()
        if (enableRipple) {
            launch {
                bloomRipple.animateTo(1f, tween(rippleMs, easing = FastOutSlowInEasing))
            }
        }
        bloomProgress.animateTo(1f, tween(openMs, easing = BloomTimelineEasing))
        bloomed = true
    }

    fun openBloom() {
        scope.launch {
            if (settings.allowHaptic) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            bloomed = true
            val openMs = openDurationMs()
            val rippleMs = rippleDurationMs()
            if (enableRipple) {
                launch {
                    bloomRipple.snapTo(0f)
                    bloomRipple.animateTo(1f, tween(rippleMs, easing = FastOutSlowInEasing))
                }
            }
            bloomProgress.animateTo(1f, tween(openMs, easing = BloomTimelineEasing))
        }
    }

    fun closeBloom() {
        scope.launch {
            if (settings.allowHaptic) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            bloomed = false
            // Tutup kanan→kiri (mirror) dengan membalik progress cepat
            bloomProgress.animateTo(0f, tween(closeDurationMs(), easing = closeEasing))
            bloomRipple.snapTo(0f)
        }
    }

    fun toggleBloom() {
        if (bloomed) closeBloom() else openBloom()
    }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val widthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val heightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val side = min(widthPx, heightPx) * 0.94f
        val centerBtnPx = (side * 0.148f).coerceIn(side * 0.12f, side * 0.18f)
        val centerBtnDp = with(density) { centerBtnPx.toDp() }
        val cx = widthPx * 0.5f
        // Titik pangkal bunga = tombol di bawah tengah
        val btnMargin = centerBtnPx * 0.35f
        val btnY = heightPx - centerBtnPx - btnMargin
        val originX = cx
        val originY = btnY + centerBtnPx * 0.5f

        // Ukuran ikon diperkecil bertahap bila ada aplikasi yang tidak kebagian slot,
        // sehingga semua aplikasi selalu muncul di drawer.
        val flowerLayout = remember(ordered.size, widthPx, heightPx, favCount, originY) {
            fitFlowerLayout(
                count = ordered.size,
                centerFavoriteCount = favCount.coerceAtMost(ordered.size),
                width = widthPx,
                height = heightPx,
                side = side,
                originX = originX,
                originY = originY,
                buttonRadius = centerBtnPx * 0.55f
            )
        }
        val iconPx = flowerLayout.iconPx
        val slots = flowerLayout.slots
        val iconDp = with(density) { iconPx.toDp() }
        // Sel tile = ukuran ikon dan bunga digambar di tengahnya, jadi pusat tile = pusat sel.
        val halfIcon = iconPx * 0.5f

        // Stagger KIRI → KANAN berdasarkan sudut kelopak (angle naik = ke kanan)
        val petalParams = remember(slots, staggerAmount) {
            if (slots.isEmpty()) emptyList()
            else {
                val minA = slots.minOf { it.angle }
                val maxA = slots.maxOf { it.angle }
                val span = (maxA - minA).coerceAtLeast(0.001f)
                // Window per-kelopak: overlap agar cascade halus, bukan hop kaku
                val cascadeWindow = 0.78f * staggerAmount.coerceIn(0.4f, 1f)
                slots.map { slot ->
                    val leftToRight = ((slot.angle - minA) / span).coerceIn(0f, 1f)
                    // Ring luar sedikit lebih lambat (kedalaman)
                    val depthBias = (slot.ring.toFloat() / slot.maxRing.coerceAtLeast(1)) * 0.06f
                    val staggerStart = (leftToRight * cascadeWindow + depthBias).coerceIn(0f, 0.82f)
                    val denom = (1f - staggerStart).coerceAtLeast(0.18f)
                    PetalAnimParam(
                        slot = slot,
                        staggerStart = staggerStart,
                        denom = denom,
                        foldSign = if (slot.angle >= 0f) 1f else -1f,
                        order = leftToRight
                    )
                }
            }
        }

        // Infinite shimmer — State dibaca HANYA di draw/layer phase
        // agar tidak memicu recomposition seluruh pohon ikon tiap frame.
        val holo = rememberInfiniteTransition(label = "holo")
        val phaseState = holo.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = when {
                        isEfficient -> 12_000
                        isPerformance -> 4200
                        else -> 6400
                    },
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "holoPhase"
        )
        // Glow tetap konstan — tanpa denyut/pulse agar tidak terasa "detak jantung".
        val softGlowStatic = 0.72f
        val swayState = holo.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = if (isPerformance) 5600 else 9000,
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "idleSway"
        )
        // Animasi pemindaian hologram; hanya lapisan cahaya yang bergerak,
        // bukan bentuk bunga atau posisi ikon.
        val holoScanState = phaseState


        val accent = Color(settings.themeAccent)
        val allowIconShadow = !isEfficient
        val allowCenterShadow = true
        val enableSway = enableSwayUser && isPerformance
        val foldAmt = foldDegrees

        // ── Pinch-to-zoom (kontrol utama drawer) ──────────────────────────────
        // Hanya tile aplikasi (beserta garis gradiennya) yang diperbesar; tombol bunga berada di luar
        // lapisan zoom sehingga ukuran dan posisinya tetap. Zoom 1× = tampilan ringkas semua aplikasi,
        // zoom bawaan 2× = tile 100% lebih besar. Geser 1 jari saat diperbesar, ketuk dua kali = ganti 1×/2×.
        var zoom by remember(widthPx, heightPx, originY) { mutableFloatStateOf(DRAWER_DEFAULT_ZOOM) }
        var panOffset by remember(widthPx, heightPx, originY) {
            mutableStateOf(drawerDefaultOffset(DRAWER_DEFAULT_ZOOM, originX, originY, widthPx, heightPx))
        }
        val zoomAnimJob = remember { mutableStateOf<Job?>(null) }
        // True saat tile favorit sedang diseret: geser 1 jari untuk pan kanvas tidak boleh merebut gestur ini.
        var tileDragging by remember { mutableStateOf(false) }

        fun transformBy(centroid: Offset, zoomChange: Float, pan: Offset) {
            val newZoom = (zoom * zoomChange).coerceIn(DRAWER_MIN_ZOOM, DRAWER_MAX_ZOOM)
            val ratio = newZoom / zoom
            val moved = (panOffset - centroid) * ratio + centroid + pan
            zoom = newZoom
            panOffset = clampDrawerOffset(moved, newZoom, widthPx, heightPx)
        }

        fun animateZoomTo(targetZoom: Float, targetOffset: Offset) {
            zoomAnimJob.value?.cancel()
            zoomAnimJob.value = scope.launch {
                val z0 = zoom
                val o0 = panOffset
                animate(0f, 1f, animationSpec = tween(280, easing = FastOutSlowInEasing)) { f, _ ->
                    zoom = z0 + (targetZoom - z0) * f
                    panOffset = Offset(
                        o0.x + (targetOffset.x - o0.x) * f,
                        o0.y + (targetOffset.y - o0.y) * f
                    )
                }
            }
        }

        Box(
            Modifier
                .fillMaxSize()
                .clipToBounds()
                .pointerInput(widthPx, heightPx) {
                    detectTapGestures(onDoubleTap = {
                        if (zoom > 1.05f) animateZoomTo(1f, Offset.Zero)
                        else animateZoomTo(
                            DRAWER_DEFAULT_ZOOM,
                            drawerDefaultOffset(DRAWER_DEFAULT_ZOOM, originX, originY, widthPx, heightPx)
                        )
                    })
                }
                .pointerInput(widthPx, heightPx) {
                    val slop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        zoomAnimJob.value?.cancel()
                        var gestureActive = false
                        var travelled = Offset.Zero
                        do {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val pressed = event.changes.count { it.pressed }
                            if (pressed >= 2) {
                                // Dua jari: cubit untuk zoom, geser bersamaan untuk pan.
                                gestureActive = true
                                val zoomChange = event.calculateZoom()
                                val pan = event.calculatePan()
                                if (zoomChange != 1f || pan != Offset.Zero) {
                                    transformBy(event.calculateCentroid(useCurrent = true), zoomChange, pan)
                                }
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                            } else if (pressed == 1 && zoom > 1.02f && !tileDragging) {
                                // Satu jari: geser kanvas hanya saat diperbesar, dan hanya setelah melewati touch slop
                                // supaya ketukan/tekan-lama pada tile tetap berfungsi.
                                val change = event.changes.first { it.pressed }
                                val delta = change.positionChange()
                                if (!gestureActive) {
                                    travelled += delta
                                    if (travelled.getDistance() > slop) gestureActive = true
                                } else {
                                    if (delta != Offset.Zero) transformBy(change.position, 1f, delta)
                                    if (change.positionChanged()) change.consume()
                                }
                            }
                        } while (event.changes.any { it.pressed })
                    }
                }
                .drawBehind {
                    val progress = bloomProgress.value
                    val ripple = bloomRipple.value
                    val softGlow = softGlowStatic
                    val origin = Offset(originX, originY)
                    val zoomNow = zoom
                    val panNow = panOffset
                    val maxFanR = min(size.width * 0.48f, originY - size.height * 0.06f)

                    // Halo di pangkal bunga
                    if (progress > 0.02f) {
                        val haloR = maxFanR * (0.35f + 0.65f * progress)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    HoloMagenta.copy(alpha = 0.14f * progress * softGlow),
                                    HoloViolet.copy(alpha = 0.08f * progress * softGlow),
                                    Color.Transparent
                                ),
                                center = origin,
                                radius = haloR
                            ),
                            radius = haloR,
                            center = origin
                        )
                    }

                    // Ripple dari tombol
                    if (ripple in 0.02f..0.97f) {
                        val rippleR = maxFanR * (0.2f + 1.1f * ripple)
                        val rippleA = (1f - ripple) * 0.3f * softGlow
                        drawCircle(
                            color = HoloCyan.copy(alpha = rippleA * 0.55f),
                            radius = rippleR,
                            center = origin,
                            style = Stroke(width = 2f * (1f - ripple * 0.4f))
                        )
                    }

                    // Pertahankan motif kipas dekoratif saat aplikasi belum ada maupun
                    // setelah aplikasi ditambahkan ke Favorit. Garis koneksi ikon digambar
                    // terpisah di bawah, sehingga kedua lapisan tetap terlihat bersama.
                    if (progress > 0.02f) {
                        // 375 garis kipas memenuhi area layar dari tombol bunga hingga tepi atas/samping.
                        // Setiap garis tetap memiliki panjang berbeda, tetapi semuanya menjangkau area penuh.
                        val decorativeRays = if (isEfficient) 72 else 144
                        val spread = 1.48f
                        for (i in 0 until decorativeRays) {
                            val t = i.toFloat() / (decorativeRays - 1).coerceAtLeast(1)
                            val angle = -Math.PI.toFloat() * 0.5f + (t - 0.5f) * spread
                            val dx = cos(angle)
                            val dy = sin(angle)

                            // Cari titik potong sinar dengan keempat sisi layar agar
                            // rotasi 360° tetap aman, termasuk saat garis mengarah ke bawah.
                            val distanceToVerticalEdge = when {
                                dy < -0.0001f -> (0f - originY) / dy
                                dy > 0.0001f -> (size.height - originY) / dy
                                else -> Float.POSITIVE_INFINITY
                            }
                            val distanceToHorizontalEdge = when {
                                dx < -0.0001f -> (0f - originX) / dx
                                dx > 0.0001f -> (size.width - originX) / dx
                                else -> Float.POSITIVE_INFINITY
                            }
                            val screenDistance = minOf(distanceToVerticalEdge, distanceToHorizontalEdge)
                                .coerceAtLeast(0f)

                            // Variasi panjang 84–100% dari jarak menuju tepi layar.
                            val waveA = (sin(i * 0.173f) + 1f) * 0.5f
                            val waveB = (cos(i * 0.071f + 0.8f) + 1f) * 0.5f
                            val waveC = ((i * 97) % decorativeRays).toFloat() / decorativeRays
                            val lengthVariation = 0.48f * waveA + 0.32f * waveB + 0.20f * waveC
                            val lengthFactor = 0.84f + 0.16f * lengthVariation
                            val rayLength = screenDistance * lengthFactor
                            val end = Offset(
                                (originX + dx * rayLength).coerceIn(1f, size.width - 1f),
                                (originY + dy * rayLength).coerceIn(1f, size.height - 1f)
                            )

                            // Palet hologram terkunci pada cyan, biru, dan violet.
                            val hueMix = (sin(i * 0.19f) + 1f) * 0.5f
                            val jewel = androidx.compose.ui.graphics.lerp(HoloCyan, HoloViolet, hueMix)
                            val rayAlpha = (0.15f + 0.18f * progress) * softGlow
                            drawLine(
                                color = jewel.copy(alpha = 0.30f * rayAlpha),
                                start = origin,
                                end = end,
                                strokeWidth = 4.2f,
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = jewel.copy(alpha = 0.72f * rayAlpha),
                                start = origin,
                                end = end,
                                strokeWidth = 1.15f,
                                cap = StrokeCap.Round
                            )
                        }
                    }

                    // Garis gradien dari tombol ke tiap ikon — muncul kiri→kanan mengikuti stagger yang sama
                    if (progress > 0.02f && petalParams.isNotEmpty()) {
                        val limit = min(petalParams.size, if (isEfficient) 40 else 120)
                        val lineW = (iconPx * zoomNow * 0.02f).coerceIn(1.6f, 4f)
                        for (i in 0 until limit) {
                            val param = petalParams[i]
                            val slot = param.slot
                            val localT = ((progress - param.staggerStart) / param.denom).coerceIn(0f, 1f)
                            if (localT < 0.015f) continue
                            val eased = premiumReveal(localT)
                            val alphaT = premiumReveal((localT - 0.05f).coerceIn(0f, 1f) / 0.95f)
                            // Ujung garis = pusat tile di koordinat layar (ikut zoom/pan), tombol tidak ikut.
                            val tileX = slot.x * zoomNow + panNow.x
                            val tileY = slot.y * zoomNow + panNow.y
                            val end = Offset(
                                origin.x + (tileX - origin.x) * eased,
                                origin.y + (tileY - origin.y) * eased
                            )
                            if (hypot(end.x - origin.x, end.y - origin.y) < 8f) continue
                            val a = (0.20f + 0.60f * alphaT) * softGlow
                            val brush = Brush.linearGradient(
                                colors = listOf(
                                    HoloMagenta.copy(alpha = 0.10f * a),
                                    HoloViolet.copy(alpha = 0.75f * a),
                                    HoloCyan.copy(alpha = 0.30f * a)
                                ),
                                start = origin,
                                end = end
                            )
                            // Cahaya lembut di bawah garis inti.
                            drawLine(brush = brush, start = origin, end = end, strokeWidth = lineW * 3f, cap = StrokeCap.Round, alpha = 0.35f)
                            drawLine(brush = brush, start = origin, end = end, strokeWidth = lineW, cap = StrokeCap.Round)
                        }
                    }
                }
                .drawWithContent {
                    drawContent()
                    // Lapisan hologram berada di atas seluruh area bunga, termasuk ikon,
                    // kelopak, dan garis koneksi. Hanya cahaya yang bergerak.
                    val scanPhase = holoScanState.value
                    val scanY = (scanPhase * (size.height + 90f)) - 45f
                    val scanBand = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            HoloCyan.copy(alpha = if (isEfficient) 0.035f else 0.065f),
                            HoloSoftWhite.copy(alpha = if (isEfficient) 0.045f else 0.085f),
                            HoloViolet.copy(alpha = if (isEfficient) 0.025f else 0.05f),
                            Color.Transparent
                        ),
                        startY = scanY - 34f,
                        endY = scanY + 34f
                    )
                    drawRect(brush = scanBand)
                    drawLine(
                        color = HoloCyan.copy(alpha = if (isEfficient) 0.18f else 0.30f),
                        start = Offset(0f, scanY),
                        end = Offset(size.width, scanY),
                        strokeWidth = if (isEfficient) 1f else 1.5f
                    )
                    // Scanline tipis memberi tekstur proyeksi, bukan rotasi bunga.
                    val scanlineStep = if (isEfficient) 14f else 9f
                    var y = 0f
                    while (y < size.height) {
                        drawLine(
                            color = HoloCyan.copy(alpha = 0.025f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 0.7f
                        )
                        y += scanlineStep
                    }
                    // Partikel kecil deterministik; posisi stabil, intensitas berubah perlahan.
                    val particleCount = if (isEfficient) 12 else 26
                    for (i in 0 until particleCount) {
                        val px = ((i * 73 + 29) % 997) / 997f * size.width
                        val py = ((i * 137 + 61) % 991) / 991f * size.height
                        val twinkle = (sin(scanPhase * (2f * PI.toFloat()) + i * 1.7f) + 1f) * 0.5f
                        val radius = 1.1f + twinkle * 1.5f
                        drawCircle(
                            color = (if (i % 3 == 0) HoloViolet else HoloCyan)
                                .copy(alpha = (0.10f + twinkle * 0.25f) * if (isEfficient) 0.65f else 1f),
                            radius = radius,
                            center = Offset(px, py)
                        )
                    }
                }
        ) {
        // Kanvas tile (hanya tile yang ikut zoom/pan; tombol bunga tetap di layar)
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Auto
                    transformOrigin = TransformOrigin(0f, 0f)
                    scaleX = zoom
                    scaleY = zoom
                    translationX = panOffset.x
                    translationY = panOffset.y
                }
        ) {
            // ── Ikon aplikasi di dalam kelopak (mekar dari tombol bawah) ──────
            petalParams.forEachIndexed { index, param ->
                if (index >= ordered.size) return@forEachIndexed
                val app = ordered[index]
                val slot = param.slot
                val targetTx = slot.x - halfIcon
                val targetTy = slot.y - halfIcon
                val originTx = originX - halfIcon
                val originTy = originY - halfIcon

                var dragActive by remember(app.packageName) { mutableStateOf(false) }
                var dragOffset by remember(app.packageName) { mutableStateOf(Offset.Zero) }
                // Tekan-lama tanpa geser pada favorit membuka menu (hapus favorit, pindah, info).
                var menuSignal by remember(app.packageName) { mutableIntStateOf(0) }
                val isFav = app.packageName in favoritePackages
                // Pointer input dapat bertahan melewati recomposition. Ambil geometri terbaru
                // agar drag berikutnya memakai slot baru setelah urutan Favorit berubah.
                val latestSlot by rememberUpdatedState(slot)
                val latestPetalParams by rememberUpdatedState(petalParams)
                val latestPanOffset by rememberUpdatedState(panOffset)
                val latestZoom by rememberUpdatedState(zoom)
                val latestFavoritePackages by rememberUpdatedState(favoritePackages)
                FlowerAppIcon(
                    app = app,
                    isFavorite = app.packageName in favoritePackages,
                    settings = settings,
                    notificationCount = counts[app.packageName] ?: 0,
                    size = iconDp,
                    accent = accent,
                    allowShadow = allowIconShadow && app.packageName in favoritePackages,
                    onLaunch = { if (!dragActive) onLaunch(app.packageName) },
                    onToggleFavorite = { onToggleFavorite(app.packageName) },
                    onHide = { onHide(app.packageName) },
                    onMove = if (isFav && favCount > 1) {
                        { delta -> latestMoveFavorite(app.packageName, delta) }
                    } else null,
                    dragReorder = isFav,
                    menuSignal = menuSignal,
                    modifier = Modifier
                        .pointerInput(app.packageName, favCount, zoom) {
                            // Posisi tile tidak diubah selama jari bergerak. Urutan disimpan
                            // sekali saat dilepas agar tidak terjadi lompatan akibat re-layout.
                            var dragCenter = Offset(
                                latestSlot.x * latestZoom + latestPanOffset.x,
                                latestSlot.y * latestZoom + latestPanOffset.y
                            )
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    if (app.packageName in latestFavoritePackages) {
                                        tileDragging = true
                                        dragActive = true
                                        dragOffset = Offset.Zero
                                        dragCenter = Offset(
                                            latestSlot.x * latestZoom + latestPanOffset.x,
                                            latestSlot.y * latestZoom + latestPanOffset.y
                                        )
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                },
                                onDrag = { change, amount ->
                                    if (app.packageName in latestFavoritePackages && dragActive) {
                                        change.consume()
                                        dragOffset += amount
                                        dragCenter += amount * latestZoom
                                    }
                                },
                                onDragEnd = {
                                    if (dragActive && dragOffset.getDistance() < 10f) {
                                        // Hanya ditahan, tidak digeser: buka menu tile.
                                        menuSignal++
                                    } else if (dragActive && favCount > 1) {
                                        // Batasi ke slot yang benar-benar tersedia. Jumlah favorit
                                        // dan geometri kelopak dapat berubah di antara frame drag.
                                        val targetCount = minOf(favCount, latestPetalParams.size)
                                        if (targetCount > 0) {
                                            val targetIndex = (0 until targetCount).minBy { candidate ->
                                                val targetSlot = latestPetalParams[candidate].slot
                                                val target = Offset(
                                                    targetSlot.x * latestZoom + latestPanOffset.x,
                                                    targetSlot.y * latestZoom + latestPanOffset.y
                                                )
                                                (target - dragCenter).getDistance()
                                            }
                                            val currentIndex = latestOrdered.indexOfFirst {
                                                it.packageName == app.packageName
                                            }
                                            if (currentIndex >= 0 && targetIndex != currentIndex) {
                                                latestMoveFavorite(app.packageName, targetIndex - currentIndex)
                                            }
                                        }
                                    }
                                    dragActive = false
                                    tileDragging = false
                                    dragOffset = Offset.Zero
                                },
                                onDragCancel = {
                                    dragActive = false
                                    tileDragging = false
                                    dragOffset = Offset.Zero
                                }
                            )
                        }
                        .graphicsLayer {
                        val progress = bloomProgress.value
                        val localT = ((progress - param.staggerStart) / param.denom).coerceIn(0f, 1f)
                        // Cascade kiri→kanan: posisi, scale overshoot, alpha lag, unfurl
                        val moveT = premiumReveal(localT)
                        // Y sedikit tertinggal → kesan "mengangkat" premium
                        val moveY = premiumReveal((localT - 0.04f).coerceIn(0f, 1f) / 0.96f)
                        val alphaT = premiumReveal((localT - 0.06f).coerceIn(0f, 1f) / 0.94f)
                        val scaleT = localT

                        // Selama animasi, tile mekar dari posisi tombol (yang tidak ikut zoom) dalam koordinat kanvas.
                        val fromTx: Float
                        val fromTy: Float
                        if (progress < 1f) {
                            fromTx = (originX - panOffset.x) / zoom - halfIcon
                            fromTy = (originY - panOffset.y) / zoom - halfIcon
                        } else {
                            fromTx = originTx
                            fromTy = originTy
                        }
                        translationX = fromTx + (targetTx - fromTx) * moveT +
                            if (dragActive) dragOffset.x else 0f
                        translationY = fromTy + (targetTy - fromTy) * moveY +
                            if (dragActive) dragOffset.y else 0f
                        val s = if (dragActive) 1.12f else premiumScale(scaleT)
                        scaleX = s
                        scaleY = s
                        shadowElevation = if (dragActive) 22.dp.toPx() else 0f
                        alpha = alphaT.coerceIn(0f, 1f)

                        // Unfurl + settle: rotasi dari terlipat → 0 dengan soft ease
                        val fold = param.foldSign * foldAmt * (1f - moveT)
                        // Micro counter-rotate di 70–100% untuk settle profesional
                        val settle = if (moveT > 0.7f) {
                            val u = (moveT - 0.7f) / 0.3f
                            param.foldSign * -3.5f * (1f - u) * u * 4f // peak di tengah settle
                        } else 0f
                        val sway = if (enableSway && progress > 0.94f) {
                            val idle = swayState.value
                            sin((idle * 2f * PI + slot.angle).toDouble()).toFloat() * 1.4f
                        } else 0f
                        rotationZ = fold + settle + sway
                        transformOrigin = TransformOrigin.Center
                        compositingStrategy = if (alpha < 0.99f) {
                            CompositingStrategy.ModulateAlpha
                        } else {
                            CompositingStrategy.Auto
                        }
                    }
                )
            }
        }

        // ── Tombol bunga di pangkal kipas (bawah tengah) ──────────────────
        CenterPetalButton(
            size = centerBtnDp,
            bloomed = bloomed,
            allowShadow = allowCenterShadow,
            isPerformance = isPerformance,
            onClick = { toggleBloom() },
            modifier = Modifier.graphicsLayer {
                translationX = cx - centerBtnPx * 0.5f
                translationY = btnY
                scaleX = 1f
                scaleY = 1f
            }
        )
        }
    }
}

private const val DRAWER_MIN_ZOOM = 1f
private const val DRAWER_MAX_ZOOM = 4f
/** Tile 100% lebih besar dari tampilan ringkas 1×. */
private const val DRAWER_DEFAULT_ZOOM = 2f

/** Batasi geseran agar kanvas yang diperbesar selalu menutupi seluruh area drawer. */
private fun clampDrawerOffset(o: Offset, zoom: Float, w: Float, h: Float) = Offset(
    o.x.coerceIn(w - w * zoom, 0f),
    o.y.coerceIn(h - h * zoom, 0f)
)

/**
 * Posisi awal: titik pangkal bunga (tepat di atas tombol) tetap berada di tempatnya saat zoom,
 * jadi tile terdekat dan favorit langsung terlihat di sekitar tombol.
 */
private fun drawerDefaultOffset(zoom: Float, originX: Float, originY: Float, w: Float, h: Float) =
    clampDrawerOffset(Offset(originX * (1f - zoom), originY * (1f - zoom)), zoom, w, h)

/** Parameter animasi per kelopak — dihitung sekali, dipakai tiap frame di layer. */
private data class PetalAnimParam(
    val slot: PetalSlot,
    val staggerStart: Float,
    val denom: Float,
    val foldSign: Float,
    /** 0 = paling kiri, 1 = paling kanan (untuk cascade). */
    val order: Float
)

@Composable
private fun CenterPetalButton(
    size: Dp,
    bloomed: Boolean,
    allowShadow: Boolean,
    isPerformance: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Brush statis — tidak alokasi ulang tiap frame
    val fillBrush = remember {
        Brush.radialGradient(
            colors = listOf(
                Color(0xEEFFFFFF),
                Color(0xCC5CE1FF),
                Color(0xAAFF5CE1),
                Color(0x88B794FF)
            )
        )
    }
    val borderBrush = remember {
        Brush.sweepGradient(
            colors = listOf(
                HoloCyan, HoloGold, HoloMagenta, HoloViolet, HoloCyan
            )
        )
    }
    val innerBrush = remember {
        Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.95f),
                HoloCyan.copy(alpha = 0.55f),
                HoloMagenta.copy(alpha = 0.35f)
            )
        )
    }

    Box(
        modifier
            .size(size)
            .then(
                if (allowShadow) {
                    Modifier.shadow(
                        elevation = if (isPerformance) 14.dp else 8.dp,
                        shape = CircleShape,
                        clip = false,
                        ambientColor = HoloCyan,
                        spotColor = HoloMagenta
                    )
                } else Modifier
            )
            .clip(CircleShape)
            .drawWithCache {
                onDrawBehind {
                    drawCircle(brush = fillBrush)
                }
            }
            .border(1.5.dp, borderBrush, CircleShape)
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onClick() })
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .size(size * 0.55f)
                .clip(CircleShape)
                .background(innerBrush)
        )
        Text(
            text = if (bloomed) "❀" else "❁",
            color = HoloCoreDark.copy(alpha = 0.85f)
        )
    }
}

/** Diameter bunga tile relatif terhadap ukuran sel ikon. */
private const val FLOWER_SCALE = 1.55f

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun FlowerAppIcon(
    app: AppInfo,
    isFavorite: Boolean,
    settings: LauncherSettings,
    notificationCount: Int,
    size: Dp,
    accent: Color,
    allowShadow: Boolean,
    onLaunch: () -> Unit,
    onToggleFavorite: () -> Unit,
    onHide: (() -> Unit)?,
    modifier: Modifier = Modifier,
    onMove: ((Int) -> Unit)? = null,
    /** True bila induk menangani tekan-lama untuk menyeret (urutan favorit); menu dibuka lewat [menuSignal]. */
    dragReorder: Boolean = false,
    /** Naikkan nilainya untuk membuka menu dari luar. */
    menuSignal: Int = 0
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var menuOpen by remember { mutableStateOf(false) }
    LaunchedEffect(menuSignal) {
        if (menuSignal > 0) menuOpen = true
    }
    val interaction = remember { MutableInteractionSource() }
    val icon by produceState<ImageBitmap?>(initialValue = null, app.packageName, IconCache.styleVersion) {
        value = withContext(Dispatchers.IO) { IconCache.get(context, app.packageName, app.activityName) }
    }

    val favBorder = remember {
        Brush.linearGradient(listOf(HoloCyan, HoloGold, HoloMagenta, HoloViolet))
    }
    // Bunga kaca lima kelopak sebagai tile; ikon aplikasi berada di tengah (di posisi mutiara).
    val flower = remember { TileArt.flower(context) }

    Box(
        // Sel layout tetap `size` agar pusat tile tepat di slot; bunga digambar lebih besar dari sel
        // (tidak dipotong) dan dipusatkan, sehingga ujung kelopak sedikit bertumpuk dengan tetangga.
        modifier
            .size(size)
            .drawBehind {
                val art = flower
                if (art != null) {
                    val d = this.size.minDimension * FLOWER_SCALE
                    drawImage(
                        image = art,
                        dstOffset = IntOffset(
                            ((this.size.width - d) / 2f).roundToInt(),
                            ((this.size.height - d) / 2f).roundToInt()
                        ),
                        dstSize = IntSize(d.roundToInt(), d.roundToInt()),
                        filterQuality = FilterQuality.Medium
                    )
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .size(size * 0.78f)
                .glassBubble(
                    glow = allowShadow,
                    rim = if (isFavorite) favBorder else BubbleRim,
                    rimWidth = if (isFavorite) 2.dp else 1.4.dp
                )
                .then(
                    if (isFavorite && dragReorder) {
                        // Favorit: jangan pasang long-click recognizer kedua di atas
                        // detectDragGesturesAfterLongPress milik parent. Dua recognizer
                        // long-press pada node bersarang dapat saling membatalkan drag.
                        Modifier.clickable(
                            interactionSource = interaction,
                            indication = null,
                            onClick = {
                                if (settings.allowHaptic) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                onLaunch()
                            }
                        )
                    } else {
                        Modifier.combinedClickable(
                            interactionSource = interaction,
                            indication = null,
                            onClick = {
                                if (settings.allowHaptic) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                onLaunch()
                            },
                            onLongClick = {
                                if (settings.allowHaptic) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                menuOpen = true
                            }
                        )
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            icon?.let { bmp ->
                Image(
                    bitmap = bmp,
                    contentDescription = app.label,
                    modifier = Modifier.size(size * 0.66f).graphicsLayer { alpha = settings.iconOpacity }
                )
            }
        }
        // Bintang favorit di pojok kiri atas
        if (isFavorite) {
            Text(
                text = "★",
                color = HoloGold,
                fontSize = 11.sp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .graphicsLayer { shadowElevation = 6f }
            )
        }
        if (notificationCount > 0) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text(if (isFavorite) "Hapus dari favorit" else "Tambah ke favorit") },
                onClick = { menuOpen = false; onToggleFavorite() }
            )
            if (onMove != null) {
                DropdownMenuItem(
                    text = { Text("Pindah ke atas") },
                    onClick = { menuOpen = false; onMove(-1) }
                )
                DropdownMenuItem(
                    text = { Text("Pindah ke bawah") },
                    onClick = { menuOpen = false; onMove(1) }
                )
            }
            if (onHide != null) {
                DropdownMenuItem(
                    text = { Text("Sembunyikan dari daftar") },
                    onClick = { menuOpen = false; onHide() }
                )
            }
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

internal fun flowerIconSizeForCount(count: Int, sidePx: Float): Float {
    if (count <= 0) return sidePx * 0.11f
    val area = sidePx * sidePx * 0.52f
    // Slightly larger than the previous build while keeping safe separation
    // between neighboring flower cells on dense app drawers.
    val raw = sqrt(area / count.coerceAtLeast(1)) * 0.90f
    return raw.coerceIn(sidePx * 0.050f, sidePx * 0.140f)
}

/** Hasil tata letak: ukuran ikon akhir dan slot untuk tiap aplikasi. */
internal data class FlowerLayout(val iconPx: Float, val slots: List<PetalSlot>)

/**
 * Menyusun slot untuk [count] aplikasi. Bila jumlah slot kurang dari [count] (drawer sangat padat),
 * ikon diperkecil 10% per langkah sampai semua aplikasi mendapat slot.
 */
internal fun fitFlowerLayout(
    count: Int,
    centerFavoriteCount: Int,
    width: Float,
    height: Float,
    side: Float,
    originX: Float,
    originY: Float,
    buttonRadius: Float
): FlowerLayout {
    var icon = flowerIconSizeForCount(count, side)
    var slots = generateFlowerSlots(count, centerFavoriteCount, width, height, icon, originX, originY, buttonRadius)
    var guard = 0
    while (slots.size < count && guard < 16) {
        icon *= 0.9f
        slots = generateFlowerSlots(count, centerFavoriteCount, width, height, icon, originX, originY, buttonRadius)
        guard++
    }
    return FlowerLayout(icon, slots)
}

/** Slot kelopak kipas: posisi ikon + sudut dari vertikal (0 = ke atas). */
internal data class PetalSlot(
    val x: Float,
    val y: Float,
    val angle: Float,
    val ring: Int,
    val maxRing: Int
)


/**
 * Slot kipas bunga dari pangkal bawah.
 * - angle 0 = lurus ke atas; negatif = kiri; positif = kanan
 * - ring 0 terdekat tombol (favorit), ring luar menjauh ke atas
 */
internal fun generateFlowerSlots(
    count: Int,
    centerFavoriteCount: Int,
    width: Float,
    height: Float,
    iconSize: Float,
    originX: Float,
    originY: Float,
    buttonRadius: Float
): List<PetalSlot> {
    if (count <= 0) return emptyList()

    // Reserve a full icon-sized gap. The previous 0.88x spacing allowed
    // adjacent icon bounds to intersect, especially on dense app drawers.
    val spacing = (iconSize * 1.32f).coerceAtLeast(1f)
    val topMargin = maxOf(height * 0.055f, iconSize * 0.9f)
    val sideMargin = iconSize * 0.72f
    val minRadius = buttonRadius + iconSize * 1.05f
    val maxRadius = (originY - topMargin).coerceAtLeast(minRadius)
    val maxFanAngle = (PI * 0.445).toFloat() // about ±80°, always stays above the flower base

    val result = ArrayList<PetalSlot>(count)

    fun canPlace(x: Float, y: Float): Boolean {
        if (x < sideMargin || x > width - sideMargin) return false
        if (y < topMargin || y > originY - buttonRadius * 0.65f) return false
        return result.none { existing ->
            hypot(x - existing.x, y - existing.y) < spacing
        }
    }

    // Concentric fan arcs. The arc capacity grows with radius, allowing many
    // apps to spread over the wallpaper instead of clustering in the center.
    var ring = 0
    var radius = minRadius
    while (result.size < count && radius <= maxRadius + 0.5f && ring < 80) {
        val horizontalLimit = ((width * 0.5f - sideMargin).coerceAtLeast(1f) / radius)
            .coerceIn(0f, 1f)
        val angleLimit = minOf(maxFanAngle, kotlin.math.asin(horizontalLimit))
        if (angleLimit > 0.015f) {
            val arcLength = 2f * angleLimit * radius
            val capacity = (arcLength / spacing).toInt() + 1
            val visualSpreadPerRing = maxOf(3, kotlin.math.ceil(sqrt(count.toFloat()) * 0.55f).toInt())
            val slotsThisRing = minOf(
                capacity.coerceAtLeast(1),
                visualSpreadPerRing,
                count - result.size
            )
            val step = if (slotsThisRing <= 1) 0f
                else (2f * angleLimit) / (slotsThisRing - 1)
            val offset = if (ring % 2 == 0) 0f else step * 0.5f

            for (i in 0 until slotsThisRing) {
                if (result.size >= count) break
                val angle = -angleLimit + i * step + offset
                val x = originX + sin(angle.toDouble()).toFloat() * radius
                val y = originY - cos(angle.toDouble()).toFloat() * radius
                if (canPlace(x, y)) {
                    result += PetalSlot(
                        x = x,
                        y = y,
                        angle = angle,
                        ring = ring,
                        maxRing = 79
                    )
                }
            }
        }
        radius += spacing * 1.08f
        ring++
    }

    // If the fan is exceptionally dense, fill remaining positions using a
    // deterministic golden-angle spiral while still enforcing collision checks.
    var attempt = 0
    while (result.size < count && attempt < count * 160) {
        val r = minRadius + spacing * (1f + attempt / 18f)
        if (r > maxRadius) break
        val angle = (((attempt * 2.3999632f + PI.toFloat()) % (2f * maxFanAngle))
            - maxFanAngle).coerceIn(-maxFanAngle, maxFanAngle)
        val x = originX + sin(angle.toDouble()).toFloat() * r
        val y = originY - cos(angle.toDouble()).toFloat() * r
        if (canPlace(x, y)) {
            result += PetalSlot(x, y, angle, ring + attempt / 18, 79)
        }
        attempt++
    }

    // Keep favorites nearest the flower button; remaining apps retain a stable order.
    if (centerFavoriteCount > 0 && result.isNotEmpty()) {
        val sortedByOrigin = result.withIndex()
            .sortedBy { hypot(it.value.x - originX, it.value.y - originY) }
        val reordered = ArrayList<PetalSlot>(result.size)
        val used = BooleanArray(result.size)
        for (i in 0 until centerFavoriteCount.coerceAtMost(result.size)) {
            val idx = sortedByOrigin[i].index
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
