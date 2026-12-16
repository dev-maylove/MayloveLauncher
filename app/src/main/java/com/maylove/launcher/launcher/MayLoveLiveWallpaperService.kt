package com.maylove.launcher.launcher

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import kotlin.math.min

/** Lightweight native Android live wallpaper: drifting aurora particles, paused when not visible. */
class MayLoveLiveWallpaperService : WallpaperService() {
    override fun onCreateEngine(): Engine = AuroraEngine()

    private inner class AuroraEngine : Engine() {
        private val handler = Handler(Looper.getMainLooper())
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private var visibleNow = false
        private var frame = 0
        private val drawFrame = object : Runnable {
            override fun run() {
                if (!visibleNow) return
                drawScene()
                handler.postDelayed(this, 42L)
            }
        }

        override fun onVisibilityChanged(visible: Boolean) {
            visibleNow = visible
            handler.removeCallbacks(drawFrame)
            if (visible) handler.post(drawFrame)
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            if (visibleNow) drawScene()
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            visibleNow = false
            handler.removeCallbacks(drawFrame)
            super.onSurfaceDestroyed(holder)
        }

        override fun onDestroy() {
            visibleNow = false
            handler.removeCallbacks(drawFrame)
            super.onDestroy()
        }

        private fun drawScene() {
            var canvas: Canvas? = null
            try {
                canvas = surfaceHolder.lockCanvas()
                if (canvas != null) {
                    val w = canvas.width.toFloat(); val h = canvas.height.toFloat()
                    canvas.drawColor(Color.rgb(12, 7, 28))
                    val t = frame++ * 0.018f
                    val radius = min(w, h) * 0.48f
                    val x1 = w * (0.25f + 0.18f * kotlin.math.sin(t))
                    val y1 = h * (0.30f + 0.12f * kotlin.math.cos(t * 0.8f))
                    paint.shader = RadialGradient(x1, y1, radius,
                        intArrayOf(Color.argb(190, 160, 90, 255), Color.argb(55, 70, 35, 150), Color.TRANSPARENT),
                        floatArrayOf(0f, .48f, 1f), Shader.TileMode.CLAMP)
                    canvas.drawCircle(x1, y1, radius, paint)
                    val x2 = w * (0.78f + 0.12f * kotlin.math.cos(t * .7f))
                    val y2 = h * (0.70f + 0.10f * kotlin.math.sin(t))
                    paint.shader = RadialGradient(x2, y2, radius * .8f,
                        intArrayOf(Color.argb(150, 40, 210, 220), Color.argb(35, 30, 100, 160), Color.TRANSPARENT),
                        floatArrayOf(0f, .55f, 1f), Shader.TileMode.CLAMP)
                    canvas.drawCircle(x2, y2, radius * .8f, paint)
                    paint.shader = null
                }
            } catch (_: Exception) {
            } finally {
                val lockedCanvas = canvas
                if (lockedCanvas != null) runCatching { surfaceHolder.unlockCanvasAndPost(lockedCanvas) }
            }
        }
    }
}
