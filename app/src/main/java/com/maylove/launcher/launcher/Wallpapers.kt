package com.maylove.launcher.launcher

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import java.util.Random

/** Wallpaper prosedural: gradien dua warna + beberapa bercak cahaya lembut. [seed] membuat tiap kategori unik. */
internal fun renderWallpaper(width: Int, height: Int, colors: List<Int>, seed: Int): Bitmap {
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val top = colors.first()
    val bottom = colors.last()
    paint.shader = LinearGradient(0f, 0f, 0f, height.toFloat(), top, bottom, Shader.TileMode.CLAMP)
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)

    val random = Random(seed.toLong())
    repeat(5) {
        val cx = random.nextFloat() * width
        val cy = random.nextFloat() * height
        val radius = (0.3f + random.nextFloat() * 0.45f) * width
        val glow = (bottom and 0x00FFFFFF) or 0x66000000
        paint.shader = RadialGradient(cx, cy, radius, glow, Color.TRANSPARENT, Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, radius, paint)
    }
    return bitmap
}

/** Menetapkan wallpaper sistem dari gradien. Blocking: panggil dari thread latar. */
internal fun applyGeneratedWallpaper(context: Context, colors: List<Int>, seed: Int): Boolean {
    return try {
        val metrics = context.resources.displayMetrics
        val bitmap = renderWallpaper(
            width = metrics.widthPixels.coerceAtLeast(720),
            height = metrics.heightPixels.coerceAtLeast(1280),
            colors = colors,
            seed = seed
        )
        try {
            WallpaperManager.getInstance(context).setBitmap(bitmap)
            true
        } finally {
            if (!bitmap.isRecycled) bitmap.recycle()
        }
    } catch (_: Exception) {
        false
    }
}
