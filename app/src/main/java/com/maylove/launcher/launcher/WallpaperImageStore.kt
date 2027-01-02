package com.maylove.launcher.launcher

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.graphics.Paint
import android.net.Uri
import android.os.Build
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream

/**
 * Keeps a selected wallpaper readable after reboot/provider cleanup.
 * Prefer Android's persistable document grant; if a provider does not support it,
 * copy a bounded image into app-private storage instead of saving a fragile URI.
 */
internal object WallpaperImageStore {
    private const val MAX_IMAGE_BYTES = 32L * 1024L * 1024L
    private const val DIRECTORY = "wallpapers"
    /** Soft upper bound so a 100 MP photo cannot become a multi-hundred-MiB bitmap. */
    private const val ABSOLUTE_MAX_EDGE = 4096

    /**
     * Largest power-of-two sample size that still keeps both decoded edges at least
     * [reqWidth] x [reqHeight] when the source is large enough. Prefer this over a
     * pure "cap at max" loop: it avoids over-downsampling and keeps full-screen
     * wallpapers sharp under ContentScale.Crop / slight parallax.
     */
    internal fun calculateInSampleSize(
        srcWidth: Int,
        srcHeight: Int,
        reqWidth: Int,
        reqHeight: Int
    ): Int {
        if (srcWidth <= 0 || srcHeight <= 0) return 1
        val rw = reqWidth.coerceAtLeast(1)
        val rh = reqHeight.coerceAtLeast(1)
        var sample = 1
        if (srcHeight > rh || srcWidth > rw) {
            val halfH = srcHeight / 2
            val halfW = srcWidth / 2
            while (sample < 1024 &&
                halfH / sample >= rh &&
                halfW / sample >= rw
            ) {
                sample *= 2
            }
        }
        // Still enforce an absolute edge cap for extreme panoramas.
        while (sample < 1024 &&
            (srcWidth / sample > ABSOLUTE_MAX_EDGE || srcHeight / sample > ABSOLUTE_MAX_EDGE)
        ) {
            sample *= 2
        }
        return sample.coerceAtLeast(1)
    }

    /**
     * Decode options tuned for on-screen sharpness: full 8-bit colour, no density
     * pre-scale, sample size computed against a request size (typically 1.5–2× screen).
     */
    internal fun sharpDecodeOptions(sample: Int): BitmapFactory.Options =
        BitmapFactory.Options().apply {
            inSampleSize = sample.coerceAtLeast(1)
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inScaled = false
            // Prefer higher colour fidelity when the decoder supports it.
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                inPreferredColorSpace = android.graphics.ColorSpace.get(
                    android.graphics.ColorSpace.Named.SRGB
                )
            }
        }


    /** True on low-RAM devices or very small memory class — use tighter decode budgets. */
    internal fun isLowRamDevice(context: Context): Boolean = try {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
        am?.isLowRamDevice == true || (am?.memoryClass ?: 256) <= 192
    } catch (_: Exception) {
        false
    }

    /**
     * Quality factor for full-screen wallpaper decode on Home/All Apps.
     * Low-RAM: 1.0× (was 1.25×) to cut peak decode memory further.
     */
    internal fun homeWallpaperQualityFactor(context: Context): Float =
        if (isLowRamDevice(context)) 1.0f else 1.75f

    /** Max edge for gallery/editor decode — 2048 low-RAM, 3072 otherwise (was often 4096). */
    internal fun editorMaxEdge(context: Context): Int =
        if (isLowRamDevice(context)) 2048 else 3072

    /** Bounded in-memory cache budgets: one full wallpaper plus one small preview. */
    internal fun wallpaperCacheBudgetBytes(lowRam: Boolean, preview: Boolean = false): Int = when {
        preview && lowRam -> 3 * 1024 * 1024
        preview -> 6 * 1024 * 1024
        lowRam -> 12 * 1024 * 1024
        else -> 24 * 1024 * 1024
    }

    internal fun shouldCacheWallpaperBitmap(byteCount: Long, maxBytes: Int): Boolean =
        byteCount in 1L..maxBytes.toLong()

    /** Request size for a full-screen wallpaper (physical pixels × quality factor). */
    internal fun screenRequestSize(context: Context, qualityFactor: Float = 2f): Pair<Int, Int> {
        val metrics = context.resources.displayMetrics
        val factor = qualityFactor.coerceIn(0.5f, 3f)
        val w = (metrics.widthPixels * factor).toInt().coerceAtLeast(1)
        val h = (metrics.heightPixels * factor).toInt().coerceAtLeast(1)
        return w to h
    }


    /** Read EXIF orientation tag from a content/file URI. Defaults to NORMAL. */
    internal fun readExifOrientation(context: Context, uri: Uri): Int {
        return runCatching {
            when (uri.scheme) {
                "file" -> ExifInterface(uri.path ?: return ExifInterface.ORIENTATION_NORMAL)
                    .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
                else -> context.contentResolver.openInputStream(uri)?.use { stream ->
                    ExifInterface(stream)
                        .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
                } ?: ExifInterface.ORIENTATION_NORMAL
            }
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
    }

    /** Apply EXIF orientation so the bitmap matches what the user saw in the camera/gallery. */
    internal fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        if (orientation == ExifInterface.ORIENTATION_NORMAL ||
            orientation == ExifInterface.ORIENTATION_UNDEFINED
        ) return bitmap
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> {
                matrix.setRotate(180f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.setRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.setRotate(-90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(-90f)
            else -> return bitmap
        }
        return runCatching {
            val oriented = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (oriented !== bitmap) bitmap.recycle()
            oriented
        }.getOrDefault(bitmap)
    }

    /**
     * Decode a URI to a bitmap that respects EXIF orientation and is bounded by [maxEdge]
     * on the longest side after orientation is applied.
     */
    internal fun decodeOrientedBitmap(context: Context, uri: Uri, maxEdge: Int = 3072): Bitmap? {
        // API 28+: ImageDecoder menerapkan orientasi EXIF saat decode, jadi tidak ada salinan bitmap
        // kedua untuk rotasi. Jalur BitmapFactory + Matrix di bawah menahan dua bitmap sekaligus
        // (±96 MB untuk foto 12 MP), yang berisiko OOM di perangkat dengan heap kecil.
        val safeMaxEdge = maxEdge.coerceIn(1, ABSOLUTE_MAX_EDGE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            decodeWithImageDecoder(context, uri, safeMaxEdge)?.let { return it }
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        try {
            when (uri.scheme) {
                "file" -> BitmapFactory.decodeFile(uri.path, bounds)
                else -> context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, bounds)
                }
            }
        } catch (_: OutOfMemoryError) {
            return null
        } catch (_: Exception) {
            return null
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val orientation = readExifOrientation(context, uri)
        val swap = orientation == ExifInterface.ORIENTATION_ROTATE_90 ||
            orientation == ExifInterface.ORIENTATION_ROTATE_270 ||
            orientation == ExifInterface.ORIENTATION_TRANSPOSE ||
            orientation == ExifInterface.ORIENTATION_TRANSVERSE
        // EXIF 90/270 derajat menukar dimensi akhir. Karena batasnya adalah sisi terpanjang,
        // satu batas persegi cukup dan mencegah decode berlebihan pada panorama.
        val sample = calculateInSampleSize(
            bounds.outWidth, bounds.outHeight, safeMaxEdge, safeMaxEdge
        )
        val decoded = try {
            when (uri.scheme) {
                "file" -> BitmapFactory.decodeFile(uri.path, sharpDecodeOptions(sample))
                else -> context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, sharpDecodeOptions(sample))
                }
            }
        } catch (_: OutOfMemoryError) {
            return null
        } catch (_: Exception) {
            return null
        } ?: return null
        return runCatching { applyExifOrientation(decoded, orientation) }.getOrNull() ?: decoded
    }

    /** Decode berorientasi benar dengan sisi terpanjang tidak melebihi [maxEdge]; null bila gagal. */
    @androidx.annotation.RequiresApi(Build.VERSION_CODES.P)
    private fun decodeWithImageDecoder(context: Context, uri: Uri, maxEdge: Int): Bitmap? =
        try {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val longest = maxOf(info.size.width, info.size.height)
                val cap = maxEdge.coerceIn(1, ABSOLUTE_MAX_EDGE)
                var sample = 1
                while (sample < 1024 && longest / sample > cap) sample *= 2
                if (sample > 1) decoder.setTargetSampleSize(sample)
                // Bitmap software: dipakai untuk compress() dan sebagai bahan crop, bukan hanya tampil.
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } catch (_: java.io.IOException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        } catch (_: SecurityException) {
            null
        } catch (_: OutOfMemoryError) {
            // Gambar rusak/terlalu besar tidak boleh mematikan proses launcher.
            null
        }

    fun persist(context: Context, uri: Uri): Uri? {
        try {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
            return uri
        } catch (_: SecurityException) {
            // Some document providers return a URI without a persistable grant.
        } catch (_: IllegalArgumentException) {
            // Provider does not implement persistable URI permissions.
        }

        return copyIntoPrivateStorage(context, uri)
    }

    /** Creates a screen-aspect wallpaper using the user's pan/zoom preview settings. */
    fun persistCropped(
        context: Context,
        uri: Uri,
        userScale: Float,
        offsetX: Float,
        offsetY: Float,
        viewportWidth: Int,
        viewportHeight: Int
    ): Uri? {
        if (viewportWidth <= 0 || viewportHeight <= 0) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        val metrics = context.resources.displayMetrics
        // Decode source at ~2× output so user zoom (up to 5×) and bilinear filter stay sharp.
        val reqW = metrics.widthPixels.coerceAtLeast(1) * 2
        val reqH = metrics.heightPixels.coerceAtLeast(1) * 2
        val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, reqW, reqH)
        val decoded = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, sharpDecodeOptions(sample))
        } ?: return null
        // Honour camera/gallery EXIF so pan/zoom crop matches what the user previewed.
        val orientation = readExifOrientation(context, uri)
        val bitmap = applyExifOrientation(decoded, orientation)

        val outWidth = metrics.widthPixels.coerceAtLeast(1)
        val outHeight = metrics.heightPixels.coerceAtLeast(1)
        val output = Bitmap.createBitmap(outWidth, outHeight, Bitmap.Config.ARGB_8888)
        var temporaryFile: File? = null
        return try {
            val canvas = Canvas(output)
            canvas.drawColor(android.graphics.Color.BLACK)
            val baseScale = maxOf(outWidth.toFloat() / bitmap.width, outHeight.toFloat() / bitmap.height)
            val finalScale = baseScale * userScale.coerceIn(1f, 5f)
            val scaledWidth = bitmap.width * finalScale
            val scaledHeight = bitmap.height * finalScale
            val dx = (outWidth - scaledWidth) / 2f + offsetX * outWidth / viewportWidth
            val dy = (outHeight - scaledHeight) / 2f + offsetY * outHeight / viewportHeight
            // FILTER_BITMAP only when we actually scale; nearest-neighbour keeps 1:1 crops crisp.
            val paintFlags = Paint.ANTI_ALIAS_FLAG or
                if (finalScale < 0.999f || finalScale > 1.001f) Paint.FILTER_BITMAP_FLAG else 0
            val paint = Paint(paintFlags)
            canvas.drawBitmap(bitmap, null, android.graphics.RectF(dx, dy, dx + scaledWidth, dy + scaledHeight), paint)

            val directory = File(context.filesDir, DIRECTORY)
            if (!directory.exists() && !directory.mkdirs()) return null
            // WEBP lossy at high quality preserves more edge detail than JPEG 94 on photos.
            val target = File(directory, "wallpaper-crop-${System.currentTimeMillis()}.webp")
            val temporary = File(directory, "${target.name}.part")
            temporaryFile = temporary
            FileOutputStream(temporary).use { stream ->
                val ok = if (android.os.Build.VERSION.SDK_INT >= 30) {
                    output.compress(Bitmap.CompressFormat.WEBP_LOSSY, 95, stream)
                } else {
                    @Suppress("DEPRECATION")
                    output.compress(Bitmap.CompressFormat.WEBP, 95, stream)
                }
                if (!ok) return null
                stream.fd.sync()
            }
            if (!temporary.renameTo(target)) return null
            Uri.fromFile(target)
        } catch (_: Exception) {
            null
        } finally {
            // Remove an incomplete .part file after encode/rename failures.
            temporaryFile?.delete()
            bitmap.recycle()
            output.recycle()
        }
    }

    private fun copyIntoPrivateStorage(context: Context, uri: Uri): Uri? {
        val directory = File(context.filesDir, DIRECTORY)
        if (!directory.exists() && !directory.mkdirs()) return null
        val target = File(directory, "wallpaper-${System.currentTimeMillis()}.img")
        val temporary = File(directory, "${target.name}.part")
        return try {
            val input = context.contentResolver.openInputStream(uri) ?: return null
            input.use { source ->
                FileOutputStream(temporary).use { destination ->
                    if (!copyBounded(source, destination, MAX_IMAGE_BYTES)) return null
                    destination.fd.sync()
                }
            }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(temporary.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            if (!temporary.renameTo(target)) return null
            Uri.fromFile(target)
        } catch (_: Exception) {
            null
        } finally {
            temporary.delete()
        }
    }

    /** Returns false for empty or oversized streams. */
    internal fun copyBounded(input: InputStream, output: FileOutputStream, maxBytes: Long): Boolean {
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var total = 0L
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            if (count == 0) {
                val single = input.read()
                if (single < 0) break
                total++
                if (total > maxBytes) return false
                output.write(single)
                continue
            }
            total += count
            if (total > maxBytes) return false
            output.write(buffer, 0, count)
        }
        return total > 0L
    }

    fun releasePersistableGrant(context: Context, uriText: String?) {
        if (uriText.isNullOrBlank()) return
        runCatching {
            val uri = Uri.parse(uriText)
            if (uri.scheme == "content") {
                context.contentResolver.releasePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
        }
    }

    fun deletePrivateCopy(context: Context, uriText: String?) {
        if (uriText.isNullOrBlank()) return
        runCatching {
            val uri = Uri.parse(uriText)
            if (uri.scheme != "file") return
            val directory = File(context.filesDir, DIRECTORY).canonicalFile
            val file = File(uri.path ?: return).canonicalFile
            if (file.parentFile == directory) file.delete()
        }
    }

    /**
     * Delete private wallpaper copies that are no longer referenced by [keepUriText].
     * Safe to call after applying a new wallpaper or clearing the custom one.
     */
    fun cleanupOrphanedPrivateCopies(context: Context, keepUriText: String?): Int {
        val directory = File(context.filesDir, DIRECTORY)
        if (!directory.isDirectory) return 0
        val keepPath = keepUriText
            ?.takeIf { it.isNotBlank() }
            ?.let { runCatching { Uri.parse(it) }.getOrNull() }
            ?.takeIf { it.scheme == "file" }
            ?.path
            ?.let { runCatching { File(it).canonicalFile }.getOrNull() }
        var removed = 0
        directory.listFiles()?.forEach { file ->
            if (!file.isFile) return@forEach
            if (file.name.endsWith(".part")) {
                // Stale encode leftovers.
                if (file.delete()) removed++
                return@forEach
            }
            val canonical = runCatching { file.canonicalFile }.getOrNull() ?: return@forEach
            if (keepPath != null && canonical == keepPath) return@forEach
            if (file.delete()) removed++
        }
        return removed
    }
}
