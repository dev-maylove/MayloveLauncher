package com.maylove.launcher.launcher

import androidx.compose.runtime.FloatState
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
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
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

/** Satu wallpaper terakhir, agar pindah layar tidak mendekode ulang (dan tidak berkedip). */
internal object WallpaperCache {
    // Bump when decode strategy changes so in-memory soft bitmaps are not reused after update.
    private const val DECODE_REV = "v3-sharp-sample"
    @Volatile private var entry: Pair<String, android.graphics.Bitmap>? = null
    private fun key(uri: String) = "$DECODE_REV|$uri"
    fun get(uri: String?): android.graphics.Bitmap? =
        uri?.let { u -> entry?.takeIf { it.first == key(u) }?.second }
    fun put(uri: String, bitmap: android.graphics.Bitmap) { entry = key(uri) to bitmap }
    fun clear() { entry = null }
}

@Composable
internal fun LauncherWallpaperBackground(settings: LauncherSettings, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleStarted = rememberLifecycleStarted()
    val motion = LocalAdaptiveMotion.current
    val motionActive = settings.wallpaperMotion && lifecycleStarted && motion.enable3d
    val uriText = settings.customWallpaperUri
    val bitmap by produceState<android.graphics.Bitmap?>(
        initialValue = if (lifecycleStarted) WallpaperCache.get(uriText) else null,
        uriText,
        lifecycleStarted
    ) {
        // Do not retain a potentially large decoded wallpaper bitmap while the launcher is stopped.
        if (!lifecycleStarted) {
            value = null
            return@produceState
        }
        value = if (uriText.isNullOrBlank()) null else WallpaperCache.get(uriText) ?: withContext(Dispatchers.IO) {
            runCatching {
                val uri = Uri.parse(uriText)
                fun decode(options: BitmapFactory.Options): android.graphics.Bitmap? = when (uri.scheme) {
                    "file" -> BitmapFactory.decodeFile(uri.path, options)
                    else -> context.contentResolver.openInputStream(uri)?.use {
                        BitmapFactory.decodeStream(it, null, options)
                    }
                }
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                decode(bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
                // 2× physical screen: keeps ContentScale.Crop + mild parallax sharp without
                // decoding multi-hundred-megapixel camera files at full size.
                val (reqW, reqH) = WallpaperImageStore.screenRequestSize(context, qualityFactor = 2f)
                val sample = WallpaperImageStore.calculateInSampleSize(
                    bounds.outWidth, bounds.outHeight, reqW, reqH
                )
                decode(WallpaperImageStore.sharpDecodeOptions(sample))
            }.getOrNull()?.also { WallpaperCache.put(uriText, it) }
        }
    }
    val (sensorX, sensorY) = rememberParallaxOffset(
        context,
        enabled = settings.wallpaperParallax && motion.enableParallax
    )
    val transition = rememberInfiniteTransition(label = "wallpaper-motion")
    val drift by if (motionActive) {
        transition.animateFloat(
            0f, 1f,
            infiniteRepeatable(
                tween((9000f / motion.durationScale.coerceAtLeast(0.5f)).toInt()),
                RepeatMode.Reverse
            ),
            label = "drift"
        )
    } else remember { mutableFloatStateOf(0.5f) }
    val palette = premiumPalettes[(settings.wallpaperPreset.coerceIn(0, premiumPalettes.lastIndex))]
    // Apply blur only when user opts in — Modifier.blur(0.dp) still forces an offscreen
    // pass on some OEMs and softens the home wallpaper compared to the favorites page.
    val blurAmount = settings.wallpaperBlur
    fun Modifier.wallpaperTransform(): Modifier {
        val base = this
            .fillMaxSize()
            .graphicsLayer {
                translationX = sensorX.floatValue
                translationY = sensorY.floatValue
            }
        return if (blurAmount > 0.01f) base.blur(blurAmount.dp) else base
    }
    Box(modifier.clipToBounds()) {
        val loaded = bitmap
        if (loaded != null) {
            Image(
                bitmap = loaded.asImageBitmap(),
                contentDescription = "Wallpaper pilihan",
                contentScale = ContentScale.Crop,
                filterQuality = FilterQuality.High,
                modifier = Modifier.wallpaperTransform()
            )
        } else if (settings.wallpaperPreset < 0) {
            // Preset -1 berarti artwork bawaan; animasi tidak boleh menggantinya dengan gradient.
            Image(
                painter = painterResource(R.drawable.maylove_default_wallpaper),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.wallpaperTransform()
            )
        } else {
            val gradientModifier = if (blurAmount > 0.01f) {
                Modifier.fillMaxSize().blur(blurAmount.dp)
            } else {
                Modifier.fillMaxSize()
            }
            Canvas(gradientModifier) {
                drawRect(Brush.verticalGradient(palette))
                val radius = size.minDimension * 0.38f
                val x = size.width * (0.25f + drift * 0.48f) + sensorX.floatValue
                val y = size.height * (0.24f + (1f - drift) * 0.5f) + sensorY.floatValue
                drawCircle(Brush.radialGradient(listOf(palette.last().copy(alpha = 0.7f), Color.Transparent), Offset(x, y), radius), radius, Offset(x, y))
                drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.12f), Color.Transparent), Offset(size.width * 0.82f - sensorX.floatValue, size.height * 0.72f), radius * 0.8f), radius * 0.8f, Offset(size.width * 0.82f - sensorX.floatValue, size.height * 0.72f))
            }
        }
        if (settings.wallpaperBrightness < 1f) {
            Canvas(Modifier.fillMaxSize()) { drawRect(Color.Black.copy(alpha = 1f - settings.wallpaperBrightness)) }
        } else if (settings.wallpaperBrightness > 1f) {
            Canvas(Modifier.fillMaxSize()) { drawRect(Color.White.copy(alpha = (settings.wallpaperBrightness - 1f) * 0.35f)) }
        }
        if (motionActive && (bitmap != null || settings.wallpaperPreset < 0)) {
            Canvas(Modifier.fillMaxSize()) {
                val r = size.minDimension * 0.22f
                drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.13f), Color.Transparent), Offset(size.width * drift, size.height * (1f - drift)), r), r, Offset(size.width * drift, size.height * (1f - drift)))
            }
        }
    }
}

@Composable
private fun rememberParallaxOffset(context: Context, enabled: Boolean): Pair<FloatState, FloatState> {
    val x = remember { mutableFloatStateOf(0f) }
    val y = remember { mutableFloatStateOf(0f) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(context, enabled, lifecycleOwner) {
        val manager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = manager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        var registered = false
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val nextX = (-event.values[0] * 5f).coerceIn(-24f, 24f)
                val nextY = (event.values[1] * 5f).coerceIn(-24f, 24f)
                // Abaikan noise kecil agar sensor tidak memicu recomposition terus-menerus.
                if (kotlin.math.abs(nextX - x.floatValue) >= 0.75f) x.floatValue = nextX
                if (kotlin.math.abs(nextY - y.floatValue) >= 0.75f) y.floatValue = nextY
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        fun register() {
            if (enabled && !registered && sensor != null) {
                registered = manager?.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL) == true
            }
        }
        fun unregister() {
            if (registered) manager?.unregisterListener(listener)
            registered = false
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> register()
                Lifecycle.Event.ON_STOP -> unregister()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) register()
        if (!enabled) { x.floatValue = 0f; y.floatValue = 0f }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            unregister()
        }
    }
    return x to y
}


/** Status lifecycle mencegah animasi wallpaper terus berjalan saat launcher tertutup. */
@Composable
private fun rememberLifecycleStarted(): Boolean {
    val lifecycleOwner = LocalLifecycleOwner.current
    var started by remember(lifecycleOwner) {
        androidx.compose.runtime.mutableStateOf(
            lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        )
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> started = true
                Lifecycle.Event.ON_STOP -> started = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        started = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    return started
}
