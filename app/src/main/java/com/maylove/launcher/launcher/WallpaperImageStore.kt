package com.maylove.launcher.launcher

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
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
