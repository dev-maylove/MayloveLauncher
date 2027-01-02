package com.maylove.launcher.launcher

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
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
        // Visibilitas dan surface adalah dua kondisi terpisah. Sebelumnya onSurfaceDestroyed
        // mematikan visibleNow, padahal sistem tidak memanggil onVisibilityChanged(true) lagi saat
        // surface dibuat ulang (rotasi, ganti resolusi) sehingga wallpaper berhenti/hitam.
        private var surfaceReady = false
        private var frame = 0
        private var shaderRadius = 0f
        private var shaderA: RadialGradient? = null
        private var shaderB: RadialGradient? = null
        private var frameIntervalMs = 42L

        private val drawFrame = object : Runnable {
            override fun run() {
                if (!visibleNow || !surfaceReady) return
                drawScene()
                handler.postDelayed(this, frameIntervalMs)
            }
        }

        /** ~24 fps normal, ~12–15 fps saat hemat daya / thermal tinggi / low-RAM. */
        private fun refreshFrameInterval() {
            val pm = applicationContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
            val saver = pm?.isPowerSaveMode == true
            val thermalHot = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                (pm?.currentThermalStatus ?: 0) >= PowerManager.THERMAL_STATUS_MODERATE
            } else false
            frameIntervalMs = when {
                saver || thermalHot -> 80L
                else -> 42L
            }
        }

        private fun updateRunning() {
            handler.removeCallbacks(drawFrame)
            if (visibleNow && surfaceReady) handler.post(drawFrame)
        }

        override fun onVisibilityChanged(visible: Boolean) {
            visibleNow = visible
            if (visible) refreshFrameInterval()
            updateRunning()
        }

        override fun onSurfaceCreated(holder: SurfaceHolder) {
            super.onSurfaceCreated(holder)
            surfaceReady = true
            updateRunning()
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            // Ukuran berubah: shader harus dibuat ulang.
            shaderA = null
            shaderB = null
            surfaceReady = true
            updateRunning()
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            surfaceReady = false
            handler.removeCallbacks(drawFrame)
            super.onSurfaceDestroyed(holder)
        }

        override fun onDestroy() {
            visibleNow = false
            surfaceReady = false
            handler.removeCallbacks(drawFrame)
            super.onDestroy()
        }

        /** Gradien dibuat sekali di titik (0,0) lalu dipindahkan dengan translate kanvas. */
        private fun ensureShaders(w: Float, h: Float) {
            val radius = min(w, h) * 0.48f
            if (shaderA != null && shaderB != null && shaderRadius == radius) return
            shaderRadius = radius
            shaderA = RadialGradient(
                0f, 0f, radius,
                intArrayOf(Color.argb(190, 160, 90, 255), Color.argb(55, 70, 35, 150), Color.TRANSPARENT),
                floatArrayOf(0f, .48f, 1f), Shader.TileMode.CLAMP
            )
            shaderB = RadialGradient(
                0f, 0f, radius * .8f,
                intArrayOf(Color.argb(150, 40, 210, 220), Color.argb(35, 30, 100, 160), Color.TRANSPARENT),
                floatArrayOf(0f, .55f, 1f), Shader.TileMode.CLAMP
            )
        }

        private fun drawScene() {
            var canvas: Canvas? = null
            try {
                // Hardware canvas (API 26+, sesuai minSdk) menggambar lewat GPU, jauh lebih hemat CPU.
                canvas = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    surfaceHolder.lockHardwareCanvas()
                } else {
                    surfaceHolder.lockCanvas()
                }
                if (canvas != null) {
                    val w = canvas.width.toFloat(); val h = canvas.height.toFloat()
                    ensureShaders(w, h)
                    canvas.drawColor(Color.rgb(12, 7, 28))
                    val t = frame++ * 0.018f
                    val x1 = w * (0.25f + 0.18f * kotlin.math.sin(t))
                    val y1 = h * (0.30f + 0.12f * kotlin.math.cos(t * 0.8f))
                    canvas.save()
                    canvas.translate(x1, y1)
                    paint.shader = shaderA
                    canvas.drawCircle(0f, 0f, shaderRadius, paint)
                    canvas.restore()
                    val x2 = w * (0.78f + 0.12f * kotlin.math.cos(t * .7f))
                    val y2 = h * (0.70f + 0.10f * kotlin.math.sin(t))
                    canvas.save()
                    canvas.translate(x2, y2)
                    paint.shader = shaderB
                    canvas.drawCircle(0f, 0f, shaderRadius * .8f, paint)
                    canvas.restore()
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
