package com.maylove.launcher.launcher

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import com.maylove.launcher.ui.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/**
 * Bahan visual Home: permukaan kaca, jam dengan digit bergulir, entrance bertahap, tepi daftar memudar,
 * dan tombol dengan umpan balik sentuh berpegas. Semua nilai animasi dibaca di fase draw (graphicsLayer).
 */

/** Permukaan kaca: gradien putih tipis + garis tepi halus. Terbaca di atas wallpaper terang maupun gelap. */
internal fun Modifier.glass(shape: Shape = RoundedCornerShape(18.dp)): Modifier = this
    .clip(shape)
    .background(GlassFillBrush)
    .border(0.8.dp, GlassBorderBrush, shape)

// Brush tanpa batas eksplisit mengikuti ukuran penggambaran, jadi aman dipakai bersama.
private val GlassFillBrush: Brush = Brush.verticalGradient(listOf(Color(0x30FFFFFF), Color(0x14FFFFFF)))
private val GlassBorderBrush: Brush = Brush.verticalGradient(listOf(Color(0x44FFFFFF), Color(0x10FFFFFF)))

/**
 * Tepi atas/bawah konten memudar halus, sehingga item tidak terpotong kasar di bawah jam atau di tepi layar.
 *
 * Offscreen compositing (diperlukan untuk [BlendMode.DstIn]) mahal di GPU lemah. Skip sepenuhnya
 * bila kedua tepi nol, dan pada tier efficient/reduced cukup skip fade agar hemat satu full-screen
 * intermediate buffer per frame scroll.
 */
@Composable
internal fun Modifier.fadingEdges(top: Dp = 20.dp, bottom: Dp = 40.dp): Modifier {
    val motion = LocalAdaptiveMotion.current
    if (top <= 0.dp && bottom <= 0.dp) return this
    // Offscreen + DstIn = 1 full-screen intermediate buffer per frame scroll.
    // Hanya aktif di tier performance; balanced/efficient/reduced lewati (hemat GPU besar).
    if (motion.tier != "performance") return this
    return this
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        // drawWithCache: brush dibuat sekali per ukuran, bukan di setiap frame scroll.
        .drawWithCache {
            val t = top.toPx()
            val b = bottom.toPx()
            val topFade = Brush.verticalGradient(0f to Color.Transparent, 1f to Color.Black, startY = 0f, endY = t)
            val bottomFade = Brush.verticalGradient(
                0f to Color.Black, 1f to Color.Transparent,
                startY = size.height - b, endY = size.height
            )
            onDrawWithContent {
            drawContent()
            if (t > 0f) {
                drawRect(
                    brush = topFade,
                    size = Size(size.width, t),
                    blendMode = BlendMode.DstIn
                )
            }
            if (b > 0f) {
                drawRect(
                    brush = bottomFade,
                    topLeft = Offset(0f, size.height - b),
                    size = Size(size.width, b),
                    blendMode = BlendMode.DstIn
                )
            }
            }
        }
}

/**
 * Entrance bertahap: naik 28dp sambil memudar masuk, dengan jeda per indeks.
 * [enabled] dimatikan setelah Home tampil sebentar, agar item yang baru tergulir masuk tidak ikut beranimasi.
 */
@Composable
internal fun Modifier.entrance(enabled: Boolean, index: Int): Modifier {
    if (!enabled) return this
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(index.coerceIn(0, 9) * 55L)
        progress.animateTo(1f, tween(480, easing = FastOutSlowInEasing))
    }
    return this.graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * 28.dp.toPx()
    }
}

/** Konten yang muncul sekali dengan fade + membuka tinggi secara halus (tanpa animasi keluar). */
@Composable
internal fun Appear(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val state = remember { MutableTransitionState(false).apply { targetState = true } }
    AnimatedVisibility(
        visibleState = state,
        modifier = modifier,
        enter = fadeIn(tween(320)) + expandVertically(spring(stiffness = Spring.StiffnessMediumLow)),
        exit = ExitTransition.None
    ) { content() }
}

/**
 * Jam: setiap digit yang berubah bergulir ke atas (odometer); digit lain diam.
 * Kunci slot dihitung dari kanan, sehingga pergantian 9:59 -> 10:00 tetap menjaga identitas slot menit.
 */
@Composable
internal fun AnimatedClock(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    fontSize: TextUnit = 62.sp
) {
    val style = remember(fontSize, color) {
        TextStyle(
            color = color,
            fontSize = fontSize,
            fontWeight = FontWeight.Light,
            letterSpacing = (-1.5).sp,
            fontFeatureSettings = "tnum",
            shadow = Shadow(Color(0x55000000), Offset(0f, 3f), 14f)
        )
    }
    Row(modifier) {
        for (i in text.indices) {
            key(text.length - i) {
                val ch = text[i]
                if (ch.isDigit()) {
                    AnimatedContent(
                        targetState = ch,
                        transitionSpec = {
                            (slideInVertically(tween(420, easing = FastOutSlowInEasing)) { it / 2 } + fadeIn(tween(320))) togetherWith
                                (slideOutVertically(tween(320, easing = FastOutSlowInEasing)) { -it / 2 } + fadeOut(tween(220)))
                        },
                        label = "clock-digit"
                    ) { c -> Text(c.toString(), style = style) }
                } else {
                    Text(ch.toString(), style = style.copy(color = color.copy(alpha = 0.65f)))
                }
            }
        }
    }
}

internal fun greetingFor(hour: Int): String = when (hour) {
    in 4..10 -> "Selamat pagi"
    in 11..14 -> "Selamat siang"
    in 15..17 -> "Selamat sore"
    else -> "Selamat malam"
}

/** Tombol bulat kaca (area sentuh 48dp) dengan skala pegas saat ditekan. */
@Composable
internal fun HomeIconButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.86f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "icon-press"
    )
    Box(
        Modifier
            .size(48.dp)
            .clickable(interactionSource = source, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .size(38.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .glass(CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, description, tint = Color.White.copy(alpha = 0.92f), modifier = Modifier.size(19.dp))
        }
    }
}

/**
 * Tombol bunga di Home — membuka Flower Petal (semua aplikasi).
 * Tanpa denyut; gradasi holografik cyan–magenta.
 */
@Composable
internal fun MayloveButton(accent: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val press by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "flower-press"
    )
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
                Color(0xFF5CE1FF),
                Color(0xFFFFD56A),
                Color(0xFFFF5CE1),
                Color(0xFFB794FF),
                Color(0xFF5CE1FF)
            )
        )
    }
    Box(modifier.size(72.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(56.dp)
                .graphicsLayer {
                    scaleX = press
                    scaleY = press
                }
                .shadow(
                    8.dp,
                    CircleShape,
                    clip = false,
                    ambientColor = Color(0xFF5CE1FF),
                    spotColor = Color(0xFFFF5CE1)
                )
                .clip(CircleShape)
                .background(fillBrush)
                .border(1.5.dp, borderBrush, CircleShape)
                .clickable(interactionSource = source, indication = null, onClick = onClick)
                .semantics { contentDescription = com.maylove.launcher.ui.localizedUiText("Buka semua aplikasi") },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "❀",
                color = Color(0xFF1A0A2E).copy(alpha = 0.85f),
                fontSize = 22.sp
            )
        }
    }
}

/** Keadaan kosong: kartu kaca dengan bintang yang melayang pelan. */
@Composable
internal fun EmptyFavorites(accent: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val animate = LocalLauncherStarted.current && LocalAdaptiveMotion.current.tier == "performance"
    val bobState = if (animate) {
        val infinite = rememberInfiniteTransition(label = "empty-float")
        infinite.animateFloat(
            initialValue = -3f,
            targetValue = 3f,
            animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "bob"
        )
    } else remember { mutableFloatStateOf(0f) }
    val bob by bobState
    Column(
        modifier
            .fillMaxWidth()
            .glass(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .padding(20.dp)
    ) {
        Icon(
            Icons.Outlined.StarOutline,
            contentDescription = null,
            tint = accent,
            modifier = Modifier
                .size(28.dp)
                .graphicsLayer { translationY = bob.dp.toPx() }
        )
        Spacer(Modifier.height(10.dp))
        Text("Mulai dengan favoritmu", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Medium)
        Text(
            "Ketuk tombol bunga di bawah untuk membuka semua aplikasi, lalu tahan sebuah aplikasi dan pilih \u201cTambah ke favorit\u201d.",
            color = Color(0xB3FFFFFF),
            fontSize = 13.sp,
            lineHeight = 19.sp,
            modifier = Modifier.padding(top = 6.dp)
        )
    }
}

/** Tiga batang equalizer yang bergerak saat lagu diputar. */
@Composable
internal fun EqualizerBars(color: Color, modifier: Modifier = Modifier) {
    val animate = LocalLauncherStarted.current && LocalAdaptiveMotion.current.tier == "performance"
    val levels = if (animate) {
        val infinite = rememberInfiniteTransition(label = "eq")
        Triple(
            infinite.animateFloat(0.3f, 1f, infiniteRepeatable(tween(520, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "eq-a"),
            infinite.animateFloat(0.4f, 1f, infiniteRepeatable(tween(680, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "eq-b"),
            infinite.animateFloat(0.25f, 1f, infiniteRepeatable(tween(410, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "eq-c")
        )
    } else {
        Triple(
            remember { mutableFloatStateOf(0.58f) },
            remember { mutableFloatStateOf(0.82f) },
            remember { mutableFloatStateOf(0.46f) }
        )
    }
    val a by levels.first
    val b by levels.second
    val c by levels.third
    Row(
        modifier.height(16.dp),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        Box(
            Modifier
                .size(width = 3.dp, height = 16.dp)
                .graphicsLayer { scaleY = a; transformOrigin = TransformOrigin(0.5f, 1f) }
                .background(color, RoundedCornerShape(2.dp))
        )
        Box(
            Modifier
                .size(width = 3.dp, height = 16.dp)
                .graphicsLayer { scaleY = b; transformOrigin = TransformOrigin(0.5f, 1f) }
                .background(color, RoundedCornerShape(2.dp))
        )
        Box(
            Modifier
                .size(width = 3.dp, height = 16.dp)
                .graphicsLayer { scaleY = c; transformOrigin = TransformOrigin(0.5f, 1f) }
                .background(color, RoundedCornerShape(2.dp))
        )
    }
}
