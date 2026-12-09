package com.maylove.launcher.launcher

import android.content.Context
import android.graphics.BitmapFactory
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.maylove.launcher.R
import com.maylove.launcher.settings.LauncherSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val premiumPalettes = listOf(
    listOf(Color(0xFF120C2C), Color(0xFF542C91)), listOf(Color(0xFF071B32), Color(0xFF00A6A6)),
    listOf(Color(0xFF2B0A1E), Color(0xFFE45B91)), listOf(Color(0xFF101820), Color(0xFF536878)),
    listOf(Color(0xFF25120B), Color(0xFFC17A3A)), listOf(Color(0xFF07152C), Color(0xFF4169E1)),
    listOf(Color(0xFF0A251C), Color(0xFF62A878)), listOf(Color(0xFF1B1238), Color(0xFFB18CFF)),
    listOf(Color(0xFF29130B), Color(0xFFEA9B54)), listOf(Color(0xFF080D20), Color(0xFF263D7A)),
    listOf(Color(0xFF320D35), Color(0xFFFF77B7)), listOf(Color(0xFF061C29), Color(0xFF4DD0E1)),
    listOf(Color(0xFF171717), Color(0xFF777777)), listOf(Color(0xFF281C0A), Color(0xFFD5B76A)),
    listOf(Color(0xFF0D1830), Color(0xFF6574CD)), listOf(Color(0xFF1A0C26), Color(0xFF734B6D))
)

@Composable
internal fun LauncherWallpaperBackground(settings: LauncherSettings, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val uriText = settings.customWallpaperUri
    val bitmap by produceState<android.graphics.Bitmap?>(initialValue = null, uriText) {
        value = if (uriText.isNullOrBlank()) null else withContext(Dispatchers.IO) {
            runCatching {
                val uri = Uri.parse(uriText)
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
                val targetW = context.resources.displayMetrics.widthPixels.coerceAtLeast(1)
                val targetH = context.resources.displayMetrics.heightPixels.coerceAtLeast(1)
                var sample = 1
                while (bounds.outWidth / sample > targetW * 2 || bounds.outHeight / sample > targetH * 2) {
                    if (sample >= 32) break
                    sample *= 2
                }
                val options = BitmapFactory.Options().apply {
                    inSampleSize = sample.coerceAtLeast(1)
                    inPreferredConfig = android.graphics.Bitmap.Config.RGB_565
                }
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            }.getOrNull()
        }
    }
    DisposableEffect(bitmap) {
        onDispose { bitmap?.takeIf { !it.isRecycled }?.recycle() }
    }
    val sensorOffset = rememberParallaxOffset(context, settings.wallpaperParallax)
    val transition = rememberInfiniteTransition(label = "wallpaper-motion")
    val drift by if (settings.wallpaperMotion) {
        transition.animateFloat(0f, 1f, infiniteRepeatable(tween(9000), RepeatMode.Reverse), label = "drift")
    } else remember { mutableFloatStateOf(0.5f) }
    val palette = premiumPalettes[(settings.wallpaperPreset.coerceIn(0, premiumPalettes.lastIndex))]
    Box(modifier.clipToBounds()) {
        if (bitmap != null) {
            Image(bitmap = bitmap!!.asImageBitmap(), contentDescription = "Wallpaper pilihan", contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().graphicsLayer { translationX = sensorOffset.first; translationY = sensorOffset.second }.blur(settings.wallpaperBlur.dp))
        } else if (settings.wallpaperPreset < 0 && settings.wallpaperMotion.not()) {
            Image(painter = painterResource(R.drawable.maylove_default_wallpaper), contentDescription = null,
                contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().graphicsLayer { translationX = sensorOffset.first; translationY = sensorOffset.second }.blur(settings.wallpaperBlur.dp))
        } else {
            Canvas(Modifier.fillMaxSize().blur(settings.wallpaperBlur.dp)) {
                drawRect(Brush.verticalGradient(palette))
                val radius = size.minDimension * 0.38f
                val x = size.width * (0.25f + drift * 0.48f) + sensorOffset.first
                val y = size.height * (0.24f + (1f - drift) * 0.5f) + sensorOffset.second
                drawCircle(Brush.radialGradient(listOf(palette.last().copy(alpha = 0.7f), Color.Transparent), Offset(x, y), radius), radius, Offset(x, y))
                drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.12f), Color.Transparent), Offset(size.width * 0.82f - sensorOffset.first, size.height * 0.72f), radius * 0.8f), radius * 0.8f, Offset(size.width * 0.82f - sensorOffset.first, size.height * 0.72f))
            }
        }
        if (settings.wallpaperBrightness < 1f) {
            Canvas(Modifier.fillMaxSize()) { drawRect(Color.Black.copy(alpha = 1f - settings.wallpaperBrightness)) }
        } else if (settings.wallpaperBrightness > 1f) {
            Canvas(Modifier.fillMaxSize()) { drawRect(Color.White.copy(alpha = (settings.wallpaperBrightness - 1f) * 0.35f)) }
        }
        if (settings.wallpaperMotion && bitmap != null) {
            Canvas(Modifier.fillMaxSize()) {
                val r = size.minDimension * 0.22f
                drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.13f), Color.Transparent), Offset(size.width * drift, size.height * (1f - drift)), r), r, Offset(size.width * drift, size.height * (1f - drift)))
            }
        }
    }
}

@Composable
private fun rememberParallaxOffset(context: Context, enabled: Boolean): Pair<Float, Float> {
    val x = remember { mutableFloatStateOf(0f) }
    val y = remember { mutableFloatStateOf(0f) }
    DisposableEffect(context, enabled) {
        if (!enabled) { x.floatValue = 0f; y.floatValue = 0f; onDispose { } }
        else {
            val manager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
            val sensor = manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    x.floatValue = (-event.values[0] * 5f).coerceIn(-24f, 24f)
                    y.floatValue = (event.values[1] * 5f).coerceIn(-24f, 24f)
                }
                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            if (sensor != null) manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
            onDispose { manager.unregisterListener(listener) }
        }
    }
    return x.floatValue to y.floatValue
}
