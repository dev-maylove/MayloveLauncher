package com.maylove.launcher.launcher

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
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
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.maylove.launcher.apps.AppInfo
import com.maylove.launcher.settings.LauncherSettings
import kotlinx.coroutines.Dispatchers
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
    forceShowIcon: Boolean = false
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var menuOpen by remember { mutableStateOf(false) }
    val showIcon = forceShowIcon || settings.showIcons || large
    val scale = settings.textScale
    val nameSize = if (large) (20f * scale).sp else (15.5f * scale).sp
    val iconSize: Dp = if (large) 42.dp else 38.dp
    val rowPadV = if (large) 9.dp else 7.dp

    val icon by produceState<ImageBitmap?>(initialValue = null, app.packageName, showIcon) {
        if (!showIcon) {
            value = null
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            IconCache.get(context, app.packageName)
        }
    }

    Box(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = {
                        if (settings.allowHaptic) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onLaunch()
                    },
                    onLongClick = {
                        if (settings.allowHaptic) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        menuOpen = true
                    }
                )
                .padding(vertical = rowPadV, horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showIcon) {
                Box(
                    Modifier
                        .size(iconSize)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x18FFFFFF)),
                    contentAlignment = Alignment.Center
                ) {
                    if (icon != null) {
                        Image(
                            bitmap = icon!!,
                            contentDescription = null,
                            modifier = Modifier.size(iconSize)
                        )
                    }
                }
                Spacer(Modifier.width(14.dp))
            }

            Text(
                text = app.label,
                color = Color.White,
                fontSize = nameSize,
                fontWeight = if (large) FontWeight.Medium else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            if (notificationCount > 0) {
                Box(
                    Modifier
                        .padding(start = 8.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFF6B9D))
                )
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

/** Cache ikon di memori. Harus dibersihkan saat paket berubah, supaya ikon hasil update tidak basi. */
internal object IconCache {
    private val cache = LruCache<String, ImageBitmap>(96)

    fun clear() = cache.evictAll()

    fun get(context: Context, packageName: String): ImageBitmap? {
        cache.get(packageName)?.let { return it }
        return try {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            val bmp = drawable.toBitmap(128, 128).asImageBitmap()
            cache.put(packageName, bmp)
            bmp
        } catch (_: Exception) {
            null
        }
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
        Toast.makeText(context, "Tidak dapat membuka info aplikasi", Toast.LENGTH_SHORT).show()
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
        Toast.makeText(context, "Tidak dapat mencopot aplikasi", Toast.LENGTH_SHORT).show()
    }
}
