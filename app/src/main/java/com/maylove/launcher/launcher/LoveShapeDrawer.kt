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
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
        val iconPx = flowerIconSizeForCount(ordered.size, side)
        val iconDp = with(density) { iconPx.toDp() }
        val centerBtnPx = (side * 0.148f).coerceIn(side * 0.12f, side * 0.18f)
        val centerBtnDp = with(density) { centerBtnPx.toDp() }
        val cx = widthPx * 0.5f
        // Titik pangkal bunga = tombol di bawah tengah
        val btnMargin = centerBtnPx * 0.35f
        val btnY = heightPx - centerBtnPx - btnMargin
        val originX = cx
        val originY = btnY + centerBtnPx * 0.5f
        val halfIcon = iconPx * 0.62f

        val slots = remember(ordered.size, widthPx, heightPx, iconPx, favCount, originY) {
            generateFlowerSlots(
                count = ordered.size,
                centerFavoriteCount = favCount.coerceAtMost(ordered.size),
                width = widthPx,
                height = heightPx,
                iconSize = iconPx,
                originX = originX,
                originY = originY,
                buttonRadius = centerBtnPx * 0.55f
            )
        }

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

        val accent = Color(settings.themeAccent)
        val allowIconShadow = !isEfficient
        val allowCenterShadow = true
        val enableSway = enableSwayUser && isPerformance
        val foldAmt = foldDegrees

        // Background: drawBehind reads State → draw invalidation only
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Auto
                }
                .drawBehind {
                    val progress = bloomProgress.value
                    val ripple = bloomRipple.value
                    val softGlow = softGlowStatic
                    val origin = Offset(originX, originY)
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

                    // Kelopak kaca — muncul kiri→kanan mengikuti stagger yang sama
                    if (progress > 0.02f && petalParams.isNotEmpty()) {
                        val limit = min(petalParams.size, if (isEfficient) 20 else 40)
                        for (i in 0 until limit) {
                            val param = petalParams[i]
                            val slot = param.slot
                            val localT = ((progress - param.staggerStart) / param.denom).coerceIn(0f, 1f)
                            if (localT < 0.015f) continue
                            val eased = premiumReveal(localT)
                            val tipR = hypot(slot.x - originX, slot.y - originY) * eased
                            if (tipR < 8f) continue
                            val angDeg = Math.toDegrees(slot.angle.toDouble()).toFloat()
                            val petalW = (iconPx * (1.15f + 0.35f * (1f - slot.ring.toFloat() /
                                slot.maxRing.coerceAtLeast(1).toFloat())))
                                .coerceIn(iconPx * 0.9f, iconPx * 1.8f)
                            val col = petalGlassColor(i)
                            // Alpha: fade-in sedikit lebih lambat dari panjang (premium lag)
                            val alphaT = premiumReveal((localT - 0.05f).coerceIn(0f, 1f) / 0.95f)
                            drawFanPetal(
                                origin = origin,
                                angleDeg = angDeg,
                                length = tipR + iconPx * 0.35f,
                                width = petalW * (0.35f + 0.65f * eased),
                                color = col.copy(alpha = col.alpha * (0.28f + 0.52f * alphaT) * softGlow)
                            )
                        }
                    }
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

                FlowerAppIcon(
                    app = app,
                    isFavorite = app.packageName in favoritePackages,
                    settings = settings,
                    notificationCount = counts[app.packageName] ?: 0,
                    size = iconDp,
                    accent = accent,
                    allowShadow = allowIconShadow && app.packageName in favoritePackages,
                    onLaunch = { onLaunch(app.packageName) },
                    onToggleFavorite = { onToggleFavorite(app.packageName) },
                    onHide = { onHide(app.packageName) },
                    modifier = Modifier.graphicsLayer {
                        val progress = bloomProgress.value
                        val localT = ((progress - param.staggerStart) / param.denom).coerceIn(0f, 1f)
                        // Cascade kiri→kanan: posisi, scale overshoot, alpha lag, unfurl
                        val moveT = premiumReveal(localT)
                        // Y sedikit tertinggal → kesan "mengangkat" premium
                        val moveY = premiumReveal((localT - 0.04f).coerceIn(0f, 1f) / 0.96f)
                        val alphaT = premiumReveal((localT - 0.06f).coerceIn(0f, 1f) / 0.94f)
                        val scaleT = localT

                        translationX = originTx + (targetTx - originTx) * moveT
                        translationY = originTy + (targetTy - originTy) * moveY

                        val s = premiumScale(scaleT)
                        scaleX = s
                        scaleY = s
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FlowerAppIcon(
    app: AppInfo,
    isFavorite: Boolean,
    settings: LauncherSettings,
    notificationCount: Int,
    size: Dp,
    accent: Color,
    allowShadow: Boolean,
    onLaunch: () -> Unit,
    onToggleFavorite: () -> Unit,
    onHide: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var menuOpen by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val icon by produceState<ImageBitmap?>(initialValue = null, app.packageName, IconCache.styleVersion) {
        value = withContext(Dispatchers.IO) { IconCache.get(context, app.packageName, app.activityName) }
    }
    val shape = remember { RoundedCornerShape(16.dp) }

    // Brush di-remember — tidak buat ulang tiap recomposition
    val bgBrush = remember {
        Brush.verticalGradient(
            listOf(
                Color(0x44FFFFFF),
                Color(0x18FFFFFF),
                Color(0x22B794FF).copy(alpha = 0.16f)
            )
        )
    }
    val favBorder = remember {
        Brush.linearGradient(listOf(HoloCyan, HoloGold, HoloMagenta, HoloViolet))
    }
    val normalBorder = remember {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.42f),
                HoloCyan.copy(alpha = 0.28f),
                Color.White.copy(alpha = 0.18f)
            )
        )
    }

    Box(
        modifier
            .size(size * 1.24f)
            .drawBehind {
                // Six translucent glass petals surround EVERY app tile.
                // Drawn inside the allocated bounds so petals never clip at screen edges.
                val center = Offset(this.size.width * 0.5f, this.size.height * 0.5f)
                val petalLength = this.size.minDimension * 0.31f
                val petalWidth = this.size.minDimension * 0.205f
                val petalBrush = Brush.verticalGradient(
                    colors = listOf(
                        HoloCyan.copy(alpha = 0.48f),
                        HoloViolet.copy(alpha = 0.34f),
                        HoloMagenta.copy(alpha = 0.24f)
                    ),
                    startY = center.y - petalLength * 1.45f,
                    endY = center.y
                )
                for (petalIndex in 0 until 6) {
                    rotate(degrees = petalIndex * 60f, pivot = center) {
                        val topLeft = Offset(
                            center.x - petalWidth * 0.5f,
                            center.y - petalLength * 1.18f
                        )
                        val petalSize = Size(petalWidth, petalLength)
                        drawRoundRect(
                            brush = petalBrush,
                            topLeft = topLeft,
                            size = petalSize,
                            cornerRadius = CornerRadius(petalWidth * 0.5f, petalWidth * 0.5f)
                        )
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.24f),
                            topLeft = topLeft,
                            size = petalSize,
                            cornerRadius = CornerRadius(petalWidth * 0.5f, petalWidth * 0.5f),
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }
                }
                // A subtle luminous center ties the six petals together.
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.20f),
                            HoloViolet.copy(alpha = 0.10f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = this.size.minDimension * 0.31f
                    ),
                    radius = this.size.minDimension * 0.31f,
                    center = center
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .size(size * 0.94f)
                .then(
                    if (allowShadow) {
                        Modifier.shadow(
                            10.dp,
                            shape,
                            clip = false,
                            ambientColor = HoloCyan,
                            spotColor = HoloMagenta
                        )
                    } else Modifier
                )
                .clip(shape)
                .background(bgBrush)
                .border(
                    width = if (isFavorite) 1.5.dp else 0.8.dp,
                    brush = if (isFavorite) favBorder else normalBorder,
                    shape = shape
                )
                .combinedClickable(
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
                ),
            contentAlignment = Alignment.Center
        ) {
            icon?.let { bmp ->
                Image(
                    bitmap = bmp,
                    contentDescription = app.label,
                    modifier = Modifier.size(size * 0.90f).graphicsLayer { alpha = settings.iconOpacity }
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

private fun flowerIconSizeForCount(count: Int, sidePx: Float): Float {
    if (count <= 0) return sidePx * 0.11f
    val area = sidePx * sidePx * 0.52f
    // Slightly larger than the previous build while keeping safe separation
    // between neighboring flower cells on dense app drawers.
    val raw = sqrt(area / count.coerceAtLeast(1)) * 0.90f
    return raw.coerceIn(sidePx * 0.050f, sidePx * 0.140f)
}

/** Slot kelopak kipas: posisi ikon + sudut dari vertikal (0 = ke atas). */
internal data class PetalSlot(
    val x: Float,
    val y: Float,
    val angle: Float,
    val ring: Int,
    val maxRing: Int
)

/** Warna kaca kelopak bergilir — nuansa pink/violet/cyan seperti referensi. */
private fun petalGlassColor(index: Int): Color {
    val palette = listOf(
        Color(0xAAE8B4FF),
        Color(0xAAB794FF),
        Color(0xAAFF8AB4),
        Color(0xAA9BB8FF),
        Color(0xAAD4A5FF),
        Color(0xAAFFB4D0),
        Color(0xAA8EC5FF),
        Color(0xAAC9A0FF)
    )
    return palette[index % palette.size]
}

/**
 * Gambar satu kelopak kipas (oval memanjang) dari [origin] ke arah [angleDeg]
 * (0° = ke atas, positif = kanan).
 */
private fun DrawScope.drawFanPetal(
    origin: Offset,
    angleDeg: Float,
    length: Float,
    width: Float,
    color: Color
) {
    if (length < 4f || width < 2f) return
    rotate(degrees = angleDeg, pivot = origin) {
        // Oval tegak di atas origin: tip mengarah ke atas layar
        val left = origin.x - width * 0.5f
        val top = origin.y - length
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    color.copy(alpha = color.alpha * 0.15f),
                    color.copy(alpha = color.alpha * 0.55f),
                    color.copy(alpha = color.alpha * 0.85f),
                    color.copy(alpha = color.alpha * 0.35f)
                ),
                startY = top,
                endY = origin.y
            ),
            topLeft = Offset(left, top),
            size = Size(width, length),
            cornerRadius = CornerRadius(width * 0.5f, width * 0.5f)
        )
        // Highlight tipis di tepi
        drawRoundRect(
            color = Color.White.copy(alpha = color.alpha * 0.22f),
            topLeft = Offset(left, top),
            size = Size(width, length),
            cornerRadius = CornerRadius(width * 0.5f, width * 0.5f),
            style = Stroke(width = 1.2f)
        )
    }
}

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
