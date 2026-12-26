package com.maylove.launcher.launcher

import androidx.compose.foundation.Canvas
import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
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
import androidx.compose.ui.graphics.nativeCanvas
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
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
    onAddToFolder: (String) -> Unit = {},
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
    val launcherStarted = LocalLauncherStarted.current
    val isEfficient = !launcherStarted || motion.tier == "efficient" || motion.tier == "reduced"
    val isBalanced = launcherStarted && motion.tier == "balanced"
    val isPerformance = launcherStarted && motion.tier == "performance"
    // balanced: tetap ada animasi bloom, tapi tanpa efek mahal (ripple/sway/shadow padat).
    val reduceEffects = isEfficient || isBalanced
    // Gabungan profil perangkat + preferensi pengguna (petalSpeed >1 = lebih cepat)
    val userSpeed = settings.petalSpeed.coerceIn(0.5f, 1.6f)
    // On balanced, slightly shorter bloom so mid-tier devices finish cascade sooner.
    val tierDurationBoost = if (isBalanced) 0.88f else 1f
    val durationScale = (motion.durationScale.coerceIn(0.5f, 1.2f) / userSpeed * tierDurationBoost)
        .coerceIn(0.35f, 1.8f)
    val closeEasing = remember(settings.petalStyle) { petalCloseEasing(settings.petalStyle) }
    // Fold 3D rotation is free on performance only; balanced keeps planar bloom.
    val foldDegrees = if (settings.petalFold && isPerformance) petalFoldDegrees(settings.petalStyle) else 0f
    // Stagger kiri→kanan: minimal 0.7 agar selalu sequential; setting memperhalus/memperkuat
    // On balanced/efficient, milder stagger = fewer overlapping graphicsLayer updates mid-bloom.
    val staggerAmount = settings.petalStagger.coerceIn(0f, 1f).let { raw ->
        val base = if (raw < 0.15f) 0.75f else raw.coerceAtLeast(0.55f)
        if (reduceEffects) (base * 0.7f).coerceAtLeast(0.4f) else base
    }
    val enableRipple = settings.petalRipple && isPerformance
    val enableSwayUser = settings.petalSway

    // ── Bloom state (Animatable → dibaca di layer/draw, minim recomposition) ──
    var bloomed by remember { mutableStateOf(false) }
    val bloomProgress = remember { Animatable(0f) }
    val bloomRipple = remember { Animatable(0f) }
    // Intro khusus saat tombol Favorit dibuka; progress tunggal menggerakkan kupu-kupu dan reveal portrait.
    val favoriteIntroProgress = remember { Animatable(0f) }
    var favoriteIntroRunning by remember { mutableStateOf(false) }
    val favoriteIntroJob = remember { mutableStateOf<Job?>(null) }
    // Satu job transisi bloom agar ketukan cepat tidak meninggalkan animasi lama berjalan.
    val bloomJob = remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    // Durasi lebih panjang agar cascade kiri→kanan terasa premium
    fun openDurationMs(): Int = (1280 * durationScale).toInt().coerceIn(480, 2200)
    fun closeDurationMs(): Int = (420 * durationScale).toInt().coerceIn(180, 700)
    fun rippleDurationMs(): Int = (900 * durationScale).toInt().coerceIn(280, 1400)

    // Hanya bergantung pada preferensi auto-bloom. Sebelumnya durationScale/staggerAmount ikut
    // menjadi key: profil motion adaptif diperbarui tiap 30 detik, sehingga perubahan baterai/termal
    // saat drawer terbuka mereset bunga ke 0 lalu memekarkannya lagi (atau memekarkan ulang drawer
    // yang sudah ditutup pengguna). Pengaturan petal hanya bisa diubah dari layar lain, dan drawer
    // dibuat ulang saat kembali, jadi nilai terbaru tetap dipakai pada pembukaan berikutnya.
    LaunchedEffect(settings.petalAutoBloom) {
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
        // Set state segera supaya ketukan berikutnya selalu membaca status terbaru.
        bloomed = true
        bloomJob.value?.cancel()
        favoriteIntroJob.value?.cancel()
        bloomJob.value = scope.launch {
            favoriteIntroJob.value = launch {
                favoriteIntroRunning = true
                favoriteIntroProgress.snapTo(0f)
                favoriteIntroProgress.animateTo(1f, tween(4000, easing = LinearEasing))
                favoriteIntroRunning = false
            }
            if (settings.allowHaptic) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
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
        // Hentikan intro terlebih dahulu agar alpha portrait tidak tertahan oleh timeline lama.
        bloomed = false
        favoriteIntroJob.value?.cancel()
        favoriteIntroJob.value = null
        favoriteIntroRunning = false
        bloomJob.value?.cancel()
        bloomJob.value = scope.launch {
            if (settings.allowHaptic) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            favoriteIntroProgress.snapTo(0f)
            // Tutup kanan→kiri; animasi yang sedang berjalan digantikan oleh transisi ini.
            bloomProgress.animateTo(0f, tween(closeDurationMs(), easing = closeEasing))
            bloomRipple.snapTo(0f)
        }
    }

    fun toggleBloom() {
        if (bloomed) closeBloom() else openBloom()
    }

    BoxWithConstraints(modifier.fillMaxSize()) {
        // Potret tampil memenuhi seluruh layar hanya ketika tombol bunga dibuka.
        // Ikon Favorit tetap dirender di atas foto; saat bunga ditutup foto memudar.
        val defaultPortraitAlpha by animateFloatAsState(
            targetValue = if (bloomed) 1f else 0f,
            animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
            label = "favoritePortraitFade"
        )
        // Portrait dimulai setelah kupu-kupu berputar dan cahayanya mulai memudar.
        val portraitModifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = if (favoriteIntroRunning) {
                    ((favoriteIntroProgress.value - 0.58f) / 0.42f).coerceIn(0f, 1f)
                } else defaultPortraitAlpha
            }
        // Bitmap hasil pra-decode (TileArt.prewarm) menghindari decode ±6 MB di main thread saat
        // drawer dibuka; bila belum siap atau sudah dilepas karena tekanan memori, pakai resource.
        val readyPortrait = remember { TileArt.portraitIfReady() }
        if (readyPortrait != null) {
            Image(
                bitmap = readyPortrait,
                contentDescription = null,
                modifier = portraitModifier,
                contentScale = ContentScale.Crop,
                alignment = Alignment.Center
            )
        } else {
            Image(
                painter = painterResource(id = com.maylove.launcher.R.drawable.favorite_portrait),
                contentDescription = null,
                modifier = portraitModifier,
                contentScale = ContentScale.Crop,
                alignment = Alignment.Center
            )
        }
        // Premium brand reveal: cached paints/shaders avoid allocating a Paint and
        // LinearGradient on every animation frame. The overlay is draw-only and
        // deliberately has no pointer input, so launcher gestures remain available.
        if (favoriteIntroRunning) {
            // Box + drawWithCache: Canvas requires an onDraw lambda; drawing lives in onDrawBehind.
            Box(
                Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val text = "MaYLoVE"
                        val typeface = android.graphics.Typeface.create(
                            "sans-serif-rounded", android.graphics.Typeface.BOLD
                        )
                        val textSize = min(size.width * 0.158f, size.height * 0.105f)
                        val fillPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                            this.textSize = textSize
                            this.typeface = typeface
                            textAlign = android.graphics.Paint.Align.CENTER
                            shader = android.graphics.LinearGradient(
                                0f, -textSize * 0.55f, size.width, textSize * 0.55f,
                                intArrayOf(
                                    android.graphics.Color.rgb(133, 232, 255),
                                    android.graphics.Color.rgb(192, 166, 255),
                                    android.graphics.Color.rgb(255, 190, 225)
                                ), null, android.graphics.Shader.TileMode.CLAMP
                            )
                        }
                        val outlinePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                            this.textSize = textSize
                            this.typeface = typeface
                            textAlign = android.graphics.Paint.Align.CENTER
                            style = android.graphics.Paint.Style.STROKE
                            strokeJoin = android.graphics.Paint.Join.ROUND
                            strokeWidth = textSize * 0.025f
                            color = android.graphics.Color.WHITE
                        }
                        val glowPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                            this.textSize = textSize
                            this.typeface = typeface
                            textAlign = android.graphics.Paint.Align.CENTER
                            style = android.graphics.Paint.Style.STROKE
                            strokeWidth = textSize * 0.12f
                            color = android.graphics.Color.rgb(116, 202, 255)
                            setShadowLayer(textSize * 0.32f, 0f, 0f, android.graphics.Color.rgb(104, 145, 255))
                        }
                        onDrawBehind {
                            val t = favoriteIntroProgress.value
                            val visibility = when {
                                t < 0.09f -> (t / 0.09f)
                                t < 0.56f -> 1f
                                else -> (1f - (t - 0.56f) / 0.24f).coerceIn(0f, 1f)
                            }
                            val entrance = (t / 0.20f).coerceIn(0f, 1f)
                            val easedEntrance = 1f - (1f - entrance) * (1f - entrance)
                            val pulse = 1f + 0.012f * sin(t * 2f * PI.toFloat())
                            val baseline = size.height * 0.465f + (1f - easedEntrance) * size.height * 0.035f
                            val measuredWidth = fillPaint.measureText(text).coerceAtLeast(1f)
                            val fitScale = (size.width * 0.90f / measuredWidth).coerceAtMost(1f)
                            val scale = (0.90f + 0.10f * easedEntrance) * pulse * fitScale
                            val alpha = (255f * visibility).toInt().coerceIn(0, 255)

                            // Three restrained light points give the wordmark depth without
                            // reintroducing the old butterfly particle workload.
                            val center = Offset(size.width * 0.5f, baseline - textSize * 0.42f)
                            val haloAlpha = (visibility * 0.10f).coerceIn(0f, 0.10f)
                            drawCircle(Color(0xFF80CFFF).copy(alpha = haloAlpha), size.width * 0.22f, center)
                            drawCircle(Color(0xFFC69BFF).copy(alpha = haloAlpha * 0.65f), size.width * 0.13f,
                                Offset(center.x + size.width * 0.12f, center.y + textSize * 0.12f))

                            fillPaint.alpha = alpha
                            outlinePaint.alpha = (alpha * 0.72f).toInt()
                            glowPaint.alpha = (alpha * 0.48f).toInt()
                            val native = drawContext.canvas.nativeCanvas
                            native.save()
                            native.scale(scale, scale, size.width / 2f, baseline)
                            native.drawText(text, size.width / 2f, baseline, glowPaint)
                            native.drawText(text, size.width / 2f, baseline, outlinePaint)
                            native.drawText(text, size.width / 2f, baseline, fillPaint)
                            native.restore()
                        }
                    }
            )
        }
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

        // Infinite shimmer benar-benar dihentikan pada balanced/efficient tier.
        // State dibaca hanya di draw/layer phase agar tidak merekomposisi pohon ikon tiap frame.
        val phaseState = if (isPerformance) {
            val holo = rememberInfiniteTransition(label = "holo")
            holo.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 4200, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "holoPhase"
            )
        } else remember { mutableFloatStateOf(0f) }

        // Idle sway juga hanya hidup pada tier performance dan ketika preferensi mengizinkan.
        val swayState = if (enableSwayUser && isPerformance) {
            val sway = rememberInfiniteTransition(label = "idle-sway")
            sway.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 5600, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "idleSway"
            )
        } else remember { mutableFloatStateOf(0f) }
        // Glow tetap konstan — tanpa denyut/pulse agar tidak terasa "detak jantung".
        val softGlowStatic = 0.72f


        val accent = Color(settings.themeAccent)
        // Shadows only on performance tier — each tile shadow is an extra offscreen-ish pass.
        val allowIconShadow = isPerformance
        val allowCenterShadow = isPerformance
        val enableSway = enableSwayUser && isPerformance
        val foldAmt = foldDegrees

        // ── Pinch-to-zoom (kontrol utama drawer) ──────────────────────────────
        // Hanya tile aplikasi yang diperbesar; tombol bunga tetap di luar lapisan zoom.
        // Tampilan awal 1× agar semua tile terlihat ringkas seperti layout default; double-tap memperbesar ke 2×.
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
                            DRAWER_DOUBLE_TAP_ZOOM,
                            drawerDefaultOffset(DRAWER_DOUBLE_TAP_ZOOM, originX, originY, widthPx, heightPx)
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



                    // Garis penghubung tombol ke ikon Favorit dihapus sesuai desain.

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
                // Stable identity across reorder so drag/menu state follows the package, not the slot index.
                key(app.packageName) {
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
                val latestFavoritePackages by rememberUpdatedState(favoritePackages)
                val favoriteDragModifier = Modifier.pointerInput(app.packageName, favCount) {
                                            // Posisi tile tidak diubah selama jari bergerak. Pusat drag,
                                            // slot target, dan offset memakai koordinat kanvas lokal yang sama.
                                            // Mencampur koordinat layar (zoom/pan) membuat target drop meleset.
                                            var dragCenter = Offset(latestSlot.x, latestSlot.y)
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = {
                                                    if (app.packageName in latestFavoritePackages) {
                                                        tileDragging = true
                                                        dragActive = true
                                                        dragOffset = Offset.Zero
                                                        dragCenter = Offset(latestSlot.x, latestSlot.y)
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    }
                                                },
                                                onDrag = { change, amount ->
                                                    if (app.packageName in latestFavoritePackages && dragActive) {
                                                        change.consume()
                                                        dragOffset += amount
                                                        dragCenter += amount
                                                    }
                                                },
                                                onDragEnd = {
                                                    if (dragActive && dragOffset.getDistance() < viewConfiguration.touchSlop) {
                                                        // Hanya ditahan, tidak digeser: buka menu tile.
                                                        menuSignal++
                                                    } else if (dragActive && favCount > 1) {
                                                        // Batasi ke slot yang benar-benar tersedia. Jumlah favorit
                                                        // dan geometri kelopak dapat berubah di antara frame drag.
                                                        val targetCount = minOf(favCount, latestPetalParams.size)
                                                        if (targetCount > 0) {
                                                            val targetIndex = (0 until targetCount).minBy { candidate ->
                                                                val targetSlot = latestPetalParams[candidate].slot
                                                                val target = Offset(targetSlot.x, targetSlot.y)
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
                    onAddToFolder = { onAddToFolder(app.packageName) },
                    onMove = if (isFav && favCount > 1) {
                        { delta -> latestMoveFavorite(app.packageName, delta) }
                    } else null,
                    dragReorder = isFav,
                    dragModifier = if (isFav) favoriteDragModifier else Modifier,
                    menuSignal = menuSignal,
                    modifier = Modifier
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
                } // key(app.packageName)
            }
        }

        // Partikel di layer sendiri: animasinya tidak menggambar ulang drawer di bawahnya.
        Canvas(Modifier.fillMaxSize().graphicsLayer()) {
            // Garis scanline horizontal dihapus agar tidak tampak pembatas di bagian atas.
            val twinklePhase = phaseState.value
            // Partikel kecil deterministik; posisi stabil, intensitas berubah perlahan.
            val particleCount = when {
                isEfficient -> 8
                isBalanced -> 14
                else -> 26
            }
            for (i in 0 until particleCount) {
                val px = ((i * 73 + 29) % 997) / 997f * size.width
                val py = ((i * 137 + 61) % 991) / 991f * size.height
                val twinkle = (sin(twinklePhase * (2f * PI.toFloat()) + i * 1.7f) + 1f) * 0.5f
                val radius = 1.1f + twinkle * 1.5f
                drawCircle(
                    color = (if (i % 3 == 0) HoloViolet else HoloCyan)
                        .copy(alpha = (0.10f + twinkle * 0.25f) * if (isEfficient) 0.65f else 1f),
                    radius = radius,
                    center = Offset(px, py)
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
/** Default ringkas: tile tampil seperti contoh gambar pertama. */
private const val DRAWER_DEFAULT_ZOOM = 1f
/** Zoom opsional saat pengguna mengetuk layar dua kali. */
private const val DRAWER_DOUBLE_TAP_ZOOM = 2f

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
    val latestOnClick by rememberUpdatedState(onClick)
    val buttonScale by animateFloatAsState(
        targetValue = if (bloomed) 1.055f else 1f,
        animationSpec = tween(260, easing = FastOutSlowInEasing),
        label = "favoriteButtonScale"
    )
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
            .graphicsLayer { scaleX = buttonScale; scaleY = buttonScale }
            .semantics {
                role = Role.Button
                contentDescription = if (bloomed) "Tutup Favorit" else "Buka Favorit"
                stateDescription = if (bloomed) "Favorit terbuka" else "Favorit tertutup"
            }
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
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button
            ) { latestOnClick() },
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
    onAddToFolder: (() -> Unit)? = null,
    addToFolderLabel: String = "Tambah ke folder",
    modifier: Modifier = Modifier,
    onMove: ((Int) -> Unit)? = null,
    /** True bila tile Favorit dapat dipindahkan dengan tekan-lama. */
    dragReorder: Boolean = false,
    /** Gesture drag dipasang pada seluruh tile bunga, bukan hanya lingkaran ikon tengah. */
    dragModifier: Modifier = Modifier,
    /** Naikkan nilainya untuk membuka menu dari luar. */
    menuSignal: Int = 0
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val motion = LocalAdaptiveMotion.current
    val launcherStarted = LocalLauncherStarted.current
    val tileEfficient = !launcherStarted || motion.tier == "efficient" || motion.tier == "reduced"
    var menuOpen by remember { mutableStateOf(false) }
    LaunchedEffect(menuSignal) {
        if (menuSignal > 0) menuOpen = true
    }
    val interaction = remember { MutableInteractionSource() }
    val icon by produceState<ImageBitmap?>(
        initialValue = null, app.packageName, app.activityName,
        IconCache.styleVersion, IconCache.versionOf(app.packageName)
    ) {
        value = withContext(IconCache.dispatcher) { IconCache.get(context, app.packageName, app.activityName) }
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
            // Area drag mencakup seluruh tile bunga, termasuk kelopak di luar lingkaran ikon.
            .then(dragModifier)
            .drawBehind {
                val art = flower
                if (art != null) {
                    val d = this.size.minDimension * FLOWER_SCALE
                    // Low filter on efficient tiers: bilinear is expensive when many tiles
                    // redraw during bloom/pan; visual difference is negligible at tile size.
                    val fq = if (tileEfficient) FilterQuality.Low else FilterQuality.Medium
                    drawImage(
                        image = art,
                        dstOffset = IntOffset(
                            ((this.size.width - d) / 2f).roundToInt(),
                            ((this.size.height - d) / 2f).roundToInt()
                        ),
                        dstSize = IntSize(d.roundToInt(), d.roundToInt()),
                        filterQuality = fq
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
                        // Tap tetap ditangani node ini; recognizer drag dipasang pada node
                        // interaktif yang sama dan berjalan lebih dahulu pada event pass.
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
            if (onAddToFolder != null) {
                DropdownMenuItem(
                    text = { Text(addToFolderLabel) },
                    onClick = { menuOpen = false; onAddToFolder() }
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
    val topMargin = maxOf(height * 0.12f, iconSize * 1.15f)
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
