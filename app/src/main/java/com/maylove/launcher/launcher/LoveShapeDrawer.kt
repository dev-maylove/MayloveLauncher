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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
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

/** Easing default mekar (overshoot lembut). */
private val BloomOpenEasing = CubicBezierEasing(0.22f, 1.15f, 0.36f, 1f)

/** Easing default menutup kelopak. */
private val BloomCloseEasing = CubicBezierEasing(0.55f, 0.05f, 0.75f, 0.25f)

/** 0=Gentle, 1=Bouncy, 2=Snappy, 3=Dramatic */
private fun petalOpenEasing(style: Int) = when (style) {
    0 -> FastOutSlowInEasing
    2 -> CubicBezierEasing(0.2f, 0f, 0f, 1f)
    3 -> CubicBezierEasing(0.15f, 1.35f, 0.25f, 1f)
    else -> BloomOpenEasing // Bouncy
}

private fun petalCloseEasing(style: Int) = when (style) {
    0 -> FastOutSlowInEasing
    2 -> CubicBezierEasing(0.4f, 0f, 1f, 1f)
    3 -> CubicBezierEasing(0.6f, 0.05f, 0.8f, 0.2f)
    else -> BloomCloseEasing
}

private fun petalFoldDegrees(style: Int) = when (style) {
    0 -> 14f
    2 -> 20f
    3 -> 42f
    else -> 28f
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
    val openEasing = remember(settings.petalStyle) { petalOpenEasing(settings.petalStyle) }
    val closeEasing = remember(settings.petalStyle) { petalCloseEasing(settings.petalStyle) }
    val foldDegrees = if (settings.petalFold) petalFoldDegrees(settings.petalStyle) else 0f
    val staggerAmount = settings.petalStagger.coerceIn(0f, 1f)
    val enableRipple = settings.petalRipple && !isEfficient
    val enableSwayUser = settings.petalSway

    // ── Bloom state (Animatable → dibaca di layer/draw, minim recomposition) ──
    var bloomed by remember { mutableStateOf(false) }
    val bloomProgress = remember { Animatable(0f) }
    val bloomRipple = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(durationScale, settings.petalStyle, settings.petalAutoBloom) {
        if (!settings.petalAutoBloom) {
            bloomProgress.snapTo(1f)
            bloomRipple.snapTo(0f)
            bloomed = true
            return@LaunchedEffect
        }
        bloomProgress.snapTo(0f)
        bloomRipple.snapTo(0f)
        val openMs = (780 * durationScale).toInt().coerceAtLeast(220)
        val rippleMs = (640 * durationScale).toInt().coerceAtLeast(180)
        if (enableRipple) {
            launch {
                bloomRipple.animateTo(1f, tween(rippleMs, easing = FastOutSlowInEasing))
            }
        }
        bloomProgress.animateTo(1f, tween(openMs, easing = openEasing))
        bloomed = true
    }

    fun openBloom() {
        scope.launch {
            if (settings.allowHaptic) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            bloomed = true
            val openMs = (760 * durationScale).toInt().coerceAtLeast(220)
            val rippleMs = (600 * durationScale).toInt().coerceAtLeast(160)
            if (enableRipple) {
                launch {
                    bloomRipple.snapTo(0f)
                    bloomRipple.animateTo(1f, tween(rippleMs, easing = FastOutSlowInEasing))
                }
            }
            bloomProgress.animateTo(1f, tween(openMs, easing = openEasing))
        }
    }

    fun closeBloom() {
        scope.launch {
            if (settings.allowHaptic) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            bloomed = false
            val closeMs = (360 * durationScale).toInt().coerceAtLeast(150)
            bloomProgress.animateTo(0f, tween(closeMs, easing = closeEasing))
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
        val cy = heightPx * 0.48f
        val halfIcon = iconPx * 0.5f

        val slots = remember(ordered.size, widthPx, heightPx, iconPx, favCount) {
            generateFlowerSlots(
                count = ordered.size,
                centerFavoriteCount = favCount.coerceAtMost(ordered.size),
                width = widthPx,
                height = heightPx,
                iconSize = iconPx,
                centerRadius = centerBtnPx * 0.62f
            )
        }

        // Precompute stagger constants per slot (no per-frame alloc)
        val petalParams = remember(slots, staggerAmount) {
            slots.map { slot ->
                val ringNorm = (slot.ring.toFloat() / slot.maxRing.coerceAtLeast(1)).coerceIn(0f, 1f)
                val angleNorm = ((slot.angle / (2f * PI.toFloat())) % 1f + 1f) % 1f
                // staggerAmount 0 = serempak, 1 = penuh
                val staggerStart = (ringNorm * 0.34f + angleNorm * 0.06f) * staggerAmount
                val denom = (1f - staggerStart).coerceAtLeast(0.2f)
                PetalAnimParam(
                    slot = slot,
                    staggerStart = staggerStart,
                    denom = denom,
                    foldSign = if ((slot.ring + slot.angle.toRawBits()) and 1 == 0) 1f else -1f
                )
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
        val glowState = holo.animateFloat(
            initialValue = 0.6f,
            targetValue = 0.85f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = when {
                        isEfficient -> 10_000
                        isPerformance -> 3200
                        else -> 4800
                    },
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "softGlow"
        )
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
        val sparkleCount = when {
            isEfficient -> 0
            isPerformance -> 12
            else -> 6
        }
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
                    val softGlow = if (isEfficient) 0.65f else glowState.value
                    val holoPhase = if (isEfficient) 0f else phaseState.value
                    val base = min(size.width, size.height) * 0.46f
                    val c = Offset(cx, cy)

                    // Halo — 1 radial circle
                    val haloR = base * (1.15f + 0.35f * progress)
                    val haloA = 0.08f + 0.12f * progress * softGlow
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                HoloCyan.copy(alpha = haloA),
                                HoloMagenta.copy(alpha = haloA * 0.55f),
                                Color.Transparent
                            ),
                            center = c,
                            radius = haloR
                        ),
                        radius = haloR,
                        center = c
                    )

                    // Ripple hanya saat animasi aktif
                    if (ripple in 0.02f..0.97f) {
                        val rippleR = base * (0.15f + 1.5f * ripple)
                        val rippleA = (1f - ripple) * 0.28f * softGlow
                        drawCircle(
                            color = HoloCyan.copy(alpha = rippleA * 0.5f),
                            radius = rippleR,
                            center = c,
                            style = Stroke(width = 2f * (1f - ripple * 0.4f))
                        )
                        if (isPerformance) {
                            drawCircle(
                                color = HoloMagenta.copy(alpha = rippleA * 0.25f),
                                radius = rippleR * 0.92f,
                                center = c,
                                style = Stroke(width = 1.2f)
                            )
                        }
                    }

                    // Core glow
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                HoloSoftWhite.copy(alpha = 0.18f * softGlow),
                                HoloMagenta.copy(alpha = 0.08f * softGlow),
                                Color.Transparent
                            ),
                            center = c,
                            radius = base * 0.34f
                        ),
                        radius = base * 0.34f,
                        center = c
                    )

                    // Sparkles — jumlah per tier
                    if (sparkleCount > 0 && progress > 0.05f) {
                        val twoPi = (2f * PI).toFloat()
                        for (i in 0 until sparkleCount) {
                            val ang = (i.toFloat() / sparkleCount) * twoPi + holoPhase * twoPi * 0.3f
                            val r = base * (0.42f + 0.48f * progress) * (0.8f + 0.2f * (i % 3) / 2f)
                            val px = c.x + cos(ang) * r
                            val py = c.y + sin(ang) * r
                            val a = progress * (0.18f + 0.35f * softGlow)
                            if (a > 0.05f) {
                                val col = when (i % 4) {
                                    0 -> HoloCyan
                                    1 -> HoloMagenta
                                    2 -> HoloGold
                                    else -> HoloViolet
                                }
                                drawCircle(
                                    color = col.copy(alpha = a * 0.55f),
                                    radius = 1.6f + (i % 3) * 0.8f,
                                    center = Offset(px, py)
                                )
                            }
                        }
                    }
                }
        ) {
            // ── Petals: pure GPU transforms via graphicsLayer ────────────────
            petalParams.forEachIndexed { index, param ->
                if (index >= ordered.size) return@forEachIndexed
                val app = ordered[index]
                val slot = param.slot
                val targetTx = slot.x - halfIcon
                val targetTy = slot.y - halfIcon
                val originTx = cx - halfIcon
                val originTy = cy - halfIcon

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
                        val eased = localT * localT * (3f - 2f * localT)

                        translationX = originTx + (targetTx - originTx) * eased
                        translationY = originTy + (targetTy - originTy) * eased

                        val s = 0.12f + 0.88f * eased
                        scaleX = s
                        scaleY = s
                        alpha = (eased * 1.12f).coerceIn(0f, 1f)

                        val fold = param.foldSign * foldAmt * (1f - eased)
                        val sway = if (enableSway && progress > 0.92f) {
                            val idle = swayState.value
                            sin((idle * 2f * PI + slot.angle).toDouble()).toFloat() * 2f
                        } else 0f
                        rotationZ = fold + sway
                        transformOrigin = TransformOrigin.Center
                        compositingStrategy = if (alpha < 0.99f) {
                            CompositingStrategy.ModulateAlpha
                        } else {
                            CompositingStrategy.Auto
                        }
                    }
                )
            }

            // ── Tombol bunga di BAWAH TENGAH ─────────────────────────────────
            // Kelopak tetap mekar dari pusat area; tombol kontrol dipindah ke bawah.
            val btnMargin = centerBtnPx * 0.35f
            val btnY = heightPx - centerBtnPx - btnMargin
            CenterPetalButton(
                size = centerBtnDp,
                bloomed = bloomed,
                allowShadow = allowCenterShadow,
                isPerformance = isPerformance,
                onClick = { toggleBloom() },
                modifier = Modifier.graphicsLayer {
                    translationX = cx - centerBtnPx * 0.5f
                    translationY = btnY
                    val p = bloomProgress.value
                    val pulse = 0.94f + 0.06f * p
                    scaleX = pulse
                    scaleY = pulse
                    if (isPerformance) {
                        rotationZ = phaseState.value * 8f * if (p > 0.5f) 1f else -0.4f
                    }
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
    val foldSign: Float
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
    val icon by produceState<ImageBitmap?>(initialValue = null, app.packageName) {
        value = withContext(Dispatchers.IO) { IconCache.get(context, app.packageName) }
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

    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .fillMaxSize()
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
                    modifier = Modifier.size(size * 0.90f)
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
    val raw = sqrt(area / count.coerceAtLeast(1)) * 0.86f
    return raw.coerceIn(sidePx * 0.048f, sidePx * 0.135f)
}

/** Slot kelopak + metadata animasi. */
internal data class PetalSlot(
    val x: Float,
    val y: Float,
    val angle: Float,
    val ring: Int,
    val maxRing: Int
)

/**
 * Slot posisi kelopak — pure calculation, no Compose state.
 */
internal fun generateFlowerSlots(
    count: Int,
    centerFavoriteCount: Int,
    width: Float,
    height: Float,
    iconSize: Float,
    centerRadius: Float
): List<PetalSlot> {
    if (count <= 0) return emptyList()

    val cx = width * 0.5f
    val cy = height * 0.48f
    val maxR = min(width, height) * 0.42f
    val minR = centerRadius + iconSize * 0.72f
    val minDist = iconSize * 0.90f

    val result = ArrayList<PetalSlot>(count)

    fun canPlace(x: Float, y: Float): Boolean {
        for (existing in result) {
            if (hypot(x - existing.x, y - existing.y) < minDist) return false
        }
        return true
    }

    val rings = when {
        count <= 8 -> 1
        count <= 20 -> 2
        count <= 40 -> 3
        else -> 4
    }
    val favSlots = centerFavoriteCount.coerceAtMost(count)
    var placed = 0

    for (ring in 1..rings) {
        if (placed >= count) break
        val t = ring / (rings + 0.35f)
        val radius = minR + (maxR - minR) * t
        val remaining = count - placed
        val idealOnRing = when (ring) {
            1 -> (if (favSlots > 0) favSlots.coerceAtLeast(6) else 8).coerceAtMost(remaining)
            2 -> 12.coerceAtMost(remaining)
            3 -> 16.coerceAtMost(remaining)
            else -> remaining
        }
        val onRing = idealOnRing.coerceAtLeast(1)
        val angleOffset = ring * 0.31f

        for (i in 0 until onRing) {
            if (placed >= count) break
            val ang = (i.toFloat() / onRing) * 2f * PI.toFloat() + angleOffset
            val rJitter = 1f + 0.045f * sin(i * 1.7f + ring)
            val x = cx + cos(ang.toDouble()).toFloat() * radius * rJitter
            val y = cy + sin(ang.toDouble()).toFloat() * radius * rJitter
            if (canPlace(x, y)) {
                result += PetalSlot(x, y, ang, ring - 1, rings - 1)
                placed++
            }
        }
    }

    var guard = 0
    while (result.size < count && guard < count * 4) {
        val golden = 2.399963f
        val ang = result.size * golden + guard * 0.07f
        val r = minR + (maxR - minR) * ((result.size + 1f) / (count + 1f)).coerceIn(0.15f, 1f)
        val x = cx + cos(ang.toDouble()).toFloat() * r
        val y = cy + sin(ang.toDouble()).toFloat() * r
        if (canPlace(x, y)) {
            val ringApprox = ((r - minR) / (maxR - minR).coerceAtLeast(1f) * rings)
                .toInt().coerceIn(0, rings - 1)
            result += PetalSlot(x, y, ang, ringApprox, rings - 1)
        }
        guard++
    }

    if (centerFavoriteCount > 0 && result.isNotEmpty()) {
        val sortedByCenter = result.withIndex()
            .sortedBy { hypot(it.value.x - cx, it.value.y - cy) }
        val reordered = ArrayList<PetalSlot>(result.size)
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
