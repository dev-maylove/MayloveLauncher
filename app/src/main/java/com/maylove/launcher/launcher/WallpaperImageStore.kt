package com.maylove.launcher.launcher

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.net.Uri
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
        var sample = 1
        // Bound decoded source dimensions even for panoramas/very high-resolution photos.
        while (sample < 1024 &&
            (bounds.outWidth / sample > 4096 || bounds.outHeight / sample > 4096)
        ) sample *= 2
        val source = BitmapFactory.Options().apply { inSampleSize = sample }
        val bitmap = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, source)
        } ?: return null

        val metrics = context.resources.displayMetrics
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
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(bitmap, null, android.graphics.RectF(dx, dy, dx + scaledWidth, dy + scaledHeight), paint)

            val directory = File(context.filesDir, DIRECTORY)
            if (!directory.exists() && !directory.mkdirs()) return null
            val target = File(directory, "wallpaper-crop-${System.currentTimeMillis()}.jpg")
            val temporary = File(directory, "${target.name}.part")
            temporaryFile = temporary
            FileOutputStream(temporary).use { stream ->
                if (!output.compress(Bitmap.CompressFormat.JPEG, 94, stream)) return null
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
}
