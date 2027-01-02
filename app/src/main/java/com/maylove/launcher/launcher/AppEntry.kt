package com.maylove.launcher.launcher
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.border
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Spring
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import android.os.Build
import android.graphics.drawable.Drawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.AdaptiveIconDrawable
import android.net.Uri
import android.provider.Settings
import android.util.LruCache
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import com.maylove.launcher.ui.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.maylove.launcher.apps.AppInfo
import com.maylove.launcher.settings.LauncherSettings
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.withContext

/**
 * Satu baris aplikasi: ikon + nama (gaya daftar vertikal Niagara-like).
 * Ketuk = buka, tahan = menu (favorit / info / copot).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun AppEntry(
    app: AppInfo,
    isFavorite: Boolean,
    settings: LauncherSettings,
    notificationCount: Int,
    large: Boolean,
    onLaunch: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMove: (Int) -> Unit = {},
    onHide: (() -> Unit)? = null,
    onAddToFolder: (() -> Unit)? = null,
    addToFolderLabel: String = "Tambah ke folder",
    modifier: Modifier = Modifier,
    forceShowIcon: Boolean = false,
    /** Nonaktifkan menu tahan saat App Drawer sedang dalam mode drag-and-drop. */
    enableContextMenu: Boolean = true,
    /** false = hanya ikon (tanpa nama), dipakai All Apps. */
    showLabel: Boolean = true
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var menuOpen by remember { mutableStateOf(false) }
    // Tanpa label, ikon wajib tampil agar baris tetap bisa dikenali.
    val showIcon = forceShowIcon || !showLabel || settings.showIcons || large
    val scale = settings.textScale
    val nameSize = if (large) (20f * scale).sp else (15.5f * scale).sp
    val iconSize: Dp = if (large) 42.dp else if (!showLabel) 44.dp else 38.dp
    val rowPadV = if (large) 9.dp else if (!showLabel) 10.dp else 7.dp
    val rightAlign = settings.alignEnd && large && showLabel

    // Umpan balik sentuh: baris menyusut sedikit dengan pegas dan sorotan kaca memudar masuk.
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.965f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "entry-press"
    )
    val pressGlow by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = tween(140),
        label = "entry-glow"
    )

    val icon by produceState<ImageBitmap?>(
        initialValue = null, app.packageName, app.activityName, showIcon,
        IconCache.styleVersion, IconCache.versionOf(app.packageName)
    ) {
        if (!showIcon) {
            value = null
            return@produceState
        }
        value = withContext(IconCache.dispatcher) {
            IconCache.get(context, app.packageName, app.activityName)
        }
    }

    Box(modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                    transformOrigin = TransformOrigin(if (rightAlign) 1f else 0f, 0.5f)
                }
                .drawBehind {
                    if (pressGlow > 0.01f) {
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.10f * pressGlow),
                            cornerRadius = CornerRadius(14.dp.toPx())
                        )
                    }
                }
                .combinedClickable(
                    interactionSource = interaction,
                    indication = null,
                    onClick = {
                        if (settings.allowHaptic) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onLaunch()
                    },
                    onLongClick = if (enableContextMenu) {
                        {
                            if (settings.allowHaptic) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            menuOpen = true
                        }
                    } else null
                )
                .padding(vertical = rowPadV, horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showIcon && !rightAlign) {
                AppIcon(icon, iconSize, settings.iconOpacity)
                if (showLabel) Spacer(Modifier.width(14.dp))
            }
            if (notificationCount > 0 && rightAlign) NotificationDot(Color(settings.themeAccent), Modifier.padding(end = 8.dp))

            if (showLabel) {
                if (isFavorite && !rightAlign) {
                    Text(
                        text = "★",
                        color = Color(0xFFFFD56A),
                        fontSize = (nameSize.value * 0.85f).sp,
                        modifier = Modifier.padding(end = 4.dp)
                    )
                }
                Text(
                    text = app.label,
                    translate = false,
                    color = Color.White,
                    fontSize = nameSize,
                    fontWeight = if (large) FontWeight.Medium else FontWeight.Normal,
                    style = LabelStyle,
                    textAlign = if (rightAlign) TextAlign.End else TextAlign.Start,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (isFavorite && rightAlign) {
                    Text(
                        text = "★",
                        color = Color(0xFFFFD56A),
                        fontSize = (nameSize.value * 0.85f).sp,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
            } else {
                // Ikon saja: sisakan ruang agar long-press/menu tetap nyaman; titik notifikasi di kanan ikon.
                Spacer(Modifier.weight(1f))
            }

            if (notificationCount > 0 && !rightAlign) NotificationDot(Color(settings.themeAccent), Modifier.padding(start = 8.dp))
            if (showIcon && rightAlign) {
                Spacer(Modifier.width(14.dp))
                AppIcon(icon, iconSize, settings.iconOpacity)
            }
        }

        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text(if (isFavorite) "Hapus dari favorit" else "Tambah ke favorit") },
                onClick = {
                    menuOpen = false
                    onToggleFavorite()
                }
            )
            if (isFavorite && large) {
                DropdownMenuItem(
                    text = { Text("Pindah ke atas") },
                    onClick = {
                        menuOpen = false
                        onMove(-1)
                    }
                )
                DropdownMenuItem(
                    text = { Text("Pindah ke bawah") },
                    onClick = {
                        menuOpen = false
                        onMove(1)
                    }
                )
            }
            if (onHide != null) {
                DropdownMenuItem(
                    text = { Text("Sembunyikan dari daftar") },
                    onClick = {
                        menuOpen = false
                        onHide()
                    }
                )
            }
            if (onAddToFolder != null) {
                DropdownMenuItem(
                    text = { Text(addToFolderLabel) },
                    onClick = {
                        menuOpen = false
                        onAddToFolder()
                    }
                )
            }
            DropdownMenuItem(
                text = { Text("Info aplikasi") },
                onClick = {
                    menuOpen = false
                    openAppInfo(context, app.packageName)
                }
            )
            if (!app.isSystemApp) {
                DropdownMenuItem(
                    text = { Text("Copot pemasangan") },
                    onClick = {
                        menuOpen = false
                        uninstallApp(context, app.packageName)
                    }
                )
            }
        }
    }
}

@Composable
private fun AppIcon(icon: ImageBitmap?, size: Dp, opacity: Float) {
    Box(
        Modifier.size(size).glassBubble(glow = false, rimWidth = 1.2.dp),
        contentAlignment = Alignment.Center
    ) {
        if (icon != null) {
            Image(
                bitmap = icon,
                contentDescription = null,
                // graphicsLayer alpha = offscreen layer; lewati bila opaque penuh.
                modifier = Modifier.fillMaxSize().padding(size * 0.06f).then(
                    if (opacity < 0.99f) Modifier.graphicsLayer { alpha = opacity } else Modifier
                )
            )
        }
    }
}

/** Bayangan teks halus agar nama aplikasi tetap terbaca di atas wallpaper terang. */
private val LabelStyle = TextStyle(shadow = Shadow(Color(0x59000000), Offset(0f, 2f), 8f))

@Composable
private fun NotificationDot(color: Color, modifier: Modifier = Modifier) {
    // No drop-shadow: dozens of dots on Home × shadow pass is pure GPU cost for 8.dp dots.
    Box(
        modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(color)
    )
}

/** Warna ikon tema: [background] mengisi layer latar, [foreground] mewarnai layer monochrome. */
internal data class ThemedIconStyle(val background: Int, val foreground: Int)

/**
 * Cache ikon di memori.
 *
 * - Anggaran memori mengikuti heap aplikasi (1/32, dibatasi 6–16 MiB). Anggaran lama 3 MiB hanya
 *   muat ±48 ikon 128 px, sehingga menggulir daftar >48 aplikasi terus-menerus membuang cache dan
 *   memuat ulang ikon lewat binder PackageManager (lambat dan memicu jank).
 * - Perubahan paket hanya membatalkan ikon paket yang bersangkutan ([invalidatePackage]); jangan
 *   menghapus seluruh cache karena satu aplikasi diperbarui.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal object IconCache {
    private val budgetBytes: Int = (Runtime.getRuntime().maxMemory() / 32L)
        .coerceIn(6L * 1024L * 1024L, 16L * 1024L * 1024L)
        .toInt()

    // Batasi berdasarkan ukuran bitmap, bukan jumlah entry: ukuran ikon dapat berbeda
    // antar density/perangkat.
    private val cache = object : LruCache<String, ImageBitmap>(budgetBytes) {
        override fun sizeOf(key: String, value: ImageBitmap): Int =
            (value.width.toLong() * value.height.toLong() * 4L)
                .coerceAtMost(Int.MAX_VALUE.toLong())
                .toInt()
    }
    @Volatile private var themed: ThemedIconStyle? = null

    /**
     * Dispatcher khusus pemuatan ikon. Dispatchers.IO mengizinkan hingga 64 thread, sehingga
     * fling cepat pada daftar panjang membanjiri PackageManager dengan puluhan query paralel.
     * Parallelism 3 (bukan 4) mengurangi contention binder PackageManager pada perangkat low-end
     * saat fling drawer; latency per-ikon tetap terasa cepat karena cache hit mendominasi.
     */
    val dispatcher: CoroutineDispatcher = Dispatchers.IO.limitedParallelism(2)

    /** Dibaca sebagai key di Compose agar ikon dimuat ulang saat gaya ikon tema berubah. */
    var styleVersion by mutableIntStateOf(0)
        private set

    // Versi per paket: dibaca sebagai key di Compose agar hanya ikon paket yang berubah dimuat ulang.
    private val packageVersions = mutableStateMapOf<String, Int>()

    fun versionOf(packageName: String): Int = packageVersions[packageName] ?: 0

    /** Hapus seluruh cache dan paksa semua ikon dimuat ulang (mis. paket tidak diketahui). */
    fun clear() {
        cache.evictAll()
        styleVersion++
    }

    /**
     * Lepaskan memori saat sistem meminta, TANPA memaksa ikon yang sedang tampil dimuat ulang:
     * item Compose yang terlihat tetap memegang bitmap-nya sendiri.
     */
    fun trim() {
        cache.evictAll()
    }

    /** Batalkan ikon satu paket (install/update/ubah komponen) tanpa menyentuh paket lain. */
    fun invalidatePackage(packageName: String) {
        val prefix = "$packageName/"
        cache.snapshot().keys
            .filter { it == packageName || it.startsWith(prefix) }
            .forEach { cache.remove(it) }
        packageVersions[packageName] = versionOf(packageName) + 1
    }

    /** Aktifkan/nonaktifkan ikon tema. Null = ikon asli aplikasi. */
    fun setThemedStyle(style: ThemedIconStyle?) {
        if (style == themed) return
        themed = style
        cache.evictAll()
        styleVersion++
    }

    /**
     * Ukuran decode adaptif: 96 px di low-RAM / density rendah, 128 px normal, 144 px di
     * density tinggi. Mengurangi ~40% heap ikon pada perangkat hemat tanpa terlihat blur
     * karena tile UI biasanya ≤ 58–72 dp.
     */
    private fun iconPixelSize(context: Context): Int {
        val density = context.resources.displayMetrics.density
        val lowRam = try {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
            am?.isLowRamDevice == true || (am?.memoryClass ?: 256) <= 192
        } catch (_: Exception) {
            false
        }
        return when {
            // 80 px on low-RAM: ~30% less icon heap vs 96; tiles stay sharp at ≤56 dp.
            lowRam || density < 2f -> 80
            density >= 3.5f -> 144
            else -> 128
        }
    }

    /**
     * Prefetch ikon favorit / drawer pertama agar cold-open drawer tidak jank menunggu binder.
     * Aman dipanggil dari background; hasil masuk LRU cache yang sama.
     */
    fun prefetch(context: Context, apps: List<AppInfo>, limit: Int = 24) {
        if (apps.isEmpty()) return
        val appContext = context.applicationContext
        apps.asSequence().take(limit).forEach { app ->
            get(appContext, app.packageName, app.activityName)
        }
    }

    fun get(context: Context, packageName: String, activityName: String? = null): ImageBitmap? {
        val versionAtStart = styleVersion
        val packageVersionAtStart = versionOf(packageName)
        // Kunci cache mencakup activity agar ikon launcher spesifik tidak tertukar
        // bila satu paket punya beberapa activity MAIN/LAUNCHER.
        val cacheKey = if (activityName.isNullOrBlank()) packageName else "$packageName/$activityName"
        cache.get(cacheKey)?.let { return it }
        val style = themed
        return try {
            val pm = context.packageManager
            // Ikon milik activity launcher lebih tepat; jatuh ke ikon aplikasi bila tidak ada.
            val original = activityName
                ?.let { runCatching { pm.getActivityIcon(ComponentName(packageName, it)) }.getOrNull() }
                ?: pm.getApplicationIcon(packageName)
            val drawable = themedDrawable(original, style) ?: original
            val px = iconPixelSize(context)
            val bmp = drawable.toBitmap(px, px).asImageBitmap()
            // Jangan simpan hasil yang dibuat dengan gaya lama atau sebelum paket di-update.
            if (style == themed &&
                versionAtStart == styleVersion &&
                packageVersionAtStart == versionOf(packageName)
            ) {
                cache.put(cacheKey, bmp)
            }
            bmp
        } catch (_: OutOfMemoryError) {
            // Heap penuh setelah pemakaian lama: lepaskan cache dan lewati ikon ini daripada
            // membiarkan Error merambat ke coroutine pemuat dan mematikan proses.
            cache.evictAll()
            null
        } catch (_: Exception) {
            null
        }
    }

    /** Layer monochrome ikon aplikasi diwarnai, di atas latar polos; mask ikon tetap dari sistem. */
    private fun themedDrawable(drawable: Drawable, style: ThemedIconStyle?): Drawable? {
        if (style == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
        val mono = (drawable as? AdaptiveIconDrawable)?.monochrome ?: return null
        // Salin agar state drawable milik aplikasi lain tidak ikut berubah warna.
        val tinted = (mono.constantState?.newDrawable() ?: mono).mutate()
        tinted.setTint(style.foreground)
        return AdaptiveIconDrawable(ColorDrawable(style.background), tinted)
    }
}

private fun openAppInfo(context: Context, packageName: String) {
    try {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:$packageName")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Tidak dapat membuka info aplikasi"), Toast.LENGTH_SHORT).show()
    }
}

private fun uninstallApp(context: Context, packageName: String) {
    try {
        context.startActivity(
            Intent(Intent.ACTION_DELETE).apply {
                data = Uri.parse("package:$packageName")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Tidak dapat mencopot aplikasi"), Toast.LENGTH_SHORT).show()
    }
}

/** Tile aplikasi Home: ikon dan label benar-benar di tengah, dengan ukuran adaptif dan aman dari clipping. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun HomeAppTile(
    app: AppInfo,
    notificationCount: Int,
    onLaunch: () -> Unit,
    onRemoveFavorite: () -> Unit,
    onMove: (Int) -> Unit,
    settings: LauncherSettings,
    modifier: Modifier = Modifier
) {
    val accent = Color(settings.themeAccent)
    Column(
        modifier = modifier.padding(horizontal = 1.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        FlowerAppIcon(
            app = app,
            isFavorite = true,
            settings = settings,
            notificationCount = notificationCount,
            size = 58.dp,
            accent = accent,
            allowShadow = true,
            onLaunch = onLaunch,
            onToggleFavorite = onRemoveFavorite,
            onHide = null,
            onMove = onMove
        )
        Text(
            text = app.label,
                    translate = false,
            color = Color.White,
            fontSize = 11.sp,
            lineHeight = 13.sp,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 27.dp)
                .padding(top = 5.dp)
        )
    }
}
