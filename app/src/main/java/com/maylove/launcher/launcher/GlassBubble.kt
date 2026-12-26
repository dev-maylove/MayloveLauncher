package com.maylove.launcher.launcher

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.maylove.launcher.R
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable

private val BubbleBlue = Color(0xFF4DA3FF)
private val BubbleViolet = Color(0xFFB26BFF)

/** Isi kaca: sedikit lebih terang di tepi, gelap tembus pandang di tengah. */
private val BubbleFill = Brush.radialGradient(
    listOf(Color(0x33101A44), Color(0x40A6B8FF))
)

private val BubbleHighlight = Color.White.copy(alpha = 0.7f)

/** Rim default: putih di kiri atas → biru → ungu di kanan bawah. */
internal val BubbleRim: Brush = Brush.linearGradient(
    listOf(Color.White.copy(alpha = 0.95f), BubbleBlue.copy(alpha = 0.85f), BubbleViolet.copy(alpha = 0.95f))
)

/**
 * Tile aplikasi berbentuk gelembung kaca: isi tembus pandang, rim gradien, kilau di atas,
 * dan cahaya lembut di sekelilingnya. Konten (ikon) digambar di dalam lingkaran.
 */
internal fun Modifier.glassBubble(
    glow: Boolean = true,
    rim: Brush = BubbleRim,
    rimWidth: Dp = 1.4.dp
): Modifier = this
    .then(
        // 6.dp (was 8.dp): soft glow still readable, cheaper shadow radius on many tiles.
        if (glow) Modifier.shadow(6.dp, CircleShape, clip = false, ambientColor = BubbleBlue, spotColor = BubbleViolet)
        else Modifier
    )
    .clip(CircleShape)
    .background(BubbleFill)
    // drawWithCache: brush/stroke/ukuran dihitung hanya saat ukuran berubah, bukan di setiap frame
    // draw (sebelumnya dua Brush + listOf dialokasikan per ikon per frame saat menggulir).
    .drawWithCache {
        val w = size.width
        val h = size.height
        val glossBrush = Brush.verticalGradient(
            colors = listOf(Color.White.copy(alpha = 0.34f), Color.Transparent),
            startY = 0f,
            endY = h * 0.5f
        )
        val glossTopLeft = Offset(w * 0.16f, h * 0.05f)
        val glossSize = Size(w * 0.68f, h * 0.40f)
        val stroke = rimWidth.toPx()
        val rimStyle = Stroke(width = stroke)
        val rimRadius = (minOf(w, h) - stroke) / 2f
        val inset = stroke * 2.2f
        val arcTopLeft = Offset(inset, inset)
        val arcSize = Size(w - inset * 2f, h - inset * 2f)
        val arcStyle = Stroke(width = stroke * 1.1f, cap = StrokeCap.Round)
        onDrawWithContent {
            drawContent()
            // Kilau kaca di separuh atas.
            drawOval(brush = glossBrush, topLeft = glossTopLeft, size = glossSize)
            // Rim gradien.
            drawCircle(brush = rim, radius = rimRadius, style = rimStyle)
            // Kilau tajam kecil di kiri atas.
            drawArc(
                color = BubbleHighlight,
                startAngle = 200f,
                sweepAngle = 52f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = arcStyle
            )
        }
    }

/** Kotak pencarian kaca berbentuk pil dengan rim gradien biru → ungu dan cahaya lembut. */
internal fun Modifier.glassPill(): Modifier {
    val shape = RoundedCornerShape(28.dp)
    return this
        .shadow(10.dp, shape, clip = false, ambientColor = BubbleBlue, spotColor = BubbleViolet)
        .clip(shape)
        .background(
            Brush.verticalGradient(listOf(Color(0x3D9CC4FF), Color(0x2A2A2470), Color(0x2E5B3CB4)))
        )
        .border(
            width = 1.2.dp,
            brush = Brush.linearGradient(
                listOf(Color.White.copy(alpha = 0.85f), BubbleBlue, BubbleViolet, Color.White.copy(alpha = 0.7f))
            ),
            shape = shape
        )
        .drawWithCache {
            val glossBrush = Brush.verticalGradient(
                colors = listOf(Color.White.copy(alpha = 0.16f), Color.Transparent),
                startY = 0f,
                endY = size.height * 0.5f
            )
            val glossTopLeft = Offset(size.width * 0.04f, size.height * 0.06f)
            val glossSize = Size(size.width * 0.92f, size.height * 0.42f)
            val glossRadius = androidx.compose.ui.geometry.CornerRadius(size.height * 0.25f)
            onDrawWithContent {
                drawContent()
                // Kilau tipis di bagian atas pil.
                drawRoundRect(
                    brush = glossBrush,
                    topLeft = glossTopLeft,
                    size = glossSize,
                    cornerRadius = glossRadius
                )
            }
        }
}

/** Bola cahaya berkilau di ujung kotak pencarian. */
@Composable
internal fun SparkleOrb(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val c = center
        val r = size.minDimension / 2f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.95f), BubbleViolet.copy(alpha = 0.55f), Color.Transparent),
                center = c,
                radius = r
            ),
            radius = r,
            center = c
        )
        val l = r * 0.95f
        val sw = 1.2.dp.toPx()
        drawLine(Color.White.copy(alpha = 0.9f), Offset(c.x - l, c.y), Offset(c.x + l, c.y), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(Color.White.copy(alpha = 0.9f), Offset(c.x, c.y - l), Offset(c.x, c.y + l), strokeWidth = sw, cap = StrokeCap.Round)
    }
}

/** Aset tile (bunga kaca lima kelopak) dimuat sekali dan dipakai bersama semua tile. */
internal object TileArt {
    @Volatile private var flower: ImageBitmap? = null
    @Volatile private var portrait: ImageBitmap? = null

    /** Potret favorit bila sudah di-decode oleh [prewarm]; null berarti belum siap (pakai painterResource). */
    fun portraitIfReady(): ImageBitmap? = portrait

    /**
     * Decode aset besar di thread latar (dipanggil dari MainActivity). Tanpa ini, potret 941x1672
     * (±6 MB) di-decode oleh painterResource di main thread tepat saat drawer pertama dibuka.
     */
    fun prewarm(context: Context) {
        flower(context)
        if (portrait != null) return
        portrait = try {
            BitmapFactory.decodeResource(context.resources, R.drawable.favorite_portrait)?.asImageBitmap()
        } catch (_: Throwable) {
            null
        }
    }

    fun flower(context: Context): ImageBitmap? {
        flower?.let { return it }
        return try {
            BitmapFactory.decodeResource(context.resources, R.drawable.tile_flower)
                ?.asImageBitmap()
                ?.also { flower = it }
        } catch (_: Throwable) {
            null
        }
    }

    /** Lepaskan referensi bitmap statis ketika Android memberi sinyal tekanan memori. */
    fun clear() {
        flower = null
        portrait = null
    }
}


/**
 * Search field outline for the Favorites/App Drawer view.
 * No fill, clipping, blur, or sheen is drawn, so favorite_portrait remains visible behind it.
 */
internal fun Modifier.glassPillOutline(): Modifier {
    val shape = RoundedCornerShape(28.dp)
    return this
        .shadow(10.dp, shape, clip = false, ambientColor = BubbleBlue, spotColor = BubbleViolet)
        .border(
            width = 1.2.dp,
            brush = Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.85f),
                    BubbleBlue.copy(alpha = 0.9f),
                    BubbleViolet.copy(alpha = 0.95f),
                    Color.White.copy(alpha = 0.7f)
                )
            ),
            shape = shape
        )
}
