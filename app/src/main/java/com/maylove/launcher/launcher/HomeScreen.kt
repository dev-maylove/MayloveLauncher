package com.maylove.launcher.launcher

import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import android.text.format.DateFormat as AndroidDateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.ui.viewinterop.AndroidView
import android.widget.ImageView
import android.app.WallpaperManager
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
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
    val motion = LocalAdaptiveMotion.current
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
    var parallaxTargetX by remember { mutableFloatStateOf(0f) }
    var parallaxTargetY by remember { mutableFloatStateOf(0f) }
    val parallaxX by animateFloatAsState(
        targetValue = parallaxTargetX,
        animationSpec = spring(stiffness = 180f, dampingRatio = 0.72f),
        label = "wallpaper-parallax-x"
    )
    val parallaxY by animateFloatAsState(
        targetValue = parallaxTargetY,
        animationSpec = spring(stiffness = 180f, dampingRatio = 0.72f),
        label = "wallpaper-parallax-y"
    )

    Box(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .background(Brush.verticalGradient(listOf(Color(0x55210D35), Color(0x220B0614), Color(0x66080512))))
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = { onOpenAllApps() })
            }
            // Observer gesture tidak mengonsumsi event, sehingga scroll dan klik anak tetap normal.
            .pointerInput(motion.enableParallax) {
                if (motion.enableParallax) {
                    // Observe the Initial pass without consuming events, preserving child clicks/scroll.
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val pressedChange = event.changes.firstOrNull { it.pressed }
                            if (pressedChange != null) {
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                val h = size.height.toFloat().coerceAtLeast(1f)
                                parallaxTargetX = ((pressedChange.position.x / w) - 0.5f) * 10f
                                parallaxTargetY = ((pressedChange.position.y / h) - 0.5f) * 8f
                            } else {
                                parallaxTargetX = 0f
                                parallaxTargetY = 0f
                            }
                        }
                    }
                }
            }
    ) {
        // Wallpaper sistem dengan gerak parallax sangat halus mengikuti titik sentuh.
        AndroidView(
            factory = { ctx ->
                ImageView(ctx).apply {
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    try {
                        setImageDrawable(WallpaperManager.getInstance(ctx).drawable)
                    } catch (_: Exception) {
                        setBackgroundColor(android.graphics.Color.rgb(18, 10, 28))
                    }
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = if (motion.enableParallax) parallaxX else 0f
                    translationY = if (motion.enableParallax) parallaxY else 0f
                    scaleX = if (motion.enableParallax) 1.035f else 1.01f
                    scaleY = if (motion.enableParallax) 1.035f else 1.01f
                }
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color(0x99210D35), Color(0x770B0614), Color(0xCC080512)))
            )
        )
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
                color = Color(0xFFE6D8F5),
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

        // Indeks alfabet premium di TEPI KIRI (bubble terintegrasi di dalam rail)
        if (alphabet.isNotEmpty()) {
            AlphabetRail(
                letters = alphabet,
                activeLetter = activeLetter,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight(0.55f)
                    .padding(start = 4.dp, top = 8.dp, bottom = 8.dp)
                    .width(34.dp),
                onLetter = { letter ->
                    activeLetter = letter
                    scope.launch {
                        delay(60)
                        onOpenLetter(letter)
                        delay(280)
                        if (activeLetter == letter) activeLetter = null
                    }
                }
            )
        }

        // Gesture handle: swipe up membuka App Drawer, swipe down membuka pencarian.
        // Area gesture sengaja dibatasi di handle agar tidak mengganggu scroll daftar favorit.
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 6.dp)
                .size(width = 76.dp, height = 28.dp)
                .clip(RoundedCornerShape(50))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x44FFFFFF), Color(0x18FFFFFF))
                    )
                )
                .border(
                    1.dp,
                    Brush.horizontalGradient(
                        listOf(Color(0x22FFFFFF), Color(0x88E9C7FF), Color(0x22FFFFFF))
                    ),
                    RoundedCornerShape(50)
                )
                .pointerInput(Unit) {
                    var dragTotal = 0f
                    detectVerticalDragGestures(
                        onVerticalDrag = { change, amount ->
                            dragTotal += amount
                            change.consume()
                        },
                        onDragEnd = {
                            when {
                                dragTotal < -36.dp.toPx() -> onOpenAllApps()
                                dragTotal > 36.dp.toPx() -> onSearch()
                            }
                            dragTotal = 0f
                        },
                        onDragCancel = { dragTotal = 0f }
                    )
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = { onOpenAllApps() },
                        onLongPress = { onOpenSettings() }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier
                    .size(width = 30.dp, height = 3.dp)
                    .clip(CircleShape)
                    .background(Color(0xCCF2DFFF))
            )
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
    showFavoritesStar: Boolean = true,
    onLetter: (Char) -> Unit
) {
    val view = LocalView.current
    val context = LocalContext.current
    val density = LocalDensity.current
    val vibrator = remember(context) { context.alphabetVibrator() }
    val onLetterState = rememberUpdatedState(onLetter)

    // Shared spring specs (allocated once) — avoids per-frame object churn
    val popSpring = remember {
        spring<Float>(dampingRatio = 0.58f, stiffness = 520f)
    }
    val trackSpring = remember {
        spring<Float>(dampingRatio = 0.68f, stiffness = 600f)
    }
    val glowSpring = remember {
        spring<Float>(dampingRatio = 0.72f, stiffness = 380f)
    }

    var lastHapticLetter by remember { mutableStateOf<Char?>(null) }
    var fingerY by remember { mutableStateOf<Float?>(null) }
    var railHeightPx by remember { mutableFloatStateOf(0f) }

    val activeIndex = remember(activeLetter, letters) {
        activeLetter?.let { letters.indexOf(it).takeIf { i -> i >= 0 } }
    }

    // Single Animatable for bubble Y fraction — one continuous spring, not N states
    val bubbleFraction = remember { Animatable(0.5f) }
    val targetFraction = when {
        fingerY != null && railHeightPx > 0f ->
            (fingerY!! / railHeightPx).coerceIn(0.05f, 0.95f)
        activeIndex != null && letters.isNotEmpty() -> {
            val starFrac = if (showFavoritesStar) 0.07f else 0f
            val usable = 1f - starFrac
            (starFrac + ((activeIndex + 0.5f) / letters.size) * usable).coerceIn(0.05f, 0.95f)
        }
        else -> 0.5f
    }
    LaunchedEffect(targetFraction) {
        bubbleFraction.animateTo(targetFraction, animationSpec = trackSpring)
    }

    // Glow intensity driven by presence of active letter (one animation, not per-letter)
    val glowProgress = remember { Animatable(0f) }
    LaunchedEffect(activeLetter != null) {
        if (activeLetter != null) {
            glowProgress.animateTo(1f, animationSpec = glowSpring)
        } else {
            glowProgress.animateTo(0f, animationSpec = tween(90, easing = FastOutSlowInEasing))
        }
    }

    fun fireHaptic(kind: AlphabetHaptic) {
        performAlphabetHaptic(view, vibrator, kind)
    }

    fun selectFromY(y: Float, height: Float, dragging: Boolean) {
        if (letters.isEmpty() || height <= 0f) return
        val idx = letterIndexFromY(y, height, letters.size, showFavoritesStar)
        val letter = letters[idx]
        if (letter != lastHapticLetter) {
            fireHaptic(if (dragging) AlphabetHaptic.ScrubTick else AlphabetHaptic.Select)
            lastHapticLetter = letter
        }
        onLetterState.value(letter)
    }

    Box(
        modifier = modifier
            .onSizeChanged { railHeightPx = it.height.toFloat() }
            .pointerInput(letters, showFavoritesStar) {
                detectVerticalDragGestures(
                    onDragStart = { offset ->
                        fingerY = offset.y
                        fireHaptic(AlphabetHaptic.DragStart)
                        selectFromY(offset.y, size.height.toFloat(), dragging = true)
                    },
                    onVerticalDrag = { change, _ ->
                        change.consume()
                        fingerY = change.position.y
                        selectFromY(change.position.y, size.height.toFloat(), dragging = true)
                    },
                    onDragEnd = {
                        fingerY = null
                        lastHapticLetter = null
                        fireHaptic(AlphabetHaptic.DragEnd)
                    },
                    onDragCancel = {
                        fingerY = null
                        lastHapticLetter = null
                    }
                )
            }
    ) {
        // Soft translucent rail pill
        Box(
            Modifier
                .matchParentSize()
                .padding(horizontal = 1.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0x28101820))
        )
        Box(
            Modifier
                .matchParentSize()
                .padding(horizontal = 1.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0x18FFFFFF))
        )

        Column(
            Modifier
                .fillMaxSize()
                .padding(vertical = 8.dp, horizontal = 1.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (showFavoritesStar) {
                Text(
                    "★",
                    color = Color(0xAAFFFFFF),
                    fontSize = 9.sp,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }
            letters.forEach { letter ->
                val selected = activeLetter == letter
                // Only the active letter pays for a spring; inactive uses cheap tween
                val scale by animateFloatAsState(
                    targetValue = if (selected) 1.72f else 1f,
                    animationSpec = if (selected) popSpring else tween(90),
                    label = "rail-scale"
                )
                AlphabetLetterCell(
                    letter = letter,
                    selected = selected,
                    scale = scale,
                    glowProgress = if (selected) glowProgress.value else 0f,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    onClick = {
                        fireHaptic(AlphabetHaptic.Select)
                        onLetterState.value(letter)
                    }
                )
            }
        }

        // Premium floating letter bubble — tracks active letter / finger
        AnimatedVisibility(
            visible = activeLetter != null,
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxHeight()
                .padding(start = 32.dp),
            enter = fadeIn(tween(70)) + scaleIn(
                initialScale = 0.4f,
                animationSpec = popSpring
            ),
            exit = fadeOut(tween(90)) + scaleOut(targetScale = 0.65f, animationSpec = tween(90))
        ) {
            val bubbleSizePx = with(density) { 64.dp.toPx() }
            val g = glowProgress.value
            Box(Modifier.fillMaxHeight()) {
                Box(
                    Modifier
                        .offset {
                            val y = (bubbleFraction.value * railHeightPx) - (bubbleSizePx / 2f)
                            IntOffset(0, y.roundToInt())
                        }
                        .size(64.dp)
                        // Multi-layer radial bloom behind bubble
                        .drawBehind {
                            val c = center
                            // Outer soft bloom
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color(0x66FF5A9E),
                                        Color(0x22FF5A9E),
                                        Color.Transparent
                                    ),
                                    center = c,
                                    radius = size.minDimension * (0.72f + 0.18f * g)
                                ),
                                radius = size.minDimension * (0.72f + 0.18f * g),
                                center = c
                            )
                            // Mid hot glow
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color(0xAAFF7AB5),
                                        Color(0x44FF4D94),
                                        Color.Transparent
                                    ),
                                    center = c,
                                    radius = size.minDimension * 0.42f
                                ),
                                radius = size.minDimension * 0.42f,
                                center = c
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier
                            .size(54.dp)
                            .shadow((8 + 6 * g).dp, CircleShape, clip = false)
                            .clip(CircleShape)
                            .background(Color(0xF0E91E63)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            activeLetter?.toString().orEmpty(),
                            color = Color.White,
                            fontSize = 27.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AlphabetLetterCell(
    letter: Char,
    selected: Boolean,
    scale: Float,
    glowProgress: Float,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val tint = if (selected) Color(0xFFFF9EC0) else Color(0xCCFFFFFF)
    Box(
        modifier
            .clickable(onClick = onClick)
            .drawBehind {
                if (glowProgress <= 0.01f) return@drawBehind
                val c = center
                val base = size.minDimension
                // Wide soft bloom
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0x88FF4D94).copy(alpha = 0.55f * glowProgress),
                            Color(0x44FF4D94).copy(alpha = 0.25f * glowProgress),
                            Color.Transparent
                        ),
                        center = c,
                        radius = base * (1.1f + 0.35f * glowProgress)
                    ),
                    radius = base * (1.1f + 0.35f * glowProgress),
                    center = c
                )
                // Tight core bloom
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xCCFF8AB4).copy(alpha = 0.7f * glowProgress),
                            Color.Transparent
                        ),
                        center = c,
                        radius = base * 0.55f
                    ),
                    radius = base * 0.55f,
                    center = c
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            letter.toString(),
            color = tint,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.graphicsLayer(
                scaleX = scale,
                scaleY = scale
            )
        )
    }
}

private enum class AlphabetHaptic { DragStart, ScrubTick, Select, DragEnd }

private fun android.content.Context.alphabetVibrator(): Vibrator? {
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = getSystemService(VibratorManager::class.java)
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Vibrator::class.java)
        }
    } catch (_: Throwable) {
        null
    }
}

private fun performAlphabetHaptic(view: View, vibrator: Vibrator?, kind: AlphabetHaptic) {
    // Prefer framework haptic constants (respects user system settings / touch exploration)
    val handled = when (kind) {
        AlphabetHaptic.DragStart -> {
            if (Build.VERSION.SDK_INT >= 30) {
                view.performHapticFeedback(HapticFeedbackConstants.GESTURE_START)
            } else {
                view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            }
        }
        AlphabetHaptic.ScrubTick ->
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        AlphabetHaptic.Select -> {
            val click = if (Build.VERSION.SDK_INT >= 23) {
                view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
            } else false
            click || view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                || view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        }
        AlphabetHaptic.DragEnd -> {
            if (Build.VERSION.SDK_INT >= 30) {
                view.performHapticFeedback(HapticFeedbackConstants.GESTURE_END)
            } else {
                view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            }
        }
    }
    if (handled) return

    // Fallback waveform pattern for devices that ignore view haptics
    val v = vibrator ?: return
    if (!v.hasVibrator()) return
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val effect = when (kind) {
                AlphabetHaptic.DragStart ->
                    VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
                AlphabetHaptic.ScrubTick ->
                    VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
                AlphabetHaptic.Select ->
                    VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
                AlphabetHaptic.DragEnd ->
                    VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
            }
            v.vibrate(effect)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val (ms, amp) = when (kind) {
                AlphabetHaptic.Select -> 18L to 160
                AlphabetHaptic.ScrubTick -> 8L to 90
                else -> 10L to 70
            }
            v.vibrate(VibrationEffect.createOneShot(ms, amp))
        } else {
            @Suppress("DEPRECATION")
            v.vibrate(if (kind == AlphabetHaptic.Select) 18L else 8L)
        }
    } catch (_: Throwable) {
        // Ignore OEM restrictions
    }
}

private fun letterIndexFromY(
    y: Float,
    height: Float,
    letterCount: Int,
    hasStar: Boolean
): Int {
    if (letterCount <= 0 || height <= 0f) return 0
    val starFrac = if (hasStar) 0.07f else 0f
    val usable = (1f - starFrac).coerceAtLeast(0.01f)
    val normalized = ((y / height) - starFrac) / usable
    return (normalized * letterCount).toInt().coerceIn(0, letterCount - 1)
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
