package com.maylove.launcher.launcher

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.maylove.launcher.R
import com.maylove.launcher.settings.LauncherSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Shared wallpaper for Home and App Drawer. Invalid/revoked URIs gracefully fall back to bundled art. */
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
                val targetW = context.resources.displayMetrics.widthPixels.coerceAtLeast(1)
                val targetH = context.resources.displayMetrics.heightPixels.coerceAtLeast(1)
                var sample = 1
                while (bounds.outWidth / sample > targetW * 2 || bounds.outHeight / sample > targetH * 2) sample *= 2
                val options = BitmapFactory.Options().apply { inSampleSize = sample.coerceAtLeast(1) }
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            }.getOrNull()
        }
    }
    if (bitmap != null) {
        Image(bitmap = bitmap!!.asImageBitmap(), contentDescription = "Wallpaper pilihan", contentScale = ContentScale.Crop, modifier = modifier)
    } else {
        Image(painter = painterResource(R.drawable.maylove_default_wallpaper), contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier)
    }
}
