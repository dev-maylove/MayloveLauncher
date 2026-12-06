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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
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
    .background(Brush.verticalGradient(listOf(Color(0x30FFFFFF), Color(0x14FFFFFF))))
    .border(0.8.dp, Brush.verticalGradient(listOf(Color(0x44FFFFFF), Color(0x10FFFFFF))), shape)

/** Panel Liquid Glass untuk area identitas Home; lapisan cahaya halus tanpa blur mahal. */
internal fun Modifier.liquidGlass(shape: Shape = RoundedCornerShape(26.dp)): Modifier = this
    .shadow(18.dp, shape, clip = false, ambientColor = Color(0x5539D9FF), spotColor = Color(0x4439D9FF))
    .clip(shape)
    .background(
        Brush.linearGradient(
            colors = listOf(
                Color(0x35FFFFFF),
                Color(0x16A9DFFF),
                Color(0x120B1630),
                Color(0x25FFFFFF)
            )
        )
    )
    .drawWithContent {
        drawContent()
        // Refleksi diagonal seperti permukaan kaca cair.
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(Color.Transparent, Color(0x16FFFFFF), Color.Transparent),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            )
        )
    }
    .border(
        1.dp,
        Brush.linearGradient(listOf(Color(0x77FFFFFF), Color(0x2248DFFF), Color(0x33FFFFFF))),
        shape
    )

/** Tepi atas/bawah konten memudar halus, sehingga item tidak terpotong kasar di bawah jam atau di tepi layar. */
internal fun Modifier.fadingEdges(top: Dp = 20.dp, bottom: Dp = 40.dp): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val t = top.toPx()
        val b = bottom.toPx()
        if (t > 0f) {
            drawRect(
                brush = Brush.verticalGradient(0f to Color.Transparent, 1f to Color.Black, startY = 0f, endY = t),
                size = Size(size.width, t),
                blendMode = BlendMode.DstIn
            )
        }
        if (b > 0f) {
            drawRect(
                brush = Brush.verticalGradient(
                    0f to Color.Black, 1f to Color.Transparent,
                    startY = size.height - b, endY = size.height
                ),
                topLeft = Offset(0f, size.height - b),
                size = Size(size.width, b),
                blendMode = BlendMode.DstIn
            )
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

/** Tombol MaYlove: cincin denyut lembut di belakang, tombol bergradien aksen dengan cahaya. */
@Composable
internal fun MayloveButton(accent: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val infinite = rememberInfiniteTransition(label = "maylove-pulse")
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "pulse"
    )
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val press by animateFloatAsState(
        targetValue = if (pressed) 0.9f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "maylove-press"
    )
    Box(modifier.size(84.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(54.dp)
                .graphicsLayer {
                    val s = 1f + 0.5f * pulse
                    scaleX = s
                    scaleY = s
                    alpha = 0.32f * (1f - pulse)
                }
                .background(accent, CircleShape)
        )
        Box(
            Modifier
                .size(54.dp)
                .graphicsLayer {
                    scaleX = press
                    scaleY = press
                }
                .shadow(12.dp, CircleShape, clip = false, ambientColor = accent, spotColor = accent)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(accent, lerp(accent, Color.Black, 0.3f))))
                .border(0.8.dp, Color(0x55FFFFFF), CircleShape)
                .clickable(interactionSource = source, indication = null, onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Outlined.Apps, contentDescription = "Semua aplikasi", tint = Color.White)
        }
    }
}

/** Keadaan kosong: kartu kaca dengan bintang yang melayang pelan. */
@Composable
internal fun EmptyFavorites(accent: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val infinite = rememberInfiniteTransition(label = "empty-float")
    val bob by infinite.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bob"
    )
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
            "Sentuh atau geser huruf di kiri untuk membuka daftar aplikasi, lalu tahan sebuah aplikasi dan pilih \u201cTambah ke favorit\u201d.",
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
    val infinite = rememberInfiniteTransition(label = "eq")
    val a by infinite.animateFloat(0.3f, 1f, infiniteRepeatable(tween(520, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "eq-a")
    val b by infinite.animateFloat(0.4f, 1f, infiniteRepeatable(tween(680, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "eq-b")
    val c by infinite.animateFloat(0.25f, 1f, infiniteRepeatable(tween(410, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "eq-c")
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
