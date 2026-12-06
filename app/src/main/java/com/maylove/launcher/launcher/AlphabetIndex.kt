package com.maylove.launcher.launcher

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.roundToInt

private val DefaultAccent = Color(0xFFFF8AB4)

/**
 * Karakter khusus di paling bawah indeks alfabet.
 * Ketuk/geser ke sini membuka menu pengaturan launcher.
 */
internal const val SETTINGS_INDEX_CHAR = 'π'

/** Lebar sebaran efek gelombang, dalam satuan slot huruf. */
private const val WAVE_SIGMA = 1.15f

/** Seberapa besar huruf membesar tepat di bawah jari (0.9 = +90%). */
private const val WAVE_SCALE = 0.9f

/**
 * Indeks alfabet premium (dipakai Home dan All Apps).
 *
 * - Satu gestur: sentuh, geser, lepas. Tanpa tap-slop, jadi huruf langsung terpilih saat jari turun.
 * - Pemetaan jari -> huruf akurat; tiap huruf memakai slot setinggi yang sama.
 * - Efek gelombang (fisheye): huruf dekat jari membesar, bergeser ke arah daftar, dan berwarna pink.
 * - Cahaya lembut mengikuti jari dan panel kaca muncul dengan pegas saat disentuh.
 * - Bubble menempel pada huruf terpilih dengan pegas, sedikit meregang saat bergerak cepat,
 *   dan hurufnya bergulir seperti odometer ke atas/bawah sesuai arah geser.
 * - Haptik dan callback hanya saat huruf BERUBAH, bukan di setiap event geser.
 * - Semua animasi per-frame dibaca di fase draw (graphicsLayer/drawBehind), tanpa recomposition.
 *
 * @param onSelect dipanggil saat huruf terpilih berubah. `first` true untuk sentuhan pertama.
 * @param onCommit dipanggil sekali saat jari dilepas dengan huruf terakhir.
 * @param highlight huruf yang ditandai secara pasif (mis. bagian yang sedang terlihat), tanpa bubble.
 */
@Composable
internal fun AlphabetIndex(
    letters: List<Char>,
    modifier: Modifier = Modifier,
    highlight: Char? = null,
    accent: Color = DefaultAccent,
    hapticEnabled: Boolean = true,
    onPressChange: (Boolean) -> Unit = {},
    onSelect: (letter: Char, first: Boolean) -> Unit = { _, _ -> },
    onCommit: (Char) -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current
    val glowColor = remember(accent) { lerp(accent, Color(0xFFE91E63), 0.35f) }
    val bubbleBrush = remember(accent) {
        Brush.linearGradient(listOf(accent, lerp(accent, Color.Black, 0.28f)))
    }
    val currentSelect by rememberUpdatedState(onSelect)
    val currentCommit by rememberUpdatedState(onCommit)
    val currentPress by rememberUpdatedState(onPressChange)
    val currentHaptic by rememberUpdatedState(hapticEnabled)

    var pressed by remember { mutableStateOf(false) }
    var touchedLetter by remember { mutableStateOf<Char?>(null) }
    // Posisi jari dalam satuan slot; pusat slot k bernilai k.
    var fingerSlot by remember { mutableFloatStateOf(0f) }
    var railWidthPx by remember { mutableIntStateOf(0) }
    var railHeightPx by remember { mutableIntStateOf(0) }

    val slotCount = letters.size
    val shown: Char? = if (pressed) touchedLetter else null
    val shownSlot = shown?.let { letters.indexOf(it) }?.takeIf { it >= 0 } ?: -1

    val engage = animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
        label = "index-engage"
    )
    val focus = animateFloatAsState(
        targetValue = fingerSlot,
        animationSpec = spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessHigh),
        label = "index-focus"
    )
    val bubbleSlot = animateFloatAsState(
        targetValue = shownSlot.coerceAtLeast(0).toFloat(),
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "bubble-slot"
    )
    val bubbleShow = animateFloatAsState(
        targetValue = if (shown != null) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium),
        label = "bubble-show"
    )

    // Simpan huruf terakhir agar teks bubble tidak hilang lebih dulu saat animasi keluar.
    var lastShown by remember { mutableStateOf(' ') }
    LaunchedEffect(shown) { if (shown != null) lastShown = shown }
    // Pada sentuhan pertama `lastShown` belum terisi; pakai huruf yang sedang disentuh langsung.
    val displayLetter = shown ?: lastShown

    // "Pop" kecil setiap huruf berganti.
    val pop = remember { Animatable(1f) }
    LaunchedEffect(lastShown) {
        pop.snapTo(0.84f)
        pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
    }

    Box(
        modifier = modifier
            .semantics { contentDescription = "Indeks alfabet" }
            .onSizeChanged {
                railWidthPx = it.width
                railHeightPx = it.height
            }
            .drawBehind {
                val a = engage.value.coerceIn(0f, 1f)
                if (a > 0.01f) {
                    val radius = CornerRadius(size.width / 2f, size.width / 2f)
                    // Panel kaca
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.13f * a), Color.White.copy(alpha = 0.05f * a))
                        ),
                        cornerRadius = radius
                    )
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.14f * a),
                        cornerRadius = radius,
                        style = Stroke(width = 1.dp.toPx())
                    )
                    // Cahaya lembut mengikuti jari
                    if (slotCount > 0) {
                        val slotH = size.height / slotCount
                        val cy = (focus.value + 0.5f) * slotH
                        val r = 26.dp.toPx()
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(glowColor.copy(alpha = 0.42f * a), Color.Transparent),
                                center = Offset(size.width / 2f + 6.dp.toPx(), cy),
                                radius = r
                            ),
                            radius = r,
                            center = Offset(size.width / 2f + 6.dp.toPx(), cy)
                        )
                    }
                }
            }
            .pointerInput(letters) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val slots = letters.size
                    var current: Char? = null

                    fun update(y: Float, first: Boolean) {
                        if (slots == 0 || size.height <= 0) return
                        val slot = (y / size.height * slots - 0.5f).coerceIn(0f, (slots - 1).toFloat())
                        fingerSlot = slot
                        val letter = letters[slot.roundToInt().coerceIn(0, slots - 1)]
                        if (letter != current) {
                            current = letter
                            touchedLetter = letter
                            if (currentHaptic) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentSelect(letter, first)
                        }
                    }

                    pressed = true
                    currentPress(true)
                    update(down.position.y, true)
                    down.consume()

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            change.consume()
                            break
                        }
                        update(change.position.y, false)
                        change.consume()
                    }

                    pressed = false
                    currentPress(false)
                    current?.let { currentCommit(it) }
                }
            }
    ) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            letters.forEachIndexed { i, letter ->
                IndexLetter(
                    label = letter.toString(),
                    slot = i,
                    passive = highlight == letter,
                    accent = accent,
                    focus = focus,
                    engage = engage,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (bubbleShow.value > 0.01f && slotCount > 0) {
            val bubbleSize = 60.dp
            Box(
                modifier = Modifier
                    .requiredSize(bubbleSize)
                    .align(Alignment.TopStart)
                    .offset {
                        val slotH = railHeightPx.toFloat() / slotCount
                        val centerY = (bubbleSlot.value + 0.5f) * slotH
                        IntOffset(
                            x = railWidthPx + 14.dp.roundToPx(),
                            y = (centerY - bubbleSize.toPx() / 2f).roundToInt()
                        )
                    }
                    .graphicsLayer {
                        // Spring bouncy bisa melewati 0 saat keluar; jangan sampai skala negatif (terbalik).
                        val appear = bubbleShow.value.coerceAtLeast(0f)
                        // Meregang vertikal selama bubble masih mengejar huruf target.
                        val travel = min(abs(shownSlot.coerceAtLeast(0) - bubbleSlot.value), 3f)
                        val s = appear * pop.value
                        scaleX = s * (1f - 0.04f * travel)
                        scaleY = s * (1f + 0.07f * travel)
                        alpha = appear.coerceIn(0f, 1f)
                        transformOrigin = TransformOrigin(0f, 0.5f)
                    }
                    .shadow(
                        elevation = 14.dp,
                        shape = CircleShape,
                        clip = false,
                        ambientColor = glowColor,
                        spotColor = glowColor
                    )
                    .clip(CircleShape)
                    .background(bubbleBrush)
                    .border(1.dp, Color(0x55FFFFFF), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                // Huruf bergulir ke arah geser: naik jika huruf berikutnya ada di bawah.
                AnimatedContent(
                    targetState = displayLetter,
                    contentAlignment = Alignment.Center,
                    transitionSpec = {
                        val down = letters.indexOf(targetState) >= letters.indexOf(initialState)
                        val dir = if (down) 1 else -1
                        (slideInVertically(tween(150)) { dir * it / 2 } + fadeIn(tween(110))) togetherWith
                            (slideOutVertically(tween(150)) { -dir * it / 2 } + fadeOut(tween(90)))
                    },
                    label = "bubble-letter"
                ) { letter ->
                    Text(
                        text = letter.toString(),
                        color = Color.White,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun IndexLetter(
    label: String,
    slot: Int,
    passive: Boolean,
    accent: Color,
    focus: State<Float>,
    engage: State<Float>,
    modifier: Modifier = Modifier
) {
    // Penanda pasif (bagian yang sedang terlihat) beranimasi halus masuk/keluar.
    val passiveAmount = animateFloatAsState(
        targetValue = if (passive) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow),
        label = "letter-passive"
    )
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier.graphicsLayer {
                // Dibaca di fase draw: tidak memicu recomposition di setiap frame.
                val d = abs(slot - focus.value)
                val influence = exp(-(d * d) / (2f * WAVE_SIGMA * WAVE_SIGMA)) * engage.value
                val p = passiveAmount.value
                val s = (1f + WAVE_SCALE * influence) * (1f + 0.18f * p)
                scaleX = s
                scaleY = s
                translationX = influence * 12.dp.toPx()
                alpha = (0.72f + 0.28f * maxOf(influence, p)).coerceIn(0f, 1f)
            },
            contentAlignment = Alignment.Center
        ) {
            Text(text = label, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Medium)
            // Lapisan pink: alpha-nya mengikuti gelombang/penanda, jadi warna berubah tanpa recomposition.
            Text(
                text = label,
                color = accent,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.graphicsLayer {
                    val d = abs(slot - focus.value)
                    val influence = exp(-(d * d) / (2f * WAVE_SIGMA * WAVE_SIGMA)) * engage.value
                    alpha = maxOf(influence * influence, passiveAmount.value).coerceIn(0f, 1f)
                }
            )
        }
    }
}
